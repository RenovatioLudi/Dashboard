package gtnhqol.dashboard.client.sheep;

import gtnhqol.dashboard.client.Colors;
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.hud.DashboardConfig;
import gtnhqol.dashboard.server.DashboardNetwork;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#endif

/**
 * Sheep jump over a fence while you lie in bed. With Dashboard on the server you only fall asleep once you press the
 * button or counted them all, elsewhere they show until the night is skipped as usual.
 */
public final class CountingSheep {

    private static final int BUTTON_WIDTH = 200;
    /** Right above vanilla's Leave Bed button. */
    private static final int BUTTON_BOTTOM = 64;

    private static final float BLOCKS_PER_SCREEN_HEIGHT = 8;
    private static final float GROUND_HEIGHT = 0.6f;
    private static final float COUNTER_BLOCKS_ABOVE_GROUND = 3.5f;
    private static final float TEXT_SCALE = 2;
    private static final float TEXT_LINE_HEIGHT = 22;

    private static final float FIRST_JUMP_SECONDS = 4;
    private static final float SECONDS_BETWEEN_SHEEP = 2;
    private static final float BLOCKS_PER_SECOND = 2.5f;
    private static final float JUMP_HEIGHT = 1.4f;
    /** From the fence to where a sheep takes off or lands, in blocks. */
    private static final float JUMP_REACH = 1.5f;
    private static final float JUMP_TILT = 20;
    private static final int WHITE = 0;
    private static final int WOOL_COLORS = 16;
    /** One in this many sheep is a baby. */
    private static final int BABY_RARITY = 10;
    /** One in this many sheep is rainbow, and one in this many upside down. */
    private static final int SPECIAL_RARITY = 40;
    private static final String RAINBOW_NAME = "jeb_";
    private static final String UPSIDE_DOWN_NAME = "Dinnerbone";
    private static final int TICKS_PER_SECOND = 20;

    /** After this many you fall asleep on your own. */
    private static final int SHEEP_COUNT = 100;
    private static final float LAST_LANDING_SECONDS =
            (SHEEP_COUNT - 1) * SECONDS_BETWEEN_SHEEP + JUMP_REACH / BLOCKS_PER_SECOND;
    private static final float MESSAGE_SECONDS = 3;

    /** The in-bed screen the chance was rolled for, to tell a new one from a resize. */
    private static Screen rolledFor;
    private static boolean comingTonight;
    private static Flock flock;
    private static Button sleepButton;
    private static boolean stayingAwake;
    /** The button was clicked, which took the typing from the chat box. */
    private static boolean buttonClicked;

    private CountingSheep() {
    }

    /** The in-bed screen opened or was resized. A new count each night, if they come at all. */
    public static void onBedScreen(Screen screen, Consumer<Button> add) {
        if (screen != rolledFor) {
            rolledFor = screen;
            if (flock == null) {
                DashboardConfig config = DashboardConfig.get();
                comingTonight = config.countingSheep && Math.random() * 100 < config.countingSheepChance;
            }
        }
        sleepButton = null;
        if (!comingTonight) {
            return;
        }
        boolean canStayAwake = DashboardNetwork.canStayAwake.getAsBoolean();
        if (flock == null) {
            flock = new Flock();
            if (canStayAwake) {
                setStayingAwake(true);
            }
        }
        if (canStayAwake) {
            sleepButton = Button.builder(Component.translatable("dashboard.counting_sheep.sleep"),
                    button -> {
                        goToSleep();
                        buttonClicked = true;
                    })
                    .bounds((screen.width - BUTTON_WIDTH) / 2, screen.height - BUTTON_BOTTOM, BUTTON_WIDTH, 20)
                    .build();
            sleepButton.active = stayingAwake;
            add.accept(sleepButton);
        }
    }

    /** Before the in-bed screen draws, so its buttons stay on top. */
    public static void draw(Draw draw, int width, int height) {
        if (flock == null) {
            return;
        }
        if (buttonClicked) {
            // Here and not on the click, after which the game still hands the button the focus
            buttonClicked = false;
            typeInChatAgain();
        }
        flock.draw(draw, width, height);
        if (stayingAwake && flock.isDone()) {
            goToSleep();
        }
    }
    //#if <=1.21.1

    /** With the chat turned off, the in-bed screen only draws its own Leave Bed button. */
    public static void drawButtonAlone(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (sleepButton != null) {
            sleepButton.render(graphics, mouseX, mouseY, partialTick);
        }
    }
    //#endif

    /** Called at the end of every client tick: the count ends when you get up. */
    public static void tick() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (rolledFor != null && (player == null || !player.isSleeping())) {
            // No old world kept in memory by the sheep
            rolledFor = null;
            flock = null;
            sleepButton = null;
            comingTonight = false;
            stayingAwake = false;
            buttonClicked = false;
        }
    }

    public static boolean isCounting() {
        return flock != null;
    }

    /** So you can still chat while you wait for others to lie down. */
    private static void typeInChatAgain() {
        for (GuiEventListener child : rolledFor.children()) {
            if (child instanceof EditBox chatBox) {
                rolledFor.setFocused(chatBox);
            }
        }
    }

    private static void goToSleep() {
        setStayingAwake(false);
        if (sleepButton != null) {
            sleepButton.active = false;
        }
    }

    private static void setStayingAwake(boolean stayAwake) {
        stayingAwake = stayAwake;
        DashboardNetwork.sendStayAwake.accept(new DashboardNetwork.Awake(stayAwake));
    }

    /** Everything follows from the time in bed: where each sheep is and how many jumped. */
    private static final class Flock {

        private final long startMillis = now();
        private final SheepScene scene = new SheepScene();
        private final Random random = new Random();
        private final List<Look> looks = new ArrayList<>();
        /** How many sheep already made their sound. */
        private int heard;

        private void draw(Draw draw, int width, int height) {
            float blockSize = height / BLOCKS_PER_SCREEN_HEIGHT;
            float groundY = height * GROUND_HEIGHT;
            float sinceFirstJump = secondsSinceFirstJump();
            // One more block, so sheep come and go past the edge of the screen
            float secondsToEdge = (width / 2f / blockSize + 1) / BLOCKS_PER_SECOND;

            int first = Math.max(0, Mth.ceil((sinceFirstJump - secondsToEdge) / SECONDS_BETWEEN_SHEEP));
            int end = countSheep(sinceFirstJump + secondsToEdge);
            List<Jumper> jumpers = new ArrayList<>();
            for (int index = first; index < end; index++) {
                float x = (sinceFirstJump - index * SECONDS_BETWEEN_SHEEP) * BLOCKS_PER_SECOND;
                float jump = Math.max(-1, Math.min(x / JUMP_REACH, 1));
                // In the air, nose up going over and down coming back
                float tilt = Math.abs(jump) < 1 ? -JUMP_TILT * jump : 0;
                jumpers.add(new Jumper(looks(index), x, JUMP_HEIGHT * (1 - jump * jump), tilt));
            }
            // Rainbow sheep change color with their age
            int age = (int) ((sinceFirstJump + FIRST_JUMP_SECONDS) * TICKS_PER_SECOND);
            scene.draw(draw, width, height, groundY, blockSize, age, jumpers);

            float textY = groundY - COUNTER_BLOCKS_ABOVE_GROUND * blockSize;
            int jumped = countSheep(sinceFirstJump);
            if (jumped > 0) {
                centered(draw, Component.translatable("dashboard.counting_sheep.counter", jumped), width / 2f, textY);
            }
            if (sinceFirstJump >= LAST_LANDING_SECONDS) {
                centered(draw, Component.translatable("dashboard.counting_sheep.enough"), width / 2f,
                        textY + TEXT_LINE_HEIGHT);
            }

            int takenOff = countSheep(sinceFirstJump + JUMP_REACH / BLOCKS_PER_SECOND);
            if (takenOff > heard) {
                heard = takenOff;
                playSheepSound(looks(takenOff - 1).baby());
            }
        }

        private float secondsSinceFirstJump() {
            return (now() - startMillis) / 1000f - FIRST_JUMP_SECONDS;
        }

        /** Once the last one landed and there was time to read the message. */
        private boolean isDone() {
            return secondsSinceFirstJump() >= LAST_LANDING_SECONDS + MESSAGE_SECONDS;
        }

        private static long now() {
            return System.nanoTime() / 1_000_000;
        }

        private static int countSheep(float sinceFirst) {
            return Math.max(0, Math.min(Mth.floor(sinceFirst / SECONDS_BETWEEN_SHEEP) + 1, SHEEP_COUNT));
        }

        /** Pitched a bit differently each time and higher for babies, like sheep in the world. */
        private void playSheepSound(boolean baby) {
            float pitch = (baby ? 1.5f : 1) + (random.nextFloat() - random.nextFloat()) * 0.2f;
            Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(
                    Draw.id("minecraft", "entity.sheep.ambient"), SoundSource.NEUTRAL, 0.25f, pitch,
                    SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }

        private Look looks(int index) {
            while (looks.size() <= index) {
                looks.add(Look.random(random));
            }
            return looks.get(index);
        }

        private static void centered(Draw draw, Component text, float centerX, float y) {
            draw.push();
            draw.translate(centerX - Draw.font().width(text) * TEXT_SCALE / 2, y);
            draw.scale(TEXT_SCALE);
            draw.text(text, 0, 0, Colors.TEXT, true);
            draw.pop();
        }
    }

    /** Half of the sheep are white, the others any color. Some are babies, and rarely one is rainbow or upside down. */
    record Look(boolean baby, int color, String name) {

        private static Look random(Random random) {
            boolean baby = random.nextInt(BABY_RARITY) == 0;
            int color = random.nextBoolean() ? WHITE : 1 + random.nextInt(WOOL_COLORS - 1);
            // A name Minecraft draws in a special way, for a few
            String name = switch (random.nextInt(SPECIAL_RARITY)) {
                case 0 -> RAINBOW_NAME;
                case 1 -> UPSIDE_DOWN_NAME;
                default -> null;
            };
            return new Look(baby, color, name);
        }
    }

    /** One sheep on the screen, x and y in blocks from the fence's foot, tilted by so many degrees. */
    record Jumper(Look look, float x, float y, float tilt) {
    }
}
