package gtnhqol.dashboard.client.sheep;

import gtnhqol.dashboard.client.Draw;
//#if >=26.1.2
import gtnhqol.dashboard.mixin.GuiStateAccessor;
//#endif
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Quaternionf;
//#if <=1.21.1
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import org.joml.Vector3f;
//#else
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.animal.sheep.Sheep;
import java.util.ArrayList;
//#endif
//#if 26.1.2
import net.minecraft.world.entity.EntityType;
//#elif >=26.2
import net.minecraft.world.entity.EntityTypes;
//#endif

/**
 * The fence and the sheep, seen a bit from above and from the front. The sheep is drawn once for each one on the
 * screen and never added to the world.
 */
final class SheepScene {

    private static final float VIEW_PITCH = 15;
    private static final float VIEW_YAW = -25;
    /** Minecraft's angle for looking to the right of the screen. */
    private static final float WALK_YAW = -90;
    private static final float LEG_SWING_PER_BLOCK = 4;
    private static final float LEG_SWING_AMOUNT = 0.5f;
    private static final int FULL_BRIGHT = 0xF000F0;

    private final ItemStack fence = new ItemStack(Items.OAK_FENCE);
    private final Sheep sheep = createSheep();

    private static Sheep createSheep() {
        //#if >=26.2
        Sheep sheep = new Sheep(EntityTypes.SHEEP, Minecraft.getInstance().level);
        //#else
        Sheep sheep = new Sheep(EntityType.SHEEP, Minecraft.getInstance().level);
        //#endif
        // It never joins the world, which is what gives an entity its number from 26.4
        sheep.setId(Integer.MAX_VALUE / 2);
        return sheep;
    }

    /** Sets up the one sheep as the next one to draw. */
    private void dress(CountingSheep.Look look, float x, int age) {
        sheep.tickCount = age;
        sheep.setBaby(look.baby());
        sheep.setColor(DyeColor.byId(look.color()));
        sheep.setCustomName(look.name() == null ? null : Component.literal(look.name()));
        sheep.yBodyRot = WALK_YAW;
        sheep.yBodyRotO = WALK_YAW;
        sheep.yHeadRot = WALK_YAW;
        sheep.yHeadRotO = WALK_YAW;
        sheep.setYRot(WALK_YAW);
        sheep.yRotO = WALK_YAW;
        //#if <=1.21.1
        sheep.walkAnimation.update(x * LEG_SWING_PER_BLOCK - sheep.walkAnimation.position(), 1);
        sheep.walkAnimation.setSpeed(LEG_SWING_AMOUNT);
        //#endif
    }

    private static Quaternionf view(float tilt) {
        return new Quaternionf().rotationX((float) Math.toRadians(VIEW_PITCH))
                .rotateY((float) Math.toRadians(VIEW_YAW))
                .rotateZ((float) Math.toRadians(tilt));
    }
    //#if <=1.21.1

    /** Where light comes from, in the scene: from above, like in the world. */
    private static final Vector3f LIGHT_0 = new Vector3f(0.2f, 1, -0.7f).normalize();
    private static final Vector3f LIGHT_1 = new Vector3f(-0.2f, 1, 0.7f).normalize();
    /** In front of the chat, behind tooltips. */
    private static final float SCENE_Z = 100;

    void draw(Draw draw, int width, int height, float groundY, float blockSize, int age,
            List<CountingSheep.Jumper> jumpers) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics graphics = draw.graphics();
        EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
        graphics.flush();
        RenderSystem.setShaderLights(LIGHT_0, LIGHT_1);
        boolean hitBoxes = dispatcher.shouldRenderHitBoxes();
        dispatcher.setRenderHitBoxes(false);
        dispatcher.setRenderShadow(false);

        PoseStack pose = graphics.pose();
        pose.pushPose();
        // From here on in blocks, with the fence's foot at 0 and up as positive
        pose.translate(width / 2f, groundY, SCENE_Z);
        pose.scale(blockSize, -blockSize, blockSize);
        // Only the turns below count for the light
        pose.last().normal().identity();

        pose.pushPose();
        pose.mulPose(view(0));
        pose.translate(0, 0.5f, 0);
        mc.getItemRenderer().renderStatic(fence, ItemDisplayContext.NONE, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose,
                graphics.bufferSource(), mc.level, 0);
        pose.popPose();

        for (CountingSheep.Jumper jumper : jumpers) {
            dress(jumper.look(), jumper.x(), age);
            pose.pushPose();
            pose.translate(jumper.x(), jumper.y(), 0);
            pose.mulPose(view(jumper.tilt()));
            dispatcher.render(sheep, 0, 0, 0, 0, 1, pose, graphics.bufferSource(), FULL_BRIGHT);
            pose.popPose();
        }
        pose.popPose();
        graphics.flush();

        dispatcher.setRenderShadow(true);
        dispatcher.setRenderHitBoxes(hitBoxes);
        Lighting.setupFor3DItems();
    }
    //#else

    void draw(Draw draw, int width, int height, float groundY, float blockSize, int age,
            List<CountingSheep.Jumper> jumpers) {
        Minecraft mc = Minecraft.getInstance();
        ItemStackRenderState fenceState = new ItemStackRenderState();
        mc.getItemModelResolver().updateForTopItem(fenceState, fence, ItemDisplayContext.NONE, mc.level, null, 0);
        List<SheepPicture.Posed> posed = new ArrayList<>();
        for (CountingSheep.Jumper jumper : jumpers) {
            dress(jumper.look(), jumper.x(), age);
            posed.add(new SheepPicture.Posed(renderState(jumper), jumper.x(), jumper.y(), view(jumper.tilt())));
        }
        // From four blocks above the ground to one below, which holds the highest jump
        int top = Math.max(0, (int) Math.floor(groundY - 4 * blockSize));
        int bottom = Math.min(height, (int) Math.ceil(groundY + blockSize));
        ((GuiStateAccessor) draw.graphics()).dashboard$guiState().addPicturesInPictureState(
                new SheepPicture(0, top, width, bottom, groundY, blockSize, fenceState, view(0), posed));
    }

    /** What the game draws the sheep from, with what it takes from the world set by hand. */
    private EntityRenderState renderState(CountingSheep.Jumper jumper) {
        EntityRenderState state = Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(sheep, 1);
        state.lightCoords = FULL_BRIGHT;
        state.nameTag = null;
        state.outlineColor = 0;
        state.shadowPieces.clear();
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = WALK_YAW;
            living.yRot = 0;
            living.xRot = 0;
            // Babies move their legs three times as fast
            living.walkAnimationPos = jumper.x() * LEG_SWING_PER_BLOCK * (jumper.look().baby() ? 3 : 1);
            living.walkAnimationSpeed = LEG_SWING_AMOUNT;
        }
        return state;
    }
    //#endif
}
