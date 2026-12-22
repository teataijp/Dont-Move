package com.dontmove.alien.mixin;

import com.dontmove.alien.AlienServer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While the server owns a position (capture, surface, vent), movement packets keep the look direction and nothing else. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class MovePacketMixin {
    @Shadow public ServerPlayer player;
    @Shadow private boolean clientIsFloating;

    @Inject(method = "handleMovePlayer", cancellable = true,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;isPassenger()Z", ordinal = 0))
    private void dontmove$serverOwnsPosition(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (!AlienServer.INSTANCE.ownsPosition(player.getUUID())) return;
        player.setYRot(Mth.wrapDegrees(packet.getYRot(player.getYRot())));
        player.setXRot(Mth.clamp(Mth.wrapDegrees(packet.getXRot(player.getXRot())), -90, 90));
        clientIsFloating = false;
        ci.cancel();
    }
}
