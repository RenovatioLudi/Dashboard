package gtnhqol.dashboard.client.gui;

import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.client.Compat;
import gtnhqol.dashboard.client.Draw;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//#if <=26.2
import org.lwjgl.glfw.GLFW;
//#endif
//#if <=1.21.1
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.input.InputQuirks;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif

/** A screen with the same drawing and input methods on every version. Draws no background, the HUD shows through. */
public abstract class DashboardScreen extends Screen {

    /** Widgets get the event as the game gave it. */
    //#if <=1.21.1
    private int keyCode;
    private int scanCode;
    private int modifiers;
    private double clickX;
    private double clickY;
    private int clickButton;
    private char typed;
    //#else
    private KeyEvent keyEvent;
    private MouseButtonEvent mouseEvent;
    private CharacterEvent characterEvent;
    //#endif

    //#if >=26.1.2
    private boolean textWanted;
    //#endif
    private final Set<Integer> heldKeys = new HashSet<>();
    private boolean repeat;
    protected int mouseX;
    protected int mouseY;

    protected DashboardScreen() {
        super(Component.translatable("dashboard.editor.title"));
    }

    protected abstract void draw(Draw draw, int mouseX, int mouseY, float partialTick);

    protected void click(int mouseX, int mouseY, int button) {
    }

    protected void release(int button) {
    }

    /** direction is 1 for up, -1 for down. */
    protected void wheel(int mouseX, int mouseY, int direction) {
    }

    /** True when handled, otherwise Escape closes the screen. */
    protected boolean key() {
        return false;
    }

    protected void typed() {
    }

    /** The typed character, in typed(). */
    protected String typedText() {
        //#if <=1.21.1
        return String.valueOf(typed);
        //#else
        return characterEvent.codepointAsString();
        //#endif
    }

    /**
     * For screens with their own text boxes, every frame. Since 26.1 the game only sends typed characters while
     * something asks for text. The game's own text boxes ask by themselves.
     */
    protected void wantText(boolean wanted) {
        //#if >=26.1.2
        if (wanted != textWanted) {
            textWanted = wanted;
            minecraft.onTextInputFocusChange(this, wanted);
        }
        //#endif
    }

    protected boolean isLeft(int button) {
        return button == InputConstants.MOUSE_BUTTON_LEFT;
    }

    protected boolean isRight(int button) {
        return button == InputConstants.MOUSE_BUTTON_RIGHT;
    }

    protected boolean isMiddle(int button) {
        return button == InputConstants.MOUSE_BUTTON_MIDDLE;
    }

    protected boolean isMouseDown(int button) {
        return Compat.MOUSE_DOWN.contains(button);
    }

    /** The current key press, in key(). */
    protected boolean pressed(KeyMapping mapping) {
        //#if <=1.21.1
        return !mapping.isUnbound() && mapping.matches(keyCode, scanCode);
        //#else
        return !mapping.isUnbound() && mapping.matches(keyEvent);
        //#endif
    }

    protected int keyCode() {
        //#if <=1.21.1
        return keyCode;
        //#else
        return keyEvent.key();
        //#endif
    }

    /**
     * The key of the current press for a Ctrl shortcut: a letter is the one the player's keyboard layout has on that
     * key, so undo is on the key marked Z everywhere, as in 1.7.10.
     */
    protected int shortcutKey() {
        //#if <=1.21.1
        String name = GLFW.glfwGetKeyName(keyCode, scanCode);
        //#elif <=26.2
        String name = GLFW.glfwGetKeyName(keyEvent.key(), keyEvent.scancode());
        //#else
        int code = keyEvent.shortcutKey();
        String name = code >= 'a' && code <= 'z' ? String.valueOf((char) code) : null;
        //#endif
        if (name != null && name.length() == 1) {
            char letter = Character.toLowerCase(name.charAt(0));
            if (letter >= 'a' && letter <= 'z') {
                return InputConstants.KEY_A + letter - 'a';
            }
        }
        return keyCode();
    }

    /** True when the current key press is the key repeating while held. */
    protected boolean isRepeat() {
        return repeat;
    }

    /** Ctrl, or Cmd on a Mac. */
    protected boolean control() {
        //#if <=1.21.1
        return Screen.hasControlDown();
        //#elif <=26.2
        if (InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY) {
            return InputConstants.isKeyDown(minecraft.getWindow(), InputConstants.KEY_LSUPER)
                    || InputConstants.isKeyDown(minecraft.getWindow(), InputConstants.KEY_RSUPER);
        }
        return minecraft.hasControlDown();
        //#else
        if (InputQuirks.REPLACE_CTRL_KEY_WITH_CMD_KEY) {
            return InputConstants.isKeyDown(InputConstants.KEY_LGUI) || InputConstants.isKeyDown(InputConstants.KEY_RGUI);
        }
        return minecraft.hasControlDown();
        //#endif
    }

    /** AltGr counts as Ctrl and Alt, so shortcuts leave it alone. */
    protected boolean alt() {
        //#if <=1.21.1
        return Screen.hasAltDown();
        //#else
        return minecraft.hasAltDown();
        //#endif
    }

    protected boolean shift() {
        //#if <=1.21.1
        return Screen.hasShiftDown();
        //#else
        return minecraft.hasShiftDown();
        //#endif
    }

    protected void clickWidget(EditBox box) {
        //#if <=1.21.1
        box.setFocused(box.mouseClicked(clickX, clickY, clickButton));
        //#else
        box.setFocused(box.mouseClicked(mouseEvent, false));
        //#endif
    }

    /** Sends the current key press to the text box. */
    protected void keyWidget(EditBox box) {
        //#if <=1.21.1
        box.keyPressed(keyCode, scanCode, modifiers);
        //#else
        box.keyPressed(keyEvent);
        //#endif
    }

    protected void typeWidget(EditBox box) {
        //#if <=1.21.1
        box.charTyped(typed, modifiers);
        //#else
        box.charTyped(characterEvent);
        //#endif
    }

    /** 26.4 takes the mouse from the screen being drawn. */
    public static void renderWidget(Draw draw, AbstractWidget widget, int mouseX, int mouseY, float partialTick) {
        //#if <=1.21.1
        widget.render(draw.graphics(), mouseX, mouseY, partialTick);
        //#elif <=26.3
        widget.extractRenderState(draw.graphics(), mouseX, mouseY, partialTick);
        //#else
        widget.extractRenderState(draw.graphics());
        //#endif
    }

    private void renderAll(Draw draw, int x, int y, float partialTick) {
        mouseX = x;
        mouseY = y;
        draw(draw, x, y, partialTick);
    }

    private void clicked(double x, double y, int button) {
        Compat.MOUSE_DOWN.add(button);
        mouseX = (int) x;
        mouseY = (int) y;
        click(mouseX, mouseY, button);
    }

    private void released(int button) {
        Compat.MOUSE_DOWN.remove(button);
        release(button);
    }

    private boolean keyDown() {
        repeat = !heldKeys.add(keyCode());
        if (key()) {
            return true;
        }
        if (keyCode() == InputConstants.KEY_ESCAPE) {
            onClose();
        }
        return true;
    }

    @Override
    public void removed() {
        wantText(false);
        heldKeys.clear();
        Compat.MOUSE_DOWN.clear();
    }

    //#if <=1.21.1
    @Override
    public void render(GuiGraphics graphics, int x, int y, float partialTick) {
        renderAll(new Draw(graphics), x, y, partialTick);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        clickX = x;
        clickY = y;
        clickButton = button;
        clicked(x, y, button);
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        released(button);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        keyCode = key;
        scanCode = scan;
        modifiers = mods;
        return keyDown();
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        heldKeys.remove(key);
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        typed = c;
        modifiers = mods;
        typed();
        return true;
    }
    //#else
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        mouseEvent = event;
        clicked(event.x(), event.y(), event.button());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        released(event.button());
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        keyEvent = event;
        return keyDown();
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        heldKeys.remove(event.key());
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        characterEvent = event;
        typed();
        return true;
    }
    //#endif

    //#if 26.1.2 26.2 26.3
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
        renderAll(new Draw(graphics), x, y, partialTick);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int x, int y, float partialTick) {
    }
    //#elif >=26.4
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        renderAll(new Draw(graphics), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
    }
    //#endif

    //#if 1.20.1
    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        if (amount != 0) {
            wheel((int) x, (int) y, amount > 0 ? 1 : -1);
        }
        return true;
    }
    //#else
    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        // Shift turns the wheel sideways on some systems
        double amount = scrollY != 0 ? scrollY : scrollX;
        if (amount != 0) {
            wheel((int) x, (int) y, amount > 0 ? 1 : -1);
        }
        return true;
    }
    //#endif
}
