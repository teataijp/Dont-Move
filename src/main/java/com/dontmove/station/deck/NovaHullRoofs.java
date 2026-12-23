package com.dontmove.station.deck;

/** One landmark per room, in the room's colour. Hydroponics keeps its glass free; its sign is the branch of solar leaves in {@link NovaHullSpace}. */
final class NovaHullRoofs extends NovaHullPen {
    NovaHullRoofs(NovaHullPen o) { super(o); }
    void draw() { comms(); engineering(); reactor(); lab(); medical(); life(); cargo(); waste(); cafeteria(); lounge(); }

    /** A family of three dishes, each listening to another part of the sky, and a lattice mast with uneven yards. */
    private void comms() {
        int y = 80; double cx = 20.5, cz = -47;
        drum(cx, cz, 4.4, y + 1, y + 2, (a, b, c, r) -> b == y + 1 ? r > 3.4 ? "hull_dark" : "titanium" : r > 2.7 ? null : "hull"); drum(cx, cz, 1.7, y + 3, y + 7, (a, b, c, r) -> b == y + 5 ? "strip_comms" : "titanium_rib");
        dish(cx, 90, cz - 1, .35, .55, -.8, 9.2, "comms");
        for (double[] o : new double[][]{{28, -54, 84, .7, .5, -.5, 4.6}, {15, -40.5, 83, -.6, .7, -.3, 3.3}}) { drum(o[0], o[1], 1.2, y + 1, (int) o[2], (a, b, c, r) -> "titanium_rib"); dish(o[0], o[2] + 1.5, o[1], o[3], o[4], o[5], o[6], "comms"); }
        int mx = 31, mz = -42;
        for (int h = y + 1; h <= TOP; h++) { int w = h < 90 ? 2 : h < 101 ? 1 : 0; for (int i = -w; i <= w; i++) for (int j = -w; j <= w; j++) { boolean corner = Math.abs(i) == w && Math.abs(j) == w, edge = Math.max(Math.abs(i), Math.abs(j)) == w; if (w == 0 || corner || edge && mod(h, 4) == 0) set(mx + i, h, mz + j, h == TOP ? "strip_reactor" : corner && w > 0 && mod(h, 4) == 2 || w == 0 && mod(h, 3) == 0 ? "strip_comms" : "titanium"); } }
        int[][] yard = {{92, -2, 7}, {97, -6, 3}, {102, -1, 5}, {106, -3, 1}}; for (int[] o : yard) for (int i = o[1]; i <= o[2]; i++) add(mx + i, o[0], mz, i == o[1] || i == o[2] ? "lamp_cool" : "alu_slab");
        ringLights(mx, 88, mz, 5, 4); ringLights(mx, 100, mz, 5, 3);
    }

    /** Five stacks like organ pipes, tall in the bow and short aft, with a comb of radiators beside them. */
    private void engineering() {
        int y0 = 85; double[][] p = {{50, -39, 4.6, 110}, {53, -29, 4, 106}, {50.5, -20.5, 3.4, 101}, {53, -13, 2.9, 97}, {50.5, -6.5, 2.4, 93}};
        for (double[] o : p) {
            double R = o[2]; int top = (int) o[3];
            drum(o[0], o[1], R + 1.3, y0 + 1, y0 + 2, (x, y, z, r) -> r < R - 1 ? null : y == y0 + 1 ? r > R + .3 ? "hull_dark" : "titanium" : r > R + .4 ? null : "hull_dark");
            drum(o[0], o[1], R + .5, y0 + 3, top, (x, y, z, r) -> { int h = top - y; double w = h < 3 ? R + .5 : R - (h > 6 && mod(h, 11) > 1 ? .35 : 0); if (r > w) return null; if (r < w - 1.35) return y == top - 3 ? r < R * .45 ? "lamp_warm" : "hotplate" : null;
                return h == 0 ? "hull_dark" : h == 1 ? "titanium" : h == 2 ? "strip_engineering" : h < 6 ? "panel_engineering" : mod(h, 11) < 2 ? "titanium" : rib(x + .5 - o[0], z + .5 - o[1], 8, .2) < .5 ? "titanium_rib" : "hull"; });
            ringLights(o[0], 91, o[1], R + 3, 5); ringLights(o[0], top - 5, o[1], R + 3, 5); light(o[0], top - 1, o[1]);
        }
        for (int i = 0; i < 12; i++) { int z = -36 + i * 3, h = 2 + (int) Math.round(2.5 + 2.5 * Math.sin(i * .75)); for (int x = 59; x < 65; x++) for (int y = y0 + 1; y <= y0 + h; y++) add(x, y, z, y == y0 + 1 ? "titanium" : y == y0 + h ? "hull_dark" : x == 59 || x == 64 ? "strip_engineering" : (x + y) % 3 == 0 ? "hotplate" : "titanium_rib[axis=x]"); if (mod(i, 3) == 1) light(61.5, y0 + 8, z + 1.5); }
        for (int z = -36; z < -2; z++) add(57, y0 + 1, z, mod(z, 3) == 0 ? "greeble" : "panel_engineering");
        for (int i = 0; i + 1 < p.length; i++) { double[] a = p[i], b = p[i + 1]; double[][] c = curve(new double[]{a[0], 88.5, a[1] + a[2] - .5}, new double[]{(a[0] + b[0]) / 2, 90 - i * .5, (a[1] + b[1]) / 2}, new double[]{b[0], 88.5, b[1] - b[2] + .5}); sweep(c, s -> 1.1, (x, y, z, s, q, e) -> empty(x, y, z) ? "alu" : null); }
    }

    /** The broken crown: eight claws round a burning dome, every one higher than the last. */
    private void reactor() {
        double cx = 36, cz = 47.5; int y0 = 94;
        for (int x = 20; x < 52; x++) for (int z = 32; z < 63; z++) { double m = facet(x + .5 - cx, z + .5 - cz, 8, Math.PI / 8); if (m < 11.6 && zone(Frame.zone(x, z), "Reactor")) roof(x, z, m > 10.6 ? "titanium" : m > 9.6 ? "inlay_reactor" : mod((int) m, 3) == 0 ? "titanium_tile" : "hull_dark"); }
        drum(cx, cz, 9, y0 + 1, y0 + 1, (x, y, z, r) -> r > 8.1 ? "hazard" : "titanium");
        shell(cx, y0 + 1, cz, 8, 9.5, 8, 1.15, y0 + 2, (x, y, z, r) -> rib(x + .5 - cx, z + .5 - cz, 6, .3) < .6 ? "titanium" : y == y0 + 5 ? "strip_reactor" : "glass_reactor"); shell(cx, y0 + 1, cz, 5, 7, 5, 1.3, y0 + 2, (x, y, z, r) -> "reactor_core");
        for (int i = 0; i < 8; i++) {
            double a = -Math.PI * .62 + i * Math.PI / 4, c = Math.cos(a), s = Math.sin(a); int top = 98 + (int) Math.round(i * 1.72); double lean = (top - y0) / 16.0;
            for (int y = y0 + 1; y <= top; y++) { double k = (double) (y - y0) / 16, own = (double) (y - y0) / (top - y0), q = 11 + 2.4 * Math.sin(own * 2.4) - 5.2 * own * own * own, wide = 1.5 * (1 - own * .75); for (double e = 0; e < 3 * (1 - own * .7); e += .4) for (double u = -wide; u <= wide; u += .4) set((int) Math.floor(cx + c * (q + e) - s * u), y, (int) Math.floor(cz + s * (q + e) + c * u), y == top ? "lamp_warm" : y > top - 3 || y == y0 + 1 ? "hull_dark" : e < .3 ? "strip_reactor" : own > .55 ? "panel_reactor" : y == y0 + 4 ? "hull_dark" : "hull"); }
            light(cx + c * 9, y0 + 4, cz + s * 9); light(cx + c * 17, y0 + 4, cz + s * 17); if (lean > .6) light(cx + c * 16, top - 3, cz + s * 16);
        }
        light(cx, 105, cz);
    }

    /** Crystals broken through the roof: long six-sided prisms with glowing hearts, all leaning their own way. */
    private void lab() {
        double bx = 48, by = 79, bz = 5.5; double[][] p = {{.12, 1, -.1, 30, 4.6}, {.75, 1, -.45, 21, 3.4}, {-.7, 1, -.1, 18, 3.1}, {-.15, 1, .85, 16, 2.7}, {-.35, 1, -1.0, 14, 2.6}, {.9, 1, .25, 9, 2}};
        drum(bx, bz, 7.6, 81, 81, (x, y, z, r) -> { double w = 6.3 + 1.2 * Math.sin(deg(x + .5 - bx, z + .5 - bz) / 23.0); return r > w ? null : r > w - 1 ? "titanium" : mod(x * 5 + z * 3, 7) < 2 ? "strip_lab" : "greeble"; });
        for (int i = p.length - 1; i >= 0; i--) {
            double[] o = p[i]; double l = Math.sqrt(o[0] * o[0] + 1 + o[2] * o[2]), ax = o[0] / l, ay = 1 / l, az = o[2] / l, ux = ay, uy = -ax, m = Math.hypot(ux, uy); ux /= m; uy /= m; double wx = -az * uy, wy = az * ux, wz = ax * uy - ay * ux, L = o[3], R = o[4]; int n = (int) (L + R) + 1;
            for (int x = (int) bx - n; x <= bx + n; x++) for (int y = 81; y <= TOP; y++) for (int z = (int) bz - n; z <= bz + n; z++) {
                double a = x + .5 - bx, b = y + .5 - by, c = z + .5 - bz, u = a * ax + b * ay + c * az; if (u < 0 || u > L) continue; double v = a * ux + b * uy, w = a * wx + b * wy + c * wz, f = facet(v, w, 6, i), r = R * (u > L - R * 1.5 ? (L - u) / (R * 1.5) : .82 + .18 * u / L); if (f > r) continue;
                double turn = Math.atan2(w, v) - i, k = Math.abs(turn - Math.round(turn / (Math.PI / 3)) * Math.PI / 3) * Math.hypot(v, w); boolean edge = k < .55, skin = f > r - 1.1; String s = Math.hypot(v, w) < .9 ? "lamp_cool" : !skin ? null : u > L - 1.6 ? "lamp_cool" : edge ? "wall_lab" : u < 3 ? "panel_lab" : "glass_lab";
                set(x, y, z, s);
            }
            for (double u = 6; u < L; u += 6) { light(bx + ax * u + wx * (R + 1.6), by + ay * u + 1, bz + az * u + wz * (R + 1.6)); light(bx + ax * u - wx * (R + 1.6), by + ay * u, bz + az * u - wz * (R + 1.6)); }
        }
    }

    /** A heartbeat written in light on a long screen, and a garden for the convalescent in its lee. */
    private void medical() {
        int y0 = 79, z = -32; int[] beat = {4, 4, 4, 4, 5, 5, 4, 4, 3, 8, 11, 6, 1, 3, 4, 4, 6, 6, 5, 4, 4, 4};
        for (int x = 10; x < 32; x++) { int i = 31 - x, h = 13 - Math.abs(i - 10) / 4; for (int w = 0; w < 2; w++) for (int y = y0 + 1; y <= y0 + h; y++) set(x, y, z + w, y == y0 + 1 || y == y0 + h ? "titanium" : i == 0 || i == 21 ? "ivory" : "hull_dark");
            int a = beat[i], b = beat[Math.min(21, i + 1)], lo = Math.min(a, b), hi = Math.max(a, b); for (int w = 0; w < 2; w++) for (int y = lo; y <= Math.max(lo, hi - 1); y++) if (y0 + 1 + y < y0 + h) set(x, y0 + 1 + y, z + w, "lamp_cool"); if (mod(x, 5) == 2 && !sky(x, z + 2, x, z + 6)) for (int k = 0; k < 5; k++) add(x, y0 + 6 - k, z + 2 + k, "ivory_stairs[facing=north]"); if (mod(x, 6) == 0) { light(x, y0 + 7, z - 3); light(x, y0 + 9, z + 5); } }
        for (int x = 11; x < 31; x++) for (int q = -24; q < -17; q++) { double a = Math.hypot((x + .5 - 21) / 9.5, (q + .5 + 20.5) / 3.4); if (a > 1) continue; roof(x, q, "moss"); double path = Math.abs(q + .5 + 20.5 - 1.6 * Math.sin(x * .55)); add(x, y0 + 1, q, a > .82 ? "ivory_slab" : path < .9 ? null : mod(x * 5 + q * 3, 7) < 3 ? "leaves_green" : mod(x + q, 3) == 0 ? "leaves_magenta" : "fern"); if (path < .9 && a < .82) roof(x, q, "ivory_tile"); }
    }

    /** Three water drops of different size on legs, two of them joined. */
    private void life() {
        double[][] p = {{15.5, 5.5, 91, 6.7}, {24, 13.5, 87, 4.2}, {14, 16.5, 85.5, 2.9}};
        for (double[] o : p) { double cx = o[0], cz = o[1], cy = o[2], R = o[3];
            shell(cx, cy, cz, R, R, R, 1.2, 81, (x, y, z, r) -> { double h = (y + .5 - cy) / R; return h > .82 ? "hull_dark" : h > .62 ? "strip_life" : Math.abs(h) < .34 ? rib(x + .5 - cx, z + .5 - cz, 8, .2) < .55 ? "titanium" : "glass_life" : h > 0 ? "ivory" : h > -.55 ? "panel_life" : "ivory"; });
            shell(cx, cy, cz, R - 1.8, R - 1.8, R - 1.8, 1.2, 81, (x, y, z, r) -> y < cy + R * .3 ? mod(x + y * 2 + z, 5) == 0 ? "lamp_cool" : "coolant" : null);
            for (int i = 0; i < 5; i++) { double a = i * 2 * Math.PI / 5 + .4; bar(cx + Math.cos(a) * R * .95, 81, cz + Math.sin(a) * R * .95, cx + Math.cos(a) * R * .8, cy - R * .4, cz + Math.sin(a) * R * .8, .5, (x, y, z, k) -> "hull_dark"); } drum(cx, cz, 1, (int) (cy + R), (int) (cy + R) + 1, (x, y, z, r) -> "titanium");
            ringLights(cx, cy, cz, R + 2.4, 6); light(cx + 2, cy + R + 3, cz); light(cx, 83, cz - R - 1);
        }
        sweep(curve(new double[]{20, 88, 9}, new double[]{21, 87, 10.5}, new double[]{22, 87, 12}), s -> 1.2, (x, y, z, s, q, e) -> empty(x, y, z) ? "alu" : null);
        for (int z = 1; z < 18; z++) for (int i = 0; i < 2; i++) add(26 - i * 2, 81, z < 9 ? z : 99, mod(z, 4) == 0 ? "strip_life" : "titanium_rib[axis=z]");
    }

    /** Lashed containers in uneven stacks under a tower crane whose long jib swings a load out over the void. */
    private void cargo() {
        int y = 84; String[] c = {"yellow", "teal", "white", "rust"}; int[][] at = {{-21, 22, 1, 3, 0}, {-21, 26, 1, 1, 2}, {-20, 30, 1, 2, 1}, {-12, 29, 1, 2, 1}, {-5, 28, 1, 1, 3}, {2, 28, 1, 3, 2}, {9, 24, 0, 1, 0}, {13, 25, 1, 2, 1}, {14, 29, 1, 1, 3}};
        for (int[] o : at) for (int l = 0; l < o[3] && !sky(o[0], o[1], o[0] + (o[2] == 1 ? 5 : 2), o[1] + (o[2] == 1 ? 2 : 5)); l++) container(o[0], y + l * 2, o[1], o[2] == 1, c[mod(o[4] + l * 3, 4)]);
        int cx = -16, cz = 15; for (int h = y; h <= 107; h++) for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) { boolean corner = i != 1 && j != 1, edge = i != 1 || j != 1; if (corner || edge && mod(h, 5) == 0) add(cx + i, h, cz + j, corner && mod(h, 5) == 2 ? "strip_cargo" : h == y ? "hull_dark" : "panel_cargo"); }
        drum(cx + 1.5, cz + 1.5, 2.9, 100, 100, (a, b, q, r) -> r > 2 ? "hazard" : null); box(cx, 98, cz + 3, cx + 2, 100, cz + 4, "titanium"); box(cx, 99, cz + 4, cx + 2, 99, cz + 4, "glass_clear"); 
        for (int i = -11; i < 27; i++) { int z = cz + 1 + i; for (int j = 0; j < 3; j++) { if (j == 1) { if (mod(i, 3) == 0) add(cx + 1, 101, z, "titanium"); add(cx + 1, 103, z, mod(i, 6) == 0 ? "strip_cargo[axis=z]" : "hull_dark"); } else add(cx + j, 101, z, mod(i, 6) == 0 ? "hazard" : "panel_cargo"); } if (mod(i, 3) == 0) { add(cx, 102, z, "titanium"); add(cx + 2, 102, z, "titanium"); } }
        box(cx, 99, cz - 10, cx + 2, 100, cz - 7, "hull_dark"); bar(cx + 1.5, 107, cz + 2, cx + 1.5, 104, cz + 22, .5, (a, b, q, l) -> "alu"); bar(cx + 1.5, 107, cz + 1, cx + 1.5, 104, cz - 8, .5, (a, b, q, l) -> "alu"); set(cx + 1, 108, cz + 1, "strip_reactor");
        for (int h = 77; h < 101; h++) for (int j = 0; j < 2; j++) add(cx + j * 2, h, cz + 24, "cable"); box(cx - 2, 76, cz + 23, cx + 3, 76, cz + 25, "hazard"); container(cx - 2, 74, cz + 23, true, "yellow");
        for (int i = -8; i < 27; i += 8) { light(cx + 4, 102, cz + i); light(cx - 2, 98, cz + i); } light(cx, 77, cz + 28); light(cx, 71, cz + 24); light(cx + 5, 75, cz + 24);
        for (int h = 88; h < 108; h += 7) { light(cx - 2, h, cz + 1); light(cx + 5, h, cz + 1); }
    }

    /** Three ship's ventilators, each with its nose in another wind. */
    private void waste() {
        double[][] p = {{-4, 42, 95, 3, 0, -1}, {5, 41, 90, 2.4, 1, 0}, {-3, 50, 90, 2.1, -1, 0}, {7, 50, 93, 2.6, 0, 1}};
        for (double[] o : p) { double ax = o[4], az = o[5], R = o[3], y1 = o[2], bend = R + .5; int foot = 82;
            drum(o[0], o[1], R + 1, foot, foot, (x, y, z, r) -> "hull_dark");
            sweep(curve(new double[]{o[0], foot + 1, o[1]}, new double[]{o[0], y1 - bend, o[1]}, new double[]{o[0] + ax * bend * .3, y1 - bend * .3, o[1] + az * bend * .3}, new double[]{o[0] + ax * bend, y1, o[1] + az * bend}, new double[]{o[0] + ax * (bend + 3), y1, o[1] + az * (bend + 3)}), s -> s < .78 ? R : R + (s - .78) * 9, (x, y, z, s, q, e) -> {
                if (e > 1.2) return s > .7 && s < .76 ? "strip_waste" : null; double u = (x + .5 - o[0]) * ax + (z + .5 - o[1]) * az; if (s > .8) return u > bend + 1.7 ? "hull_dark" : "panel_waste"; int h = (int) (y1 - bend) - y; return h > 0 && mod(h, 5) == 0 ? "titanium" : h > 0 && mod(h, 5) == 3 ? "strip_waste" : "ivory"; });
            light(o[0] + ax * (R + 7), y1, o[1] + az * (R + 7)); light(o[0] - ax * (R + 2) + az * 2, y1 - 4, o[1] - az * (R + 2) + ax * 2); light(o[0] + az * (R + 2), y1 - 6, o[1] - ax * (R + 2)); light(o[0] + ax * (R + 1), y1, o[1] + az * (R + 1)); }
        for (int x = -7; x < 12; x++) add(x, 82, 37, mod(x, 4) == 0 ? "hazard" : "pipe_waste");
    }

    /** Somebody has started on the cake: three tiers with candles, one slice short. */
    private void cafeteria() {
        double cx = -36, cz = -35.5; int y0 = 80; double from = 255, to = 312;
        drum(cx, cz, 8.8, y0, y0, (x, y, z, r) -> r > 7.8 ? "titanium" : "ivory");
        double[][] tier = {{7.3, 81, 85}, {5.3, 86, 89}, {3.3, 90, 93}};
        for (int i = 0; i < 3; i++) { double R = tier[i][0]; int lo = (int) tier[i][1], hi = (int) tier[i][2], I = i;
            drum(cx, cz, R, lo, hi, (x, y, z, r) -> { double a = deg(x + .5 - cx, z + .5 - cz); boolean cut = a >= from && a < to && r > .6; if (cut || r > 1.6 && r < R - 1.05 && y < hi && (a < from - 22 && a > 0 || a > to + 22)) return null; int h = hi - y; boolean skin = r > R - 1.05, drip = skin && h == 1 && mod((int) a / 12, 2) == 0;
                return h == 0 || drip ? "ivory" : skin ? I == 1 ? "wall_reactor" : "wood" : mod(h, 2) == 1 ? "ivory" : I == 1 ? "leaves_magenta" : "wood_dark"; });
            for (int c = 0; c < 9 - i * 2; c++) { double a = c * 2 * Math.PI / (9 - i * 2) + .3; int g = deg(Math.cos(a), Math.sin(a)); if (g > from - 9 && g < to + 9 || i == 2 && c > 0) continue; double q = i == 2 ? 0 : R - .9; int x = (int) Math.floor(cx + Math.cos(a) * q), z = (int) Math.floor(cz + Math.sin(a) * q); if (!empty(x, hi + 1, z)) continue; add(x, hi + 1, z, i == 2 ? "strip_reactor" : "wall_command"); add(x, hi + 2, z, i == 2 ? "strip_reactor" : "lamp_warm"); if (i == 2) { add(x, hi + 3, z, "strip_reactor"); add(x, hi + 4, z, "lamp_warm"); } } }
        ringLights(cx, 85, cz, 9.6, 8); ringLights(cx, 91, cz, 6.6, 6); light(cx + 1.5, 84, cz - 5.5); light(cx, 98, cz + 1);
    }

    /** A gramophone: record, arm and a horn that flares out over the west side. */
    private void lounge() {
        double cx = -38, cz = 11; int y0 = 80;
        drum(cx, cz, 6.6, y0, y0 + 1, (x, y, z, r) -> y == y0 ? r > 5.6 ? "wood_dark" : "titanium" : r > 6 ? null : r < 1 ? "lamp_warm" : r < 2.3 ? "panel_lounge" : mod((int) (r * 2), 3) == 0 ? "hull_dark" : "rubber");
        drum(-31.5, 14, 2.2, y0, y0 + 3, (x, y, z, r) -> y == y0 + 2 ? "strip_lounge" : "wood_dark");
        double[][] c = curve(new double[]{-31.5, 84, 14}, new double[]{-32, 89, 14.5}, new double[]{-36, 92.5, 15}, new double[]{-41, 94.5, 15.5}, new double[]{-45.5, 98, 17});
        sweep(c, s -> .9 + .9 * s + 6 * Math.pow(s, 3.2), (x, y, z, s, q, e) -> e > 1.2 ? s > .3 && s < .42 ? "lamp_warm" : null : s > .975 ? "wall_command" : e < 1.2 && mod((int) Math.round(s * 100), 11) == 0 && s > .5 ? "strip_lounge" : s < .3 ? "wall_command" : mod(deg(x + .5 - c[Math.min(c.length - 1, (int) (s * c.length))][0] * .7 - (y + .5) * .3, z + .5), 2) == 0 ? "wall_lounge" : "panel_lounge");
        light(-49, 99, 17); light(-46, 97, 17); light(-40, 88, 15); light(-38, 98, 10); light(-38, 98, 21); light(-33, 92, 9); light(-42, 86, 17); ringLights(cx, 84, cz, 7, 5);
    }
}
