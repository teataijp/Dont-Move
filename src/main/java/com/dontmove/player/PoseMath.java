package com.dontmove.player;

/** Rigid limb trigonometry in model space (x right-to-left, y down, z backward), matching ModelPart's Z*Y*X order. */
public final class PoseMath {
    private PoseMath() {}

    /** xRot for a limb that hangs along +Y so that, with the matching {@link #aimYaw} and zRot 0, it points along (dx, dy, dz). */
    public static float aimPitch(double dx, double dy, double dz) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        return len < 1e-6 ? 0 : (float) -Math.acos(Math.max(-1, Math.min(1, dy / len)));
    }

    public static float aimYaw(double dx, double dy, double dz) {
        return dx * dx + dz * dz < 1e-10 ? 0 : (float) Math.atan2(-dx, -dz);
    }

    /** World offset from the feet to model space in blocks: undoes LivingEntityRenderer's yaw, flip, scale and 1.501 lift. */
    public static double[] toModel(double dx, double dy, double dz, float bodyYaw, double scale) {
        double a = Math.toRadians(bodyYaw - 180), c = Math.cos(a), s = Math.sin(a);
        return new double[]{-(dx * c + dz * s) / scale, 1.501 - dy / scale, (-dx * s + dz * c) / scale};
    }

    /** Smooth 0..1 ease with zero slope at both ends. */
    public static float ease(float t) { t = Math.max(0, Math.min(1, t)); return t * t * (3 - 2 * t); }

    /** 0 to 1 to 0 with a small negative wind-up first and a small settle after. */
    public static float reach(float t) {
        if (t <= 0 || t >= 1) return 0;
        if (t < 0.18f) return -0.14f * (float) Math.sin(t / 0.18f * Math.PI);
        float u = (t - 0.18f) / 0.82f;
        return u < 0.4f ? ease(u / 0.4f) : 1 - ease((u - 0.4f) / 0.6f);
    }

    public static float lerpAngle(float t, float a, float b) {
        float d = (b - a) % ((float) Math.PI * 2);
        if (d > Math.PI) d -= (float) Math.PI * 2;
        if (d < -Math.PI) d += (float) Math.PI * 2;
        return a + d * t;
    }
}
