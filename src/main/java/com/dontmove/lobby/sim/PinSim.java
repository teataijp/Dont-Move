package com.dontmove.lobby.sim;

/**
 * Ten physical bowling pins. Lane coordinates: x across (centre 0), z increasing toward the bowler; the head pin is at z = 0
 * and the back row at negative z. Upright pins are discs that wobble and topple; toppled pins sweep others as capsules.
 */
public final class PinSim {
    public static final double R = .13, H = .85, SPACING = .58, LANE = 1.5, WALL = 2.45, BACK = -4.4, PIT = -2.5, FRONT = 1.6;
    private static final double CRITICAL = .2, G = .055;
    public final double[] x = new double[10], z = new double[10], y = new double[10], tilt = new double[10], dir = new double[10];
    private final double[] vx = new double[10], vz = new double[10], vy = new double[10], spin = new double[10];
    public final boolean[] gone = new boolean[10];
    /** Hardest contact this tick, for sound. */
    public double clatter;
    private boolean active;

    public PinSim() { reset(); }

    public void reset() {
        for (int row = 0, i = 0; row < 4; row++) for (int c = 0; c <= row; c++, i++) {
            x[i] = (c - row / 2.0) * SPACING; z[i] = -row * SPACING * .866;
            y[i] = tilt[i] = dir[i] = vx[i] = vz[i] = vy[i] = spin[i] = 0; gone[i] = false;
        }
        active = false;
    }

    public boolean fallen(int i) { return gone[i] || tilt[i] > .7 || Math.abs(x[i]) > LANE || z[i] < PIT; }
    public int count() { int n = 0; for (int i = 0; i < 10; i++) if (fallen(i)) n++; return n; }
    public boolean moving() { return active; }
    /** Takes the fallen pins off the lane and squares up the rest where they stand. */
    public void sweep() { for (int i = 0; i < 10; i++) { if (fallen(i)) gone[i] = true; else { tilt[i] = spin[i] = 0; } vx[i] = vz[i] = vy[i] = 0; } active = false; }

    /**
     * A foreign body (ball or tumbling player) moving from (x0,z0) by (dx,dz) this tick. Returns its velocity change {dvx, dvz}.
     * The path is swept in small steps so a fast body can never skip a pin.
     */
    public double[] strike(double x0, double z0, double dx, double dz, double radius, double mass) { return strike(x0, z0, dx, dz, dx, dz, radius, mass); }

    /** As above for one piece of a tick: (dx,dz) is the movement of this piece, (bvx,bvz) the body's speed per whole tick. */
    public double[] strike(double x0, double z0, double dx, double dz, double bvx, double bvz, double radius, double mass) {
        double sx = bvx, sz = bvz;
        if (!Double.isFinite(x0 + z0 + dx + dz + bvx + bvz)) return new double[2];
        int n = Math.min(400, Math.max(1, (int) Math.ceil(Math.hypot(dx, dz) / .06)));
        double px = x0, pz = z0;
        for (int s = 0; s <= n; s++) {
            for (int i = 0; i < 10; i++) {
                if (gone[i] || y[i] < -.2 || y[i] > .5) continue;
                double[] c = closest(i, px, pz);
                double ex = c[0] - px, ez = c[1] - pz, d = Math.hypot(ex, ez), min = radius + R;
                if (d >= min) continue;
                if (d < 1e-6) { ex = 1; ez = 0; d = 1; }
                double nx = ex / d, nz = ez / d;
                x[i] += nx * (min - d); z[i] += nz * (min - d);
                double rel = (bvx - vx[i]) * nx + (bvz - vz[i]) * nz;
                if (rel <= 0) continue;
                double j = rel * 1.6 * mass / (mass + 1);
                kick(i, nx * j, nz * j);
                bvx -= nx * j / mass; bvz -= nz * j / mass;
            }
            px += dx / n; pz += dz / n;
        }
        return new double[]{bvx - sx, bvz - sz};
    }

    private void kick(int i, double ix, double iz) {
        double p = Math.hypot(ix, iz);
        active = true; clatter = Math.max(clatter, p);
        vx[i] += ix * .8; vz[i] += iz * .8;
        double cap = 1.2, v = Math.hypot(vx[i], vz[i]);
        if (v > cap) { vx[i] *= cap / v; vz[i] *= cap / v; }
        if (tilt[i] < .5) { dir[i] = Math.atan2(ix, iz); spin[i] = Math.min(.5, spin[i] + p * 1.9); if (p > .22) vy[i] = Math.min(.2, p * .3); }
        else dir[i] += (ix * Math.cos(dir[i]) - iz * Math.sin(dir[i])) * .8;
    }

    /** Point of pin i nearest to (px,pz): its base disc while upright, its body segment while leaning or down. */
    private double[] closest(int i, double px, double pz) {
        double len = Math.sin(tilt[i]) * (H - R), dx = Math.sin(dir[i]) * len, dz = Math.cos(dir[i]) * len, l2 = dx * dx + dz * dz;
        double t = l2 < 1e-6 ? 0 : Math.max(0, Math.min(1, ((px - x[i]) * dx + (pz - z[i]) * dz) / l2));
        return new double[]{x[i] + dx * t, z[i] + dz * t};
    }

    public void step() {
        clatter = 0;
        if (!active) return;
        for (int s = 0; s < 6; s++) substep(1 / 6.0);
        active = false;
        for (int i = 0; i < 10; i++) if (!gone[i]) active |= Math.hypot(vx[i], vz[i]) > .004 || Math.abs(spin[i]) > .004 || tilt[i] > .01 && tilt[i] < 1.55 || Math.abs(vy[i]) > .02;
    }

    private void substep(double dt) {
        for (int i = 0; i < 10; i++) {
            if (gone[i]) continue;
            x[i] += vx[i] * dt; z[i] += vz[i] * dt;
            double floor = Math.abs(x[i]) > LANE || z[i] < PIT ? -.45 : 0;
            vy[i] -= G * dt; y[i] += vy[i] * dt;
            if (y[i] <= floor) { y[i] = floor; vy[i] = 0; double v = Math.hypot(vx[i], vz[i]), k = v < 1e-9 ? 0 : Math.max(0, v - .014 * dt) / v; vx[i] *= k; vz[i] *= k; }
            if (Math.abs(x[i]) > WALL) { x[i] = Math.copySign(WALL, x[i]); vx[i] *= -.35; }
            if (z[i] < BACK) { z[i] = BACK; vz[i] *= -.2; }
            if (z[i] > FRONT) { z[i] = FRONT; vz[i] *= -.3; }
            if (tilt[i] > 0 || spin[i] > 0) {
                spin[i] += (tilt[i] < CRITICAL ? -.03 : .045 * Math.sin(tilt[i]) + .012) * dt;
                tilt[i] += spin[i] * dt;
                if (tilt[i] <= 0) { tilt[i] = 0; spin[i] = 0; }
                if (tilt[i] >= Math.PI / 2) { tilt[i] = Math.PI / 2; spin[i] = 0; }
            }
        }
        for (int i = 0; i < 10; i++) for (int j = 0; j < 10; j++) {
            if (i == j || gone[i] || gone[j] || Math.abs(y[i] - y[j]) > .5) continue;
            // j as a point (base), i as a capsule; the pair is visited both ways round.
            double[] c = closest(i, x[j], z[j]);
            double ex = x[j] - c[0], ez = z[j] - c[1], d = Math.hypot(ex, ez), min = 2 * R * .92;
            if (d >= min || d < 1e-9) continue;
            double nx = ex / d, nz = ez / d, half = (min - d) / 2;
            x[j] += nx * half; z[j] += nz * half; x[i] -= nx * half; z[i] -= nz * half;
            double lean = tilt[i] > CRITICAL && tilt[i] < 1.5 ? Math.max(0, spin[i]) * H * .5 * (Math.sin(dir[i]) * nx + Math.cos(dir[i]) * nz) : 0;
            double rel = (vx[i] - vx[j]) * nx + (vz[i] - vz[j]) * nz + Math.max(0, lean);
            if (rel <= .004) continue;
            double q = rel * .95;
            kick(j, nx * q, nz * q);
            vx[i] -= nx * q * .6; vz[i] -= nz * q * .6;
        }
    }
}
