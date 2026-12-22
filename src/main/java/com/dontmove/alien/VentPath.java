package com.dontmove.alien;

import com.dontmove.core.SurfaceBasis;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * A body going through a ceiling grate, as one continuous movement that both sides compute from the same few numbers.
 * Leaving: lying in the duct with the head pointing along yaw, the body slides out backwards over the rim, legs first, tips
 * upright while the hands hold on, hangs from the rim at full stretch, then lets go. Entering is the same thing in reverse
 * after a leap. TAIL is the wait before a creature leaves: the position stays where it is.
 *
 * rim is the point the body bends around, on the duct floor just inside the opening; hang is how far the feet get below it.
 */
public record VentPath(Kind kind, int vent, Vec3 from, Vec3 to, int ticks, int climb, Vec3 rim, float yaw, float hang) {
    public enum Kind { ENTER, CLIMB, DROP, TAIL }

    /** Distance of the bending point from the middle of the 3x3 opening. */
    private static final double SIDE = .75;
    private static final float HUMAN_HANG = 2.2f, CREATURE_HANG = 3.5f;

    private static Vec3 rim(BlockPos grate, float yaw) { return grate.getBottomCenter().add(0, 1, 0).add(Vec3.directionFromRotation(0, yaw).scale(SIDE)); }
    private static float hang(boolean creature, Vec3 rim, Vec3 floor) { return (float) Mth.clamp(rim.y - floor.y, .5, creature ? CREATURE_HANG : HUMAN_HANG); }

    static VentPath enter(int vent, BlockPos grate, Vec3 from, Vec3 to, float yaw, boolean creature) {
        Vec3 rim = rim(grate, yaw); float hang = hang(creature, rim, from);
        int climb = 10, leap = Mth.clamp((int) Math.round((rim.y - hang - from.y) * 1.3), 2, 9);
        return new VentPath(Kind.ENTER, vent, from, to, leap + climb, climb, rim, yaw, hang);
    }
    static VentPath leave(int vent, BlockPos grate, Vec3 from, Vec3 to, float yaw, boolean creature) {
        Vec3 rim = rim(grate, yaw); float hang = hang(creature, rim, to);
        int climb = creature ? 18 : 15, fall = Math.max(2, (int) Math.ceil(Math.sqrt(Math.max(0, rim.y - hang - to.y) / .045)));
        return new VentPath(creature ? Kind.DROP : Kind.CLIMB, vent, from, to, climb + fall, climb, rim, yaw, hang);
    }
    static VentPath tail(int vent, BlockPos grate, Vec3 at, float yaw, int ticks) { return new VentPath(Kind.TAIL, vent, at, at, ticks, 0, rim(grate, yaw), yaw, 0); }

    private static double smooth(double x) { x = Mth.clamp(x, 0, 1); return x * x * (3 - 2 * x); }
    private boolean up() { return kind == Kind.ENTER; }

    /** 0 lying in the duct, 1 hanging at full stretch; two heaves rather than one even slide. */
    public double progress(double t) {
        if (kind == Kind.TAIL) return 0;
        double k = up() ? 1 - (t - (ticks - climb)) / climb : t / climb;
        k = Mth.clamp(k, 0, 1);
        return k + .06 * Math.sin(4 * Math.PI * k);
    }
    /** True while the hands are on the rim. */
    public boolean gripping(double t) { return kind == Kind.TAIL || (up() ? t >= ticks - climb : t <= climb); }

    /** Degrees from lying (0) to upright (90). */
    public double tilt(double t) { return 90 * smooth(progress(t) / .62); }
    public SurfaceBasis basis(double t) {
        double a = Math.toRadians(tilt(t)), c = Math.cos(a), s = Math.sin(a);
        Vec3 d = Vec3.directionFromRotation(0, yaw);
        return new SurfaceBasis(new Vector3d(d.x * c, s, d.z * c), new Vector3d(d.x * s, -c, d.z * s));
    }

    /** Feet of the visible body. */
    public Vec3 feet(double t) {
        if (kind == Kind.TAIL) return rim;
        Vec3 hanging = rim.add(0, -hang, 0);
        if (up()) {
            int leap = ticks - climb;
            if (t < leap) { double f = Math.max(0, t / leap), s = smooth(f * 1.5); return new Vec3(Mth.lerp(s, from.x, rim.x), Mth.lerp(1 - (1 - f) * (1 - f), from.y, hanging.y), Mth.lerp(s, from.z, rim.z)); }
            return slide(t).lerp(to, arrive(t));
        }
        if (t <= climb) {
            Vec3 at = slide(t);
            if (kind == Kind.DROP) return at; // it has already moved into place while its tail was out
            double s = smooth(t / (climb * .3));
            return new Vec3(Mth.lerp(s, from.x, at.x), at.y, Mth.lerp(s, from.z, at.z));
        }
        double f = Math.min(1, (t - climb) / (ticks - climb)), s = smooth(f * 1.6);
        return new Vec3(Mth.lerp(s, rim.x, to.x), Mth.lerp(f * f, hanging.y, to.y), Mth.lerp(s, rim.z, to.z));
    }
    private Vec3 slide(double t) { Vector3d u = basis(t).up; double s = hang * progress(t); return rim.add(-u.x * s, -u.y * s, -u.z * s); }
    /** 0 to 1 over the last part of an entry, while the body settles on the grate. */
    public double arrive(double t) { return up() ? smooth((t - ticks + climb * .35) / (climb * .35)) : 0; }

    /** Position of the player after t ticks. */
    public Vec3 at(int t) { return t >= ticks ? to : kind == Kind.TAIL ? from : feet(t); }
    /** The creature's tall box only fits once the body is mostly out of the ceiling. */
    public boolean low(int t) { return at(t).y > rim.y - 2.85; }
}
