package com.dontmove.station.deck;

/**
 * Moving set pieces outside Asterion Prime. t is the machine clock in ticks; everything must be a pure function of it.
 * Facing south the beacon is the crown of light over the hall, in any other direction the gyroscope in the north-east court.
 */
final class MeshPrimeHull {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    private MeshPrimeHull() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return kind.equals("sails") ? new double[]{9, 2, 19} : new double[]{9.5, 2, 18}; }
    static void build(String kind, Meshes.Pen p, double t) { if (kind.equals("sails")) sails(p, t); else if (p.q == 0) crown(p, t); else gyroscope(p, t); }

    /** A turning lamp under three rising haloes, with a crown of rays. The ship's axis lies half a block off the host. */
    private static void crown(Meshes.Pen p, double t) {
        double ox = -.5, oz = -.5; p.at(ox, 0, oz); p.box(-.9, .5, -.9, .9, 1.1, .9, -1, "titanium_panel", LIT); p.box(-.35, 1.1, -.35, .35, 2.6, .35, -1, "alu", LIT);
        for (int i = 0; i < 2; i++) { p.at(ox, 4.2, oz).yaw(t * .02 * (i * 2 - 1)).pitch(.785 * i).roll(.6 * i); p.cube(0, 0, 0, 1.05, i == 0 ? 0xFFFFF0C0 : 0xFFFFD36B, null, GLOW); }
        for (int k = 0; k < 3; k++) { double y = 4.2 + k * 3.6 + .35 * Math.sin(t * .02 + k * 1.4), r = 7.4 - k * 1.7; p.at(ox, y, oz).yaw(t * .004 * (k % 2 == 0 ? 1 : -1)).roll(.05 * Math.sin(t * .013 + k)); p.ring(r, .42, .3, 36, -1, "ivory", LIT, 0); p.ring(r, .16, .36, 36, k == 1 ? 0xFF35E6FF : 0xFFFFC95A, null, GLOW, k == 1 ? 3 : 0); }
        for (int i = 0; i < 12; i++) { double h = i % 2 == 0 ? 3.4 : 2.1; p.at(ox, 4.2 + .35 * Math.sin(t * .02), oz).yaw(t * .004).roll(.05 * Math.sin(t * .013)).yaw(i * Math.PI / 6); /* rides on the lowest halo */ p.box(-.13, 0, 7.27, .13, h, 7.53, 0xFFFFE3A0, null, GLOW); p.quad(-.5, h, 7.4, 1, 0, 0, 0, 2.6, 0, Meshes.alpha(0xFFC95A, .16), null, HOLO); }
        for (int i = 0; i < 4; i++) { p.at(ox, 4.2, oz).yaw(i * Math.PI / 2 + t * .025); p.quad(-.3, 0, .8, .6, 0, 0, .8, 1.2, 8, Meshes.alpha(0xFFF0C0, .2), null, HOLO); p.quad(0, -.3, .8, 0, .6, 0, 0, .8, 8, Meshes.alpha(0xFFF0C0, .2), null, HOLO); }
        for (int i = 0; i < 6; i++) { p.at(ox, 4.2, oz).yaw(i * Math.PI / 6); p.quad(-.55, 0, 0, 1.1, 0, 0, 0, 13.3, 0, Meshes.alpha(0xFFE3A0, .1 + .03 * Math.sin(t * .05)), null, HOLO); }
    }

    /** Three gimbal rings round a caged star, on a short stem. */
    private static void gyroscope(Meshes.Pen p, double t) {
        double cy = 8.2, o = p.q == 1 ? .5 : 0; int[] c = {0xFF4F8CFF, 0xFFFFC95A, 0xFF35E6FF}; double[] R = {8.4, 7.1, 5.8};
        p.at(0, 0, 0); p.box(-.4, -.5, -.4, .4, .3, .4, -1, "titanium_panel", LIT);
        for (int k = 0; k < 3; k++) { p.at(0, cy, 0).pitch(Math.PI / 2); if (k > 0) p.roll(.7 * k + t * .006); if (k > 0) p.yaw(0).pitch(t * (.011 + k * .004)); if (k > 1) p.roll(t * .009); p.ring(R[k], .55, .55, 32, -1, k == 1 ? "ivory" : "titanium_panel", LIT, 0); p.ring(R[k], .2, .62, 32, c[k], null, GLOW, k == 0 ? 4 : 0); }
        for (int i = 0; i < 3; i++) { p.at(0, cy, 0).yaw(t * .013 * (i - 1.2)).pitch(i * .785 + t * .008).roll(i * .5); p.cube(0, 0, 0, 1.35 - i * .12, i == 0 ? 0xFFEAF4FF : i == 1 ? 0xFF8FC0FF : 0xFFFFE3A0, null, GLOW); }
        for (int i = 0; i < 8; i++) { p.at(0, cy, 0).yaw(i * Math.PI / 4 - t * .004).pitch(.5 * Math.sin(i * 2.1)); p.quad(-.2, 0, 1.6, .4, 0, 0, 0, 0, 3.4, Meshes.alpha(0x8FC0FF, .3), null, HOLO); }
    }

    /** A spinnaker of golden film, bellied forward and breathing; light runs up its seams. */
    private static double belly(double u, double v, double t) { return -(3.2 * Math.sin(Math.PI * (.12 + .8 * v)) * Math.cos(u * 1.45) + .22 * Math.sin(t * .04 + v * 7 + u * 2)); }
    private static double half(double v) { return 6.8 - 2.6 * v * v; }
    private static void sails(Meshes.Pen p, double t) {
        int nu = 10, nv = 14; double H = 18; p.at(0, .4, 0);
        for (int i = 0; i < nu; i++) for (int j = 0; j < nv; j++) {
            double u0 = i * 2.0 / nu - 1, u1 = u0 + 2.0 / nu, v0 = (double) j / nv, v1 = v0 + 1.0 / nv, x0 = u0 * half(v0), x1 = u1 * half(v0), z0 = belly(u0, v0, t), dz = belly(u1, v0, t) - z0, ez = belly(u0, v1, t) - z0, dx = u0 * half(v1) - x0; boolean seam = i == nu / 2 || i == 0 || i == nu - 1;
            double run = Math.pow(Math.max(0, Math.sin(v0 * 9 - t * .05)), 6); int c = (i + j) % 2 == 0 ? 0xFFFFD98A : 0xFFF0C060;
            p.quad(x0, v0 * H, z0, x1 - x0, 0, dz, dx, H / nv, ez, c, "wall_command", LIT); p.quad(x0, v0 * H, z0 - .04, x1 - x0, 0, dz, dx, H / nv, ez, Meshes.alpha(0xFFB040, .16 + .3 * run), null, HOLO);
            p.quad(x0, v0 * H, z0 - .08, .1, 0, 0, dx, H / nv, ez, Meshes.alpha(0xFFE9B0, .5 + .5 * run), null, HOLO); if (j % 3 == 0) p.quad(x0, v0 * H, z0 - .08, x1 - x0, 0, dz, 0, .12, 0, Meshes.alpha(0xFFE9B0, .6), null, HOLO);
        }
        for (int s = -1; s <= 1; s += 2) { p.at(0, .4, 0); double z = belly(s, 0, t); p.box(s * 6.8 - .12, -.3, Math.min(z, 0) - .1, s * 6.8 + .12, -.1, 1, 0xFFFFE3A0, "alu", LIT); }
    }
}
