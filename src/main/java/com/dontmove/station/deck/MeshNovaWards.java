package com.dontmove.station.deck;

/** Moving set pieces of the fourth map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaWards {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO, MINT = 0x63FFD1, BONE = 0xFFF1EADB;
    private MeshNovaWards() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("prism") ? new double[]{9, 5, 5} : new double[]{4, 8, 5}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("prism")) prism(p, t); else ribcage(p, t); }

    /** Square bar from a to b without end caps. */
    private static void strut(Meshes.Pen p, double[] a, double[] b, double w, int c, String tex, int mode) { strut(p, a[0], a[1], a[2], b[0], b[1], b[2], w, c, tex, mode); }
    private static void strut(Meshes.Pen p, double ax, double ay, double az, double bx, double by, double bz, double w, int c, String tex, int mode) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, h = Math.hypot(dx, dz), l = Math.sqrt(h * h + dy * dy);
        p.at(ax, ay, az).yaw(Math.atan2(dx, dz)).pitch(-Math.atan2(dy, h));
        p.quad(-w, w, 0, 0, 0, l, 0, -2 * w, 0, c, tex, mode); p.quad(w, w, l, 0, 0, -l, 0, -2 * w, 0, c, tex, mode); p.quad(-w, w, 0, 2 * w, 0, 0, 0, 0, l, c, tex, mode); p.quad(-w, -w, l, 2 * w, 0, 0, 0, 0, -l, c, tex, mode);
    }
    private static double[] turn(double a, double x, double y, double z) { double c = Math.cos(a), s = Math.sin(a); return new double[]{x * c + z * s, y, z * c - x * s}; }

    /**
     * The anatomy of a breath: a giant's ribcage in polished bone on a steel yoke, lungs drawn as glowing slices, a heart that skips
     * every so often. Origin 8.5 above the floor; the yoke's rod runs up into the lantern of the skylight.
     */
    private static void ribcage(Meshes.Pen p, double t) {
        double air = .5 + .5 * Math.sin(t * .045), yaw = .55 * Math.sin(t * .006), wide = 1 + .075 * air; double[] W = {1.05, 1.5, 1.88, 2.14, 2.3, 2.36, 2.3, 2.12, 1.82};
        // yoke
        p.at(0, 0, 0).yaw(yaw); p.box(-.07, 3.2, -.07, .07, 5.4, .07, -1, "alu", LIT); p.box(-.12, 3.02, -1.5, .12, 3.2, 1.2, -1, "titanium_panel", LIT); p.box(-.05, 2.2, -1.42, .05, 3.02, -1.32, -1, "alu", LIT); p.box(-.05, 1.3, 1.02, .05, 3.02, 1.1, -1, "alu", LIT); p.box(-.2, 3.24, -.2, .2, 3.4, .2, 0xFF000000 | MINT, null, GLOW);
        // spine with a gentle curve, one lit disc between every two bones
        for (int i = 0; i < 12; i++) {
            double y = 2.25 - i * .5, z = -1.38 - .16 * Math.sin(i * .42); double[] c = turn(yaw, 0, y, z); double s = .19 + i * .007;
            p.at(c[0], c[1], c[2]).yaw(yaw).pitch(.07 * Math.cos(i * .42)); p.box(-s, -.18, -s, s, .18, s, BONE, "ivory", LIT); p.box(-.055, -.2, -s - .34, .055, .06, -s, BONE, "ivory", LIT); p.box(-s - .16, -.05, -.07, s + .16, .06, .05, BONE, "ivory", LIT);
            p.box(-s * .8, -.31, -s * .8, s * .8, -.19, s * .8, 0xFF000000 | MINT, null, GLOW);
        }
        // breastbone
        double front = 1.42 + .14 * air; p.at(0, 0, 0).yaw(yaw); p.box(-.24, .75, front - .1, .24, 1.35, front + .1, BONE, "ivory", LIT); p.box(-.17, -.75, front - .09, .17, .72, front + .08, BONE, "ivory", LIT); p.box(-.09, -1.15, front - .06, .09, -.78, front + .05, BONE, "ivory", LIT);
        // ribs: seven true pairs run to the breastbone, two float
        for (int i = 0; i < 9; i++) for (int s = -1; s <= 1; s += 2) {
            double top = 2.1 - i * .47, drop = 1.0 + i * .075, end = i < 7 ? 2.72 : i == 7 ? 2.2 : 1.85, w = W[i] * wide, d = 1.36 + .1 * air * i / 8; int n = i < 7 ? 7 : 5; double[] a = null;
            for (int k = 0; k <= n; k++) { double q = .1 + (end - .1) * k / n; double[] b = turn(yaw, s * w * Math.sin(q), top - drop * Math.pow(q / Math.PI, 1.4), -d * Math.cos(q)); if (a != null) strut(p, a, b, .108 - .03 * k / n, BONE, "ivory", LIT); a = b; }
            if (i < 7) strut(p, a, turn(yaw, s * .2, Math.max(-.62, 1.2 - i * .28), front), .045, Meshes.alpha(MINT, .8), null, HOLO);
        }
        // lungs, slice by slice, filling from below
        for (int s = -1; s <= 1; s += 2) for (int k = 0; k < 9; k++) {
            double u = (k + .5) / 9, y = -1.35 + u * 2.9, r = (.42 + .5 * Math.sin(Math.PI * Math.min(1, .28 + u * .8))) * (.86 + .14 * air), fill = Math.max(0, Math.min(1, air * 1.5 - u * .5 + .15));
            p.at(0, 0, 0).yaw(yaw); double x = s * (.98 - .28 * u); p.box(x - r * .74, y, -.72 * r - .1, x + r * .74, y + .035, .95 * r - .1, Meshes.alpha(k % 3 == 0 ? 0x63FFD1 : 0x1F9C80, .05 + .11 * fill), null, HOLO);
        }
        // the heart; one beat in eleven comes late
        double beat = t / 17, m = Math.floor(beat), f = beat - m, late = Math.floorMod((long) m, 11) == 7 ? .3 : 0, thump = f > late ? Math.exp(-(f - late) * 7) : 0, h = .3 + .09 * thump; double[] c = turn(yaw, .2, -.12, .42);
        p.at(c[0], c[1], c[2]).yaw(yaw).roll(.5).pitch(.3); p.cube(0, 0, 0, h, 0xFFFF4B62, null, GLOW); p.at(c[0], c[1] + .26, c[2]).yaw(yaw + .6).roll(.2); p.cube(-.12, .05, 0, h * .68, 0xFFE8304E, null, GLOW); p.at(c[0], c[1], c[2]).yaw(yaw).pitch(.2); p.cube(0, 0, 0, h * 1.7, Meshes.alpha(0xFF4B62, .12 + .3 * thump), null, HOLO);
        strut(p, c, turn(yaw, .1, 1.5, -.2), .07, 0xFFFF4B62, null, GLOW); strut(p, turn(yaw, .1, 1.5, -.2), turn(yaw, 0, 2.6, -.5), .055, 0xFFB01E2E, null, GLOW); strut(p, turn(yaw, .12, .9, .05), turn(yaw, -.1, -3.1, -1.0), .045, 0xFFB01E2E, null, GLOW);
        for (int i = 0; i < 6; i++) { double k = (t * .02 + i / 6.0) % 1; double[] b = turn(yaw, .1 - .2 * k, 1.1 - 4.2 * k, .05 - 1.05 * k); p.at(b[0], b[1], b[2]).yaw(k * 5); p.cube(0, 0, 0, .075, 0xFFFFC2CB, null, GLOW); }
        // reading ring and the light that carries it all
        double scan = -2.3 + 4.4 * (.5 + .5 * Math.sin(t * .017)); p.at(0, scan, 0).yaw(-t * .01); p.ring(2.95, .07, .05, 24, Meshes.alpha(MINT, .85), null, HOLO, 4);
        for (int i = 0; i < 10; i++) { p.at(0, -7.35, 0).yaw(i * Math.PI / 5 - t * .004); p.quad(-.3, 0, .9, .6, 0, 0, 0, 3.6, .75, Meshes.alpha(MINT, .1 + .05 * Math.sin(t * .07 + i * 2.1)), null, HOLO); }
    }

    /** Where the colours land: columns of the spectrum organ relative to the crystal, red first, and how high each ray strikes. */
    static final int[][] FIN = {{7, 1}, {7, 3}, {6, 4}, {5, 5}, {4, 6}, {3, 7}, {1, 8}};
    private static final double[] RISE = {1.3, .35, .85, -.15, .6, -.4, .15};
    private static final int[] HUE = {0xFF3D4A, 0xFF9A3C, 0xFFE05A, 0x6CFF7A, 0x4FEBFF, 0x4A7DFF, 0xB05CFF};
    /** A white beam enters a turning crystal and leaves as seven colours, each finding its own column. Origin 6.5 above the floor. */
    private static void prism(Meshes.Pen p, double t) {
        double turn = t * .008, r = 1.05, hi = 1.55 + .06 * Math.sin(t * .02), tip = hi + 1.05; double[][] c = new double[3][];
        for (int i = 0; i < 3; i++) c[i] = turn(turn + i * 2 * Math.PI / 3, 0, 0, r);
        for (int i = 0; i < 3; i++) {
            double[] a = c[i], b = c[(i + 1) % 3]; p.at(0, 0, 0); p.quad(a[0], hi, a[2], b[0] - a[0], 0, b[2] - a[2], 0, -2 * hi, 0, Meshes.alpha(0x9FB8FF, .13), null, HOLO);
            for (int s = 0; s < 4; s++) { double k = ((t * .004 + i * .33 + s * .25) % 1) * 1.7 - .85; p.quad(a[0] * .97 + (b[0] - a[0]) * .08, k * hi, a[2] * .97 + (b[2] - a[2]) * .08, (b[0] - a[0]) * .84, .3, (b[2] - a[2]) * .84, 0, -.06, 0, Meshes.alpha(HUE[(i * 2 + s) % 7], .35), null, HOLO); }
            strut(p, a[0], -hi, a[2], a[0], hi, a[2], .055, 0xFFF4F0FF, null, GLOW); strut(p, a[0], hi, a[2], b[0], hi, b[2], .04, 0xFFE6D8FF, null, GLOW); strut(p, a[0], -hi, a[2], b[0], -hi, b[2], .04, 0xFFE6D8FF, null, GLOW);
            strut(p, a[0], hi, a[2], 0, tip, 0, .04, 0xFFE6D8FF, null, GLOW); strut(p, a[0], -hi, a[2], 0, -tip, 0, .04, 0xFFE6D8FF, null, GLOW);
        }
        p.at(0, 0, 0).yaw(-turn * 2.3); p.cube(0, .9 * Math.sin(t * .02), 0, .13, 0xFFFFFFFF, null, GLOW); p.yaw(.785).roll(.785); p.cube(0, 0, 0, .34, 0x50E6D8FF, null, HOLO);
        // gimbal
        p.at(0, 0, 0).yaw(t * .005).roll(.42); p.ring(2.55, .16, .12, 24, 0xFFC9CEDC, null, LIT, 0); p.yaw(.13); p.ring(2.55, .06, .17, 24, 0xFFB05CFF, null, GLOW, 2); p.at(0, 0, 0).yaw(-t * .007 + 1).roll(-.75); p.ring(2.15, .1, .1, 20, 0xFF3B4152, null, LIT, 0);
        for (int i = 0; i < 9; i++) { double a = i * .698 + t * .005 * (1 + i % 3 * .4), q = 1.75 + .25 * Math.sin(i * 2.3); p.at(Math.sin(a) * q, 1.5 * Math.sin(t * .011 + i * 1.9), Math.cos(a) * q).yaw(t * .03 + i).pitch(.7); p.cube(0, 0, 0, .045 + i % 3 * .025, 0xFF000000 | HUE[i % 7], null, GLOW); }
        // white in, from the collimator over the wet laboratory
        strut(p, -8.45, .02, -2, -.45, 0, -.1, .06, 0xFFFFFFFF, null, GLOW); strut(p, -8.45, .02, -2, -.45, 0, -.1, .17 + .02 * Math.sin(t * .4), 0x40D8CCFF, null, HOLO);
        // seven out
        for (int i = 0; i < 7; i++) {
            double x = FIN[i][0], z = FIN[i][1], l = Math.hypot(x, z), k = (l - .74) / l, y = RISE[i] + .12 * Math.sin(t * .015 + i), glow = .7 + .3 * Math.sin(t * .05 - i * .8); double ex = x * k, ez = z * k, s = 1.0 / l;
            strut(p, x * s, y * s, z * s, ex, y * k, ez, .045, 0xFF000000 | HUE[i], null, GLOW); strut(p, x * s, y * s, z * s, ex, y * k, ez, .15, Meshes.alpha(HUE[i], .22 * glow), null, HOLO);
            for (int b = 0; b < 2; b++) { double q = (t * .012 + i * .37 + b * .5) % 1, u = s + (k - s) * q; p.at(x * u, y * u, z * u).yaw(q * 9).pitch(.6); p.cube(0, 0, 0, .1, 0xFFFFFFFF, null, GLOW); }
            p.at(ex, y * k, ez).yaw(Math.atan2(x, z)); p.box(-.34, -.34, -.02, .34, .34, .02, Meshes.alpha(HUE[i], .6 * glow), null, HOLO);
        }
    }
}
