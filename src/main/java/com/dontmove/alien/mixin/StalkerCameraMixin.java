package com.dontmove.alien.mixin;

import com.dontmove.alien.client.ClapperRender;
import com.stalker.client.StalkerCamera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = StalkerCamera.class, remap = false)
public abstract class StalkerCameraMixin {
    @Inject(method = "eyePosition", at = @At("RETURN"), cancellable = true)
    private static void dontmove$stayInside(Entity entity, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Vec3 held = ClapperRender.captiveEyes(entity, partialTick);
        if (held == null) held = ClapperRender.passageEyes(entity, partialTick);
        if (held != null) cir.setReturnValue(held);
        else if (cir.getReturnValue() != null) cir.setReturnValue(ClapperRender.clipCamera(entity, partialTick, cir.getReturnValue()));
    }
}
