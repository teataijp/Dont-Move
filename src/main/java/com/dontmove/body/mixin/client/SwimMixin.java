package com.dontmove.body.mixin.client;

import com.dontmove.body.client.BodyClient;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The low hitbox uses the swimming pose. Our own transform draws the body, so the swimming one must stay out of it. */
@Mixin(LivingEntity.class)
abstract class SwimMixin {
    @Inject(method = "getSwimAmount", at = @At("HEAD"), cancellable = true)
    private void dontmove$notSwimming(float partial, CallbackInfoReturnable<Float> cir) {
        if (BodyClient.posed((LivingEntity) (Object) this)) cir.setReturnValue(0f);
    }
}
