package gtnhqol.dashboard.mixin;

import gtnhqol.dashboard.client.PickupFeed;
import gtnhqol.dashboard.client.StatusEffects;
import gtnhqol.dashboard.client.infotext.InfoTextElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ClientboundLoginPacket;
import net.minecraft.network.protocol.game.ClientboundTakeItemEntityPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateMobEffectPacket;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells the pickup feed and the status effects what the server sends about the player, so both also work on servers.
 * Both methods run once on the network thread before moving to the game's, which is left alone.
 */
@Mixin(ClientPacketListener.class)
public abstract class PacketMixin {

    /** Sent on joining, also by the next server behind a proxy. Only reached on the game's thread. */
    @Inject(method = "handleLogin", at = @At("TAIL"))
    private void dashboard$login(ClientboundLoginPacket packet, CallbackInfo ci) {
        InfoTextElements.onLogin();
    }

    /** At the start, before the item is removed from the world. */
    @Inject(method = "handleTakeItemEntity", at = @At("HEAD"))
    private void dashboard$pickup(ClientboundTakeItemEntityPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (!mc.isSameThread() || mc.player == null || mc.level == null) {
            return;
        }
        //#if <=26.3
        int collector = packet.getPlayerId();
        int item = packet.getItemId();
        int amount = packet.getAmount();
        //#else
        int collector = packet.playerId();
        int item = packet.itemId();
        int amount = packet.amount();
        //#endif
        // Vanilla treats an unknown collector as the player, so check the id
        if (collector != mc.player.getId()) {
            return;
        }
        Entity entity = mc.level.getEntity(item);
        if (entity instanceof ItemEntity dropped) {
            PickupFeed.add(dropped.getItem(), amount);
        }
    }

    /** Before the effect is added, so the one the player has still has its old time left. */
    @Inject(method = "handleUpdateMobEffect", at = @At("HEAD"))
    private void dashboard$effect(ClientboundUpdateMobEffectPacket packet, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (!mc.isSameThread() || player == null || packet.getEntityId() != player.getId()) {
            return;
        }
        MobEffectInstance current = player.getEffect(packet.getEffect());
        //#if 1.20.1
        StatusEffects.received(packet.getEffect(), current == null ? null : current.getDuration(),
                packet.getEffectDurationTicks());
        //#else
        StatusEffects.received(packet.getEffect().value(), current == null ? null : current.getDuration(),
                packet.getEffectDurationTicks());
        //#endif
    }
}
