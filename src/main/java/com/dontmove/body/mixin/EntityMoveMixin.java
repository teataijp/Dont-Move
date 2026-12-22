package com.dontmove.body.mixin;

import com.dontmove.body.BodyGate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** While limp, the hidden player is carried by the body and by nothing else: no walking, pistons or pushes. */
@Mixin(Entity.class)
abstract class EntityMoveMixin {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void dontmove$limp(MoverType type, Vec3 d, CallbackInfo ci) {
        if (BodyGate.limp((Entity) (Object) this)) ci.cancel();
    }
}
