package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AlienViews;
import com.dontmove.alien.client.AlienVision;
import com.stalker.client.StalkerVision;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stalker already skips hidden players in the entity dispatcher (body, gear, shadow, name). Only the decision is ours. */
@Mixin(value = StalkerVision.class, remap = false)
public abstract class StalkerVisionMixin {
    @Inject(method = "shouldHide", at = @At("HEAD"), cancellable = true)
    private static void dontmove$hide(Entity entity, CallbackInfoReturnable<Boolean> cir) { if (AlienViews.onStation()) cir.setReturnValue(AlienVision.hides(entity)); }

    @Inject(method = "shouldGlow", at = @At("HEAD"), cancellable = true)
    private static void dontmove$glow(Entity entity, CallbackInfoReturnable<Boolean> cir) { if (AlienViews.onStation()) cir.setReturnValue(AlienVision.outlined(entity)); }
}
