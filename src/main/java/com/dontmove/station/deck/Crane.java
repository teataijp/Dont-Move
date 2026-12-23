package com.dontmove.station.deck;

import com.dontmove.core.Layout;
import com.dontmove.core.Room;

/** The cargo crane's fixed schedule, shared by both sides. The load is a 3x2x2 container whose roof can be ridden. */
public final class Crane {
    public static final double HALF_X = 1.5, HALF_Z = 1, HEIGHT = 2, BOTTOM = 68;
    public static final int PERIOD = 480;
    /** Ends of the run: centre of the load. */
    private static final double AX = -58, BX = -44, AZ = 20;
    /** The first map: along the canonical x axis of its Cargo wedge. */
    private static final WheelView WHEEL = new WheelView(null, Room.CARGO, "cargo", "");
    private static boolean wheel() { return Layout.now() == Layout.WHEEL; }
    private static double run(double clock) { return 16.5 + 9.3 * s(clock); }
    private Crane() {}
    /** Travel fraction: rests at each end for 5 seconds. */
    private static double s(double clock) {
        double t = clock % PERIOD; if (t < 0) t += PERIOD;
        double k = t < 100 ? 0 : t < 240 ? (t - 100) / 140 : t < 340 ? 1 : 1 - (t - 340) / 140; return k * k * (3 - 2 * k);
    }
    /** Centre of the load's underside in world coordinates. */
    public static double x(double clock) { return wheel() ? WHEEL.wxd(run(clock), -36) + .5 : nova() ? NX0 + (NX1 - NX0) * s(clock) : prime() ? PX : AX + (BX - AX) * s(clock); }
    public static double z(double clock) { return wheel() ? WHEEL.wzd(run(clock), -36) + .5 : nova() ? NZ : prime() ? PA + (PB - PA) * s(clock) : AZ; }
    /** Asterion Prime: north to south through the west hold. */
    private static final double NX0 = -8, NX1 = 3.5, NZ = 17;
    private static boolean nova() { return Layout.now() == Layout.NOVA; }
    private static final double PX = -56, PA = 33.5, PB = 54;
    private static boolean prime() { return Layout.now() == Layout.PRIME; }
    public static boolean alongX() { return wheel() ? (WHEEL.q & 1) == 0 : !prime(); }
    public static boolean moving(long clock) { int t = Math.floorMod(clock, PERIOD); return t >= 100 && t < 240 || t >= 340; }
}
