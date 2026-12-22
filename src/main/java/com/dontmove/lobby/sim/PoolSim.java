package com.dontmove.lobby.sim;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic pool in table coordinates: x across (width W), z along (length L), centre at 0,0, blocks and blocks/tick.
 * Ball 0 is the cue ball. Pure logic, no Minecraft types.
 */
public final class PoolSim {
    public static final double W = 2.2, L = 4.4, R = 0.095, MAX_CUE = 0.85;
    private static final double CORNER = 0.175, SIDE = 0.16, MOUTH = 0.075, BALL_E = 0.96, RAIL_E = 0.78;
    /** Pocket centres, x then z. */
    public static final double[][] POCKETS = {{-W / 2, -L / 2}, {W / 2, -L / 2}, {-W / 2 - .05, 0}, {W / 2 + .05, 0}, {-W / 2, L / 2}, {W / 2, L / 2}};

    public final double[] x = new double[16], z = new double[16], vx = new double[16], vz = new double[16];
    public final boolean[] down = new boolean[16];
    /** Object balls pocketed by the current shot, in order. */
    public final List<Integer> potted = new ArrayList<>();
    public boolean scratched;
    /** Loudest contacts this tick, for sound: ball on ball, ball on cushion. */
    public double knock, rail;
    private boolean moving;

    public PoolSim() { rack(); }

    public void rack() {
        potted.clear(); scratched = moving = false;
        java.util.Arrays.fill(vx, 0); java.util.Arrays.fill(vz, 0); java.util.Arrays.fill(down, false);
        x[0] = 0; z[0] = L / 4;
        int[] order = {1, 9, 2, 10, 8, 3, 11, 4, 12, 5, 6, 13, 7, 14, 15};
        for (int row = 0, k = 0; row < 5; row++) for (int c = 0; c <= row; c++, k++) {
            x[order[k]] = (c - row / 2.0) * (2 * R + .0015);
            z[order[k]] = -L / 4 - row * (2 * R * .8675);
        }
    }

    public boolean moving() { return moving; }
    public int remaining() { int n = 0; for (int i = 1; i < 16; i++) if (!down[i]) n++; return n; }

    /** Strikes the cue ball. power 0..1. Ignored while balls roll or for a non-finite aim. */
    public boolean shoot(double dx, double dz, double power) {
        double len = Math.hypot(dx, dz);
        if (moving || down[0] || !(len > 1e-6) || !Double.isFinite(len) || !(power > 0)) return false;
        double v = MAX_CUE * Math.max(.04, Math.min(1, power));
        vx[0] = dx / len * v; vz[0] = dz / len * v;
        potted.clear(); scratched = false; moving = true;
        return true;
    }

    public void step() {
        knock = rail = 0;
        if (!moving) return;
        double max = 0;
        for (int i = 0; i < 16; i++) if (!down[i]) max = Math.max(max, Math.hypot(vx[i], vz[i]));
        int n = Math.max(1, (int) Math.ceil(max / (R * .3)));
        for (int s = 0; s < n; s++) substep(1.0 / n);
        moving = false;
        for (int i = 0; i < 16; i++) {
            if (down[i]) continue;
            double v = Math.hypot(vx[i], vz[i]), k = v < 1e-9 ? 0 : Math.max(0, v * .988 - .0016) / v;
            vx[i] *= k; vz[i] *= k;
            moving |= k > 0;
        }
        if (!moving && down[0]) { down[0] = false; spotCue(); }
    }

    private void substep(double dt) {
        for (int i = 0; i < 16; i++) {
            if (down[i]) continue;
            x[i] += vx[i] * dt; z[i] += vz[i] * dt;
            boolean mouth = false;
            for (int p = 0; p < 6; p++) {
                double d = Math.hypot(x[i] - POCKETS[p][0], z[i] - POCKETS[p][1]), r = p == 2 || p == 3 ? SIDE : CORNER;
                if (d < r) { pocket(i); break; }
                mouth |= d < r + MOUTH;
            }
            if (down[i]) continue;
            double lx = W / 2 - R, lz = L / 2 - R;
            if (mouth) { if (Math.abs(x[i]) > W / 2 + .02 || Math.abs(z[i]) > L / 2 + .02) pocket(i); continue; }
            if (Math.abs(x[i]) > lx) { x[i] = Math.copySign(lx, x[i]); if (vx[i] * x[i] > 0) { rail = Math.max(rail, Math.abs(vx[i])); vx[i] *= -RAIL_E; } }
            if (Math.abs(z[i]) > lz) { z[i] = Math.copySign(lz, z[i]); if (vz[i] * z[i] > 0) { rail = Math.max(rail, Math.abs(vz[i])); vz[i] *= -RAIL_E; } }
        }
        for (int i = 0; i < 16; i++) for (int j = i + 1; j < 16; j++) {
            if (down[i] || down[j]) continue;
            double dx = x[j] - x[i], dz = z[j] - z[i], d2 = dx * dx + dz * dz;
            if (d2 >= 4 * R * R || d2 < 1e-12) continue;
            double d = Math.sqrt(d2), nx = dx / d, nz = dz / d, push = (2 * R - d) / 2;
            x[i] -= nx * push; z[i] -= nz * push; x[j] += nx * push; z[j] += nz * push;
            double rel = (vx[i] - vx[j]) * nx + (vz[i] - vz[j]) * nz;
            if (rel <= 0) continue;
            double q = rel * (1 + BALL_E) / 2;
            vx[i] -= q * nx; vz[i] -= q * nz; vx[j] += q * nx; vz[j] += q * nz;
            knock = Math.max(knock, rel);
        }
    }

    private void pocket(int i) {
        down[i] = true; vx[i] = vz[i] = 0;
        if (i == 0) scratched = true; else potted.add(i);
    }

    /** Head spot, or the nearest free place along the head string. */
    private void spotCue() {
        for (int k = 0; k < 40; k++) {
            double cx = (k % 2 == 0 ? 1 : -1) * ((k + 1) / 2) * R * .9;
            boolean free = Math.abs(cx) < W / 2 - R;
            for (int i = 1; i < 16 && free; i++) free = down[i] || Math.hypot(x[i] - cx, z[i] - L / 4) > 2 * R + .002;
            if (free) { x[0] = cx; z[0] = L / 4; return; }
        }
        x[0] = 0; z[0] = L / 4;
    }
}
