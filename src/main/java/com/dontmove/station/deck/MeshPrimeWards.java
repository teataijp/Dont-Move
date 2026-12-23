package com.dontmove.station.deck;

/** Moving set pieces of the third map's Medical, Life Support and Cafeteria. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshPrimeWards {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO, MINT = 0x63FFD1, TEAL = 0x2EF2E0, COPPER = 0xFFE08A52, BRASS = 0xFFE9BE62;
    private MeshPrimeWards() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return switch (kind) { case "heart" -> new double[]{6, 6, 6}; case "vortex" -> new double[]{5, 9, 8}; default -> new double[]{4, 7, 6}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "heart" -> heart(p, t); case "vortex" -> vortex(p, t); default -> brew(p, t); } }

    private static int mix(int a, int b, double k) { k = Math.max(0, Math.min(1, k)); int o = 0xFF; for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k); return o; }
    interface Skin { int at(double nx, double ny, double nz, double u, double w); }
    /** Patch of a surface given by three neighbouring points, wound so that its outside faces away from o; null keeps the given winding, a single number turns it. */
    private static void patch(Meshes.Pen p, double[] a, double[] b, double[] c, double[] o, Skin s, double u, double w, String tex, int mode) {
        double ux = b[0] - a[0], uy = b[1] - a[1], uz = b[2] - a[2], vx = c[0] - a[0], vy = c[1] - a[1], vz = c[2] - a[2];
        double nx = vy * uz - vz * uy, ny = vz * ux - vx * uz, nz = vx * uy - vy * ux, l = Math.sqrt(nx * nx + ny * ny + nz * nz); if (l < 1e-9) return; nx /= l; ny /= l; nz /= l;
        boolean flip = o == null ? false : o.length == 1 ? true : nx * (a[0] - o[0]) + ny * (a[1] - o[1]) + nz * (a[2] - o[2]) < 0; if (flip) { nx = -nx; ny = -ny; nz = -nz; } int col = s.at(nx, ny, nz, u, w);
        if (flip) p.quad(a[0], a[1], a[2], vx, vy, vz, ux, uy, uz, col, tex, mode); else p.quad(a[0], a[1], a[2], ux, uy, uz, vx, vy, vz, col, tex, mode);
    }
    /** Bent tube through points with radii: {x, y, z, r}. No side lies in the plane of a bend, where the parts would overlap. */
    private static void tube(Meshes.Pen p, double[][] q, int sides, Skin s, String tex, int mode) {
        double[][][] ring = new double[q.length][sides + 1][];
        for (int i = 0; i < q.length; i++) {
            double[] a = q[Math.max(0, i - 1)], b = q[Math.min(q.length - 1, i + 1)]; double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2], l = Math.sqrt(dx * dx + dy * dy + dz * dz); dx /= l; dy /= l; dz /= l;
            double hx = Math.abs(dz) > .9 ? 1 : 0, hz = 1 - hx, ux = dy * hz, uy = dz * hx - dx * hz, uz = -dy * hx, m = Math.sqrt(ux * ux + uy * uy + uz * uz); ux /= m; uy /= m; uz /= m; double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
            for (int k = 0; k <= sides; k++) { double g = (k + (sides % 4 == 2 ? .5 : 0)) * 2 * Math.PI / sides, c = Math.cos(g) * q[i][3], e = Math.sin(g) * q[i][3]; ring[i][k] = new double[]{q[i][0] + ux * c + vx * e, q[i][1] + uy * c + vy * e, q[i][2] + uz * c + vz * e}; }
        }
        for (int i = 0; i + 1 < q.length; i++) for (int k = 0; k < sides; k++) patch(p, ring[i][k], ring[i][k + 1], ring[i + 1][k], q[i], s, i / (double) q.length, k / (double) sides, tex, mode);
    }
    /** Turned body: rows of {radius, height}. */
    private static void lathe(Meshes.Pen p, double[][] q, int n, Skin s, String tex, int mode) {
        for (int i = 0; i + 1 < q.length; i++) for (int k = 0; k < n; k++) {
            double a = k * 2 * Math.PI / n, b = a + 2 * Math.PI / n; boolean low = q[i][0] >= q[i + 1][0]; double[] w = low ? q[i] : q[i + 1], o = low ? q[i + 1] : q[i];
            // the wider edge is drawn in full so that no gaps open between neighbours
            patch(p, new double[]{Math.sin(a) * w[0], w[1], Math.cos(a) * w[0]}, new double[]{Math.sin(b) * w[0], w[1], Math.cos(b) * w[0]}, new double[]{Math.sin(a) * o[0], o[1], Math.cos(a) * o[0]}, o[1] > w[1] ? new double[1] : null, s, i / (double) q.length, k / (double) n, tex, mode);
        }
    }

    /** Two beats and a rest, about once in two seconds. */
    private static double beat(double t) { double k = (t % 42 + 42) % 42; return Math.exp(-Math.pow((k - 6) / 2.6, 2)) + .6 * Math.exp(-Math.pow((k - 14) / 3.2, 2)); }

    /** A heart of glass and light over the court's pool, seven blocks tall, with its own pulse written round it. Centre half a block east of the host. */
    private static void heart(Meshes.Pen p, double t) {
        double b = beat(t), s = 1 + .055 * b, turn = .35 * Math.sin(t * .006); p.at(.5, -.2, 0).yaw(turn).roll(.16);
        double[] mid = {0, 0, 0}; int n = 28, m = 16;
        Skin flesh = (x, y, z, u, w) -> { double lit = .5 + .5 * (x * .35 + y * .7 + z * .55), rim = Math.pow(1 - Math.abs(z), 2); return mix(mix(0x5A0718, 0xFF3348, lit * .85 + .25 * b), 0xFF9AA6, rim * .25 + (lit > .93 ? .5 : 0)); };
        double[][][] g = new double[m + 1][n + 1][];
        for (int i = 0; i <= m; i++) for (int j = 0; j <= n; j++) {
            double h = i / (double) m, a = j * 2 * Math.PI / n, y = 1.9 - h * 4.9, r = 2.3 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(h - .34) / (h < .34 ? .34 : .66), h < .34 ? 2.4 : 1.75))); double x = Math.sin(a), z = Math.cos(a), groove = 1 - .1 * Math.exp(-Math.pow(Math.sin((a - .5 - h * .9) / 2 * 1) / .12, 2));
            g[i][j] = new double[]{(x * r * groove - .55 * h * h) * s, y * s, z * r * .82 * groove * s};
        }
        for (int i = 0; i < m; i++) for (int j = 0; j < n; j++) if (i > 0) patch(p, g[i][j], g[i][j + 1], g[i + 1][j], null, flesh, 0, 0, null, GLOW); else patch(p, g[1][j + 1], g[1][j], g[0][j], null, flesh, 0, 0, null, GLOW);
        // auricles and the great vessels
        Skin red = (x, y, z, u, w) -> mix(0x7A1024, 0xFF5668, .5 + .5 * (y * .6 + z * .6 + x * .2)), blue = (x, y, z, u, w) -> mix(0x1B3C8C, 0x6FB8FF, .5 + .5 * (y * .6 + z * .6 + x * .2));
        tube(p, new double[][]{{.2, 1.2, 0, .72}, {.15, 2.3, .05, .7}, {-.1, 3.1, 0, .62}, {-.75, 3.65, -.15, .58}, {-1.45, 3.45, -.4, .54}, {-1.8, 2.7, -.65, .5}, {-1.85, 1.4, -.9, .46}}, 10, red, null, GLOW);
        for (int i = 0; i < 3; i++) tube(p, new double[][]{{-.15 - i * .5, 3.4 + (i == 1 ? .15 : 0), -.1 * i, .24}, {-.05 - i * .55, 4.1, -.1 * i, .2}, {.1 - i * .62, 4.7, -.12 * i, .17}}, 6, red, null, GLOW);
        tube(p, new double[][]{{-.7, 1.1, .85, .62}, {-.45, 2.0, .9, .56}, {.35, 2.55, .55, .5}, {1.2, 2.7, .1, .42}, {1.95, 2.5, -.2, .34}}, 8, blue, null, GLOW); tube(p, new double[][]{{1.35, .9, -.2, .5}, {1.4, 2.4, -.25, .46}, {1.3, 4.3, -.3, .42}}, 8, blue, null, GLOW); tube(p, new double[][]{{1.4, .4, .55, .9}, {1.1, 1.35, .75, .62}, {.75, 1.6, 1.1, .28}}, 8, red, null, GLOW);
        // coronary arteries with sparks running down them
        for (int k = 0; k < 5; k++) for (int i = 2; i < 13; i++) {
            int j = Math.floorMod(2 + k * 5 + (int) Math.round(Math.sin(i * .6 + k) * 1.3 + i * .25), n), j2 = Math.floorMod(2 + k * 5 + (int) Math.round(Math.sin((i + 1) * .6 + k) * 1.3 + (i + 1) * .25), n); double[] a = g[i][j], c = g[i + 1][j2]; double run = (t * .5 + k * 3) % 22, near = Math.exp(-Math.pow((i - run) / 1.2, 2)), f = 1.025;
            p.quad(a[0] * f - .035, a[1], a[2] * f, c[0] * f - a[0] * f, c[1] - a[1], c[2] * f - a[2] * f, .07 + near * .05, 0, 0, mix(0xFFB38A, 0xFFFFFF, near), null, GLOW); p.quad(a[0] * f + .035, a[1], a[2] * f, c[0] * f - a[0] * f, c[1] - a[1], c[2] * f - a[2] * f, -.07 - near * .05, 0, 0, mix(0xFFB38A, 0xFFFFFF, near), null, GLOW);
        }
        // the trace: a ribbon of light all the way round
        int q = 96; double r = 4.7; p.at(.5, -.6, 0);
        for (int i = 0; i < q; i++) { double a0 = i * 2 * Math.PI / q, a1 = a0 + 2 * Math.PI / q, y0 = trace(i / 24.0), y1 = trace((i + 1) / 24.0), age = ((i / (double) q - t * .004) % 1 + 1) % 1; p.quad(Math.sin(a0) * r, y0 - .05, Math.cos(a0) * r, Math.sin(a1) * r - Math.sin(a0) * r, y1 - y0, Math.cos(a1) * r - Math.cos(a0) * r, 0, .1, 0, Meshes.alpha(MINT, .25 + .75 * Math.pow(age, 3)), null, HOLO); }
        p.at(.5, -3.2, 0).yaw(-t * .006); p.ring(3.1, .12, .08, 32, 0xFF63FFD1, null, GLOW, 4); p.at(.5, -3.2, 0).yaw(t * .01); p.ring(2.5, .06, .05, 32, Meshes.alpha(MINT, .7), null, HOLO, 3);
        // light from the plinth, and drops that rise with every beat
        for (int i = 0; i < 12; i++) { p.at(.5, -5.3, 0).yaw(i * Math.PI / 6 + t * .003); p.quad(-.18, 0, .55, .36, 0, 0, 0, 4.4, 1.5, Meshes.alpha(0xFF5A6E, .06 + .09 * b), null, HOLO); }
        for (int i = 0; i < 24; i++) { double k = (t * .007 + i * .381) % 1, a = i * 2.4; p.at(.5 + Math.sin(a) * (1.2 + i % 5 * .5), -5 + k * 5.5, Math.cos(a) * (1.2 + i % 5 * .5)); p.cube(0, 0, 0, .05 * Math.sin(k * Math.PI), 0xFFFF8C98, null, GLOW); }
    }
    private static double trace(double x) { double k = x - Math.floor(x); return k > .3 && k < .38 ? .18 * Math.sin((k - .3) / .08 * Math.PI) : k >= .42 && k < .46 ? -(k - .42) * 6 : k >= .46 && k < .51 ? -.24 + (k - .46) * 26 : k >= .51 && k < .57 ? 1.06 - (k - .51) * 26 : k >= .57 && k < .61 ? -.5 + (k - .57) * 12.5 : k > .7 && k < .84 ? .26 * Math.sin((k - .7) / .14 * Math.PI) : 0; }

    /** A standing whirl of water, fourteen blocks high, wound by jets at its foot. Centre half a block east of the host, 8 above the floor. */
    private static void vortex(Meshes.Pen p, double t) {
        double lo = -7, hi = 6.6; int rows = 18, n = 18;
        // body: a funnel that breathes, striped by its own spin
        for (int i = 0; i < rows; i++) for (int k = 0; k < n; k++) {
            double h0 = i / (double) rows, h1 = (i + 1) / (double) rows, a0 = k * 2 * Math.PI / n, a1 = a0 + 2 * Math.PI / n, r0 = wide(h0, t), r1 = wide(h1, t), x0 = drift(h0, t), x1 = drift(h1, t), z0 = drift(h0 + 1.7, t), z1 = drift(h1 + 1.7, t);
            double c = .5 + .5 * Math.sin(3 * (a0 + t * .06) + h0 * 13), e = .5 + .5 * Math.sin(5 * (a0 + t * .1) + h0 * 21);
            p.at(.5, 0, 0); p.quad(x0 + Math.sin(a0) * r0, lo + (hi - lo) * h0, z0 + Math.cos(a0) * r0, (Math.sin(a1) - Math.sin(a0)) * r0, 0, (Math.cos(a1) - Math.cos(a0)) * r0, x1 - x0 + Math.sin(a0) * (r1 - r0), (hi - lo) / rows, z1 - z0 + Math.cos(a0) * (r1 - r0), Meshes.alpha(mix(0x0C6E9C, 0xBFFFFA, c * c * .8 + e * .2) & 0xFFFFFF, .34 + .4 * c * e + .16 * c), null, HOLO);
        }
        // bright core and ropes of foam winding upwards
        for (int k = 0; k < 4; k++) { double y = lo + .2; p.at(.5 + drift(.5, t) * .6, 0, 0).yaw(k * Math.PI / 4 + t * .02); p.quad(-.22, y, 0, .44, 0, 0, 0, hi - y, 0, Meshes.alpha(0x9FFFF6, .34), null, HOLO); }
        for (int k = 0; k < 4; k++) for (int i = 0; i < 44; i++) {
            double h0 = i / 44.0, h1 = (i + 1) / 44.0, a0 = k * Math.PI / 2 - t * .075 - h0 * 9, a1 = k * Math.PI / 2 - t * .075 - h1 * 9, r0 = wide(h0, t) + .12, r1 = wide(h1, t) + .12, w = .1 + .16 * h0;
            p.at(.5, 0, 0); p.quad(drift(h0, t) + Math.sin(a0) * r0, lo + (hi - lo) * h0, drift(h0 + 1.7, t) + Math.cos(a0) * r0, drift(h1, t) - drift(h0, t) + Math.sin(a1) * r1 - Math.sin(a0) * r0, (hi - lo) / 44, drift(h1 + 1.7, t) - drift(h0 + 1.7, t) + Math.cos(a1) * r1 - Math.cos(a0) * r0, 0, w, 0, Meshes.alpha(k % 2 == 0 ? 0xE8FFFF : TEAL, .75), null, HOLO);
        }
        // spray, jets, and rings of light in the basin
        for (int i = 0; i < 46; i++) { double h = (t * .0035 * (1 + i % 4 * .3) + i * .271) % 1, a = i * 2.4 - t * (.05 + i % 3 * .012), r = wide(h, t) + .35 + i % 5 * .14; p.at(.5 + Math.sin(a) * r, lo + (hi - lo) * h, Math.cos(a) * r); p.cube(0, 0, 0, .035 + i % 3 * .02, i % 3 == 0 ? 0xFFFFFFFF : 0xFF9FFFF6, null, GLOW); }
        for (int i = 0; i < 3; i++) { double k = (t * .012 + i / 3.0) % 1; p.at(.5, -8.4, 0); p.ring(1.5 + k * 2.6, .1, .03, 16, Meshes.alpha(0xCFFFFF, .7 * (1 - k)), null, HOLO, 0); }
        for (int s = 0; s < 2; s++) { p.at(.5, s == 0 ? -7.2 : 6.7, 0).yaw(t * (s == 0 ? .02 : -.012)); p.ring(s == 0 ? 1.75 : 2.7, .3, .28, 16, -1, "titanium_panel", LIT, 0); p.ring(s == 0 ? 1.94 : 2.88, .06, .1, 16, 0xFF2EF2E0, null, GLOW, 4); }
        for (int i = 0; i < 4; i++) { p.at(.5, -7.3, 0).yaw(i * Math.PI / 2 + Math.PI / 4); p.box(-.16, -.1, 1.7, .16, .19, 4.0, -1, "alu", LIT); p.box(-.24, -.2, 1.46, .24, .34, 1.94, -1, "titanium", LIT); }
    }
    private static double wide(double h, double t) { return 1.0 + 1.5 * Math.pow(h, 1.6) + .5 * Math.pow(1 - h, 9) + .1 * Math.sin(h * 11 - t * .09); }
    private static double drift(double h, double t) { return .22 * Math.sin(h * 4.2 - t * .031) * (1 - Math.abs(2 * Math.min(1, h % 1.7) - 1) * .6); }

    /** The brewmaster's tower: copper still, two glass percolators, gears and a whistle. Stands on the bottle core of the bar, 3 below the host. */
    private static void brew(Meshes.Pen q0, double t) {
        double base = -3.5, big = 1.22, up = 1.1; Meshes.Pen p = new Meshes.Pen((px, py, pz, ux, uy, uz, vx, vy, vz, c, tex, mode) -> q0.out.quad(px * big, base + (py - base) * up, pz * big, ux * big, uy * up, uz * big, vx * big, vy * up, vz * big, c, tex, mode), q0.q); Skin cu = (x, y, z, u, w) -> mix(0x7A2E10, 0xFF9A58, .5 + .4 * y + .25 * Math.abs(x) + (Math.abs(x + z * .3) > .93 ? .25 : 0)), br = (x, y, z, u, w) -> mix(0x9A6A20, 0xFFE59A, .5 + .45 * y);
        p.at(0, base, -1); p.box(-2.45, 0, -.6, 2.5, .16, .6, BRASS, "alu", LIT);
        // the still
        lathe(p, new double[][]{{.7, .15}, {1.15, .3}, {1.5, .8}, {1.55, 1.5}, {1.35, 2.2}, {.95, 2.8}, {.55, 3.3}, {.42, 4.0}, {.62, 4.5}, {.7, 4.9}, {.5, 5.3}, {.26, 5.6}, {.2, 6.6}}, 16, cu, "alu", LIT);
        for (double[] r : new double[][]{{1.6, .85, .1}, {1.4, 2.2, .09}, {.5, 3.35, .09}, {.74, 4.75, .08}}) { p.at(0, base + r[1], -1); p.ring(r[0], r[2], r[2] * 1.6, 12, BRASS, "alu", LIT, 0); }
        // porthole with the brew turning over
        p.at(0, base + 1.35, .5).pitch(Math.PI / 2 - .06); p.ring(.52, .14, .16, 14, BRASS, "alu", LIT, 0); p.at(0, base + 1.35, .5); p.box(-.44, -.44, -.05, .44, .44, .0, 0xFF3A1C0C, null, GLOW); for (int i = 0; i < 9; i++) { double a = t * .06 + i * .7, r = .1 + i % 4 * .09; p.cube(Math.cos(a) * r, Math.sin(a) * r, .02 + i % 3 * .02, .045, i % 3 == 0 ? 0xFFFFD9A0 : 0xFFC9742C, null, GLOW); }
        // percolators: coffee climbs the glass and drops again
        for (int s = -1; s <= 1; s += 2) {
            double x = s * 2.15, rise = .5 + .5 * Math.sin(t * .025 + s), h = .7 + 1.6 * rise; p.at(x, base, -1);
            lathe(p, new double[][]{{.3, .16}, {.5, .3}, {.55, .5}}, 12, br, "alu", LIT); lathe(p, new double[][]{{.5, .5}, {.5, 3.3}}, 12, (a, b, c, u, w) -> Meshes.alpha(0xFFD9A8, .26), null, HOLO); for (int i = 0; i < 4; i++) { double c = (i & 1) * .72 - .36, e = (i >> 1) * .72 - .36; p.box(c - .04, .45, e - .04, c + .04, 3.35, e + .04, BRASS, "alu", LIT); } p.box(-.33, .5, -.33, .33, .5 + h, .33, 0xFF6B3413, null, GLOW); p.box(-.35, .5 + h, -.35, .35, .58 + h, .35, 0xFFFFDCA6, null, GLOW);
            for (int i = 0; i < 7; i++) { double k = (t * .02 + i * .37) % 1; p.at(x + .3 * Math.sin(i * 2.4), base + .6 + k * (h - .2), -.62); p.cube(0, 0, 0, .045, 0xFFFFC982, null, GLOW); }
            p.at(x, base, -1); lathe(p, new double[][]{{.56, 3.3}, {.5, 3.6}, {.2, 3.95}, {.12, 4.3}}, 12, cu, "alu", LIT);
            p.at(0, base, -1); tube(p, new double[][]{{s * 2.15, 4.2, 0, .1}, {s * 2.1, 4.9, 0, .1}, {s * 1.7, 5.3, 0, .1}, {s * 1.0, 5.1, 0, .1}, {s * .5, 4.8, 0, .1}}, 6, br, "alu", LIT);
            // taps over the counter
            tube(p, new double[][]{{s * .9, .5, .9, .07}, {s * .9, .45, 1.7, .07}, {s * .9, .1, 2.1, .07}, {s * .9, -.7, 2.15, .06}}, 6, br, "alu", LIT); p.at(s * .9, base - .7, 1.15); if (Math.sin(t * .03 + s * 1.5) > .2) p.box(-.02, -1.35, -.02, .02, 0, .02, 0xFFB8682A, null, GLOW);
        }
        // spiral condenser around the neck
        double[][] coil = new double[26][]; for (int i = 0; i < 26; i++) coil[i] = new double[]{Math.sin(i * .7) * (.95 - i * .008), 2.75 + i * .07, Math.cos(i * .7) * (.95 - i * .008), .06}; p.at(0, base, -1); tube(p, coil, 4, br, "alu", LIT);
        // gear train on the front, a pressure gauge, a governor on top
        gear(p, -.95, base + 3.6, .15, .62, 12, t * .03); gear(p, .1, base + 3.85, .195, .44, 9, -t * .04 + .2); gear(p, .92, base + 3.5, .15, .5, 10, t * .036);
        p.at(0, base + 6.7, -1).yaw(t * .09); double fly = .55 + .1 * Math.sin(t * .02); p.box(-.05, -.1, -.05, .05, .5, .05, BRASS, "alu", LIT); for (int s = -1; s <= 1; s += 2) { p.box(Math.min(0, s * fly), .2, -.03, Math.max(0, s * fly), .26, .03, BRASS, "alu", LIT); p.cube(s * fly, .12, 0, .13, COPPER, "alu", LIT); }
        // steam from the whistle and the taps
        for (int i = 0; i < 16; i++) { double k = (t * .012 + i / 16.0) % 1, r = .1 + k * .35; p.at(1.3 * Math.sin(i * 2.4 + k * 3) * k, base + 7.1 + k * .8, -1 + 1.3 * Math.cos(i * 2.4 + k * 2) * k).yaw(i + t * .01).pitch(i * .7); p.quad(-r, -r, 0, 2 * r, 0, 0, 0, 2 * r, 0, Meshes.alpha(0xFFE9D0, .13 * (1 - k)), null, HOLO); }
    }
    private static void gear(Meshes.Pen p, double x, double y, double z, double r, int teeth, double a) {
        p.at(x, y, z).pitch(Math.PI / 2).yaw(a); p.ring(r * .8, r * .3, .12, 8, BRASS, "alu", LIT, 0); for (int i = 0; i < teeth; i++) { p.at(x, y, z).roll(a + i * 2 * Math.PI / teeth); p.box(-.055, r * .9, -.075, .055, r * 1.12, .075, BRASS, "alu", LIT); }
        for (int i = 0; i < 3; i++) { p.at(x, y, z).roll(a + i * Math.PI / 3); double h = .032 - .011 * i; p.box(-.05, -r * .72, -h, .05, r * .72, h, COPPER, "alu", LIT); }
        p.at(x, y, z).roll(a); p.box(-.1, -.1, -.055, .1, .1, .055, COPPER, "alu", LIT);
    }
}
