package gtnhqol.dashboard.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.client.Keys;
import gtnhqol.dashboard.client.StatusEffects;
import gtnhqol.dashboard.client.gui.DashboardConfigScreen;
import gtnhqol.dashboard.server.DashboardNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
//#if >=26.1.2
import net.minecraft.resources.Identifier;
//#endif
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
//#if >=26.1.2
import gtnhqol.dashboard.client.sheep.SheepPicture;
import gtnhqol.dashboard.client.sheep.SheepPictureRenderer;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
//#endif
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
//#if 1.21.1
import net.neoforged.neoforge.network.PacketDistributor;
//#endif

/** The NeoForge entry point of the client. The server side is in NeoForgeCommon. */
@Mod(value = Dashboard.MODID, dist = Dist.CLIENT)
public final class NeoForgeClient {

    //#if <=1.21.1
    private static final String CATEGORY = "key.categories.dashboard";
    private static final String EDITOR_CATEGORY = "key.categories.dashboard_editor";
    //#else
    private static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(Dashboard.MODID, "main"));
    private static final KeyMapping.Category EDITOR_CATEGORY =
            new KeyMapping.Category(Identifier.fromNamespaceAndPath(Dashboard.MODID, "editor"));
    //#endif

    public NeoForgeClient(IEventBus modBus, ModContainer container) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            //#if >=26.1.2
            e.registerCategory(CATEGORY);
            e.registerCategory(EDITOR_CATEGORY);
            //#endif
            Keys.create(NeoForgeClient::key).forEach(e::register);
            Keys.modifierOf = mapping -> mapping.getKeyModifier().name();
        });
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() ->
                Dashboard.onClientStarted(id -> ModList.get().getModContainerById(id)
                        .map(mod -> mod.getModInfo().getDisplayName()).orElse(id), ModList.get()::isLoaded)));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> Dashboard.onClientTick());
        StatusEffects.effectShown = effect -> IClientMobEffectExtensions.of(effect).isVisibleInGui(effect);
        NeoForgeHud.register();
        DashboardNetwork.serverListens = () -> Minecraft.getInstance().getConnection() != null
                && Minecraft.getInstance().getConnection().hasChannel(DashboardNetwork.Subscribe.TYPE);
        DashboardNetwork.canStayAwake = () -> Minecraft.getInstance().getConnection() != null
                && Minecraft.getInstance().getConnection().hasChannel(DashboardNetwork.Awake.TYPE);
        //#if 1.21.1
        DashboardNetwork.sendToServer = message -> PacketDistributor.sendToServer(message);
        DashboardNetwork.sendStayAwake = message -> PacketDistributor.sendToServer(message);
        //#else
        DashboardNetwork.sendToServer = message -> ClientPacketDistributor.sendToServer(message);
        DashboardNetwork.sendStayAwake = message -> ClientPacketDistributor.sendToServer(message);
        modBus.addListener((RegisterPictureInPictureRenderersEvent e) ->
                e.register(SheepPicture.class, SheepPictureRenderer::new));
        //#endif
        container.registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (mod, parent) -> new DashboardConfigScreen(parent));
    }

    /** The editor's keys only count inside screens, so they do not clash with the game's own. */
    private static KeyMapping key(String name, int defaultKey, boolean editor) {
        KeyConflictContext context = editor ? KeyConflictContext.GUI : KeyConflictContext.IN_GAME;
        //#if <=26.2
        return new KeyMapping(name, context, InputConstants.Type.KEYSYM, defaultKey,
                editor ? EDITOR_CATEGORY : CATEGORY);
        //#else
        return new KeyMapping(name, context, InputConstants.Type.KEYBOARD, defaultKey,
                editor ? EDITOR_CATEGORY : CATEGORY);
        //#endif
    }
}
