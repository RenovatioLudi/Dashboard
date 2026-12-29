package gtnhqol.dashboard;

import com.mojang.logging.LogUtils;
import gtnhqol.dashboard.client.BarThemes;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.ImageElements;
import gtnhqol.dashboard.client.Keys;
import gtnhqol.dashboard.client.ModHud;
import gtnhqol.dashboard.client.PickupFeed;
import gtnhqol.dashboard.client.infotext.InfoTextElements;
import gtnhqol.dashboard.client.VanillaHudElements;
import gtnhqol.dashboard.client.sheep.CountingSheep;
import gtnhqol.dashboard.client.gui.GuiHudEditor;
import gtnhqol.dashboard.hud.HudEnv;
import gtnhqol.dashboard.hud.HudLayout;
import java.io.File;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.locale.Language;
import org.slf4j.Logger;

/**
 * The shared part of the mod, compiled into every loader's jar. The loader modules (fabric/, neoforge/, and forge/
 * for 1.20.1) register the keys and hook the HUD, and call the two methods below.
 */
public final class Dashboard {

    public static final String MODID = "dashboard";
    public static final Logger LOGGER = LogUtils.getLogger();

    private Dashboard() {
    }

    /** Called once when the client has started. {@code modName} gives the display name of an installed mod. */
    public static void onClientStarted(Function<String, String> modName, Predicate<String> installed) {
        HudEnv.guiScale = Compat::guiScale;
        HudEnv.editorOpen = () -> Compat.screen() instanceof GuiHudEditor;
        HudEnv.configDir = new File(Minecraft.getInstance().gameDirectory, "config/" + MODID);
        HudEnv.translate = key -> Language.getInstance().has(key) ? I18n.get(key) : null;
        HudEnv.modName = modName;
        HudEnv.themeAvailable = BarThemes::isAvailable;
        VanillaHudElements.register();
        InfoTextElements.setAppleSkin(installed.test("appleskin"));
        ModHud.restore(installed);
    }

    /** Called at the end of every client tick. */
    public static void onClientTick() {
        InfoTextElements.tick();
        CountingSheep.tick();
        if (Minecraft.getInstance().level == null) {
            PickupFeed.clear();
        }
        if (Keys.openEditor == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        while (Keys.openEditor.consumeClick()) {
            if (mc.player != null && Compat.screen() == null) {
                Compat.setScreen(new GuiHudEditor());
            }
        }
        while (Keys.toggleImages.consumeClick()) {
            if (mc.player != null && Compat.screen() == null) {
                ImageElements.toggleShown();
            }
        }
        while (Keys.nextLayout.consumeClick()) {
            if (mc.player != null && Compat.screen() == null) {
                HudLayout.switchToNextLayout();
                Compat.actionBar(Compat.translate("dashboard.message.layout", HudLayout.getActiveLayout()));
            }
        }
    }
}
