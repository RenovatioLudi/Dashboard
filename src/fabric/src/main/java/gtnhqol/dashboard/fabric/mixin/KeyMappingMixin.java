package gtnhqol.dashboard.fabric.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
//#if <=1.21.1
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import gtnhqol.dashboard.client.Keys;
import java.util.Map;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
//#endif

/**
 * 1.20.1 and 1.21.1 keep one key mapping per key, so the editor's A, S and so on would take those keys from the game.
 * This leaves the editor's own mappings out of that table. 26.x keeps a list per key and needs nothing.
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    //#if <=1.21.1

    @WrapOperation(method = "<init>(Ljava/lang/String;Lcom/mojang/blaze3d/platform/InputConstants$Type;ILjava/lang/String;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private Object dashboard$putNew(Map<Object, Object> map, Object key, Object value, Operation<Object> put) {
        return dashboard$put(map, key, value, put);
    }

    @WrapOperation(method = "resetMapping",
            at = @At(value = "INVOKE", target = "Ljava/util/Map;put(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object dashboard$putAgain(Map<Object, Object> map, Object key, Object value,
            Operation<Object> put) {
        return dashboard$put(map, key, value, put);
    }

    /** The constructor also files the mapping under its name, which must still happen. */
    @Unique
    private static Object dashboard$put(Map<Object, Object> map, Object key, Object value, Operation<Object> put) {
        if (key instanceof InputConstants.Key && value instanceof KeyMapping mapping && Keys.isEditorKey(mapping)) {
            return null;
        }
        return put.call(map, key, value);
    }
    //#endif
}
