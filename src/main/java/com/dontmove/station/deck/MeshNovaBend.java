package com.dontmove.station.deck;

/** Moving set pieces of The Bend: the paper dragon and the Corner Clock. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaBend {
    private MeshNovaBend() {}
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("kite") ? new double[]{14, 11, 5} : new double[]{4, 5, 5}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("kite")) kite(p, t); else clockwork(p, t); }
    private static int mix(int a, int b, double k) { k = Math.max(0, Math.min(1, k)); int o = 0xFF; for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k); return o; }
    private static double smooth(double k) { k = Math.max(0, Math.min(1, k)); return k * k * (3 - 2 * k); }

    // ------------------------------------------------------------------ the dragon
    private static final double L = 19, R = 1.62, TURN = Math.PI * R, LOOP = 2 * (L + TURN), MID = .3;
    /** Point of the flight at arc length s: x, y, z, pitch, roll. It flies south low, loops up, rights itself and comes back high. */
    private static double[] way(double s, double t) {
        double n = Math.floor(s / LOOP); s -= n * LOOP; boolean back = s >= L + TURN; double u = back ? s - L - TURN : s, y, z, a, roll;
        if (u < L) { y = -R; z = -L / 2 + u; a = 0; roll = smooth(u / 7); } else { double w = (u - L) / R; y = -R * Math.cos(w); z = L / 2 + R * Math.sin(w); a = -w; roll = 1; }
        if (back) { y = -y; z = -z; a -= Math.PI; roll += 1; }
        double x = .32 * Math.sin(s * 4 * Math.PI / LOOP + 1); y += .13 * Math.sin(s * .9 - t * .05);
        return new double[]{x, MID + y, z, a, roll * Math.PI + Math.PI};
    }
    private static Meshes.Pen on(Meshes.Pen p, double s, double t) { double[] w = way(s, t); return p.at(w[0], w[1], w[2]).pitch(w[3]).roll(w[4]); }
    private static void kite(Meshes.Pen p, double t) {
        int red = 0xFFD8323A, orange = 0xFFF08A34, gold = 0xFFFFD25A, cream = 0xFFFFF2D8; int n = 18; double head = t * .055, step = .62;
        for (int i = 1; i <= n; i++) {
            double k = i / (double) n, w = .5 * (1 - .72 * k * k) * (i < 3 ? .86 : 1), h = w * .82; int c = i % 3 == 0 ? gold : mix(red, orange, k); on(p, head - i * step, t);
            // paper drum with a lit belly, ribs of bamboo between
            p.box(-w, -h, -.21, w, h, .21, c, "ivory", LIT); p.box(-w * .8, -h - .03, -.15, w * .8, -h + .05, .15, 0xFFFFE6A8, null, GLOW); p.box(-w * .55, -h * .6, -.33, w * .55, h * .6, -.215, 0xFF7A2A22, "alu", LIT);
            // sail fin on the back and fringes at the sides
            double f = .3 * (1 - k * .5) + .05 * Math.sin(t * .12 - i); p.quad(0, h + .005, .2, 0, 0, -.42, 0, f, -.16, i % 2 == 0 ? gold : cream, "white", LIT);
            for (int s = -1; s <= 1; s += 2) { double q = .16 + .1 * Math.sin(t * .14 - i * .7); p.quad(s * (w + .01), h * .3, -.13, 0, 0, .26, s * .22, -q, 0, i % 2 == 0 ? orange : gold, "white", LIT); }
        }
        // two ribbons for a tail
        for (int s = -1; s <= 1; s += 2) for (int j = 0; j < 7; j++) { double q = head - (n + .6 + j * .8) * step; double[] a = way(q, t), b = way(q - .8 * step, t); double o = s * (.08 + j * .035); p.at(0, 0, 0);
            double ax = a[0] + o + .06 * Math.sin(t * .1 - j), bx = b[0] + s * (.115 + j * .035) + .06 * Math.sin(t * .1 - j - 1); p.quad(ax - .06, a[1], a[2], .12, 0, 0, bx - ax, b[1] - a[1], b[2] - a[2], j % 2 == 0 ? red : gold, "white", LIT); }
        // head: skull, snout, working jaw, horns, whiskers, eyes
        double jaw = .12 + .1 * Math.sin(t * .07);
        on(p, head, t); p.box(-.52, -.3, -.32, .52, .44, .34, red, "ivory", LIT); p.box(-.38, -.12, .345, .38, .24, .95, orange, "ivory", LIT); p.box(-.3, .245, .8, .3, .33, .93, gold, "ivory", LIT); p.box(-.44, .445, -.1, .44, .53, .22, gold, "ivory", LIT);
        for (int s = -1; s <= 1; s += 2) { p.box(s * .3 - .11, .2, .28, s * .3 + .11, .4, .43, 0xFFF6FBE8, null, GLOW); p.box(s * .3 - .045, .24, .435, s * .3 + .045, .36, .45, 0xFF1A1016, null, LIT); p.box(s * .25 - .03, -.2, .86, s * .25 + .03, -.125, .93, cream, "ivory", LIT); }
        double[] w = way(head, t);
        p.at(w[0], w[1], w[2]).pitch(w[3]).roll(w[4]).pitch(jaw); p.box(-.33, -.31, .36, .33, -.2, .86, 0xFFB4262E, "ivory", LIT);
        for (int s = -1; s <= 1; s += 2) { p.at(w[0], w[1], w[2]).pitch(w[3]).roll(w[4]).roll(-s * .4).pitch(-.75); p.box(s * .3 - .05, .3, -.45, s * .3 + .05, .41, .12, cream, "ivory", LIT); p.at(w[0], w[1], w[2]).pitch(w[3]).roll(w[4]).yaw(s * (.55 + .15 * Math.sin(t * .09))); p.box(s * .34 - .012, .02, .7, s * .34 + .012, .045, 1.35, gold, null, GLOW); }
        // the line: from the winch straight up to a sheave, from there to the harness behind the head
        double[] c = way(head - 2 * step, t); double sx = 2, sy = -2.6; p.at(0, 0, 0); p.box(sx - .012, -9.65, -.012, sx + .012, sy, .012, 0xFFF4EBD2, null, LIT);
        p.quad(sx, sy - .025, 0, 0, .025, 0, 1.25 - sx, .3, 0, 0xFFF4EBD2, null, LIT); sx = 1.25; sy += .3; // clear of the house fronts
        double px = sx, py = sy, pz = 0; for (int i = 1; i <= 8; i++) { double k = i / 8.0, qx = sx + (c[0] - sx) * k, qy = sy + (c[1] - sy) * k - .5 * Math.sin(Math.PI * k), qz = c[2] * k; p.quad(px, py, pz, 0, .025, 0, qx - px, qy - py, qz - pz, 0xFFF4EBD2, null, LIT); px = qx; py = qy; pz = qz; }
        // drum on the winch, turning as the line runs out and in
        double out = Math.abs(way(head, t)[2]) * 1.2; p.at(2, -10, 0).pitch(out); for (int i = 0; i < 4; i++) { p.pitch(Math.PI / 4); p.box(-.33 - i * .024, -.3 - i * .003, -.13, .33 + i * .024, .3 + i * .003, .13, i % 2 == 0 ? 0xFFE9D9B0 : 0xFFCDB98A, "alu", LIT); }
    }

    // ------------------------------------------------------------------ the clock
    /** A bar whose ends are hidden in its neighbours: four faces instead of six. */
    private static void bar(Meshes.Pen p, double x0, double y0, double z0, double x1, double y1, double z1, int c, String tex) {
        double w = x1 - x0, h = y1 - y0, l = z1 - z0; p.quad(x1, y1, z0, -w, 0, 0, 0, -h, 0, c, tex, LIT); p.quad(x0, y1, z1, w, 0, 0, 0, -h, 0, c, tex, LIT); p.quad(x0, y1, z0, w, 0, 0, 0, 0, l, c, tex, LIT); p.quad(x0, y0, z1, w, 0, 0, 0, 0, -l, c, tex, LIT);
    }
    /** Ring standing in the local xy plane; neighbours differ in size, so their faces never share a plane. */
    private static void hoop(Meshes.Pen p, double y, double z, double yaw, double r, double w, double d, int n, int c, String tex) {
        for (int i = 0; i < n; i++) { double e = (i & 1) * .024, l = r * Math.tan(Math.PI / n) + .02; p.at(0, y, 0).yaw(yaw).roll(i * 2 * Math.PI / n); bar(p, -l, r - w / 2 - e, z - d / 2 - e, l, r + w / 2 + e, z + d / 2 + e, c, tex); }
    }
    private static Meshes.Pen move(Meshes.Pen p, double x, double y, double z) { p.tx += p.m00 * x + p.m01 * y + p.m02 * z; p.ty += p.m10 * x + p.m11 * y + p.m12 * z; p.tz += p.m20 * x + p.m21 * y + p.m22 * z; return p; }
    /** Lit edge round a dial. */
    private static void hoop2(Meshes.Pen p, double yaw, int c) { for (int i = 0; i < 16; i++) { double l = 1.66 * Math.tan(Math.PI / 16); p.at(0, 0, 0).yaw(yaw).roll(i * Math.PI / 8); p.quad(-l, 1.665, 2.2 + (i & 1) * .02, 2 * l, 0, 0, 0, -.07, 0, 0xFFFFD27A, null, GLOW); } }
    /** Toothed wheel in the local xy plane of one side of the clock. */
    private static void gear(Meshes.Pen p, double x, double y, double z, double yaw, double r, double d, int teeth, double turn, int c, int hub) {
        double l = r * Math.tan(Math.PI / teeth);
        for (int i = 0; i < teeth; i++) { double e = (i & 1) * .022; move(p.at(0, 0, 0).yaw(yaw), x, y, z).roll(turn + i * 2 * Math.PI / teeth); bar(p, -l, r - .2, -d - e, l, r - e, d + e, c, "alu"); p.box(-l * .4, r - .06, -d * .7, l * .4, r + .13, d * .7, c, "alu", LIT); }
        for (int i = 0; i < 2; i++) { move(p.at(0, 0, 0).yaw(yaw), x, y, z).roll(turn + i * Math.PI / 2); p.box(-.07, -r + .21, -d * .5 - i * .02, .07, r - .21, d * .5 + i * .02, c, "alu", LIT); }
        move(p.at(0, 0, 0).yaw(yaw), x, y, z).roll(turn); p.box(-.13, -.13, -d - .05, .13, .13, d + .05, hub, null, GLOW);
    }
    /** Four skeleton dials round a lantern: big wheels show through them, the escapement lets go once a second. */
    private static void clockwork(Meshes.Pen p, double t) {
        int brass = 0xFFE2B45C, dark = 0xFF8A6234, pale = 0xFFFFF0C8; double tick = Math.floor(t / 20) + smooth((t / 20 - Math.floor(t / 20)) * 4), sec = tick * Math.PI / 30, min = t * 2 * Math.PI / 1200, hour = min / 12 + 1.9;
        for (int f = 0; f < 4; f++) {
            double yaw = f * Math.PI / 2; hoop(p, 0, 2.12, yaw, 1.86, .34, .12, 16, 0xFFFFFFFF, "ivory"); hoop2(p, yaw, brass);
            // moonlit glass behind the hands, cut into strips that never overlap
            p.at(0, 0, 0).yaw(yaw); for (int i = 0; i < 6; i++) { double y = -1.5 + i * .5, w = Math.sqrt(1.66 * 1.66 - Math.pow(Math.abs(y + .25), 2)); p.quad(-w, y, 1.93, 2 * w, 0, 0, 0, .5, 0, Meshes.alpha(0xFFDFA0, .2), null, HOLO); }
            for (int i = 0; i < 12; i++) { p.at(0, 0, 0).yaw(yaw).roll(i * Math.PI / 6); double w = i % 3 == 0 ? .09 : .045, l = i % 3 == 0 ? .3 : .24; p.quad(-w, 2.0, 2.236, 2 * w, 0, 0, 0, -l, 0, 0xFFC8641E, null, GLOW); }
            p.at(0, 0, 0).yaw(yaw).roll(-hour); p.box(-.085, -.25, 2.0, .085, 1.02, 2.04, 0xFFFFB84A, null, GLOW); p.at(0, 0, 0).yaw(yaw).roll(-min); p.box(-.055, -.35, 2.07, .055, 1.6, 2.105, 0xFFFFD27A, null, GLOW); p.at(0, 0, 0).yaw(yaw).roll(-sec); p.box(-.022, -.5, 2.14, .022, 1.68, 2.16, 0xFFFF5A3C, null, GLOW);
            gear(p, -.38, .3, 1.5, yaw, .8, .09, 10, tick * Math.PI / 20, brass, 0xFFFFD27A); gear(p, .69, -.45, 1.38, yaw, .42, .07, 6, -tick * Math.PI / 12 + .26, dark, 0xFFFF8A4A);
        }
        // cage: posts, two frames, hangers up to the skylight, a finial with a lamp below
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) { p.at(a * 2.13, 0, b * 2.13); p.box(-.08, -2.3, -.08, .08, 2.499, .08, dark, "alu", LIT); p.cube(0, 0, 0, .13, brass, "alu", LIT); }
        for (int s = -1; s <= 1; s += 2) for (int f = 0; f < 4; f++) { p.at(0, s * 2.2, 0).yaw(f * Math.PI / 2); p.box(-2.04, -.06, 2.08, 2.04, .06, 2.18, brass, "alu", LIT); }
        for (int f = 0; f < 2; f++) for (int s = -1; s <= 1; s += 2) { p.at(0, s * (2.2 + f * .02), 0).yaw(f * Math.PI / 2 + Math.PI / 4); p.box(-2.9, -.045, -.05 - f * .01, 2.9, .045, .05 + f * .01, dark, "alu", LIT); }
        p.at(0, 0, 0); p.box(-.06, -2.6, -.06, .06, 2.4, .06, dark, "alu", LIT);
        for (int i = 0; i < 3; i++) { p.at(0, 0, 0).yaw(t * .015 + i * .9).pitch(i * .7 + .4); double b = .42 + i * .03 + .03 * Math.sin(t * .1); p.cube(0, 0, 0, b, i == 1 ? 0xFFFFE9B0 : 0xFFFFC25A, null, GLOW); }
        p.at(0, -2.75, 0).yaw(t * .02).roll(Math.PI / 4); p.cube(0, 0, 0, .2, 0xFFFFD98A, null, GLOW);
    }
}
