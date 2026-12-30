package gtnhqol.dashboard.client;

import net.minecraft.client.Minecraft;
//#if >=26.1.2
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.TextAlignment;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;
import net.minecraft.util.FormattedCharSequence;
//#endif

/** Whether the mouse is on the text of a chat message, where the chat now is. */
final class ChatText {

    private ChatText() {
    }

    static boolean isUnder(double mouseX, double mouseY) {
        //#if <=1.21.1
        // The chat mixin moves the mouse back to where the chat was
        return Compat.chat().getClickedComponentStyleAt(mouseX, mouseY) != null;
        //#else
        Finder finder = new Finder((int) Math.floor(Hud.chatX(mouseX)), (int) Math.floor(Hud.chatY(mouseY)));
        Compat.chat().captureClickableText(finder, Hud.screenHeight(), Compat.guiTicks(),
                ChatComponent.DisplayMode.FOREGROUND);
        return finder.found;
        //#endif
    }
    //#if >=26.1.2

    /** Like the game's own click finder, but plain text counts too. */
    private static final class Finder implements ActiveTextCollector {

        private final int x;
        private final int y;
        private final ClickableStyleFinder parameters;
        private boolean found;

        private Finder(int x, int y) {
            this.x = x;
            this.y = y;
            parameters = new ClickableStyleFinder(Minecraft.getInstance().font, x, y);
        }

        @Override
        public Parameters defaultParameters() {
            return parameters.defaultParameters();
        }

        @Override
        public void defaultParameters(Parameters changed) {
            parameters.defaultParameters(changed);
        }

        @Override
        public void accept(TextAlignment alignment, int textX, int textY, Parameters drawn, FormattedCharSequence text) {
            GuiTextRenderState state = new GuiTextRenderState(Minecraft.getInstance().font, text, drawn.pose(),
                    alignment.calculateLeft(textX, Minecraft.getInstance().font, text), textY,
                    ARGB.white(drawn.opacity()), 0, true, true, drawn.scissor());
            ActiveTextCollector.findElementUnderCursor(state, x, y, style -> found = true);
        }

        @Override
        public void acceptScrolling(Component text, int centerX, int left, int right, int top, int bottom,
                Parameters drawn) {
            // Chat does not scroll its lines sideways
        }
    }
    //#endif
}
