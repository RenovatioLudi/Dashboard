package gtnhqol.dashboard.client;

import gtnhqol.dashboard.hud.Canvas;
import gtnhqol.dashboard.hud.HudBounds;
import gtnhqol.dashboard.hud.HudRegistry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
//#if <=1.21.1
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
//#elif <=26.3
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;
//#endif
//#if 26.1.2 26.2
import com.mojang.blaze3d.pipeline.RenderPipeline;
//#elif 26.3
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
//#endif

/** The game's GUI drawing, under one name on every version. */
public final class Draw implements Canvas {
    //#if 26.1.2 26.2 26.3

    private static final RenderPipeline TEXTURED = RenderPipelines.GUI_TEXTURED;
    private static final RenderPipeline INVERTED = RenderPipelines.CROSSHAIR;
    //#elif >=26.4

    private static final GuiPipeline TEXTURED = GuiPipeline.TEXTURED;
    private static final GuiPipeline INVERTED = GuiPipeline.CROSSHAIR;
    //#endif

    private static final int EFFECT_BOX_WIDTH = 120;
    private static final int EFFECT_BOX_HEIGHT = 32;
    private static final int EFFECT_BOX_EDGE = 4;
    private static final int EFFECT_BOX_MIDDLE_U = 40;
    private static final int EFFECT_BOX_MIDDLE_WIDTH = 60;
    /** A made up texture size for region, fine enough for any zoom. */
    private static final int REGION_UNITS = 1 << 16;

    //#if <=1.21.1
    private final GuiGraphics g;

    public Draw(GuiGraphics g) {
        this.g = g;
    }

    public GuiGraphics graphics() {
        return g;
    }
    //#else
    private final GuiGraphicsExtractor g;

    public Draw(GuiGraphicsExtractor g) {
        this.g = g;
    }

    public GuiGraphicsExtractor graphics() {
        return g;
    }
    //#endif

    //#if 1.20.1
    public static ResourceLocation id(String namespace, String path) {
        return new ResourceLocation(namespace, path);
    }
    //#elif 1.21.1
    public static ResourceLocation id(String namespace, String path) {
        return ResourceLocation.fromNamespaceAndPath(namespace, path);
    }
    //#else
    public static Identifier id(String namespace, String path) {
        return Identifier.fromNamespaceAndPath(namespace, path);
    }
    //#endif

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public void fill(int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y1, color);
    }

    /** Like the old game, a color without alpha is solid. */
    private static int opaque(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }

    public void text(String text, int x, int y, int color, boolean shadow) {
        //#if <=1.21.1
        g.drawString(font(), text, x, y, opaque(color), shadow);
        //#else
        g.text(font(), text, x, y, opaque(color), shadow);
        //#endif
    }

    /** Text that carries its own colors and styles; color is for the parts without one. */
    public void text(Component text, int x, int y, int color, boolean shadow) {
        //#if <=1.21.1
        g.drawString(font(), text, x, y, opaque(color), shadow);
        //#else
        g.text(font(), text, x, y, opaque(color), shadow);
        //#endif
    }

    /** Marks a text field's selection, like the game's own text fields. */
    public void selection(int x0, int y0, int x1, int y1) {
        //#if <=1.21.1
        g.fill(RenderType.guiTextHighlight(), x0, y0, x1, y1, 0xFF0000FF);
        //#else
        g.textHighlight(x0, y0, x1, y1, true);
        //#endif
    }

    public void textShadow(String text, int x, int y, int color) {
        text(text, x, y, color, true);
    }

    public void centered(String text, int centerX, int y, int color) {
        textShadow(text, centerX - font().width(text) / 2, y, color);
    }

    public void push() {
        //#if <=1.21.1
        g.pose().pushPose();
        //#else
        g.pose().pushMatrix();
        //#endif
    }

    public void pop() {
        //#if <=1.21.1
        g.pose().popPose();
        //#else
        g.pose().popMatrix();
        //#endif
    }

    public void translate(float x, float y) {
        //#if <=1.21.1
        g.pose().translate(x, y, 0);
        //#else
        g.pose().translate(x, y);
        //#endif
    }

    public void scale(float scale) {
        //#if <=1.21.1
        g.pose().scale(scale, scale, 1);
        //#else
        g.pose().scale(scale, scale);
        //#endif
    }

    public void scale(float x, float y) {
        //#if <=1.21.1
        g.pose().scale(x, y, 1);
        //#else
        g.pose().scale(x, y);
        //#endif
    }

    public void rotate(float radians) {
        //#if <=1.21.1
        g.pose().mulPose(Axis.ZP.rotation(radians));
        //#else
        g.pose().rotate(radians);
        //#endif
    }

    /** Whether the pose neither moves nor resizes anything across the screen. */
    public boolean isPoseReset() {
        //#if <=1.21.1
        var pose = g.pose().last().pose();
        return pose.m00() == 1 && pose.m11() == 1 && pose.m30() == 0 && pose.m31() == 0;
        //#else
        var pose = g.pose();
        return pose.m00() == 1 && pose.m11() == 1 && pose.m20() == 0 && pose.m21() == 0;
        //#endif
    }

    /** Pushes the matrix and applies the element's move. Always pair with pop. */
    public void push(HudRegistry.Transform transform) {
        push();
        apply(transform);
    }

    public void apply(HudRegistry.Transform transform) {
        if (transform == HudRegistry.Transform.NONE) {
            return;
        }
        translate(transform.x, transform.y);
        if (transform.scale != 1) {
            scale(transform.scale);
        }
        if (transform.backX != 0 || transform.backY != 0) {
            translate(transform.backX, transform.backY);
        }
    }

    /** Everything drawn after this covers what was drawn before, items included. Pair with endLayer. */
    public void startLayer() {
        //#if <=1.21.1
        g.flush();
        g.pose().pushPose();
        g.pose().translate(0, 0, 300);
        //#else
        g.nextStratum();
        g.pose().pushMatrix();
        //#endif
    }

    public void endLayer() {
        pop();
    }

    /** A line between two points, in GUI pixels, thickness given in screen pixels. Dashed in pieces of 8. */
    public void line(float x0, float y0, float x1, float y1, float screenThickness, int color, boolean dashed) {
        float guiScale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        float length = (float) Math.hypot(x1 - x0, y1 - y0) * guiScale;
        push();
        translate(x0, y0);
        rotate((float) Math.atan2(y1 - y0, x1 - x0));
        scale(1 / guiScale);
        int thickness = Math.max(1, Math.round(screenThickness));
        int top = -thickness / 2;
        int end = Math.round(length);
        if (dashed) {
            // Like the old stipple pattern: half on, half off, pieces of two GUI scales per bit
            int dash = Math.max(1, Math.round(guiScale * 2)) * 8;
            for (int start = 0; start < end; start += dash * 2) {
                fill(start, top, Math.min(end, start + dash), top + thickness, color);
            }
        } else {
            fill(0, top, end, top + thickness, color);
        }
        pop();
    }

    /** A 1 px frame just outside the bounds. */
    public void outline(HudBounds bounds, int color) {
        fill(bounds.x - 1, bounds.y - 1, bounds.getRight() + 1, bounds.y, color);
        fill(bounds.x - 1, bounds.getBottom(), bounds.getRight() + 1, bounds.getBottom() + 1, color);
        fill(bounds.x - 1, bounds.y, bounds.x, bounds.getBottom(), color);
        fill(bounds.getRight(), bounds.y, bounds.getRight() + 1, bounds.getBottom(), color);
    }

    /** Part of a texture file, at one texture pixel per GUI pixel, tinted with an ARGB color. */
    //#if <=1.21.1
    public void texture(ResourceLocation texture, int x, int y, int u, int v, int width, int height,
            int textureWidth, int textureHeight, int tint) {
        RenderSystem.enableBlend();
        g.setColor((tint >> 16 & 0xFF) / 255f, (tint >> 8 & 0xFF) / 255f, (tint & 0xFF) / 255f, (tint >>> 24) / 255f);
        g.blit(texture, x, y, (float) u, (float) v, width, height, textureWidth, textureHeight);
        g.setColor(1, 1, 1, 1);
    }
    //#else
    public void texture(Identifier texture, int x, int y, int u, int v, int width, int height,
            int textureWidth, int textureHeight, int tint) {
        g.blit(TEXTURED, texture, x, y, u, v, width, height, textureWidth, textureHeight, tint);
    }
    //#endif

    //#if 1.21.1
    /** A sprite of the HUD atlas. */
    public void sprite(String name, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        g.blitSprite(id("minecraft", name), x, y, width, height);
    }

    /** The left part of a sprite, like a filling bar. */
    public void spritePart(String name, int fullWidth, int fullHeight, int x, int y, int width) {
        RenderSystem.enableBlend();
        g.blitSprite(id("minecraft", name), fullWidth, fullHeight, 0, 0, x, y, width, fullHeight);
    }
    //#elif >=26.1.2
    public void sprite(String name, int x, int y, int width, int height) {
        g.blitSprite(TEXTURED, id("minecraft", name), x, y, width, height);
    }

    public void spritePart(String name, int fullWidth, int fullHeight, int x, int y, int width) {
        g.blitSprite(TEXTURED, id("minecraft", name), fullWidth, fullHeight, 0, 0, x, y, width,
                fullHeight);
    }
    //#endif

    /** A part of a square texture sheet, optionally mirrored left to right. */
    //#if <=1.21.1
    public void sheet(ResourceLocation texture, int x, int y, int u, int v, int width, int height, int sheetSize,
            boolean mirrored) {
        RenderSystem.enableBlend();
        g.blit(texture, x, y, width, height, mirrored ? u + width : u, v, mirrored ? -width : width, height, sheetSize,
                sheetSize);
    }
    //#else
    public void sheet(Identifier texture, int x, int y, int u, int v, int width, int height, int sheetSize,
            boolean mirrored) {
        g.blit(TEXTURED, texture, x, y, mirrored ? u + width : u, v, width, height, mirrored ? -width : width, height,
                sheetSize, sheetSize);
    }
    //#endif

    /** A part of a texture, given as fractions of it, stretched over a box and tinted with an ARGB color. */
    //#if <=1.21.1
    public void region(ResourceLocation texture, int x, int y, int width, int height, double left, double top,
            double right, double bottom, int tint) {
        RenderSystem.enableBlend();
        g.setColor((tint >> 16 & 0xFF) / 255f, (tint >> 8 & 0xFF) / 255f, (tint & 0xFF) / 255f, (tint >>> 24) / 255f);
        g.blit(texture, x, y, width, height, (float) (left * REGION_UNITS), (float) (top * REGION_UNITS),
                (int) Math.round((right - left) * REGION_UNITS), (int) Math.round((bottom - top) * REGION_UNITS),
                REGION_UNITS, REGION_UNITS);
        g.setColor(1, 1, 1, 1);
    }
    //#else
    public void region(Identifier texture, int x, int y, int width, int height, double left, double top,
            double right, double bottom, int tint) {
        g.blit(TEXTURED, texture, x, y, (float) (left * REGION_UNITS), (float) (top * REGION_UNITS), width, height,
                (int) Math.round((right - left) * REGION_UNITS), (int) Math.round((bottom - top) * REGION_UNITS),
                REGION_UNITS, REGION_UNITS, tint);
    }
    //#endif

    /** A texture that inverts what is behind it, like the crosshair. */
    //#if <=1.21.1
    public void invertTexture(ResourceLocation texture, int x, int y, int u, int v, int width, int height,
            int textureWidth, int textureHeight) {
        startInvert();
        g.blit(texture, x, y, (float) u, (float) v, width, height, textureWidth, textureHeight);
        endInvert();
    }

    /** What is drawn next inverts what is behind it. */
    public void startInvert() {
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE_MINUS_DST_COLOR,
                GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR, GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ZERO);
    }

    private void endInvert() {
        g.flush();
        RenderSystem.defaultBlendFunc();
    }
    //#else
    public void invertTexture(Identifier texture, int x, int y, int u, int v, int width, int height,
            int textureWidth, int textureHeight) {
        g.blit(INVERTED, texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }
    //#endif

    public void vanillaCrosshair(int x, int y) {
        //#if 1.20.1
        invertTexture(id("minecraft", "textures/gui/icons.png"), x, y, 0, 0, 15, 15, 256, 256);
        //#elif 1.21.1
        startInvert();
        g.blitSprite(id("minecraft", "hud/crosshair"), x, y, 15, 15);
        endInvert();
        //#else
        g.blitSprite(INVERTED, id("minecraft", "hud/crosshair"), x, y, 15, 15);
        //#endif
    }

    public void fillGradient(int x0, int y0, int x1, int y1, int top, int bottom) {
        g.fillGradient(x0, y0, x1, y1, top, bottom);
    }

    /**
     * A whole texture file stretched over a box, or one frame of an animated one. Frames are stacked from the top.
     */
    //#if <=1.21.1
    public void stretched(ResourceLocation texture, int x, int y, int width, int height, int frame, int frames,
            int tint) {
    //#else
    public void stretched(Identifier texture, int x, int y, int width, int height, int frame, int frames, int tint) {
    //#endif
        push();
        translate(x, y);
        scale(width / 256f, height / 256f);
        texture(texture, 0, 0, 0, frame * 256, 256, 256, 256, frames * 256, tint);
        pop();
    }

    /** Darkens by the texture's color times the strength, like vanilla's vignette. */
    public void vignette(int width, int height, float strength) {
        int level = Math.round(strength * 255);
        int tint = 0xFF000000 | level << 16 | level << 8 | level;
        push();
        scale(width / 256f, height / 256f);
        //#if <=1.21.1
        g.flush();
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ZERO, GlStateManager.DestFactor.ONE_MINUS_SRC_COLOR);
        g.setColor(strength, strength, strength, 1);
        g.blit(id("minecraft", "textures/misc/vignette.png"), 0, 0, 0f, 0f, 256, 256, 256, 256);
        g.flush();
        g.setColor(1, 1, 1, 1);
        RenderSystem.defaultBlendFunc();
        //#elif <=26.3
        g.blit(RenderPipelines.VIGNETTE, id("minecraft", "textures/misc/vignette.png"), 0, 0, 0, 0, 256, 256, 256,
                256, tint);
        //#else
        g.blit(GuiPipeline.VIGNETTE, id("minecraft", "textures/misc/vignette.png"), 0, 0, 0, 0, 256, 256, 256, 256,
                tint);
        //#endif
        pop();
    }

    /** Vanilla's hotbar background. */
    public void hotbar(int x, int y) {
        //#if 1.20.1
        texture(id("minecraft", "textures/gui/widgets.png"), x, y, 0, 0, 182, 22, 256, 256, -1);
        //#else
        sprite("hud/hotbar", x, y, 182, 22);
        //#endif
    }

    /** The frame around the selected slot, at its place for the first slot of a hotbar at x, y. */
    public void hotbarSelection(int x, int y) {
        //#if 1.20.1
        texture(id("minecraft", "textures/gui/widgets.png"), x - 1, y - 1, 0, 22, 24, 22, 256, 256, -1);
        //#else
        sprite("hud/hotbar_selection", x - 1, y - 1, 24, 23);
        //#endif
    }

    /** The frame of the off-hand slot beside the hotbar. */
    public void offhandSlot(boolean left, int screenWidth, int screenHeight) {
        int x = left ? screenWidth / 2 - 120 : screenWidth / 2 + 91;
        //#if 1.20.1
        texture(id("minecraft", "textures/gui/widgets.png"), x, screenHeight - 23, left ? 24 : 53, 22, 29, 24, 256,
                256, -1);
        //#else
        sprite(left ? "hud/hotbar_offhand_left" : "hud/hotbar_offhand_right", x, screenHeight - 23, 29, 24);
        //#endif
    }

    /** The item alone, without its stack count and damage bar. */
    public void itemOnly(ItemStack stack, int x, int y) {
        //#if <=1.21.1
        g.renderItem(stack, x, y);
        //#else
        g.item(stack, x, y);
        //#endif
    }

    /** A 1:1 part of vanilla's hotbar background, for slot shaped things. */
    public void hotbarPart(int x, int y, int u, int v, int width, int height) {
        //#if 1.20.1
        texture(id("minecraft", "textures/gui/widgets.png"), x, y, u, v, width, height, 256, 256, -1);
        //#elif 1.21.1
        RenderSystem.enableBlend();
        g.blitSprite(id("minecraft", "hud/hotbar"), 182, 22, u, v, x, y, width, height);
        //#else
        g.blitSprite(TEXTURED, id("minecraft", "hud/hotbar"), 182, 22, u, v, x, y, width, height);
        //#endif
    }

    /** The box behind an effect in the inventory, stretched to any width. */
    public void effectBox(int x, int y, int width) {
        //#if >=26.1.2
        sprite("container/inventory/effect_background", x, y, width, EFFECT_BOX_HEIGHT);
        //#else
        // The left part and the right edge, with the plain middle repeated for long names
        int inner = width - EFFECT_BOX_EDGE;
        int drawn = Math.min(inner, EFFECT_BOX_WIDTH - EFFECT_BOX_EDGE);
        effectBoxPart(x, y, 0, drawn);
        while (drawn < inner) {
            int piece = Math.min(inner - drawn, EFFECT_BOX_MIDDLE_WIDTH);
            effectBoxPart(x + drawn, y, EFFECT_BOX_MIDDLE_U, piece);
            drawn += piece;
        }
        effectBoxPart(x + inner, y, EFFECT_BOX_WIDTH - EFFECT_BOX_EDGE, EFFECT_BOX_EDGE);
        //#endif
    }
    //#if 1.20.1

    private void effectBoxPart(int x, int y, int u, int width) {
        texture(id("minecraft", "textures/gui/container/inventory.png"), x, y, u, 166, width, EFFECT_BOX_HEIGHT,
                256, 256, -1);
    }
    //#elif 1.21.1

    private void effectBoxPart(int x, int y, int u, int width) {
        RenderSystem.enableBlend();
        g.blitSprite(id("minecraft", "container/inventory/effect_background_large"), EFFECT_BOX_WIDTH,
                EFFECT_BOX_HEIGHT, u, 0, x, y, width, EFFECT_BOX_HEIGHT);
    }
    //#endif

    /** With its stack count and damage bar. */
    public void item(ItemStack stack, int x, int y) {
        //#if <=1.21.1
        g.renderItem(stack, x, y);
        g.renderItemDecorations(font(), stack, x, y);
        //#else
        g.item(stack, x, y);
        g.itemDecorations(font(), stack, x, y);
        //#endif
    }

    /** Only draws inside this box, until endClip. */
    public void clip(int x, int y, int width, int height) {
        g.enableScissor(x, y, x + width, y + height);
    }

    public void endClip() {
        g.disableScissor();
    }

    /** A tooltip with one line per string, color codes included. */
    public void tooltip(List<String> lines, int mouseX, int mouseY) {
        List<Component> components = new ArrayList<>(lines.size());
        for (String line : lines) {
            components.add(Component.literal(line));
        }
        //#if <=1.21.1
        g.renderComponentTooltip(font(), components, mouseX, mouseY);
        //#else
        g.setComponentTooltipForNextFrame(font(), components, mouseX, mouseY);
        //#endif
    }
}
