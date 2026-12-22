package com.dontmove.station.deck;

/** The cargo crane's fixed schedule, shared by both sides. The load is a 3x2x2 container whose roof can be ridden. */
public final class Crane {
    public static final double HALF_X = 1.5, HALF_Z = 1, HEIGHT = 2, BOTTOM = 68;
    public static final int PERIOD = 480;
    /** Ends of the run: centre of the load. */
    private static final double AX = -58, BX = -44, AZ = 20;
    private Crane() {}
    /** Travel fraction: rests at each end for 5 seconds. */
    private static double s(double clock) {
        double t = clock % PERIOD; if (t < 0) t += PERIOD;
        double k = t < 100 ? 0 : t < 240 ? (t - 100) / 140 : t < 340 ? 1 : 1 - (t - 340) / 140; return k * k * (3 - 2 * k);
    }
    /** Centre of the load's underside in world coordinates. */
    public static double x(double clock) { return AX + (BX - AX) * s(clock); }
    public static double z(double clock) { return AZ; }
    public static boolean alongX() { return true; }
    public static boolean moving(long clock) { int t = Math.floorMod(clock, PERIOD); return t >= 100 && t < 240 || t >= 340; }
}
