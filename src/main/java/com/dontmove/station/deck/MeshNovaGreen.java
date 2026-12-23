package com.dontmove.station.deck;

import static com.dontmove.station.deck.Meshes.GLOW;
import static com.dontmove.station.deck.Meshes.HOLO;
import static com.dontmove.station.deck.Meshes.LIT;

/** Moving set pieces of the fourth map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaGreen {
    private static final double TAU = Math.PI * 2;
    private MeshNovaGreen() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return new double[]{5, 3, 11}; }
    static void build(String kind, Meshes.Pen p, double t) { lanterns(p, t); }
    private static double ease(double k) { k = Math.max(0, Math.min(1, k)); return k * k * (3 - 2 * k); }

    private static final int[] PAPER = {0xFFFFB85A, 0xFFFFD08A, 0xFFFF9A6A, 0xFFFFE2A8, 0xFFFF86A8};
    /** A paper lantern standing on y 0: lit skin between two wooden caps, ribs, a flame in the open top. */
    private static void lantern(Meshes.Pen p, double s, int c, double glow) {
        p.box(-.34 * s, 0, -.34 * s, .34 * s, .07 * s, .34 * s, -1, "wood_dark", LIT); p.box(-.27 * s, .07 * s, -.27 * s, .27 * s, .66 * s, .27 * s, c, null, GLOW); p.box(-.33 * s, .66 * s, -.33 * s, .33 * s, .73 * s, .33 * s, -1, "wood_dark", LIT);
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) p.box(i * .265 * s - .032 * s, .05 * s, j * .265 * s - .032 * s, i * .265 * s + .032 * s, .69 * s, j * .265 * s + .032 * s, -1, "wood_dark", LIT);
        p.quad(-.5 * s, .9 * s, 0, s, 0, 0, 0, -1.1 * s, 0, Meshes.alpha(c, .13 * glow), null, HOLO); p.quad(0, .9 * s, -.5 * s, 0, 0, s, 0, -1.1 * s, 0, Meshes.alpha(c, .13 * glow), null, HOLO);
    }
    /** The flotilla: two rounds of floating lanterns turning against each other, and a slow spiral of others that take leave of the water. */
    private static void lanterns(Meshes.Pen p, double t) {
        for (int k = 0; k < 2; k++) { int n = k == 0 ? 4 : 7; double r = k == 0 ? 1.75 : 2.95, w = k == 0 ? .0045 : -.003;
            for (int i = 0; i < n; i++) {
                double a = i * TAU / n + t * w + k, bob = .035 * Math.sin(t * .05 + i * 2.1 + k); p.at(Math.sin(a) * r, -2.44 + bob, Math.cos(a) * r).yaw(a + .3 * Math.sin(t * .01 + i)); lantern(p, .85, PAPER[(i * 2 + k) % 5], .8 + .2 * Math.sin(t * .13 + i * 1.9));
                double q = (t * .011 + i * .37) % 1, e = .4 + q * .5; p.at(Math.sin(a) * r, -2.47, Math.cos(a) * r).yaw(a); int c = Meshes.alpha(0xFFE0A0, .35 * (1 - q)); p.quad(-e, 0, -e, 2 * e, 0, 0, 0, 0, .05, c, null, HOLO); p.quad(-e, 0, e, 2 * e, 0, 0, 0, 0, .05, c, null, HOLO); p.quad(-e, 0, -e, .05, 0, 0, 0, 0, 2 * e, c, null, HOLO); p.quad(e, 0, -e, .05, 0, 0, 0, 0, 2 * e, c, null, HOLO);
            } }
        int n = 11; for (int i = 0; i < n; i++) {
            double k = (t * .00065 + i / (double) n) % 1, a = i * 2.4 + k * 5.2, r = 1.15 + 1.9 * Math.sin(k * Math.PI * .8), s = .95 * ease(k * 9) * ease((1 - k) * 7); if (s < .03) continue;
            p.at(Math.cos(a) * r, -1.4 + k * 9.6 + .1 * Math.sin(t * .03 + i), Math.sin(a) * r).yaw(a * .7).roll(.07 * Math.sin(t * .025 + i * 1.3)); lantern(p, s, PAPER[(i * 3 + 1) % 5], 1); p.box(-.02 * s, -.5 * s, -.02 * s, .02 * s, 0, .02 * s, 0xFFFF6A5A, null, GLOW);
        }
        // the stone lantern on the islet they gather around, with moths of light
        p.at(0, 0, 0); p.box(-.3, -.5, -.3, .3, -.38, .3, -1, "ivory", LIT); p.box(-.16, -.38, -.16, .16, .02, .16, -1, "ivory_panel", LIT); p.box(-.34, .02, -.34, .34, .12, .34, -1, "ivory", LIT); p.box(-.22, .12, -.22, .22, .5, .22, 0xFFFFE2A0, null, GLOW); p.box(-.46, .5, -.46, .46, .62, .46, -1, "titanium", LIT); p.box(-.28, .62, -.28, .28, .74, .28, -1, "titanium", LIT); p.box(-.07, .74, -.07, .07, .95, .07, -1, "ivory", LIT);
        for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) p.box(i * .23 - .05, .1, j * .23 - .05, i * .23 + .05, .53, j * .23 + .05, -1, "ivory", LIT);
        for (int i = 0; i < 26; i++) { double a = t * (.006 + i % 5 * .002) + i * 2.4, r = 1.1 + i % 7 * .42, y = -1.2 + i % 9 * .85 + .5 * Math.sin(t * .02 + i * 1.7); p.at(Math.cos(a) * r, y, Math.sin(a) * r); p.cube(0, 0, 0, .035, Meshes.alpha(0xFFF0A8, .45 + .4 * Math.sin(t * .09 + i * 3)), null, HOLO); }
    }

    private static final int BOWLS = 7; private static final double STEP = 1.02, DROP = 1.42, REACH = 1.72, TOP = 9.1, CYCLE = 300;
}
