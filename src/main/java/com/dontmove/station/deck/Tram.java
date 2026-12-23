package com.dontmove.station.deck;

import com.dontmove.core.Layout;

/**
 * The promenade line of Asterion Prime: two open carriages on raised beams, running from the fore boulevard round the Great Hall to
 * the aft boulevard and back. Their floor is level with the galleries. Position is a pure function of the machine clock.
 */
public final class Tram {
    public static final int LINES = 2, DWELL = 140, LEG = 300, PERIOD = 4 * (DWELL + LEG);
    public static final double HALF = 1.45, BOTTOM = 68, HEIGHT = 2;
    /** Corner points of the western line; the eastern one mirrors it. */
    private static final double[][] PATH = {{-4.5, -42.5}, {-4.5, -5.5}, {-16.5, -5.5}, {-16.5, 41.5}, {-4.5, 41.5}, {-4.5, 76.5}};
    /** Distances along the path at which a carriage stops: fore, the middle of the hall, aft. */
    private static final double[] STOP = {0, 37 + 12 + 24, 37 + 12 + 47 + 12 + 35};
    private Tram() {}

    public static boolean runs() { return Layout.now() == Layout.PRIME; }
    private static double phase(int line, double clock) { double t = (clock + line * PERIOD / 2.0) % PERIOD; return t < 0 ? t + PERIOD : t; }
    private static double way(int line, double clock) {
        double t = phase(line, clock); int leg = (int) (t / (DWELL + LEG)); double k = Math.max(0, t - leg * (DWELL + LEG) - DWELL) / LEG;
        k = k < .12 ? k * k / .24 / .88 : k > .88 ? 1 - (1 - k) * (1 - k) / .24 / .88 : (k - .06) / .88; // short ramps, steady cruise
        int[] order = {0, 1, 2, 1, 0}; double a = STOP[order[leg]], b = STOP[order[leg + 1]]; return a + (b - a) * k;
    }
    public static boolean moving(int line, long clock) { return phase(line, clock) % (DWELL + LEG) >= DWELL; }
    /** True on the tick a carriage leaves a stop. */
    public static boolean leaves(int line, long clock) { return moving(line, clock) && !moving(line, clock - 1); }
    public static boolean arrives(int line, long clock) { return !moving(line, clock) && moving(line, clock - 1); }
    private static double at(int line, double clock, int axis) {
        double s = way(line, clock);
        for (int i = 1; i < PATH.length; i++) {
            double l = Math.abs(PATH[i][0] - PATH[i - 1][0]) + Math.abs(PATH[i][1] - PATH[i - 1][1]);
            if (s <= l || i == PATH.length - 1) { double k = Math.min(1, s / l), v = PATH[i - 1][axis] + (PATH[i][axis] - PATH[i - 1][axis]) * k; return axis == 0 && line == 1 ? -v : v; } s -= l;
        }
        return 0;
    }
    public static double x(int line, double clock) { return at(line, clock, 0); }
    public static double z(int line, double clock) { return at(line, clock, 1); }

    /** Beams, pylons and buffers. The third map only. */
    static void build(Deck d) {
        for (int m = 0; m < 2; m++) for (int i = 1; i < PATH.length; i++) {
            double[] a = PATH[i - 1], b = PATH[i]; boolean ax = a[1] == b[1]; int n = (int) Math.round(Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]));
            for (int k = i == 1 ? -1 : 0; k <= n + (i == PATH.length - 1 ? 1 : 0); k++) {
                double px = a[0] + (b[0] - a[0]) * k / n, pz = a[1] + (b[1] - a[1]) * k / n; int x = (int) Math.floor(m == 1 ? -px : px), z = (int) Math.floor(pz);
                d.set(x, 67, z, k % 6 == 3 ? "strip_atrium" : ax ? "titanium_rib[axis=x]" : "titanium_rib[axis=z]");
                boolean post = i == 1 ? k == 1 || k == 12 || k == 23 : i == 3 ? k == 0 || k == 13 || k == 35 || k == n : i == 5 && (k == 14 || k == 25 || k == n - 1);
                if (post) for (int y = Deck.F; y < 67; y++) d.set(x, y, z, y == Deck.F ? "titanium" : y == 66 ? "titanium_panel" : "alu_panel");
            }
        }
    }
    /** Everything the carriages and their riders sweep must stay free of solid blocks. */
    static void check(Deck d) {
        for (int line = 0; line < 2; line++) for (int t = 0; t < PERIOD / 2; t += 3) {
            double x = x(line, t - line * PERIOD / 2.0), z = z(line, t - line * PERIOD / 2.0);
            for (int i = (int) Math.floor(x - HALF); i <= Math.floor(x + HALF); i++) for (int j = (int) Math.floor(z - HALF); j <= Math.floor(z + HALF); j++) for (int y = 68; y < 72; y++) {
                Spec s = d.get(i, y, j); if (s != null && Defs.boxes(s).length > 0) { String p = "carriage hits " + s + " at " + i + "," + y + "," + j; if (!d.problems.contains(p)) d.problems.add(p); }
            }
        }
    }
}
