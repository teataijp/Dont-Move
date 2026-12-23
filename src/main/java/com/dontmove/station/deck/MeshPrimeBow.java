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
        for (int s = -1; s <= 1; s += 2) { p.at(X + s * .28, 0, 0).roll(Math.PI / 2); hoop(p, 5.6, .42, .12, 30, brass, "alu", LIT, 0); }
        p.at(X, 0, 0).roll(Math.PI / 2); hoop(p, 5.62, .1, .3, 30, gold, null, GLOW, 2);
        // horizon
        p.at(X, 0, 0); hoop(p, 6.35, .55, .14, 36, pale, "alu", LIT, 0); p.at(X, .1, 0); hoop(p, 6.35, .08, .06, 36, gold, null, GLOW, 3);
        // zodiac: a wide tilted band carrying twelve signs
        p.at(X, 0, 0).roll(.41).yaw(t * .004); hoop(p, 4.7, .1, .9, 28, 0xFF3A2C58, "titanium", LIT, 0);
        for (int s = -1; s <= 1; s += 2) { p.at(X, 0, 0).roll(.41).yaw(t * .004); p.tx += p.m01 * .5 * s; p.ty += p.m11 * .5 * s; p.tz += p.m21 * .5 * s; hoop(p, 4.72, .16, .1, 28, brass, "alu", LIT, 0); }
        for (int i = 0; i < 12; i++) { p.at(X, 0, 0).roll(.41).yaw(t * .004 + i * TAU / 12); for (int k = 0; k < 2; k++) { double a = (i * 7 + k * 5) % 9 / 9.0 - .5, b = (i * 5 + k * 4) % 7 / 7.0 - .5; p.box(a * .9 - .07, b * .5 - .07, 4.55, a * .9 + .07, b * .5 + .07, 4.85, gold, null, GLOW); } }
        // inner circles turn against each other
        p.at(X, 0, 0).yaw(-t * .009).roll(1.05); hoop(p, 3.75, .2, .2, 28, pale, "alu", LIT, 0); p.cube(3.75, 0, 0, .38, 0xFF5AB4FF, "ivory", GLOW); p.cube(-3.75, 0, 0, .16, gold, null, GLOW);
        p.at(X, 0, 0).yaw(t * .013).roll(-.7).pitch(.5); hoop(p, 2.9, .16, .16, 24, brass, "alu", LIT, 0); p.yaw(t * .017); p.cube(2.9, 0, 0, .3, 0xFFE07A4A, "ivory", GLOW); p.at(X, 0, 0).yaw(-t * .021).roll(.35); hoop(p, 2.1, .1, .1, 20, gold, null, GLOW, 0); p.cube(0, 0, 2.1, .22, 0xFFB98CFF, "ivory", GLOW);
        // the sun
        p.at(X, 0, 0).yaw(t * .012); ball(p, 1.05, 6, 12, 0xFFFFD76A, 0xFFFFB93A, null, GLOW); for (int i = 0; i < 8; i++) { p.at(X, 0, 0).yaw(-t * .012 + i * TAU / 8).pitch(.3 * (i % 2 == 0 ? 1 : -1)); double l = 1.75 + .2 * Math.sin(t * .05 + i); p.quad(-.16, 0, 1.0, .32, 0, 0, -.16, 0, l - 1, Meshes.alpha(0xFFD060, .7), null, HOLO); }
        for (int i = 0; i < 4; i++) { p.at(X, 0, 0).yaw(i * TAU / 8 + t * .003); double g = 1.9 + .1 * Math.sin(t * .04); p.quad(-g, -g, 0, 2 * g, 0, 0, 0, 2 * g, 0, Meshes.alpha(0xFFB040, .07), null, HOLO); }
    }

    // ---- aurora: the signal of deep space as curtains of light over the organ, with notes rising out of its keys
    private static final int[] SKY = {0x35E6FF, 0x5A7BFF, 0x63FFD1, 0xB05CFF};
    private static double sway(int k, double x, double t) { return 1.3 * Math.sin(x * .42 + t * .011 + k * 1.7) + .55 * Math.sin(x * 1.05 - t * .017 + k * 2.3); }
    private static void aurora(Meshes.Pen p, double t) {
        int n = 54; double w = 16.0 / n; p.at(0, 0, 0);
        for (int k = 0; k < 4; k++) for (int i = 0; i < n; i++) {
            double x = -8 + i * w, z0 = -.9 + k * .7 + sway(k, x, t) * .75, z1 = -.9 + k * .7 + sway(k, x + w, t) * .75, fade = Math.min(1, Math.min(i + 1, n - i) / 7.0);
            double beat = .55 + .45 * Math.sin(x * .8 + t * .035 + k) * Math.sin(x * 2.7 - t * .021 + k * 3), y0 = -2.4 + k * .55 + .5 * Math.sin(x * .6 + t * .013 + k), h = 3.2 + 2.6 * beat; int c = SKY[k], c2 = SKY[(k + 1) % 4];
            p.quad(x, y0 + .5, z0, w, 0, z1 - z0, 0, -.5, 0, Meshes.alpha(0xE8FFFF, (.35 + .4 * beat) * fade), null, HOLO);
            p.quad(x, y0 + .5 + h * .4, z0, w, 0, z1 - z0, 0, -h * .4, 0, Meshes.alpha(c, (.3 + .3 * beat) * fade), null, HOLO);
            p.quad(x, y0 + .5 + h * .72, z0, w, 0, z1 - z0, 0, -h * .32, 0, Meshes.alpha(c, (.16 + .2 * beat) * fade), null, HOLO);
            p.quad(x, y0 + .5 + h, z0, w, 0, z1 - z0, 0, -h * .28, 0, Meshes.alpha(c2, (.06 + .12 * beat) * fade), null, HOLO);
        }
        for (int i = 0; i < 26; i++) { double k = (t * .005 * (1 + i % 3 * .25) + i * .618) % 1, x = -6.5 + i * .5; p.at(x + .3 * Math.sin(t * .03 + i), -4.6 + k * 8, -.5 + .9 * Math.sin(i * 2.1 + t * .01)).yaw(t * .03 + i).roll(.785); p.cube(0, 0, 0, .05 + i % 3 * .025, Meshes.alpha(i % 4 == 0 ? 0xFFFFFF : SKY[i % 4], Math.min(1, (1 - k) * 3) * Math.min(1, k * 6)), null, HOLO); }
    }

    // ---- carousel: a canopy of brass and violet with twelve creatures of the deep sky riding round on their poles
    private static void carousel(Meshes.Pen p, double t) {
        int brass = 0xFFE0B050, gold = 0xFFFFC860, violet = 0xFF7A66FF, cream = 0xFFF4ECDC; double a = t * .0075; int n = 24;
        p.at(0, 0, 0); p.box(-.16, 2.2, -.16, .16, 4.2, .16, brass, "alu", LIT); p.at(0, 0, 0).yaw(a);
        // canopy: striped cone, valance with lamps
        for (int i = 0; i < n; i++) {
            double u = i * TAU / n, q = u + TAU / n, c0 = Math.cos(u), s0 = Math.sin(u), c1 = Math.cos(q), s1 = Math.sin(q), r = 4.7, r2 = .7; int c = i % 2 == 0 ? violet : cream;
            p.quad(c0 * r, 1.7, s0 * r, (c1 - c0) * r, 0, (s1 - s0) * r, c0 * (r2 - r), 1.6, s0 * (r2 - r), c, "white", LIT); p.quad(c1 * r, 1.67, s1 * r, (c0 - c1) * r, 0, (s0 - s1) * r, c1 * (r2 - r), 1.6, s1 * (r2 - r), i % 2 == 0 ? 0xFF4A3CB0 : 0xFFD8C8F0, "white", GLOW);
            double drop = i % 2 == 0 ? .62 : .42, ri = r - .03; p.quad(c0 * ri, 1.72, s0 * ri, (c1 - c0) * ri, 0, (s1 - s0) * ri, 0, -drop, 0, c, "white", LIT); p.quad(c1 * r, 1.72, s1 * r, (c0 - c1) * r, 0, (s0 - s1) * r, 0, -drop, 0, c, "white", LIT);
            p.cube(c0 * 4.78, 1.72, s0 * 4.78, .09, (i + (int) (t / 10)) % 3 == 0 ? 0xFFFFFFFF : gold, null, GLOW);
        }
        hoop(p, 4.72, .16, .12, 24, brass, "alu", LIT, 0); hoop(p, 2.4, .1, .1, 20, gold, null, GLOW, 0); p.box(-.7, 1.3, -.7, .7, 3.35, .7, brass, "alu", LIT); p.box(-.45, -1.6, -.45, .45, 1.3, .45, violet, null, GLOW);
        for (int s = 0; s < 4; s++) { p.at(0, 0, 0).yaw(a + s * TAU / 4); p.box(-.5, -1.7, .44, -.3, 1.3, .56, brass, "alu", LIT); if (s == 0) p.box(-.62, -1.9, -.62, .62, -1.65, .62, brass, "alu", LIT); }
        // riders: outer ring of eight, inner ring of four
        for (int i = 0; i < 12; i++) {
            boolean in = i >= 8; double b = a + (in ? (i - 8) * TAU / 4 + .4 : i * TAU / 8), r = in ? 2.3 : 3.95, bob = .42 * Math.sin(t * .045 + i * 2.4), y = -1.2 + bob; int c = new int[]{0xFF8FA8FF, 0xFFFF8FD8, 0xFF7FE8FF, 0xFFFFD07A}[i % 4];
            double x = Math.sin(b) * r, z = Math.cos(b) * r; p.at(x, 0, z); p.box(-.035, y - .9, -.035, .035, in ? 2.4 : 1.9, .035, gold, "alu", LIT);
            p.at(x, y, z).yaw(b + Math.PI / 2).pitch(-.1 * Math.cos(t * .045 + i * 2.4)); double k = in ? .75 : 1, f = Math.sin(t * .09 + i);
            switch (i % 4) {
                case 0 -> { // whale
                    p.box(-.3 * k, -.25 * k, -.6 * k, .3 * k, .28 * k, .5 * k, c, "white", LIT); p.box(-.22 * k, -.3 * k, -.5 * k, .22 * k, -.24 * k, .4 * k, cream, "white", LIT); p.box(-.17 * k, -.14 * k, -1.0 * k, .17 * k, .16 * k, -.6 * k, c, "white", LIT);
                    p.box(-.5 * k, .05 * k + .06 * f, -1.35 * k, .5 * k, .12 * k + .06 * f, -1.0 * k, c, "white", LIT); p.box(-.75 * k, -.2 * k, 0, -.3 * k, -.12 * k, .28 * k, c, "white", LIT); p.box(.3 * k, -.2 * k, 0, .75 * k, -.12 * k, .28 * k, c, "white", LIT); p.box(-.33 * k, 0, .3 * k, .33 * k, .1 * k, .38 * k, 0xFF141830, null, GLOW);
                }
                case 1 -> { // manta
                    p.box(-.28 * k, -.09 * k, -.45 * k, .28 * k, .12 * k, .45 * k, c, "white", LIT);
                    for (int s = -1; s <= 1; s += 2) { p.quad(s * .28 * k, .04, -.4 * k, s * .85 * k, .3 * f * k, .12 * k, 0, 0, .75 * k, c, "white", LIT); p.quad(s * .28 * k, .015, .35 * k, s * .85 * k, .3 * f * k, .12 * k, 0, 0, -.75 * k, cream, "white", LIT); p.box(s * .2 * k - .04, -.05, .45 * k, s * .2 * k + .04, .05, .72 * k, c, "white", LIT); } p.box(-.03, -.02, -1.35 * k, .03, .04, -.45 * k, c, "white", LIT);
                }
                case 2 -> { // sea horse
                    p.box(-.17 * k, -.3 * k, -.2 * k, .17 * k, .42 * k, .2 * k, c, "white", LIT); p.box(-.14 * k, .42 * k, -.12 * k, .14 * k, .78 * k, .22 * k, c, "white", LIT); p.box(-.07 * k, .5 * k, .22 * k, .07 * k, .63 * k, .55 * k, c, "white", LIT); p.box(-.04, .3 * k, -.36 * k, .04, .95 * k, -.12 * k, gold, null, GLOW);
                    p.box(-.12 * k, -.65 * k, -.12 * k, .12 * k, -.3 * k, .14 * k, c, "white", LIT); p.box(-.09 * k, -.85 * k, -.02, .09 * k, -.62 * k, .34 * k, c, "white", LIT); p.box(-.14 * k - .02, .62 * k, .08 * k, .14 * k + .02, .7 * k, .16 * k, 0xFF141830, null, GLOW);
                }
                default -> { // comet
                    p.cube(0, 0, .15, .3 * k, gold, null, GLOW); p.box(-.36 * k, -.12 * k, -.05, .36 * k, .12 * k, .35, 0xFFFFE9B0, null, GLOW); p.box(-.12 * k, -.36 * k, -.05, .12 * k, .36 * k, .35, 0xFFFFE9B0, null, GLOW);
                    for (int s = 0; s < 5; s++) p.box((s - 2) * .13 - .05, -.05 + .1 * Math.sin(s * 2 + t * .06), -1.3 * k + Math.abs(s - 2) * .25, (s - 2) * .13 + .05, .05 + .1 * Math.sin(s * 2 + t * .06), -.15, Meshes.alpha(s % 2 == 0 ? 0xFFD27A : 0xFF8FD8, .55), null, HOLO);
                }
            }
        }
    }
}
