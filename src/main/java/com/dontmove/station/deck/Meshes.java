package com.dontmove.station.deck;

import com.dontmove.core.Room;

import java.util.List;

/**
 * Moving scenery as plain quads, relative to the centre of the host block. The block entity renderers and the offline
 * previewer both draw from here. Models are authored facing south and turned by the block's facing.
 */
public final class Meshes {
    /** LIT uses world light, GLOW is full bright, HOLO is additive. */
    public static final int LIT = 0, GLOW = 1, HOLO = 2;
    public interface Sink { void quad(double px, double py, double pz, double ux, double uy, double uz, double vx, double vy, double vz, int argb, String tex, int mode); }

    private static final List<String> KINDS = List.of("planet", "orrery", "dish", "wave", "samples", "scanner", "turbine", "rings", "crusher", "fire", "aquarium", "disco",
            "kinetic", "neon", "helm", "mast", "jelly", "mill", "sorter", "claw", "surgeon", "cryo", "pistons", "gears", "rods",
            // the third map
            "titan", "pendulum", "constellation", "fountain", "airship", "ribbon", "astrolabe", "aurora", "carousel", "bloom", "sortwheel", "grinder", "flywheel", "plasma", "helix", "heart", "vortex", "brew", "beacon", "sails",
            // the fourth map
            "heliostat", "tides", "kite", "clockwork", "samovar", "mobile", "sextant", "choir", "lanterns", "cascade", "carousel_crates", "shredder", "dynamo", "tokamak", "prism", "ribcage", "comet", "halo");
    private Meshes() {}
    public static int index(String kind) { int i = KINDS.indexOf(kind); if (i < 0) throw new IllegalArgumentException(kind); return i; }
    public static String kind(int i) { return KINDS.get(Math.floorMod(i, KINDS.size())); }
    public static int count() { return KINDS.size(); }
    /** Hazard whose cycle drives this machine, or null. */
    public static String hazard(String kind) { return switch (kind) { case "crusher" -> "waste/crusher"; case "fire" -> "waste/incinerator"; default -> null; }; }
    /** Half extents of what a machine draws: x/z, down, up. */
    public static double[] bounds(String kind) {
        return switch (kind) { case "planet" -> new double[]{8, 8, 7}; case "orrery" -> new double[]{4, 4, 3}; case "rings", "disco" -> new double[]{8, 7, 6}; case "aquarium" -> new double[]{6, 6, 1};
            case "kinetic", "neon" -> MeshConcourse.bounds(kind); case "helm", "mast", "jelly" -> MeshBow.bounds(kind); case "mill", "sorter", "claw" -> MeshWest.bounds(kind); case "surgeon", "cryo", "pistons" -> MeshWards.bounds(kind); case "gears", "rods" -> MeshWorks.bounds(kind);
            case "titan", "pendulum", "constellation" -> MeshPrimeHall.bounds(kind); case "fountain", "airship", "ribbon" -> MeshPrimeWays.bounds(kind); case "astrolabe", "aurora", "carousel" -> MeshPrimeBow.bounds(kind); case "bloom", "sortwheel", "grinder" -> MeshPrimeWest.bounds(kind); case "flywheel", "plasma", "helix" -> MeshPrimeEast.bounds(kind); case "heart", "vortex", "brew" -> MeshPrimeWards.bounds(kind); case "beacon", "sails" -> MeshPrimeHull.bounds(kind);
            case "heliostat", "tides" -> MeshNovaHall.bounds(kind);
            case "kite", "clockwork" -> MeshNovaBend.bounds(kind);
            case "samovar", "mobile" -> MeshNovaFan.bounds(kind);
            case "sextant", "choir" -> MeshNovaBow.bounds(kind);
            case "lanterns", "cascade" -> MeshNovaGreen.bounds(kind);
            case "carousel_crates", "shredder" -> MeshNovaYard.bounds(kind);
            case "dynamo", "tokamak" -> MeshNovaWorks.bounds(kind);
            case "prism", "ribcage" -> MeshNovaWards.bounds(kind);
            case "comet", "halo" -> MeshNovaHull.bounds(kind); default -> new double[]{5, 7, 5}; };
    }

    /** Applies the facing, then a free local transform, before handing quads on. */
    static final class Pen {
        final Sink out; final int q; double m00 = 1, m01, m02, m10, m11 = 1, m12, m20, m21, m22 = 1, tx, ty, tz;
        Pen(Sink out, int q) { this.out = out; this.q = q; }
        Pen at(double x, double y, double z) { m00 = m11 = m22 = 1; m01 = m02 = m10 = m12 = m20 = m21 = 0; tx = x; ty = y; tz = z; return this; }
        /** Post-rotates the local axes. */
        Pen yaw(double a) { double c = Math.cos(a), s = Math.sin(a); return mul(c, 0, s, 0, 1, 0, -s, 0, c); }
        Pen pitch(double a) { double c = Math.cos(a), s = Math.sin(a); return mul(1, 0, 0, 0, c, -s, 0, s, c); }
        Pen roll(double a) { double c = Math.cos(a), s = Math.sin(a); return mul(c, -s, 0, s, c, 0, 0, 0, 1); }
        private Pen mul(double a, double b, double c, double d, double e, double f, double g, double h, double i) {
            double p0 = m00 * a + m01 * d + m02 * g, p1 = m00 * b + m01 * e + m02 * h, p2 = m00 * c + m01 * f + m02 * i, p3 = m10 * a + m11 * d + m12 * g, p4 = m10 * b + m11 * e + m12 * h, p5 = m10 * c + m11 * f + m12 * i,
                    p6 = m20 * a + m21 * d + m22 * g, p7 = m20 * b + m21 * e + m22 * h, p8 = m20 * c + m21 * f + m22 * i;
            m00 = p0; m01 = p1; m02 = p2; m10 = p3; m11 = p4; m12 = p5; m20 = p6; m21 = p7; m22 = p8; return this;
        }
        private double X(double x, double z) { return switch (q) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; }; }
        private double Z(double x, double z) { return switch (q) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; }; }
        void quad(double px, double py, double pz, double ux, double uy, double uz, double vx, double vy, double vz, int c, String tex, int mode) {
            double ax = m00 * px + m01 * py + m02 * pz + tx, ay = m10 * px + m11 * py + m12 * pz + ty, az = m20 * px + m21 * py + m22 * pz + tz;
            double bx = m00 * ux + m01 * uy + m02 * uz, by = m10 * ux + m11 * uy + m12 * uz, bz = m20 * ux + m21 * uy + m22 * uz;
            double cx = m00 * vx + m01 * vy + m02 * vz, cy = m10 * vx + m11 * vy + m12 * vz, cz = m20 * vx + m21 * vy + m22 * vz;
            out.quad(X(ax, az), ay, Z(ax, az), X(bx, bz), by, Z(bx, bz), X(cx, cz), cy, Z(cx, cz), c, tex, mode);
        }
        void box(double x0, double y0, double z0, double x1, double y1, double z1, int c, String tex, int mode) {
            double w = x1 - x0, h = y1 - y0, l = z1 - z0;
            quad(x1, y1, z0, -w, 0, 0, 0, -h, 0, c, tex, mode); quad(x0, y1, z1, w, 0, 0, 0, -h, 0, c, tex, mode); quad(x0, y1, z0, 0, 0, l, 0, -h, 0, c, tex, mode);
            quad(x1, y1, z1, 0, 0, -l, 0, -h, 0, c, tex, mode); quad(x0, y1, z0, w, 0, 0, 0, 0, l, c, tex, mode); quad(x0, y0, z1, w, 0, 0, 0, 0, -l, c, tex, mode);
        }
        void cube(double x, double y, double z, double s, int c, String tex, int mode) { box(x - s, y - s, z - s, x + s, y + s, z + s, c, tex, mode); }
        /** Flat ring in the local xz plane made of n straight boxes. Neighbours overlap at the joints, so every second textured one is a touch thinner: their flat sides never share a plane. */
        void ring(double r, double w, double h, int n, int c, String tex, int mode, int skip) {
            double sm00 = m00, sm01 = m01, sm02 = m02, sm10 = m10, sm11 = m11, sm12 = m12, sm20 = m20, sm21 = m21, sm22 = m22, l = r * Math.tan(Math.PI / n) * (1 + (tex == null && mode == GLOW ? Math.min(.15, .06 / (r * Math.tan(Math.PI / n))) : 0)) + w * .05, thin = tex != null && mode != HOLO ? Math.min(.02, h * .15) : 0;
            for (int i = 0; i < n; i++) {
                if (skip > 0 && i % skip == 0) continue;
                yaw(i * 2 * Math.PI / n); double y = h / 2 - (i & 1) * thin; box(-l, -y, r - w / 2, l, y, r + w / 2, c, tex, mode);
                m00 = sm00; m01 = sm01; m02 = sm02; m10 = sm10; m11 = sm11; m12 = sm12; m20 = sm20; m21 = sm21; m22 = sm22;
            }
        }
    }

    static int alpha(int rgb, double a) { return (int) (Math.max(0, Math.min(1, a)) * 255) << 24 | rgb & 0xFFFFFF; }

    /** facing is the quarter index of the block's facing (0 north .. 3 west); level is the driving hazard's plate or flame value. */
    public static void build(String kind, int facing, double t, double level, Sink out) {
        Pen p = new Pen(out, facing + 2 & 3);
        switch (kind) {
            case "planet" -> planet(p, t); case "orrery" -> orrery(p, t); case "dish" -> dish(p, t); case "wave" -> wave(p, t); case "samples" -> samples(p, t);
            case "scanner" -> scanner(p, t); case "turbine" -> turbine(p, t); case "rings" -> rings(p, out, t); case "crusher" -> crusher(p, level); case "fire" -> fire(p, t, level);
            case "aquarium" -> aquarium(p, t); case "disco" -> disco(p, t);
            case "kinetic", "neon" -> MeshConcourse.build(kind, p, t); case "helm", "mast", "jelly" -> MeshBow.build(kind, p, t); case "mill", "sorter", "claw" -> MeshWest.build(kind, p, t);
            case "surgeon", "cryo", "pistons" -> MeshWards.build(kind, p, t); case "gears", "rods" -> MeshWorks.build(kind, p, t);
            case "titan", "pendulum", "constellation" -> MeshPrimeHall.build(kind, p, t); case "fountain", "airship", "ribbon" -> MeshPrimeWays.build(kind, p, t); case "astrolabe", "aurora", "carousel" -> MeshPrimeBow.build(kind, p, t); case "bloom", "sortwheel", "grinder" -> MeshPrimeWest.build(kind, p, t); case "flywheel", "plasma", "helix" -> MeshPrimeEast.build(kind, p, t); case "heart", "vortex", "brew" -> MeshPrimeWards.build(kind, p, t); case "beacon", "sails" -> MeshPrimeHull.build(kind, p, t);
            case "heliostat", "tides" -> MeshNovaHall.build(kind, p, t);
            case "kite", "clockwork" -> MeshNovaBend.build(kind, p, t);
            case "samovar", "mobile" -> MeshNovaFan.build(kind, p, t);
            case "sextant", "choir" -> MeshNovaBow.build(kind, p, t);
            case "lanterns", "cascade" -> MeshNovaGreen.build(kind, p, t);
            case "carousel_crates", "shredder" -> MeshNovaYard.build(kind, p, t);
            case "dynamo", "tokamak" -> MeshNovaWorks.build(kind, p, t);
            case "prism", "ribcage" -> MeshNovaWards.build(kind, p, t);
            case "comet", "halo" -> MeshNovaHull.build(kind, p, t); default -> {}
        }
    }

    private static final int LON = 40, LAT = 20;
    private static final boolean[][] LAND = land();
    private static boolean[][] land() {
        boolean[][] m = new boolean[LAT][LON];
        for (int i = 0; i < LAT; i++) for (int j = 0; j < LON; j++) {
            double a = j * 2 * Math.PI / LON, b = (i + .5) * Math.PI / LAT, x = Math.sin(b) * Math.cos(a), y = Math.cos(b), z = Math.sin(b) * Math.sin(a);
            m[i][j] = Math.sin(3.1 * x + 1.3) + Math.sin(3.7 * y + 2.1 * z) + Math.sin(4.3 * z - 1.7 * x + .6) + .5 * Math.sin(9 * x + 7 * z) > .75;
        }
        return m;
    }
    private static void sphere(Pen p, double r, int lines, int fill, double a) {
        double w = .035;
        for (int i = 0; i < LAT; i++) for (int j = 0; j < LON; j++) {
            double b0 = i * Math.PI / LAT, b1 = b0 + Math.PI / LAT, a0 = j * 2 * Math.PI / LON, a1 = a0 + 2 * Math.PI / LON;
            double x0 = Math.sin(b0) * Math.cos(a0) * r, z0 = Math.sin(b0) * Math.sin(a0) * r, y0 = Math.cos(b0) * r, x1 = Math.sin(b1) * Math.cos(a0) * r, z1 = Math.sin(b1) * Math.sin(a0) * r, y1 = Math.cos(b1) * r;
            double x2 = Math.sin(b0) * Math.cos(a1) * r, z2 = Math.sin(b0) * Math.sin(a1) * r;
            if (LAND[i][j]) { double k = .93, ex = (Math.sin(b1) * Math.cos(a1) * r - x1), ez = (Math.sin(b1) * Math.sin(a1) * r - z1); p.quad(x1, y1, z1, ex * k, 0, ez * k, (x0 - x1) * k, (y0 - y1) * k, (z0 - z1) * k, alpha(fill, a), null, HOLO); }
            if (j % 2 == 0) p.quad(x0, y0, z0, x1 - x0, y1 - y0, z1 - z0, -Math.sin(a0) * w * 2, 0, Math.cos(a0) * w * 2, alpha(lines, .5), null, HOLO);
            if (i > 0 && i % 2 == 0) p.quad(x0, y0, z0, x2 - x0, 0, z2 - z0, 0, w * 2, 0, alpha(lines, .5), null, HOLO);
        }
    }
    private static void planet(Pen p, double t) {
        p.at(0, 0, 0).roll(.22).yaw(t * .006); sphere(p, 4.2, 0x35E6FF, 0x5CF2FF, .5);
        p.at(0, 0, 0).roll(.32).pitch(.12).yaw(-t * .004); p.ring(5.7, .16, .08, 60, alpha(0x9AF6FF, .85), null, HOLO, 5); p.ring(6.1, .1, .05, 60, alpha(0x35E6FF, .6), null, HOLO, 3); p.ring(6.4, .06, .05, 60, alpha(0x35E6FF, .4), null, HOLO, 0);
        // projector light from the plinth
        for (int i = 0; i < 16; i++) { p.at(0, -8, 0).yaw(i * Math.PI / 8 + t * .002); p.quad(-.2, 0, 2.1, .4, 0, 0, 0, 4.9, -.9, alpha(0x35E6FF, .13 + .05 * Math.sin(t * .1 + i * 2.1)), null, HOLO); }
        for (int i = 0; i < 3; i++) { double y = (t * .02 + i / 3.0) % 1; p.at(0, -8 + y * 4.6, 0); p.ring(2.2 - y * .8, .05, .05, 20, alpha(0x9AF6FF, .7 * (1 - y)), null, HOLO, 0); }
    }
    private static void orrery(Pen p, double t) {
        int gold = 0xFFFFC040; p.at(0, 0, 0).yaw(t * .02); p.cube(0, 0, 0, .55, 0xFFFFE08A, null, GLOW); p.yaw(.785).pitch(.785); p.cube(0, 0, 0, .55, 0xFFFFD36B, null, GLOW);
        p.at(0, -1.6, 0); p.box(-.08, -1.5, -.08, .08, 1.2, .08, 0xFFD9A94A, "alu", LIT); p.box(-.47, -1.6, -.47, .47, -1.45, .47, 0xFFD9A94A, "alu", LIT);
        double[][] o = {{1.25, .10, .05, .18}, {1.9, -.16, .032, .26}, {2.6, .2, .021, .34}, {3.3, -.09, .013, .22}}; int[] c = {0xFFE8A04A, 0xFF5AB4FF, 0xFFE0C9A0, 0xFFB05CFF};
        for (int i = 0; i < 4; i++) {
            p.at(0, 0, 0).roll(o[i][1]).pitch(o[i][1] * .7); p.ring(o[i][0], .05, .05, 40, gold, null, GLOW, 0); p.yaw(t * o[i][2] + i * 2); p.cube(o[i][0], 0, 0, o[i][3], c[i], "ivory", LIT);
            if (i == 2) { p.tx += 0; p.box(o[i][0] - .62, -.03, -.62, o[i][0] + .62, .03, .62, alpha(0xFFD36B, .55), null, HOLO); }
        }
    }
    private static void dish(Pen p, double t) {
        double a = Math.sin(t * .008) * .5; p.at(0, -2.5, 0); p.box(-.35, -1, -.35, .35, 1.1, .35, -1, "titanium_panel", LIT); p.at(0, -1.2, 0).yaw(a); p.box(-.6, -.3, -.6, .6, .5, .6, -1, "alu", LIT);
        p.at(0, .2, 0).yaw(a).pitch(-.62);
        int n = 20; double[] r = {0, .7, 1.35, 1.9, 2.3}, z = {0, .08, .3, .62, .98};
        for (int i = 0; i < n; i++) for (int k = 0; k < 4; k++) {
            double b = i * 2 * Math.PI / n, d = 2 * Math.PI / n, w = r[k + 1] * 2 * Math.tan(d / 2), c = Math.cos(b), s = Math.sin(b);
            double ox = c * r[k] + s * w / 2, oy = s * r[k] - c * w / 2;
            p.quad(ox, oy, z[k], -s * w, c * w, 0, c * (r[k + 1] - r[k]), s * (r[k + 1] - r[k]), z[k + 1] - z[k], (i + k) % 2 == 0 ? 0xFFFFFFFF : 0xFFE2E8F2, "ivory", LIT);
        }
        p.pitch(1.5708); p.ty += 0; p.ring(2.32, .12, .12, 20, 0xFF35E6FF, null, GLOW, 2);
        for (int i = 0; i < 3; i++) { p.at(0, .2, 0).yaw(a).pitch(-.62).roll(i * 2.094); p.quad(1.6, -.04, .5, -1.55, 0, 1.2, 0, .08, 0, -1, "alu", LIT); }
        p.at(0, .2, 0).yaw(a).pitch(-.62); p.cube(0, 0, 1.75, .17, 0xFF5CD8FF, null, GLOW);
    }
    private static void wave(Pen p, double t) {
        p.at(0, 0, 0); p.box(-2.6, -1.25, -.08, 2.6, -1.15, .08, -1, "titanium", LIT); p.box(-2.6, 1.15, -.08, 2.6, 1.25, .08, -1, "titanium", LIT);
        p.quad(-2.5, 1.15, 0, 5, 0, 0, 0, -2.3, 0, alpha(0x0A2A7A, .8), null, HOLO);
        for (int k = 0; k < 3; k++) for (int i = 0; i < 50; i++) {
            double x = -2.5 + i * .1, y = (.85 - k * .22) * Math.sin(i * (.2 + k * .09) + t * (.12 - k * .05)) * Math.sin(i * Math.PI / 49), y2 = (.85 - k * .22) * Math.sin((i + 1) * (.2 + k * .09) + t * (.12 - k * .05)) * Math.sin((i + 1) * Math.PI / 49);
            p.quad(x, y - .035, .02 * k, .1, y2 - y, 0, 0, .07, 0, alpha(k == 0 ? 0xBFE6FF : k == 1 ? 0x2F7BFF : 0x35E6FF, k == 0 ? 1 : .8), null, HOLO);
        }
    }
    private static void samples(Pen p, double t) {
        for (int i = 0; i < 20; i++) {
            double y = -2.7 + i * .29, a = i * .42 + t * .02, c = Math.cos(a) * .95, s = Math.sin(a) * .95;
            p.at(0, y, 0); p.cube(c, 0, s, .13, i % 2 == 0 ? 0xFFE3C2FF : 0xFFB05CFF, null, GLOW); p.cube(-c, 0, -s, .13, i % 2 == 0 ? 0xFFB05CFF : 0xFF7AF0FF, null, GLOW);
            p.yaw(-a); p.box(-.85, -.025, -.025, .85, .025, .025, alpha(0xB05CFF, .7), null, HOLO);
        }
        for (int i = 0; i < 4; i++) { p.at(((i & 1) * 2 - 1) * 2, .1 + .5 * Math.sin(t * .03 + i * 1.7), ((i >> 1) * 2 - 1) * 2).yaw(t * .02 + i).pitch(.6); p.cube(0, 0, 0, .28, 0xFFF3E2FF, null, GLOW); }
    }
    private static void scanner(Pen p, double t) {
        double z = -.9 + 1.1 * Math.sin(t * .03); p.at(0, 0, z).pitch(1.5708); p.ring(1.25, .22, .45, 20, -1, "ivory", LIT, 0); p.ring(1.12, .06, .12, 22, 0xFF63FFD1, null, GLOW, 0);
        p.at(0, 0, z); p.box(-1.5, -1.45, -.3, -1.15, -.2, .3, -1, "titanium_panel", LIT); p.box(1.15, -1.45, -.3, 1.5, -.2, .3, -1, "titanium_panel", LIT);
        p.quad(-1.05, 0, 0, 2.1, 0, 0, 0, -.85, 0, alpha(0x63FFD1, .28), null, HOLO);
        // holographic body chart above the bed
        p.at(0, 2.1, -.9).yaw(Math.sin(t * .01) * .4); for (int i = 0; i < 14; i++) { double w = .5 * Math.sin((i + 1) * Math.PI / 15) + .06 * Math.sin(i * 2 + t * .1); p.box(-w, -.7 + i * .1, -.02, w, -.66 + i * .1, .02, alpha(0x63FFD1, .75), null, HOLO); }
    }
    private static void turbine(Pen p, double t) {
        p.at(0, 0, .1).pitch(1.5708); p.ring(1.5, .2, .5, 24, 0xFFFFA060, "panel_engineering", LIT, 0); p.ring(1.38, .05, .52, 24, 0xFFFF9A3C, null, GLOW, 2);
        for (int i = 0; i < 9; i++) { p.at(0, 0, .1).roll(i * 2 * Math.PI / 9 + t * .21); p.quad(-.16, .25, .12, .42, 0, -.26, .06, 1.08, 0, -1, "alu", LIT); p.quad(-.16, .25, .1, .06, 1.08, 0, .42, 0, -.26, 0xFFB0B0B8, "alu", LIT); }
        p.at(0, 0, .1).roll(t * .21); p.box(-.3, -.3, -.2, .3, .3, .3, -1, "titanium", LIT); p.box(-.12, -.12, .3, .12, .12, .36, 0xFFFF9A3C, null, GLOW);
    }
    private static void rings(Pen p, Sink out, double t) {
        double[][] r = {{3.5, .9, .013, .34}, {3.0, -1.1, -.02, .3}, {2.5, .5, .03, .26}};
        for (double[] c : r) { p.at(0, 0, -2).yaw(t * c[2]).roll(c[1]).yaw(-t * c[2] * 2); p.ring(c[0], c[3], c[3], 28, -1, "titanium_panel", LIT, 0); p.ring(c[0], c[3] * .45, c[3] * 1.12, 28, 0xFFFF3D5C, null, GLOW, 2); }
        p.at(0, 7.4, -2).yaw(-t * .01); p.ring(3.6, .3, .3, 28, 0xFFFF2F50, null, GLOW, 4);
        // sweeping vanes use the shared world angle, so what you see is what hits
        double ox = p.X(0, -2), oz = p.Z(0, -2); Pen w = new Pen(out, 0);
        for (int i = 0; i < 2; i++) { w.at(ox, -5.5, oz).yaw(-(Hazard.vaneAngle(t) + i * Math.PI)); w.box(1.5, .5, -.14, 4.3, .8, .14, -1, "hazard", LIT); w.box(3.7, .15, -.22, 4.35, 1.5, .22, -1, "panel_reactor", LIT); w.box(3.72, .2, -.24, 4.3, .3, .24, 0xFFFF3D5C, null, GLOW); w.box(3.72, 1.35, -.24, 4.3, 1.45, .24, 0xFFFF3D5C, null, GLOW); }
        w.at(ox, -5.5, oz); w.ring(1.75, .3, .5, 16, -1, "titanium_panel", LIT, 0);
    }
    private static void crusher(Pen p, double level) {
        double y = -.5 - level * 3.62; p.at(0, 0, -.5); p.box(-1.45, y - .55, -.95, 1.45, y, .95, -1, "greeble", LIT); p.box(-1.47, y - .85, -.97, 1.47, y - .5, .97, -1, "hazard", LIT);
        for (int s = -1; s <= 1; s += 2) p.box(s * .8 - .2, y, -.2, s * .8 + .2, .5, .2, -1, "alu", LIT);
        int lamp = level > 0 ? 0xFFFF3020 : 0xFFAEFF32; for (int s = -1; s <= 1; s += 2) p.box(s * 1.2 - .12, -.45, 1.02, s * 1.2 + .12, -.2, 1.08, lamp, null, GLOW);
    }
    private static void fire(Pen p, double t, double level) {
        p.at(0, 0, -.5); int c = level >= 1 ? 0xFFFF6A1E : level > 0 ? 0xFFFFC23A : 0xFF7A2A12; for (int s = -1; s <= 1; s += 2) p.box(-1.4, 1.3, s * .85 - .05, .5, 1.4, s * .85 + .05, c, null, GLOW);
        if (level <= 0) return; int n = level >= 1 ? 26 : 8;
        for (int i = 0; i < n; i++) {
            double k = (t * .06 + i * .37) % 1, x = -1.4 + (i * .618 % 1) * 1.9, z = -.8 + (i * .381 % 1) * 1.6, h = (level >= 1 ? 1.3 : .4) * (1 - k), w = .3 * (1 - k * .7);
            p.at(x, -.5 + k * 1.6 * level, z).yaw(i * 1.3); p.quad(-w, 0, 0, 2 * w, 0, 0, 0, h, 0, alpha(k < .3 ? 0xFFE27A : k < .65 ? 0xFF8A2A : 0xE03A10, .75), null, HOLO);
        }
    }
    private static void aquarium(Pen p, double t) {
        int[] c = {0xFFFF8A3C, 0xFF5AE6FF, 0xFFFFE06A, 0xFFFF5CC0, 0xFF8AFF9A};
        for (int i = 0; i < 12; i++) {
            double w = t * (.012 + i % 4 * .003) + i * 1.9, x = 3.1 * Math.sin(w), y = -2.75 + 1.15 * Math.sin(w * .7 + i) + (i % 3 - 1) * .3, z = -2 + .25 * Math.sin(w * 1.7), s = .14 + i % 3 * .05;
            p.at(x, y, z).yaw((Math.cos(w) > 0 ? 0 : Math.PI) + (i - 5.5) * .035).pitch((i * 5 % 12 - 5.5) * .035); p.box(-s * 1.6, -s * .7, -s * .4, s * 1.6, s * .7, s * .4, c[i % 5], "white", GLOW); p.box(-s * 2.5, -s * .8, -.02, -s * 1.6, s * .8, .02, c[(i + 2) % 5], "white", GLOW); p.box(-s * .4, s * .7, -.02, s * .6, s * 1.2, .02, c[(i + 2) % 5], "white", GLOW); p.box(s, s * .1, -s * .4 - .02, s * 1.3, s * .4, s * .4 + .02, 0xFF10142A, null, GLOW);
        }
        for (int i = 0; i < 18; i++) { double k = (t * .008 * (1 + i % 3 * .3) + i * .29) % 1; p.at(-3.2 + i * .38, -5 + k * 4.4, -2 + .4 * Math.sin(i * 2.2)); p.cube(.05 * Math.sin(t * .1 + i), 0, 0, .05, alpha(0xCFF4FF, .7), null, HOLO); }
    }
    private static void disco(Pen p, double t) {
        p.at(0, 0, 0); p.box(-.04, .4, -.04, .04, 3, .04, -1, "alu", LIT); p.yaw(t * .02);
        // four tiles at each pole, twelve on the other rows, every second one lower: neighbours overlap but never in one plane
        for (int i = 0; i < 6; i++) for (int j = 0; j < 12; j++) { boolean pole = i == 0 || i == 5; if (pole && j % 3 != 0) continue; double b = (i + .5) * Math.PI / 6, a = j * Math.PI / 6 + (pole ? Math.PI / 4 : 0), r = .55, q = pole ? .16 : Math.sin(b) * r, x = Math.cos(a) * q, y = Math.cos(b) * r, z = Math.sin(a) * q, h = pole || j % 2 == 0 ? .1 : .08; p.box(x - .1, y - h, z - .1, x + .1, y + h, z + .1, (i + j + (int) (t / 8)) % 4 == 0 ? 0xFFFFFFFF : 0xFF9A8CFF, null, GLOW); }
        int[] c = {0x7A66FF, 0xFF4FC8, 0x35E6FF, 0xAE5CFF}; for (int i = 0; i < 8; i++) { p.at(0, 0, 0).yaw(i * Math.PI / 4 + t * .012); p.quad(-.05, -.4, .3, .1, 0, 0, i % 2 == 0 ? .3 : -.3, -5.5, 2.2 + i % 3 * .6, alpha(c[i % 4], .22), null, HOLO); }
    }

    /** Crane trolley, cables and the ridden container, relative to the centre of the load's underside. */
    public static void crane(double t, boolean alongX, Sink out) {
        Pen p = new Pen(out, alongX ? 0 : 1); p.at(0, 0, 0); p.box(-1.5, 0, -1, 1.5, 2, 1, -1, "container_yellow_t", LIT);
        for (int s = -1; s <= 1; s += 2) { p.box(-1.52, s > 0 ? 1.88 : .02, -1.02, 1.52, s > 0 ? 1.98 : .12, 1.02, -1, "hazard", LIT); for (int r = -1; r <= 1; r += 2) p.box(s * 1.3 - .03, 2, r * .8 - .03, s * 1.3 + .03, 8.1, r * .8 + .03, 0xFF9098A8, "alu", LIT); }
        p.box(-1.5, 8.1, -1.9, 1.5, 8.7, 1.9, -1, "greeble", LIT); p.box(-1.52, 8.3, -1.92, 1.52, 8.4, 1.92, 0xFFFFD21C, null, GLOW);
        int lamp = Crane.moving((long) t) && ((long) t / 8 & 1) == 0 ? 0xFFFF8A1E : 0xFF5A3010; for (int s = -1; s <= 1; s += 2) p.box(s * 1.35 - .12, -.12, -.12, s * 1.35 + .12, 0, .12, lamp, null, GLOW);
    }

    /** An open carriage of the promenade line, 2.9 square; its deck is level with the galleries. */
    public static void tram(double t, boolean moving, boolean closed, Sink out) {
        Pen p = new Pen(out, 0); if (closed) { p.at(0, 0, 0); for (int s = -1; s <= 1; s += 2) { p.box(-1.27, 2.02, s * 1.34 - .03, 1.27, 2.7, s * 1.34 + .03, -1, "panel_atrium", LIT); p.box(s * 1.34 - .03, 2.02, -1.27, s * 1.34 + .03, 2.7, 1.27, -1, "panel_atrium", LIT); } p.box(-1.25, 3.76, -1.25, 1.25, 3.86, 1.25, -1, "ivory", LIT); p.box(-.5, 2.05, -.5, .5, 2.5, .5, -1, "cushion_medical", LIT); } p.at(0, 0, 0); double h = Tram.HALF; int brass = 0xFFE6B765, dark = 0xFF6A7080;
        p.box(-h, 1.55, -h, h, 2, h, -1, "ivory", LIT); p.box(-h + .15, 1.99, -h + .15, h - .15, 2.02, h - .15, -1, "rug_atrium", LIT); p.box(-h - .02, 1.4, -h - .02, h + .02, 1.55, h + .02, brass, "alu", LIT); p.box(-1.2, .55, -1.2, 1.2, 1.4, 1.2, dark, "titanium_panel", LIT); p.box(-1.22, .9, -1.22, 1.22, 1.0, 1.22, moving ? 0xFF5FE8F0 : 0xFFFFC46A, null, GLOW);
        p.box(-.8, 0, -.8, .8, .55, .8, dark, "greeble", LIT); for (int s = -1; s <= 1; s += 2) { p.box(s * .72 - .1, -.75, -.7, s * .72 + .1, .3, .7, dark, "alu", LIT); p.box(-.7, -.73, s * .72 - .1, .7, .28, s * .72 + .1, dark, "alu", LIT); }
        // corner posts and a slim canopy ring; all four sides stay open for boarding
        for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) { p.box(a * 1.36 - .07, 2.1, b * 1.36 - .07, a * 1.36 + .07, 3.72, b * 1.36 + .07, brass, "alu", LIT); p.box(a * 1.36 - .11, 2, b * 1.36 - .11, a * 1.36 + .11, 2.5, b * 1.36 + .11, dark, "titanium_panel", LIT); }
        for (int s = -1; s <= 1; s += 2) { p.box(-h + .02, 3.72, s * 1.36 - .09, h - .02, 3.9, s * 1.36 + .09, brass, "alu", LIT); p.box(s * 1.36 - .09, 3.74, -h + .02, s * 1.36 + .09, 3.88, h - .02, brass, "alu", LIT); p.box(-1.1, 3.67, s * 1.36 - .04, 1.1, 3.72, s * 1.36 + .04, 0xFFFFF0D0, null, GLOW); p.box(s * 1.36 - .04, 3.67, -1.1, s * 1.36 + .04, 3.74, 1.1, 0xFFFFF0D0, null, GLOW); }
        double pulse = .5 + .5 * Math.sin(t * .1); int lamp = 0xFF000000 | (int) (120 + 135 * pulse) << 16 | (int) (90 + 90 * pulse) << 8 | 60; p.box(-.5, 1.2, -h - .03, .5, 1.32, h + .03, moving ? lamp : 0xFF66E08A, null, GLOW);
    }

    private static final String GLYPHS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789:";
    private static final long[] FONT = {0x7C1211127CL, 0x7F49494936L, 0x3E41414122L, 0x7F4141413EL, 0x7F49494941L, 0x7F09090901L, 0x3E41415173L, 0x7F0808087FL, 0x00417F4100L, 0x2040413F01L, 0x7F08142241L, 0x7F40404040L, 0x7F021C027FL,
            0x7F0408107FL, 0x3E4141413EL, 0x7F09090906L, 0x3E4151215EL, 0x7F09192946L, 0x2649494932L, 0x03017F0103L, 0x3F4040403FL, 0x1F2040201FL, 0x3F4038403FL, 0x6314081463L, 0x0304780403L, 0x6159494D43L,
            0x3E5149453EL, 0x00427F4000L, 0x7249494946L, 0x2141494D33L, 0x1814127F10L, 0x2745454539L, 0x3C4A494931L, 0x4121110907L, 0x3649494936L, 0x464949291EL, 0x0000140000L};
    /** Lettering centred on the origin of a face looking at the bearing; vertical pixel runs merge into single quads. */
    private static void text(String s, double px, double look, double depth, int argb, Sink out) {
        double a = Math.toRadians(look), rx = -Math.cos(a), rz = -Math.sin(a), nx = Math.sin(a) * depth, nz = -Math.cos(a) * depth, x = -(s.length() * 6 - 1) * px / 2, top = 3.5 * px;
        for (int i = 0; i < s.length(); i++, x += 6 * px) {
            int g = GLYPHS.indexOf(s.charAt(i)); if (g < 0) continue;
            for (int c = 0; c < 5; c++) {
                int bits = (int) (FONT[g] >> (32 - c * 8) & 0xFF);
                for (int y = 0; y < 7; y++) if ((bits >> y & 1) != 0) { int e = y; while (e + 1 < 7 && (bits >> e + 1 & 1) != 0) e++; double X = x + c * px, h = (e - y + 1) * px; out.quad(rx * X + nx, top - y * px, rz * X + nz, rx * px, 0, rz * px, 0, -h, 0, argb, null, GLOW); y = e; }
            }
        }
    }
    private static void plate(double w, double h, double look, int edge, Sink out) {
        double a = Math.toRadians(look), rx = -Math.cos(a), rz = -Math.sin(a), nx = Math.sin(a), nz = -Math.cos(a), k = .05;
        out.quad(-rx * w / 2, h / 2, -rz * w / 2, rx * w, 0, rz * w, 0, -h, 0, 0xFF0A0D18, null, GLOW); out.quad(rx * w / 2 - nx * .1, h / 2, rz * w / 2 - nz * .1, -rx * w, 0, -rz * w, 0, -h, 0, 0xFF161A26, "titanium", LIT);
        for (int s = -1; s <= 1; s += 2) out.quad(-rx * w / 2 + nx * .02, s * (h / 2 - k / 2) + k / 2, -rz * w / 2 + nz * .02, rx * w, 0, rz * w, 0, -k, 0, edge, null, GLOW);
        for (int s = -1; s <= 1; s += 2) out.quad(rx * (s * (w / 2 - k / 2) - k / 2) + nx * .02, h / 2 - k, rz * (s * (w / 2 - k / 2) - k / 2) + nz * .02, rx * k, 0, rz * k, 0, 2 * k - h, 0, edge, null, GLOW);
    }
    private static int light(int rgb, double k) { int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255; return 0xFF000000 | (int) (r + (255 - r) * k) << 16 | (int) (g + (255 - g) * k) << 8 | (int) (b + (255 - b) * k); }
    /** open: unfinished tasks in that room, done: finished ones. Rooms without a task show their name only. */
    public static void sign(int room, int rot, int open, int done, int fit, Sink out) {
        Room r = Room.values()[Math.floorMod(room, Room.values().length)]; String s = r.title.toUpperCase(java.util.Locale.ROOT); double k = signScale(room, fit), px = signPixel(s) * k, h = .96 * k;
        plate(s.length() * 6 * px + .5 * k, h, rot * 15, light(r.color, 0), out); text(s, px, rot * 15, .03, light(r.color, .45), out);
        if (open + done > 0) tag(open > 0 ? "TASK OPEN" : "TASK DONE", h, k, rot, open > 0 ? 0xFFFF4B62 : 0xFF52F08A, out);
    }
    private static double signPixel(String s) { return Math.min(.095, 6.0 / (s.length() * 6)); }
    /** Half width in blocks at full size. */
    public static double signHalf(int room) { String s = Room.values()[Math.floorMod(room, Room.values().length)].title; return (s.length() * 6 * signPixel(s) + .5) / 2; }
    public static final double CLOCK_HALF = 1.25;
    private static double signScale(int room, int fit) { return Math.min(1, fit * .5 / signHalf(room)); }
    /** A small plate hanging just below a sign or clock of height h. */
    private static void tag(String s, double h, double k, int rot, int color, Sink out) {
        double px = .05 * Math.max(.6, k), th = .5 * Math.max(.6, k), dy = -(h + th) / 2 - .02;
        Sink low = (x, y, z, ax, ay, az, bx, by, bz, c, tex, mode) -> out.quad(x, y + dy, z, ax, ay, az, bx, by, bz, c, tex, mode);
        plate(s.length() * 6 * px + .3 * k, th, rot * 15, color, low); text(s, px, rot * 15, .03, color, low);
    }
    /** Time left, and how many of the shared tasks are finished when there are any. */
    public static void clock(int seconds, int rot, int done, int total, int fit, Sink out) {
        seconds = Math.max(0, seconds); String s = seconds / 60 + (seconds % 60 < 10 ? ":0" : ":") + seconds % 60; double k = Math.min(1, fit * .5 / CLOCK_HALF);
        plate(2.5 * k, k, rot * 15, 0xFF4FE3F5, out); text(s, .1 * k, rot * 15, .03, seconds <= 60 && seconds > 0 ? 0xFFFFB45A : 0xFFDDF8FF, out);
        if (total > 0) tag("TASKS " + done + " OF " + total, k, k, rot, done == total ? 0xFF52F08A : 0xFFDDF8FF, out);
    }
}
