package gtnhqol.dashboard.client;

import com.google.gson.JsonParser;
import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.hud.DashboardConfig;
import java.io.Reader;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/**
 * Crosshair shapes, one 16 x 16 cell each in textures/gui/crosshairs.png. Style 0 is vanilla's. How many cells are
 * filled comes from the "crosshairs" entry in themes.json, so resource packs can add their own.
 */
public final class Crosshairs {

    public static final int VANILLA = 0;
    /** A full 256 x 256 sheet of 16 x 16 cells. */
    public static final int MAX_STYLES = 256;
    public static final int MAX_SIZE = 5;
    private static final int CELL_SIZE = 16;
    /** Like vanilla's, pixel 7, 7 of a cell lands on the middle of the screen. */
    private static final int CENTER = 7;

    private static int styleCount = -1;

    private Crosshairs() {
    }

    /** Read again after the resource packs change. */
    public static void invalidate() {
        styleCount = -1;
    }

    public static int getStyleCount() {
        if (styleCount < 0) {
            styleCount = readStyleCount();
        }
        return styleCount;
    }

    private static int readStyleCount() {
        var resource = Minecraft.getInstance().getResourceManager()
                .getResource(Draw.id(Dashboard.MODID, "textures/gui/themes.json"));
        if (resource.isPresent()) {
            try (Reader reader = resource.get().openAsReader()) {
                int count = JsonParser.parseReader(reader).getAsJsonObject().get("crosshairs").getAsInt();
                return Math.max(0, Math.min(MAX_STYLES, count));
            } catch (Exception e) {
                LoggerFactory.getLogger("dashboard").error("Failed to read themes.json", e);
            }
        }
        return 0;
    }

    /** The saved style, or vanilla if the current resource packs have fewer crosshairs. */
    public static int getStyle() {
        int style = DashboardConfig.get().crosshairStyle;
        return style > getStyleCount() ? VANILLA : Math.max(VANILLA, style);
    }

    public static int getSize() {
        return Math.max(1, Math.min(MAX_SIZE, DashboardConfig.get().crosshairSize));
    }

    /** Whether vanilla's crosshair is drawn by us instead. */
    public static boolean isCustom() {
        return getSize() != 1 || getStyle() != VANILLA;
    }

    /** Where vanilla's crosshair would be, so changing the style does not move it. */
    public static void drawOnHud(Draw draw) {
        draw(draw, getStyle(), getSize(), (Hud.screenWidth() - 15) / 2 + CENTER, (Hud.screenHeight() - 15) / 2 + CENTER);
    }

    /** Inverts what is behind it like vanilla, so it is visible on any background. */
    public static void draw(Draw draw, int style, int size, int centerX, int centerY) {
        draw.push();
        draw.translate(centerX, centerY);
        draw.scale(size);
        if (style == VANILLA) {
            draw.vanillaCrosshair(-CENTER, -CENTER);
        } else {
            int cell = style - 1;
            draw.invertTexture(Draw.id(Dashboard.MODID, "textures/gui/crosshairs.png"), -CENTER, -CENTER,
                    cell % 16 * CELL_SIZE, cell / 16 * CELL_SIZE, CELL_SIZE, CELL_SIZE, 256, 256);
        }
        draw.pop();
    }
}
