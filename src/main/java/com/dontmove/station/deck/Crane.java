package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** The cargo crane's fixed schedule, shared by both sides. The load is a 3x2x2 container whose roof can be ridden. */
public final class Crane {
    public static final double HALF_X = 1.5, HALF_Z = 1, HEIGHT = 2, BOTTOM = 68;
    public static final int PERIOD = 480;
    private static final View V = new View(null, Room.CARGO, "cargo", "");
    private Crane() {}
    /** Travel fraction: rests at each end for 5 seconds. */
    private static double s(double clock) {
        double t = clock % PERIOD; if (t < 0) t += PERIOD;
        double k = t < 100 ? 0 : t < 240 ? (t - 100) / 140 : t < 340 ? 1 : 1 - (t - 340) / 140; return k * k * (3 - 2 * k);
    }
    /** Centre of the load's underside in world coordinates. */
    public static double x(double clock) { double c = 16.5 + 9.3 * s(clock); return V.wxd(c, -36) + .5; }
    public static double z(double clock) { double c = 16.5 + 9.3 * s(clock); return V.wzd(c, -36) + .5; }
    /** The long axis follows the canonical x axis. */
    public static boolean alongX() { return (V.q & 1) == 0; }
    public static boolean moving(long clock) { int t = Math.floorMod(clock, PERIOD); return t >= 100 && t < 240 || t >= 340; }
}
