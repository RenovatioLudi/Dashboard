package gtnhqol.dashboard.hud;

import java.io.File;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

/** What the layout logic needs from the game, filled in by the client. Kept apart so the logic runs without it. */
public final class HudEnv {

    public static IntSupplier guiScale = () -> 2;
    public static BooleanSupplier editorOpen = () -> false;
    /** The mod's own config folder, config/dashboard. */
    public static File configDir = new File("config/dashboard");
    /** Null when the lang key does not exist. */
    public static Function<String, String> translate = key -> null;
    public static Function<String, String> modName = id -> id;
    public static Predicate<String> themeAvailable = theme -> false;

    private HudEnv() {
    }
}
