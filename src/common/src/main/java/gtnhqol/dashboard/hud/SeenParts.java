package gtnhqol.dashboard.hud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.LoggerFactory;

/**
 * The parts of other mods' HUD seen so far, saved to config/dashboard/mod_parts.json. They are listed again at the next
 * start, before they draw, so that saved moves and attachments hold from the first frame.
 */
public final class SeenParts {

    /** A part's mod, and its box the last time it drew on a screen of the given size. */
    public static final class Seen {

        public String mod;
        /** Whether {@code mod} was an installed mod's id, so that its part can go when the mod does. */
        public boolean isMod;
        public int x;
        public int y;
        public int width;
        public int height;
        public int screenWidth;
        public int screenHeight;

        /** The box on a screen of another size: it keeps its distance from the nearest edge or the middle. */
        public HudBounds boundsOn(int screenWidthNow, int screenHeightNow) {
            return new HudBounds(shifted(x, width, screenWidth, screenWidthNow),
                    shifted(y, height, screenHeight, screenHeightNow), width, height);
        }

        private static int shifted(int start, int size, int screen, int screenNow) {
            float anchor = Math.round((start + size / 2f) / Math.max(screen, 1) * 2) / 2f;
            return start + Math.round((screenNow - screen) * Math.max(0, Math.min(1, anchor)));
        }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private SeenParts() {
    }

    private static File file() {
        return new File(HudEnv.configDir, "mod_parts.json");
    }

    public static Map<String, Seen> load() {
        Map<String, Seen> parts = new LinkedHashMap<>();
        File file = file();
        if (!file.isFile()) {
            return parts;
        }
        try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
            Map<String, Seen> loaded = GSON.fromJson(reader, new TypeToken<LinkedHashMap<String, Seen>>() {
            }.getType());
            if (loaded != null) {
                loaded.forEach((id, seen) -> {
                    if (seen != null && seen.mod != null) {
                        parts.put(id, seen);
                    }
                });
            }
        } catch (Exception e) {
            LoggerFactory.getLogger("dashboard").error("Failed to load {}", file, e);
            SettingsFiles.keepCopy(file);
        }
        return parts;
    }

    public static void save(Map<String, Seen> parts) {
        File file = file();
        try {
            SettingsFiles.write(file, writer -> GSON.toJson(parts, writer));
        } catch (Exception e) {
            LoggerFactory.getLogger("dashboard").error("Failed to save {}", file, e);
        }
    }
}
