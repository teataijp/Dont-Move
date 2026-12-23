package com.dontmove.station.deck;

/** Moving set pieces of the third map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshPrimeBow {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    private static final double TAU = Math.PI * 2;
    private MeshPrimeBow() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return switch (kind) { case "astrolabe" -> new double[]{7.5, 7, 7}; case "aurora" -> new double[]{9, 5, 7}; default -> new double[]{6, 5, 7}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "astrolabe" -> astrolabe(p, t); case "aurora" -> aurora(p, t); case "carousel" -> carousel(p, t); default -> {} } }

    /** Ring in the local xz plane without the hidden end faces: four quads a segment. */
    private static void hoop(Meshes.Pen p, double r, double w, double h, int n, int c, String tex, int mode, int skip) {
        double a = r - w / 2, b = r + w / 2;
        for (int i = 0; i < n; i++) {
            if (skip > 0 && i % skip == 0) continue; double u = i * TAU / n, q = u + TAU / n, c0 = Math.cos(u), s0 = Math.sin(u), c1 = Math.cos(q), s1 = Math.sin(q);
            p.quad(c0 * b, h / 2, s0 * b, (c1 - c0) * b, 0, (s1 - s0) * b, 0, -h, 0, c, tex, mode); p.quad(c1 * a, h / 2, s1 * a, (c0 - c1) * a, 0, (s0 - s1) * a, 0, -h, 0, c, tex, mode);
            p.quad(c0 * a, h / 2, s0 * a, (c1 - c0) * a, 0, (s1 - s0) * a, c0 * w, 0, s0 * w, c, tex, mode); p.quad(c0 * a, -h / 2, s0 * a, c0 * w, 0, s0 * w, (c1 - c0) * a, 0, (s1 - s0) * a, c, tex, mode);
        }
    }
    private static void ball(Meshes.Pen p, double r, int lat, int lon, int c0, int c1, String tex, int mode) {
        for (int i = 0; i < lat; i++) for (int j = 0; j < lon; j++) {
            double b0 = i * Math.PI / lat, b1 = b0 + Math.PI / lat, a0 = j * TAU / lon, a1 = a0 + TAU / lon, r1 = Math.sin(b1) * r, r0 = Math.sin(b0) * r;
            if (i == lat - 1) { r1 = Math.sin(b0) * r; r0 = 0; p.quad(Math.cos(a1) * r1, Math.cos(b0) * r, Math.sin(a1) * r1, (Math.cos(a0) - Math.cos(a1)) * r1, 0, (Math.sin(a0) - Math.sin(a1)) * r1, -Math.cos(a1) * r1, (Math.cos(b1) - Math.cos(b0)) * r, -Math.sin(a1) * r1, (i + j) % 2 == 0 ? c0 : c1, tex, mode); continue; }
            p.quad(Math.cos(a0) * r1, Math.cos(b1) * r, Math.sin(a0) * r1, (Math.cos(a1) - Math.cos(a0)) * r1, 0, (Math.sin(a1) - Math.sin(a0)) * r1, Math.cos(a0) * (r0 - r1), (Math.cos(b0) - Math.cos(b1)) * r, Math.sin(a0) * (r0 - r1), (i + j) % 2 == 0 ? c0 : c1, tex, mode);
        }
    }

    // ---- astrolabe: armillary sphere over the thrones. Meridian and horizon stand, the zodiac and the inner circles turn.
    private static void astrolabe(Meshes.Pen p, double t) {
        int brass = 0xFFD9A94A, pale = 0xFFF0D090, gold = 0xFFFFC040; double X = .5;
        p.at(X, 0, 0); p.box(-.09, 5.2, -.09, .09, 7, .09, brass, "alu", LIT); p.box(-.4, 6.1, -.4, .4, 6.35, .4, brass, "alu", LIT); p.box(-.12, -6.4, -.12, .12, -5.5, .12, brass, "alu", LIT); p.at(X, -6.5, 0).yaw(t * .02).pitch(.785).roll(.6); p.cube(0, 0, 0, .28, gold, null, GLOW);
        // meridian: double band with graduation lamps
        for (int s = -1; s <= 1; s += 2) { p.at(X + s * .28, 0, 0).roll(Math.PI / 2); hoop(p, 5.6, .42, .12, 44, brass, "alu", LIT, 0); }
        p.at(X, 0, 0).roll(Math.PI / 2); hoop(p, 5.62, .1, .3, 44, gold, null, GLOW, 2);
        // horizon
        p.at(X, 0, 0); hoop(p, 6.35, .55, .14, 48, pale, "alu", LIT, 0); p.at(X, .1, 0); hoop(p, 6.35, .08, .06, 48, gold, null, GLOW, 4);
        // zodiac: a wide tilted band carrying twelve signs
        p.at(X, 0, 0).roll(.41).yaw(t * .004); hoop(p, 4.7, .1, .9, 40, 0xFF3A2C58, "titanium", LIT, 0);
        for (int s = -1; s <= 1; s += 2) { p.at(X, 0, 0).roll(.41).yaw(t * .004); p.tx += p.m01 * .5 * s; p.ty += p.m11 * .5 * s; p.tz += p.m21 * .5 * s; hoop(p, 4.72, .16, .1, 40, brass, "alu", LIT, 0); }
        for (int i = 0; i < 12; i++) { p.at(X, 0, 0).roll(.41).yaw(t * .004 + i * TAU / 12); for (int k = 0; k < 3; k++) { double a = (i * 7 + k * 5) % 9 / 9.0 - .5, b = (i * 5 + k * 4) % 7 / 7.0 - .5; p.box(a * .9 - .07, b * .5 - .07, 4.55, a * .9 + .07, b * .5 + .07, 4.85, gold, null, GLOW); } }
        // inner circles turn against each other
        p.at(X, 0, 0).yaw(-t * .009).roll(1.05); hoop(p, 3.75, .2, .2, 36, pale, "alu", LIT, 0); p.cube(3.75, 0, 0, .38, 0xFF5AB4FF, "ivory", GLOW); p.cube(-3.75, 0, 0, .16, gold, null, GLOW);
        p.at(X, 0, 0).yaw(t * .013).roll(-.7).pitch(.5); hoop(p, 2.9, .16, .16, 32, brass, "alu", LIT, 0); p.yaw(t * .017); p.cube(2.9, 0, 0, .3, 0xFFE07A4A, "ivory", GLOW); p.at(X, 0, 0).yaw(-t * .021).roll(.35); hoop(p, 2.1, .1, .1, 28, gold, null, GLOW, 0); p.cube(0, 0, 2.1, .22, 0xFFB98CFF, "ivory", GLOW);
        // the sun
        p.at(X, 0, 0).yaw(t * .012); ball(p, 1.05, 6, 12, 0xFFFFD76A, 0xFFFFB93A, null, GLOW); for (int i = 0; i < 8; i++) { p.at(X, 0, 0).yaw(-t * .012 + i * TAU / 8).pitch(.3 * (i % 2 == 0 ? 1 : -1)); double l = 1.75 + .2 * Math.sin(t * .05 + i); p.quad(-.16, 0, 1.0, .32, 0, 0, -.16, 0, l - 1, Meshes.alpha(0xFFD060, .7), null, HOLO); }
        for (int i = 0; i < 4; i++) { p.at(X, 0, 0).yaw(i * TAU / 8 + t * .003); double g = 1.9 + .1 * Math.sin(t * .04); p.quad(-g, -g, 0, 2 * g, 0, 0, 0, 2 * g, 0, Meshes.alpha(0xFFB040, .07), null, HOLO); }
    }

    private static void aurora(Meshes.Pen p, double t) {}
    private static void carousel(Meshes.Pen p, double t) {}
}
