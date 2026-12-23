package com.dontmove.station.deck;

/** Moving set pieces of the fourth map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaHull {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    private MeshNovaHull() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("comet") ? new double[]{27, 1, 14} : new double[]{12, 1, 22}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("comet")) comet(p, t); else halo(p, t); }

    /** Ring of n straight pieces that only touch at their inner corners, so no two faces share a place. From i0 to i1. */
    private static void arc(Meshes.Pen p, double r, double w, double h, int n, int i0, int i1, int c, String tex, int mode, double fill) {
        double a = p.m00, b = p.m01, d = p.m02, e = p.m10, f = p.m11, g = p.m12, x = p.m20, y = p.m21, z = p.m22, l = (r - w / 2) * Math.tan(Math.PI / n) * fill;
        for (int i = i0; i < i1; i++) { p.yaw(i * 2 * Math.PI / n); p.box(-l, -h / 2, r - w / 2, l, h / 2, r + w / 2, c, tex, mode); p.m00 = a; p.m01 = b; p.m02 = d; p.m10 = e; p.m11 = f; p.m12 = g; p.m20 = x; p.m21 = y; p.m22 = z; }
    }

    /** The new star above the tower: a burning core in three broken haloes, none of them concentric in time. */
    private static void halo(Meshes.Pen p, double t) {
        double cy = 11; p.at(0, 0, 0); p.box(-.7, .5, -.7, .7, 1, .7, -1, "titanium_panel", LIT); p.box(-.28, 1, -.28, .28, 3.2, .28, -1, "alu", LIT);
        for (int i = 0; i < 3; i++) { p.at(0, cy, 0).yaw(t * .013 * (i - 1.3) + i).pitch(i * .785 + t * .007).roll(i * .5); p.cube(0, 0, 0, 1.5 - i * .14, i == 0 ? 0xFFFFF4D8 : i == 1 ? 0xFFFFDFA0 : 0xFFFFC86A, null, GLOW); }
        double[] R = {9.4, 7.5, 5.7}; int[] col = {0xFFFFC95A, 0xFF35E6FF, 0xFFFF9A5A}; int[] n = {40, 32, 26}, cut = {33, 23, 21};
        for (int k = 0; k < 3; k++) {
            p.at(0, cy, 0).yaw(.6 + k * 1.9 + .1 * Math.sin(t * .006 + k)).pitch(.42 + k * .33 + .06 * Math.sin(t * .009 + k * 2)).yaw(t * (k == 1 ? -.009 : .006 + k * .002));
            arc(p, R[k], .7 - k * .1, .34, n[k], 0, cut[k], -1, k == 1 ? "titanium_panel" : "ivory", LIT, 1); arc(p, R[k], .24, .44, n[k], 0, cut[k], col[k], null, GLOW, .8);
            for (int i = 0; i < 2; i++) { p.yaw(i == 0 ? 0 : (cut[k] - 1) * 2 * Math.PI / n[k]); p.cube(0, 0, R[k], .52, col[k], null, GLOW); }
        }
        for (int i = 0; i < 16; i++) { double l = i % 2 == 0 ? 3.6 : 2.2 + .5 * Math.sin(t * .05 + i); p.at(0, cy, 0).yaw(i * Math.PI / 8 - t * .003).pitch(.7 * Math.sin(i * 2.1)); p.quad(-.22, 0, 1.7, .44, 0, 0, 0, 0, l, Meshes.alpha(0xFFD98A, .3), null, HOLO); }
        for (int i = 0; i < 4; i++) { p.at(0, cy, 0).yaw(i * Math.PI / 4 + .2); p.quad(-.4, -7.6, .01 * i, .8, 0, 0, 0, 5.8, 0, Meshes.alpha(0xFFE3A0, .12 + .03 * Math.sin(t * .05 + i)), null, HOLO); }
    }

    /** Ice and iron on a leash. Its tail streams out behind it, dust to one side and ions straight. Modelled with the tail towards south. */
    private static void comet(Meshes.Pen p, double t) {
        double cy = 7.4 + .25 * Math.sin(t * .017); int ice = 0xFFBFE9FF;
        p.at(0, 0, 0); p.box(-.8, .5, -.8, .8, .9, .8, -1, "titanium_panel", LIT);
        for (int i = 0; i < 3; i++) { double y = 1.5 + i * .8, f = .5 + .5 * Math.sin(t * .08 - i * 1.3); p.at(0, y, 0).yaw(t * .01 * (i % 2 == 0 ? 1 : -1)); arc(p, 1.5 - i * .3, .18, .14, 14, 0, 14, Meshes.alpha(0x5CF2FF, .35 + .5 * f), null, HOLO, .86); }
        double[][] rock = {{0, 0, 0, 1.9, .2, .5}, {.7, .5, -.5, 1.45, .9, .1}, {-.8, -.3, .4, 1.4, .4, 1.1}, {.2, -.8, -.7, 1.2, 1.3, .7}, {-.4, .9, .6, 1.15, .7, 1.4}, {.9, -.4, .8, 1.05, 1.7, .3}};
        for (int i = 0; i < 6; i++) { double[] o = rock[i]; p.at(0, cy, 0).yaw(t * .006).pitch(.3); double x = o[0], y = o[1], z = o[2], X = p.m00 * x + p.m01 * y + p.m02 * z, Y = p.m10 * x + p.m11 * y + p.m12 * z, Z = p.m20 * x + p.m21 * y + p.m22 * z; p.tx = X; p.ty = cy + Y; p.tz = Z; p.yaw(o[4]).pitch(o[5]).roll(o[4] * .7); p.cube(0, 0, 0, o[3], i % 2 == 0 ? ice : 0xFF8FB4D0, i % 3 == 0 ? "ivory" : "hull", LIT); if (i > 2) p.cube(0, o[3] * .62, 0, o[3] * .5, 0xFF9AF6FF, null, GLOW); }
        // three hoops keep it in place
        for (int i = 0; i < 2; i++) { p.at(0, cy, 0).yaw(i * 1.4 + .3).pitch(1.15 + i * .5 + .1 * Math.sin(t * .01 + i)).yaw(t * .008 * (1 - 2 * i)); arc(p, 4.7 + i * .8, .4, .26, 26, 0, 26, -1, "titanium_panel", LIT, 1); arc(p, 4.7 + i * .8, .14, .36, 26, 0, 26, i == 0 ? 0xFF35E6FF : 0xFFFFC95A, null, GLOW, i == 0 ? .8 : .4); }
        // tail: crossed ribbons, widening and fading
        int n = 18; for (int r = 0; r < 7; r++) { boolean dust = r > 3; double a = r * .785; p.at(0, cy, 0); double L = dust ? 17 : 25;
            for (int j = 0; j < n; j++) { double u = (double) j / n, v = (double) (j + 1) / n, w0 = width(u, dust), w1 = width(v, dust), x0 = bend(u, t, r, dust), x1 = bend(v, t, r, dust), y0 = lift(u, t, r, dust), y1 = lift(v, t, r, dust), c = Math.cos(a), s = Math.sin(a); double pulse = .75 + .25 * Math.sin(t * .09 - u * 14 + r);
                p.quad(x0 - c * w0, y0 - s * w0, 1.2 + u * L, 2 * c * w0, 2 * s * w0, 0, x1 - x0 - c * (w1 - w0), y1 - y0 - s * (w1 - w0), L / n, Meshes.alpha(dust ? 0xFFC98A : 0x6FD8FF, (dust ? .2 : .26) * Math.pow(1 - u, 1.4) * pulse), null, HOLO); } }
        for (int i = 0; i < 44; i++) { double u = (t * (.004 + (i % 5) * .0007) + i * .618) % 1, a = i * 2.4, q = .8 + 2.4 * u; boolean dust = i % 3 == 0; p.at(Math.cos(a) * q + bend(u, t, 0, dust), cy + Math.sin(a) * q + lift(u, t, 0, dust), 2 + u * 22).yaw(t * .05 + i).pitch(i); p.cube(0, 0, 0, .17 * (1 - u) + .03, dust ? 0xFFFFD9A0 : 0xFFC8F4FF, null, GLOW); }
    }
    private static double width(double u, boolean dust) { return (dust ? 1.3 : 1.6) + (dust ? 3 : 1.5) * u; }
    private static double bend(double u, double t, int r, boolean dust) { return (dust ? -4.2 * u * u : 0) + .5 * u * Math.sin(t * .03 - u * 5 + r * .6); }
    private static double lift(double u, double t, int r, boolean dust) { return (dust ? 1.4 : 3.2) * u * u + .4 * u * Math.sin(t * .026 - u * 4 + r); }
}
