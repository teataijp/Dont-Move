package com.dontmove.alien.mixin;

import com.dontmove.alien.client.TailDrive;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The tail and the tongue share this class; only the 31-point tail is touched. */
@Mixin(targets = "com.stalker.client.Rope", remap = false)
public abstract class RopeMixin {
    @Shadow @Final int count;
    @Shadow @Final double[][] p;
    @Shadow @Final double[][] prev;
    @Shadow @Final private double[][] lastTarget;
    @Shadow @Final boolean[] grounded;
    @Shadow boolean init;
    @Shadow long lastNanos;

    @Inject(method = "update", at = @At("HEAD"), cancellable = true)
    private void dontmove$muscle(Level level, double[][] target, double[] length, @Coerce Object params, double[][] resetShape, CallbackInfo ci) {
        if (count != TailDrive.POINTS || !init || !TailDrive.drive(p, prev, target)) return;
        for (int i = 0; i < count; i++) System.arraycopy(target[i], 0, lastTarget[i], 0, 3);
        lastNanos = System.nanoTime();
        ci.cancel();
    }

    @Inject(method = "update", at = @At("TAIL"))
    private void dontmove$scrape(Level level, double[][] target, double[] length, @Coerce Object params, double[][] resetShape, CallbackInfo ci) {
        if (count == TailDrive.POINTS) TailDrive.contact(p[count - 1], grounded[count - 1] || grounded[count - 2]);
    }
}
