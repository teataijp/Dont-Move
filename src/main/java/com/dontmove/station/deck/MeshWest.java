package com.dontmove.station.deck;

import static com.dontmove.station.deck.Meshes.GLOW;
import static com.dontmove.station.deck.Meshes.HOLO;
import static com.dontmove.station.deck.Meshes.LIT;

/** Moving set pieces of West. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshWest {
    private static final double TAU = Math.PI * 2;
    private MeshWest() {}
    static double[] bounds(String kind) { return switch (kind) { case "claw" -> new double[]{8, 11, 3}; case "sorter" -> new double[]{5, 2, 6}; default -> new double[]{5, 4, 4}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "mill" -> mill(p, t); case "sorter" -> sorter(p, t); default -> claw(p, t); } }

    /** Overshot water wheel, 4.8 across, turning about the local z axis, with the fall breaking over it. */
    private static void mill(Meshes.Pen p, double t) {
        double a = t * .022; int n = 12;
        for (int s = -1; s <= 1; s += 2) { p.at(0, 0, s * .72).roll(a).pitch(Math.PI / 2); p.ring(2.2, .22, .12, n, -1, "wood_dark", LIT, 0); p.ring(1.2, .14, .1, n, -1, "alu", LIT, 0); }
        for (int i = 0; i < n; i++) {
            double b = i * TAU / n; p.at(0, 0, 0).roll(a + b); p.box(-.05, .3, -.76, .05, 2.2, -.66, -1, "wood", LIT); p.box(-.05, .3, .66, .05, 2.2, .76, -1, "wood", LIT);
            p.box(-.04, 1.75, -.66, .04, 2.42, .66, -1, "wood", LIT); p.box(-.45, 1.72, -.66, .04, 1.8, .66, -1, "wood_dark", LIT);
            double up = Math.floorMod((long) Math.floor((a + b) / TAU * 1000), 1000L) / 1000.0; if (up > .02 && up < .36) p.box(-.4, 1.8, -.6, -.04, 2.1, .6, Meshes.alpha(0x6FE8FF, .55), null, HOLO);
        }
        p.at(0, 0, 0).roll(a); p.box(-.34, -.34, -.9, .34, .34, .9, -1, "titanium_panel", LIT); p.box(-.13, -.13, -3.6, .13, .13, 2.9, -1, "alu", LIT); p.box(-.4, -.05, .9, .4, .05, .98, 0xFF35E878, null, GLOW); p.box(-.05, -.4, .9, .05, .4, .98, 0xFF35E878, null, GLOW);
        // the lip of the race and beads of spray
        p.at(0, 0, 0); for (int i = 0; i < 6; i++) { double k = (t * .05 + i / 6.0) % 1; p.quad(-2 + k * 1.9, 2.66 - k * k * .9, -.8, .34, -.2, 0, 0, 0, 1.6, Meshes.alpha(0xA8F4FF, .6 * (1 - k * .5)), null, HOLO); }
        for (int i = 0; i < 22; i++) { double k = (t * .045 + i * .618) % 1, c = i * 2.4; p.at(-1.5 + Math.cos(c) * k * 1.5 + (i % 3) * .5, -1.9 + k * 1.6 - k * k * 1.9, Math.sin(c) * (.5 + k)); p.cube(0, 0, 0, .05 + i % 3 * .015, Meshes.alpha(0xCFF8FF, .8 * (1 - k)), null, HOLO); }
        for (int i = 0; i < 3; i++) { double k = (t * .02 + i / 3.0) % 1; p.at(-1, -2.44, 0); p.ring(.5 + k * 1.6, .06, .02, 16, Meshes.alpha(0xCFF8FF, .6 * (1 - k)), null, HOLO, 0); }
    }
    private static void sorter(Meshes.Pen p, double t) {}
    private static void claw(Meshes.Pen p, double t) {}
}
