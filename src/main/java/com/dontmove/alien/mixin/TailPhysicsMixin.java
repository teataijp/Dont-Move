package com.dontmove.alien.mixin;

import com.dontmove.alien.client.ClapperRender;
import com.dontmove.alien.client.TailDrive;
import com.stalker.client.TailPhysics;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.model.GeoModel;

@Mixin(value = TailPhysics.class, remap = false)
public abstract class TailPhysicsMixin {
    @Inject(method = "apply", at = @At("HEAD"), cancellable = true)
    private static void dontmove$who(GeoModel<?> model, Entity entity, float partialTick, CallbackInfo ci) {
        TailDrive.begin(entity);
        if (ClapperRender.skipPhysics()) ci.cancel();
    }
}
