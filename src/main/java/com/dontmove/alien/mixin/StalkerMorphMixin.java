package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AlienViews;
import com.stalker.client.Morph;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** No ink particles or sculk sounds aboard. */
@Mixin(value = Morph.class, remap = false)
public abstract class StalkerMorphMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private static void dontmove$quiet(CallbackInfo ci) { if (AlienViews.onStation()) ci.cancel(); }
}
