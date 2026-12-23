package com.dontmove.station.deck;

/** Moving set pieces of the fourth map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaWorks {
    private MeshNovaWorks() {}
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO, BRASS = 0xFFE0A24C, STEEL = 0xFFC4CAD6, DARK = 0xFF8A90A0, COPPER = 0xFFFF9A58, AMBER = 0xFFFF9A3C, RED = 0xFFFF3D5C;
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("dynamo") ? new double[]{4.4, 5, 7} : new double[]{9, 3, 3}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("dynamo")) dynamo(p, t); else tokamak(p, t); }

    /** A ring of straight boxes like the pen's own, but neighbours differ a little in height, so that their faces never share a plane where they meet. n is even. */
    private static void hoop(Meshes.Pen p, double r, double w, double h, int n, int c, String tex, int mode, int skip) {
        double a = 2 * Math.PI / n, l = r * Math.tan(a / 2) + w * .05 - (mode == GLOW && skip > 0 ? .04 : 0); /* bands of light end short of the ring they lie on */ for (int i = 0; i < n; i++, p.yaw(a)) { if (skip > 0 && i % skip == 0) continue; double k = h / 2 - (i & 1) * .022; p.box(-l, -k, r - w / 2, l, k, r + w / 2, c, tex, mode); }
    }

    /** Turns once in this many ticks; the upper wheel runs the other way, half as fast again. */
    private static final double TURN = 340;
    /**
     * An upright dynamo round a shaft of blocks 3 wide (a plus, so nothing here comes nearer than 1.7). From below: the great pole wheel, the
     * standing cage of windings, the counter wheel, the slip rings and a governor. Sparks jump whenever a pole passes a winding.
     */
    private static void dynamo(Meshes.Pen p, double t) {
        double a = t * 2 * Math.PI / TURN, b = -a * 1.5;
        // great wheel
        p.at(0, -3.4, 0).yaw(a); hoop(p, 3.2, .7, 1.1, 24, BRASS, "alu", LIT, 0); hoop(p, 3.2, .74, .24, 24, AMBER, null, GLOW, 3); hoop(p, 1.95, .4, 1.5, 12, DARK, "titanium_panel", LIT, 0);
        for (int i = 0; i < 10; i++) { p.at(0, -3.4, 0).yaw(a + i * Math.PI / 5); boolean n = i % 2 == 0; p.box(-.5, -.86, 3.6, .5, .86, 4.08, n ? 0xFFFFA060 : DARK, n ? "panel_engineering" : "titanium_panel", LIT); p.box(-.34, .88, 3.62, .34, 1.12, 4.0, n ? 0xFFFFB050 : 0xFF8AD8FF, null, GLOW); }
        for (int i = 0; i < 5; i++) { p.at(0, -3.4, 0).yaw(a + (i + .5) * Math.PI * 2 / 5); p.box(-.3, -.34, 2.1, .3, .34, 2.9, STEEL, "alu", LIT); }
        // cage of windings: stands still
        p.at(0, -1.75, 0); hoop(p, 3.1, .8, .34, 16, STEEL, "titanium_panel", LIT, 0); p.at(0, 1.75, 0); hoop(p, 3.1, .8, .34, 16, STEEL, "titanium_panel", LIT, 0);
        for (int i = 0; i < 9; i++) {
            double w = i * 2 * Math.PI / 9, pole = (w - a) * 10 / (2 * Math.PI), near = Math.pow(.5 + .5 * Math.cos(pole * 2 * Math.PI), 6);
            p.at(0, 0, 0).yaw(w); p.box(-.52, -1.56, 2.72, .52, 1.56, 3.42, COPPER, "alu", LIT); for (int k = -1; k <= 1; k++) p.box(-.58, k * .95 - .13, 2.66, .58, k * .95 + .13, 3.48, 0xFFB86A3C, "panel_engineering", LIT);
            // the spark climbs from the pole below, over the winding, to the counter wheel
            if (near > .05) for (int k = 0; k < 3; k++) { double x = .3 * Math.sin(t * 1.7 + i * 2 + k * 2.4), y = .3 * Math.sin(t * 2.3 + i + k * 1.9); p.quad(k == 0 ? -.2 : x - .06, -2.3 + k * 1.4, 3.55 + k * .02, .16, 0, 0, y - x, 1.4, 0, Meshes.alpha(k % 2 == 0 ? 0xFFD48A : 0xFF9A3C, .95 * near), null, HOLO); }
        }
        // counter wheel, smaller and quicker
        p.at(0, 3, 0).yaw(b); hoop(p, 2.75, .5, .8, 18, 0xFFFFA060, "panel_engineering", LIT, 0); hoop(p, 2.75, .54, .2, 18, 0xFF8AD8FF, null, GLOW, 2); hoop(p, 1.9, .34, 1.1, 12, DARK, "titanium_panel", LIT, 0);
        for (int i = 0; i < 6; i++) { p.at(0, 3, 0).yaw(b + i * Math.PI / 3); p.box(-.26, -.24, 2.02, .26, .24, 2.55, STEEL, "alu", LIT); p.box(-.38, -.58, 2.98, .38, .58, 3.5, i % 3 == 0 ? BRASS : STEEL, "alu", LIT); }
        // slip rings under their brushes
        for (int i = 0; i < 2; i++) { p.at(0, 4.35 + i * .55, 0).yaw(a); hoop(p, 1.86, .24, .26, 12, i == 0 ? BRASS : 0xFFFFC880, "alu", LIT, 0); }
        // governor: arms that fly out with the slow swell of the load
        double o = 1.05 + .28 * Math.sin(t * .02); for (int i = 0; i < 3; i++) { p.at(0, 6.1, 0).yaw(b * 1.4 + i * 2 * Math.PI / 3); p.box(-.2, -.2, 1.62, .2, .2, 1.9, DARK, "titanium_panel", LIT); p.at(0, 6.1, 0).yaw(b * 1.4 + i * 2 * Math.PI / 3); p.quad(-.09, 0, 1.8, .18, 0, 0, 0, -o * .55, o, BRASS, "alu", LIT); p.cube(0, -o * .55 - .1, 1.8 + o, .27, 0xFFFFC040, "alu", LIT); }
    }

    private static final double R = 6.3;
    /** How hot the ring burns: a pulse of thirty seconds that is struck, held and let go. */
    private static double burn(double t) { double u = t % 600 / 600; return u < .08 ? .35 + .65 * u / .08 : u < .72 ? 1 : u < .86 ? 1 - .65 * (u - .72) / .14 : .35; }
    /** A ring of plasma 12.6 across inside eleven standing coils, open so that one can see it burn, with a probe riding round on its rail. */
    private static void tokamak(Meshes.Pen p, double t) {
        double e = burn(t); int n = 44; int[] c = {0xFF4A66, 0xFFB05A, 0xFF2F80};
        // three braided streams
        for (int k = 0; k < 3; k++) for (int i = 0; i < n; i++) {
            double a0 = i * 2 * Math.PI / n, a1 = (i + 1) * 2 * Math.PI / n, h0 = a0 * 4 + k * 2.094 - t * .05, h1 = a1 * 4 + k * 2.094 - t * .05, m0 = .62 + .12 * Math.sin(a0 * 3 + t * .04), m1 = .62 + .12 * Math.sin(a1 * 3 + t * .04);
            double r0 = R + m0 * Math.cos(h0), r1 = R + m1 * Math.cos(h1), y0 = m0 * Math.sin(h0), y1 = m1 * Math.sin(h1), w = .3 + .16 * Math.sin(a0 * 5 - t * .11 + k);
            p.at(0, 0, 0); p.quad(Math.cos(a0) * r0, y0 - w, Math.sin(a0) * r0, Math.cos(a1) * r1 - Math.cos(a0) * r0, y1 - y0, Math.sin(a1) * r1 - Math.sin(a0) * r0, 0, 2 * w, 0, Meshes.alpha(c[k], e * (.7 + .25 * Math.sin(a0 * 7 - t * .2))), null, HOLO);
        }
        // hot filament in the middle of the braid
        p.at(0, 0, 0).yaw(-t * .02); hoop(p, R, .2 + .06 * e, .2 + .06 * e, 28, e > .6 ? 0xFFFFE2C8 : 0xFFFF7A6A, null, GLOW, e > .6 ? 0 : 3);
        // coils: standing hoops with a lamp each; the lit one runs round
        for (int i = 0; i < 11; i++) {
            double w = (i + .35) * 2 * Math.PI / 11, chase = Math.max(0, Math.cos(w * 1 - t * .045)); boolean big = i % 4 == 0;
            p.at(Math.sin(w) * R, 0, Math.cos(w) * R).yaw(w).roll(Math.PI / 2); hoop(p, big ? 1.62 : 1.5, .3, big ? .8 : .46, 8, big ? -1 : STEEL, big ? "panel_reactor" : "alu", LIT, 0);
            p.at(Math.sin(w) * R, 0, Math.cos(w) * R).yaw(w); p.box(-.18, 1.66, -.3, .18, 1.86, .3, chase > .8 ? 0xFFFFF0E0 : RED, null, GLOW);
        }
        // rails that tie the coils together, outside and below
        p.at(0, 0, 0); hoop(p, R + 1.95, .16, .3, 28, STEEL, "alu", LIT, 0); p.at(0, -1.82, 0); hoop(p, R, .7, .16, 24, DARK, "titanium_panel", LIT, 0);
        // probe carriage on the outer rail
        double q = t * .012 + .5 * Math.sin(t * .008); p.at(0, 0, 0).yaw(q); p.box(-.7, .2, R + 1.72, .7, .62, R + 2.2, 0xFFFFC040, "hazard", LIT); p.box(-.45, .62, R + 1.8, .45, .95, R + 2.12, DARK, "titanium_panel", LIT); p.box(-.12, .7, R + 1.1, .12, .85, R + 1.8, STEEL, "alu", LIT); p.box(-.3, .3, R + 2.2, .3, .5, R + 2.26, 0xFF7AF0FF, null, GLOW);
        // three feed bars from the core, none like the other
        double[] f = {.4, 2.3, 4.6}; for (int i = 0; i < 3; i++) { p.at(0, 0, 0).yaw(f[i]); double y = -.5 + i * .5; p.box(-.16 - i * .05, y - .16, 1.72, .16 + i * .05, y + .16, R - 1.66, i == 1 ? BRASS : STEEL, "alu", LIT); double u = (t * .02 + i * .3) % 1; p.box(-.24 - i * .05, y - .24, 2 + u * 2, .24 + i * .05, y + .24, 2.3 + u * 2, RED, null, GLOW); }
    }
}
