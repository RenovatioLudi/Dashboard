package gtnhqol.dashboard.client;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.mixin.GuiAccessor;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
//#if >=26.4
import net.minecraft.core.registries.BuiltInRegistries;
//#endif

/** Small game calls whose names differ between versions. */
public final class Compat {

    /** Mouse buttons held down while one of our screens is open. */
    public static final Set<Integer> MOUSE_DOWN = new HashSet<>();

    private Compat() {
    }

    public static Screen screen() {
        //#if <=26.1.2
        return Minecraft.getInstance().screen;
        //#else
        return Minecraft.getInstance().gui.screen();
        //#endif
    }

    public static void setScreen(Screen screen) {
        //#if <=26.1.2
        Minecraft.getInstance().setScreen(screen);
        //#else
        Minecraft.getInstance().gui.setScreen(screen);
        //#endif
    }

    public static ChatComponent chat() {
        //#if <=26.1.2
        return Minecraft.getInstance().gui.getChat();
        //#else
        return Minecraft.getInstance().gui.hud.getChat();
        //#endif
    }

    public static int guiTicks() {
        //#if <=26.1.2
        return Minecraft.getInstance().gui.getGuiTicks();
        //#else
        return Minecraft.getInstance().gui.hud.getGuiTicks();
        //#endif
    }

    public static GuiAccessor hud() {
        //#if <=26.1.2
        return (GuiAccessor) (Object) Minecraft.getInstance().gui;
        //#else
        return (GuiAccessor) (Object) Minecraft.getInstance().gui.hud;
        //#endif
    }

    public static BossHealthOverlay bossOverlay() {
        //#if <=26.1.2
        return Minecraft.getInstance().gui.getBossOverlay();
        //#else
        return Minecraft.getInstance().gui.hud.getBossOverlay();
        //#endif
    }

    public static Object toasts() {
        //#if <=1.21.1
        return Minecraft.getInstance().getToasts();
        //#elif 26.1.2
        return Minecraft.getInstance().getToastManager();
        //#else
        return Minecraft.getInstance().gui.toastManager();
        //#endif
    }

    /** A message above the hotbar, like the ones for jukeboxes. */
    public static void actionBar(String text) {
        //#if <=26.1.2
        Minecraft.getInstance().gui.setOverlayMessage(Component.literal(text), false);
        //#else
        Minecraft.getInstance().gui.hud.setOverlayMessage(Component.literal(text), false);
        //#endif
    }

    public static int guiScale() {
        return (int) Minecraft.getInstance().getWindow().getGuiScale();
    }

    private static InputConstants.Key boundKey(KeyMapping mapping) {
        String saved = mapping.saveString();
        // NeoForge 26.4 puts the modifier after a colon, as in "key.keyboard.r:CONTROL"
        int modifier = saved.indexOf(':');
        return InputConstants.getKey(modifier < 0 ? saved : saved.substring(0, modifier));
    }

    /** Reads the key itself, since key mappings do not update while a screen is open. */
    public static boolean isHeld(KeyMapping mapping) {
        if (mapping.isUnbound()) {
            return false;
        }
        InputConstants.Key key = boundKey(mapping);
        if (key.getType() == InputConstants.Type.MOUSE) {
            return MOUSE_DOWN.contains(key.getValue());
        }
        //#if <=1.21.1
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue());
        //#elif <=26.2
        return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key.getValue());
        //#else
        return InputConstants.isKeyDown(key.getValue());
        //#endif
    }

    /**
     * Whether the held key is the modifier the other key is bound with, as Ctrl in a Reset bound to Ctrl+R. It then
     * belongs to that key, and does not count as held by itself.
     */
    public static boolean isModifierOf(KeyMapping held, KeyMapping combo) {
        if (held.isUnbound()) {
            return false;
        }
        int key = boundKey(held).getValue();
        return switch (Keys.modifierOf.apply(combo)) {
            case "CONTROL", "CONTROL_OR_COMMAND" -> key == InputConstants.KEY_LCONTROL || key == InputConstants.KEY_RCONTROL;
            case "SHIFT" -> key == InputConstants.KEY_LSHIFT || key == InputConstants.KEY_RSHIFT;
            case "ALT" -> key == InputConstants.KEY_LALT || key == InputConstants.KEY_RALT;
            default -> false;
        };
    }

    /** Which frame of an animated texture to show now, at vanilla's usual one a tick. */
    public static int animationFrame(int frames) {
        return (int) (System.currentTimeMillis() / 50 % frames);
    }

    public static String translate(String key, Object... args) {
        return I18n.get(key, args);
    }

    /** The bound key, so texts stay right when the player changes it. */
    public static String keyName(KeyMapping mapping) {
        if (mapping.isUnbound()) {
            return translate("dashboard.editor.element_tooltip.key_not_set");
        }
        return mapping.getTranslatedKeyMessage().getString();
    }

    public static boolean isShiftDown() {
        //#if <=1.21.1
        return net.minecraft.client.gui.screens.Screen.hasShiftDown();
        //#else
        return Minecraft.getInstance().hasShiftDown();
        //#endif
    }

    public static void playClick() {
        //#if <=26.3
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
        //#else
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F, 0.25F));
        //#endif
    }

    public static void playVillager(float pitch) {
        //#if <=26.3
        Minecraft.getInstance().getSoundManager()
                .play(SimpleSoundInstance.forUI(SoundEvents.VILLAGER_AMBIENT, pitch));
        //#else
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(
                BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.VILLAGER_AMBIENT), pitch, 0.25F));
        //#endif
    }

    /** True while F1 hides the HUD. */
    public static boolean isHudHidden() {
        //#if <=26.1.2
        return Minecraft.getInstance().options.hideGui;
        //#else
        return Minecraft.getInstance().gui.hud.isHidden();
        //#endif
    }

    /** Ticks left of the pause after being hurt, which vanilla's hearts blink during. */
    public static int hurtCooldown(LivingEntity entity) {
        //#if <=26.2
        return entity.invulnerableTime;
        //#else
        return entity.damageCooldownTime;
        //#endif
    }
}
