package com.dontmove.station.deck;

/** One landmark per pavilion, in the room's colour. The glazed roof of Hydroponics is a landmark already. */
final class PrimeHullRoofs extends PrimeHullPen {
    PrimeHullRoofs(PrimeHullPen o) { super(o); }
    void draw() { lounge(); comms(); medical(); cafeteria(); engineering(); reactor(); life(); waste(); cargo(); lab(); }

    /** A lotus of violet glass, two rows of petals round a glowing bud. */
    private void lounge() {
        double cx = -56, cz = -57; int y0 = 83;
        drum(cx, cz, 14, y0, y0, (x, y, z, r) -> r > 13 ? "hull_dark" : r > 12 ? mod(deg(x + .5 - cx, z + .5 - cz), 20) < 8 ? "strip_lounge" : "titanium" : r > 6 ? mod(x + z, 2) == 0 ? "inlay_lounge" : "panel_lounge" : "titanium");
        for (int row = 0; row < 2; row++) for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + (row == 0 ? Math.PI / 8 : 0), c = Math.cos(a), s = Math.sin(a), len = row == 0 ? 13 : 17;
            for (double v = 0; v <= 1; v += .012) {
                double r = row == 0 ? 6 + 7.5 * Math.pow(v, .75) : 4.6 + 4.2 * Math.sin(v * 2.2), y = y0 + 1 + (row == 0 ? 11 * Math.pow(v, 1.15) : len * v), w = (row == 0 ? 4.2 : 3.4) * Math.sin(Math.PI * (.16 + .84 * v));
                for (double u = -w; u <= w; u += .3) { double e = r - u * u * .07; int X = (int) Math.floor(cx + c * e - s * u), Z = (int) Math.floor(cz + s * e + c * u), Y = (int) Math.floor(y); boolean edge = w - Math.abs(u) < .75 || v > .95; Spec old = get(X, Y, Z);
                    if (edge) set(X, Y, Z, v > .93 ? "lamp_cool" : "wall_lounge"); else if (old == null || old.def == null) set(X, Y, Z, Math.abs(u) < .4 ? "strip_lounge" : "glass_lounge"); }
            }
            light(cx + c * 16, y0 + 5, cz + s * 16); light(cx + c * 9, y0 + 3, cz + s * 9);
        }
        drum(cx, cz, 2.7, y0 + 1, y0 + 12, (x, y, z, r) -> y > y0 + 9 && r > 1.6 ? null : y == y0 + 1 ? "titanium" : mod(y, 3) == 0 ? "wall_lounge" : r < 1.6 ? "lamp_cool" : "glass_lounge");
        light(cx, y0 + 15, cz);
    }

    /** The great dish and its little sisters below a lattice mast. */
    private void comms() {
        int y = 85; double cx = 57, cz = -55;
        drum(cx, cz, 5.4, y, y + 1, (a, b, c, r) -> b == y ? r > 4.4 ? "hull_dark" : "titanium" : r > 3.6 ? null : "hull"); drum(cx, cz, 2.6, y + 2, y + 8, (a, b, c, r) -> mod(b, 3) == 0 ? "strip_comms" : r > 1.6 ? "titanium_rib" : "titanium");
        dish(cx, 95, cz - 1, -.3, .6, -.75, 11.4, "comms");
        for (double[] o : new double[][]{{45, -64, 88, .4, .5, -.8, 4.4}, {71, -46, 89, .6, .5, -.4, 5}, {45, -44, 88, -.5, .6, -.5, 4}}) { drum(o[0], o[1], 1.5, y, (int) o[2] - 1, (a, b, c, r) -> "titanium_rib"); dish(o[0], o[2] + 1, o[1], o[3], o[4], o[5], o[6], "comms"); }
        int mx = 69, mz = -58; for (int h = y; h <= TOP; h++) { int w = h < 93 ? 2 : h < 102 ? 1 : 0; for (int i = -w; i <= w; i++) for (int j = -w; j <= w; j++) { boolean corner = Math.abs(i) == w && Math.abs(j) == w, edge = Math.max(Math.abs(i), Math.abs(j)) == w; if (w == 0 || corner || edge && mod(h, 4) == 0) set(mx + i, h, mz + j, h == TOP ? "strip_reactor" : w == 0 ? h % 3 == 0 ? "strip_comms" : "titanium" : corner && mod(h, 4) == 2 ? "strip_comms" : "titanium"); } }
        for (int h : new int[]{97, 101, 105}) for (int i = -4; i <= 4; i++) { add(mx + i, h, mz, "alu_slab"); add(mx, h, mz + i, "alu_slab"); }
        for (int z = -66; z < -40; z += 3) mast(74, y, y + 3 + mod(z, 5), z, "strip_comms");
    }

    /** A cruciform winter garden: four gabled glass arms, a lantern tower where they cross. */
    private void medical() {
        double cx = 47, cz = -13; int y0 = 80;
        for (int x = 34; x < 60; x++) for (int z = -26; z < 0; z++) {
            double a = Math.abs(x + .5 - cx), b = Math.abs(z + .5 - cz); boolean arm = Math.min(a, b) < 4.5 && Math.max(a, b) < 12.6; if (!arm) { if (Math.max(a, b) < 12.6 && Math.hypot(a - 12.5, b - 12.5) > 6.8) { boolean rim = Math.hypot(a - 12.5, b - 12.5) < 7.9; roof(x, z, rim ? "titanium" : "moss"); if (!rim && mod(x * 5 + z * 3, 7) < 3) add(x, y0 + 1, z, mod(x + z, 3) == 0 ? "leaves_deep" : "leaves_green"); else if (rim) add(x, y0 + 1, z, "hull_slab"); } continue; }
            double across = Math.min(a, b), along = Math.max(a, b); boolean end = along > 11.6, wall = across > 3.6, rib = mod((int) along, 4) == 3; int h = 5 + (int) Math.round(3.6 - across), y = y0 + h;
            roof(x, z, across < 1 ? "inlay_medical" : across < 2 ? "lamp_cool" : "moss"); if (across > 1.6 && !wall && !end && !(a < 4.5 && b < 4.5)) set(x, y0 + 1, z, mod(x * 3 + z * 7, 5) == 0 ? "leaves_magenta" : mod(x + z, 2) == 0 ? "leaves_green" : "fern");
            boolean mid = a < 4.5 && b < 4.5; if (!mid) { if (wall || end) for (int k = 1; k < h; k++) set(x, y0 + k, z, k == 1 ? "ivory" : wall && end ? "ivory" : rib && !end || k == 4 ? "ivory" : "glass_clear"); set(x, y, z, rib || end || across < 1 ? "ivory" : "glass_medical"); if (across < 1) add(x, y + 1, z, end ? "lamp_cool" : "strip_medical" + (a > b ? "[axis=x]" : "[axis=z]")); }
        }
        for (int y = 86; y <= 101; y++) for (int x = 42; x < 52; x++) for (int z = -18; z < -8; z++) { double a = Math.abs(x + .5 - cx), b = Math.abs(z + .5 - cz), m = Math.max(a, b), w = y < 94 ? 4.5 : 4.5 - (y - 93) * .55; if (m > w) continue; boolean edge = m > w - 1, corner = Math.min(a, b) > w - 1; if (!edge && y > 88) continue; set(x, y, z, y > 100 ? "lamp_cool" : corner ? "ivory" : y == 86 || y == 93 ? "titanium" : Math.min(a, b) < 1 ? "strip_medical" : y > 93 ? "ivory" : "glass_medical"); }
        light(cx, 90, cz); light(cx, 83, cz); for (int i = 0; i < 4; i++) { double c = Math.cos(i * Math.PI / 2), s = Math.sin(i * Math.PI / 2); light(cx + c * 8, 83, cz + s * 8); light(cx + c * 8, 96, cz + s * 8); light(cx + c * 15, 86, cz + s * 15); }
    }

    /** Dinner is served: a silver cloche the size of a house on a gilt plate, light spilling from under its rim. */
    private void cafeteria() {
        double cx = -47, cz = -13; int y0 = 81;
        drum(cx, cz, 13.6, y0, y0 + 1, (x, y, z, r) -> y == y0 ? r > 12 ? null : r > 9 ? "ivory" : "titanium" : r > 12.6 ? "panel_cafeteria" : r > 11 ? "ivory" : null);
        drum(cx, cz, 9.6, y0 + 1, y0 + 1, (x, y, z, r) -> r > 8.4 ? "lamp_warm" : "titanium");
        shell(cx, y0 + 2, cz, 11, 11.5, 11, 1.25, y0 + 2, (x, y, z, r) -> y == y0 + 2 ? "strip_cafeteria" : y == y0 + 3 ? "titanium" : rib(x + .5 - cx, z + .5 - cz, 12, 0) < .55 ? "alu_panel" : y == y0 + 8 ? "panel_cafeteria" : "alu");
        drum(cx, cz, 2.4, y0 + 13, y0 + 13, (x, y, z, r) -> "titanium"); drum(cx, cz, 1.2, y0 + 14, y0 + 14, (x, y, z, r) -> "alu"); drum(cx, cz, 2.2, y0 + 15, y0 + 17, (x, y, z, r) -> y == y0 + 16 || r < 1.5 ? y == y0 + 16 ? "strip_cafeteria" : "alu" : null);
        for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 + .3; light(cx + Math.cos(a) * 14.5, 87, cz + Math.sin(a) * 14.5); light(cx + Math.cos(a) * 9, 95, cz + Math.sin(a) * 9); }
    }

    /** Two cooling towers with burning throats, a row of turbine casings between them, radiators along the outer edge. */
    private void engineering() {
        int y0 = 89;
        for (double cz : new double[]{1, 35}) { double cx = 84;
            for (int y = y0; y <= TOP; y++) { double w = 7 + 4.6 * Math.pow((y - 104) / 15.0, 2), dy = y; int Y = y; drum(cx, cz, w, y, y, (x, yy, z, r) -> { boolean rib = rib(x + .5 - cx, z + .5 - cz, 16, 0) < .55; if (r > w - 1.25) return Y == TOP ? "hull_dark" : Y == TOP - 1 || Y == 97 ? "strip_engineering" : Y == 98 || Y == 96 || Y < y0 + 2 ? "hull_dark" : rib ? "titanium" : Y > 105 ? "panel_engineering" : "hull"; return Y == 105 ? r < 3.5 ? "lamp_warm" : "hotplate" : null; }); }
            for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; light(cx + Math.cos(a) * 12, 100, cz + Math.sin(a) * 12); light(cx + Math.cos(a) * 14, 92, cz + Math.sin(a) * 14); } light(cx + 3, 108, cz); light(cx - 3, 108, cz + 2);
        }
        for (int i = 0; i < 4; i++) { double cz = 14.5 + i * 0, cx = 70 + i * 9.5; tube(false, cx, 90.5, 3.6, 13, 22, (x, y, z, r) -> z == 13 || z == 22 ? r > 2.6 ? "hull_dark" : r < 1.2 ? "strip_engineering[axis=z]" : "titanium" : mod(z, 3) == 1 ? "panel_engineering" : r > 2.5 ? z == 18 && y > 92 ? "strip_engineering[axis=x]" : "hull" : null); }
        for (int z = -8; z < 45; z += 3) { if (z > 10 && z < 25) continue; for (int x = 65; x < 71; x++) for (int y = y0; y < y0 + 5; y++) set(x, y, z, y == y0 ? "titanium" : x == 65 || x == 70 ? "strip_engineering" : y == y0 + 4 ? "hull_dark" : "titanium_rib[axis=x]"); }
        for (int z = -8; z < 44; z++) if (z < 10 || z > 24) add(67, y0, z, "panel_engineering");
    }

    /** The reactor wears its own crown: eight claws closing over a burning dome. */
    private void reactor() {
        double cx = 0, cz = 104; int y0 = 101;
        drum(cx, cz, 17, y0, y0 + 1, (x, y, z, r) -> y == y0 ? r > 16 ? "hull_dark" : r > 15 ? "inlay_reactor" : r > 10 ? "titanium" : "panel_reactor" : r > 9.4 && r < 10.6 ? "hazard" : null);
        shell(cx, y0, cz, 9.2, 9.6, 9.2, 1.2, y0 + 1, (x, y, z, r) -> rib(x + .5 - cx, z + .5 - cz, 8, Math.PI / 8) < .6 ? "titanium" : y == y0 + 5 ? "strip_reactor" : "glass_reactor");
        shell(cx, y0, cz, 5, 6, 5, 3, y0 + 1, (x, y, z, r) -> "reactor_core");
        for (int i = 0; i < 8; i++) { double a = Math.PI / 8 + i * Math.PI / 4, c = Math.cos(a), s = Math.sin(a);
            for (int y = y0; y <= TOP; y++) { double k = (y - y0) / 9.0, q = 15 - 5.2 * k * k; for (double e = 0; e < 3.2 - k * 1.6; e += .4) for (double u = -.7; u <= .7; u += .7) set((int) Math.floor(cx + c * (q + e) - s * u), y, (int) Math.floor(cz + s * (q + e) + c * u), e < .3 && y < TOP ? "strip_reactor" : y == TOP ? "lamp_warm" : y == y0 ? "hull_dark" : "hull"); }
            light(cx + c * 12, 104, cz + s * 12); light(cx + c * 20, 104, cz + s * 20); }
    }

    /** Two spherical water tanks on legs with a window round the waist. */
    private void life() {
        double cx = 47; for (double cz : new double[]{39, 57}) { double cy = 92, R = 7.8;
            shell(cx, cy, cz, R, R, R, 1.3, 83, (x, y, z, r) -> { boolean rib = rib(x + .5 - cx, z + .5 - cz, 12, 0) < .55; double h = y + .5 - cy; return Math.abs(h) < 2 ? rib ? "titanium" : "glass_clear" : Math.abs(h) < 3 ? "titanium" : h > 6.4 ? "hull_dark" : h > 5 ? "strip_life" : h > 0 ? "ivory" : "panel_life"; });
            shell(cx, cy, cz, 5.6, 5.6, 5.6, 2, 89, (x, y, z, r) -> y < 95 ? mod(x + y * 2 + z, 4) == 0 ? "lamp_cool" : "coolant" : null);
            for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4 + Math.PI / 8; bar(cx + Math.cos(a) * 7.6, 82, cz + Math.sin(a) * 7.6, cx + Math.cos(a) * 6.8, 90, cz + Math.sin(a) * 6.8, .5, (x, y, z, k) -> "hull_dark"); light(cx + Math.cos(a) * 10, 92, cz + Math.sin(a) * 10); light(cx + Math.cos(a) * 5, 100, cz + Math.sin(a) * 5); light(cx + Math.cos(a) * 9, 85, cz + Math.sin(a) * 9); }
            drum(cx, cz, 1.6, 100, 102, (x, y, z, r) -> y == 102 ? "strip_life" : "titanium"); drum(cx, cz, 2.2, 83, 84, (x, y, z, r) -> "titanium_rib");
        }
        for (int z = 40; z < 57; z++) for (int x = 46; x < 48; x++) set(x, 83, z, mod(z, 3) == 0 ? "strip_life[axis=z]" : "titanium_rib[axis=z]");
        for (int s = 0; s < 2; s++) { int x = s == 0 ? 35 : 58; for (int z = 33; z < 64; z++) { add(x, 83, z, "pipe_life"); if (mod(z, 10) == 4) box(x - 1, 83, z, x + 1, 85, z + 2, "greeble"); } }
    }

    /** Organ pipes: seven flues in a rising row, lime light in their throats. */
    private void waste() {
        int y0 = 85; box(-61, y0, 93, -40, y0, 101, "titanium_panel"); for (int x = -62; x < -38; x++) { add(x, y0, 92, "hazard"); add(x, y0, 102, "hazard"); }
        int[] h = {93, 99, 105, 110, 105, 99, 93};
        for (int i = 0; i < 7; i++) { double cx = -59 + i * 3.0 + (i > 3 ? 0 : 0), cz = i % 2 == 0 ? 95.5 : 98.5, r = i == 3 ? 3 : 2.5; int t = h[i]; drum(cx, cz, r, y0 + 1, t, (x, y, z, q) -> q < r - 1.1 ? y == t - 2 ? "inlay_waste" : null : y == t ? "hull_dark" : y == t - 1 || y == t - 2 ? "strip_waste" : mod(t - y, 8) == 5 ? "panel_waste" : mod(t - y, 8) == 6 ? "hull_dark" : "hull"); light(cx, t - 5, cz + (i % 2 == 0 ? -4 : 4)); light(cx, 90, cz + (i % 2 == 0 ? -5 : 5)); }
        for (int i = 0; i < 6; i++) box(-60 + i, y0 + 5 - i / 2, 84 + i / 2, -50 - i, y0 + 5 - i / 2, 90 - i / 2, i == 0 ? "hazard" : "panel_waste"); box(-57, y0, 86, -53, y0 + 2, 88, "titanium");
        for (int z = 85; z < 92; z++) { add(-44, y0, z, "pipe_waste"); add(-42, y0, z, "pipe_waste"); } box(-46, y0, 104, -40, y0 + 2, 109, "greeble"); for (int z = 104; z < 110; z += 2) box(-46, y0 + 1, z, -40, y0 + 1, z, "strip_waste[axis=x]");
    }

    /** A landing deck by the hall, container stacks and two tower cranes over the harbour. */
    private void cargo() {
        int y0 = 87; double px = -45, pz = 43;
        drum(px, pz, 10.5, y0, y0, (x, y, z, r) -> r > 9.6 ? mod(deg(x + .5 - px, z + .5 - pz), 30) < 12 ? "lamp_warm" : "hazard" : r > 8.4 ? "titanium" : r > 7.4 ? "inlay_cargo" : Math.abs(x + .5 - px) < 3.6 && Math.abs(z + .5 - pz) < 4.6 && (Math.abs(x + .5 - px) > 1.8 || Math.abs(z + .5 - pz) < 1) ? "panel_cargo" : "titanium_tile");
        String[] c = {"yellow", "teal", "white", "rust"}; int k = 0;
        for (int[] o : new int[][]{{-79, 54, 3}, {-79, 58, 2}, {-79, 62, 1}, {-72, 54, 2}, {-72, 58, 1}, {-65, 54, 1}, {-60, 61, 3}, {-60, 65, 2}, {-53, 65, 1}, {-40, 65, 2}}) for (int lay = 0; lay < o[2]; lay++, k++) for (int x = 0; x < 6; x++) for (int z = 0; z < 3; z++) for (int h = 0; h < 2; h++) set(o[0] + x, y0 + lay * 2 + h, o[1] + z, "container_" + c[mod(k * 5 + lay, 4)] + (x == 0 ? "_door" : "") + (h == 0 ? "_b" : "_t") + (x == 0 ? "[facing=west]" : ""));
        crane(-66, 60, 108, 1, 20); crane(-46, 61, 104, -1, 15);
    }
    private void crane(int x, int z, int h, int s, int reach) {
        box(x - 2, 87, z - 2, x + 3, 87, z + 3, "titanium"); for (int y = 88; y < h; y++) for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) set(x + i, y, z + j, mod(y, 5) == 0 ? "hazard" : mod(y, 5) == 2 ? "strip_cargo" : "panel_cargo");
        box(x - 1, h - 3, z - 1, x + 2, h - 1, z + 2, "greeble"); for (int i = -7; i <= reach; i++) { int X = x + s * i; for (int j = 0; j < 2; j++) { set(X, h, z + j, mod(i, 4) == 0 ? "hazard" : "panel_cargo"); if (mod(i, 4) == 2 && h < TOP) set(X, h + 1, z + j, "strip_cargo[axis=x]"); } if (i < -4) box(X, h - 2, z, X, h - 1, z + 1, "hull_dark"); }
        int cx = x + s * (reach - 3); box(cx - 1, h - 1, z, cx + 1, h - 1, z + 1, "greeble"); for (int y = h - 7; y < h - 1; y++) set(cx, y, z, "cable"); for (int a = -2; a < 3; a++) for (int b = -1; b < 2; b++) for (int g = 0; g < 2; g++) set(cx + a, h - 9 + g, z + b, "container_teal" + (g == 0 ? "_b" : "_t"));
        light(x + 4, h - 5, z); light(x - 4, h - 5, z); light(x + s * reach / 2, h - 3, z + 3); light(x + s * reach / 2, h - 3, z - 3); light(x + 4, 93, z + 4);
    }

    /** An armillary sphere, three great rings round a small sun. */
    private void lab() {
        double cx = 56, cy = 97, cz = 92, R = 12.4; double[][] n = {{0, 1, 0, 1}, {.8, .35, .5, 0}, {-.55, .3, .78, 0}};
        drum(cx, cz, 9, 83, 84, (x, y, z, r) -> y == 83 ? r > 8 ? "hull_dark" : r > 7 ? "strip_lab" : "titanium" : r > 6 ? null : r > 5 ? "wall_lab" : "titanium_tile"); drum(cx, cz, 2, 85, 93, (x, y, z, r) -> mod(y, 4) == 0 ? "strip_lab" : "ivory");
        for (int x = 42; x < 70; x++) for (int y = 84; y <= TOP; y++) for (int z = 78; z < 106; z++) { double a = x + .5 - cx, b = y + .5 - cy, c = z + .5 - cz, q = Math.sqrt(a * a + b * b + c * c);
            if (q < 3.3) { set(x, y, z, q < 2.2 ? "lamp_cool" : mod(x + y + z, 2) == 0 ? "strip_lab" : "glass_lab"); continue; }
            for (int i = 0; i < 3; i++) { double[] m = n[i]; double l = Math.sqrt(m[0] * m[0] + m[1] * m[1] + m[2] * m[2]), u = (a * m[0] + b * m[1] + c * m[2]) / l, w = Math.sqrt(Math.max(0, q * q - u * u)); double r = R - i * 1.6; if (Math.abs(u) < .95 && w < r + .1 && w > r - 1.3) { set(x, y, z, i == 0 ? mod(deg(a, c), 30) < 9 ? "strip_lab" : "titanium" : i == 1 ? w > r - .5 ? "wall_lab" : "ivory" : w > r - .6 ? "panel_lab" : "strip_lab"); break; } } }
        for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; light(cx + Math.cos(a) * 8, 97, cz + Math.sin(a) * 8); light(cx + Math.cos(a) * 15, 97, cz + Math.sin(a) * 15); light(cx + Math.cos(a) * 8, 106, cz + Math.sin(a) * 8); light(cx + Math.cos(a) * 11, 87, cz + Math.sin(a) * 11); }
        double[][] pods = {{43, 101, 3.6}, {67, 82, 3}, {44, 82, 3}}; String[] leaf = {"leaves_violet", "leaves_magenta", "leaves_green"}; for (int i = 0; i < 3; i++) { double[] o = pods[i]; String l = leaf[i]; drum(o[0], o[1], o[2], 83, 83, (x, y, z, r) -> r > o[2] - 1 ? "titanium" : "moss"); shell(o[0], 83.5, o[1], o[2], o[2] + .6, o[2], 1.15, 84, (x, y, z, r) -> "glass_lab"); drum(o[0], o[1], 1.2, 84, 85, (x, y, z, r) -> l); }
    }
}
