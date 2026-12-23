package com.dontmove.station.deck;

/** Moving set pieces of Works. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshWorks {
    private MeshWorks() {}
    static double[] bounds(String kind) { return new double[]{3, 4, 5}; }
    static void build(String kind, Meshes.Pen p, double t) { rods(p, t); }

    private static final int BRASS = 0xFFE0A24C, STEEL = 0xFFC4CAD6, DARK = 0xFF8A90A0, RUST = 0xFFFF9A58;
    private static final double SPEED = .02, TOOTH = .28;


    /** Module .14 of pitch radius per tooth: radius = teeth * .07. The train fits a recess seven wide and seven high. */
    private static final double M = .07;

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
