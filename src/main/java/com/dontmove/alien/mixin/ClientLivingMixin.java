package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AlienVision;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class ClientLivingMixin {
    /** The swimming tilt eases out over ten ticks; on the rim of a grate the body is tilted by its own path instead. */
    @Inject(method = "getSwimAmount", at = @At("HEAD"), cancellable = true)
    private void dontmove$onTheRim(float partial, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide && com.dontmove.alien.client.AlienViews.passing(self.getUUID())) cir.setReturnValue(0f);
    }

    @Inject(method = "spawnItemParticles", at = @At("HEAD"), cancellable = true)
    private void dontmove$noCrumbs(ItemStack stack, int amount, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide && AlienVision.hides(self)) ci.cancel();
    }
}
