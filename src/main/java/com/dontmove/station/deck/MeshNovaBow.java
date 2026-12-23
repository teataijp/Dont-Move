package com.dontmove.station.deck;

/**
 * Moving set pieces of the fourth map. t is the machine clock in ticks; everything must be a pure function of it.
 * The sextant hangs from its apex and takes the height of a star; the choir is a rank of thirteen pipes that sing in turn.
 */
final class MeshNovaBow {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    private static final double TAU = Math.PI * 2;
    private MeshNovaBow() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("sextant") ? new double[]{5.5, 8, 4} : new double[]{5, 5, 8}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("sextant")) sextant(p, t); else if (kind.equals("choir")) choir(p, t); }

    // ---- sextant
    /** Aims the pen: apex at the origin, the frame rocks and turns a little, then local roll a measured from straight down. */
    private static Meshes.Pen aim(Meshes.Pen p, double t, double a) { return p.at(0, 1, 0).yaw(.34 + .16 * Math.sin(t * .0045)).roll(.05 * Math.sin(t * .011) + a); }
    private static void sextant(Meshes.Pen p, double t) {
        int brass = 0xFFD9A94A, pale = 0xFFF0D090, gold = 0xFFFFC040, dark = 0xFF6A5A48; double R = 6.7, H = .56; int n = 24;
        // hanger
        p.at(0, 0, 0); p.box(-.11, 1.1, -.11, .11, 2.48, .11, brass, "alu", LIT); p.box(-.34, 2.1, -.34, .34, 2.32, .34, pale, "alu", LIT);
        // limb: two rails with a dark scale between them
        double l = Math.tan(H / n);
        for (int i = 0; i < n; i++) {
            double a = -H + (i + .5) * 2 * H / n; aim(p, t, a);
            p.box(-l * (R + .12), -R - .3, -.2, l * (R + .12), -R - .12, .2, brass, "alu", LIT); p.box(-l * (R - .2), -R - .12, -.1, l * (R - .2), -R + .2, .1, 0xFF2A2238, "titanium", LIT); p.box(-l * (R - .36), -R + .2, -.2, l * (R - .36), -R + .36, .2, brass, "alu", LIT);
            double h = i % 4 == 0 ? .26 : i % 2 == 0 ? .18 : .1; p.box(-.022, -R - .1, .1, .022, -R - .1 + h, .13, i % 4 == 0 ? 0xFFFFFFFF : gold, null, GLOW); p.box(-.022, -R - .1, -.13, .022, -R - .1 + h, -.1, i % 4 == 0 ? 0xFFFFFFFF : gold, null, GLOW);
        }
        // frame: side struts, end caps, cross pieces and a ring in the middle
        for (int s = -1; s <= 1; s += 2) {
            aim(p, t, s * H); p.box(-.19, -R - .42, -.26, .19, -.45, .26, brass, "alu", LIT); p.box(-.05, -R + .6, -.29, .05, -1.2, .29, gold, null, GLOW); p.box(-.24, -R - .62, -.34, .24, -R - .42, .34, pale, "alu", LIT);
            aim(p, t, s * .19); p.box(-.07, -R + .36, -.1, .07, -3.62, .1, dark, "titanium_panel", LIT);
        }
        aim(p, t, 0); for (int[] c : new int[][]{{-2, 10}, {-5, 26}}) { double y = c[0] + .3 - (c[0] == -5 ? .35 : 0), w = -y * Math.tan(H) - .2; p.box(-w, y - .07, -.14, w, y + .07, .14, dark, "titanium_panel", LIT); }
        aim(p, t, 0); p.ty += p.m11 * -3.1; p.tx += p.m01 * -3.1; p.tz += p.m21 * -3.1; p.pitch(Math.PI / 2); hoop(p, .78, .14, .24, 18, pale, "alu", LIT, 0); hoop(p, .62, .05, .36, 18, gold, null, GLOW, 3);
        // index arm with its vernier; both mirrors and the star follow it
        double k = .33 * Math.sin(t * .0062) + .1 * Math.sin(t * .0171), lift = k * 2;
        aim(p, t, k); p.box(-.11, -R + .1, .32, .11, .55, .46, pale, "alu", LIT); p.box(-.03, -R + .5, .46, .03, -1.0, .49, 0xFF5CD8FF, null, GLOW); p.box(-.42, -R - .52, .3, .42, -R + .08, .55, brass, "alu", LIT); p.box(-.3, -R - .4, .55, .3, -R - .04, .6, 0xFF1A2438, "titanium", LIT);
        for (int i = -3; i <= 3; i++) p.box(i * .08 - .012, -R - .36, .6, i * .08 + .012, -R - (i == 0 ? .08 : .2), .625, i == 0 ? 0xFFFF6A4A : 0xFFBFF0FF, null, GLOW); p.box(-.16, -R - .8, .34, .16, -R - .52, .52, 0xFF8A5628, "wood", LIT);
        // pivot and index mirror
        aim(p, t, 0); p.box(-.42, -.45, -.3, .42, .42, .28, brass, "alu", LIT); p.box(-.2, -.2, .46, .2, .2, .54, gold, null, GLOW);
        aim(p, t, k + .5); p.box(-.5, -.32, .56, .5, .32, .64, brass, "alu", LIT); p.box(-.43, -.25, .64, .43, .25, .665, 0xFFCFEFFF, null, GLOW);
        // horizon mirror on the port strut, telescope on the starboard strut, three sun shades
        aim(p, t, -H); p.box(-.5, -3.7, .27, .2, -2.9, .37, brass, "alu", LIT); p.box(-.43, -3.62, .37, .13, -2.98, .395, 0xFFCFEFFF, null, GLOW);
        for (int i = 0; i < 3; i++) { aim(p, t, -H); double o = .1 * Math.sin(t * .013 + i * 2); p.box(-.75 - o, -2.55 + i * .5, .3 + i * .06, -.18, -2.15 + i * .5, .34 + i * .06, Meshes.alpha(new int[]{0xFF7A3A, 0x63FFD1, 0x7A9BFF}[i], .55), null, HOLO); }
        aim(p, t, H); p.tx += p.m01 * -3.3 + p.m02 * .52; p.ty += p.m11 * -3.3 + p.m12 * .52; p.tz += p.m21 * -3.3 + p.m22 * .52; p.roll(Math.PI / 2 - H); // tube lies level
        for (int i = 0; i < 8; i++) { double b = i * TAU / 8, q = b + TAU / 8; tube(p, .2, -.2, .8, b, q, dark); tube(p, .28, .8, 1.15, b, q, brass); tube(p, .24, -.5, -.2, b, q, brass); }
        // line of sight: star, index mirror, horizon mirror, eyepiece
        double sx = Math.sin(lift) * 2.6 - .9, sy = 2.0 + Math.cos(lift) * .7; aim(p, t, 0); double hx = -Math.sin(H) * 3.3, hy = -Math.cos(H) * 3.3, pulse = .5 + .2 * Math.sin(t * .05);
        ray(p, sx, sy, 0, 0, .75, pulse); ray(p, 0, 0, hx, hy, .75, pulse); ray(p, hx, hy, -hx - .85, hy, .75, pulse);
        for (int i = 0; i < 3; i++) { double q = (t * .012 + i / 3.0) % 1 * 3; double[][] w = {{sx, sy}, {0, 0}, {hx, hy}, {-hx - .85, hy}}; int a = Math.min(2, (int) q); double f = q - a; aim(p, t, 0); p.tx += 0; p.cube(w[a][0] + (w[a + 1][0] - w[a][0]) * f, w[a][1] + (w[a + 1][1] - w[a][1]) * f, .75, .07, 0xFFFFFFFF, null, GLOW); }
        aim(p, t, 0); star(p, sx, sy, t);
    }
    private static void tube(Meshes.Pen p, double r, double y0, double y1, double b, double q, int c) {
        double c0 = Math.cos(b) * r, s0 = Math.sin(b) * r, c1 = Math.cos(q) * r, s1 = Math.sin(q) * r; p.quad(c0, y1, s0, c1 - c0, 0, s1 - s0, 0, y0 - y1, 0, c, "alu", LIT);
        p.quad(c0, y1, s0, -c0, 0, -s0, c1 - c0, 0, s1 - s0, r > .25 ? 0xFF5CD8FF : 0xFF10142A, null, GLOW); p.quad(0, y0, 0, c0, 0, s0, c1 - c0, 0, s1 - s0, 0xFF10142A, null, GLOW);
    }
    private static void ray(Meshes.Pen p, double x0, double y0, double x1, double y1, double z, double a) {
        double dx = x1 - x0, dy = y1 - y0, l = Math.hypot(dx, dy), nx = -dy / l * .035, ny = dx / l * .035; p.quad(x0 - nx, y0 - ny, z, dx, dy, 0, 2 * nx, 2 * ny, 0, Meshes.alpha(0xFFE9A8, a), null, HOLO); p.quad(x0 - nx * 3, y0 - ny * 3, z - .03, dx, dy, 0, 6 * nx, 6 * ny, 0, Meshes.alpha(0xFFB040, a * .3), null, HOLO);
    }
    private static void star(Meshes.Pen p, double x, double y, double t) {
        double bx = p.tx + p.m00 * x + p.m01 * y + p.m02 * .75, by = p.ty + p.m10 * x + p.m11 * y + p.m12 * .75, bz = p.tz + p.m20 * x + p.m21 * y + p.m22 * .75;
        p.at(bx, by, bz).yaw(t * .02).pitch(.785); p.cube(0, 0, 0, .2, 0xFFFFF3C8, null, GLOW); p.at(bx, by, bz).yaw(-t * .013).roll(.785); p.cube(0, 0, 0, .165, 0xFFFFD76A, null, GLOW);
        for (int i = 0; i < 6; i++) { p.at(bx, by, bz).yaw(.34).roll(i * TAU / 6 + t * .006); double l = .75 + .15 * Math.sin(t * .07 + i * 2); p.quad(-.07, .28, .01 + i * .03, .14, 0, 0, -.07, l, 0, Meshes.alpha(0xFFD060, .7), null, HOLO); }
    }

    /** Ring in the local xz plane without the hidden end faces. */
    private static void hoop(Meshes.Pen p, double r, double w, double h, int n, int c, String tex, int mode, int skip) {
        double a = r - w / 2, b = r + w / 2;
        for (int i = 0; i < n; i++) {
            if (skip > 0 && i % skip == 0) continue; double u = i * TAU / n, q = u + TAU / n, c0 = Math.cos(u), s0 = Math.sin(u), c1 = Math.cos(q), s1 = Math.sin(q);
            p.quad(c0 * b, h / 2, s0 * b, (c1 - c0) * b, 0, (s1 - s0) * b, 0, -h, 0, c, tex, mode); p.quad(c1 * a, h / 2, s1 * a, (c0 - c1) * a, 0, (s0 - s1) * a, 0, -h, 0, c, tex, mode);
            for (int k = -1; k <= 1; k += 2) { double x0 = c0 * a, z0 = s0 * a; if (k > 0) p.quad(x0, h / 2, z0, (c1 - c0) * a, 0, (s1 - s0) * a, c0 * w, 0, s0 * w, c, tex, mode); else p.quad(x0, -h / 2, z0, c0 * w, 0, s0 * w, (c1 - c0) * a, 0, (s1 - s0) * a, c, tex, mode); }
        }
    }
    /** Eight-sided band round a pipe: outside, top and underside. */
    private static void collar(Meshes.Pen p, double r, double in, double h, int c) {
        double k = 1 / Math.cos(TAU / 16); r *= k; in *= k; double w = r - in;
        for (int i = 0; i < 8; i++) {
            double u = i * TAU / 8, q = u + TAU / 8, c0 = Math.cos(u), s0 = Math.sin(u), c1 = Math.cos(q), s1 = Math.sin(q); p.quad(c0 * r, h / 2, s0 * r, (c1 - c0) * r, 0, (s1 - s0) * r, 0, -h, 0, c, null, GLOW);
            p.quad(c0 * in, h / 2, s0 * in, (c1 - c0) * in, 0, (s1 - s0) * in, c0 * w, 0, s0 * w, c, null, GLOW); p.quad(c0 * in, -h / 2, s0 * in, c0 * w, 0, s0 * w, (c1 - c0) * in, 0, (s1 - s0) * in, c, null, GLOW);
        }
    }

    // ---- choir: every pipe has a throat of light behind a mouth; voices travel through the rank, each note leaves as rings
    private static double voice(int i, double t) { double a = .5 + .5 * Math.sin(t * .031 - i * .62), b = .5 + .5 * Math.sin(t * .019 + i * .97 + 1); return Math.max(a * a * a, b * b * b * .8); }
    private static final double[] LEN = {4.2, 5.6, 3.4, 6.7, 4.9, 7.4, 5.8, 8.2, 6.4, 4.4, 7.0, 3.8, 5.1};
    private static final int[] TONE = {0x35E6FF, 0x5A8BFF, 0x9A7BFF, 0x63FFD1};
    private static void choir(Meshes.Pen p, double t) {
        for (int i = 0; i < 13; i++) {
            double a = (i - 6) / 6.0, x = 3.95 * a, z = -.38 + 1.0 * a * a, u = voice(i, t), y0 = -4.42 + .16 * u, r = .2 + LEN[i] * .012, top = y0 + LEN[i], turn = a * .55; int c = TONE[(i * 5 + 1) % 4], n = 8; boolean brass = i % 3 == 1; int lit = brass ? 0xFFFFD890 : 0xFFFFFFFF, mid = brass ? 0xFFE8B45C : 0xFFE4EBF8, low = brass ? 0xFFC8923E : 0xFFC6D0E4;
            for (int s = 0; s < n; s++) {
                p.at(x, 0, z).yaw(turn + s * TAU / n); double w = r * Math.tan(Math.PI / n);
                if (s == 0) { // front: foot, mouth, body
                    p.quad(-w, y0 + .55, r, 2 * w, 0, 0, 0, -.55, 0, lit, "alu", LIT); p.quad(-w, top, r, 2 * w, 0, 0, 0, y0 + 1.15 - top, 0, lit, "alu", LIT);
                    p.quad(-w, y0 + 1.15, r - .09, 2 * w, 0, 0, 0, -.6, 0, 0xFF000000 | c, null, GLOW); double o = .08 + .2 * u; p.box(-w - .03, y0 + .85 + o, r - .06, w + .03, y0 + .95 + o, r + .05, -1, "ivory", LIT); p.box(-w - .03, y0 + .75 - o, r - .06, w + .03, y0 + .85 - o, r + .05, -1, "ivory", LIT);
                } else p.quad(-w, top, r, 2 * w, 0, 0, 0, -LEN[i], 0, s % 2 == 0 ? mid : low, "alu", LIT);
            }
            p.at(x, top, z).yaw(turn + Math.PI / n); collar(p, r + .075, r - .02, .14, 0xFF000000 | c); p.at(x, y0 + 1.5, z).yaw(turn + Math.PI / n); collar(p, r + .05, r - .02, .08, 0xFF2F7BFF);
            // light standing in the pipe, notes going up as rings
            p.at(x, top - .12, z).yaw(turn); p.quad(-r * .62, 0, -r * .62, 2 * r * .62, 0, 0, 0, 0, 2 * r * .62, Meshes.alpha(c, .35 + .65 * u), null, GLOW);
            for (int s = 0; s < 2; s++) { p.at(x, top + .1, z).yaw(turn + s * Math.PI / 2 + .4); p.quad(-r * .5, 1.1 * u + .1, 0, r, 0, 0, 0, -1.1 * u - .1, 0, Meshes.alpha(c, .5 * u), null, HOLO); }
            double q = (t * .012 + i * .37) % 1, room = Math.min(2.2, 7.2 - top); p.at(x, top + .25 + q * room, z).yaw(turn); double was = voice(i, t - q / .012 * .5); double g = r + .1 + q * .3; int col = Meshes.alpha(c, (1 - q) * was * Math.min(1, q * 8)); for (int s = 0; s < 10; s++) { double b = s * TAU / 10, e = b + TAU / 10; p.quad(Math.cos(b) * g, .03, Math.sin(b) * g, (Math.cos(e) - Math.cos(b)) * g, 0, (Math.sin(e) - Math.sin(b)) * g, 0, -.06, 0, col, null, HOLO); }
        }
        // the conductor: a small star that beats time over the console
        double g = t * .031; p.at(1.5 * Math.sin(g), -2.2 + .45 * Math.sin(g * 2), 1.35).yaw(t * .05).roll(.785); p.cube(0, 0, 0, .13, 0xFFFFFFFF, null, GLOW);
        for (int i = 1; i < 9; i++) { double h = g - i * .07; p.at(1.5 * Math.sin(h), -2.2 + .45 * Math.sin(h * 2), 1.35).yaw(h * 3); p.cube(0, 0, 0, .1 - i * .009, Meshes.alpha(0x9AF6FF, .6 - i * .06), null, HOLO); }
    }
}
