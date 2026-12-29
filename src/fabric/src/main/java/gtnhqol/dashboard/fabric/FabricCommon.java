package gtnhqol.dashboard.fabric;

import gtnhqol.dashboard.server.DashboardNetwork;
import gtnhqol.dashboard.server.ServerConfig;
import gtnhqol.dashboard.server.ServerTagSender;
import gtnhqol.dashboard.server.StayAwake;
import java.io.File;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
//#if 1.20.1
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
//#else
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
//#endif
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
//#if 1.20.1
import net.minecraft.network.FriendlyByteBuf;
//#endif

/**
 * The Fabric entry point of the server side (fabric.mod.json, "main"), which also runs in your own world: it sends the
 * values only the server knows to players who ask.
 */
public final class FabricCommon implements ModInitializer {

    @Override
    public void onInitialize() {
        ServerConfig.directory = new File(FabricLoader.getInstance().getConfigDir().toFile(), "dashboard");
        //#if 1.20.1
        ServerPlayNetworking.registerGlobalReceiver(DashboardNetwork.SUBSCRIBE,
                (server, player, handler, buffer, sender) -> {
                    DashboardNetwork.Subscribe message = DashboardNetwork.Subscribe.read(buffer);
                    server.execute(() -> ServerTagSender.subscribe(player, message.names()));
                });
        ServerPlayNetworking.registerGlobalReceiver(DashboardNetwork.STAY_AWAKE,
                (server, player, handler, buffer, sender) -> {
                    DashboardNetwork.Awake message = DashboardNetwork.Awake.read(buffer);
                    server.execute(() -> StayAwake.set(player, message.stayAwake()));
                });
        DashboardNetwork.playerListens = player -> ServerPlayNetworking.canSend(player, DashboardNetwork.VALUES);
        DashboardNetwork.sendToPlayer = (player, message) -> {
            FriendlyByteBuf buffer = PacketByteBufs.create();
            message.write(buffer);
            ServerPlayNetworking.send(player, DashboardNetwork.VALUES, buffer);
        };
        //#endif
        //#if 1.21.1
        PayloadTypeRegistry.playC2S().register(DashboardNetwork.Subscribe.TYPE, DashboardNetwork.Subscribe.CODEC);
        PayloadTypeRegistry.playS2C().register(DashboardNetwork.Values.TYPE, DashboardNetwork.Values.CODEC);
        PayloadTypeRegistry.playC2S().register(DashboardNetwork.Awake.TYPE, DashboardNetwork.Awake.CODEC);
        //#elif >=26.1.2
        PayloadTypeRegistry.serverboundPlay()
                .register(DashboardNetwork.Subscribe.TYPE, DashboardNetwork.Subscribe.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DashboardNetwork.Values.TYPE, DashboardNetwork.Values.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(DashboardNetwork.Awake.TYPE, DashboardNetwork.Awake.CODEC);
        //#endif
        //#if >=1.21.1
        ServerPlayNetworking.registerGlobalReceiver(DashboardNetwork.Subscribe.TYPE,
                (message, context) -> ServerTagSender.subscribe(context.player(), message.names()));
        ServerPlayNetworking.registerGlobalReceiver(DashboardNetwork.Awake.TYPE,
                (message, context) -> StayAwake.set(context.player(), message.stayAwake()));
        DashboardNetwork.playerListens =
                player -> ServerPlayNetworking.canSend(player, DashboardNetwork.Values.TYPE);
        DashboardNetwork.sendToPlayer = ServerPlayNetworking::send;
        //#endif
        ServerLifecycleEvents.SERVER_STARTED.register(server -> ServerTagSender.onServerStarted());
        ServerTickEvents.END_SERVER_TICK.register(ServerTagSender::onServerTick);
    }
}
