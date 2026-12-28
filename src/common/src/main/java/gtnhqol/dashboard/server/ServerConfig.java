package gtnhqol.dashboard.server;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import gtnhqol.dashboard.hud.SettingsFiles;
import java.io.File;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import org.slf4j.LoggerFactory;

/** Read by the server, which is your own world's in singleplayer. Saved to config/dashboard/server.json. */
public final class ServerConfig {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ServerConfig instance;

    /** The game's config folder for Dashboard. Set by the loader. */
    public static File directory = new File("config/dashboard");

    /** Send values only the server knows, like TPS, to players with Dashboard whose Info Text shows them. */
    public boolean serverTags = true;
    /** Send the debug tags too, like TPS. */
    public boolean debugTags = true;
    /** Send the debug tags only to ops. */
    public boolean debugTagsOpsOnly = false;
    /**
     * Send the world seed, which also shows slime chunks. With it players can find every ore and structure. Who may use
     * /seed always gets it: ops, and everyone in singleplayer.
     */
    public boolean shareSeed = false;

    public static ServerConfig get() {
        if (instance == null) {
            reload();
        }
        return instance;
    }

    /**
     * Reads the file again, writing it with the defaults when there is none, so it can be found and edited. A file that
     * can not be read is left alone and nothing is sent, so a typo never gives away what it kept back.
     */
    public static void reload() {
        File file = file();
        if (file.isFile()) {
            try (Reader reader = Files.newBufferedReader(file.toPath(), StandardCharsets.UTF_8)) {
                ServerConfig loaded = GSON.fromJson(reader, ServerConfig.class);
                if (loaded != null) {
                    instance = loaded;
                    return;
                }
            } catch (Exception e) {
                LoggerFactory.getLogger("dashboard").error("Failed to load {}, sending no server values", file, e);
                SettingsFiles.keepCopy(file);
                instance = new ServerConfig();
                instance.serverTags = false;
                return;
            }
        }
        instance = new ServerConfig();
        save();
    }

    public static void save() {
        File file = file();
        try {
            SettingsFiles.write(file, writer -> GSON.toJson(get(), writer));
        } catch (Exception e) {
            LoggerFactory.getLogger("dashboard").error("Failed to save {}", file, e);
        }
    }

    private static File file() {
        return new File(directory, "server.json");
    }
}
