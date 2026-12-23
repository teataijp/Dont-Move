package com.dontmove.station.deck;

import com.dontmove.core.Plan;

/** What floats around the palace: the courts between the pavilions, solar petals, light sails, docks, drive nacelles and the keel. */
final class PrimeHullSpace extends PrimeHullPen {
    PrimeHullSpace(PrimeHullPen o) { super(o); }
    void draw() { garden(); gyroscope(); needles(); freighter(); comet(); petals(); lightSails(); docks(); nacelles(); drives(); keel(); }

    /** Truss from the hull to a court piece, four square with open lacing. */
    private void truss(double x0, double y0, double z0, double x1, double y1, double z1, String k) {
        bar(x0, y0, z0, x1, y1, z1, 1, (x, y, z, l) -> mod((int) l, 5) == 0 ? "strip_" + k : mod((int) l, 5) == 1 ? "titanium" : mod(x + y + z, 2) == 0 ? "titanium_rib" : "hull_dark");
    }

    /** North-west court: a captured rock with a blossoming tree under glass. */
    private void garden() {
        double cx = -24, cz = -41.5; int y0 = 61;
        for (int y = 48; y <= y0; y++) { double w = 8.6 * Math.pow((y - 46.5) / 14.5, .62); int Y = y; drum(cx, cz, w + .8, y, y, (x, yy, z, r) -> { double e = w + .9 * Math.sin(x * 1.3 + Y * .9) * Math.cos(z * 1.1 - Y * .7) - .4; if (Y == y0) return r > 9 ? null : r > 7.8 ? "hull_dark" : r > 6.6 ? "strip_atrium" : "moss"; return r > e || r < e - 2.4 && Y > 49 ? null : mod(x * 5 + Y * 3 + z * 7, 13) == 0 ? "inlay_lounge" : mod(x * 3 + Y * 5 + z, 7) < 2 ? "greeble" : "soil"; }); }
        shell(cx, y0 + 1, cz, 8.6, 10.5, 8.6, 1.15, y0 + 1, (x, y, z, r) -> y == y0 + 1 ? "titanium" : rib(x + .5 - cx, z + .5 - cz, 4, Math.PI / 4) < .7 ? "alu" : y == y0 + 11 || y == y0 + 5 && rib(x + .5 - cx, z + .5 - cz, 4, Math.PI / 4) < 2 ? "alu" : "glass_clear");
        drum(cx, cz, 5.8, y0 + 1, y0 + 1, (x, y, z, r) -> r < 1 ? null : Math.abs(x + .5 - cx - Math.sin(z * .6) * 1.4) < 1 ? null : mod(x * 7 + z * 5 + x * z, 9) < 5 ? mod(x + z, 4) == 0 ? "flower_white" : "fern" : mod(x + z, 3) == 0 ? "flower_magenta" : null);
        for (int y = 1; y < 6; y++) set(-24, y0 + y, -42, "bark"); for (double[] l : new double[][]{{0, 7, 0, 3}, {-2.4, 6, 1.6, 2.2}, {2.4, 6, -1.4, 2.4}, {1, 5.4, 2.6, 1.8}, {-1.4, 5.6, -2.6, 1.8}}) shell(cx + l[0], y0 + l[1], cz + l[2], l[3], l[3] * .75, l[3], 9, y0 + 4, (x, y, z, r) -> empty(x, y, z) ? mod(x * 3 + y * 5 + z * 7, 11) == 0 ? "leaves_violet" : "leaves_magenta" : null);
        light(cx + 3, y0 + 2, cz + 3); light(cx - 3, y0 + 2, cz - 3); light(cx + 4, y0 + 5, cz); light(cx - 4, y0 + 5, cz + 1); light(cx, y0 + 3, cz - 4);
        truss(-33, 60, -41.5, -36.5, 61, -41.5, "lounge"); truss(-15, 60, -41.5, -11.5, 61, -41.5, "atrium"); truss(-24, 60, -50, -24, 61, -53.5, "command"); truss(-24, 60, -33, -24, 61, -29.5, "cafeteria");
        for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3; light(cx + Math.cos(a) * 9.8, 57, cz + Math.sin(a) * 9.8); light(cx + Math.cos(a) * 8, 52, cz + Math.sin(a) * 8); }
    }

    /** North-east court: a great gyroscope that answers the dish above. */
    private void gyroscope() {
        double cx = 24.5, cz = -41.5;
        for (int y = 48; y <= 59; y++) { int Y = y; double w = y > 56 ? 4.4 - (59 - y) * .2 : y < 51 ? .8 + (y - 48) * .5 : 2.2; drum(cx, cz, w, y, y, (x, yy, z, r) -> Y == 59 ? r > 3.2 ? "strip_comms" : "titanium" : Y == 58 ? "hull_dark" : mod(Y, 4) == 0 ? "strip_comms" : "hull"); }
        drum(cx, cz, 1.5, 60, 60, (x, y, z, r) -> "titanium"); set(24, 61, -42, "machine[facing=east,kind=" + Meshes.index("beacon") + "]");
        truss(28, 57, -41.5, 38.5, 61, -41.5, "comms"); truss(21, 57, -41.5, 10.5, 61, -41.5, "atrium"); truss(24.5, 57, -45, 24.5, 61, -53.5, "command"); truss(24.5, 57, -38, 24.5, 61, -29.5, "medical");
        for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3; light(cx + Math.cos(a) * 6, 60, cz + Math.sin(a) * 6); light(cx + Math.cos(a) * 5, 53, cz + Math.sin(a) * 5); }
    }

    /** The four small triangles beside the hall: slim lanterns, water blue in front and amber behind. */
    private void needles() {
        for (int s = -1; s <= 1; s += 2) for (int e = 0; e < 2; e++) {
            double cx = s * 26.5, cz = e == 0 ? -14.5 : 50.5; String k = e == 0 ? "atrium" : "command"; boolean low = e == 0;
            for (int y = 49; y < 80; y++) { int Y = y; double w = y < 56 ? .8 + (y - 49) * .22 : y < 60 ? 2.3 : y < 77 ? 1.5 : 1.5 - (y - 76) * .25; drum(cx, cz, Math.max(.75, w), y, y, (x, yy, z, r) -> Y == 79 ? "lamp_cool" : Y == 59 ? "hull_dark" : Y < 59 ? "hull" : mod(Y, 6) == 0 ? "titanium" : r > .8 ? low ? "glass_life" : "glass_cafeteria" : low ? "lamp_cool" : "lamp_warm"); }
            drum(cx, cz, 3.6, 60, 60, (x, y, z, r) -> r > 2.4 ? "strip_" + k : null); drum(cx, cz, 3.6, 59, 59, (x, y, z, r) -> r > 2.2 ? "titanium" : null);
            bar(cx, 57, cz, cx, 60, cz + (e == 0 ? -5 : 5), .5, (x, y, z, l) -> "titanium_rib"); light(cx - s * 3, 66, cz + (e == 0 ? -2 : 2)); light(cx, 54, cz + (e == 0 ? -3 : 3)); light(cx + s * 2, 74, cz + (e == 0 ? -3 : 3));
        }
    }

    /** South-west court: a freighter made fast between Cargo and the reactor, nose to the hall. */
    private void freighter() {
        double cx = -24, cy = 62; int z0 = 67, z1 = 93;
        tube(false, cx, cy, 4.6, z0, z1, (x, y, z, r) -> { double nose = z - z0, w = nose < 7 ? 1.6 + 3 * Math.sin(nose / 7 * Math.PI / 2) : z > z1 - 3 ? 3.6 : 4.6; if (r > w || r < w - 1.3 && z > z0 + 1 && z < z1 - 1) return null; double a = Math.abs(x + .5 - cx);
            if (z >= z1 - 1) return r > w - 1.2 ? "hull_dark" : r < 1.6 ? "lamp_cool" : "strip_atrium"; if (nose >= 2 && nose < 9 && y > cy + .6) return a < .9 || nose > 7 ? "titanium" : "glass_clear"; return y == 62 && a > 3 ? mod(z, 4) == 0 ? "strip_cargo[axis=z]" : "panel_cargo" : mod(z, 6) == 0 ? "hull_dark" : y < 60 ? "titanium_panel" : "hull"; });
        for (int x = -26; x < -22; x++) { set(x, 62, 72, "console_cargo[facing=north]"); set(x, 61, 72, "titanium"); set(x, 63, 75, x % 2 == 0 ? "screen_cargo" : "lamp_warm"); } light(cx, 63, 71); light(cx, 64, 73.5);
        // deck cargo, engine pods, tail
        String[] c = {"teal", "rust", "yellow", "white"}; for (int i = 0; i < 3; i++) { int z = 78 + i * 4; for (int x = 0; x < 6; x++) for (int w = 0; w < 3; w++) for (int h = 0; h < 2; h++) set(-27 + x, 67 + h, z + w, "container_" + c[i] + (x == 0 ? "_door" : "") + (h == 0 ? "_b" : "_t") + (x == 0 ? "[facing=west]" : "")); box(-27, 66, z, -22, 66, z + 2, "titanium"); }
        for (int s = -1; s <= 1; s += 2) { tube(false, cx + s * 6.4, 60.5, 2.2, 80, 93, (x, y, z, r) -> z == 80 || z == 92 ? "hull_dark" : z == 93 ? r < 1.4 ? "lamp_cool" : "strip_atrium" : r < 1 ? null : mod(z, 5) == 0 ? "strip_cargo[axis=z]" : "hull"); box((int) (cx + s * 5) - (s < 0 ? 1 : 0), 60, 84, (int) (cx + s * 5) - (s < 0 ? 1 : 0), 61, 90, "titanium_panel"); }
        for (int y = 66; y < 73; y++) for (int z = 90 - (y - 66) / 2; z < 94; z++) for (int x = -25; x < -23; x++) set(x, y, z, y == 72 ? "strip_reactor[axis=z]" : z == 93 ? "hull_dark" : "panel_cargo");
        // mooring: boarding tube to the boulevard side, clamps to Cargo
        truss(-19, 60, 73, -11.5, 61, 73, "cargo"); truss(-29, 60, 70, -34, 61, 70, "cargo"); truss(-29, 58, 78, -33, 57, 78, "cargo"); truss(-24, 57, 67, -24, 60, 64.5, "atrium");
        for (int z = 66; z < 95; z += 5) for (int s = -1; s <= 1; s += 2) { light(cx + s * 7, 65, z); light(cx + s * 4, 55, z); light(cx + s * 5, 70, z); }
    }

    /** South-east court: a comet in a cradle, being cut for water. */
    private void comet() {
        double cx = 23.5, cy = 63, cz = 80;
        for (int x = 14; x < 34; x++) for (int y = 50; y < 76; y++) for (int z = 69; z < 91; z++) {
            double a = x + .5 - cx, b = y + .5 - cy, c = z + .5 - cz, q = Math.sqrt(a * a * 1.15 + b * b * .95 + c * c * .72), e = 7.2 + 1.1 * Math.sin(a * .9 + 1) * Math.cos(c * .7) + .9 * Math.sin(b * .8 + c * .5) + .5 * Math.sin(a * 2.1 - b * 1.7);
            if (q > e || q < e - 2.2) continue; int m = mod(x * 7 + y * 11 + z * 5, 17); set(x, y, z, a < -2 && b > 1 && c < 0 && q < e - .8 ? "coolant" : m < 2 ? "lamp_cool" : m < 11 ? "alu" : m < 15 ? "coolant" : "ivory");
        }
        // cradle: two hoops and four clamps
        for (int h = 0; h < 2; h++) { int z = h == 0 ? 75 : 84; for (int x = 11; x < 36; x++) for (int y = 50; y < 77; y++) { double r = Math.hypot(x + .5 - cx, y + .5 - cy); if (r < 11.4 && r > 10) for (int k = 0; k < 2; k++) set(x, y, z + k, k == 0 && rib(x + .5 - cx, y + .5 - cy, 16, 0) < 1 ? "strip_life" : r > 10.8 ? "hull" : "titanium"); }
            for (int i = 0; i < 4; i++) { double a = Math.PI / 4 + i * Math.PI / 2; bar(cx + Math.cos(a) * 10.4, cy + Math.sin(a) * 10.4, z + 1, cx + Math.cos(a) * 6.6, cy + Math.sin(a) * 6.6, z + 1, .8, (x, y, zz, l) -> l > 2.4 ? "hazard" : "titanium_panel"); } }
        for (int s = -1; s <= 1; s += 2) for (int z = 77; z < 84; z++) { add((int) Math.floor(cx + s * 10.6), 63, z, "strip_life[axis=z]"); add((int) Math.floor(cx + s * 10.6), 62, z, "titanium"); }
        truss(12, 60, 76, 11, 61, 76, "life"); bar(11, 61, 76, 14, 60, 76, 1, (x, y, z, l) -> "titanium"); truss(33, 58, 80, 36.5, 61, 80, "lab"); truss(27, 52.5, 76, 30.5, 57, 67.5, "life"); truss(23.5, 53, 85, 23.5, 59, 92.5, "reactor");
        for (int i = 0; i < 8; i++) { double a = i * Math.PI / 4; light(cx + Math.cos(a) * 9, cy + Math.sin(a) * 9, 73); light(cx + Math.cos(a) * 9, cy + Math.sin(a) * 9, 80); light(cx + Math.cos(a) * 9, cy + Math.sin(a) * 9, 87); }
    }

    /** Two pairs of solar petals on booms abeam: the wings of the palace. */
    private void petals() {
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 106; i < 139; i++) for (int a = -2; a <= 1; a++) for (int b = 0; b < 3; b++) { int x = mx(s, i), z = 18 + a; add(x, 57 + b, z, b == 1 && (a == -2 || a == 1) ? mod(i, 5) == 0 ? "strip_command[axis=x]" : "titanium_rib[axis=x]" : mod(i, 8) == 0 ? "hull_dark" : "hull"); }
            for (int i = 102; i < 113; i++) for (int a = -3; a <= 2; a++) for (int y = 56; y < 63 - Math.max(0, i - 109); y++) add(mx(s, i), y, 18 + a, y == 62 || y == 56 ? "hull_dark" : mod(i, 4) == 0 ? "titanium" : "hull");
            drum(s * 124.5, 18, 6, 56, 60, (x, y, z, r) -> y == 58 && r > 5 ? "strip_command" : y == 60 && r > 4.4 || y == 56 && r > 4.4 ? null : y == 60 ? r < 2 ? "lamp_warm" : "titanium" : "hull");
            for (int e = -1; e <= 1; e += 2) {
                double last = 60; for (int k = 0; k < 47; k++) {
                    double u = k / 46.0, y = 60 + 44 * Math.pow(u, 1.75), next = 60 + 44 * Math.pow((k + 1) / 46.0, 1.75), mid = 124.5 + 3 * u, w = 13.4 * Math.sqrt(Math.max(0, 1 - Math.pow(Math.abs(u - .42) / .6, 2.2))); int z = (int) Math.floor(e > 0 ? 23 + k : 12 - k);
                    for (int i = 108; i < 139; i++) { double v = i + .5 - mid, t = Math.abs(v); if (t > w) continue; boolean edge = t > w - 1.1 || k == 46, vein = t < 1, cross = mod(k, 6) == 0;
                        for (int yy = (int) Math.floor(y); yy <= Math.max(Math.floor(y), Math.floor(next) - 1); yy++) { set(mx(s, i), yy, z, edge ? "wall_command" : vein ? "strip_command" + "[axis=z]" : cross ? "titanium" : mod(i, 4) == 0 ? "wall_comms" : "panel_comms"); if (vein) add(mx(s, i), yy - 1, z, "titanium_rib[axis=z]"); } }
                    if (mod(k, 5) == 2) for (int v = -8; v <= 8; v += 8) { light(s * (mid + v), y + 4, z - e * 2); light(s * (mid + v), y - 4, z + e * 2); }
                }
            }
        }
    }

    /** Two spinnakers of light on masts over the forward bridges. */
    private void lightSails() {
        for (int s = -1; s <= 1; s += 2) {
            double cx = s * 30.5; int hx = s > 0 ? 30 : -31, z = -58; drum(cx, z - .5 + .5, 2.4, 80, 82, (x, y, zz, r) -> y == 82 ? r < 1.6 ? "titanium" : null : y == 81 ? "strip_command" : "hull_dark");
            for (int y = 83; y <= TOP; y++) for (int i = 0; i < 2; i++) set(hx + (s > 0 ? 0 : 0), y, z - i, y == TOP ? "lamp_warm" : mod(y, 7) == 0 ? "strip_command" : y > 100 ? "alu" : "titanium");
            for (int i = -7; i <= 7; i++) { set(hx + i, 87, z, Math.abs(i) == 7 ? "lamp_cool" : "alu"); if (Math.abs(i) < 5) set(hx + i, 107, z, Math.abs(i) == 4 ? "lamp_cool" : "alu"); }
            set(hx, 88, z - 1, "machine[facing=south,kind=" + Meshes.index("sails") + "]"); light(hx + 3, 92, z + 2); light(hx - 3, 100, z + 2); light(hx, 90, z - 4);
        }
    }

    /** Docking rings outboard of the forward pavilions with a courier in each. */
    private void docks() {
        for (int s = -1; s <= 1; s += 2) {
            int S = s; String k = s < 0 ? "lounge" : "comms"; double cy = 66, cz = -50; int in = s < 0 ? 76 : 78;
            for (int i = in; i < 97; i++) for (int a = -2; a <= 1; a++) for (int b = 0; b < 3; b++) add(mx(s, i), 54 + b + (i < in + 6 ? 6 - (i - in) : 0) - (i < in + 6 ? 0 : 0), (int) cz + a, b == 1 && mod(i, 4) == 0 ? "strip_" + k + "[axis=x]" : mod(i, 4) == 2 ? "hull_dark" : "hull");
            for (int i = 92; i < 97; i++) for (int y = 54; y < 79; y++) for (int z = -63; z < -37; z++) { double r = Math.hypot(y + .5 - cy, z + .5 - cz); if (r > 11.5 || r < 8.8) continue; boolean face = i == 92 || i == 96; if (face && (r > 10.8 || r < 9.4)) continue; set(mx(s, i), y, z, face ? mod((int) Math.floor(Math.toDegrees(Math.atan2(y + .5 - cy, z + .5 - cz)) + 720), 30) < 10 ? "lamp_warm" : "hazard" : i == 94 ? r > 10.6 ? "strip_" + k : r < 9.8 ? "strip_" + k : "titanium" : r > 10.6 ? "hull" : "titanium_panel"); }
            for (int i = 0; i < 4; i++) { double a = Math.PI / 4 + i * Math.PI / 2; bar(mx(s, 94) + .5, cy + Math.cos(a) * 9, cz + Math.sin(a) * 9, mx(s, 94) + .5, cy + Math.cos(a) * 4.6, cz + Math.sin(a) * 4.6, .5, (x, y, z, l) -> "titanium"); }
            // the courier, nose outward
            tube(true, cz, cy, 3.8, s < 0 ? -108 : 84, s < 0 ? -85 : 107, (x, y, z, r) -> { double n = (S < 0 ? -1 - x : x) - 84, w = n > 15 ? 3.6 * Math.sqrt(Math.max(0, 1 - Math.pow((n - 15) / 9, 2))) + .4 : n < 2 ? 2.6 : 3.6; if (r > w || r < w - 1.2 && n > 1 && n < 21) return null; if (n < 1) return r < 1.8 ? "strip_atrium" : "hull_dark"; if (n > 14 && n < 19 && y > cy + .4) return "glass_clear"; return y == 66 && r > w - 1 ? "strip_" + k + "[axis=x]" : mod((int) n, 6) == 0 ? "hull_dark" : y < 65 ? "panel_" + k : "ivory"; });
            for (int e = -1; e <= 1; e += 2) for (int i = 0; i < 5; i++) for (int j = 0; j < 9 - i; j++) set(mx(s, 85 + j), 65, (int) Math.floor(cz + e * (4 + i)), i == 4 ? "lamp_cool" : j == 0 ? "strip_atrium[axis=z]" : "hull");
            for (int i = 82; i < 110; i += 6) for (int e = -1; e <= 1; e += 2) { light(s * i, 70, cz + e * 6); light(s * i, 60, cz + e * 6); } for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3; for (int o : new int[]{90, 99}) light(s * o, cy + Math.cos(a) * 11, cz + Math.sin(a) * 11); }
        }
    }

    /** Drive along z: intake, banded body, waist and a flaring bell with a burning throat. */
    private void engine(double cx, double cy, double r, int z0, int z1, String band, boolean intake) {
        int bell = z1 - (int) (r * .9); light(cx, cy, z1 - 1); light(cx, cy, z1 + 1);
        tube(false, cx, cy, r + 1.2, z0, z1, (x, y, z, q) -> {
            double nose = z - z0, R = z >= bell ? r * .72 + (z - bell) * (r * .28 + 1.2) / (z1 - bell) : z > bell - 3 ? r * .76 : nose < 5 && intake ? r - (4 - nose) * .35 : nose < 5 ? r - (4 - nose) * r * .2 : r; if (q > R) return null; int m = mod(z - z0, 19);
            if (z >= bell) return q > R - 1.3 ? z == z1 ? "titanium" : z == z1 - 2 ? "strip_atrium[axis=z]" : mod(z, 2) == 0 ? "hull_dark" : "titanium_rib[axis=z]" : z < bell + 2 ? q < R * .42 ? "lamp_cool" : q < R * .56 ? "titanium" : "strip_atrium" : null;
            if (z > bell - 3) return q > R - 1.7 ? "greeble" : null;
            if (intake && nose < 4) return q > R - 1.4 ? nose == 0 ? "hull_dark" : "hull" : nose == 3 ? q < 2.2 ? "titanium" : rib(x + .5 - cx, y + .5 - cy, 12, 0) < .8 ? "titanium" : "strip_" + band : null;
            if (q < R - 1.4 && nose > 4) return null; boolean stripe = rib(x + .5 - cx, y + .5 - cy, 8, Math.PI / 8) < .6; return m == 0 ? "hull_dark" : m == 9 || m == 10 ? "panel_" + band : stripe && m > 10 ? "strip_" + band + "[axis=z]" : stripe ? "titanium_panel" : "hull";
        });
    }
    private void nacelles() {
        for (int s = -1; s <= 1; s += 2) {
            String k = s < 0 ? "hydro" : "engineering"; double cx = s * 99; int cy = 68; engine(cx, cy, 11, 60, 136, k, true);
            // spars below the windows, from the great side halls and the aft pavilions
            for (int i = 84; i < 92; i++) for (int z = 50; z < 72; z++) for (int y = 58; y < 62; y++) add(mx(s, i), y, z, y == 61 || y == 58 ? "hull_dark" : mod(z, 6) == 0 ? "strip_" + k : "hull");
            for (int i = s < 0 ? 64 : 74; i < 92; i++) for (int z = 88; z < 99; z++) for (int y = 58; y < 62; y++) add(mx(s, i), y, z + (i - 64) / 5, y == 61 ? mod(i, 7) == 0 ? "strip_" + k + "[axis=x]" : "hull" : y == 58 ? "hull_dark" : z == 88 || z == 98 ? "panel_" + k : "hull");
            // dorsal and ventral blades
            for (int y = 79; y < 104; y++) { int h = y - 79, a = 92 + (int) (h * .95), b = 124 + h / 5; for (int z = a; z < b; z++) for (int x = (int) cx - 1; x <= (int) cx; x++) set(x, y, z, z == a || y == 103 ? "hull_dark" : z == b - 1 ? mod(y, 3) == 0 ? "titanium" : "strip_atrium" : h > 13 && h < 18 ? "panel_" + k : mod(h, 6) == 5 ? "hull_dark" : "hull"); }
            for (int x = (int) cx - 1; x <= (int) cx; x++) set(x, 104, 126, s < 0 ? "strip_reactor" : "strip_hydro");
            for (int y = 48; y < 58; y++) for (int z = 100 + (57 - y); z < 122; z++) for (int x = (int) cx - 1; x <= (int) cx; x++) add(x, y, z, y == 48 ? "strip_atrium[axis=z]" : z == 100 + 57 - y ? "hull_dark" : "hull");
            for (int z = 58; z < 138; z += 7) for (int i = 0; i < 6; i++) { double a = i * Math.PI / 3 + Math.PI / 6; light(cx + Math.cos(a) * 14, cy + Math.sin(a) * 14, z); } for (int y = 84; y < 104; y += 6) for (int z = 98; z < 126; z += 8) { light(cx - 4, y, z); light(cx + 4, y, z); } light(cx, cy, 59);
        }
    }
    /** Five drives under the reactor and the tail spire over them. */
    private void drives() {
        engine(0, 56, 6.4, 112, 137, "reactor", false); for (int s = -1; s <= 1; s += 2) { engine(s * 14.5, 57, 5, 110, 134, "reactor", false); engine(s * 26, 59, 3.8, 108, 130, "reactor", false); for (int i = 19; i < 26; i++) for (int z = 110; z < 122; z++) add(mx(s, i), 60, z, "hull_dark"); }
        for (int y = 63; y <= TOP; y++) { double h = (y - 63) / 47.0; int a = 128 + (int) (h * h * 4), b = 132 + (int) (h * 6); for (int z = a; z <= b; z++) for (int x = -1; x < 1; x++) set(x, y, z, y == TOP ? "strip_reactor" : z == a ? "hull_dark" : z == b ? mod(y, 5) == 0 ? "titanium" : "strip_reactor" : mod(y, 12) < 2 ? "panel_reactor" : "hull"); }
        for (int s = -1; s <= 1; s += 2) for (int i = 1; i < 14; i++) for (int z = 130 + i / 3; z < 136; z++) add(mx(s, i), 90 - i / 3, z, z == 135 ? "strip_reactor[axis=x]" : i == 13 ? "lamp_warm" : "hull");
        for (int y = 66; y < 110; y += 7) { light(-5, y, 133); light(4, y, 133); } for (int z = 112; z < 138; z += 7) for (int x = -28; x < 30; x += 14) light(x + 7, 50, z); for (int x = -10; x < 12; x += 10) light(x, 92, 133);
    }

    /** Underside: a lit medallion below every pavilion, and a hanging spire under the Great Hall. */
    private void keel() {
        for (Plan.Zone q : Frame.map.zones) if (!q.corridor() && q.index > 1) { String k = Frame.key(q.room); double R = 8; drum(q.cx, q.cz, R, 48, 60, (x, y, z, r) -> { int b = bottom(x, z); return y == b - 1 ? r > R - 1 ? "titanium" : r > R - 2.2 ? "strip_" + k : r > 4 ? "hull" : r > 2.8 ? "panel_" + k : "lamp_cool" : y == b - 2 && r > R - 1 ? "hull_dark" : null; }); light(q.cx, bottom((int) q.cx, (int) q.cz) - 4, q.cz); light(q.cx + 7, 51, q.cz); light(q.cx - 7, 51, q.cz); }
        double cz = 18; for (int y = 48; y < 58; y++) { int Y = y; double w = 4 + (y - 48) * 1.7; drum(0, cz, w, y, y, (x, yy, z, r) -> r < w - 2.6 && Y > 49 ? null : mod(Y, 3) == 0 ? "hull_dark" : rib(x + .5, z + .5 - cz, 12, 0) < .8 ? "strip_atrium" : "hull"); } for (int i = 0; i < 8; i++) light(Math.cos(i * .785) * 16, 51, cz + Math.sin(i * .785) * 16);
    }
}
