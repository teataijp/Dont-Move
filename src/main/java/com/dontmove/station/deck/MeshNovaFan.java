package com.dontmove.station.deck;

/** Moving set pieces of the fourth map's Cafeteria and Lounge. t is the machine clock in ticks; everything is a pure function of it. */
final class MeshNovaFan {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO, BRASS = 0xFFE9BE62;
    private static final double TAU = Math.PI * 2;
    private MeshNovaFan() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("samovar") ? new double[]{4, 5, 6} : new double[]{6, 12, 2}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("samovar")) samovar(p, t); else mobile(p, t); }

    private static int mix(int a, int b, double k) { k = Math.max(0, Math.min(1, k)); int o = 0xFF; for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k); return o; }
    private interface Shade { int at(double nx, double ny, double nz, double around); }
    private static final Shade COPPER = (x, y, z, w) -> mix(0x6A240C, 0xFF9C5C, .42 + .36 * y + .3 * Math.pow(Math.max(0, .5 * x + .75 * z + .3 * y), 3) + .12 * Math.cos(w * TAU * 10)), GOLD = (x, y, z, w) -> mix(0x8A5A18, 0xFFE9A8, .5 + .4 * y + .25 * (x * .4 + z * .6));
    /** Turned body: rows of {radius, height}; shaded by its own normals, so it needs no texture. Rows that shrink or grow keep the wide edge closed. */
    private static void lathe(Meshes.Pen p, double[][] q, int n, Shade s) {
        for (int i = 0; i + 1 < q.length; i++) for (int k = 0; k < n; k++) {
            double a = k * TAU / n, b = a + TAU / n, m = (a + b) / 2; double[] w = q[i][0] >= q[i + 1][0] ? q[i] : q[i + 1], o = w == q[i] ? q[i + 1] : q[i];
            double dr = q[i + 1][0] - q[i][0], dy = q[i + 1][1] - q[i][1], l = Math.hypot(dr, dy), side = dy >= 0 ? 1 : -1, nr = dy / l * side, ny = -dr / l * side; int c = s.at(Math.sin(m) * nr, ny, Math.cos(m) * nr, k / (double) n);
            double ax = Math.sin(a) * w[0], az = Math.cos(a) * w[0], ux = Math.sin(b) * w[0] - ax, uz = Math.cos(b) * w[0] - az, vx = Math.sin(a) * o[0] - ax, vz = Math.cos(a) * o[0] - az, vy = o[1] - w[1];
            if (vy < 0) p.quad(ax, w[1], az, ux, 0, uz, vx, vy, vz, c, null, GLOW); else p.quad(ax, w[1], az, vx, vy, vz, ux, 0, uz, c, null, GLOW);
        }
    }
    /** Ring with a square section, lying flat. */
    private static void band(Meshes.Pen p, double r, double w, double h, double y, int n, Shade s) { lathe(p, new double[][]{{r, y - h}, {r + w, y - h * .6}, {r + w, y + h * .6}, {r, y + h}}, n, s); }
    /** Square bar between two points in the pen's current position. */
    private static void bar(Meshes.Pen p, double ax, double ay, double az, double bx, double by, double bz, double w, int c) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, l = Math.sqrt(dx * dx + dy * dy + dz * dz), h = Math.hypot(dx, dz), sx = h < .1 * l ? w : -dz / h * w, sz = h < .1 * l ? 0 : dx / h * w, ux = -dy * sz / l, uy = (dz * sx - dx * sz) / l, uz = dy * sx / l;
        if (l < 1e-6) return; double q = -1; for (int i = 0; i < 4; i++) { double c0 = i == 0 || i == 3 ? .5 : -.5, c1 = i < 2 ? .5 : -.5, d0 = i == 0 ? -1 : i == 2 ? 1 : 0, d1 = i == 1 ? -1 : i == 3 ? 1 : 0; p.quad(ax + sx * c0 + ux * c1, ay + uy * c1, az + sz * c0 + uz * c1, dx, dy, dz, sx * d0 + ux * d1, uy * d1, sz * d0 + uz * d1, i == 0 ? c : mix(c, 0, i * .1), null, GLOW); }
    }

    /** The great copper urn on the bar: fire in its foot, cups riding round its crown, a teapot keeping warm on top. Axis half a block south of the host. */
    private static void samovar(Meshes.Pen p, double t) {
        double cz = .5, b = -3.5; double glow = .6 + .25 * Math.sin(t * .11) + .15 * Math.sin(t * .27 + 1);
        p.at(0, b, cz); p.box(-1.4, .01, -.92, 1.4, .3, .92, 0xFF8A5A1C, null, GLOW); p.box(-1.2, .3, -.8, 1.2, .42, .8, BRASS, null, GLOW);
        lathe(p, new double[][]{{.86, .42}, {.74, .62}, {.7, 1.05}, {.95, 1.3}, {1.45, 1.75}, {1.82, 2.5}, {1.9, 3.3}, {1.72, 4.1}, {1.2, 4.62}, {.92, 4.85}, {.84, 5.3}}, 20, COPPER);
        band(p, .7, .22, .09, 1.08, 20, GOLD); band(p, 1.86, .12, .09, 2.62, 20, GOLD); band(p, 1.68, .13, .07, 4.1, 20, GOLD); band(p, .88, .2, .08, 4.88, 20, GOLD);
        // fire door on both faces
        for (int s = -1; s <= 1; s += 2) { p.at(0, b, cz); double z0 = s * .72; p.box(-.34, .6, Math.min(z0, s * .8), .34, 1.0, Math.max(z0, s * .8), BRASS, null, GLOW); for (int i = 0; i < 4; i++) p.box(-.26 + i * .14, .66, Math.min(s * .8, s * .83), -.18 + i * .14, .94, Math.max(s * .8, s * .83), mix(0x7A2206, 0xFFC45A, glow * (.7 + .3 * Math.sin(t * .3 + i * 1.9))), null, GLOW); }
        // medallion: a slow sun
        for (int s = -1; s <= 1; s += 2) { p.at(0, b + 3.3, cz + s * 1.98).pitch(Math.PI / 2 * s); lathe(p, new double[][]{{.62, 0}, {.6, .1}, {.5, .14}, {.01, .16}}, 16, GOLD); for (int i = 0; i < 8; i++) { p.at(0, b + 3.3, cz + s * 2.15).roll(t * .012 * s + i * Math.PI / 4); p.box(-.045, .16, -.03, .045, .46, .03, i % 2 == 0 ? 0xFFB8421C : 0xFFFFF2C4, null, GLOW); } }
        // taps left and right of the medallion, tea falls into the cups below them now and then
        for (int s = -1; s <= 1; s += 2) for (int e = -1; e <= 1; e += 2) {
            p.at(s * .95, b, cz); double z = e; bar(p, 0, 2.05, z * 1.3, 0, 2.0, z * 1.86, .13, 0xFFD9A94A); bar(p, 0, 2.02, z * 1.84, 0, 1.55, z * 1.9, .1, 0xFFE9BE62);
            p.at(s * .95, b + 2.12, cz + z * 1.72).yaw(.5 * Math.sin(t * .02 + s + e)); p.box(-.2, 0, -.03, .2, .07, .03, BRASS, null, GLOW); double run = Math.sin(t * .028 + s * 1.7 + e); if (run > .45) { p.at(s * .95, b, cz + z * 1.9); p.box(-.022, .62, -.022, .022, 1.55, .022, 0xFFC9702A, null, GLOW); }
        }
        // handles
        for (int s = -1; s <= 1; s += 2) { p.at(0, b, cz); double[][] h = {{1.8, 3.75}, {2.25, 3.95}, {2.5, 3.6}, {2.42, 3.05}, {1.86, 2.85}}; for (int i = 0; i < 4; i++) bar(p, s * h[i][0], h[i][1], 0, s * h[i + 1][0], h[i + 1][1], 0, i % 2 == 0 ? .1 : .15, i == 1 || i == 2 ? 0xFF3A2016 : BRASS); }
        // crown, with cups that ride round it on hooks
        p.at(0, b, cz).yaw(t * .01); band(p, 2.5, .1, .07, 5.45, 28, GOLD); for (int i = 0; i < 6; i++) { double a = i * TAU / 6; bar(p, Math.sin(a) * .8, 5.2, Math.cos(a) * .8, Math.sin(a) * 2.52, 5.45, Math.cos(a) * 2.52, .07, BRASS); }
        int[] china = {0xFFF6EFE2, 0xFFE8573C, 0xFFF6EFE2, 0xFF3FA79C, 0xFFF6EFE2, 0xFFF0B63C};
        for (int i = 0; i < 12; i++) { double a = t * .01 + (i + .5) * TAU / 12, sw = .22 * Math.sin(t * .05 + i * 1.3); p.at(Math.sin(a) * 2.55, b + 5.38, cz + Math.cos(a) * 2.55).yaw(a).roll(sw); bar(p, 0, 0, 0, 0, -.22, 0, .035, BRASS); p.ty += 0; p.box(-.17, -.52, -.17, .17, -.22, .17, china[i % 6], null, GLOW); p.box(-.11, -.6, -.11, .11, -.52, .11, 0xFFD9A94A, null, GLOW); p.box(.17, -.45, -.03, .27, -.29, .03, china[i % 6], null, GLOW); }
        // the pot on top, its lid lifting with the steam
        p.at(0, b, cz).yaw(.6 + .15 * Math.sin(t * .006)); lathe(p, new double[][]{{.42, 5.3}, {.62, 5.45}, {.8, 5.85}, {.72, 6.3}, {.42, 6.6}, {.34, 6.68}}, 16, (x, y, z, w) -> mix(mix(0x8C2414, 0xFF7A52, .5 + .3 * y + .3 * z), 0xFFF2D8, Math.floorMod((int) (w * 16), 4) == 0 ? .75 : 0));
        double lid = .05 * Math.max(0, Math.sin(t * .13)) + .03 * Math.max(0, Math.sin(t * .31)); p.at(0, b + lid, cz).yaw(.6); lathe(p, new double[][]{{.4, 6.7}, {.3, 6.84}, {.09, 6.94}, {.13, 7.04}, {.02, 7.16}}, 12, GOLD);
        p.at(0, b, cz).yaw(.6 + .15 * Math.sin(t * .006)); bar(p, .7, 5.75, 0, 1.12, 6.0, 0, .2, 0xFFD8503A); bar(p, 1.08, 5.96, 0, 1.3, 6.42, 0, .14, 0xFFE9BE62); bar(p, -.68, 6.2, 0, -1.12, 6.3, 0, .1, BRASS); bar(p, -1.1, 6.32, 0, -1.1, 5.75, 0, .1, BRASS); bar(p, -1.12, 5.76, 0, -.74, 5.68, 0, .1, BRASS);
        for (int i = 0; i < 18; i++) { double k = (t * .009 + i / 18.0) % 1, r = .1 + k * .42, a = .6 + i * .5; p.at((1.3 + k * .5) * Math.cos(.6) * (i % 3 == 0 ? 1 : .2) + .25 * Math.sin(k * 5 + i), b + 6.6 + k * 1.75, cz - 1.3 * Math.sin(.6) * (i % 3 == 0 ? 1 : .2) + .25 * Math.cos(k * 4 + i)).yaw(a + t * .01).pitch(i * .7); p.quad(-r, -r, 0, 2 * r, 0, 0, 0, 2 * r, 0, Meshes.alpha(0xFFE9D0, .16 * Math.sin(k * Math.PI)), null, HOLO); }
    }

    /** A balanced mobile of three storeys: moons, leaves and a small sun, each arm drifting at its own pace. Hangs from the ceiling a block and a half above the host. */
    private static void mobile(Meshes.Pen p, double t) {
        p.at(0, 0, 0); p.box(-.35, 1.3, -.35, .35, 1.48, .35, 0xFF6E7488, null, GLOW); p.box(-.03, .6, -.03, .03, 1.3, .03, 0xFFC8CEDC, null, GLOW);
        double a = t * .0045, dip = .16 * Math.sin(t * .011);
        double[] l = arm(p, 0, .5, 0, a, 3.0, 3.8, dip); moon(p, l[3], l[4] - 1.35, l[5], 1.0, a * 2, 0xFF6FA8FF, 0xFFE6F0FF, l[4]);
        double b = -t * .0085 + .8, dip2 = .14 * Math.sin(t * .017 + 1); wire(p, l[0], l[1], l[2], .8); double[] m = arm(p, l[0], l[1] - .8, l[2], b, 1.35, 1.5, dip2);
        leaf(p, m[3], m[4], m[5], b * 1.4, 1.25, 0xFFFF5CC0, 0xFF7A2A78); wire(p, m[0], m[1], m[2], .9);
        double c = t * .013 + 2; double[] n = arm(p, m[0], m[1] - .9, m[2], c, .0, 0, 0); sun(p, n[0], n[1] - .15, n[2], t);
        // second branch from the heart of the first
        double d = t * .006 + 1.9; wire(p, 0, .5, 0, 1.6); double[] q = arm(p, 0, -1.1, 0, d, 2.4, 3.1, .12 * Math.sin(t * .014 + 2)); leaf(p, q[3], q[4], q[5], d * 1.7, 1.5, 0xFF55E0D0, 0xFF186078); wire(p, q[0], q[1], q[2], .7);
        double e = -t * .011; double[] r = arm(p, q[0], q[1] - .7, q[2], e, 1.2, 1.55, .15 * Math.sin(t * .02)); leaf(p, r[0], r[1], r[2], e * 1.5 + 1, .95, 0xFFFFC65A, 0xFFA8481A); moon(p, r[3], r[4] - .85, r[5], .5, e, 0xFFB79CFF, 0xFFFFFFFF, r[4]);
        double f = t * .009 + .4; wire(p, 0, -1.1, 0, 1.5); double[] s = arm(p, 0, -2.6, 0, f, 1.5, 1.8, .13 * Math.sin(t * .019 + 4)); leaf(p, s[0], s[1], s[2], f * 1.6, 1.1, 0xFF9A84FF, 0xFF3A2A9A); leaf(p, s[3], s[4], s[5], f * 1.3 + 2, .9, 0xFFFF7A9A, 0xFF8A2040);
        // light falls through into the pit
        for (int i = 0; i < 8; i++) { p.at(0, -11.4, 0).yaw(i * TAU / 8 + t * .002); p.quad(-.3, 0, .5, .6, 0, 0, 0, 5.2, 1.4, Meshes.alpha(i % 2 == 0 ? 0xFFB86A : 0x8F7BFF, .05 + .025 * Math.sin(t * .05 + i * 2)), null, HOLO); }
        for (int i = 0; i < 20; i++) { double k = (t * .004 * (1 + i % 3 * .3) + i * .381) % 1, w = i * 2.4, g = .3 + .9 * k; p.at(Math.sin(w + k * 2) * g, -11 + k * 6, Math.cos(w + k * 2) * g); p.cube(0, 0, 0, .035 * Math.sin(k * Math.PI) + .004, i % 2 == 0 ? 0xFFFFD08A : 0xFFFF9A5A, null, GLOW); }
    }
    private static void wire(Meshes.Pen p, double x, double y, double z, double h) { p.at(x, y, z); p.box(-.014, -h, -.014, .014, 0, .014, 0xFFC8CEDC, null, GLOW); }
    /** Bowed arm on a pivot; returns both ends as {x, y, z} pairs, first the far side. */
    private static double[] arm(Meshes.Pen p, double x, double y, double z, double turn, double back, double front, double dip) {
        double s = Math.sin(turn), c = Math.cos(turn); if (back + front > 0) { p.at(x, y, z); int n = 6; double len = back + front; for (int i = 0; i < n; i++) { double u = -back + len * i / n, w = -back + len * (i + 1) / n; bar(p, s * u, bow(u, back, front, dip), c * u, s * w, bow(w, back, front, dip), c * w, .1, 0xFFD8DEEA); } p.cube(0, .02, 0, .1, 0xFFFFD36B, null, GLOW); }
        return new double[]{x - s * back, y + bow(-back, back, front, dip), z - c * back, x + s * front, y + bow(front, back, front, dip), z + c * front};
    }
    private static double bow(double u, double back, double front, double dip) { double k = u / Math.max(.01, Math.max(back, front)); return dip * k - .32 * k * k; }
    /** Leaf of thin metal under its hook, wide in the middle, lit side and shadow side. */
    private static void leaf(Meshes.Pen p, double x, double y, double z, double turn, double size, int lit, int dark) {
        wire(p, x, y, z, .25); p.at(x, y - .25, z).yaw(turn).pitch(.35); double[] w = {.05, .42, .62, .6, .4, .06}; double h = size * 1.7 / 5;
        for (int i = 0; i < 5; i++) { double a = w[i] * size, b = w[i + 1] * size, top = -i * h, m = Math.min(a, b); int c = mix(lit, 0xFFFFFF, .22 - i * .05), d = mix(dark, lit, .3 - i * .05); for (int s = -1; s <= 1; s += 2) { p.quad(0, top, .02, s * a, 0, 0, s * (b - a), -h, 0, s > 0 ? c : mix(c, 0, .16), null, GLOW); p.quad(0, top, -.02, s * a, 0, 0, s * (b - a), -h, 0, s > 0 ? d : mix(d, 0, .16), null, GLOW); } }
    }
    private static void moon(Meshes.Pen p, double x, double y, double z, double r, double turn, int col, int cap, double hook) {
        wire(p, x, hook, z, hook - y - r * .95); p.at(x, y, z).yaw(turn).roll(.35); double[][] q = new double[9][]; for (int i = 0; i < 9; i++) { double a = -Math.PI / 2 + i * Math.PI / 8; q[i] = new double[]{Math.max(.01, Math.cos(a) * r), Math.sin(a) * r}; }
        lathe(p, q, 14, (nx, ny, nz, w) -> { double s = Math.sin(w * TAU * 2 + ny * 4) * .5 + .5; return mix(mix(col, 0x101430, .45 - .4 * ny), cap, s > .72 ? .55 : .08); }); band(p, r * 1.35, r * .16, .025, 0, 24, GOLD);
    }
    private static void sun(Meshes.Pen p, double x, double y, double z, double t) {
        double k = .5 + .5 * Math.sin(t * .04); p.at(x, y - .35, z).yaw(t * .02); p.cube(0, 0, 0, .27, mix(0xFFC84A, 0xFFF4C8, k), null, GLOW); p.yaw(.785).pitch(.785); p.cube(0, 0, 0, .27, mix(0xFFB03A, 0xFFE59A, k), null, GLOW);
        for (int i = 0; i < 8; i++) { p.at(x, y - .35, z).yaw(-t * .015).roll(i * TAU / 8); p.box(-.03, .5, -.03, .03, .72 + .08 * Math.sin(t * .05 + i * 2), .03, 0xFFFFD36B, null, GLOW); }
    }
}
