package gtnhqol.dashboard.fabric.mixin;

//#if 1.21.1
import gtnhqol.dashboard.client.Draw;
import gtnhqol.dashboard.client.Hud;
import gtnhqol.dashboard.client.OwnElements;
import gtnhqol.dashboard.client.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.scores.Objective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Fabric has no HUD layer list on 1.20.1 and 1.21.1, so vanilla's draw methods are hooked. */
@Mixin(Gui.class)
public abstract class GuiMixin {

    @Unique
    private String dashboard$row;

    @Inject(method = "render", at = @At("HEAD"))
    private void dashboard$frameStart(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        Hud.frameStart();
        VanillaHudElements.measureRows();
        OwnElements.renderBefore(new Draw(g));
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void dashboard$ownElements(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        OwnElements.renderAfter(new Draw(g));
    }

    @Inject(method = "renderItemHotbar", at = @At("HEAD"))
    private void dashboard$beforeHotbar(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        Hud.move(new Draw(g), "hotbar");
    }

    @Inject(method = "renderItemHotbar", at = @At("RETURN"))
    private void dashboard$afterHotbar(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        Hud.end(new Draw(g), "hotbar");
    }

    @Inject(method = "renderJumpMeter", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeJumpBar(PlayerRideableJumping mount, GuiGraphics g, int x, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "jump_bar")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderJumpMeter", at = @At("RETURN"))
    private void dashboard$afterJumpBar(PlayerRideableJumping mount, GuiGraphics g, int x, CallbackInfo ci) {
        Hud.end(new Draw(g), "jump_bar");
    }

    @Inject(method = "renderExperienceBar", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeExperience(GuiGraphics g, int x, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "experience")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderExperienceBar", at = @At("RETURN"))
    private void dashboard$afterExperience(GuiGraphics g, int x, CallbackInfo ci) {
        Hud.end(new Draw(g), "experience");
    }

    @Inject(method = "renderExperienceLevel", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeExperienceLevel(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "experience_level")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderExperienceLevel", at = @At("RETURN"))
    private void dashboard$afterExperienceLevel(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        Hud.end(new Draw(g), "experience_level");
    }

    @Inject(method = "renderVehicleHealth", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeMountHealth(GuiGraphics g, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "mount_health")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderVehicleHealth", at = @At("RETURN"))
    private void dashboard$afterMountHealth(GuiGraphics g, CallbackInfo ci) {
        Hud.end(new Draw(g), "mount_health");
    }

    @Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeItemName(GuiGraphics g, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "item_name")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderSelectedItemName", at = @At("RETURN"))
    private void dashboard$afterItemName(GuiGraphics g, CallbackInfo ci) {
        Hud.end(new Draw(g), "item_name");
    }

    @Inject(method = "renderEffects", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeStatusEffects(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "status_effects")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderEffects", at = @At("RETURN"))
    private void dashboard$afterStatusEffects(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        Hud.end(new Draw(g), "status_effects");
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeScoreboard(GuiGraphics g, Objective objective, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "scoreboard")) {
            ci.cancel();
        }
    }

    @Inject(method = "displayScoreboardSidebar", at = @At("RETURN"))
    private void dashboard$afterScoreboard(GuiGraphics g, Objective objective, CallbackInfo ci) {
        Hud.end(new Draw(g), "scoreboard");
    }

    @Inject(method = "renderOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeActionBar(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "action_bar")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderOverlayMessage", at = @At("RETURN"))
    private void dashboard$afterActionBar(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        Hud.end(new Draw(g), "action_bar");
    }

    @Inject(method = "renderTitle", at = @At("HEAD"), cancellable = true)
    private void dashboard$beforeTitle(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        if (!Hud.begin(new Draw(g), "title")) {
            ci.cancel();
        }
    }

    @Inject(method = "renderTitle", at = @At("RETURN"))
    private void dashboard$afterTitle(GuiGraphics g, DeltaTracker delta, CallbackInfo ci) {
        Hud.end(new Draw(g), "title");
    }

    // Armor, hearts, food and air are drawn one after the other in one method, told apart by its profiler sections

    @Inject(method = "renderPlayerHealth", at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", args = "ldc=armor"))
    private void dashboard$startArmor(GuiGraphics g, CallbackInfo ci) {
        dashboard$nextRow(g, "armor");
    }

    @Inject(method = "renderPlayerHealth", at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=health"))
    private void dashboard$startHealth(GuiGraphics g, CallbackInfo ci) {
        dashboard$nextRow(g, "health");
    }

    @Inject(method = "renderPlayerHealth", at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=food"))
    private void dashboard$startFood(GuiGraphics g, CallbackInfo ci) {
        dashboard$nextRow(g, "food");
    }

    @Inject(method = "renderPlayerHealth", at = @At(value = "INVOKE_STRING",
            target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", args = "ldc=air"))
    private void dashboard$startAir(GuiGraphics g, CallbackInfo ci) {
        dashboard$nextRow(g, "air");
    }

    @Inject(method = "renderPlayerHealth", at = @At("RETURN"))
    private void dashboard$endRows(GuiGraphics g, CallbackInfo ci) {
        dashboard$nextRow(g, null);
    }

    @Unique
    private void dashboard$nextRow(GuiGraphics g, String part) {
        Draw draw = new Draw(g);
        if (dashboard$row != null) {
            Hud.end(draw, dashboard$row);
        }
        dashboard$row = part;
        if (part != null) {
            Hud.move(draw, part);
        }
    }
}
//#else
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;

/** 26.x has a HUD layer list, see FabricHud. */
@Mixin(Gui.class)
public abstract class GuiMixin {
}
//#endif
