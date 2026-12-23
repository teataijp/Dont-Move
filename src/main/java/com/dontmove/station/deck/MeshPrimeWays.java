package com.dontmove.station.deck;

/** Moving set pieces of the boulevards. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshPrimeWays {
    private MeshPrimeWays() {}
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return switch (kind) { case "fountain" -> new double[]{5, 6, 9}; case "airship" -> new double[]{16, 4, 3}; default -> new double[]{16, 4, 4}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "fountain" -> fountain(p, t); case "airship" -> airship(p, t); default -> ribbon(p, t); } }
    private static int mix(int a, int b, double k) { k = Math.max(0, Math.min(1, k)); int o = 0xFF; for (int s = 16; s >= 0; s -= 8) o = o << 8 | (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k); return o; }

    // ------------------------------------------------------------------ fountain
    /** Host block two above the upper bowl; the basin is centred on the corner between four blocks. */
    private static void fountain(Meshes.Pen p, double t) {
        double ox = -.5, oz = .5, pool = -5.45, bowl = -1.45, breath = .5 + .5 * Math.sin(t * .025), top = 4.6 + 2.6 * breath;
        // the plume: crossed sheets that climb and thin out
        for (int i = 0; i < 6; i++) { p.at(ox, bowl, oz).yaw(i * Math.PI / 6 + t * .01); double h = top - bowl - i % 3 * .9; p.quad(-.28, 0, 0, .56, 0, 0, 0, h, 0, Meshes.alpha(0x8FE9FF, .2), null, HOLO); p.quad(-.09, 0, 0, .18, 0, 0, 0, h + .3, 0, Meshes.alpha(0xF2FFFF, .4), null, HOLO); }
        // drops ride up the plume and fall back in a crown
        for (int i = 0; i < 48; i++) {
            double k = (t * .013 + i * .618) % 1, a = i * 2.39996, r = 2.3 * k * k, y = bowl + (top - bowl) * 4 * Math.min(k, .5) * (1 - Math.min(k, .5)) - (k > .5 ? (top - bowl) * Math.pow((k - .5) * 2, 2) : 0), s = .05 + .05 * (1 - k);
            p.at(ox + Math.cos(a) * r, y, oz + Math.sin(a) * r).yaw(a); p.cube(0, 0, 0, s, Meshes.alpha(k < .5 ? 0xE8FEFF : 0x7FE0FF, .8), null, HOLO);
        }
        // sixteen arcs leap from the rim into the bowl, a wave running round them
        for (int j = 0; j < 16; j++) {
            double a = j * Math.PI / 8, lift = 2.6 + .9 * Math.sin(t * .06 + j * Math.PI / 4), px = 0, py = 0;
            for (int i = 0; i <= 9; i++) { double k = i / 9.0, r = 2.75 - 1.7 * k, y = pool + (bowl - pool) * k + lift * 4 * k * (1 - k) * .55; if (i > 0) { p.at(ox, 0, oz).yaw(a); double f = (t * .05 + i * .2 + j * .5) % 1; p.quad(-.045, py, px, .09, 0, 0, 0, y - py, r - px, Meshes.alpha(mix(0x4FC8F0, 0xFFFFFF, f), .65), null, HOLO); } px = r; py = y; }
        }
        // veil that spills over the edge of the bowl
        for (int j = 0; j < 28; j++) { double a = j * 2 * Math.PI / 28, f = .5 + .5 * Math.sin(t * .15 + j * 1.9); p.at(ox, bowl - .1, oz).yaw(a); p.quad(-.26, 0, 2.55, .52, 0, 0, 0, pool - bowl + .1, .12, Meshes.alpha(0x6FD8FF, .1 + .14 * f), null, HOLO); }
        for (int i = 0; i < 3; i++) { double k = (t * .012 + i / 3.0) % 1; p.at(ox, pool + .03, oz); p.ring(.8 + 2 * k, .07, .02, 20, Meshes.alpha(0xBFF4FF, .6 * (1 - k)), null, HOLO, 0); }
        // two counter-turning hoops of brass carry embers round the plume
        for (int s = -1; s <= 1; s += 2) {
            double y = 2.2 + s * .9 + .3 * Math.sin(t * .02 + s); p.at(ox, y, oz).roll(.16 * s).yaw(t * .012 * s); p.ring(2.1 + s * .35, .13, .1, 24, 0xFFE0A850, "alu", LIT, 0);
            for (int i = 0; i < 8; i++) { p.at(ox, y, oz).roll(.16 * s).yaw(t * .012 * s + i * Math.PI / 4); p.box(-.1, -.16, 2.0 + s * .35, .1, .16, 2.2 + s * .35, i % 2 == 0 ? 0xFFFF6A3C : 0xFFFFD38A, null, GLOW); }
        }
    }

    // ------------------------------------------------------------------ airship
    private static final double[] R = {.12, .62, .98, 1.18, 1.25, 1.2, 1.02, .72, .4, .14}, L = {4.2, 3.8, 3.1, 2.1, .8, -.6, -1.9, -3, -3.8, -4.3};
    /** Flies a slow oval above the exhibits. */
    private static void airship(Meshes.Pen p, double t) {
        double w = t * .0042, bx = 10.5 * Math.cos(w), bz = 3.1 * Math.sin(w), dx = -10.5 * Math.sin(w), dz = 3.1 * Math.cos(w), yaw = Math.atan2(dx, dz), y = -.55 + .12 * Math.sin(t * .03), ox = 0, oz = .5; int n = 12;
        p.at(ox + bx, y, oz + bz).yaw(yaw);
        for (int i = 0; i + 1 < R.length; i++) for (int j = 0; j < n; j++) {
            double a = j * 2 * Math.PI / n, b = a + 2 * Math.PI / n, c0 = Math.cos(a), s0 = Math.sin(a), c1 = Math.cos(b), s1 = Math.sin(b);
            // each facet is a parallelogram; the wider end sets its width so no gap shows
            double m = Math.max(R[i], R[i + 1]); boolean stripe = j == 0 || j == 6, gold = i == 1 || i == 7; int c = gold ? 0xFFE8B04C : stripe ? 0xFFD8603A : j % 2 == 0 ? 0xFFF4F1EA : 0xFFE2DFD8;
            double ex = (c1 - c0) * m, ey = (s1 - s0) * m, mx = (c0 + c1) / 2, my = (s0 + s1) / 2;
            p.quad(mx * R[i] - ex / 2, my * R[i] - ey / 2, L[i], ex, ey, 0, mx * (R[i + 1] - R[i]), my * (R[i + 1] - R[i]), L[i + 1] - L[i], c, "ivory", LIT);
        }
        for (int i = 0; i < 4; i++) { p.at(ox + bx, y, oz + bz).yaw(yaw).roll(i * Math.PI / 2 + Math.PI / 4); p.box(-.04, .35, -4.5, .04, 1.35, -3.3, 0xFFD8603A, "ivory", LIT); p.box(-.06, 1.3, -4.52, .06, 1.38, -3.28, 0xFFFFC46A, null, GLOW); }
        // gondola with lit windows, two engines with turning blades
        p.at(ox + bx, y, oz + bz).yaw(yaw); p.box(-.38, -1.75, -.9, .38, -1.2, 1.3, 0xFFB98A4A, "wood", LIT); p.box(-.4, -1.55, -.7, .4, -1.36, 1.1, 0xFFFFE2A0, null, GLOW); p.box(-.3, -1.85, -.7, .3, -1.75, 1.1, 0xFF6A7080, "titanium", LIT);
        for (int s = -1; s <= 1; s += 2) {
            p.at(ox + bx, y, oz + bz).yaw(yaw); p.box(s * 1.35 - .16, -.95, -1.7, s * 1.35 + .16, -.63, -.9, 0xFFE8B04C, "alu", LIT); p.box(s > 0 ? .6 : -1.3, -.83, -1.4, s > 0 ? 1.3 : -.6, -.75, -1.2, 0xFF6A7080, "alu", LIT);
            for (int i = 0; i < 3; i++) { p.at(ox + bx, y, oz + bz).yaw(yaw); double a = t * .5 + i * Math.PI / 3, c = Math.cos(a) * .42, q = Math.sin(a) * .42; p.quad(s * 1.35 - c - q * .12, -.79 - q + c * .12, -1.74 - i * .02, 2 * c, 2 * q, 0, q * .24, -c * .24, 0, 0xFFF4F1EA, "ivory", LIT); }
        }
        // a pennant of light trails behind on the same oval
        for (int i = 0; i < 26; i++) {
            double u = w - .47 - i * .022, v = u - .022, x0 = 10.5 * Math.cos(u), z0 = 3.1 * Math.sin(u), x1 = 10.5 * Math.cos(v), z1 = 3.1 * Math.sin(v), y0 = -.4 + .14 * Math.sin(t * .1 - i * .5), y1 = -.4 + .14 * Math.sin(t * .1 - (i + 1) * .5), h = .5 * (1 - i / 34.0);
            p.at(ox, y, oz); p.quad(x0, y0, z0, x1 - x0, y1 - y0, z1 - z0, 0, h, 0, i % 6 < 3 ? 0xFFD8603A : 0xFFF4F1EA, "white", LIT); p.quad(x0, y0 - .05, z0, x1 - x0, y1 - y0, z1 - z0, 0, .05, 0, 0xFFFFC46A, null, GLOW);
        }
    }

    // ------------------------------------------------------------------ ribbon
    /** Three strands of gold leaf wind along the avenue under the glass, with sparks running through them like ships on a chart. */
    private static void ribbon(Meshes.Pen p, double t) {
        int n = 96; double z0 = -14, l = 28;
        for (int k = 0; k < 3; k++) {
            double phase = k * 2 * Math.PI / 3; double[] o = null;
            for (int i = 0; i <= n; i++) {
                double u = i / (double) n, a = u * 5.2 + phase - t * .006, r = 1.65 + .35 * Math.sin(u * 7 + t * .01 + k), x = r * Math.cos(a), y = .8 + r * .58 * Math.sin(a), tilt = a * .5 + t * .008, w = (k == 0 ? .7 : .5) * Math.sin(Math.PI * Math.min(1, Math.min(u, 1 - u) * 9 + .08) / 2);
                double[] c = {x, y, z0 + l * u, Math.cos(tilt) * w, Math.sin(tilt) * w, Math.cos(tilt), Math.sin(tilt)};
                if (o != null) {
                    double shine = Math.pow(.5 + .5 * Math.sin(u * 40 - t * .09 + k * 2), 6); int gold = mix(k == 1 ? 0x2A5C86 : 0xB07A24, k == 1 ? 0x9FE4FF : 0xFFE9B0, .25 + .75 * shine); p.at(0, 0, 0);
                    p.quad(o[0] - o[3], o[1] - o[4], o[2], o[3] * 2, o[4] * 2, 0, c[0] - o[0] - (c[3] - o[3]), c[1] - o[1] - (c[4] - o[4]), c[2] - o[2], gold, "white", LIT);
                    for (int s = -1; s <= 1; s += 2) p.quad(o[0] + s * o[3], o[1] + s * o[4], o[2], s * .07 * o[5], s * .07 * o[6], 0, c[0] - o[0] - (c[3] - o[3]), c[1] - o[1] - (c[4] - o[4]), c[2] - o[2], k == 1 ? 0xFF8FE9FF : 0xFFFFD98A, null, GLOW);
                }
                o = c;
            }
            for (int i = 0; i < 9; i++) { double u = (t * .0011 + i / 9.0) % 1, a = u * 5.2 + phase - t * .006, r = 1.65 + .35 * Math.sin(u * 7 + t * .01 + k), s = .11 + .04 * Math.sin(t * .2 + i); p.at(r * Math.cos(a), .8 + r * .58 * Math.sin(a), z0 + l * u).yaw(t * .05 + i).roll(.785); p.cube(0, 0, 0, s, 0xFFFFF6DC, null, GLOW); }
        }
        // the wires it hangs from
        for (int i = 0; i < 8; i++) { double z = z0 + 1.5 + i * 3.57; for (int s = -1; s <= 1; s += 2) p.at(0, 0, 0).box(s * 1.2 - .012, 1, z - .012, s * 1.2 + .012, 3.4, z + .012, 0xFFA8B8CC, null, LIT); }
    }
}
