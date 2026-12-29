package gtnhqol.dashboard.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.util.Arrays;
import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.slf4j.LoggerFactory;

/** The settings of the editor, saved to config/dashboard/editor.json. */
public final class DashboardConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static DashboardConfig instance;

    public boolean showGrid = false;
    public boolean showPreview = false;
    public boolean showLabels = true;
    public boolean showPositions = false;
    public boolean escMenuButton = true;
    public boolean countingSheep = true;
    public int countingSheepChance = 1;
    public String[] shownEditorMods = { "minecraft", "dashboard" };
    public boolean avoidOverlap = false;
    public boolean avoidOverlapAuto = false;
    public int activeLayout = 1;
    public int crosshairStyle = 0;
    public int crosshairSize = 1;
    public boolean hotbarNumbers = false;
    public boolean hotbarNumberBoundKey = true;
    public boolean hotbarNumberUnderItems = false;
    public int hotbarNumberPosition = 0;
    public int hotbarNumberSize = 75;
    public int hotbarNumberColor = 15;
    public String[] hiddenHeldItems = {};
    public boolean scoreboardNumbers = true;
    public int pumpkinOpacity = 100;
    public int portalOpacity = 100;
    public int fireOpacity = 100;
    public int fireHeight = 100;
    public int waterOpacity = 100;
    public int vignetteStrength = 100;
    public int sleepFadeStrength = 100;
    public int hurtShakeStrength = 100;
    public int nauseaStrength = 100;
    public boolean nightVisionFlicker = true;
    public boolean statusEffectBackground = true;
    public boolean statusEffectIcon = true;
    public boolean statusEffectName = true;
    public boolean statusEffectTime = true;
    /** 0 in the name, 1 on the icon, 2 hidden. */
    public int statusEffectLevel = 0;
    public boolean statusEffectRomanLevel = true;
    /** 0 top left, 1 top right, 2 bottom left, 3 bottom right, 4 middle. */
    public int statusEffectLevelCorner = 3;
    public int statusEffectLevelSize = 100;
    public boolean statusEffectShowLevelOne = false;
    public boolean statusEffectLevelOutline = false;
    public boolean statusEffectHorizontal = false;
    public int statusEffectSpacing = 1;
    public int statusEffectTextGap = 4;
    public boolean statusEffectTextOutline = false;
    public int statusEffectTextSize = 100;
    /** 0 never pulses. */
    public int statusEffectPulseSeconds = 20;
    public boolean statusEffectGroup = true;
    public boolean statusEffectSortByTime = false;
    public boolean statusEffectSortByLevel = false;
    public boolean statusEffectPermanent = true;
    public boolean armorSlotBackground = true;
    public boolean armorEmptyIcon = true;
    public boolean armorDamageBar = true;
    public NumberStyle armorDurabilityStyle = NumberStyle.PERCENT;
    public int pickupFeedSeconds = 3;
    public int pickupFeedSlideOutMillis = 300;
    public boolean showImages = true;

    public static DashboardConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static File file() {
        return new File(HudEnv.configDir, "editor.json");
    }

    /** A trailing comma typed by hand reads as a null entry. */
    private static String[] withoutNulls(String[] list) {
        return Arrays.stream(list).filter(entry -> entry != null).toArray(String[]::new);
    }

    private static DashboardConfig load() {
        File file = file();
        if (file.isFile()) {
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                DashboardConfig loaded = GSON.fromJson(reader, DashboardConfig.class);
                if (loaded != null) {
                    if (loaded.shownEditorMods == null) {
                        loaded.shownEditorMods = new DashboardConfig().shownEditorMods;
                    }
                    if (loaded.hiddenHeldItems == null) {
                        loaded.hiddenHeldItems = new String[0];
                    }
                    loaded.shownEditorMods = withoutNulls(loaded.shownEditorMods);
                    loaded.hiddenHeldItems = withoutNulls(loaded.hiddenHeldItems);
                    if (loaded.armorDurabilityStyle == null) {
                        loaded.armorDurabilityStyle = NumberStyle.PERCENT;
                    }
                    return loaded;
                }
            } catch (Exception e) {
                LoggerFactory.getLogger("dashboard").error("Failed to load {}, using defaults", file, e);
                SettingsFiles.keepCopy(file);
            }
        }
        return new DashboardConfig();
    }

    public static void save() {
        File file = file();
        try {
            SettingsFiles.write(file, writer -> GSON.toJson(get(), writer));
        } catch (Exception e) {
            LoggerFactory.getLogger("dashboard").error("Failed to save {}", file, e);
        }
    }

    /** For tests. */
    static void forget() {
        instance = null;
    }
}
