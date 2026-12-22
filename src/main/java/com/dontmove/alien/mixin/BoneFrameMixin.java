package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AlienView;
import com.dontmove.alien.client.ClapperRender;
import net.minecraft.world.entity.Entity;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stalker's physics and camera assume an upright creature. This adds the surface rotation, scale and contact shift to its frame. */
@Mixin(targets = "com.stalker.client.BoneMath$Frame", remap = false)
public abstract class BoneFrameMixin {
    @Shadow @Final double x;
    @Shadow @Final double y;
    @Shadow @Final double z;
    @Unique private AlienView.Pose dontmove$pose;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void dontmove$capture(Entity entity, float partialTick, CallbackInfo ci) { dontmove$pose = ClapperRender.frame(entity, partialTick); }

    @Inject(method = "toWorld", at = @At("RETURN"))
    private void dontmove$place(double[] m, CallbackInfoReturnable<double[]> cir) {
        AlienView.Pose f = dontmove$pose;
        if (f == null) return;
        double[] w = cir.getReturnValue();
        Vector3d d = new Vector3d(w[0] - x, w[1] - y, w[2] - z).mul(f.scale());
        f.turn().transform(d);
        w[0] = x + d.x + f.shift().x; w[1] = y + d.y + f.shift().y; w[2] = z + d.z + f.shift().z;
    }

    @ModifyVariable(method = "toModel", at = @At("HEAD"), argsOnly = true)
    private double[] dontmove$unplace(double[] w) {
        AlienView.Pose f = dontmove$pose;
        if (f == null) return w;
        Vector3d d = new Vector3d(w[0] - x - f.shift().x, w[1] - y - f.shift().y, w[2] - z - f.shift().z);
        new Quaternionf(f.turn()).conjugate().transform(d).div(f.scale());
        return new double[]{x + d.x, y + d.y, z + d.z};
    }
}
