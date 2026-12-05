package nl.requios.effortlessbuilding;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.resources.Identifier;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import nl.requios.effortlessbuilding.buildpipeline.BuildPipeline;
import nl.requios.effortlessbuilding.buildpipeline.BuildPipelineClient;
import nl.requios.effortlessbuilding.config.ClientConfig;
import nl.requios.effortlessbuilding.item.RandomizerToolItem;
import nl.requios.effortlessbuilding.item.RandomizerTooltipData;
import nl.requios.effortlessbuilding.menu.ModMenus;
import nl.requios.effortlessbuilding.network.PacketHandler;
import nl.requios.effortlessbuilding.network.RedoPacket;
import nl.requios.effortlessbuilding.network.UndoPacket;
import nl.requios.effortlessbuilding.render.RenderHandler;
import nl.requios.effortlessbuilding.screen.ModifiersScreen;
import nl.requios.effortlessbuilding.screen.RadialMenu;
import nl.requios.effortlessbuilding.screen.RandomizerScreen;
import nl.requios.effortlessbuilding.screen.RandomizerTooltipComponent;
import nl.requios.effortlessbuilding.utilities.KeyBindings;

final class ForgeClientSetup {
    private static final Identifier HUD = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "hud");
    private static boolean prevRightDown;
    private static boolean prevLeftDown;

    static void register(FMLJavaModLoadingContext context) {
        ForgeConfigScreenRegistrar.register(context.getContainer());
        FMLClientSetupEvent.getBus(context.getModBusGroup()).addListener(event ->
                event.enqueueWork(() -> MenuScreens.register(ModMenus.RANDOMIZER, RandomizerScreen::new)));

        RegisterKeyMappingsEvent.BUS.addListener(event -> {
            ClientConfig.INSTANCE.load();
            event.register(KeyBindings.openRadialMenu);
            event.register(KeyBindings.openModifiersScreen);
            event.register(KeyBindings.undo);
            event.register(KeyBindings.redo);
        });
        RegisterClientTooltipComponentFactoriesEvent.BUS.addListener(event ->
                event.register(RandomizerTooltipData.class, RandomizerTooltipComponent::new));
        AddGuiOverlayLayersEvent.BUS.addListener(event ->
                event.getLayeredDraw().addAbove(ForgeLayeredDraw.PRE_SLEEP_STACK, HUD, ForgeLayeredDraw.CROSSHAIR,
                        (graphics, delta) -> RenderHandler.onRenderGui(graphics)));

        TickEvent.ClientTickEvent.Post.BUS.addListener(event -> onClientTick());
        PlayerInteractEvent.LeftClickBlock.BUS.addListener(ForgeClientSetup::onLeftClickBlock);
    }

    private static void onClientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            prevRightDown = false;
            prevLeftDown = false;
            return;
        }

        if (KeyBindings.openModifiersScreen.consumeClick()) {
            mc.setScreenAndShow(new ModifiersScreen());
        }
        // Undo/redo keybindings require Ctrl held.
        while (KeyBindings.undo.consumeClick()) {
            if (InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
                    || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL)) {
                PacketHandler.sendToServer(new UndoPacket());
            }
        }
        while (KeyBindings.redo.consumeClick()) {
            if (InputConstants.isKeyDown(InputConstants.KEY_LCONTROL)
                    || InputConstants.isKeyDown(InputConstants.KEY_RCONTROL)) {
                PacketHandler.sendToServer(new RedoPacket());
            }
        }

        if (mc.gui.screen() == null) {
            if (KeyBindings.isKeyDown(KeyBindings.openRadialMenu)) {
                mc.setScreenAndShow(RadialMenu.instance);
            }

            if (BuildPipelineClient.shouldInterceptPlacing()) {
                boolean rightDown = mc.options.keyUse.isDown();
                boolean leftDown = mc.options.keyAttack.isDown();
                boolean rightJustPressed = rightDown && !prevRightDown;
                boolean leftJustPressed = leftDown && !prevLeftDown;

                if (rightJustPressed) {
                    if (mc.player.isShiftKeyDown()
                            && mc.player.getMainHandItem().getItem() instanceof RandomizerToolItem) {
                        // Vanilla item use opens the server-backed randomizer menu.
                    } else if (BuildPipelineClient.getBuildState() == BuildPipeline.BuildState.BREAKING) {
                        BuildPipelineClient.cancelCurrentSequence();
                    } else if (BuildPipeline.isBuildTriggerItem(mc.player.getMainHandItem())
                            || BuildPipelineClient.getBuildState() == BuildPipeline.BuildState.PLACING) {
                        BuildPipelineClient.handleRightClick(mc);
                    }
                }
                if (leftJustPressed && BuildPipelineClient.shouldInterceptBreaking()) {
                    if (BuildPipelineClient.getBuildState() == BuildPipeline.BuildState.PLACING) {
                        BuildPipelineClient.cancelCurrentSequence();
                    } else if (mc.player.getMainHandItem().isEmpty()
                            || BuildPipeline.isBuildTriggerItem(mc.player.getMainHandItem())
                            || BuildPipelineClient.getBuildState() != null) {
                        BuildPipelineClient.handleLeftClick(mc);
                    }
                }
                prevRightDown = rightDown;
                prevLeftDown = leftDown;
            }
        } else {
            prevRightDown = false;
            prevLeftDown = false;
        }
    }

    private static boolean onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        var player = event.getEntity();
        return player.level().isClientSide() && BuildPipelineClient.shouldInterceptBreaking()
                && (player.getMainHandItem().isEmpty()
                    || BuildPipeline.isBuildTriggerItem(player.getMainHandItem())
                    || BuildPipelineClient.getBuildState() != null);
    }
}
