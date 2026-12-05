package nl.requios.effortlessbuilding;

import net.minecraftforge.client.ConfigScreenHandler.ConfigScreenFactory;
import net.minecraftforge.fml.ModContainer;
import nl.requios.effortlessbuilding.screen.ClientConfigScreen;

final class ForgeConfigScreenRegistrar {
    static void register(ModContainer container) {
        container.registerExtensionPoint(ConfigScreenFactory.class, () ->
                new ConfigScreenFactory((client, parent) -> new ClientConfigScreen() {
                    @Override
                    public void onClose() {
                        client.setScreenAndShow(parent);
                    }
                }));
    }
}
