package com.dontmove.alien.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import software.bernie.geckolib.cache.object.GeoBone;

@Mixin(targets = "com.stalker.client.BoneMath", remap = false)
public interface BoneMathAccess {
    @Invoker("boneMatrix") static double[] boneMatrix(GeoBone b) { throw new AssertionError(); }
    @Invoker("rot3") static double[] rot3(double[] m) { throw new AssertionError(); }
    @Invoker("mul3") static double[] mul3(double[] a, double[] b) { throw new AssertionError(); }
    @Invoker("transpose3") static double[] transpose3(double[] m) { throw new AssertionError(); }
    @Invoker("rotationBetween") static double[] rotationBetween(double[] a, double[] b) { throw new AssertionError(); }
    @Invoker("setRotation") static void setRotation(GeoBone b, double[] r) { throw new AssertionError(); }
}
