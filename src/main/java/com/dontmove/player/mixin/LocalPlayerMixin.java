package com.dontmove.player.mixin;

import com.dontmove.player.client.Locomotor;
import com.dontmove.player.client.PlayerClient;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
    @Shadow protected int sprintTriggerTime;

    /** Stamina decides, not hunger. */
    @Inject(method = "hasEnoughFoodToStartSprinting", at = @At("HEAD"), cancellable = true)
    private void dontmove$stamina(CallbackInfoReturnable<Boolean> cir) { if (PlayerClient.onStation()) cir.setReturnValue(Locomotor.maySprint()); }

    /** No double-tap sprint: running is loud, so only the sprint key may start it. */
    @Inject(method = "aiStep", at = @At("HEAD"))
    private void dontmove$noDoubleTap(CallbackInfo ci) { if (PlayerClient.onStation()) sprintTriggerTime = 0; }

    @Inject(method = "updateAutoJump", at = @At("HEAD"), cancellable = true)
    private void dontmove$noAutoJump(float dx, float dz, CallbackInfo ci) { if (PlayerClient.onStation()) ci.cancel(); }
}
