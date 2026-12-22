package com.dontmove.body.mixin.client;

import com.dontmove.body.client.Ragdolls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Collection;

/** The one call Ragdollified makes on its physics thread right before each solver step. */
@Pseudo
@Mixin(targets = "com.raiiiden.ragdollified.client.RagdollCollisionTracker", remap = false)
abstract class RagdollStepMixin {
    @Inject(method = "captureVelocities", at = @At("HEAD"), require = 0, remap = false)
    private static void dontmove$steer(Collection<?> ragdolls, CallbackInfo ci) { Ragdolls.preStep(ragdolls); }
}
