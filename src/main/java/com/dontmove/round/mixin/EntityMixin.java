package com.dontmove.round.mixin;

import com.dontmove.round.Ghosts;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "checkInsideBlocks", at = @At("HEAD"), cancellable = true)
    private void dontmove$ghostTriggers(CallbackInfo ci) { if (Ghosts.is((Entity) (Object) this)) ci.cancel(); }

    @Inject(method = "isIgnoringBlockTriggers", at = @At("HEAD"), cancellable = true)
    private void dontmove$ghostPlates(CallbackInfoReturnable<Boolean> cir) { if (Ghosts.is((Entity) (Object) this)) cir.setReturnValue(true); }
}
