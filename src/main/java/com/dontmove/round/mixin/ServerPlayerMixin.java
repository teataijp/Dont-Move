package com.dontmove.round.mixin;

import com.dontmove.round.Ghosts;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    /** The entity tracker asks this before pairing: living clients never learn that a ghost exists. */
    @Inject(method = "broadcastToPlayer", at = @At("HEAD"), cancellable = true)
    private void dontmove$ghostTracking(ServerPlayer viewer, CallbackInfoReturnable<Boolean> cir) {
        if (Ghosts.hiddenFrom((ServerPlayer) (Object) this, viewer)) cir.setReturnValue(false);
    }

    /** No landing particles, block callbacks or thuds. */
    @Inject(method = "doCheckFallDamage", at = @At("HEAD"), cancellable = true)
    private void dontmove$ghostLanding(double dx, double dy, double dz, boolean onGround, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        if (Ghosts.is(self)) { self.resetFallDistance(); ci.cancel(); }
    }
}
