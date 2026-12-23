package gtnhqol.dashboard.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.File;
import java.io.Reader;
import java.io.Writer;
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
                    return loaded;
                }
            } catch (Exception e) {
                LoggerFactory.getLogger("dashboard").error("Failed to load {}, using defaults", file, e);
            }
        }
        return new DashboardConfig();
    }

    public static void save() {
        File file = file();
        try {
            Files.createDirectories(file.getParentFile().toPath());
            try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
                GSON.toJson(get(), writer);
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("dashboard").error("Failed to save {}", file, e);
        }
    }

    /** For tests. */
    static void forget() {
        instance = null;
    }
}
