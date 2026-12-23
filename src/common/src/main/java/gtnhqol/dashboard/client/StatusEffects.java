package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.EffectMath;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudRegistry;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.function.Predicate;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
//#if <=1.21.1
import net.minecraft.resources.ResourceLocation;
//#else
import net.minecraft.resources.Identifier;
//#endif

/**
 * The player's status effects as the inventory draws them, in place of vanilla's small icons, with the settings of
 * the Customize screen.
 */
public final class StatusEffects {

    public static final int ICON_SIZE = 18;
    private static final int ICON_X = 6;
    private static final int ICON_Y = 7;
    private static final int TEXT_X = 28;
    private static final int NAME_Y = 6;
    private static final int TIME_Y = 16;
    private static final int TEXT_RIGHT_PADDING = 6;
    private static final int BOX_WIDTH = 120;
    private static final int BOX_HEIGHT = 32;
    public static final int DEFAULT_TEXT_GAP = TEXT_X - ICON_X - ICON_SIZE;
    /** Down to the icon's left edge, so the text can sit on the icon. */
    public static final int MIN_TEXT_GAP = -ICON_SIZE;
    public static final int MAX_TEXT_GAP = 16;
    public static final int DEFAULT_SPACING = 1;
    public static final int MIN_SPACING = -15;
    public static final int MAX_SPACING = 20;
    public static final int DEFAULT_PULSE_SECONDS = 20;
    public static final int MAX_PULSE_SECONDS = 120;
    public static final int PULSE_STEP_SECONDS = 5;
    public static final int LEVEL_IN_NAME = 0;
    public static final int LEVEL_ON_ICON = 1;
    public static final int LEVEL_HIDDEN = 2;
    public static final int LEVEL_MODES = 3;
    public static final int CORNER_TOP_LEFT = 0;
    public static final int CORNER_TOP_RIGHT = 1;
    public static final int CORNER_BOTTOM_LEFT = 2;
    public static final int CORNER_BOTTOM_RIGHT = 3;
    public static final int CORNER_MIDDLE = 4;
    public static final int CORNERS = 5;
    public static final int MIN_SIZE = 50;
    public static final int MAX_SIZE = 100;
    private static final int RIGHT_MARGIN = 162;
    private static final int TOP_MARGIN = 5;
    private static final String PART = "minecraft:status_effects";

    /** One effect to draw, the player's or a sample. */
    private static final class Effect {

        private final String id;
        private final MobEffect type;
        private final int ticks;
        private final int amplifier;
        private final boolean infinite;
        private final boolean ambient;

        private Effect(String id, MobEffect type, int ticks, int amplifier, boolean infinite, boolean ambient) {
            this.id = id;
            this.type = type;
            this.ticks = ticks;
            this.amplifier = amplifier;
            this.infinite = infinite;
            this.ambient = ambient;
        }

        private boolean isBad() {
            return !type.isBeneficial();
        }

        /** Endless effects count as the longest, so they sort last. */
        private int ticksLeft() {
            return infinite ? Integer.MAX_VALUE : ticks;
        }
    }

    private static final Comparator<Effect> BY_GROUP = Comparator.comparing(Effect::isBad);
    private static final Comparator<Effect> BY_TIME = Comparator.comparingInt(Effect::ticksLeft);
    // Strongest first, the same level keeps the order they were added
    private static final Comparator<Effect> BY_LEVEL = Comparator.comparingInt(effect -> -effect.amplifier);
    private static final EffectMath KEPT_UP = new EffectMath();

    private StatusEffects() {
    }

    public static void register() {
        HudElement element = HudRegistry.register(new HudElement(PART, StatusEffects::getBounds));
        element.setModId("dashboard");
        element.setPreview((canvas, screenWidth, screenHeight) -> {
            Draw draw = (Draw) canvas;
            draw.push(HudRegistry.getTransform(element, screenWidth, screenHeight));
            draw(draw, samples(), element.getDefaultBounds(screenWidth, screenHeight));
            draw.pop();
        });
    }

    /** In place of vanilla's icons. */
    static void drawHud(Draw draw) {
        HudElement element = HudRegistry.getElement(PART);
        List<Effect> effects = shown();
        if (element == null || effects.isEmpty() || !HudRegistry.shouldRender(element)) {
            return;
        }
        int screenWidth = Hud.screenWidth();
        int screenHeight = Hud.screenHeight();
        draw.push(HudRegistry.getTransform(element, screenWidth, screenHeight));
        draw(draw, effects, element.getDefaultBounds(screenWidth, screenHeight));
        draw.pop();
    }

    /** Big enough for current effects, or for the preview samples when you have none. */
    private static HudBounds getBounds(int screenWidth, int screenHeight) {
        List<Effect> effects = shown();
        if (effects.isEmpty()) {
            effects = samples();
        }
        int width = width(effects.size(), boxWidth(effects));
        return new HudBounds(screenWidth - width - RIGHT_MARGIN, TOP_MARGIN, width, height(effects.size()));
    }

    /** A column, or a row with the horizontal setting. */
    private static int width(int count, int boxWidth) {
        return config().statusEffectHorizontal ? count * (boxWidth + spacing()) - spacing() : boxWidth;
    }

    private static int height(int count) {
        return config().statusEffectHorizontal ? BOX_HEIGHT : count * (BOX_HEIGHT + spacing()) - spacing();
    }

    private static DashboardConfig config() {
        return DashboardConfig.get();
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(value, max));
    }

    private static int spacing() {
        return clamp(config().statusEffectSpacing, MIN_SPACING, MAX_SPACING);
    }

    public static int getTextGap() {
        return clamp(config().statusEffectTextGap, MIN_TEXT_GAP, MAX_TEXT_GAP);
    }

    public static int getLevelSize() {
        return clamp(config().statusEffectLevelSize, MIN_SIZE, MAX_SIZE);
    }

    public static int getTextSize() {
        return clamp(config().statusEffectTextSize, MIN_SIZE, MAX_SIZE);
    }

    public static int getLevel() {
        return clamp(config().statusEffectLevel, 0, LEVEL_MODES - 1);
    }

    public static int getLevelCorner() {
        return clamp(config().statusEffectLevelCorner, 0, CORNERS - 1);
    }

    public static int getSamplesWidth() {
        List<Effect> samples = samples();
        return width(samples.size(), boxWidth(samples));
    }

    public static int getSamplesHeight() {
        return height(samples().size());
    }

    /** The tallest the samples get, so the Customize preview keeps one size. */
    public static int getMaxSamplesHeight() {
        return samples().size() * (BOX_HEIGHT + MAX_SPACING) - MAX_SPACING;
    }

    /** The poison sample counts down through the pulse time, so the pulsing can be seen. */
    public static void drawSamples(Draw draw, int x, int y) {
        List<Effect> samples = samples();
        int pulseTicks = pulseTicks();
        if (pulseTicks > 0) {
            int ticks = pulseTicks - (int) (System.currentTimeMillis() / 50 % pulseTicks);
            Effect poison = samples.get(1);
            samples.set(1, new Effect(poison.id, poison.type, ticks, poison.amplifier, false, false));
        }
        draw(draw, samples, new HudBounds(x, y, getSamplesWidth(), height(samples.size())));
    }

    /** Speed, poison and regeneration II. */
    private static List<Effect> samples() {
        List<Effect> samples = new ArrayList<>();
        samples.add(sample("speed", 3600, 0));
        samples.add(sample("poison", 300, 0));
        samples.add(sample("regeneration", 900, 1));
        return samples;
    }

    private static Effect sample(String name, int ticks, int amplifier) {
        //#if <=1.21.1
        MobEffect type = BuiltInRegistries.MOB_EFFECT.get(Draw.id("minecraft", name));
        //#else
        MobEffect type = BuiltInRegistries.MOB_EFFECT.getValue(Draw.id("minecraft", name));
        //#endif
        return new Effect("minecraft:" + name, type, ticks, amplifier, false, false);
    }

    /** Set by the loader, which lets a mod leave its effect off the HUD. */
    public static Predicate<MobEffectInstance> effectShown = instance -> true;

    /**
     * In the order 1.7.10 had them. It kept effects in a map that runs by potion id modulo 16, so absorption (22) comes
     * before regeneration (10).
     */
    public static List<MobEffectInstance> activeEffects(LocalPlayer player) {
        List<MobEffectInstance> effects = new ArrayList<>(player.getActiveEffects());
        effects.sort(Comparator.comparingInt(StatusEffects::legacyOrder));
        return effects;
    }

    private static int legacyOrder(MobEffectInstance instance) {
        // 1.7.10 counted its potions from 1, as 1.20.1 still does
        //#if 1.20.1
        int id = BuiltInRegistries.MOB_EFFECT.getId(instance.getEffect());
        //#else
        int id = BuiltInRegistries.MOB_EFFECT.getId(instance.getEffect().value()) + 1;
        //#endif
        return (id & 15) << 16 | id;
    }

    /** The player's effects that show, without the permanent ones when those are turned off. */
    private static List<Effect> shown() {
        List<Effect> shown = new ArrayList<>();
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return shown;
        }
        for (MobEffectInstance instance : activeEffects(player)) {
            if (!instance.showIcon() || !effectShown.test(instance)) {
                continue;
            }
            Effect effect = of(instance);
            if (config().statusEffectPermanent || !isPermanent(effect)) {
                shown.add(effect);
            }
        }
        return shown;
    }

    private static Effect of(MobEffectInstance instance) {
        //#if 1.20.1
        MobEffect type = instance.getEffect();
        //#else
        MobEffect type = instance.getEffect().value();
        //#endif
        return new Effect(String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(type)), type, instance.getDuration(),
                instance.getAmplifier(), instance.isInfiniteDuration(), instance.isAmbient());
    }

    /** Infinite, or kept up by a beacon, equipment or food. */
    private static boolean isPermanent(Effect effect) {
        return effect.infinite || effect.ambient || KEPT_UP.isKeptUp(effect.id);
    }

    /** Called by the mixin before an effect from the server is added to the player. */
    public static void received(MobEffect type, Integer currentTicks, int newTicks) {
        KEPT_UP.received(String.valueOf(BuiltInRegistries.MOB_EFFECT.getKey(type)), currentTicks, newTicks);
    }

    /** Good effects first with the group setting, then by level or time left with the sort settings. */
    private static List<Effect> order(List<Effect> effects) {
        // Level wins over time left if both are set
        Comparator<Effect> sort = config().statusEffectSortByLevel ? BY_LEVEL
                : config().statusEffectSortByTime ? BY_TIME : null;
        if (config().statusEffectGroup) {
            sort = sort == null ? BY_GROUP : BY_GROUP.thenComparing(sort);
        }
        if (sort == null) {
            return effects;
        }
        List<Effect> ordered = new ArrayList<>(effects);
        ordered.sort(sort);
        return ordered;
    }

    private static int pulseTicks() {
        return clamp(config().statusEffectPulseSeconds, 0, MAX_PULSE_SECONDS) * 20;
    }

    /** Vanilla's width with both name and time, otherwise only as wide as what is shown. */
    private static int boxWidth(List<Effect> effects) {
        int textWidth = 0;
        for (Effect effect : effects) {
            if (config().statusEffectName) {
                textWidth = Math.max(textWidth, Draw.font().width(name(effect)));
            }
            if (config().statusEffectTime) {
                textWidth = Math.max(textWidth, Draw.font().width(time(effect)));
            }
        }
        int scaledWidth = (int) Math.ceil(textWidth * getTextSize() / 100f);
        int iconWidth = ICON_X + ICON_SIZE + ICON_X;
        int width = textWidth > 0 ? textX() + scaledWidth + TEXT_RIGHT_PADDING : iconWidth;
        if (config().statusEffectIcon) {
            width = Math.max(width, iconWidth);
        }
        if (config().statusEffectName && config().statusEffectTime) {
            return Math.max(BOX_WIDTH - (TEXT_X - textX()), width);
        }
        return width;
    }

    private static int textX() {
        return config().statusEffectIcon ? ICON_X + ICON_SIZE + getTextGap() : ICON_X;
    }

    /** With the level unless it shows elsewhere. */
    private static String name(Effect effect) {
        String name = effect.type.getDisplayName().getString();
        String level = levelText(effect);
        return level != null && isLevelInName() ? name + " " + level : name;
    }

    /** "Infinite" instead of vanilla's sign for it. */
    private static String time(Effect effect) {
        return effect.infinite ? Compat.translate("dashboard.status_effects.infinite") : EffectMath.time(effect.ticks);
    }

    /** Null for level I, which vanilla leaves out, unless the setting shows it. */
    private static String levelText(Effect effect) {
        int level = effect.amplifier + 1;
        if (level < 1 || level == 1 && !config().statusEffectShowLevelOne) {
            return null;
        }
        return config().statusEffectRomanLevel ? EffectMath.roman(level) : String.valueOf(level);
    }

    /** On the icon falls back to the name while icons are hidden. */
    private static boolean isLevelInName() {
        return getLevel() == LEVEL_IN_NAME || getLevel() == LEVEL_ON_ICON && !config().statusEffectIcon;
    }

    public static boolean isLevelOnIcon() {
        return getLevel() == LEVEL_ON_ICON && config().statusEffectIcon;
    }

    /** In the chosen corner or the middle of the icon, with a shadow or outline so it reads over any icon. */
    private static void drawIconLevel(Draw draw, Effect effect, int x, int y, int color) {
        String level = levelText(effect);
        if (level == null) {
            return;
        }
        int position = getLevelCorner();
        float scale = getLevelSize() / 100f;
        // How far into the free space around the text: 0 left or top, 0.5 middle, 1 right or bottom
        float alignX = position == CORNER_MIDDLE ? 0.5f
                : position == CORNER_TOP_RIGHT || position == CORNER_BOTTOM_RIGHT ? 1 : 0;
        float alignY = position == CORNER_MIDDLE ? 0.5f
                : position == CORNER_BOTTOM_LEFT || position == CORNER_BOTTOM_RIGHT ? 1 : 0;
        float textX = x + ICON_X + (ICON_SIZE - Draw.font().width(level) * scale) * alignX;
        float textY = y + ICON_Y + (ICON_SIZE - (Draw.font().lineHeight - 1) * scale) * alignY;
        scaled(draw, level, textX, textY, scale, color, config().statusEffectLevelOutline);
    }

    /** With a shadow, or a black outline like the XP level. */
    private static void scaled(Draw draw, String text, float x, float y, float scale, int color, boolean outline) {
        draw.push();
        draw.translate(x, y);
        draw.scale(scale);
        if (outline) {
            // As see-through as the text. Black with a little blue, so a low alpha is not taken as solid
            int black = color & 0xFF000000 | 0x000001;
            draw.text(text, 1, 0, black, false);
            draw.text(text, -1, 0, black, false);
            draw.text(text, 0, 1, black, false);
            draw.text(text, 0, -1, black, false);
            draw.text(text, 0, 0, color, false);
        } else {
            draw.text(text, 0, 0, color, true);
        }
        draw.pop();
    }

    /** The name or time at the text size, smaller around the middle of its line. */
    private static void drawText(Draw draw, String text, int x, int y, int color) {
        float scale = getTextSize() / 100f;
        float lineHeight = Draw.font().lineHeight - 1;
        float textY = y + lineHeight * (1 - scale) / 2;
        scaled(draw, text, x, textY, scale, color, config().statusEffectTextOutline);
    }

    /** The effect's own icon, 18 by 18. */
    public static void drawIcon(Draw draw, MobEffect type, int x, int y, int tint) {
        //#if <=1.21.1
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(type);
        //#else
        Identifier id = BuiltInRegistries.MOB_EFFECT.getKey(type);
        //#endif
        if (id != null) {
            draw.texture(Draw.id(id.getNamespace(), "textures/mob_effect/" + id.getPath() + ".png"), x, y, 0, 0,
                    ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE, tint);
        }
    }

    private static void draw(Draw draw, List<Effect> effects, HudBounds bounds) {
        int boxWidth = boxWidth(effects);
        int x = bounds.x;
        int y = bounds.y;
        for (Effect effect : order(effects)) {
            if (config().statusEffectBackground) {
                draw.effectBox(x, y, boxWidth);
            }
            float alpha = EffectMath.pulseAlpha(effect.ticks, pulseTicks(), isPermanent(effect));
            int color = Math.max(4, Math.round(alpha * 255)) << 24 | 0xFFFFFF;
            if (config().statusEffectIcon) {
                drawIcon(draw, effect.type, x + ICON_X, y + ICON_Y, color);
            }
            if (isLevelOnIcon()) {
                drawIconLevel(draw, effect, x, y, color);
            }
            int textX = x + textX();
            boolean name = config().statusEffectName;
            boolean time = config().statusEffectTime;
            int centeredY = y + (BOX_HEIGHT - Draw.font().lineHeight) / 2 + 1;
            if (name) {
                drawText(draw, name(effect), textX, time ? y + NAME_Y : centeredY, color);
            }
            if (time) {
                drawText(draw, time(effect), textX, name ? y + TIME_Y : centeredY, color);
            }
            if (config().statusEffectHorizontal) {
                x += boxWidth + spacing();
            } else {
                y += BOX_HEIGHT + spacing();
            }
        }
    }
}
