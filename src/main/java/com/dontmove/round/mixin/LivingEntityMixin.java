package com.dontmove.round.mixin;

import com.dontmove.round.Ghosts;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void dontmove$ghostPushable(CallbackInfoReturnable<Boolean> cir) { if (Ghosts.is((LivingEntity) (Object) this)) cir.setReturnValue(false); }

    @Inject(method = "isPickable", at = @At("HEAD"), cancellable = true)
    private void dontmove$ghostPickable(CallbackInfoReturnable<Boolean> cir) { if (Ghosts.is((LivingEntity) (Object) this)) cir.setReturnValue(false); }

    @Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
    private void dontmove$ghostPushes(CallbackInfo ci) { if (Ghosts.is((LivingEntity) (Object) this)) ci.cancel(); }
}
