package com.dontmove.station.deck;

/** Moving set pieces of Works. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshWorks {
    private MeshWorks() {}
    static double[] bounds(String kind) { return kind.equals("gears") ? new double[]{7, 4, 4} : new double[]{3, 4, 5}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("gears")) gears(p, t); else rods(p, t); }

    private static final int BRASS = 0xFFE0A24C, STEEL = 0xFFC4CAD6, DARK = 0xFF8A90A0, RUST = 0xFFFF9A58;
    private static final double SPEED = .02, TOOTH = .28;

    /** One toothed wheel in the xy plane, pitch radius r, turned by a. Teeth sit half in, half out of the pitch circle. */
    private static void wheel(Meshes.Pen p, double x, double y, double z, double r, double depth, int teeth, int spokes, double a, int c, String tex) {
        double in = r - TOOTH / 2, d = depth / 2; int seg = Math.max(12, teeth);
        p.at(x, y, z).roll(a).pitch(Math.PI / 2); p.ring(in - .16, .32, depth, seg, c, tex, Meshes.LIT, 0);
        double w = Math.PI * r / teeth;
        for (int i = 0; i < teeth; i++) { p.at(x, y, z).roll(a + i * 2 * Math.PI / teeth); p.box(-w * .46, in - .04, .04 - d, w * .46, r + TOOTH / 2 - .04, d - .04, c, tex, Meshes.LIT); }
        for (int i = 0; i < spokes; i++) { p.at(x, y, z).roll(a + i * 2 * Math.PI / spokes); p.box(-.13, .2, -d * .6, .13, in - .25, d * .6, DARK, "titanium_panel", Meshes.LIT); }
        p.at(x, y, z).roll(a); p.box(-.34, -.34, -d * 1.2, .34, .34, d * 1.2, DARK, "titanium_panel", Meshes.LIT); p.roll(Math.PI / 4); p.box(-.34, -.34, -d * 1.1, .34, .34, d * 1.1, DARK, "titanium_panel", Meshes.LIT);
        p.box(-.13, -.13, d * 1.2, .13, .13, d * 1.32, 0xFFFF9A3C, null, Meshes.GLOW);
    }
    /** Turn of a driven wheel so that its teeth fall into the gaps of the driver. dir is the bearing from driver to driven, measured like roll from +y. */
    private static double mesh(double a, int n, int m, double dir) { return -(a - dir) * n / m + dir + Math.PI + Math.PI / m; }
    /** Bearing with the sign of Pen.roll: 0 is up, positive turns towards -x. */
    private static double bearing(double dx, double dy) { return Math.atan2(-dx, dy); }

    /** Module .14 of pitch radius per tooth: radius = teeth * .07. The train fits a recess seven wide and seven high. */
    private static final double M = .07;
    private static void gears(Meshes.Pen p, double t) {
        double a = t * SPEED; int n0 = 32, n1 = 20, n2 = 12, n3 = 14;
        double x0 = -1.05, y0 = -1.05, b1 = Math.toRadians(-37), x1 = x0 - Math.sin(b1) * (n0 + n1) * M, y1 = y0 + Math.cos(b1) * (n0 + n1) * M;
        double b2 = Math.toRadians(76), x2 = x1 - Math.sin(b2) * (n1 + n2) * M, y2 = y1 + Math.cos(b2) * (n1 + n2) * M, b3 = Math.toRadians(-107), x3 = x0 - Math.sin(b3) * (n0 + n3) * M, y3 = y0 + Math.cos(b3) * (n0 + n3) * M;
        double a1 = mesh(a, n0, n1, b1), a2 = mesh(a1, n1, n2, b2), a3 = mesh(a, n0, n3, b3);
        wheel(p, x0, y0, -.5, n0 * M, .5, n0, 6, a, BRASS, "alu"); wheel(p, x1, y1, -.5, n1 * M, .5, n1, 5, a1, STEEL, "alu");
        wheel(p, x2, y2, -.5, n2 * M, .5, n2, 0, a2, RUST, "alu"); wheel(p, x3, y3, -.5, n3 * M, .5, n3, 4, a3, STEEL, "alu");
        // a second, slower layer behind on the same shafts
        wheel(p, x1, y1, -1.12, .84, .3, 12, 0, a1, DARK, "titanium_panel"); wheel(p, x0, y0, -1.1, 1.3, .3, 18, 3, a, DARK, "alu");
        // crank and rod driven by the big wheel: a slow beat you can read from the door
        double cx = x0 - Math.sin(a) * 1.35, cy = y0 + Math.cos(a) * 1.35, px = -3.05, py = 1.7 + .38 * Math.cos(a), r = bearing(px - cx, py - cy), l = Math.hypot(px - cx, py - cy);
        p.at(cx, cy, -.08).roll(r); p.box(-.12, -.1, -.06, .12, l + .1, .06, STEEL, "alu", Meshes.LIT); p.at(cx, cy, -.02).roll(r); p.box(-.2, -.2, -.1, .2, .2, .12, BRASS, "alu", Meshes.LIT);
        p.at(px, 0, -.12); p.box(-.24, py - .3, -.22, .24, py + .3, .22, 0xFFFFA060, "panel_engineering", Meshes.LIT); p.box(-.1, py, -.075, .1, 3.3, .075, STEEL, "alu", Meshes.LIT); p.box(-.38, 2.75, -.3, .38, 3.45, .3, -1, "greeble", Meshes.LIT);
        // drive shaft through the wall to the gearbox on the turbine
        p.at(x1, y1, 0).roll(a1); p.box(-.24, -.24, -8.4, .24, .24, -1.2, -1, "alu", Meshes.LIT); p.box(-.3, -.1, -8.38, .3, .1, -1.22, 0xFFFFA060, "panel_engineering", Meshes.LIT);
        for (int i = 0; i < 3; i++) { p.at(x1, y1, -3.4 - i * 1.7).roll(a1); p.box(-.42, -.42, -.16, .42, .42, .16, DARK, "titanium_panel", Meshes.LIT); p.box(-.44, -.05, -.18, .44, .05, .18, 0xFFFF9A3C, null, Meshes.GLOW); }
    }

    /** Lift of rod i, 0 inserted to 1 drawn. Rods step in groups: the four corners, the four sides, then the centre. */
    private static double lift(int i, double t) {
        int g = i == 4 ? 2 : i % 2; double c = ((t + g * 110) % 330) / 330;
        double k = c < .3 ? 0 : c < .48 ? (c - .3) / .18 : c < .82 ? 1 : (1 - (c - .82) / .18); return k * k * (3 - 2 * k);
    }
    /** A bundle of nine control rods in a guide frame. Origin is the middle of the travel; the well lies three below. */
    private static void rods(Meshes.Pen p, double t) {
        for (int i = 0; i < 9; i++) {
            double x = (i % 3 - 1) * .86, z = (i / 3 - 1) * .86, k = lift(i, t), y = -.95 + 1.9 * k, s = i == 4 ? .25 : .19;
            p.at(x, y, z); p.box(-s, -2.3, -s, s, 1.9, s, 0xFFAEB4C2, "titanium_panel", Meshes.LIT);
            p.box(-s - .03, -2.32, -s - .03, s + .03, -1.5, s + .03, k > .02 ? 0xFFFF5A74 : 0xFFFF2944, null, Meshes.GLOW);
            for (int j = 0; j < 3; j++) p.box(-s - .02, -.9 + j * .8, -s - .02, s + .02, -.82 + j * .8, s + .02, 0xFFFF3D5C, null, Meshes.GLOW);
            p.box(-s - .07, 1.5, -s - .07, s + .07, 1.95, s + .07, i == 4 ? 0xFFFFC040 : -1, "alu", Meshes.LIT);
        }
        // fixed guide plates with a lamp per rod: red while inserted, white while drawn
        p.at(0, 0, 0);
        for (int l = 0; l < 2; l++) { double y = l == 0 ? -.75 : .75; for (int s = -1; s <= 1; s += 2) { p.box(s * 1.4 - .12, y - .14, -1.5, s * 1.4 + .12, y + .14, 1.5, -1, "titanium_panel", Meshes.LIT); p.box(-1.5, y - .12, s * 1.4 - .12, 1.5, y + .12, s * 1.4 + .12, -1, "titanium_panel", Meshes.LIT); p.box(s * .43 - .06, y - .08, -1.4, s * .43 + .06, y + .08, 1.4, -1, "alu", Meshes.LIT); p.box(-1.4, y - .06, s * .43 - .06, 1.4, y + .06, s * .43 + .06, -1, "alu", Meshes.LIT); } }
        for (int i = 0; i < 9; i++) { int c = lift(i, t) > .5 ? 0xFFFFF0E0 : 0xFFFF2F50; double u = (i % 3 - 1) * .3 + (i / 3 - 1) * .95; for (int s = -1; s <= 1; s += 2) p.box(u - .09, -.82, s * 1.53 - .02, u + .09, -.66, s * 1.53 + .02, c, null, Meshes.GLOW); }
        // glow in the well pulses with the rods that are out
        double out = 0; for (int i = 0; i < 9; i++) out += lift(i, t) / 9; p.quad(-1.3, -2.45, -1.3, 2.6, 0, 0, 0, 0, 2.6, Meshes.alpha(0xFF4A66, .25 + .45 * out), null, Meshes.HOLO);
    }
}
