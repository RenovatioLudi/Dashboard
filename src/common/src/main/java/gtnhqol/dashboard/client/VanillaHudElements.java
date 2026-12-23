package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudElement;
import gtnhqol.dashboard.hud.HudLayout;
import gtnhqol.dashboard.hud.HudRegistry;
import gtnhqol.dashboard.hud.StackedRows;
import gtnhqol.dashboard.mixin.BossOverlayAccessor;
import gtnhqol.dashboard.mixin.ChatAccessor;
import gtnhqol.dashboard.mixin.GuiAccessor;
import gtnhqol.dashboard.mixin.SubtitleAccessor;
import gtnhqol.dashboard.mixin.ToastAccessor;
import java.awt.Color;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
//#if 1.20.1
import net.minecraft.world.scores.Score;
//#elif 1.21.1
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerScoreEntry;
//#else
import net.minecraft.network.chat.numbers.StyledFormat;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.PlayerScoreEntry;
//#endif

/** The parts of vanilla's HUD: where each one is drawn, whether it is showing, and its sample for the editor. */
public final class VanillaHudElements {

    private static final int BAR_WIDTH = 182;
    private static final int ICON_ROW_WIDTH = 81;
    private static final int ICON_SIZE = 9;
    private static final int ICON_STEP = 8;
    private static final int ITEM_NAME_WIDTH = 150;
    private static final int ACTION_BAR_WIDTH = 200;
    private static final int LEVEL_WIDTH = 30;
    private static final int TITLE_WIDTH = 200;
    private static final int ACHIEVEMENT_WIDTH = 160;
    private static final int ACHIEVEMENT_HEIGHT = 32;
    private static final int CHAT_FADE_TICKS = 200;
    private static final int EFFECT_SIZE = 24;
    private static final int EFFECT_STEP = 25;
    private static final int SAMPLE_LEVEL = 16;
    /** How full the sample bars are. */
    private static final float PREVIEW_FILL = 2 / 3f;

    private static final String[] SAMPLE_SCORES = { "Steve: §c12", "Alex: §c7", "Notch: §c3" };
    private static final String[] SAMPLE_SUBTITLES = { "subtitles.block.generic.footsteps",
            "subtitles.entity.zombie.ambient", "subtitles.entity.cow.ambient" };

    private VanillaHudElements() {
    }

    public static void register() {
        preview(add("item_name", VanillaHudElements::getItemNameBounds), VanillaHudElements::drawItemName);
        preview(add("action_bar", (w, h) -> new HudBounds(w / 2 - ACTION_BAR_WIDTH / 2,
                h - Math.max(StackedRows.getTallest() + 9, 68) - 4, ACTION_BAR_WIDTH, ICON_SIZE)),
                VanillaHudElements::drawActionBar);
        preview(add("title", (w, h) -> new HudBounds(w / 2 - TITLE_WIDTH / 2, h / 2 - 40, TITLE_WIDTH, 68)),
                VanillaHudElements::drawTitle);
        preview(add("subtitles", VanillaHudElements::getSubtitleBounds), VanillaHudElements::drawSubtitles);
        preview(add("scoreboard", VanillaHudElements::getScoreboardBounds), VanillaHudElements::drawScoreboard);
        preview(add("achievement", (w, h) -> new HudBounds(w - ACHIEVEMENT_WIDTH, 0, ACHIEVEMENT_WIDTH,
                ACHIEVEMENT_HEIGHT)), VanillaHudElements::drawAchievement);
        preview(add("chat", VanillaHudElements::getChatBounds), VanillaHudElements::drawChat);
        preview(add("status_effects", VanillaHudElements::getEffectBounds), VanillaHudElements::drawEffects);
        add("hotbar", (w, h) -> new HudBounds(w / 2 - 91, h - 22, BAR_WIDTH, 22));
        preview(add("offhand", VanillaHudElements::getOffhandBounds), VanillaHudElements::drawOffhand)
                .setAttachedByDefault("minecraft:hotbar");
        preview(add("experience", VanillaHudElements::getBarBounds),
                (draw, box) -> drawBar(draw, "experience", box.x, box.y));
        preview(add("experience_level",
                (w, h) -> new HudBounds(w / 2 - LEVEL_WIDTH / 2, h - 35, LEVEL_WIDTH, 8)),
                (draw, box) -> drawLevel(draw, box, SAMPLE_LEVEL)).setAttachedByDefault("minecraft:experience");
        preview(add("jump_bar", VanillaHudElements::getBarBounds),
                (draw, box) -> drawBar(draw, "jump", box.x, box.y));
        //#if >=26.1.2
        preview(add("locator_bar", VanillaHudElements::getBarBounds),
                (draw, box) -> draw.sprite("hud/locator_bar_background", box.x, box.y, BAR_WIDTH, 5));
        //#endif
        // The boss name is drawn 10 pixels above the bar
        preview(add("boss_health", (w, h) -> new HudBounds(w / 2 - 91, 2, BAR_WIDTH, 15)),
                VanillaHudElements::drawBossHealth);
        row(StackedRows.HEALTH);
        row(StackedRows.ARMOR);
        row(StackedRows.FOOD);
        row(StackedRows.AIR);
        row(StackedRows.MOUNT_HEALTH);
    }

    private static HudElement add(String part, HudElement.DefaultBoundsProvider bounds) {
        return HudRegistry.register(new HudElement("minecraft:" + part, bounds));
    }

    private static void row(String part) {
        preview(add(part, (w, h) -> StackedRows.getBounds(part, w, h)),
                (draw, box) -> drawIconRow(draw, part, box.x, box.getBottom() - ICON_SIZE));
    }

    /** The sample is drawn where vanilla would draw the element, and moved like the real one. */
    private static HudElement preview(HudElement element, BiConsumer<Draw, HudBounds> sample) {
        element.setPreview((canvas, screenWidth, screenHeight) -> {
            Draw draw = (Draw) canvas;
            draw.push(HudRegistry.getTransform(element, screenWidth, screenHeight));
            sample.accept(draw, element.getDefaultBounds(screenWidth, screenHeight));
            draw.pop();
        });
        return element;
    }

    /** Whether vanilla has something to draw for this part right now. */
    public static boolean isShowing(String part) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) {
            return false;
        }
        boolean survival = mc.gameMode.canHurtPlayer();
        GuiAccessor hud = Compat.hud();
        switch (part) {
            case "item_name":
                return hud.dashboard$toolHighlightTimer() > 0 && !hud.dashboard$lastToolHighlight().isEmpty();
            case "action_bar":
                return hud.dashboard$overlayMessageTime() > 0;
            case "title":
                return hud.dashboard$titleTime() > 0 && hud.dashboard$title() != null;
            case "subtitles":
                return !((SubtitleAccessor) (Object) hud.dashboard$subtitleOverlay()).dashboard$audibleSubtitles()
                        .isEmpty();
            case "scoreboard":
                return getObjective() != null;
            case "achievement":
                return !((ToastAccessor) Compat.toasts()).dashboard$visibleToasts().isEmpty();
            case "chat":
                return isChatShowing();
            case "status_effects":
                return player.getActiveEffects().stream().anyMatch(MobEffectInstance::showIcon);
            case "offhand":
                return !player.getOffhandItem().isEmpty() && mc.gameMode.getPlayerMode() != GameType.SPECTATOR;
            case "experience":
                return mc.gameMode.hasExperience() && player.jumpableVehicle() == null;
            case "experience_level":
                return mc.gameMode.hasExperience() && player.experienceLevel > 0;
            case "jump_bar":
                return player.jumpableVehicle() != null;
            case "boss_health":
                return !((BossOverlayAccessor) (Object) Compat.bossOverlay()).dashboard$events().isEmpty();
            case StackedRows.HEALTH:
                return survival;
            case StackedRows.ARMOR:
                return survival && player.getArmorValue() > 0;
            case StackedRows.AIR:
                return survival && isAirShowing(player);
            case StackedRows.FOOD:
                return survival && mountHearts() == 0;
            case StackedRows.MOUNT_HEALTH:
                return mountHearts() > 0;
            default:
                return true;
        }
    }

    private static boolean isAirShowing(LocalPlayer player) {
        return player.isEyeInFluid(FluidTags.WATER) || player.getAirSupply() < player.getMaxAirSupply();
    }

    /**
     * For the loaders whose HUD does not report how high its rows stack: works it out from the player, once per frame.
     */
    public static void measureRows() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        StackedRows.Vanilla vanilla = new StackedRows.Vanilla();
        vanilla.absorption = Mth.ceil(player.getAbsorptionAmount());
        vanilla.maxHealth = Math.max((float) player.getAttributeValue(Attributes.MAX_HEALTH), Mth.ceil(player.getHealth()));
        vanilla.armor = player.getArmorValue();
        vanilla.mountHearts = mountHearts();
        vanilla.air = isAirShowing(player);
        StackedRows.measureVanilla(vanilla, part -> {
            HudElement element = HudRegistry.getElement("minecraft:" + part);
            return element != null && !HudLayout.isVisible(element);
        });
    }

    /** How many hearts the mount has, counted like vanilla. 0 without a living mount. */
    public static int mountHearts() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !(player.getVehicle() instanceof LivingEntity mount) || !mount.showVehicleHealth()) {
            return 0;
        }
        return Math.min(30, (int) (mount.getMaxHealth() + 0.5f) / 2);
    }

    /** Open, or its newest message has not faded yet. */
    private static boolean isChatShowing() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.chatVisibility().get() == ChatVisiblity.HIDDEN) {
            return false;
        }
        if (Compat.screen() instanceof ChatScreen) {
            return true;
        }
        ChatAccessor chat = (ChatAccessor) (Object) Compat.chat();
        return !chat.dashboard$lines().isEmpty()
                && Compat.guiTicks() - chat.dashboard$lines().get(0).addedTime() < CHAT_FADE_TICKS;
    }

    private static HudBounds getBarBounds(int screenWidth, int screenHeight) {
        return new HudBounds(screenWidth / 2 - 91, screenHeight - 29, BAR_WIDTH, 5);
    }

    /** 59px above the bottom screen border or above the rows of hearts, 14px lower without them (creative). */
    private static HudBounds getItemNameBounds(int screenWidth, int screenHeight) {
        Minecraft mc = Minecraft.getInstance();
        int y = screenHeight - Math.max(StackedRows.getTallest(), 59);
        if (mc.gameMode != null && !mc.gameMode.canHurtPlayer()) {
            y += 14;
        }
        return new HudBounds(screenWidth / 2 - ITEM_NAME_WIDTH / 2, y, ITEM_NAME_WIDTH, ICON_SIZE);
    }

    private static HudBounds getOffhandBounds(int screenWidth, int screenHeight) {
        LocalPlayer player = Minecraft.getInstance().player;
        boolean left = player == null || player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        return new HudBounds(left ? screenWidth / 2 - 120 : screenWidth / 2 + 91, screenHeight - 23, 29, 24);
    }

    private static void drawOffhand(Draw draw, HudBounds box) {
        boolean left = box.x < Hud.screenWidth() / 2;
        draw.offhandSlot(left, Hud.screenWidth(), Hud.screenHeight());
        draw.item(new ItemStack(Items.SHIELD), left ? box.x + 3 : box.x + 10, box.y + 4);
    }

    private static void drawItemName(Draw draw, HudBounds box) {
        String name = new ItemStack(Items.DIAMOND_SWORD).getHoverName().getString();
        draw.centered(name, box.x + box.width / 2, box.y, 0xFFFFFF);
    }

    /** The message while a music disc plays, in its changing color. */
    private static void drawActionBar(Draw draw, HudBounds box) {
        String message = Compat.translate("record.nowPlaying", "C418 - cat");
        float ticks = (System.currentTimeMillis() % 100_000L) / 50f;
        int color = Color.HSBtoRGB(-ticks / 50f, 0.7f, 0.6f) & 0xFFFFFF;
        draw.text(message, box.x + box.width / 2 - Draw.font().width(message) / 2, box.y, color, false);
    }

    private static void drawTitle(Draw draw, HudBounds box) {
        draw.push();
        draw.translate(box.x + box.width / 2, box.y + 40);
        draw.push();
        draw.scale(4);
        draw.centered(Compat.translate("dashboard.preview.title"), 0, -10, 0xFFFFFF);
        draw.pop();
        draw.push();
        draw.scale(2);
        draw.centered(Compat.translate("dashboard.preview.subtitle"), 0, 5, 0xFFFFFF);
        draw.pop();
        draw.pop();
    }

    /** Half the width of the sample subtitles' backing, measured like vanilla. */
    private static int getSubtitleHalfWidth() {
        int width = 0;
        for (String key : SAMPLE_SUBTITLES) {
            width = Math.max(width, Draw.font().width(Compat.translate(key)));
        }
        width += Draw.font().width("<") + Draw.font().width(" ") + Draw.font().width(">") + Draw.font().width(" ");
        return width / 2;
    }

    private static HudBounds getSubtitleBounds(int screenWidth, int screenHeight) {
        int half = getSubtitleHalfWidth();
        int lines = SAMPLE_SUBTITLES.length;
        return new HudBounds(screenWidth - half * 2 - 3, screenHeight - 30 - lines * 10, half * 2 + 2, lines * 10);
    }

    private static void drawSubtitles(Draw draw, HudBounds box) {
        int half = getSubtitleHalfWidth();
        int background = Minecraft.getInstance().options.getBackgroundColor(0.8f);
        for (int i = 0; i < SAMPLE_SUBTITLES.length; i++) {
            int centerX = box.x + half + 1;
            int centerY = box.getBottom() - 5 - i * 10;
            draw.fill(box.x, centerY - 5, box.getRight(), centerY + 5, background);
            draw.centered(Compat.translate(SAMPLE_SUBTITLES[i]), centerX, centerY - 4, 0xFFFFFF);
        }
    }

    /** The objective vanilla shows at the side, or null. */
    private static Objective getObjective() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return null;
        }
        Scoreboard scoreboard = mc.level.getScoreboard();
        Objective objective = null;
        PlayerTeam team = scoreboard.getPlayersTeam(mc.player.getScoreboardName());
        //#if 1.20.1
        if (team != null && team.getColor().getId() >= 0) {
            objective = scoreboard.getDisplayObjective(3 + team.getColor().getId());
        }
        return objective != null ? objective : scoreboard.getDisplayObjective(1);
        //#elif <=26.1.2
        if (team != null && DisplaySlot.teamColorToSlot(team.getColor()) != null) {
            objective = scoreboard.getDisplayObjective(DisplaySlot.teamColorToSlot(team.getColor()));
        }
        return objective != null ? objective : scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        //#else
        if (team != null && team.getColor().isPresent()) {
            objective = scoreboard.getDisplayObjective(team.getColor().get().displaySlot());
        }
        return objective != null ? objective : scoreboard.getDisplayObjective(DisplaySlot.SIDEBAR);
        //#endif
    }

    /** The size vanilla would draw, or three sample lines without a scoreboard. */
    private static HudBounds getScoreboardBounds(int screenWidth, int screenHeight) {
        Objective objective = getObjective();
        int lines;
        int textWidth;
        if (objective != null) {
            Scoreboard scoreboard = objective.getScoreboard();
            textWidth = Draw.font().width(objective.getDisplayName());
            lines = 0;
            //#if 1.20.1
            for (Score score : scoreboard.getPlayerScores(objective)) {
                if (score.getOwner() != null && !score.getOwner().startsWith("#")) {
                    lines++;
                    String name = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(score.getOwner()),
                            Component.literal(score.getOwner())).getString();
                    textWidth = Math.max(textWidth, rowWidth(name + ": §c" + score.getScore()));
                }
            }
            lines = Math.min(lines, 15);
            //#else
            for (PlayerScoreEntry entry : scoreboard.listPlayerScores(objective)) {
                if (!entry.isHidden() && lines < 15) {
                    lines++;
                    Component name = PlayerTeam.formatNameForTeam(scoreboard.getPlayersTeam(entry.owner()),
                            entry.ownerName());
                    int score = Draw.font()
                            .width(entry.formatValue(objective.numberFormatOrDefault(StyledFormat.SIDEBAR_DEFAULT)));
                    textWidth = Math.max(textWidth,
                            Draw.font().width(name) + (score > 0 ? Draw.font().width(": ") + score : 0));
                }
            }
            //#endif
        } else {
            lines = SAMPLE_SCORES.length;
            textWidth = Draw.font().width(Compat.translate("dashboard.preview.scoreboard"));
            for (String line : SAMPLE_SCORES) {
                textWidth = Math.max(textWidth, rowWidth(line));
            }
        }
        int lineHeight = Draw.font().lineHeight;
        int bottom = screenHeight / 2 + lines * lineHeight / 3;
        int height = (lines + 1) * lineHeight + 1;
        return new HudBounds(screenWidth - textWidth - 5, bottom - height, textWidth + 4, height);
    }

    /** A row as vanilla measures it, "Name: 12", or the name alone while the numbers are hidden. */
    private static int rowWidth(String row) {
        return Draw.font().width(
                DashboardConfig.get().scoreboardNumbers ? row : row.substring(0, row.lastIndexOf(": ")));
    }

    private static void drawScoreboard(Draw draw, HudBounds box) {
        Options options = Minecraft.getInstance().options;
        int lineHeight = Draw.font().lineHeight;
        int textLeft = box.x + 2;
        int right = box.getRight();
        String title = Compat.translate("dashboard.preview.scoreboard");
        draw.fill(box.x, box.y, right, box.y + lineHeight, options.getBackgroundColor(0.4f));
        draw.fill(box.x, box.y + lineHeight, right, box.getBottom(), options.getBackgroundColor(0.3f));
        draw.text(title, textLeft + (box.width - 4) / 2 - Draw.font().width(title) / 2, box.y + 1, 0xFFFFFF, false);
        int y = box.y + lineHeight + 1;
        for (String line : SAMPLE_SCORES) {
            int separator = line.lastIndexOf(": ");
            String score = line.substring(separator + 2);
            draw.text(line.substring(0, separator), textLeft, y, 0xFFFFFF, false);
            if (DashboardConfig.get().scoreboardNumbers) {
                draw.text(score, right - Draw.font().width(score), y, 0xFFFFFF, false);
            }
            y += lineHeight;
        }
    }

    /** An advancement popup. */
    private static void drawAchievement(Draw draw, HudBounds box) {
        //#if 1.20.1
        draw.texture(Draw.id("minecraft", "textures/gui/toasts.png"), box.x, box.y, 0, 0, ACHIEVEMENT_WIDTH,
                ACHIEVEMENT_HEIGHT, 256, 256, -1);
        //#else
        draw.sprite("toast/advancement", box.x, box.y, ACHIEVEMENT_WIDTH, ACHIEVEMENT_HEIGHT);
        //#endif
        draw.text(Compat.translate("advancements.toast.task"), box.x + 30, box.y + 7, 0xFFFF00, false);
        draw.text(Compat.translate("advancements.story.mine_stone.title"), box.x + 30, box.y + 18, 0xFFFFFF, false);
        draw.item(new ItemStack(Items.WOODEN_PICKAXE), box.x + 8, box.y + 8);
    }

    private static float getChatScale() {
        return (float) (double) Minecraft.getInstance().options.chatScale().get();
    }

    /** Before the chat scale. */
    private static int getChatTextWidth() {
        Options options = Minecraft.getInstance().options;
        return (int) Math.ceil(ChatComponent.getWidth(options.chatWidth().get()) / getChatScale());
    }

    private static int getChatLineHeight() {
        return (int) (9 * (Minecraft.getInstance().options.chatLineSpacing().get() + 1));
    }

    private static int getChatLineCount() {
        Options options = Minecraft.getInstance().options;
        double height = Math.max(options.chatHeightFocused().get(), options.chatHeightUnfocused().get());
        return ChatComponent.getHeight(height) / getChatLineHeight();
    }

    /** Fits the chat, both open and closed. Vanilla keeps 40 pixels free under it. */
    private static HudBounds getChatBounds(int screenWidth, int screenHeight) {
        float scale = getChatScale();
        int width = (int) Math.ceil((getChatTextWidth() + 12) * scale);
        int height = (int) Math.ceil(getChatLineCount() * getChatLineHeight() * scale);
        int bottom = (int) (Math.floor((screenHeight - 40) / scale) * scale);
        return new HudBounds(0, bottom - height, width, height);
    }

    /** Vanilla join and advancement messages, newest at the bottom, with vanilla's line backgrounds. */
    private static void drawChat(Draw draw, HudBounds box) {
        Options options = Minecraft.getInstance().options;
        int textWidth = getChatTextWidth();
        int lineHeight = getChatLineHeight();
        double spacing = options.chatLineSpacing().get();
        int textDrop = (int) Math.round(8 * (spacing + 1) - 4 * spacing);
        int alpha = (int) (255 * (options.chatOpacity().get() * 0.9 + 0.1));
        int background = (int) (255 * options.textBackgroundOpacity().get()) << 24;
        String advancement = "§a[" + Compat.translate("advancements.story.mine_stone.title") + "]§r";
        String[] messages = { Compat.translate("chat.type.advancement.task", "Alex", advancement),
                "§e" + Compat.translate("multiplayer.player.joined", "Alex"),
                "§e" + Compat.translate("multiplayer.player.joined", "Steve") };
        int count = Math.min(messages.length, getChatLineCount());

        draw.push();
        draw.translate(box.x, box.getBottom());
        draw.scale(getChatScale());
        draw.translate(4, 0);
        for (int i = 0; i < count; i++) {
            int lineBottom = -i * lineHeight;
            draw.fill(-4, lineBottom - lineHeight, textWidth + 8, lineBottom, background);
            String text = Draw.font().plainSubstrByWidth(messages[i], textWidth);
            draw.textShadow(text, 0, lineBottom - textDrop, 0xFFFFFF | alpha << 24);
        }
        draw.pop();
    }

    /** As many icons as there are effects, in up to two rows from the top right, like vanilla. */
    private static HudBounds getEffectBounds(int screenWidth, int screenHeight) {
        LocalPlayer player = Minecraft.getInstance().player;
        int good = 0;
        int bad = 0;
        if (player != null) {
            for (MobEffectInstance effect : player.getActiveEffects()) {
                if (effect.showIcon()) {
                    //#if 1.20.1
                    boolean beneficial = effect.getEffect().isBeneficial();
                    //#else
                    boolean beneficial = effect.getEffect().value().isBeneficial();
                    //#endif
                    if (beneficial) {
                        good++;
                    } else {
                        bad++;
                    }
                }
            }
        }
        if (good + bad == 0) {
            good = 2;
            bad = 1;
        }
        int width = Math.max(good, bad) * EFFECT_STEP;
        return new HudBounds(screenWidth - width, 1, width, bad > 0 ? 26 + EFFECT_SIZE : EFFECT_SIZE);
    }

    private static void drawEffects(Draw draw, HudBounds box) {
        int right = box.getRight();
        drawEffect(draw, "speed", right - EFFECT_STEP, box.y);
        drawEffect(draw, "haste", right - EFFECT_STEP * 2, box.y);
        drawEffect(draw, "poison", right - EFFECT_STEP, box.y + 26);
    }

    private static void drawEffect(Draw draw, String name, int x, int y) {
        //#if 1.20.1
        draw.texture(Draw.id("minecraft", "textures/gui/container/inventory.png"), x, y, 141, 166, EFFECT_SIZE,
                EFFECT_SIZE, 256, 256, -1);
        //#else
        draw.sprite("hud/effect_background", x, y, EFFECT_SIZE, EFFECT_SIZE);
        //#endif
        draw.texture(Draw.id("minecraft", "textures/mob_effect/" + name + ".png"), x + 3, y + 3, 0, 0, 18, 18, 18, 18,
                -1);
    }

    /** The experience or jump bar, two thirds full. */
    private static void drawBar(Draw draw, String bar, int x, int y) {
        int filled = Math.round(BAR_WIDTH * PREVIEW_FILL);
        //#if 1.20.1
        int v = bar.equals("jump") ? 84 : 64;
        draw.texture(Draw.id("minecraft", "textures/gui/icons.png"), x, y, 0, v, BAR_WIDTH, 5, 256, 256, -1);
        draw.texture(Draw.id("minecraft", "textures/gui/icons.png"), x, y, 0, v + 5, filled, 5, 256, 256, -1);
        //#else
        draw.sprite("hud/" + bar + "_bar_background", x, y, BAR_WIDTH, 5);
        draw.spritePart("hud/" + bar + "_bar_progress", BAR_WIDTH, 5, x, y, filled);
        //#endif
    }

    public static void drawLevel(Draw draw, HudBounds box, int level) {
        String text = String.valueOf(level);
        int x = box.x + box.width / 2 - Draw.font().width(text) / 2;
        draw.text(text, x + 1, box.y, 0xFF000000, false);
        draw.text(text, x - 1, box.y, 0xFF000000, false);
        draw.text(text, x, box.y + 1, 0xFF000000, false);
        draw.text(text, x, box.y - 1, 0xFF000000, false);
        draw.text(text, x, box.y, 0x80FF20, false);
    }

    /** A Wither boss bar, two thirds full. */
    private static void drawBossHealth(Draw draw, HudBounds box) {
        draw.centered(Compat.translate("entity.minecraft.wither"), box.x + BAR_WIDTH / 2, box.y, 0xFFFFFF);
        int filled = Math.round(BAR_WIDTH * PREVIEW_FILL);
        int y = box.y + 10;
        //#if 1.20.1
        draw.texture(Draw.id("minecraft", "textures/gui/bars.png"), box.x, y, 0, 50, BAR_WIDTH, 5, 256, 256, -1);
        draw.texture(Draw.id("minecraft", "textures/gui/bars.png"), box.x, y, 0, 55, filled, 5, 256, 256, -1);
        //#else
        draw.sprite("boss_bar/purple_background", box.x, y, BAR_WIDTH, 5);
        draw.spritePart("boss_bar/purple_progress", BAR_WIDTH, 5, box.x, y, filled);
        //#endif
    }

    /** One of the small HUD icons, by its sprite name, or its place on the old icon sheet. */
    private static void drawIcon(Draw draw, String sprite, int u, int v, int x, int y) {
        //#if 1.20.1
        draw.texture(Draw.id("minecraft", "textures/gui/icons.png"), x, y, u, v, ICON_SIZE, ICON_SIZE, 256, 256, -1);
        //#else
        draw.sprite(sprite, x, y, ICON_SIZE, ICON_SIZE);
        //#endif
    }

    /** Ten icons worth two points each, two thirds full. */
    private static void drawIconRow(Draw draw, String part, int left, int y) {
        int points = Math.round(PREVIEW_FILL * 20);
        boolean fromRight = !part.equals(StackedRows.HEALTH) && !part.equals(StackedRows.ARMOR);
        for (int i = 0; i < 10; i++) {
            int x = fromRight ? left + ICON_ROW_WIDTH - ICON_SIZE - i * ICON_STEP : left + i * ICON_STEP;
            boolean full = i * 2 + 2 <= points;
            boolean half = i * 2 + 1 == points;
            switch (part) {
                case StackedRows.HEALTH:
                    drawIcon(draw, "hud/heart/container", 16, 0, x, y);
                    if (full || half) {
                        drawIcon(draw, full ? "hud/heart/full" : "hud/heart/half", full ? 52 : 61, 0, x, y);
                    }
                    break;
                case StackedRows.ARMOR:
                    drawIcon(draw, full ? "hud/armor_full" : half ? "hud/armor_half" : "hud/armor_empty",
                            full ? 34 : half ? 25 : 16, 9, x, y);
                    break;
                case StackedRows.FOOD:
                    drawIcon(draw, "hud/food_empty", 16, 27, x, y);
                    if (full || half) {
                        drawIcon(draw, full ? "hud/food_full" : "hud/food_half", full ? 52 : 61, 27, x, y);
                    }
                    break;
                case StackedRows.AIR:
                    if (full || half) {
                        drawIcon(draw, "hud/air", 16, 18, x, y);
                    }
                    break;
                default:
                    drawIcon(draw, "hud/heart/vehicle_container", 52, 9, x, y);
                    if (full || half) {
                        drawIcon(draw, full ? "hud/heart/vehicle_full" : "hud/heart/vehicle_half", full ? 88 : 97, 9,
                                x, y);
                    }
                    break;
            }
        }
    }
}
