package gtnhqol.dashboard.client.sheep;

import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.joml.Quaternionf;

/**
 * The fence and all the sheep as one picture, since the game keeps only one picture of each kind: several sheep drawn
 * on their own would all show the last one.
 */
public record SheepPicture(int x0, int y0, int x1, int y1, float groundY, float blockSize, ItemStackRenderState fence,
        Quaternionf view, List<Posed> sheep) implements PictureInPictureRenderState {

    record Posed(EntityRenderState state, float x, float y, Quaternionf turn) {
    }

    @Override
    public float scale() {
        return 1;
    }

    @Override
    public ScreenRectangle scissorArea() {
        return null;
    }

    @Override
    public ScreenRectangle bounds() {
        return PictureInPictureRenderState.getBounds(x0, y0, x1, y1, null);
    }
}
