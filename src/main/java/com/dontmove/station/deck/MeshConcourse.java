package com.dontmove.station.deck;


/** Moving set pieces of Concourse. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshConcourse {
    private MeshConcourse() {}
    static double[] bounds(String kind) { return new double[]{5, 5, 4}; }
    /** Two different pieces; the block's facing picks one (the pen knows it as a quarter index). */
    static void build(String kind, Meshes.Pen p, double t) {
        if (p.q == 0) bowl(p, t); else belt(p, t);
    }

    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    private static int mix(int a, int b, double k) { k = Math.max(0, Math.min(1, k)); int o = 0xFF; for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k); return o; }



    /** A neon tube between two points of the sign's face, with a soft halo. */
    private static void tube(Meshes.Pen p, double x0, double y0, double x1, double y1, double w, int rgb, double lit) { tube(p, .05, x0, y0, x1, y1, w, rgb, lit); }
    /** depth is how far the two cores stand off the middle of the sign; tubes that cross need different ones. */
    private static void tube(Meshes.Pen p, double depth, double x0, double y0, double x1, double y1, double w, int rgb, double lit) {
        double dx = x1 - x0, dy = y1 - y0, l = Math.hypot(dx, dy); if (l < 1e-6) return; double nx = -dy / l, ny = dx / l; int core = mix(mix(0x30303A, rgb, .25) & 0xFFFFFF, mix(rgb, 0xFFFFFF, .35) & 0xFFFFFF, lit);
        for (int s = -1; s <= 1; s += 2) p.quad(x0 + nx * w * s, y0 + ny * w * s, s * depth, dx, dy, 0, -2 * nx * w * s, -2 * ny * w * s, 0, core, null, GLOW);
        if (lit > .1) p.quad(x0 + nx * w * 3.4, y0 + ny * w * 3.4, 0, dx, dy, 0, -2 * nx * w * 3.4, -2 * ny * w * 3.4, 0, Meshes.alpha(rgb, .2 * lit), null, HOLO);
    }
    private static final double[][][] LETTER = {
            {{1, .8, .7, 1}, {.7, 1, .2, 1}, {.2, 1, 0, .75}, {0, .75, 0, .25}, {0, .25, .2, 0}, {.2, 0, .8, 0}, {.8, 0, 1, .25}, {1, .25, 1, .5}, {1, .5, .55, .5}},
            {{0, 0, .5, 1}, {.5, 1, 1, 0}, {.2, .38, .8, .38}}, {{0, 1, 0, 0}, {0, 0, .9, 0}}, {{0, 1, 0, 0}, {0, 0, .9, 0}}, {{.9, 1, 0, 1}, {0, 1, 0, 0}, {0, 0, .9, 0}, {0, .5, .7, .5}}, {{0, 1, .5, .5}, {1, 1, .5, .5}, {.5, .5, .5, 0}}};
    /** The Galley sign: a noodle bowl with moving chopsticks and steam, seen from both sides. */
    private static void bowl(Meshes.Pen p, double t) {
        p.at(0, 0, 0); int o = 0xFF8A3C, pink = 0xFF4FA0, cy = 0x35E6FF, y = 0xFFD36B;
        for (int s = -1; s <= 1; s += 2) p.box(s * 2.2 - .03, 1.6, -.03, s * 2.2 + .03, 3.6, .03, 0xFF9098A8, "alu", LIT); p.box(-2.5, 1.5, -.05, 2.5, 1.62, .05, -1, "titanium", LIT);
        // bowl
        double[][] b = {{-1.7, -.35}, {-1.5, -.95}, {-1.05, -1.4}, {-.55, -1.62}, {.55, -1.62}, {1.05, -1.4}, {1.5, -.95}, {1.7, -.35}}; for (int i = 0; i + 1 < b.length; i++) tube(p, b[i][0], b[i][1], b[i + 1][0], b[i + 1][1], .05, o, 1); tube(p, -1.85, -.35, 1.85, -.35, .06, o, 1); tube(p, -.5, -1.78, .5, -1.78, .05, o, 1); tube(p, -1.35, -.85, 1.35, -.85, .035, y, .5 + .5 * Math.sin(t * .05));
        // noodles
        for (int k = 0; k < 3; k++) for (int i = 0; i < 14; i++) { double x = -1.4 + i * .2, f = t * .05 + k * 2.1; tube(p, x, -.12 + k * .15 + .09 * Math.sin(x * 4 + f), x + .2, -.12 + k * .15 + .09 * Math.sin((x + .2) * 4 + f), .028, y, .85); }
        // chopsticks dip and lift
        double dip = .35 * Math.max(0, Math.sin(t * .04)); tube(p, .09, .35, .1 + dip, 1.75, 1.25 + dip, .04, pink, 1); tube(p, .09, .75, .05 + dip, 1.95, 1.0 + dip, .04, pink, 1); for (int i = 0; i < 3; i++) tube(p, .07, .4 + i * .13, .1 + dip, .4 + i * .13 + .05 * Math.sin(t * .1 + i), -.2, .024, y, .9);
        // steam
        for (int k = 0; k < 3; k++) for (int i = 0; i < 7; i++) { double q = i / 7.0, x = -1.15 + k * .55, a = .13 * Math.sin(i * .9 - t * .07 + k), c = .13 * Math.sin((i + 1) * .9 - t * .07 + k); tube(p, i % 2 == 0 ? .05 : .07, x + a, .45 + i * .13, x + c, .58 + i * .13, .03, cy, .5 + .5 * Math.sin(i - t * .12 + k * 2)); }
        // lettering lights up one by one, then holds
        int beat = (int) Math.floorMod((long) (t / 7), 26L); for (int i = 0; i < 6; i++) { double on = beat > i || beat == 0 ? 1 : 0; if (i == 4 && Math.floorMod((long) (t / 3), 61L) < 2) on = 0; for (double[] l : LETTER[i]) { double x = -2.05 + i * .72; tube(p, x + l[0] * .5, -2.75 + l[1] * .72, x + l[2] * .5, -2.75 + l[3] * .72, .042, i % 2 == 0 ? pink : cy, on); } }
    }

    /** Dishes ride a belt round the bar island (seven by four, host block over the bottle tower, one block behind its middle). */
    private static void belt(Meshes.Pen p, double t) {
        // the block faces west: local x runs along world z, local z along world -x
        double hx = 1.5, hz = 3, y = -4.5, cx = .5, len = 4 * (hx + hz); int n = 14;
        for (int s = -1; s <= 1; s += 2) { p.at(cx, y, 0); p.box(s * hx - .28, .0, -hz - .28, s * hx + .28, .03, hz + .28, 0xFF23262F, null, LIT); p.box(-hx - .28, .0, s * hz - .28, hx + .28, .03, s * hz + .28, 0xFF23262F, null, LIT); }
        for (int i = 0; i < 36; i++) { double[] q = loop((i / 36.0 * len + t * .02) % len, hx, hz); p.at(cx + q[0], y + .035, q[1]).yaw(q[2]); p.box(-.22, 0, -.02, .22, .01, .02, 0xFF6A7080, null, LIT); }
        int[] food = {0xFFFF8A5C, 0xFF9BE07A, 0xFFFFE0A0, 0xFFE0503C, 0xFFB97AFF, 0xFFFFC23A, 0xFFFFFFFF};
        for (int i = 0; i < n; i++) {
            double[] q = loop((i / (double) n * len + t * .02) % len, hx, hz); p.at(cx + q[0], y + .05, q[1]).yaw(q[2] + i); p.box(-.17, 0, -.17, .17, .03, .17, i % 3 == 0 ? 0xFFBFE6FF : 0xFFF4EFE6, null, LIT);
            int c = food[i % 7]; if (i % 4 == 3) { p.box(-.1, .03, -.1, .1, .16, .1, 0xFFF4EFE6, null, LIT); p.box(-.08, .16, -.08, .08, .17, .08, c, null, LIT); } else { p.box(-.12, .03, -.07, .12, .1, .07, 0xFFFFFFFF, null, LIT); p.box(-.13, .1, -.08, .13, .14, .08, c, null, LIT); }
        }
    }
    private static double[] loop(double s, double hx, double hz) {
        if (s < 2 * hz) return new double[]{-hx, -hz + s, Math.PI / 2}; s -= 2 * hz; if (s < 2 * hx) return new double[]{-hx + s, hz, 0}; s -= 2 * hx; if (s < 2 * hz) return new double[]{hx, hz - s, Math.PI / 2}; s -= 2 * hz; return new double[]{hx - s, -hz, 0};
    }
}
