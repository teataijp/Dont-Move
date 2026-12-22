package com.dontmove.body.client;

/** Velocity change that brings the articulated torso onto the accepted path without a visible snap. Pure maths, metres per second. */
public final class SteeringLaw {
    public record Out(double x, double y, double z, double limbs) {}
    private SteeringLaw() {}

    /** e: position error, w: path velocity, v: torso velocity. */
    public static Out solve(double ex, double ey, double ez, double wx, double wy, double wz, double vx, double vy, double vz, boolean grounded) {
        double pull = grounded ? 5 : 8;
        double x = wx + ex * pull - vx, y = wy + ey * pull - vy, z = wz + ez * pull - vz;
        if (grounded) return new Out(x * 0.7, ey == 0 ? 0 : y, z * 0.7, 0.4);
        return new Out(x, y, z, 0.85);
    }
}
