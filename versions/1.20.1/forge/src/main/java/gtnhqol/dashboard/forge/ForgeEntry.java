package gtnhqol.dashboard.forge;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.client.Keys;
import gtnhqol.dashboard.client.StatusEffects;
import gtnhqol.dashboard.client.gui.DashboardConfigScreen;
import gtnhqol.dashboard.server.DashboardNetwork;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** The Forge 1.20.1 entry point. A dedicated server only gets the values it sends, see ForgeNetwork. */
@Mod(Dashboard.MODID)
public final class ForgeEntry {

    public ForgeEntry() {
        ForgeNetwork.register();
        if (FMLEnvironment.dist != Dist.CLIENT) return;
        Client.init(FMLJavaModLoadingContext.get().getModEventBus());
    }

    /** Kept in its own class so a server never loads the client classes it names. */
    private static final class Client {
        static void init(IEventBus modBus) {
            modBus.addListener((RegisterKeyMappingsEvent e) -> Keys.create(Client::key).forEach(e::register));
            Keys.modifierOf = mapping -> mapping.getKeyModifier().name();
            modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() ->
                    Dashboard.onClientStarted(id -> ModList.get().getModContainerById(id)
                            .map(mod -> mod.getModInfo().getDisplayName()).orElse(id), ModList.get()::isLoaded)));
            MinecraftForge.EVENT_BUS.addListener((TickEvent.ClientTickEvent e) -> {
                if (e.phase == TickEvent.Phase.END) Dashboard.onClientTick();
            });
            ForgeHud.register();
            DashboardNetwork.serverListens = () -> Minecraft.getInstance().getConnection() != null
                    && ForgeNetwork.CHANNEL.isRemotePresent(Minecraft.getInstance().getConnection().getConnection());
            DashboardNetwork.sendToServer = ForgeNetwork.CHANNEL::sendToServer;
            DashboardNetwork.canStayAwake = () -> Minecraft.getInstance().getConnection() != null && ForgeNetwork
                    .SHEEP_CHANNEL.isRemotePresent(Minecraft.getInstance().getConnection().getConnection());
            DashboardNetwork.sendStayAwake = ForgeNetwork.SHEEP_CHANNEL::sendToServer;
            StatusEffects.effectShown = effect -> IClientMobEffectExtensions.of(effect).isVisibleInGui(effect);
            ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                    () -> new ConfigScreenHandler.ConfigScreenFactory(
                            (mc, parent) -> new DashboardConfigScreen(parent)));
        }

        /** The editor's keys only count inside screens, so they do not clash with the game's own. */
        private static KeyMapping key(String name, int defaultKey, boolean editor) {
            return new KeyMapping(name, editor ? KeyConflictContext.GUI : KeyConflictContext.IN_GAME,
                    InputConstants.Type.KEYSYM, defaultKey,
                    editor ? "key.categories.dashboard_editor" : "key.categories.dashboard");
        }
    }
}
