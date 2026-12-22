package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AlienInput;
import com.dontmove.alien.client.AlienVision;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class ClientEntityMixin {
    @Shadow public abstract net.minecraft.world.level.Level level();

    @Inject(method = "turn", at = @At("HEAD"), cancellable = true)
    private void dontmove$surfaceLook(double yaw, double pitch, CallbackInfo ci) { if (AlienInput.turn((Entity) (Object) this, yaw, pitch)) ci.cancel(); }

    /** Dust under unseen feet would give them away. */
    @Inject(method = "spawnSprintParticle", at = @At("HEAD"), cancellable = true)
    private void dontmove$noDust(CallbackInfo ci) { if (level().isClientSide && AlienVision.hides((Entity) (Object) this)) ci.cancel(); }

    @Inject(method = "getTeamColor", at = @At("HEAD"), cancellable = true)
    private void dontmove$outline(CallbackInfoReturnable<Integer> cir) { if (level().isClientSide && AlienVision.outlined((Entity) (Object) this)) cir.setReturnValue(AlienVision.outlineColor()); }
}
