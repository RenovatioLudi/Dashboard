package gtnhqol.dashboard.fabric;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.client.Keys;
import gtnhqol.dashboard.server.DashboardNetwork;
//#if >=26.1.2
import gtnhqol.dashboard.client.sheep.SheepPictureRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry;
//#endif
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
//#if 1.20.1
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
//#endif
//#if <=1.21.1
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
//#else
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.resources.Identifier;
//#endif
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
//#if 1.20.1
import net.minecraft.network.FriendlyByteBuf;
//#endif

/** The Fabric entry point (fabric.mod.json, "client"). */
public final class FabricClient implements ClientModInitializer {

    //#if <=1.21.1
    private static final String CATEGORY = "key.categories.dashboard";
    private static final String EDITOR_CATEGORY = "key.categories.dashboard_editor";
    //#else
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Dashboard.MODID, "main"));
    private static final KeyMapping.Category EDITOR_CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Dashboard.MODID, "editor"));
    //#endif

    @Override
    public void onInitializeClient() {
        Keys.create(FabricClient::key);
        //#if >=26.1.2
        FabricHud.register();
        //#endif
        //#if 26.1.2
        PictureInPictureRendererRegistry.register(context -> new SheepPictureRenderer(context.bufferSource()));
        //#elif >=26.2
        PictureInPictureRendererRegistry.register(context -> new SheepPictureRenderer());
        //#endif
        registerNetwork();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            Dashboard.onClientTick();
            FabricModHud.wrapNew();
        });
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            //#if >=26.1.2
            FabricHud.wrapVanilla();
            //#endif
            Dashboard.onClientStarted(id -> FabricLoader.getInstance().getModContainer(id)
                    .map(mod -> mod.getMetadata().getName()).orElse(id), FabricLoader.getInstance()::isModLoaded);
        });
    }

    /** The values only the server knows. The server side is in FabricCommon. */
    private static void registerNetwork() {
        //#if 1.20.1
        ClientPlayNetworking.registerGlobalReceiver(DashboardNetwork.VALUES, (client, handler, buffer, sender) -> {
            DashboardNetwork.Values message = DashboardNetwork.Values.read(buffer);
            client.execute(() -> DashboardNetwork.receiver.accept(message.values()));
        });
        DashboardNetwork.serverListens = () -> ClientPlayNetworking.canSend(DashboardNetwork.SUBSCRIBE);
        DashboardNetwork.sendToServer = message -> {
            FriendlyByteBuf buffer = PacketByteBufs.create();
            message.write(buffer);
            ClientPlayNetworking.send(DashboardNetwork.SUBSCRIBE, buffer);
        };
        DashboardNetwork.canStayAwake = () -> ClientPlayNetworking.canSend(DashboardNetwork.STAY_AWAKE);
        DashboardNetwork.sendStayAwake = message -> {
            FriendlyByteBuf buffer = PacketByteBufs.create();
            message.write(buffer);
            ClientPlayNetworking.send(DashboardNetwork.STAY_AWAKE, buffer);
        };
        //#else
        ClientPlayNetworking.registerGlobalReceiver(DashboardNetwork.Values.TYPE,
                (message, context) -> DashboardNetwork.receiver.accept(message.values()));
        DashboardNetwork.serverListens = () -> ClientPlayNetworking.canSend(DashboardNetwork.Subscribe.TYPE);
        DashboardNetwork.sendToServer = ClientPlayNetworking::send;
        DashboardNetwork.canStayAwake = () -> ClientPlayNetworking.canSend(DashboardNetwork.Awake.TYPE);
        DashboardNetwork.sendStayAwake = ClientPlayNetworking::send;
        //#endif
    }

    /** Fabric has no screen-only keys: see KeyMappingMixin for 1.20.1 and 1.21.1. */
    private static KeyMapping key(String name, int defaultKey, boolean editor) {
        //#if <=1.21.1
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, InputConstants.Type.KEYSYM, defaultKey,
                editor ? EDITOR_CATEGORY : CATEGORY));
        //#elif <=26.2
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYSYM, defaultKey,
                editor ? EDITOR_CATEGORY : CATEGORY));
        //#else
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, InputConstants.Type.KEYBOARD, defaultKey,
                editor ? EDITOR_CATEGORY : CATEGORY));
        //#endif
    }
}
