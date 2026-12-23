package com.dontmove.station.deck;

/** Moving set pieces of the third map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshPrimeEast {
    private MeshPrimeEast() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return switch (kind) { case "flywheel" -> new double[]{9, 8, 14}; case "plasma" -> new double[]{8, 8, 8}; default -> new double[]{6, 8, 8}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "flywheel" -> flywheel(p, t); case "plasma" -> plasma(p, t); default -> helix(p, t); } }

    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO, BRASS = 0xFFE0A24C, STEEL = 0xFFC4CAD6, DARK = 0xFF8A90A0;

    /** Turns once in this many ticks. */
    private static final double TURN = 260, CRANK = 2.3, ROD = 6;
    /**
     * A wheel fourteen blocks across on a crankshaft, driven from above by a connecting rod. It stands half a block to local +x so that it sits
     * on an axis between two blocks. The cylinder over it and both bearing blocks belong to the room.
     */
    private static void flywheel(Meshes.Pen p, double t) {
        double a = t * 2 * Math.PI / TURN, X = .5; int n = 48;
        p.at(X, 0, 0).roll(a).pitch(Math.PI / 2); p.ring(6.6, 1, 1.5, n, 0xFFF0B45C, "alu", LIT, 0); p.ring(6.6, .34, 1.6, n, 0xFFFFA060, "panel_engineering", LIT, 0); p.ring(5.98, .16, 1.62, n, 0xFFFF9A3C, null, GLOW, 4); p.ring(5.6, .5, .9, n, BRASS, "alu", LIT, 0);
        for (int i = 0; i < 12; i++) { p.at(X, 0, 0).roll(a + i * Math.PI / 6); p.box(-.5, 6.35, -.86, .5, 7.18, .86, i % 3 == 0 ? 0xFFFFA060 : DARK, i % 3 == 0 ? "panel_engineering" : "titanium_panel", LIT); }
        for (int i = 0; i < 6; i++) { p.at(X, 0, 0).roll(a + i * Math.PI / 3); p.box(-.42, .9, -.32, .42, 3.4, .32, STEEL, "alu", LIT); p.box(-.3, 3.4, -.24, .3, 5.5, .24, STEEL, "alu", LIT); p.box(-.09, 1.3, -.36, .09, 5.2, .36, 0xFFFFA060, "panel_engineering", LIT); }
        for (int i = 0; i < 2; i++) { p.at(X, 0, 0).roll(a + i * Math.PI / 4); p.box(-1.05, -1.05, -.95 + i * .02, 1.05, 1.05, .95 - i * .02, i == 0 ? DARK : BRASS, i == 0 ? "titanium_panel" : "alu", LIT); }
        // shaft to the bearings, crank webs in front of the wheel
        p.at(X, 0, 0).roll(a); p.box(-.45, -.45, -3.6, .45, .45, -.9, STEEL, "alu", LIT); p.box(-.45, -.45, 2.1, .45, .45, 3.6, STEEL, "alu", LIT); p.box(-.45, -.45, .9, .45, .45, 1.25, STEEL, "alu", LIT);
        p.box(-.6, -1.5, .98, .6, CRANK + .5, 1.3, DARK, "titanium_panel", LIT); p.box(-.6, -1.5, 1.95, .6, CRANK + .5, 2.25, DARK, "titanium_panel", LIT); p.box(-.9, -2.1, .96, .9, -1.1, 1.32, 0xFFFFA060, "panel_engineering", LIT); p.box(-.9, -2.1, 1.93, .9, -1.1, 2.27, 0xFFFFA060, "panel_engineering", LIT);
        p.box(-.28, CRANK - .28, 1.3, .28, CRANK + .28, 1.95, BRASS, "alu", LIT); p.box(-.14, CRANK - .14, 2.25, .14, CRANK + .14, 2.32, 0xFFFF9A3C, null, GLOW);
        // connecting rod, crosshead between its guides, piston rod into the cylinder
        double cx = -Math.sin(a) * CRANK, cy = Math.cos(a) * CRANK, hy = cy + Math.sqrt(ROD * ROD - cx * cx), z = 1.62;
        p.at(X + cx, cy, z).roll(Math.atan2(cx, hy - cy)); p.box(-.24, .3, -.2, .24, ROD - .3, .2, STEEL, "alu", LIT); p.box(-.1, .5, -.24, .1, ROD - .5, .24, 0xFFFFA060, "panel_engineering", LIT); p.box(-.46, -.46, -.28, .46, .46, .28, BRASS, "alu", LIT); p.box(-.38, ROD - .38, -.28, .38, ROD + .38, .28, BRASS, "alu", LIT);
        p.at(X, hy, z); p.box(-.95, -.4, -.36, .95, .4, .36, DARK, "titanium_panel", LIT); p.box(-.97, -.08, -.38, .97, .08, .38, 0xFFFF9A3C, null, GLOW); p.box(-.17, .4, -.17, .17, 5.2, .17, 0xFFE8EEF8, "alu", LIT);
        p.at(X, 0, z); for (int s = -1; s <= 1; s += 2) p.box(s * 1.12 - .14, 3.1, -.3, s * 1.12 + .14, 9, .3, DARK, "titanium_rib", LIT); p.box(-1.28, 3, -.32, -.6, 3.3, .32, BRASS, "alu", LIT); p.box(.6, 3, -.32, 1.28, 3.3, .32, BRASS, "alu", LIT);
        // governor on the front bearing: the balls fly out with the beat of the engine
        double b = a * 3, o = .75 + .2 * Math.sin(a * 2); p.at(X, 1.55, 3); p.box(-.07, -.6, -.07, .07, 1.3, .07, BRASS, "alu", LIT);
        for (int i = 0; i < 2; i++) { p.at(X, 1.55, 3).yaw(b + i * Math.PI); p.quad(0, 1.2, -.05, o, -.75, 0, 0, 0, .1, BRASS, "alu", LIT); p.quad(0, 1.17, .05, o, -.75, 0, 0, 0, -.1, BRASS, "alu", LIT); p.cube(o, .38, 0, .19, 0xFFFFC040, "alu", LIT); }
    }

    /** What burns inside the upper vessel of the reactor, radius up to 3.4, and the magnet carriage that runs around it outside. */
    private static void plasma(Meshes.Pen p, double t) {
        int[] c = {0xFF4A66, 0xFFB05A, 0xFF2F80};
        // three braided streams, each a band of light that climbs and breathes
        for (int k = 0; k < 3; k++) for (int i = 0; i < 44; i++) {
            double u0 = i / 44.0, u1 = (i + 1) / 44.0, a0 = u0 * 9 + k * 2.094 + t * .035, a1 = u1 * 9 + k * 2.094 + t * .035, r0 = 2.35 + .7 * Math.sin(u0 * 12 - t * .06 + k), r1 = 2.35 + .7 * Math.sin(u1 * 12 - t * .06 + k), y0 = -6 + 12 * u0, y1 = -6 + 12 * u1, w = .34 + .22 * Math.sin(u0 * 20 - t * .14 + k * 2);
            double x = Math.cos(a0) * r0, z = Math.sin(a0) * r0; p.at(0, 0, 0); p.quad(x, y0 - w, z, Math.cos(a1) * r1 - x, y1 - y0, Math.sin(a1) * r1 - z, 0, 2 * w, 0, Meshes.alpha(c[k], .62 + .3 * Math.sin(u0 * 15 - t * .2)), null, HOLO);
        }
        // hot rings that run up the shaft
        for (int i = 0; i < 4; i++) { double u = (t * .006 + i / 4.0) % 1, f = Math.sin(u * Math.PI); p.at(0, -6 + 12 * u, 0).yaw(t * .03 + i); p.ring(1.5 + 1.7 * f, .12, .12, 20, Meshes.alpha(0xFFD0B0, .9 * f), null, HOLO, 0); }
        for (int i = 0; i < 26; i++) { double u = (t * .009 * (1 + i % 3 * .4) + i * .377) % 1, a = i * 2.4 + t * .05; p.at(Math.cos(a) * (1.9 + i % 4 * .45), -6 + 12 * u, Math.sin(a) * (1.9 + i % 4 * .45)).yaw(a).pitch(.7); p.cube(0, 0, 0, .1, 0xFFFFE2C8, null, GLOW); }
        // magnet carriage outside the glass
        double y = 3.6 * Math.sin(t * .011); p.at(0, y, 0).yaw(t * .008); p.ring(5.75, .5, .55, 32, -1, "titanium_panel", LIT, 0); p.ring(5.75, .56, .16, 32, 0xFFFF3D5C, null, GLOW, 4);
        for (int i = 0; i < 8; i++) { p.at(0, y, 0).yaw(t * .008 + i * Math.PI / 4); p.box(-.5, -.75, 5.3, .5, .75, 6.35, DARK, "panel_reactor", LIT); p.box(-.3, -.12, 5.05, .3, .12, 5.32, 0xFFFFE2C8, null, GLOW); }
        p.at(0, 0, 0); p.box(-.5, -.5, -.5, .5, .5, .5, 0xFFFFD8D0, null, GLOW);
    }

    private static final int[] BASE = {0xFFFF6FB5, 0xFF6FE8FF, 0xFFFFD36B, 0xFF9BFF8A};
    /** A strand of the ship's own archive, fourteen high: two backbones, thirty lettered rungs, and the reader ring that walks along them. */
    private static void helix(Meshes.Pen p, double t) {
        int n = 30; double r = 2.9, h = 13.4, step = .44, spin = t * .008, ry = 5.6 * Math.sin(t * .007), dy = h / (n - 1);
        for (int i = 0; i < n; i++) {
            double y = -h / 2 + i * dy, a = i * step + spin, near = Math.max(0, 1 - Math.abs(y - ry) / 1.1); int g = (i * 7 + i / 3) % 4;
            p.at(0, y, 0).yaw(-a);
            for (int s = -1; s <= 1; s += 2) {
                p.box(s * r - .27, -.27, -.27, s * r + .27, .27, .27, s < 0 ? 0xFFB05CFF : 0xFFE9D8FF, null, GLOW);
                double in = .16 + near * .9, x0 = s < 0 ? -r + .27 : in, x1 = s < 0 ? -in : r - .27; p.box(x0, -.1, -.1, x1, .1, .1, BASE[s < 0 ? g : g ^ 1], null, GLOW);
            }
            if (i == n - 1) continue;
            // backbone between this bead and the next
            double ch = 2 * r * Math.sin(step / 2), l = Math.hypot(ch, dy);
            for (int s = 0; s < 2; s++) { double b = a + step / 2 + s * Math.PI, m = r * Math.cos(step / 2); p.at(Math.cos(b) * m, y + dy / 2, Math.sin(b) * m).yaw(-b).pitch(Math.atan2(ch, dy)); p.box(-.13, -l / 2, -.13, .13, l / 2, .13, s == 0 ? 0xFFD9C2FF : 0xFFA98CE8, "ivory", LIT); }
        }
        p.at(0, ry, 0).yaw(-t * .012); p.ring(3.85, .34, .5, 28, -1, "ivory", LIT, 0); p.ring(3.85, .4, .12, 28, 0xFF7AF0FF, null, GLOW, 7);
        for (int i = 0; i < 16; i++) { p.at(0, ry, 0).yaw(i * Math.PI / 8); p.quad(-.6, 0, 3.6, 1.2, 0, 0, 0, 0, -2.9, Meshes.alpha(0x7AF0FF, .16 + .08 * Math.sin(t * .1 + i)), null, HOLO); }
        for (int i = 0; i < 14; i++) { double u = (t * .003 * (1 + i % 3 * .4) + i * .31) % 1, a = i * 2.1 - t * .006; p.at(Math.cos(a) * 1.7, -6.6 + 13 * u, Math.sin(a) * 1.7).yaw(t * .02 + i).pitch(.6); p.cube(0, 0, 0, .09, BASE[i % 4], null, GLOW); }
    }
}
