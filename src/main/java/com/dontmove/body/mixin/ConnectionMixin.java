package com.dontmove.body.mixin;

import com.dontmove.body.BodyGate;
import net.minecraft.network.protocol.game.ServerboundAcceptTeleportationPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A limp client may look around but never says where its body is. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ConnectionMixin implements BodyGate.Link {
    @Shadow public ServerPlayer player;
    @Shadow private Vec3 awaitingPositionFromClient;
    @Shadow private boolean clientIsFloating;
    @Shadow private int aboveGroundTickCount;

    private static final String ENSURE = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";

    @Inject(method = "handleMovePlayer", at = @At(value = "INVOKE", target = ENSURE, shift = At.Shift.AFTER), cancellable = true)
    private void dontmove$lookOnly(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (!BodyGate.limp(player)) return;
        float yaw = packet.getYRot(player.getYRot()), pitch = packet.getXRot(player.getXRot());
        if (Float.isFinite(yaw) && Float.isFinite(pitch)) {
            player.setYRot(Mth.wrapDegrees(yaw));
            player.setXRot(Mth.clamp(pitch, -90, 90));
            player.setYHeadRot(player.getYRot());
        }
        ci.cancel();
    }

    /** A teleport sent before the body existed must not pull it back when the late acknowledgement arrives. */
    @Inject(method = "handleAcceptTeleportPacket", at = @At(value = "INVOKE", target = ENSURE, shift = At.Shift.AFTER), cancellable = true)
    private void dontmove$staleTeleport(ServerboundAcceptTeleportationPacket packet, CallbackInfo ci) {
        if (BodyGate.limp(player)) ci.cancel();
    }

    @Override public void dontmove$yieldToBody() {
        awaitingPositionFromClient = null; clientIsFloating = false; aboveGroundTickCount = 0;
    }
}
