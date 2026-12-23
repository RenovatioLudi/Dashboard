package gtnhqol.dashboard.client;

import gtnhqol.dashboard.Dashboard;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import gtnhqol.dashboard.hud.NumberText;
import gtnhqol.dashboard.hud.StackedRows;
import gtnhqol.dashboard.mixin.BossOverlayAccessor;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;

/** Numbers next to the bars, each its own HUD element, off by default. */
public final class BarNumbers {

    private static final int GAP = 2;
    private static final int HEIGHT = 9;

    private static final List<BarNumber> NUMBERS = new ArrayList<>();
    /** Bar part to the number next to it. */
    private static final Map<String, HudElement> BAR_NUMBERS = new LinkedHashMap<>();
    private static HudElement saturationNumber;

    private BarNumbers() {
    }

    static void register() {
        add(StackedRows.HEALTH, "health_number", true, null, 0, player -> {
            float absorption = player.getAbsorptionAmount();
            return new float[] { player.getHealth() + absorption, player.getMaxHealth() + absorption };
        }, previewFill(20), 20);
        add(StackedRows.ARMOR, "armor_number", true, null, 0,
                player -> new float[] { player.getArmorValue(), 20 }, previewPoints(20), 20);
        BarNumber food = add(StackedRows.FOOD, "food_number", false, null, 0,
                player -> new float[] { player.getFoodData().getFoodLevel(), 20 }, previewPoints(20), 20);
        saturationNumber = add(StackedRows.FOOD, "saturation_number", false, food, 1,
                player -> new float[] { player.getFoodData().getSaturationLevel(),
                        player.getFoodData().getFoodLevel() },
                4.6f, previewPoints(20)).element;
        add(StackedRows.AIR, "air_number", false, null, 0, player -> new float[] {
                (float) Math.ceil(Math.max(0, player.getAirSupply()) * 10 / (double) player.getMaxAirSupply()), 10 },
                previewPoints(10), 10);
        add(StackedRows.MOUNT_HEALTH, "mount_health_number", false, null, 0,
                player -> player.getVehicle() instanceof LivingEntity mount
                        ? new float[] { mount.getHealth(), mount.getMaxHealth() }
                        : null,
                previewFill(20), 20);
        // The game only tells the client how full a boss bar is, so the number is out of 100
        add("boss_health", "boss_health_number", false, null, 0, player -> {
            for (LerpingBossEvent boss : ((BossOverlayAccessor) (Object) Compat.bossOverlay()).dashboard$events()
                    .values()) {
                return new float[] { boss.getProgress() * 100, 100 };
            }
            return null;
        }, previewFill(300), 300);
    }

    /** As full as the bar previews. */
    private static float previewFill(float max) {
        return BarThemes.PREVIEW_FILL * max;
    }

    /** For values that are always whole, like armor points. */
    private static float previewPoints(float max) {
        return Math.round(previewFill(max));
    }

    private static BarNumber add(String part, String name, boolean leftSide, BarNumber besideNumber,
            int defaultDecimals, Function<LocalPlayer, float[]> values, float sampleCurrent, float sampleMax) {
        BarNumber number = new BarNumber(part, leftSide, besideNumber, defaultDecimals, values,
                new float[] { sampleCurrent, sampleMax });
        HudElement element = new HudElement("minecraft:" + name, number::bounds);
        element.setActiveCheck(() -> HudLayout.isNumberOn(element)).setModId(Dashboard.MODID);
        number.element = element;
        HudRegistry.register(element);
        element.setPreview((canvas, screenWidth, screenHeight) -> {
            Draw draw = (Draw) canvas;
            draw.push(HudRegistry.getTransform(element, screenWidth, screenHeight));
            number.drawText(draw, number.sampleText(), element.getDefaultBounds(screenWidth, screenHeight));
            draw.pop();
        });
        NUMBERS.add(number);
        if (besideNumber == null) {
            BAR_NUMBERS.put(part, element);
        }
        return number;
    }

    /** The number next to this bar part, or null if it has none. */
    public static HudElement getNumber(String part) {
        return BAR_NUMBERS.get(part);
    }

    public static HudElement getSaturationNumber() {
        return saturationNumber;
    }

    public static String getSampleText(HudElement element) {
        return find(element).sampleText();
    }

    public static int getDecimals(HudElement element) {
        return find(element).decimals();
    }

    /** The number's own default is saved as nothing, so it follows if the default changes. */
    public static void setDecimals(HudElement element, int decimals) {
        HudLayout.setNumberDecimals(element, decimals == find(element).defaultDecimals ? null : decimals);
    }

    private static BarNumber find(HudElement element) {
        for (BarNumber number : NUMBERS) {
            if (number.element == element) {
                return number;
            }
        }
        throw new IllegalArgumentException("Not a bar number: " + element.getId());
    }

    /** At the end of the HUD, so no bar's move or resize is still applied. */
    public static void draw(Draw draw) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || Compat.isHudHidden()) {
            return;
        }
        for (BarNumber number : NUMBERS) {
            HudElement element = number.element;
            // Before reading the player, since most numbers are turned off
            if (!element.isActive() || !VanillaHudElements.isShowing(number.part)) {
                continue;
            }
            String text = number.text();
            if (text == null || !HudRegistry.shouldRender(element)) {
                continue;
            }
            draw.push(HudRegistry.getTransform(element, Hud.screenWidth(), Hud.screenHeight()));
            number.drawText(draw, text, element.getDefaultBounds(Hud.screenWidth(), Hud.screenHeight()));
            draw.pop();
        }
    }

    private static final class BarNumber {

        private final String part;
        private final boolean leftSide;
        private final BarNumber besideNumber;
        private final int defaultDecimals;
        private final Function<LocalPlayer, float[]> values;
        private final float[] sample;
        private HudElement element;

        private BarNumber(String part, boolean leftSide, BarNumber besideNumber, int defaultDecimals,
                Function<LocalPlayer, float[]> values, float[] sample) {
            this.part = part;
            this.leftSide = leftSide;
            this.besideNumber = besideNumber;
            this.defaultDecimals = defaultDecimals;
            this.values = values;
            this.sample = sample;
        }

        private String text() {
            LocalPlayer player = Minecraft.getInstance().player;
            float[] current = player == null ? null : values.apply(player);
            return current == null ? null : format(current);
        }

        private String sampleText() {
            return format(sample);
        }

        private String format(float[] currentAndMax) {
            return NumberText.format(HudLayout.getNumberStyle(element), currentAndMax[0], currentAndMax[1], decimals());
        }

        private int decimals() {
            Integer saved = HudLayout.getNumberDecimals(element);
            return saved != null ? Math.max(0, Math.min(NumberText.MAX_DECIMALS, saved)) : defaultDecimals;
        }

        /** Against the bar side, since the box is sized for the real text. */
        private void drawText(Draw draw, String text, HudBounds bounds) {
            int x = leftSide ? bounds.getRight() - Draw.font().width(text) : bounds.x;
            draw.text(text, x, bounds.y + 1, 0xFFFFFF, true);
        }

        /** Next to the default spot of the bar (or the number it sits beside). */
        private HudBounds bounds(int screenWidth, int screenHeight) {
            String text = text();
            int width = Draw.font().width(text != null ? text : sampleText());
            HudElement anchor = besideNumber != null && besideNumber.element.isActive() ? besideNumber.element
                    : HudRegistry.getElement("minecraft:" + part);
            HudBounds anchorBounds = anchor.getDefaultBounds(screenWidth, screenHeight);
            int x = leftSide ? anchorBounds.x - GAP - width : anchorBounds.getRight() + GAP;
            return new HudBounds(x, anchorBounds.getBottom() - HEIGHT, width, HEIGHT);
        }
    }
}
