package com.dontmove.lobby.sim;

/** Heavy bag on a pivot. One peak reading per swing; the machine rearms itself once the bag has settled. */
public final class BagSim {
    public static final int MAX = 999, SHOW = 50;
    public double angleX, angleZ;
    private double vx, vz;
    /** Ticks since the last accepted hit, and its reading. */
    public int since = 1000, peak;

    public boolean ready() { return since >= SHOW && Math.abs(angleX) + Math.abs(angleZ) < .05 && Math.abs(vx) + Math.abs(vz) < .02; }

    /** Reading for a punch: wind-up ticks (best at 20, falling away when overheld) plus closing speed in blocks/tick. */
    public static int punch(int windup, double closing) {
        double w = Math.max(0, Math.min(40, windup)), c = w <= 20 ? w / 20 : Math.max(.55, 1 - (w - 20) / 30);
        return clamp(120 + 520 * c * c + 900 * Math.max(0, Math.min(.4, closing)));
    }
    /** Reading for something flying into the bag. */
    public static int impact(double mass, double speed) { return clamp(60 + mass * Math.max(0, Math.min(3, speed)) * 420); }
    private static int clamp(double v) { return Double.isFinite(v) ? (int) Math.round(Math.max(1, Math.min(MAX, v))) : 1; }

    /** Applies the swing along (dx,dz). Returns false, changing nothing, while the previous swing is still being shown. */
    public boolean hit(int reading, double dx, double dz) {
        double l = Math.hypot(dx, dz);
        if (!ready() || !(l > 1e-6)) return false;
        double k = .03 + .16 * reading / MAX;
        vx += dx / l * k; vz += dz / l * k;
        since = 0; peak = reading;
        return true;
    }

    public void step() {
        if (since < 1000) since++;
        vx = (vx - .035 * Math.sin(angleX)) * .94; vz = (vz - .035 * Math.sin(angleZ)) * .94;
        angleX = Math.max(-1.1, Math.min(1.1, angleX + vx)); angleZ = Math.max(-1.1, Math.min(1.1, angleZ + vz));
        if (Math.abs(angleX) + Math.abs(vx) < .002) angleX = vx = 0;
        if (Math.abs(angleZ) + Math.abs(vz) < .002) angleZ = vz = 0;
    }
}
