package com.dontmove.lobby.sim;

/** Rim contact and two ordered score sensors for one hoop, relative to the rim centre. Pure logic. */
public final class HoopSim {
    public static final double RIM = .46, TUBE = .035, LOWER = -.42;

    /** Per-ball progress through the sensors. */
    public static final class Pass { boolean upper, fromBelow; }

    private HoopSim() {}

    /**
     * Feeds one straight movement of a ball centre from a to b (rim-relative). True exactly once per legal downward pass:
     * the upper sensor, then the lower one, without leaving the net or having come up through the rim.
     */
    public static boolean sense(Pass p, double ax, double ay, double az, double bx, double by, double bz) {
        if (Math.hypot(bx, bz) > RIM + .12 && (Math.hypot(ax, az) > RIM + .12 || by > .3 || by < LOWER - .3)) { p.upper = p.fromBelow = false; }
        if (ay <= 0 && by > 0 && inside(ax, ay, az, bx, by, bz, 0, RIM)) { p.fromBelow = true; p.upper = false; }
        if (ay > 0 && by <= 0) p.upper = !p.fromBelow && inside(ax, ay, az, bx, by, bz, 0, RIM);
        if (ay > LOWER && by <= LOWER) {
            boolean scored = p.upper && inside(ax, ay, az, bx, by, bz, LOWER, RIM + .1);
            p.upper = p.fromBelow = false;
            return scored;
        }
        return false;
    }

    private static boolean inside(double ax, double ay, double az, double bx, double by, double bz, double plane, double radius) {
        double t = Math.abs(by - ay) < 1e-12 ? 1 : (plane - ay) / (by - ay);
        return Math.hypot(ax + (bx - ax) * t, az + (bz - az) * t) < radius;
    }

    /** Resolves a ball of radius r at p with velocity v (both rim-relative, modified in place) against the rim tube. Returns contact speed or 0. */
    public static double rim(double[] p, double[] v, double r) {
        double h = Math.hypot(p[0], p[2]);
        double cx = h < 1e-6 ? RIM : p[0] / h * RIM, cz = h < 1e-6 ? 0 : p[2] / h * RIM;
        double nx = p[0] - cx, ny = p[1], nz = p[2] - cz, d = Math.sqrt(nx * nx + ny * ny + nz * nz), min = r + TUBE;
        if (d >= min || d < 1e-9) return 0;
        nx /= d; ny /= d; nz /= d;
        for (int i = 0; i < 3; i++) p[i] += (i == 0 ? nx : i == 1 ? ny : nz) * (min - d);
        double vn = v[0] * nx + v[1] * ny + v[2] * nz;
        if (vn >= 0) return 0;
        double k = 1.6 * vn;
        v[0] -= k * nx; v[1] -= k * ny; v[2] -= k * nz;
        return -vn;
    }
}
