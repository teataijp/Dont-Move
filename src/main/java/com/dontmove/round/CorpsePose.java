package com.dontmove.round;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Fixed rigid corpse arrangements. roll turns the lying body about its long axis: 0 supine, 180 prone, +-90 on a side.
 * Limb angles are model-part rotations in degrees {x, y, z} for head, right arm, left arm, right leg, left leg. Pure maths,
 * shared by the renderer and the tests so that every pose provably rests on the ground.
 */
public enum CorpsePose {
    STARFISH(0, 0, -18, 0, 0, 0, 78, 0, 0, -78, 0, 0, 24, 0, 0, -24),
    ONE_ARM_UP(0, 0, 34, 0, 0, 0, 158, 0, 0, -28, 0, 0, 6, 0, 0, -20),
    CROSSED(0, 0, -40, 0, -32, 0, -24, 0, 0, -96, 0, 0, -13, 0, 0, -9),
    LAZY_KNEE(0, 0, 22, 0, 0, 0, 38, 0, 0, -118, -34, 0, 12, 0, 0, -8),
    SURRENDER(0, 0, 0, 0, 0, 0, 142, 0, 0, -142, 0, 0, 10, 0, 0, -10),
    FACEPLANT(180, 0, 0, 0, 0, 0, 14, 0, 0, -14, 0, 0, 4, 0, 0, -4),
    CRAWLER(180, 0, 38, 0, 0, 0, 150, 0, 0, -36, 0, 0, 34, 0, 0, -6),
    SKYDIVER(180, 0, -30, 0, 0, 0, 104, 0, 0, -104, 0, 0, 30, 0, 0, -30),
    DIVER(180, 0, 12, 0, 0, 0, 172, 0, 0, -168, 0, 0, 3, 0, 0, -12),
    ON_RIGHT_SIDE(90, 0, 10, 0, -70, 0, 0, -38, 0, 0, -36, 0, 0, 14, 0, 0),
    ON_LEFT_SIDE(-90, 0, -10, 0, -30, 0, 0, -84, 0, 0, 20, 0, 0, -44, 0, 0),
    FETAL(90, 26, 0, 0, -88, 0, 0, -72, 0, 0, -82, 0, 0, -66, 0, 0),
    HALF_TURNED(-152, 0, -24, 0, 0, 0, 62, 0, 0, -150, 0, 0, 26, -12, 0, -4),
    RUNNER(155, 0, 20, 0, 0, 0, 148, 0, 0, -52, -10, 0, 8, 0, 0, -30);

    public final float roll;
    /** [part][axis] in radians: head, right arm, left arm, right leg, left leg. */
    public final float[][] limbs = new float[5][3];
    private final float tilt, liftWide, liftSlim;

    CorpsePose(float roll, float... deg) {
        this.roll = (float) Math.toRadians(roll);
        for (int i = 0; i < 15; i++) limbs[i / 3][i % 3] = (float) Math.toRadians(deg[i]);
        // A rigid body settles until both ends touch: take the small pitch that puts the pelvis lowest.
        float best = 0, low = Float.MAX_VALUE;
        for (float t = -0.24f; t <= 0.24f; t += 0.005f) { float l = -extremes(t, false)[0]; if (l < low) { low = l; best = t; } }
        tilt = best;
        liftWide = -extremes(tilt, false)[0];
        liftSlim = -extremes(tilt, true)[0];
    }

    /** Vanilla part pivots in pixels, same order as limbs. */
    private static final class Shape {
        static final float[][] PIVOTS = {{0, 0, 0}, {-5, 2, 0}, {5, 2, 0}, {-1.9f, 12, 0}, {1.9f, 12, 0}};
    /** Cubes in pixels relative to the pivots: min corner and size. The outer skin layer adds up to half a pixel. */
        static final float[][] CUBES = {{-4, -8, -4, 8, 8, 8}, {-3, -2, -2, 4, 12, 4}, {-1, -2, -2, 4, 12, 4}, {-2, 0, -2, 4, 12, 4}, {-2, 0, -2, 4, 12, 4}};
    }

    /** Body transform without the vertical lift: model space (y down) to a lying body around its pelvis, head toward +Z. */
    public Matrix4f base() { return base(tilt); }
    private Matrix4f base(float tilt) {
        return new Matrix4f().rotateX((float) (Math.PI / 2) + tilt).rotateY(roll).scale(-1, -1, 1).translate(0, -10 / 16f, 0);
    }

    /** Height that puts the lowest corner of the body exactly on the ground. */
    public float lift(boolean slim) { return slim ? liftSlim : liftWide; }

    /** Lowest and highest y of the unlifted body, in blocks. */
    float[] extremes(boolean slim) { return extremes(tilt, slim); }
    private float[] extremes(float tilt, boolean slim) {
        Matrix4f base = base(tilt);
        float[] out = {Float.MAX_VALUE, -Float.MAX_VALUE};
        corners(base, new float[]{-4, 0, -2, 8, 12, 4}, out);
        for (int i = 0; i < 5; i++) {
            Matrix4f m = new Matrix4f(base).translate(Shape.PIVOTS[i][0] / 16, Shape.PIVOTS[i][1] / 16, Shape.PIVOTS[i][2] / 16)
                    .rotateZYX(limbs[i][2], limbs[i][1], limbs[i][0]);
            float[] c = Shape.CUBES[i];
            if (slim && (i == 1 || i == 2)) c = new float[]{i == 1 ? -2 : -1, -2, -2, 3, 12, 4};
            corners(m, c, out);
        }
        return out;
    }

    private static void corners(Matrix4f m, float[] c, float[] out) {
        Vector3f v = new Vector3f();
        for (int k = 0; k < 8; k++) {
            float x = c[0] + ((k & 1) != 0 ? c[3] : 0), y = c[1] + ((k & 2) != 0 ? c[4] : 0), z = c[2] + ((k & 4) != 0 ? c[5] : 0);
            m.transformPosition(v.set(x / 16, y / 16, z / 16));
            out[0] = Math.min(out[0], v.y); out[1] = Math.max(out[1], v.y);
        }
    }
}
