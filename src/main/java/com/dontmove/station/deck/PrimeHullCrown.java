package com.dontmove.station.deck;

/** The ceremonial axis: ram bow, pylon avenue over Command, and the crown of the Great Hall with its flying buttresses. */
final class PrimeHullCrown extends PrimeHullPen {
    private static final int HALL = 102;
    PrimeHullCrown(PrimeHullPen o) { super(o); }
    void draw() { towers(); buttresses(); dome(); tiara(); gable(); avenue(); prow(); }

    private void towers() {
        for (int s = -1; s <= 1; s += 2) for (double[] o : new double[][]{{20.5, -18}, {34.5, -4.5}, {34.5, 40.5}, {20.5, 54}}) {
            spire(s * o[0], o[1], 2.7, 50, 103, TOP, "atrium");
            // four small pinnacles round the shoulder
            for (int a = -1; a <= 1; a += 2) for (int b = -1; b <= 1; b += 2) { int x = (int) Math.floor(s * o[0] + a * 2.4), z = (int) Math.floor(o[1] + b * 2.4); for (int y = 100; y < 107; y++) add(x, y, z, y == 106 ? "lamp_cool" : y > 103 ? "alu" : "hull_dark"); }
        }
    }

    /** Half arches from the clerestory piers down to standing piers on the neighbours' roofs. */
    private void buttresses() {
        for (int s = -1; s <= 1; s += 2) for (int z0 : new int[]{5, 11, 23, 29}) for (int w = 0; w < 2; w++) {
            int z = z0 + w;
            for (int i = 32; i < 47; i++) {
                double u = (i + .5 - 32) / 15; int low = (int) Math.round(84 + 11.5 * Math.sqrt(1 - u * u)), high = (int) Math.round(101 - 8 * u); boolean web = mod(i, 3) != 1;
                for (int y = low; y <= high; y++) add(mx(s, i), y, z, y == high ? "hull_dark" : y == low ? "ivory" : y == high - 1 ? "hull" : web && high - low > 4 && y > low + 1 && y < high - 2 ? null : "hull");
                if (mod(i, 5) == 2) add(mx(s, i), high + 1, z, "strip_atrium[axis=x]");
            }
            for (int i = 47; i < 50; i++) for (int y = 78; y < 100; y++) { int step = y < 86 ? 50 : y < 94 ? 49 : 48; if (i < step) add(mx(s, i), y, z, y == 85 || y == 93 ? "hull_dark" : y == 99 ? "lamp_warm" : y > 95 ? "ivory" : y > 87 && y < 91 && i == step - 1 ? "strip_atrium" : "hull"); }
            for (int y = 78; y < 84; y++) add(mx(s, 47), y, w == 0 ? z0 - 1 : z0 + 2, y == 83 ? "hull_slab" : "hull_dark");
            if (w == 0) { light(mx(s, 40), 90, z0 - 2); light(mx(s, 40), 98, z0 + 3); light(mx(s, 51), 92, z0); light(mx(s, 36), 88, z0 + 4); }
        }
    }

    /** A low ribbed lens over the hall: star map below, glass between ivory ribs, lantern on top. */
    private void dome() {
        double cx = 0, cz = 18, R = 25; int n = 24;
        for (int x = -31; x < 31; x++) for (int z = -15; z < 51; z++) {
            double q = Math.hypot(x + .5 - cx, z + .5 - cz); if (q > R || top(x, z) != HALL) continue;
            roof(x, z, q < 3 ? "lamp_warm" : Math.abs(q - 9) < .6 || Math.abs(q - 17) < .6 ? "inlay_atrium" : rib(x + .5, z + .5 - cz, 12, 0) < .6 ? "titanium" : mod(x * 7 + z * 13 + x * z, 17) == 0 ? "lamp_cool" : "wall_atrium");
        }
        drum(cx, cz, R + 1.4, 103, 104, (x, y, z, r) -> r < R - 1 ? null : y == 103 ? r > R ? "hull_dark" : "titanium" : r > R + .2 ? null : rib(x + .5, z + .5 - cz, n, 0) < .9 ? "ivory" : "strip_atrium");
        for (int x = -26; x < 26; x++) for (int z = -8; z < 44; z++) {
            double q = Math.hypot(x + .5 - cx, z + .5 - cz); if (q > R - 1) continue; double h = 6.6 * Math.sqrt(1 - q * q / (R * R)), out = 6.6 * Math.sqrt(Math.max(0, 1 - (q + 1.2) * (q + 1.2) / (R * R)));
            boolean rib = rib(x + .5, z + .5 - cz, q < 12 ? n / 2 : n, 0) < .62; int hi = 103 + (int) Math.round(h), lo = Math.min(hi, 104 + (int) Math.round(out));
            for (int y = Math.max(104, lo); y <= hi; y++) set(x, y, z, q < 3.2 ? "titanium" : Math.abs(q - 12) < .6 ? "hull_dark" : rib ? "ivory" : "glass_clear");
        }
        drum(cx, cz, 2.6, TOP, TOP, (x, y, z, r) -> r < 1.5 ? "lamp_warm" : "ivory");
        for (int i = 0; i < 12; i++) { double a = Math.PI / 12 + i * Math.PI / 6; light(cx + Math.cos(a) * 14, 105, cz + Math.sin(a) * 14); light(cx + Math.cos(a) * 29, 105, cz + Math.sin(a) * 29); light(cx + Math.cos(a) * 21, 108, cz + Math.sin(a) * 21); }
        for (int i = 0; i < 6; i++) light(cx + Math.cos(i * 1.047) * 6, 105, cz + Math.sin(i * 1.047) * 6);
    }

    private static final String[] NAME = {"010101111101101", "111100111001111", "111010010010010", "111100110100111", "110101110101101", "111010010010111", "111101101101111", "1000111001101011001110001"},
            PRIME = {"111101111100100", "110101110101101", "111010010010111", "1000111011101011000110001", "111100110100111"};
    /** Text on a wall that looks north; left is the first column's x, letters run towards -x. */
    private void write(String[] glyphs, int left, int topY, int z, String lamp) { int c0 = 0; for (String g : glyphs) { int w = g.length() / 5; for (int r = 0; r < 5; r++) for (int c = 0; c < w; c++) if (g.charAt(r * w + c) == '1') set(left - c0 - c, topY - r, z, lamp); c0 += w + 1; } }

    /** The ship's name in light across the brow of the hall, and the beacon behind it. */
    private void tiara() {
        int z = -16; box(-18, 103, z, 17, 109, z, "hull_dark"); box(-18, 103, z, 17, 103, z, "titanium"); box(-18, TOP, z, 17, TOP, z, "titanium_slab"); for (int x : new int[]{-19, 18}) box(x, 103, z, x, TOP, z, "strip_atrium");
        write(NAME, 16, 108, z, "lamp_cool"); for (int x = -15; x < 16; x += 5) for (int i = 0; i < 5; i++) add(x, 108 - i, z + 1 + i, "titanium_stairs[facing=north]");
        for (int s = -1; s <= 1; s += 2) for (int i : new int[]{5, 6}) for (int y = 85; y <= 102; y++) add(mx(s, i), y, -17, y == 102 ? "lamp_warm" : y > 92 && y < 99 ? "strip_atrium" : "hull");
        drum(0, -11, 3.2, 103, 105, (x, y, zz, r) -> y == 105 ? r < 2.4 ? "titanium" : null : r > 2.2 && y == 104 ? "strip_atrium" : "hull_dark"); set(0, 106, -11, "machine[facing=south,kind=" + Meshes.index("beacon") + "]"); set(-1, 106, -11, "titanium_slab"); set(-1, 106, -12, "titanium_slab"); set(0, 106, -12, "titanium_slab");
        for (int x = -16; x < 18; x += 8) { light(x, 106, z - 3); light(x, 98, -20); light(x, 90, -20); }
    }
    /** PRIME, in gold, on the gable of the fore boulevard. */
    private void gable() {
        int z = -47; for (int x = -12; x < 12; x++) for (int y = 85; y <= 93; y++) { double t = side(x); if (y > 93 - Math.max(0, t - 8) * 1.2) continue; add(x, y, z, y == 93 || t > 10.8 ? "hull" : y == 85 || y == 92 ? "titanium" : "hull_dark"); }
        write(PRIME, 10, 91, z, "lamp_warm"); for (int x = -8; x < 10; x += 8) light(x, 92, z - 3);
    }

    /** Command's roof: a glass nave between lines of light, flanked by five pairs of pylons that grow towards the hall. */
    private void avenue() {
        for (int z = -86; z <= -49; z++) for (int x = -8; x < 8; x++) {
            double t = side(x), half = Math.min(4.6, 1.6 + (z + 86) * .55); int m = mod(z, 5); boolean rib = m == 0 || z == -86 || z == -49;
            if (t < half) { double h = 2.6 * Math.sqrt(Math.max(0, 1 - t * t / half / half)), in = t + 1 > half ? 0 : 2.6 * Math.sqrt(1 - (t + 1) * (t + 1) / half / half); roof(x, z, t < 1 ? "lamp_warm" : "inlay_command"); for (int k = 1; k <= Math.round(h) + 1; k++) if (k > Math.round(in) || z == -86) set(x, 86 + k, z, rib ? "ivory" : t < 1 ? "titanium_rib[axis=z]" : "glass_clear"); }
            else if (t < half + 1) add(x, 87, z, rib ? "hull" : "strip_command[axis=z]"); else if (t < half + 2) roof(x, z, "titanium");
        }
        double[][] p = {{13, -79, 93}, {17, -72, 98}, {18.5, -65, 103}, {18.5, -58, 108}, {15.5, -51, 110}};
        for (int s = -1; s <= 1; s += 2) for (double[] o : p) {
            int x0 = (int) o[0], z0 = (int) o[1], h = (int) o[2];
            for (int y = 87; y <= h; y++) { double k = (double) (y - 87) / (h - 87); int back = (int) Math.round(k * k * 3), len = Math.max(2, 6 - (int) (k * 4)); for (int i = 0; i < 3; i++) for (int j = 0; j < len; j++) {
                if (i == 0 && k > .8 || i == 2 && k > .55) continue; boolean face = i == 0 && j > 0 && j < len - 1; set(mx(s, x0 + i), y, z0 + back + j, y == h ? "lamp_warm" : y == 87 ? "hull_dark" : face && y > 88 ? "strip_command" : j == 0 ? "ivory" : mod(y, 6) == 3 ? "hull_dark" : i == 1 ? "hull" : "titanium_panel"); } }
            for (int j = -1; j < 7; j++) for (int i = -1; i < 4; i++) if (top(mx(s, x0 + i), z0 + j) == 86) { roof(mx(s, x0 + i), z0 + j, "titanium"); if (i == -1 && mod(j, 2) == 0) add(mx(s, x0 + i), 87, z0 + j, "lamp_warm"); }
            light(mx(s, x0 - 4), h - 3, z0 + 2); light(mx(s, x0 - 3), 90, z0 - 2); light(mx(s, x0 + 1), h - 6, z0 - 3); light(mx(s, x0 + 6), h - 5, z0 + 3);
        }
        // brow over the great window
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 10; i++) { int h = i < 3 ? 2 : 1; for (int k = 1; k <= h; k++) set(mx(s, i), 86 + k, -91, k == h ? "hull_dark" : "strip_command[axis=x]"); }
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 9; i++) add(mx(s, i), 85, -93, mod(i, 3) == 1 ? "lamp_warm" : "hull_dark");
    }

    /** Ram bow under the great window: a stepped chin that runs back into the keel. */
    private void prow() {
        for (int y = 62; y >= 49; y--) { int i = 62 - y; double front = NORTH + Math.pow(i, 1.35) * .8; for (int z = (int) Math.ceil(front); z < -50; z++) {
            double w = Math.min(1.2 + (z - front) * (i < 2 ? .95 : .6), 17 - i * 1.15); for (int x = -18; x < 18; x++) { double t = side(x); if (t > w) continue; boolean edge = t > w - 1.1 || z == (int) Math.ceil(front);
                add(x, y, z, !edge && i > 0 && i < 13 && t < w - 2.2 && bottom(x, z) > F ? null : i == 0 ? edge ? mod(z, 4) == 0 ? "lamp_cool" : "hull_dark" : t < 1 ? "inlay_command" : mod(z, 4) == 0 ? "titanium" : "hull" : i == 2 ? edge && mod(z, 3) != 0 ? "strip_command[axis=z]" : "titanium" : mod(i, 4) == 1 ? "hull_dark" : t < 1 ? "titanium" : "hull"); }
        } }
        for (int z = -92; z < -56; z += 6) for (int s = -1; s <= 1; s += 2) { light(s * (10 + (z + 92) * .35), 58, z); light(s * 3, 48, z + 8); }
        light(0, 66, -96); light(-7, 66, -95); light(7, 66, -95);
    }
}
