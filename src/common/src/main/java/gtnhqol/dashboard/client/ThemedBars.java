package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.BarSlot;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import gtnhqol.dashboard.hud.StackedRows;
import gtnhqol.dashboard.mixin.BossOverlayAccessor;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** The bars a theme can restyle, and their drawing in place of vanilla's. */
public final class ThemedBars {

    /** Part to theme slot, in the order the Customize screen lists them. */
    private static final Map<String, BarSlot> SLOTS = new LinkedHashMap<>();
    private static final Set<String> DRAWN = new HashSet<>();
    private static final Random SHAKE = new Random();
    /** Vanilla stacks bosses this far apart. */
    private static final int BOSS_STEP = 19;

    private static float seenHealth;
    private static float lostFromHealth;

    static {
        SLOTS.put(StackedRows.HEALTH, BarSlot.HEALTH);
        SLOTS.put(StackedRows.ARMOR, BarSlot.ARMOR);
        SLOTS.put(StackedRows.FOOD, BarSlot.FOOD);
        SLOTS.put(StackedRows.AIR, BarSlot.AIR);
        SLOTS.put(StackedRows.MOUNT_HEALTH, BarSlot.MOUNT_HEALTH);
        SLOTS.put("experience", BarSlot.EXPERIENCE);
        SLOTS.put("jump_bar", BarSlot.JUMP_BAR);
        SLOTS.put("boss_health", BarSlot.BOSS_HEALTH);
    }

    private ThemedBars() {
    }

    public static Map<String, BarSlot> slots() {
        return SLOTS;
    }

    static void frameStart() {
        DRAWN.clear();
    }

    private static HudElement element(String part) {
        return HudRegistry.getElement("minecraft:" + part);
    }

    /** The theme that draws the part, or null to leave vanilla's look. */
    static String themeOf(String part) {
        HudElement element = SLOTS.containsKey(part) ? element(part) : null;
        return element != null ? HudLayout.getTheme(element) : null;
    }

    /**
     * How tall the themed row is in the stack above the hotbar, or -1 if the row keeps vanilla's look. Themes draw one
     * line however many hearts there are, plus one for absorption.
     */
    public static int rowHeight(String part) {
        if (!StackedRows.isRow(part) || themeOf(part) == null) {
            return -1;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        boolean absorbing = part.equals(StackedRows.HEALTH) && player != null && player.getAbsorptionAmount() > 0;
        return BarThemes.ROW_HEIGHT * (absorbing ? 2 : 1);
    }

    /** Draws the themed bar, once per frame, where the part's transform puts it. */
    static void draw(Draw draw, String part, HudRegistry.Transform transform) {
        String theme = themeOf(part);
        LocalPlayer player = Minecraft.getInstance().player;
        if (theme == null || player == null || !VanillaHudElements.isShowing(part) || !DRAWN.add(part)) {
            return;
        }
        HudElement element = element(part);
        BarSlot slot = SLOTS.get(part);
        boolean fromRight = BarThemes.fillsFromRight(element, slot);
        boolean decorated = !HudLayout.isDecorationHidden(element);
        HudBounds bounds = element.getDefaultBounds(Hud.screenWidth(), Hud.screenHeight());
        int barY = bounds.getBottom() - slot.height;
        draw.push(transform);
        switch (part) {
            case StackedRows.HEALTH -> drawHealth(draw, theme, player, bounds.x, barY, fromRight, decorated);
            case "boss_health" -> drawBosses(draw, theme, bounds, fromRight, decorated);
            default -> {
                float fill = fill(part, player);
                if (part.equals(StackedRows.FOOD)) {
                    barY += hungerShake(player);
                }
                BarSlot state = part.equals(StackedRows.FOOD) && player.hasEffect(MobEffects.HUNGER)
                        ? BarSlot.FOOD_HUNGER
                        : slot;
                BarThemes.drawBarBase(draw, theme, state, bounds.x, barY, fill, fromRight);
                if (part.equals(StackedRows.AIR) && isBubblePopping(player)) {
                    BarThemes.drawAirPop(draw, theme, bounds.x, barY, fill, fromRight);
                }
                // Decoration last
                if (decorated) {
                    BarThemes.drawDecoration(draw, theme, state, bounds.x, barY, state.isFull(fill), fromRight);
                }
            }
        }
        draw.pop();
    }

    private static float fill(String part, LocalPlayer player) {
        switch (part) {
            case StackedRows.ARMOR:
                return player.getArmorValue() / 20f;
            case StackedRows.FOOD:
                return player.getFoodData().getFoodLevel() / 20f;
            case StackedRows.AIR:
                return Math.max(0, player.getAirSupply()) / (float) player.getMaxAirSupply();
            case StackedRows.MOUNT_HEALTH:
                return player.getVehicle() instanceof LivingEntity mount ? mount.getHealth() / mount.getMaxHealth() : 0;
            case "experience":
                return player.experienceProgress;
            case "jump_bar":
                return player.getJumpRidingScale();
            default:
                return 0;
        }
    }

    /** With its shake, flash, regeneration and the absorption bar above it. */
    private static void drawHealth(Draw draw, String theme, LocalPlayer player, int x, int barY,
            boolean fromRight, boolean decorated) {
        float health = player.getHealth();
        float maxHealth = player.getMaxHealth();
        if (health < seenHealth) {
            lostFromHealth = seenHealth;
        }
        seenHealth = health;
        int tick = Compat.guiTicks();
        if (health <= 4) {
            // 0 or 1 px, changing every tick, with the seed vanilla uses for its hearts
            SHAKE.setSeed(tick * 312871L);
            barY += SHAKE.nextInt(2);
        }
        BarSlot state = player.hasEffect(MobEffects.WITHER) ? BarSlot.HEALTH_WITHERED
                : player.hasEffect(MobEffects.POISON) ? BarSlot.HEALTH_POISONED : BarSlot.HEALTH;
        // Blinks every 3 ticks during the first half of the hurt cooldown
        int cooldown = Compat.hurtCooldown(player);
        boolean flashing = cooldown >= 10 && cooldown / 3 % 2 == 1;
        BarThemes.drawHealth(draw, theme, state, flashing ? state.getFlashFill() : null, x, barY, health / maxHealth,
                lostFromHealth / maxHealth, player.level().getLevelData().isHardcore(),
                player.hasEffect(MobEffects.REGENERATION) ? BarThemes.regenStep(tick) : -1, fromRight, decorated);
        float absorption = player.getAbsorptionAmount();
        if (absorption > 0) {
            BarThemes.drawBar(draw, theme, BarSlot.HEALTH_ABSORPTION, x, barY - BarThemes.ROW_HEIGHT,
                    Math.min(1, absorption / maxHealth), fromRight, decorated);
        }
    }

    /** Every boss vanilla would show, each with its name above it. */
    private static void drawBosses(Draw draw, String theme, HudBounds bounds, boolean fromRight,
            boolean decorated) {
        int y = bounds.y + BarThemes.ROW_HEIGHT;
        for (LerpingBossEvent boss : ((BossOverlayAccessor) (Object) Compat.bossOverlay()).dashboard$events()
                .values()) {
            BarThemes.drawBar(draw, theme, BarSlot.BOSS_HEALTH, bounds.x, y, boss.getProgress(), fromRight, decorated);
            draw.centered(boss.getName().getString(), bounds.x + bounds.width / 2, y - BarThemes.ROW_HEIGHT, 0xFFFFFF);
            y += BOSS_STEP;
            if (y >= Hud.screenHeight() / 3) {
                break;
            }
        }
    }

    /** -1 to 1 px without saturation, more often the hungrier you are. */
    private static int hungerShake(LocalPlayer player) {
        int tick = Compat.guiTicks();
        int food = player.getFoodData().getFoodLevel();
        if (player.getFoodData().getSaturationLevel() > 0 || tick % (food * 3 + 1) != 0) {
            return 0;
        }
        SHAKE.setSeed(tick * 312871L);
        return SHAKE.nextInt(3) - 1;
    }

    /** Vanilla's popping bubble: the last 2 air ticks of each bubble. */
    private static boolean isBubblePopping(LocalPlayer player) {
        int air = player.getAirSupply();
        double max = player.getMaxAirSupply();
        return Math.ceil(air * 10 / max) - Math.ceil((air - 2) * 10 / max) == 1;
    }
}
