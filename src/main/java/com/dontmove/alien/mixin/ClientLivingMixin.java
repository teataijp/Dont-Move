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
    /** The swimming tilt eases in and out over ten ticks. On the rim of a grate the body is tilted by its own path instead, and in the duct it lies flat at once. */
    @Inject(method = "getSwimAmount", at = @At("HEAD"), cancellable = true)
    private void dontmove$onTheRim(float partial, CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!self.level().isClientSide || !(self instanceof net.minecraft.world.entity.player.Player)) return;
        float flat = com.dontmove.alien.client.AlienViews.lying(self.getUUID());
        if (flat >= 0) cir.setReturnValue(flat);
    }

    @Inject(method = "spawnItemParticles", at = @At("HEAD"), cancellable = true)
    private void dontmove$noCrumbs(ItemStack stack, int amount, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide && AlienVision.hides(self)) ci.cancel();
    }
}
