package gtnhqol.dashboard.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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

    public static DashboardConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static File file() {
        return new File(HudEnv.configDir, "editor.json");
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
