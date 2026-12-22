package com.dontmove.player;

/** Horizontal movement model in blocks per tick. Pure and allocation free: results land in {@link #x}, {@link #z}. Main thread only. */
public final class MoveMath {
    public static final double WALK = 4.3 / 20, SPRINT = 7.0 / 20, CROUCH = 2.0 / 20;
    /** Two standing players touch at this centre distance. */
    public static final double CONTACT = 0.62;
    public double x, z;

    /**
     * Moves velocity toward the wished velocity. Starts are eased, stops and reversals bite harder, speed above the target
     * (shoves, fans, a sprint that just ended) bleeds off instead of vanishing.
     * grip is 1 on normal floors and near 0 on slippery ones; winded softens the end of an exhausted sprint.
     */
    public void accelerate(double vx, double vz, double wx, double wz, boolean grounded, double grip, boolean winded) {
        double dx = wx - vx, dz = wz - vz, d = Math.sqrt(dx * dx + dz * dz);
        double have = Math.sqrt(vx * vx + vz * vz), want = Math.sqrt(wx * wx + wz * wz);
        if (d < 1e-6) { x = wx; z = wz; return; }
        double step;
        if (!grounded) step = want < 1e-6 ? 0.004 : have > want ? 0.012 : 0.02;
        else {
            boolean braking = want < 1e-6 || vx * wx + vz * wz < 0;
            double max = braking ? 0.085 : 0.07;
            if (winded && have > want) max = 0.016;
            step = Math.min(max, Math.max(0.018, d * (braking ? 0.38 : 0.32))) * Math.max(0.04, Math.min(1, grip));
        }
        if (step >= d) { x = wx; z = wz; } else { x = vx + dx / d * step; z = vz + dz / d * step; }
    }

    /**
     * One player's half of a two-body push. (rx, rz) is this player minus the other. Both clients run the same symmetric rule,
     * so momentum passes from the runner to the person they hit. Returns the closing speed, or 0 without contact.
     */
    public double push(double vx, double vz, double ox, double oz, double rx, double rz) {
        x = vx; z = vz;
        double d = Math.sqrt(rx * rx + rz * rz);
        if (d >= CONTACT || d < 1e-4) return 0;
        double nx = rx / d, nz = rz / d, closing = (ox - vx) * nx + (oz - vz) * nz;
        double j = Math.min(0.05, (CONTACT - d) * 0.14) + (closing > 0 ? Math.min(0.6, closing) * 0.56 : 0);
        x += nx * j; z += nz * j;
        return Math.max(0, closing);
    }
}
