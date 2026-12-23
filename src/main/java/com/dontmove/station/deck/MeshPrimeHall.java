package com.dontmove.station.deck;

/** Moving set pieces of the third map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshPrimeHall {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    private MeshPrimeHall() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return switch (kind) { case "titan" -> new double[]{9.3, 16, 8.5}; case "pendulum" -> new double[]{5.7, 12.6, 11.7}; default -> new double[]{8.4, 8.4, 7.5}; }; }
    static void build(String kind, Meshes.Pen p, double t) {
        switch (kind) { case "titan" -> titan(p, t); case "pendulum" -> pendulum(p, t); default -> { if (p.q == 2) heavens(p, t); else star(p, t); } }
    }

    // ------------------------------------------------------------------ tools
    private static int mix(int a, int b, double k) { k = Math.max(0, Math.min(1, k)); int o = 0xFF; for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k); return o; }
    private static double[] norm(double x, double y, double z) { double l = Math.sqrt(x * x + y * y + z * z); return new double[]{x / l, y / l, z / l}; }
    private static double[] cross(double[] a, double[] b) { return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]}; }
    /**
     * Skin over a row of oval sections {x, y, z, half width, half depth}. hint points roughly forward and fixes which way the
     * width runs. Facets are parallelograms, so each takes the mean width of its two edges.
     */
    private static void loft(Meshes.Pen p, double[] hint, int sides, int dark, int light, double[]... s) {
        int n = s.length; double[] ax = norm(s[n - 1][0] - s[0][0], s[n - 1][1] - s[0][1], s[n - 1][2] - s[0][2]), u = cross(ax, hint); u = norm(u[0], u[1], u[2]); double[] w = cross(u, ax);
        for (int i = 0; i + 1 < n; i++) for (int k = 0; k < sides; k++) {
            double a0 = (k - .5) * 2 * Math.PI / sides, a1 = (k + .5) * 2 * Math.PI / sides; double[] m0 = new double[3], m1 = new double[3], e = new double[3];
            for (int c = 0; c < 3; c++) {
                double p0 = s[i][c] + u[c] * s[i][3] * Math.cos(a0) + w[c] * s[i][4] * Math.sin(a0), p1 = s[i][c] + u[c] * s[i][3] * Math.cos(a1) + w[c] * s[i][4] * Math.sin(a1);
                double q0 = s[i + 1][c] + u[c] * s[i + 1][3] * Math.cos(a0) + w[c] * s[i + 1][4] * Math.sin(a0), q1 = s[i + 1][c] + u[c] * s[i + 1][3] * Math.cos(a1) + w[c] * s[i + 1][4] * Math.sin(a1);
                m0[c] = (p0 + p1) / 2; m1[c] = (q0 + q1) / 2; e[c] = (p1 - p0 + q1 - q0) / 2 * 1.05;
            }
            double lit = .5 + .5 * Math.sin((k + .3) * 2 * Math.PI / sides) * w[2] + .1 * ((k + i & 1) - .5);
            p.quad(m0[0] - e[0] / 2, m0[1] - e[1] / 2, m0[2] - e[2] / 2, e[0], e[1], e[2], m1[0] - m0[0], m1[1] - m0[1], m1[2] - m0[2], mix(dark, light, lit), "ivory", LIT);
        }
    }
    /** A rounded mass between two points, r wide and q deep at its middle. */
    private static void mass(Meshes.Pen p, double[] hint, int sides, int dark, int light, double x0, double y0, double z0, double x1, double y1, double z1, double r, double q) {
        double[][] s = new double[5][]; for (int i = 0; i < 5; i++) { double k = i / 4.0, f = Math.sqrt(Math.max(.01, 1 - (2 * k - 1) * (2 * k - 1) * .985)); s[i] = new double[]{x0 + (x1 - x0) * k, y0 + (y1 - y0) * k, z0 + (z1 - z0) * k, r * f, q * f}; } loft(p, hint, sides, dark, light, s);
    }
    /** A limb between two joints; profile holds {part of the way, half width, half depth}. */
    private static void limb(Meshes.Pen p, double[] hint, int sides, int dark, int light, double[] a, double[] b, double[]... f) {
        double[][] s = new double[f.length][]; for (int i = 0; i < f.length; i++) { double k = f[i][0]; s[i] = new double[]{a[0] + (b[0] - a[0]) * k, a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, f[i][1], f[i][2]}; } loft(p, hint, sides, dark, light, s);
    }
    /** A hoop in the local xz plane, four faces per part. */
    private static void hoop(Meshes.Pen p, double r, double w, double h, int n, int c, String tex, int mode) {
        for (int i = 0; i < n; i++) {
            double a = i * 2 * Math.PI / n, b = (i + 1) * 2 * Math.PI / n, i0 = r - w / 2, o = r + w / 2, ca = Math.cos(a), sa = Math.sin(a), dc = Math.cos(b) - ca, ds = Math.sin(b) - sa, y = h / 2 - (tex == null ? 0 : (i & 1) * Math.min(.02, h * .15)); // every second part a touch thinner: they overlap at the joints
            p.quad(ca * o, y, sa * o, dc * o, 0, ds * o, 0, -2 * y, 0, c, tex, mode); p.quad(ca * i0, y, sa * i0, dc * i0, 0, ds * i0, 0, -2 * y, 0, c, tex, mode);
            for (int s = -1; s <= 1; s += 2) p.quad(ca * i0, s * y, sa * i0, dc * r, 0, ds * r, ca * w, 0, sa * w, c, tex, mode);
        }
    }
    private static void line(Meshes.Pen p, double[] a, double[] b, double w, int c, int mode) { p.quad(a[0], a[1] - w, a[2], b[0] - a[0], b[1] - a[1], b[2] - a[2], 0, 2 * w, 0, c, null, mode); p.quad(a[0] - w, a[1], a[2] - w, b[0] - a[0], b[1] - a[1], b[2] - a[2], 2 * w, 0, 2 * w, c, null, mode); }

    // ------------------------------------------------------------------ the titan. Host block at (0, F + 14, 18); his plinth ends 9.5 below.
    private static final int DARK = 0x6E4720, GOLD = 0xFFD27A, CLOTH0 = 0x24544E, CLOTH1 = 0x86C8B4;
    private static final double[] FRONT = {0, 0, 1};
    private static void titan(Meshes.Pen p, double t) {
        double b = .05 * Math.sin(t * .03); // he breathes
        p.at(.5, -9.5, .5);
        double[] hipL = {1.05, 7.7, .1}, kneeL = {1.9, 4.75, 2.5}, ankL = {1.75, .75, 1.9}, hipR = {-1.05, 7.7, -.1}, kneeR = {-1.85, 4.2, -1.0}, ankR = {-2.05, .8, -3.3};
        double[][] thigh = {{-.12, .7, .8}, {.1, 1.12, 1.22}, {.35, 1.15, 1.25}, {.7, .88, .95}, {.95, .68, .76}, {1.06, .5, .5}}, shin = {{-.05, .6, .68}, {.1, .74, .8}, {.3, .86, .98}, {.55, .66, .74}, {.85, .42, .5}, {1.05, .46, .56}};
        limb(p, FRONT, 8, DARK, GOLD, hipL, kneeL, thigh); limb(p, FRONT, 8, DARK, GOLD, kneeL, ankL, shin); limb(p, FRONT, 8, DARK, GOLD, hipR, kneeR, thigh); limb(p, FRONT, 8, DARK, GOLD, kneeR, ankR, shin);
        mass(p, FRONT, 7, DARK, GOLD, 1.95, 5.3, 2.75, 1.9, 4.1, 2.85, .5, .4); mass(p, FRONT, 7, DARK, GOLD, -1.8, 4.8, -.5, -1.9, 3.7, -.65, .5, .4);
        foot(p, ankL, 0); foot(p, ankR, -.35);
        // trunk: narrow waist, great barrel of a chest, bowed under the load
        loft(p, FRONT, 12, DARK, GOLD, new double[]{0, 6.7, 0, 1.5, 1.1}, new double[]{0, 7.6, .05, 1.95, 1.4}, new double[]{0, 8.6, .2, 1.72, 1.22}, new double[]{0, 9.6, .4, 1.7, 1.2}, new double[]{0, 10.7, .55, 2.15, 1.42 + b}, new double[]{0, 11.8, .6, 2.6, 1.6 + b}, new double[]{0, 12.8, .6, 2.75, 1.45 + b}, new double[]{0, 13.5, .65, 1.9, 1.0}, new double[]{0, 13.9, .75, .9, .75});
        for (int s = -1; s <= 1; s += 2) {
            mass(p, FRONT, 7, DARK, GOLD, s * .35, 11.85, 1.75 + b, s * 2.2, 12.25, 1.45 + b, .8, .55);                                     // breast
            for (int k = 0; k < 3; k++) mass(p, FRONT, 6, DARK, GOLD, s * .12, 10.55 - k * .72, 1.68 - k * .13 + b, s * .95, 10.6 - k * .72, 1.5 - k * .13 + b, .34, .26); // belly
            mass(p, FRONT, 7, DARK, GOLD, s * .5, 12.9, -.7, s * 1.9, 10.2, -.45, .75, .5);                                             // back
            double[] sh = {s * 2.75, 13.0, .55}, el = {s * 5.15, 13.55, .85}, wr = {s * 5.75, 16.1, -.05};
            mass(p, FRONT, 8, DARK, GOLD, s * 1.9, 13.05, .55, s * 4.0, 13.4, .65, 1.02, 1.05);                                         // shoulder
            limb(p, FRONT, 8, DARK, GOLD, sh, el, new double[]{.1, .8, .82}, new double[]{.4, .82, .92}, new double[]{.62, .8, .88}, new double[]{.9, .55, .6}, new double[]{1.08, .42, .45});
            limb(p, FRONT, 8, DARK, GOLD, el, wr, new double[]{-.1, .45, .5}, new double[]{.08, .64, .66}, new double[]{.32, .7, .72}, new double[]{.7, .48, .5}, new double[]{1, .36, .4});
            limb(p, FRONT, 8, 0x3A5F60, 0xA8E0D0, el, wr, new double[]{.76, .5, .54}, new double[]{.78, .56, .6}, new double[]{.95, .5, .54}, new double[]{.97, .42, .46}); // bracer
            // hand spread under the great circle
            p.at(.5 + s * 5.9, -9.5 + 16.75, .5 - .2).roll(-s * .2); p.box(-.5, -.5, -.3, .5, .35, .3, mix(DARK, GOLD, .6), "white", LIT); for (int k = 0; k < 4; k++) p.box(-.5 + k * .26, .35, -.26, -.28 + k * .26, 1.0 - Math.abs(k - 1.5) * .12, .1, mix(DARK, GOLD, .5 + k * .1), "white", LIT); p.at(.5 + s * 5.9, -9.5 + 16.7, .5 - .2).roll(s * .9); p.box(-.13, .1, .0, .13, .9, .28, mix(DARK, GOLD, .7), "white", LIT); p.at(.5, -9.5, .5);
        }
        head(p); cloth(p, t); water(p, t);
    }
    private static void foot(Meshes.Pen p, double[] a, double yaw) {
        double c = Math.cos(yaw), s = Math.sin(yaw); double[] h = {s, 0, c}; double x = a[0], z = a[2];
        loft(p, new double[]{0, 1, 0}, 8, DARK, GOLD, new double[]{x - h[0] * .8, .35, z - h[2] * .8, .3, .3}, new double[]{x - h[0] * .5, .45, z - h[2] * .5, .5, .45}, new double[]{x + h[0] * .4, .5, z + h[2] * .4, .55, .5}, new double[]{x + h[0] * 1.3, .3, z + h[2] * 1.3, .68, .32}, new double[]{x + h[0] * 1.9, .2, z + h[2] * 1.9, .6, .2}, new double[]{x + h[0] * 2.15, .15, z + h[2] * 2.15, .4, .12});
    }
    private static void head(Meshes.Pen p) {
        loft(p, FRONT, 8, DARK, GOLD, new double[]{0, 13.4, .7, .95, .9}, new double[]{0, 14.2, 1.15, .72, .75}, new double[]{0, 14.7, 1.4, .68, .7});
        p.at(.5, -9.5 + 14.5, .5 + 1.55).pitch(.42);
        loft(p, FRONT, 10, DARK, GOLD, new double[]{0, -.15, .1, .45, .5}, new double[]{0, .15, .12, .72, .78}, new double[]{0, .7, .1, .84, .95}, new double[]{0, 1.3, .05, .9, 1.0}, new double[]{0, 1.8, 0, .84, .95}, new double[]{0, 2.2, -.05, .5, .6}, new double[]{0, 2.35, -.05, .1, .1});
        int hair = 0xFF4A2A14, h2 = 0xFF7A4A22, f = mix(DARK, GOLD, .85), sh = mix(DARK, GOLD, .1);
        p.box(-.16, .72, .9, .16, 1.32, 1.24, f, "white", LIT); p.box(-.62, 1.28, .84, .62, 1.46, 1.1, f, "white", LIT); for (int s = -1; s <= 1; s += 2) { p.box(s * .36 - .17, 1.05, .9, s * .36 + .17, 1.26, 1.0, sh, "white", LIT); p.box(s * .36 - .07, 1.1, .98, s * .36 + .07, 1.22, 1.03, 0xFFBFF6FF, null, GLOW); p.box(s * .88 - .1, .85, -.15, s * .88 + .1, 1.3, .2, f, "white", LIT); }
        // beard and curls
        loft(p, FRONT, 8, 0x3A2010, 0x9A6230, new double[]{0, .78, .55, .74, .62}, new double[]{0, .4, .6, .78, .68}, new double[]{0, -.15, .72, .6, .55}, new double[]{0, -.75, .85, .3, .3}, new double[]{0, -.95, .9, .08, .08});
        for (int i = 0; i < 20; i++) { double a = Math.PI * (i % 10) / 9 + Math.PI, r = .92, y = 1.35 + (i / 10) * .5 - .25 * Math.abs(Math.cos(a)) * 0; if (i > 10) r = .72; double x = Math.cos(a) * r, z = Math.sin(a) * r * 1.05 + (i > 10 ? .05 : -.02); double e = i % 3 * .025;
            // each curl is turned and set a little differently, so that no two share a plane
            p.at(.5, -9.5 + 14.5, .5 + 1.55).pitch(.42); p.tx += p.m00 * x + p.m01 * y + p.m02 * z; p.ty += p.m10 * x + p.m11 * y + p.m12 * z; p.tz += p.m20 * x + p.m21 * y + p.m22 * z; p.yaw((i - 9.5) * .04); p.box(-.24, -.3 - e, -.24, .24, .23 - e, .24, i % 3 == 0 ? h2 : hair, "white", LIT); }
        p.at(.5, -9.5 + 14.5, .5 + 1.55).pitch(.42);
        p.box(-.9, 1.6, -.95, .9, 1.76, .98, 0xFFFFD98A, "alu", LIT); p.box(-.14, 1.55, .96, .14, 1.95, 1.04, 0xFF8AF0FF, null, GLOW); p.at(.5, -9.5, .5);
    }
    /** A kilt and a long sash that stirs in the draught of the hall. */
    private static void cloth(Meshes.Pen p, double t) {
        int n = 16; for (int k = 0; k < n; k++) {
            double a = k * 2 * Math.PI / n, a1 = (k + 1) * 2 * Math.PI / n, f = (k & 1) * .16, sway = .1 * Math.sin(t * .04 + k * .9), len = 3.5 + .7 * Math.sin(a * 2 + .8), y0 = 8.35;
            double x0 = Math.cos(a) * 1.98, z0 = Math.sin(a) * 1.5 + .1, x1 = Math.cos(a1) * 1.98, z1 = Math.sin(a1) * 1.5 + .1, front = Math.sin((a + a1) / 2), out = .55 + .75 * Math.max(0, front) + .5 * Math.max(0, -front), cx = Math.cos((a + a1) / 2) * out * .75, cz = front * out + sway;
            p.quad(x0 * (1 + f * .3), y0, z0, (x1 - x0) * 1.35, 0, (z1 - z0) * 1.35, cx * (1 + f), -len, cz, mix(CLOTH0, CLOTH1, (k & 1) * .55 + .25 * (front + .6)), "white", LIT);
            p.quad(x0 * (1 + f * .3) + cx * (1 + f) * 1.01, y0 - len + .22, z0 + cz * 1.02, (x1 - x0) * 1.35, 0, (z1 - z0) * 1.35, 0, -.24, 0, 0xFFE8B860, "alu", LIT);
        }
        // a fold of the mantle crosses the chest and falls down the back
        double[][] m = {{-1.9, 8.6, 1.2}, {-1.2, 9.6, 1.95}, {-.2, 10.7, 2.3}, {.9, 11.8, 2.45}, {1.9, 12.9, 1.95}, {2.35, 13.9, .8}, {2.1, 13.6, -.6}, {1.3, 12.2, -1.35}, {.2, 10.6, -1.45}, {-.9, 9.2, -1.6}};
        for (int i = 0; i + 1 < m.length; i++) for (int k = 0; k < 3; k++) { double o = (k - 1) * .42; p.quad(m[i][0] - o * .8 - .2, m[i][1] + o * .75 + .15, m[i][2] + (k == 1 ? .1 : 0), m[i + 1][0] - m[i][0], m[i + 1][1] - m[i][1], m[i + 1][2] - m[i][2], .36, -.36, i > 4 ? -.05 : .05, mix(CLOTH0, CLOTH1, .25 + .3 * k), "white", LIT); }
        p.at(.5, -9.5 + 8.35, .5 + .1); hoop(p, 1.62, .34, .42, 14, 0xFFE8B860, "alu", LIT); p.at(.5, -9.5, .5);
        double[] q = {-1.6, 8.3, -1.0}; for (int i = 0; i < 9; i++) { double k = i / 9.0, wv = .5 * Math.sin(t * .045 - i * .75) * k; double[] r = {-1.6 - .22 * i + wv * .6, 8.3 - .62 * i - .1 * Math.sin(i), -1.0 - .34 * i + wv}; p.quad(q[0] - .6, q[1], q[2], 1.2, 0, -.35, r[0] - q[0], r[1] - q[1], r[2] - q[2], mix(CLOTH0, CLOTH1, .35 + .4 * Math.sin(i * 1.3 - t * .045)), "white", LIT); q = r; }
    }
    /** Twelve jets leap from the pool's rim towards the plinth. */
    private static void water(Meshes.Pen p, double t) {
        for (int i = 0; i < 12; i++) { double a = (i + .5) * Math.PI / 6, ca = Math.cos(a), sa = Math.sin(a), pulse = .85 + .15 * Math.sin(t * .05 + i * 2.6); double pr = 8.9, py = -5.9;
            for (int k = 1; k <= 7; k++) { double f = k / 7.0, r = 8.9 - 3.1 * f, y = -5.9 + pulse * 4 * 2.5 * f * (1 - f) - .1 * f, w = .07 + .1 * f; for (int m = 0; m < 2; m++) p.quad(ca * pr - (m == 0 ? sa * w : 0), py - (m == 1 ? w : 0), sa * pr + (m == 0 ? ca * w : 0), ca * (r - pr), y - py, sa * (r - pr), m == 0 ? 2 * sa * w : 0, m == 1 ? 2 * w : 0, m == 0 ? -2 * ca * w : 0, Meshes.alpha(k % 2 == (int) (t / 3 + i) % 2 ? 0xD8FBFF : 0x7FDFF0, .55 - .25 * f), null, HOLO); pr = r; py = y; }
        }
    }

    // ------------------------------------------------------------------ the heavens on his shoulders. Host block at (0, F + 26, 18).
    private static final double[][] SKY = new double[46][]; private static final int[][] LINES;
    static { // fixed stars spread evenly, each joined to its nearest neighbours
        java.util.List<int[]> l = new java.util.ArrayList<>();
        for (int i = 0; i < SKY.length; i++) { double y = 1 - (i + .5) * 2 / SKY.length, r = Math.sqrt(1 - y * y), a = i * 2.39996 + .35 * Math.sin(i * 7.1); SKY[i] = new double[]{r * Math.cos(a) * 6, y * 6, r * Math.sin(a) * 6}; }
        for (int i = 0; i < SKY.length; i++) { if (i % 3 == 2) continue; int best = -1; double m = 99; for (int j = i + 1; j < SKY.length; j++) { double e = Math.hypot(Math.hypot(SKY[i][0] - SKY[j][0], SKY[i][1] - SKY[j][1]), SKY[i][2] - SKY[j][2]); if (e < m) { m = e; best = j; } } if (best > 0) l.add(new int[]{i, best}); }
        LINES = l.toArray(new int[0][]);
    }
    private static void heavens(Meshes.Pen p, double t) {
        // centre of the sphere: 20.9 over the plinth, a step behind the bowed head
        double cy = -21.5 + 20.9, ox = .5, oz = .5 - 1.0; int brass = 0xFFE9BC66, deep = 0xFFB07A34;
        p.at(ox, cy, oz).pitch(Math.PI / 2); hoop(p, 7.25, .5, .42, 36, brass, "alu", LIT);
        p.at(ox, cy, oz).pitch(Math.PI / 2).roll(Math.PI / 2); hoop(p, 7.0, .3, .3, 36, deep, "alu", LIT);
        p.at(ox, cy, oz); hoop(p, 7.3, .7, .22, 36, brass, "alu", LIT); hoop(p, 7.3, .12, .3, 36, 0xFF6FE8F6, null, GLOW);
        // the turning sphere, tilted like a planet's axis
        double a = t * .006; p.at(ox, cy, oz).roll(.41).yaw(a);
        p.box(-.11, -7.6, -.11, .11, 7.6, .11, brass, "alu", LIT); for (int s = -1; s <= 1; s += 2) p.box(-.32, s * 7.5 - .3, -.32, .32, s * 7.5 + .3, .32, 0xFFFFDFA0, "alu", LIT);
        hoop(p, 6.6, .3, .3, 32, deep, "alu", LIT);
        for (int s = -1; s <= 1; s += 2) { p.at(ox, cy, oz).roll(.41).yaw(a).pitch(0); p.tx += -Math.sin(.41) * s * 3.0; p.ty += Math.cos(.41) * s * 3.0; hoop(p, 5.9, .2, .2, 28, deep, "alu", LIT); }
        p.at(ox, cy, oz).roll(.41).yaw(a).pitch(.41); hoop(p, 6.45, .12, 1.0, 36, brass, "alu", LIT); hoop(p, 6.55, .02, .3, 36, 0xFFFFD27A, null, GLOW);
        // stars and the figures drawn between them
        p.at(ox, cy, oz).roll(.41).yaw(a); for (int[] l : LINES) line(p, SKY[l[0]], SKY[l[1]], .03, Meshes.alpha(0x8FF2FF, .55), HOLO);
        for (int i = 0; i < SKY.length; i++) { double w = .1 + .06 * (i * 7 % 5 == 0 ? 2 : 1) + .03 * Math.sin(t * .1 + i * 2.2), x = SKY[i][0], y = SKY[i][1], z = SKY[i][2]; p.quad(x - w, y + w, z, 2 * w, 0, 0, 0, -2 * w, 0, 0xFFE8FDFF, null, GLOW); p.quad(x, y + w, z - w, 0, 0, 2 * w, 0, -2 * w, 0, 0xFFE8FDFF, null, GLOW); }
        // the sun in the middle, three worlds around it
        for (int i = 0; i < 4; i++) { p.at(ox, cy, oz).yaw(t * .02 + i * .8).pitch(i * .9 + t * .013); double s = 1.15; p.box(-s, -s, -s, s, s, s, i % 2 == 0 ? 0xFFFFE9B0 : 0xFFFFC860, null, GLOW); }
        for (int i = 0; i < 3; i++) { p.at(ox, cy, oz).yaw(i * Math.PI / 3 + t * .004); for (int k = 0; k < 3; k++) { double s = 1.9 + k * .7; p.quad(-s, s, 0, 2 * s, 0, 0, 0, -2 * s, 0, Meshes.alpha(0xFFB850, .13), null, HOLO); } }
        double[][] w = {{2.7, .032, .3, 0x57D8EE}, {3.8, -.021, .42, 0xFF8A5C}, {4.9, .014, .5, 0xB98AFF}};
        for (double[] q : w) { p.at(ox, cy, oz).roll(.2).yaw(t * q[1]); double s = q[2]; p.at(ox, cy, oz).roll(.2).yaw(t * q[1]); p.box(q[0] - s, -s, -s, q[0] + s, s, s, 0xFF000000 | (int) q[3], "ivory", LIT); double up = q == w[1] ? .08 : 0; p.box(q[0] - s * 1.5, up - .03, -s * 1.5, q[0] + s * 1.5, up + .03, s * 1.5, brass, "alu", LIT); }
    }

    /** Star lantern for the corners of the hall: a burst of brass points round a warm heart, slowly turning. */
    private static void star(Meshes.Pen p, double t) {
        double a = t * .008; int brass = 0xFFE9BC66; p.at(0, 0, 0); p.box(-.06, 1, -.06, .06, 2.5, .06, brass, "alu", LIT);
        for (int i = 0; i < 26; i++) {
            double y = 1 - (i + .5) * 2 / 26, r = Math.sqrt(1 - y * y), h = i * 2.39996 + a, l = i % 3 == 0 ? 3.4 : 2.3; double[] d = {r * Math.cos(h), y, r * Math.sin(h)};
            p.at(0, 0, 0).yaw(-h + Math.PI / 2).pitch(-Math.asin(y)); // local z now points outward
            p.box(-.17, -.17, .5, .17, .17, l * .55, brass, "alu", LIT); p.box(-.09, -.09, l * .55, .09, .09, l, brass, "alu", LIT); p.box(-.13, -.13, l - .12, .13, .13, l + .14, 0xFFFFF2CC, null, GLOW);
        }
        for (int i = 0; i < 3; i++) { p.at(0, 0, 0).yaw(a * 2 + i * .7).pitch(i * .6); p.box(-.62, -.62, -.62, .62, .62, .62, 0xFFFFDC92, null, GLOW); }
        for (int i = 0; i < 2; i++) { p.at(0, 0, 0).yaw(i * Math.PI / 2); p.quad(-2.2, 2.2, 0, 4.4, 0, 0, 0, -4.4, 0, Meshes.alpha(0xFFC860, .1), null, HOLO); }
        p.at(0, 0, 0).pitch(.3).yaw(a); hoop(p, 2.7, .12, .16, 24, brass, "alu", LIT);
    }

    // ------------------------------------------------------------------ the hour pendulum. Host block at (0, F + 12, 0), wire from F + 24.
    private static void pendulum(Meshes.Pen p, double t) {
        double top = 11.5, len = 21.6, sw = .19 * Math.sin(t * .036), turn = t * .0009 + .5; int brass = 0xFFEBC06C, deep = 0xFFA87432;
        p.at(-0 + .5, top, .5).yaw(turn).roll(sw); p.box(-.035, -len, -.035, .035, -.05, .035, 0xFFD8DEE8, "alu", LIT); p.box(-.25, -.4, -.25, .25, 0, .25, brass, "alu", LIT);
        loft(p, FRONT, 12, 0x8A5A22, 0xFFDC90, new double[]{0, -len + 2.0, 0, .12, .12}, new double[]{0, -len + 1.7, 0, .3, .3}, new double[]{0, -len + 1.4, 0, .75, .75}, new double[]{0, -len + .9, 0, 1.0, 1.0}, new double[]{0, -len + .5, 0, .95, .95}, new double[]{0, -len, 0, .6, .6}, new double[]{0, -len - .5, 0, .2, .2}, new double[]{0, -len - .9, 0, .03, .03});
        p.box(-.1, -len + .55, -1.06, .1, -len + .85, 1.06, 0xFF7FF0FF, null, GLOW); p.box(-1.06, -len + .55, -.1, 1.06, -len + .85, .1, 0xFF7FF0FF, null, GLOW);
        // its trail of light on the dial, and the ring of hours that wakes as it passes
        double y = -12.5 + .04; for (int i = 0; i < 14; i++) { double q = Math.sin((t - i * 1.6) * .036) * .19 * len, n = Math.sin((t - i * 1.6 - 1.6) * .036) * .19 * len; p.at(.5, y + i * .001, .5).yaw(turn); p.quad(q, 0, -.12, n - q, 0, 0, 0, 0, .24, Meshes.alpha(0xFFD27A, .6 * (1 - i / 14.0)), null, HOLO); }
        for (int i = 0; i < 24; i++) { double a = i * Math.PI / 12, d = Math.abs(Math.sin(a + turn)), near = d < .3 && Math.signum(Math.cos(a + turn)) == Math.signum(sw) ? Math.min(1, Math.abs(sw) / .16) * (1 - d / .3) : 0; p.at(.5, y, .5).yaw(-a); double w = i % 6 == 0 ? .16 : .08; p.quad(4.25, .01, -w, .5, 0, 0, 0, 0, 2 * w, mix(0x7A5A28, 0xFFF0C0, .25 + .75 * near), null, GLOW); }
    }
}
