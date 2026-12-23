package com.dontmove.station.deck;

import static com.dontmove.station.deck.Meshes.GLOW;
import static com.dontmove.station.deck.Meshes.HOLO;
import static com.dontmove.station.deck.Meshes.LIT;

/** Moving set pieces of the western pavilions. t is the machine clock in ticks; everything is a pure function of it. */
final class MeshPrimeWest {
    private static final double TAU = Math.PI * 2;
    private MeshPrimeWest() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return switch (kind) { case "bloom" -> new double[]{9, 3, 17}; case "sortwheel" -> new double[]{8, 8, 8}; default -> new double[]{6, 11, 8}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "bloom" -> bloom(p, t); case "sortwheel" -> sortwheel(p, t); default -> grinder(p, t); } }
    /** Thin sheet along the local z axis, visible from both sides. */
    private static void leaf(Meshes.Pen p, double w, double z0, double z1, int c, String tex, int mode) { p.quad(-w, .025, z0, 2 * w, 0, 0, 0, 0, z1 - z0, c, tex, mode); p.quad(-w, -.025, z1, 2 * w, 0, 0, 0, 0, z0 - z1, c, tex, mode); }
    private static double ease(double k) { k = Math.max(0, Math.min(1, k)); return k * k * (3 - 2 * k); }

    /** The great lotus: three wreaths of petals that open and close like breathing, a crown of light and pollen rising to the roof. */
    private static void bloom(Meshes.Pen p, double t) {
        double open = ease(.5 + .62 * Math.sin(t * .0065));
        double[][] ring = {{10, 1.7, 1.45, .62, 1.18, 1.25}, {8, 1.4, 1.3, .3, .86, 1.15}, {6, .9, 1.15, .1, .5, 1}}; int[][] c = {{0xFFE070C4, 0xFFF08AD2, 0xFFFFA4E0, 0xFFFFC0EA, 0xFFFFDCF5}, {0xFFEE8CD0, 0xFFFFA8E0, 0xFFFFC0EA, 0xFFFFD6F2, 0xFFFFECFA}, {0xFFF6B4DE, 0xFFFFC8E8, 0xFFF8CCE8, 0xFFFFE2F4, 0xFFFFF4FC}}; double[] w = {.5, .86, 1, .82, .42};
        for (int k = 0; k < 3; k++) for (int i = 0; i < ring[k][0]; i++) {
            double a = (i + k * .5) * TAU / ring[k][0], lean = ring[k][3] + (ring[k][4] - ring[k][3]) * open + .03 * Math.sin(t * .02 + i * 1.7), r = ring[k][1], y = .1;
            // lean is measured from the vertical: a bowl at the foot, upright in the middle, the tip curling outward
            for (int s = 0; s < 5; s++) {
                double d = lean + (s == 0 ? .5 : s == 1 ? .15 : s == 2 ? -.15 : s == 3 ? -.25 : .1 + .4 * open), L = ring[k][2] * (s == 4 ? .8 : 1), W = w[s] * ring[k][5]; p.at(Math.sin(a) * r, y, Math.cos(a) * r).yaw(a).pitch(d - Math.PI / 2);
                leaf(p, W, -.06, L, c[k][s], "white", LIT); p.quad(-.05, .05, 0, .1, 0, 0, 0, 0, L, k == 2 ? 0xFFFFE9A0 : 0xFFFF9AE0, null, GLOW); p.quad(-W, .06, 0, 2 * W, 0, 0, 0, 0, L, Meshes.alpha(0xFF8AD8, .10 + .05 * s), null, HOLO); p.quad(-W, -.06, L, 2 * W, 0, 0, 0, 0, -L, Meshes.alpha(0xFF7AD4, .16 + .04 * s), null, HOLO); if (s == 4) leaf(p, W * .5, L, L + .35, 0xFFFFD4F2, null, GLOW);
                r += Math.sin(d) * L; y += Math.cos(d) * L;
            }
        }
        // seed head and stamens
        p.at(0, .9, 0).yaw(t * .004); p.ring(.75, .5, 1.1, 12, 0xFFFFD98A, "ivory", LIT, 0); p.ring(.5, .5, 1.2, 10, 0xFFFFE9A8, null, GLOW, 0);
        for (int i = 0; i < 16; i++) { double a = i * TAU / 16 + t * .004, h = 1.5 + .25 * Math.sin(t * .03 + i * 2.3) + (i & 1) * .5; p.at(0, 1.2, 0).yaw(a).pitch(-1.05 + .2 * (1 - open)); p.box(-.025, -.025, .5, .025, .025, .5 + h, 0xFFFFE27A, null, GLOW); p.cube(0, 0, .55 + h, .1, 0xFFFFF4C0, null, GLOW); }
        // a double helix of pollen climbs out of the flower while it is open
        for (int i = 0; i < 72; i++) { double k = (t * .0022 + i / 72.0) % 1, a = k * 11 + (i & 1) * Math.PI + t * .006, r = .5 + 2.6 * Math.sin(k * Math.PI) * (.35 + .65 * open); p.at(Math.cos(a) * r, 2 + k * 14, Math.sin(a) * r).yaw(a); double q = .07 + .07 * (1 - k); int hue = Meshes.alpha(i % 3 == 0 ? 0xFFB0E8 : 0xFFF0A0, (.35 + .65 * open) * Math.min(1, 5 * (1 - k))); p.quad(-q, q, 0, 2 * q, 0, 0, 0, -2 * q, 0, hue, null, HOLO); p.quad(0, q, -q, 0, 0, 2 * q, 0, -2 * q, 0, hue, null, HOLO); }
        for (int i = 0; i < 10; i++) { p.at(0, 1.6, 0).yaw(i * TAU / 10 + t * .003); p.quad(-.22, 0, .35, .44, 0, 0, 0, 12, 1.3 + open, Meshes.alpha(0xFFC8F0, .03 + .05 * open), null, HOLO); }
        // rings spreading over the water
        for (int i = 0; i < 3; i++) { double k = (t * .006 + i / 3.0) % 1; double r = 3.6 + k * 3.8, l = r * Math.tan(Math.PI / 24); for (int j = 0; j < 24; j++) { p.at(0, -2.44, 0).yaw(j * TAU / 24); p.quad(-l, 0, r, 2 * l, 0, 0, 0, 0, .08, Meshes.alpha(0xCFF8FF, .5 * (1 - k)), null, HOLO); } }
    }
    private static final String[] BOX = {"container_teal_t", "container_yellow_t", "container_rust_t", "container_white_t"};
    /** A revolving magazine for containers, wide enough for the crane to fly through. Centre half a block west of the host. */
    private static void sortwheel(Meshes.Pen p, double t) {
        int n = 14; double T = 110, k = t / T, i0 = Math.floor(k), a = (i0 + ease((k - i0) * 1.7)) * TAU / n;
        for (int s = -1; s <= 1; s += 2) { p.at(-.5, 0, s * 1.22).roll(a).pitch(Math.PI / 2); p.ring(6.28, 1.1, .2, 28, -1, "titanium_panel", LIT, 0); p.ring(6.8, .16, .34, 28, -1, "hazard", LIT, 2); p.ring(5.72, .1, .3, 28, 0xFFFFD21C, null, GLOW, 2); }
        for (int i = 0; i < n; i++) { double b = i * TAU / n; p.at(-.5, 0, 0).roll(a + b); if (i % 5 != 3) p.box(-1.02, 5.76, -1.08, 1.02, 6.74, 1.08, -1, BOX[(i * 7 + i / 3) % 4], LIT); p.roll(TAU / n / 2); p.box(-.12, 5.7, -1.2, .12, 6.86, 1.2, -1, "alu", LIT); }
        // drive rollers and running lights
        for (int s = -1; s <= 1; s += 2) for (int r = -1; r <= 1; r += 2) { p.at(-.5 + s * 1.9, -6.95, r * 1.22).roll(-a * 14); p.box(-.3, -.3, -.24, .3, .3, .24, -1, "rubber", LIT); p.roll(Math.PI / 4); p.box(-.3, -.3, -.22, .3, .3, .22, -1, "rubber", LIT); }
        boolean run = (k - i0) * 1.7 < 1; for (int i = 0; i < 28; i++) { double b = i * TAU / 28; boolean on = run ? ((i + (long) Math.floor(t / 4)) % 7) == 0 : i % 7 == 0; p.at(-.5, 0, 1.36).roll(b); p.quad(-.12, 6.42, .02, .24, 0, 0, 0, -.24, 0, on ? run ? 0xFFFF9A2C : 0xFF52F08A : 0xFF4A4030, null, GLOW); }
    }
    /** Twin toothed drums, 8 long, eating what falls through the hopper; shreds rain into the bunker below. */
    private static void grinder(Meshes.Pen p, double t) {
        double w = t * .03; int m = 10;
        for (int s = -1; s <= 1; s += 2) {
            double a = -s * w + (s > 0 ? .16 : 0);
            p.at(s * 1.95, 0, 0).roll(a).pitch(Math.PI / 2); p.ring(1.25, .3, 6.6, m, -1, "alu_panel", LIT, 0); for (int e = 0; e < 2; e++) { p.at(s * 1.95, 0, -1.63 + e * 3.26).roll(a).pitch(Math.PI / 2); p.ring(1.36, .2, .16, m, 0xFFAEFF32, null, GLOW, 2); } for (int e = -1; e <= 1; e += 2) { p.at(s * 1.95, 0, e * 3.45).roll(a).pitch(Math.PI / 2); p.ring(1.45, .5, .3, m, -1, "hazard", LIT, 0); p.box(-.7, -.25, -.7, .7, .25, .7, -1, "greeble", LIT); }
            for (int i = 0; i < m; i++) for (int j = 0; j < 4; j++) { double z = -2.8 + j * 1.6 + (i % 2) * .8; p.at(s * 1.95, 0, z).roll(a + (i + j * .37) * TAU / m); p.box(-.22, 1.3, -.24, .22, 1.7, .24, -1, "container_rust_t", LIT); if ((i + j) % 2 == 0) p.box(-.3 * s - .16, 1.6, -.17 + s * .012, -.3 * s + .16, 1.98, .17 + s * .012, -1, "ivory", LIT); }
            p.at(s * 1.95, 0, 3.78).roll(a); for (int i = 0; i < 3; i++) { p.roll(TAU / 3); p.box(-.08, .3, 0, .08, 1.2, .06, 0xFFAEFF32, null, GLOW); }
        }
        // scrap tumbling in, slowed and shaken by the teeth
        String[] junk = {"container_rust_t", "greeble", "alu_panel", "crate", "container_teal_t", "titanium_panel"};
        for (int i = 0; i < 9; i++) { double k = (t / 130 + i / 9.0) % 1; long n = (long) Math.floor(t / 130 + i / 9.0) * 9 + i; double y = k < .45 ? 7 - 5.4 * (k / .45) * (k / .45) : 1.6 - 1.7 * (k - .45) / .55, sh = k < .45 ? 0 : .1 * Math.sin(t * 1.3 + i), sz = k < .45 ? 1 : 1 - .6 * (k - .45) / .55, x = Math.sin(n * 2.4) * 1.1 * (1 - k * .7) + sh, z = Math.cos(n * 1.7) * 2.6; p.at(x, y, z).yaw(n + k * 4).pitch(n * .7 + k * 5 * (k < .45 ? 1 : .3)); double q = (.42 + (n % 3) * .12) * sz; p.box(-q, -q * .7, -q * .8, q, q * .7, q * .8, -1, junk[(int) Math.floorMod(n, 6L)], LIT); }
        for (int i = 0; i < 24; i++) { double k = (t * .021 + i * .618) % 1, x = Math.sin(i * 7.1) * .9 * (1 - k * .3), z = Math.cos(i * 4.3) * 2.8, y = -1 - 8.4 * k * k; p.at(x, y, z).yaw(i + t * .1).pitch(i + t * .13); double q = .09 + i % 4 * .04; p.box(-q, -q * .5, -q, q, q * .5, q, -1, junk[i % 6], LIT); }
        for (int i = 0; i < 24; i++) { double k = (t * .06 + i * .381) % 1, d = i % 2 == 0 ? 1 : -1; p.at(d * k * 1.6 * (.4 + i % 5 * .2), .6 + k * 2 - k * k * 3, -3 + i * .23); p.quad(-.06, .06, 0, .12, 0, 0, 0, -.12, 0, Meshes.alpha(k < .4 ? 0xFFF0B0 : 0xFF9A3A, 1 - k), null, HOLO); }
    }
}
