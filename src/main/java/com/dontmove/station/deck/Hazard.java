package com.dontmove.station.deck;

import com.dontmove.core.Room;

/**
 * One machine hazard: a volume with a visible operating cycle that both sides derive from the shared machine clock.
 * Times in ticks. The cycle is idle, then warn, then on.
 */
public final class Hazard {
    public enum Kind { FAN, STEAM, WATER, ARC, HEAT, CRUSHER, INCINERATOR, VANES, BLADES }

    public final String name; public final Kind kind; public final Room room;
    /** Trigger volume; for VANES and BLADES also the bounds of the sweep around cx, cz. */
    public final double x0, y0, z0, x1, y1, z1;
    /** Push or eject direction in blocks per tick (horizontal unit plus lift). */
    public final double dx, dy, dz;
    public final int period, warn, on, offset;
    public final float damage;

    Hazard(String name, Kind kind, Room room, double[] box, double[] dir, int period, int warn, int on, int offset, float damage) {
        this.name = name; this.kind = kind; this.room = room;
        x0 = Math.min(box[0], box[3]); x1 = Math.max(box[0], box[3]); y0 = Math.min(box[1], box[4]); y1 = Math.max(box[1], box[4]); z0 = Math.min(box[2], box[5]); z1 = Math.max(box[2], box[5]);
        dx = dir[0]; dy = dir[1]; dz = dir[2]; this.period = period; this.warn = warn; this.on = on; this.offset = offset; this.damage = damage;
    }

    /** Tick inside the cycle, 0 = start of idle. */
    public int at(long clock) { return (int) Math.floorMod(clock + offset, (long) period); }
    public boolean warning(long clock) { int t = at(clock); return t >= period - on - warn && t < period - on; }
    public boolean active(long clock) { return at(clock) >= period - on; }
    /** Ticks since it switched on, or -1. */
    public int onFor(long clock) { int t = at(clock) - (period - on); return t >= 0 ? t : -1; }
    public double cx() { return (x0 + x1) / 2; }
    public double cy() { return (y0 + y1) / 2; }
    public double cz() { return (z0 + z1) / 2; }
    public boolean near(double x, double y, double z, double m) { return x > x0 - m && x < x1 + m && y > y0 - m && y < y1 + m && z > z0 - m && z < z1 + m; }
    /** Angle in radians of the first rotating arm. */
    public static double vaneAngle(double clock) { return clock * Math.PI * 2 / 200.0; }

    /** Visual intensity for flames, jets and sparks: 0 idle, up to .35 while warning, 1 while on. */
    public double level(double clock) { long c = (long) Math.floor(clock); return active(c) ? 1 : warning(c) ? .35 * (at(c) - (period - on - warn)) / warn : 0; }

    /** 0 (raised) to 1 (closed) for the crusher plate: fast drop, short hold, slow rise. */
    public double plate(double clock) {
        double t = Math.floorMod((long) Math.floor(clock) + offset, (long) period) + (clock - Math.floor(clock)) - (period - on);
        if (t < 0) return 0;
        if (t < 4) return (t / 4) * (t / 4);
        if (t < 16) return 1;
        return Math.max(0, 1 - (t - 16) / (on - 16));
    }
}
