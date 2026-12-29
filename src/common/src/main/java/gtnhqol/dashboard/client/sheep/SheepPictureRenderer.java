package gtnhqol.dashboard.client.sheep;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
//#if 26.1.2
import net.minecraft.client.renderer.MultiBufferSource;
//#endif
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

/** Draws a {@link SheepPicture}. The loaders register it. */
public final class SheepPictureRenderer extends PictureInPictureRenderer<SheepPicture> {

    private static final int FULL_BRIGHT = 0xF000F0;
    //#if 26.1.2

    public SheepPictureRenderer(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
    }
    //#endif

    @Override
    public Class<SheepPicture> getRenderStateClass() {
        return SheepPicture.class;
    }

    @Override
    protected String getTextureLabel() {
        return "dashboard counting sheep";
    }

    /** The scene is placed from the top of the picture. */
    @Override
    protected float getTranslateY(int height, int guiScale) {
        return 0;
    }

    //#if 26.1.2
    @Override
    protected void renderToTexture(SheepPicture picture, PoseStack pose) {
        var features = Minecraft.getInstance().gameRenderer.getFeatureRenderDispatcher();
        Minecraft.getInstance().gameRenderer.getLighting().setupFor(Lighting.Entry.LEVEL);
        submit(picture, pose, features.getSubmitNodeStorage());
        features.renderAllFeatures();
    }
    //#else
    @Override
    protected void renderToTexture(SheepPicture picture, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft.getInstance().gameRenderer.lighting().setupFor(Lighting.Entry.LEVEL);
        submit(picture, pose, collector);
    }
    //#endif

    private static void submit(SheepPicture picture, PoseStack pose, SubmitNodeCollector collector) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        float blockSize = picture.blockSize();
        // From here on in blocks, with the fence's foot at 0 and up as positive. The game turned depth around already
        pose.translate(0, picture.groundY() - picture.y0(), 0);
        pose.scale(blockSize, -blockSize, -blockSize);
        // Only the turns below count for the light
        pose.last().normal().identity();

        pose.pushPose();
        turn(pose, picture.view());
        pose.translate(0, 0.5f, 0);
        picture.fence().submit(pose, collector, FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0);
        pose.popPose();

        CameraRenderState camera = new CameraRenderState();
        for (SheepPicture.Posed sheep : picture.sheep()) {
            pose.pushPose();
            pose.translate(sheep.x(), sheep.y(), 0);
            turn(pose, sheep.turn());
            dispatcher.submit(sheep.state(), camera, 0, 0, 0, pose, collector);
            pose.popPose();
        }
    }

    private static void turn(PoseStack pose, org.joml.Quaternionf rotation) {
        //#if <=26.2
        pose.mulPose(rotation);
        //#else
        pose.rotate(rotation);
        //#endif
    }
}
