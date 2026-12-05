package nl.requios.effortlessbuilding.platform;

import net.minecraft.server.level.ServerPlayer;
import java.util.function.BiConsumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.payload.PayloadFlow;
import nl.requios.effortlessbuilding.Constants;
import nl.requios.effortlessbuilding.network.BreakBuildModePacket;
import nl.requios.effortlessbuilding.network.PacketHandler;
import nl.requios.effortlessbuilding.network.PlaceBuildModePacket;
import nl.requios.effortlessbuilding.network.UndoPacket;
import nl.requios.effortlessbuilding.network.RedoPacket;
import nl.requios.effortlessbuilding.network.UpdateModifiersC2SPacket;
import nl.requios.effortlessbuilding.network.SyncModifiersS2CPacket;
import nl.requios.effortlessbuilding.network.UpdateServerConfigC2SPacket;
import nl.requios.effortlessbuilding.network.SyncServerConfigS2CPacket;
import nl.requios.effortlessbuilding.network.QueryAE2CountC2SPacket;
import nl.requios.effortlessbuilding.network.SyncAE2CountS2CPacket;
import nl.requios.effortlessbuilding.network.BuildModeHintC2SPacket;
import nl.requios.effortlessbuilding.platform.services.INetworkHelper;

public final class ForgeNetworkHelper implements INetworkHelper {
    private static final Channel<CustomPacketPayload> CHANNEL = createChannel();

    private static Channel<CustomPacketPayload> createChannel() {
        var play = ChannelBuilder.named(Constants.MOD_ID + ":main")
                .networkProtocolVersion(1)
                .payloadChannel()
                .play();

        var server = play.serverbound();
        registerServer(server, PlaceBuildModePacket.TYPE, PlaceBuildModePacket.STREAM_CODEC, PacketHandler::handlePlaceBuildMode);
        registerServer(server, BreakBuildModePacket.TYPE, BreakBuildModePacket.STREAM_CODEC, PacketHandler::handleBreakBuildMode);
        registerServer(server, UndoPacket.TYPE, UndoPacket.STREAM_CODEC, (packet, player) -> PacketHandler.handleUndo(player));
        registerServer(server, RedoPacket.TYPE, RedoPacket.STREAM_CODEC, (packet, player) -> PacketHandler.handleRedo(player));
        registerServer(server, UpdateModifiersC2SPacket.TYPE, UpdateModifiersC2SPacket.STREAM_CODEC, PacketHandler::handleUpdateModifiers);
        registerServer(server, UpdateServerConfigC2SPacket.TYPE, UpdateServerConfigC2SPacket.STREAM_CODEC, PacketHandler::handleUpdateServerConfig);
        registerServer(server, QueryAE2CountC2SPacket.TYPE, QueryAE2CountC2SPacket.STREAM_CODEC, PacketHandler::handleQueryAE2Count);
        registerServer(server, BuildModeHintC2SPacket.TYPE, BuildModeHintC2SPacket.STREAM_CODEC, (packet, player) -> PacketHandler.handleBuildModeHint(player));

        return play.clientbound()
                .addMain(SyncModifiersS2CPacket.TYPE, playCodec(SyncModifiersS2CPacket.STREAM_CODEC),
                        (packet, context) -> PacketHandler.handleSyncModifiers(packet))
                .addMain(SyncServerConfigS2CPacket.TYPE, playCodec(SyncServerConfigS2CPacket.STREAM_CODEC),
                        (packet, context) -> PacketHandler.handleSyncServerConfig(packet))
                .addMain(SyncAE2CountS2CPacket.TYPE, playCodec(SyncAE2CountS2CPacket.STREAM_CODEC),
                        (packet, context) -> PacketHandler.handleSyncAE2Count(packet))
                .build();
    }

    private static <P extends CustomPacketPayload> void registerServer(
            PayloadFlow<RegistryFriendlyByteBuf, CustomPacketPayload> flow,
            CustomPacketPayload.Type<P> type, StreamCodec<FriendlyByteBuf, P> codec,
            BiConsumer<P, ServerPlayer> handler) {
        flow.addMain(type, playCodec(codec), (packet, context) -> {
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                handler.accept(packet, sender);
            }
        });
    }

    private static <P> StreamCodec<RegistryFriendlyByteBuf, P> playCodec(StreamCodec<FriendlyByteBuf, P> codec) {
        return StreamCodec.of(codec::encode, codec::decode);
    }

    private static void sendServerbound(CustomPacketPayload packet) {
        CHANNEL.send(packet, PacketDistributor.SERVER.noArg());
    }

    @Override
    public void sendToServer(PlaceBuildModePacket packet) {
        sendServerbound(packet);
    }

    @Override
    public void sendToServer(BreakBuildModePacket packet) {
        sendServerbound(packet);
    }

    @Override
    public void sendToServer(UndoPacket packet) {
        sendServerbound(packet);
    }

    @Override
    public void sendToServer(RedoPacket packet) {
        sendServerbound(packet);
    }

    @Override
    public void sendToServer(UpdateModifiersC2SPacket packet) {
        sendServerbound(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncModifiersS2CPacket packet) {
        CHANNEL.send(packet, player.connection.getConnection());
    }

    @Override
    public void sendToServer(UpdateServerConfigC2SPacket packet) {
        sendServerbound(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncServerConfigS2CPacket packet) {
        CHANNEL.send(packet, player.connection.getConnection());
    }

    @Override
    public void sendToServer(QueryAE2CountC2SPacket packet) {
        sendServerbound(packet);
    }

    @Override
    public void sendToServer(BuildModeHintC2SPacket packet) {
        sendServerbound(packet);
    }

    @Override
    public void sendToClient(ServerPlayer player, SyncAE2CountS2CPacket packet) {
        CHANNEL.send(packet, player.connection.getConnection());
    }

}
