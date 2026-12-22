package com.dontmove.body;

import net.minecraft.world.phys.Vec3;

public final class MotionTest {
    static void near(double a, double b, double tol, String s) { if (Math.abs(a - b) > tol) throw new AssertionError(s + ": " + a + " instead of " + b); }

    public static void main(String[] a) {
        Vec3 sprint = new Vec3(0.35, 0, 0);
        for (int lump : new int[]{1, 2, 4, 7, 10, 15}) for (int phase = 0; phase < lump; phase++) {
            Motion m = new Motion(); m.reset();
            Vec3 seen = Vec3.ZERO;
            for (int tick = 0; tick < 60 + phase; tick++) { if (tick % lump == 0) seen = new Vec3(tick * 0.35, 0, 0); m.sample(seen); }
            near(m.velocity().x, 0.35, 0.09, "estimate, lumps of " + lump + " phase " + phase);
            near(m.bounded(sprint, seen, true).x, 0.35, 1e-9, "honest sprint, lumps of " + lump + " phase " + phase);
        }
        Motion late = new Motion(); late.reset();
        for (int i = 0; i < 40; i++) late.sample(Vec3.ZERO);
        near(late.bounded(sprint, new Vec3(3.5, 0, 0), true).x, 0.35, 1e-9, "whole run arrives in the packet lump that carries the request");
        near(late.bounded(new Vec3(5, 3, 0), Vec3.ZERO, true).x, 0.08, 1e-9, "standing still cannot claim a launch");
        near(late.bounded(new Vec3(5, 3, 0), new Vec3(7, 0, 0), true).horizontalDistance(), Motion.LEGAL, 1e-9, "legal speed is the ceiling");
        near(late.bounded(new Vec3(0, 3, 0), Vec3.ZERO, true).y, Motion.JUMP, 1e-9, "no faster up than a jump");
        near(late.bounded(new Vec3(0, -3, 0), Vec3.ZERO, true).y, -0.1, 1e-9, "no drop while standing");
        near(late.velocity().length(), 0, 0, "at rest");
        Motion stop = new Motion(); stop.reset();
        for (int i = 0; i < 20; i++) stop.sample(new Vec3(i * 0.35, 0, 0));
        for (int i = 0; i < 6; i++) stop.sample(new Vec3(19 * 0.35, 0, 0));
        near(stop.velocity().length(), 0, 0, "stopped");
        if (stop.sample(new Vec3(100, 0, 0)) || stop.velocity().length() != 0) throw new AssertionError("a teleport is not a velocity");
        if (stop.sample(new Vec3(100, -6, 0)) || stop.peakY != -6) throw new AssertionError("a teleport down is not a fall");
    }
}
