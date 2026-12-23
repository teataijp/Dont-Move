package com.dontmove.station.deck;

/** Moving set pieces of the bow. t is the machine clock in ticks; everything is a pure function of it. */
final class MeshBow {
    private static final int LIT = Meshes.LIT, GLOW = Meshes.GLOW, HOLO = Meshes.HOLO;
    private static final double TAU = Math.PI * 2;
    private MeshBow() {}
    static double[] bounds(String kind) { return switch (kind) { case "helm" -> new double[]{4, 3, 3}; case "mast" -> new double[]{3, 7, 6}; default -> new double[]{2, 5, 5}; }; }
    static void build(String kind, Meshes.Pen p, double t) { switch (kind) { case "helm" -> helm(p, t); case "mast" -> mast(p, t); case "jelly" -> jelly(p, t); default -> {} } }

    /** Bar from a to b with a square section, in the pen's current base position. */
    private static void bar(Meshes.Pen p, double ax, double ay, double az, double bx, double by, double bz, double w, int c, String tex, int mode) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, l = Math.sqrt(dx * dx + dy * dy + dz * dz), sx, sy, sz; if (l < 1e-6) return;
        if (Math.abs(dy) > .9 * l) { sx = w; sy = 0; sz = 0; } else { double h = Math.hypot(dx, dz); sx = -dz / h * w; sy = 0; sz = dx / h * w; }
        double ux = (dy * sz - dz * sy) / l, uy = (dz * sx - dx * sz) / l, uz = (dx * sy - dy * sx) / l;
        for (int i = 0; i < 4; i++) {
            double c0 = i == 0 || i == 3 ? .5 : -.5, c1 = i < 2 ? .5 : -.5, d0 = i == 0 ? -1 : i == 2 ? 1 : 0, d1 = i == 1 ? -1 : i == 3 ? 1 : 0;
            p.quad(ax + sx * c0 + ux * c1, ay + sy * c0 + uy * c1, az + sz * c0 + uz * c1, dx, dy, dz, sx * d0 + ux * d1, sy * d0 + uy * d1, sz * d0 + uz * d1, c, tex, mode);
        }
    }

    // ---- helm: chart table with a scrolling relief of the void, the vessel on her course and the great wheel
    private static double relief(double x, double z) { return .13 * Math.sin(x * 2.9 + 1.2) * Math.cos(z * 2.1) + .09 * Math.sin(x * 4.7 + z * 3.3) + .05 * Math.cos(z * 7.1 - x * 2); }
    private static void helm(Meshes.Pen p, double t) {
        double bx = .5, by = -1.5, bz = .5; int brass = 0xFFD9A94A, gold = 0xFFFFC860;
        p.at(bx, by, bz);
        p.box(-1.15, 0, -1.15, 1.15, .1, 1.15, -1, "titanium_panel", LIT); p.box(-1.02, .1, -1.02, 1.02, .14, 1.02, 0xFF0C1020, null, GLOW);
        for (int s = -1; s <= 1; s += 2) { p.box(-1.2, .1, s * 1.11 - .09, 1.2, .24, s * 1.11 + .09, brass, "alu", LIT); p.box(s * 1.11 - .09, .1, -1.02, s * 1.11 + .09, .24, 1.02, brass, "alu", LIT); p.box(-1.0, .24, s * 1.11 - .02, 1.0, .26, s * 1.11 + .02, gold, null, GLOW); p.box(s * 1.11 - .02, .24, -1.0, s * 1.11 + .02, .26, 1.0, gold, null, GLOW); }
        // projection frustum
        for (int i = 0; i < 4; i++) { p.at(bx, by, bz).yaw(i * Math.PI / 2); p.quad(-1, .2, 1, 2, 0, 0, 0, .62, .72, Meshes.alpha(0xFFB040, .06), null, HOLO); }
        // relief grid drifts aft under the ship; lines fade towards the rim
        int n = 22; double r = 1.7, st = 2 * r / n, run = t * .004, h0 = 1.0; p.at(bx, by, bz);
        double shift = (run / st - Math.floor(run / st)) * st; double base = Math.floor(run / st) * st;
        for (int i = 0; i <= n; i++) for (int j = 0; j < n; j++) {
            double x = -r + i * st, z = -r + j * st + shift, z2 = z + st, w = z - shift - base, a = Math.max(0, 1 - Math.pow(Math.max(Math.abs(x), Math.abs(z + st / 2)) / (r + .1), 3)), y0 = h0 + relief(x, w), y1 = h0 + relief(x, w + st);
            p.quad(x - .009, y0, z, .018, 0, 0, 0, y1 - y0, st, Meshes.alpha(y0 > h0 + .08 ? 0xFFE9A8 : y0 < h0 - .08 ? 0xC05A18 : 0xFFA63A, .75 * a), null, HOLO);
            double X = -r + j * st, Z = -r + i * st + shift, W = Z - shift - base; if (Z > r) continue; double b0 = h0 + relief(X, W), b1 = h0 + relief(X + st, W), b = Math.max(0, 1 - Math.pow(Math.max(Math.abs(X + st / 2), Math.abs(Z)) / (r + .1), 3));
            p.quad(X, b0, Z - .009, st, b1 - b0, 0, 0, 0, .018, Meshes.alpha(b0 > h0 + .08 ? 0xFFE9A8 : 0xE8862A, .5 * b), null, HOLO);
        }
        // course ahead, waypoints
        for (int i = 0; i < 12; i++) { double z = -.35 - ((i * .12 + 1 - t * .006 % .12) % 1.44), x = .32 * Math.sin(z * 2.2 + t * .004) * -z; p.at(bx + x, by + 1.42, bz + z); p.cube(0, 0, 0, .018, Meshes.alpha(0xBFF4FF, .9), null, HOLO); }
        for (int i = 0; i < 3; i++) { double z = 1.5 - ((t * .004 + i * 1.02) % 3.06), x = new double[]{-1.05, .95, -.55}[i]; if (Math.abs(z) > 1.5) continue; p.at(bx + x, by + 1.42 + .03 * Math.sin(t * .06 + i), bz + z).yaw(t * .03).roll(.785); p.cube(0, 0, 0, .055, i == 1 ? 0xFFFF6A4A : 0xFF7FE8FF, null, GLOW); p.at(bx + x, by + 1.0, bz + z); p.box(-.006, 0, -.006, .006, .36, .006, Meshes.alpha(0xFFE0A0, .7), null, HOLO); }
        // the vessel: hull, three decks of light, engines
        p.at(bx, by + 1.44 + .02 * Math.sin(t * .03), bz + .05).yaw(.06 * Math.sin(t * .012)).roll(.05 * Math.sin(t * .012 + .8));
        p.box(-.1, -.035, -.25, .1, .05, .3, -1, "ivory", LIT); p.box(-.055, -.03, -.36, .055, .04, -.25, -1, "ivory", LIT); p.box(-.025, -.02, -.43, .025, .025, -.36, -1, "ivory", LIT); p.box(-.24, -.025, -.05, -.1, .03, .2, 0xFFD9DEE8, "ivory", LIT); p.box(.1, -.025, -.05, .24, .03, .2, 0xFFD9DEE8, "ivory", LIT);
        p.box(-.05, .05, -.1, .05, .1, .16, 0xFF3FE0F4, null, GLOW); p.box(-.08, -.02, .3, -.03, .03, .34, 0xFF6FD8FF, null, GLOW); p.box(.03, -.02, .3, .08, .03, .34, 0xFF6FD8FF, null, GLOW);
        double fl = .22 + .06 * Math.sin(t * .9); p.box(-.07, -.01, .34, -.04, .02, .34 + fl, Meshes.alpha(0x6FD8FF, .7), null, HOLO); p.box(.04, -.01, .34, .07, .02, .34 + fl, Meshes.alpha(0x6FD8FF, .7), null, HOLO);
        // two tilted heading rings
        p.at(bx, by + 1.44, bz + .05).roll(.32 * Math.sin(t * .011)).pitch(.25 * Math.cos(t * .009)).yaw(t * .01); p.ring(.62, .02, .02, 32, 0xFFFFD36B, null, GLOW, 4); p.at(bx, by + 1.44, bz + .05).pitch(1.5708).roll(-t * .008); p.ring(.72, .012, .012, 32, Meshes.alpha(0x9AF6FF, .7), null, HOLO, 2);
        // wheel on its post, facing the thrones
        double turn = .55 * Math.sin(t * .012) + .2 * Math.sin(t * .031), wz = bz + 1.42, wy = by + .62;
        p.at(bx, by, wz); p.box(-.1, -.95, -.2, .1, .5, -.06, -1, "titanium_rib", LIT); p.box(-.2, -1, -.3, .2, -.86, .1, brass, "alu", LIT); p.box(-.07, .52, -.34, .07, .7, 0, brass, "alu", LIT);
        p.at(bx, wy, wz).roll(turn).pitch(1.5708); p.ring(.5, .07, .06, 24, 0xFFB9793A, "wood", LIT, 0); p.ring(.5, .025, .12, 20, brass, "alu", LIT, 0); p.ring(.16, .06, .1, 12, brass, "alu", LIT, 0);
        for (int i = 0; i < 8; i++) { p.at(bx, wy, wz).roll(turn + i * Math.PI / 4); p.box(-.022, .1, -.022, .022, .48, .022, 0xFFB9793A, "wood", LIT); p.box(-.03, .52, -.055, .03, .7, .055, i == 0 ? 0xFFFFD36B : 0xFF8A5628, i == 0 ? null : "wood", i == 0 ? GLOW : LIT); }
        p.at(bx, wy, wz); p.box(-.09, -.09, -.07, .09, .09, .08, gold, null, GLOW);
    }

    // ---- mast: lattice transmitter with a turning head and pulses climbing the feed line
    private static void mast(Meshes.Pen p, double t) {
        double y0 = -5.5, y1 = 4.4; int seg = 9; double[] w = new double[seg + 1], y = new double[seg + 1];
        for (int i = 0; i <= seg; i++) { double k = (double) i / seg; w[i] = .92 - .66 * Math.pow(k, .8); y[i] = y0 + (y1 - y0) * k; }
        p.at(0, 0, 0); p.box(-1.1, y0, -1.1, 1.1, y0 + .2, 1.1, -1, "titanium_panel", LIT);
        for (int i = 0; i < seg; i++) {
            double a = w[i], b = w[i + 1]; int c = i % 2 == 0 ? 0xFFE8EEF8 : 0xFF2F7BFF;
            for (int s = 0; s < 4; s++) {
                p.at(0, 0, 0).yaw(s * Math.PI / 2);
                bar(p, a, y[i], a, b, y[i + 1], b, .13, c, "alu", LIT); bar(p, -b, y[i + 1] + .03 + (s & 1) * .02, b, b, y[i + 1] + .03 + (s & 1) * .02, b, .07, 0xFFC4CCDA, "alu", LIT);
                if ((i + s) % 2 == 0) bar(p, -a, y[i], a, b, y[i + 1], b, .05, 0xFFAAB4C6, "alu", LIT); else bar(p, a, y[i], a, -b, y[i + 1], b, .05, 0xFFAAB4C6, "alu", LIT);
            }
        }
        // glowing feed line and climbing pulses
        p.at(0, 0, 0); p.box(-.05, y0 + .2, -.05, .05, y1, .05, 0xFF2F7BFF, null, GLOW);
        for (int i = 0; i < 4; i++) { double k = (t * .011 + i * .25) % 1, yy = y0 + .3 + k * (y1 - y0 - .4), r = .62 - .42 * k; p.at(0, yy, 0).yaw(t * .02); p.ring(r, .05, .09, 16, 0xFFBFE6FF, null, GLOW, 0); p.cube(0, 0, 0, .13, 0xFFFFFFFF, null, GLOW); }
        // turning head: three white sector panels and a counter-turning halo
        for (int i = 0; i < 3; i++) {
            p.at(0, 1.1, 0).yaw(t * .016 + i * TAU / 3); p.box(-.33, -1.0, 1.02, .33, 1.0, 1.2, -1, "ivory", LIT); p.box(-.24, -.86, 1.2, .24, .86, 1.23, 0xFFD5E2F4, "alu_panel", LIT); p.box(-.03, -.8, 1.23, .03, .8, 1.25, 0xFF35E6FF, null, GLOW);
            p.box(-.05, .5, .3, .05, .6, 1.02, -1, "titanium", LIT); p.box(-.05, -.6, .3, .05, -.5, 1.02, -1, "titanium", LIT);
        }
        p.at(0, 1.1, 0).yaw(-t * .01); p.ring(1.55, .06, .06, 36, 0xFF2F7BFF, null, GLOW, 4); p.at(0, 1.75, 0).yaw(t * .013); p.ring(.62, .12, .12, 16, -1, "titanium_panel", LIT, 0);
        // microwave drums on the lower lattice, each trimmed by hand
        double[][] d = {{-1.6, .5, .42}, {-2.53, 2.3, .34}, {-.9, 3.9, .3}, {-3.0, 4.6, .38}};
        for (double[] q : d) { p.at(0, q[0], 0).yaw(q[1] + .08 * Math.sin(t * .01 + q[1])); p.box(-.05, -.05, .3, .05, .05, .85, -1, "titanium", LIT); p.at(0, q[0], 0).yaw(q[1] + .08 * Math.sin(t * .01 + q[1])); p.tx += p.m02 * .98; p.tz += p.m22 * .98; p.pitch(1.5708); p.ring(q[2] * .82, q[2] * .5, .3, 14, -1, "ivory", LIT, 0); p.box(-q[2] * .62, -.03, -q[2] * .62, q[2] * .62, .03, q[2] * .62, 0xFFCAD6E8, "ivory", LIT); p.cube(0, .1, 0, .07, 0xFF5CD8FF, null, GLOW); }
        // call going out: thin shells widening from the head
        for (int i = 0; i < 3; i++) { double k = (t * .009 + i / 3.0) % 1; p.at(0, 1.1, 0); p.ring(1.3 + 1.4 * k, .03, .5 * (1 - k) + .05, 36, Meshes.alpha(0x5CB4FF, .5 * (1 - k) * Math.min(1, k * 6)), null, HOLO, 0); }
        int red = t % 40 < 8 ? 0xFFFF5040 : 0xFF5A1A18; p.at(0, 3.2, 0); for (int s = -1; s <= 1; s += 2) p.box(s * .5 - .07, -.07, -.07, s * .5 + .07, .07, .07, red, null, GLOW);
    }

    // ---- jelly: three moon jellies rising and sinking in a glass column
    private static void jelly(Meshes.Pen p, double t) {
        // light shafts and bubbles
        for (int i = 0; i < 6; i++) { p.at(0, -3.4, 0).yaw(i * Math.PI / 3 + t * .003); p.quad(-.3, 0, .5, .6, 0, 0, 0, 5.8, .5, Meshes.alpha(i % 2 == 0 ? 0x7A66FF : 0x35A6FF, .07 + .03 * Math.sin(t * .02 + i)), null, HOLO); }
        for (int i = 0; i < 26; i++) { double k = (t * .004 * (1 + i % 4 * .35) + i * .37) % 1, a = i * 2.4, r = .4 + .85 * ((i * .618) % 1); p.at(Math.cos(a) * r + .06 * Math.sin(t * .07 + i), -3.4 + k * 5.8, Math.sin(a) * r); p.cube(0, 0, 0, .025 + i % 3 * .012, Meshes.alpha(0xD8D0FF, .8 * Math.min(1, (1 - k) * 5)), null, HOLO); }
        int[] c = {0xFF6FD8, 0x8F7BFF, 0x4FE0FF};
        for (int i = 0; i < 3; i++) {
            double beat = t * .055 + i * 2.1, pulse = Math.sin(beat), size = new double[]{.72, .52, .42}[i], a = t * .0045 + i * 2.094, rad = i == 0 ? .3 : .62;
            double x = Math.cos(a) * rad, z = Math.sin(a) * rad, y = new double[]{.55, -1.35, 1.35}[i] + .55 * Math.sin(t * .008 + i * 2) + .06 * Math.sin(beat - .6), wide = size * (1 + .16 * pulse), tall = size * (.8 - .14 * pulse);
            double tilt = .16 * Math.sin(t * .007 + i);
            int m = 16, k = 5;
            for (int u = 0; u < m; u++) for (int v = 0; v < k; v++) {
                double b0 = u * TAU / m, b1 = b0 + TAU / m, e0 = v * Math.PI / 2 / k, e1 = (v + 1) * Math.PI / 2 / k, r0 = Math.sin(e0) * wide, r1 = Math.sin(e1) * wide, h0 = Math.cos(e0) * tall, h1 = Math.cos(e1) * tall;
                p.at(x, y, z).roll(tilt); p.quad(Math.cos(b0) * r1, h1, Math.sin(b0) * r1, (Math.cos(b1) - Math.cos(b0)) * r1, 0, (Math.sin(b1) - Math.sin(b0)) * r1, Math.cos(b0) * (r0 - r1), h0 - h1, Math.sin(b0) * (r0 - r1), Meshes.alpha(c[i], u % 2 == 0 ? .5 : .3), null, HOLO);
            }
            p.at(x, y, z).roll(tilt); p.ring(wide, .035, .05, 16, 0xFF000000 | mix(c[i]), null, GLOW, 0); p.at(x, y + tall * .35, z).roll(tilt).yaw(.4); for (int q = 0; q < 4; q++) { p.yaw(Math.PI / 2); p.box(wide * .2, -.03, -.05, wide * .48, .05, .05, 0xFF000000 | mix(c[i]), null, GLOW); }
            // trailing arms: ribbons with a travelling bend
            int arms = 10; for (int q = 0; q < arms; q++) {
                double b = q * TAU / arms, rr = q % 2 == 0 ? wide * .9 : wide * .3; int len = q % 2 == 0 ? 9 : 7; double step = size * (q % 2 == 0 ? .26 : .3), lx = 0, w = q % 2 == 0 ? .022 : .055;
                for (int s = 0; s < len; s++) {
                    double nx = .13 * (s + 1) * .32 * Math.sin(beat * .8 - (s + 1) * .55 + q) - (rr * .06 * (s + 1)) * (q % 2 == 0 ? 1 : .4);
                    p.at(x, y, z).roll(tilt).yaw(b); p.quad(rr + lx, -s * step, -w, 0, 0, 2 * w, nx - lx, -step, 0, Meshes.alpha(q % 2 == 0 ? c[i] : mix(c[i]), .85 * (1 - s / (len + .5))), null, HOLO); lx = nx;
                }
            }
        }
        p.at(0, -3.45, 0); p.ring(1.2, .06, .06, 24, 0xFF7A66FF, null, GLOW, 3); p.at(0, 2.42, 0); p.ring(1.2, .06, .06, 24, 0xFF7A66FF, null, GLOW, 3);
    }
    private static int mix(int c) { return ((c >> 16 & 255) + 255 >> 1) << 16 | ((c >> 8 & 255) + 255 >> 1) << 8 | (c & 255) + 255 >> 1; }
}
