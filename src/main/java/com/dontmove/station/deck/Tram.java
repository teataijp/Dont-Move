package com.dontmove.station.deck;

import com.dontmove.core.Layout;

/**
 * The carriage of Asterion Nova: closed, on a raised beam from the hall round the corner of the boulevard and back, to look at only.
 * Position is a pure function of the machine clock.
 */
public final class Tram {
    public static final int LINES = 1, DWELL = 140, LEG = 300, PERIOD = 4 * (DWELL + LEG);
    /** Corner points of the line, and the distances along it at which the carriage stops. */
    private static final double[][] PATH = {{-1.5, -7.5}, {33.5, -7.5}, {33.5, 28.5}};
    private static final double[] STOP = {0, 24, 71};
    /** Solid up to its roof, so nobody can stand on it. */
    public static final double HALF = 1.45, BOTTOM = 68, HEIGHT = 4;
    /** Carriages on the map in play. */
    public static int lines() { return Layout.now() == Layout.NOVA ? 1 : 0; }
    private Tram() {}

    private static double phase(int line, double clock) { double t = (clock + line * PERIOD / 2.0) % PERIOD; return t < 0 ? t + PERIOD : t; }
    private static double way(int line, double clock) {
        double t = phase(line, clock); int leg = (int) (t / (DWELL + LEG)); double k = Math.max(0, t - leg * (DWELL + LEG) - DWELL) / LEG;
        k = k < .12 ? k * k / .24 / .88 : k > .88 ? 1 - (1 - k) * (1 - k) / .24 / .88 : (k - .06) / .88; // short ramps, steady cruise
        int[] order = {0, 1, 2, 1, 0}; double a = STOP[order[leg]], b = STOP[order[leg + 1]]; return a + (b - a) * k;
    }
    public static boolean moving(int line, long clock) { return phase(line, clock) % (DWELL + LEG) >= DWELL; }
    /** True on the tick a carriage leaves a stop. */
    public static boolean leaves(int line, long clock) { return moving(line, clock) && !moving(line, clock - 1); }
    private static double at(int line, double clock, int axis) {
        double s = way(line, clock);
        for (int i = 1; i < PATH.length; i++) {
            double l = Math.abs(PATH[i][0] - PATH[i - 1][0]) + Math.abs(PATH[i][1] - PATH[i - 1][1]);
            if (s <= l || i == PATH.length - 1) { double k = Math.min(1, s / l), v = PATH[i - 1][axis] + (PATH[i][axis] - PATH[i - 1][axis]) * k; return v; } s -= l;
        }
        return 0;
    }
    public static double x(int line, double clock) { return at(line, clock, 0); }
    public static double z(int line, double clock) { return at(line, clock, 1); }

    /** Beam and pylons. */
    static void build(Deck d) {
        for (int i = 1; i < PATH.length; i++) {
            double[] a = PATH[i - 1], b = PATH[i]; boolean ax = a[1] == b[1]; int n = (int) Math.round(Math.abs(a[0] - b[0]) + Math.abs(a[1] - b[1]));
            for (int k = i == 1 ? -1 : 0; k <= n + (i == PATH.length - 1 ? 1 : 0); k++) {
                double px = a[0] + (b[0] - a[0]) * k / n, pz = a[1] + (b[1] - a[1]) * k / n; int x = (int) Math.floor(px), z = (int) Math.floor(pz);
                d.set(x, 67, z, k % 6 == 3 ? "strip_atrium" : ax ? "titanium_rib[axis=x]" : "titanium_rib[axis=z]");
                boolean post = i == 1 ? k == 11 || k == 23 || k == n : k == 12 || k == 24 || k == n - 1;
                if (post) for (int y = Deck.F; y < 67; y++) d.set(x, y, z, y == Deck.F ? "titanium" : y == 66 ? "titanium_panel" : "alu_panel");
            }
        }
    }
    /** Everything the carriages and their riders sweep must stay free of solid blocks. */
    static void check(Deck d) {
        for (int line = 0; line < lines(); line++) for (int t = 0; t < PERIOD / 2; t += 3) {
            double x = x(line, t - line * PERIOD / 2.0), z = z(line, t - line * PERIOD / 2.0);
            for (int i = (int) Math.floor(x - HALF); i <= Math.floor(x + HALF); i++) for (int j = (int) Math.floor(z - HALF); j <= Math.floor(z + HALF); j++) for (int y = 68; y < 72; y++) {
                Spec s = d.get(i, y, j); if (s != null && Defs.boxes(s).length > 0) { String p = "carriage hits " + s + " at " + i + "," + y + "," + j; if (!d.problems.contains(p)) d.problems.add(p); }
            }
        }
    }
}
