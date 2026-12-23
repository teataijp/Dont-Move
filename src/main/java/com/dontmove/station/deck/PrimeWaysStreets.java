package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeWaysKit.*;

/**
 * West Boulevard, the Orchard Market: a street of open shops with lit loggias above them, a great old tree and stalls under a glass
 * vault. East Boulevard, the Museum of Flight: a rocket on its pad, engines and capsules on plinths, an airship overhead.
 */
final class PrimeWaysStreets {
    private PrimeWaysStreets() {}

    static void build(View v) { market(new Street(v, true)); museum(new Street(v, false)); }

    /** a runs away from the Great Hall (0..29), b across from the north wall (0) to the south wall (17). */
    private record Street(View v, boolean west) {
        int x(int a) { return west ? -33 - a : 32 + a; }
        int z(int b) { return 9 + b; }
        int a(int x) { return west ? -33 - x : x - 32; }
        String zone() { return west ? "West Boulevard" : "East Boulevard"; }
        String away() { return west ? "west" : "east"; }
        String home() { return west ? "east" : "west"; }
        void put(int a, int y, int b, String s) { v.put(x(a), y, z(b), s); }
        void set(int a, int y, int b, String s) { v.set(x(a), y, z(b), s); }
        boolean pier(int a) { return rib(x(a)); }
        /** Doors to the neighbours: a 5..10 on the north side, 21..26 on the south side. */
        boolean door(int side, int a) { return side == 0 ? a >= 5 && a <= 10 : a >= 21 && a <= 26; }
        /** Depth from a wall: side 0 is north. */
        int b(int side, int depth) { return side == 0 ? depth : 17 - depth; }
        String out(int side) { return side == 0 ? "south" : "north"; }
        void row(int a, int y, int b, String f, String k, String items) { PrimeWaysKit.row(v, x(a), y, z(b), west ? -1 : 1, 0, f, k, items); }
    }
    /** Middle of the grate and of the duct that crosses. */
    private static int duct(Street t) { return t.west ? 14 : 17; }

    // ------------------------------------------------------------------ facades
    /** Two deep facade: open bays between piers below, a cornice of light, lit loggias and a frieze above. */
    private static void facade(Street t, int side, String body, String dark, String[] colour) {
        int b0 = t.b(side, 0), b1 = t.b(side, 1), b2 = t.b(side, 2); View v = t.v;
        for (int a = 0; a < 30; a++) {
            boolean door = t.door(side, a), pier = t.pier(a); int bay = bay(a), m = pos(a); String k = colour[bay];
            if (!door) for (int y = F; y < F + 5; y++) if (pier) { t.put(a, y, b0, y == F ? "titanium" : dark); t.put(a, y, b1, y == F ? "titanium" : y == F + 3 ? "strip_" + k : body); }
            if (!door && !pier) for (int y = F + 1; y < F + 5; y++) if (t.v.get(t.x(a), y, t.z(t.b(side, -1))) != null) t.set(a, y, t.b(side, -1), y == F + 4 ? dark : t.west ? "wall_" + k : y == F + 1 ? "panel_" + k : "alu_panel");
            for (int b : new int[]{b0, b1}) if (!door && v.free(t.x(a), F + 5, t.z(b))) t.set(a, F + 5, b, b == b1 ? "strip_" + k + "[axis=x]" : !pier && (m == 1 || m == 2) ? "lamp_warm" : dark);
            for (int y = F + 6; y < F + 17; y++) {
                int h = y - F; if (!v.free(t.x(a), y, t.z(b1))) continue;
                if (pier) { t.set(a, y, b1, h == 6 || h == 13 ? "titanium_panel" : body); continue; }
                if (h == 6) t.set(a, y, b1, "panel_" + k); else if (h < 11) { if (v.free(t.x(a), y, t.z(b0))) t.set(a, y, b0, h == 10 ? dark : m == 1 || m == 2 ? h == 9 ? "lamp_warm" : "glass_frost" : dark); }
                else t.set(a, y, b1, h == 11 ? "strip_" + k + "[axis=x]" : h == 12 ? body : h < 15 ? m == 1 || m == 2 ? "panel_" + k : body : body);
            }
            if (!pier && v.free(t.x(a), F + 7, t.z(b1))) { t.set(a, F + 7, b1, m == 0 || m == 3 ? "planter_ivory" : "rail_glass"); if (m == 0 || m == 3) t.set(a, F + 8, b1, m == 0 ? "leaves_green" : "leaves_deep"); }
        }
    }
    private static int bay(int a) { return a < 3 ? 0 : a < 9 ? 1 : a < 15 ? 2 : a < 21 ? 3 : a < 27 ? 4 : 5; }
    private static int pos(int a) { return Math.floorMod(a - 5, 6); }
    /** Striped awning over a four block shop front. */
    private static void awning(Street t, int side, int a, String k) {
        for (int i = 0; i < 4; i++) { String s = (i & 1) == 0 ? "wall_" + k + "_slab" : "ivory_slab"; t.put(a + i, F + 4, t.b(side, 2), s + "[type=bottom]"); t.put(a + i, F + 3, t.b(side, 3), s + "[type=top]"); }
    }
    private static void shop(Street t, int side, int a, String k, String back, String front, boolean awning) {
        t.row(a, F, t.b(side, 0), t.out(side), k, back); if (front != null) t.row(a, F, t.b(side, 1), t.out(side), k, front); if (awning) awning(t, side, a, k);
    }
    private static void string(Street t, int a, int y) { for (int b = 2; b < 16; b++) { t.put(a, y, b, "cable"); if (b % 3 == 2) t.put(a, y - 1, b, "chandelier"); } }

    // ------------------------------------------------------------------ west: the Orchard Market
    private static void market(Street t) {
        View v = t.v; vault(v, t.zone(), true, "cafeteria", "wood_dark", "wood");
        facade(t, 0, "wood", "wood_dark", new String[]{"hydro", "cafeteria", "cafeteria", "cargo", "hydro", "hydro"}); facade(t, 1, "wood", "wood_dark", new String[]{"cargo", "lounge", "cafeteria", "hydro", "cargo", "hydro"});
        // the old tree: a walkable ring of benches round a raised bed, the crown under the glass
        for (int a = 3; a <= 10; a++) for (int b = 5; b <= 12; b++) { double r = Math.hypot(a - 6.5, b - 8.5); if (r > 3.7) continue; boolean in = r < 2.6; t.put(a, F, b, in ? "planter_wood" : ring(t, a, b)); if (in && r > 1 && !((a == 5 || a == 7) && b == a + 3 || a == 8 && b == 9 || a == 6 && b == 7)) t.put(a, F + 1, b, (a * 5 + b * 3) % 7 < 3 ? "fern" : (a + b) % 3 == 0 ? "flower_amber" : (a + b) % 3 == 1 ? "leaves_deep" : "flower_white"); }
        for (int a = 6; a < 8; a++) for (int b = 8; b < 10; b++) trunk(v, t.x(a), t.z(b), 11);
        for (int[] o : new int[][]{{5, 8, 2}, {8, 9, 1}, {6, 7, 1}, {7, 10, 2}}) for (int y = 1; y <= o[2]; y++) t.put(o[0], F + y, o[1], "bark");
        for (int[] o : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) for (int i = 1; i < 5; i++) leaf(v, t.x(6 + (o[0] > 0 ? 1 : 0) + o[0] * i), F + 8 + i / 2, t.z(8 + (o[1] > 0 ? 1 : 0) + o[1] * i), "bark[axis=" + (o[0] != 0 ? "x" : "z") + "]");
        crown(v, t.x(6), F + 11, t.z(8), "leaves_amber", 6.4, 3.6, 4); 
        for (int[] o : new int[][]{{4, 6}, {9, 11}, {4, 11}, {9, 6}}) if (v.get(t.x(o[0]), F + 8, t.z(o[1])) != null) { t.put(o[0], F + 7, o[1], "rod"); t.put(o[0], F + 6, o[1], "chandelier"); }
        // shops: greengrocer, tea house, tailor of work clothes, bakery, tool lender, spice cellar
        shop(t, 0, 11, "cafeteria", "wSww", "C..n", true); shop(t, 0, 17, "cargo", "lSsX", "n..C", true); shop(t, 0, 23, "hydro", "kSsv", "C..C", true);
        shop(t, 1, 5, "lounge", "kSkd", "n..C", true); shop(t, 1, 11, "cafeteria", "wSsw", "C..n", true); shop(t, 1, 17, "hydro", "yskD", "f..f", true);
        shop(t, 0, 0, "hydro", "ybf", null, false); shop(t, 1, 0, "cargo", "Dbp", null, false); t.row(29, F, 0, "south", "hydro", "p"); t.row(29, F, 17, "north", "hydro", "D");
        // stalls in the street, each turned another way, then the young orchard before the greenhouse
        stall(t, 18, 5, "south", "hydro"); ; stall(t, 18, 10, "north", "lounge");
        grove(t, 24, 7, "leaves_green"); grove(t, 25, 12, "leaves_amber");
        t.row(12, F, 5, "south", "cafeteria", "bb"); t.put(13, F, 12, "table_wood"); v.prop(t.x(13), F + 1, t.z(12)); t.put(13, F, 13, face("chair", "north")); t.put(13, F, 11, face("chair", "south"));
        string(t, 11, F + 6); string(t, 21, F + 6); 
        ducts(v, t.zone(), "leaves_amber", "wood", "wood_dark", "cafeteria"); street(t, "cafeteria", "wood", "wood_dark", "floor_cafeteria", "floor2_cafeteria", 6.5);
    }
    private static String ring(Street t, int a, int b) { double p = a - 6.5, q = b - 8.5; return face("bench", Math.abs(p) > Math.abs(q) ? p > 0 ? t.away() : t.home() : q > 0 ? "south" : "north"); }
    /** Market stall: three goods crates and a counter under a striped cloth on four posts. */
    private static void stall(Street t, int a, int b, String f, String k) {
        int q = f.equals("south") ? 1 : -1; String[] g = {"C", "D", "C"};
        for (int i = 0; i < 3; i++) { t.row(a + i, F, b + (q > 0 ? 1 : 0), f, k, g[i]); if (i != 1) t.row(a + i, F, b + (q > 0 ? 0 : 1), f, k, i == 0 ? "x" : "B"); }
        for (int i = -1; i < 4; i += 4) for (int j = 0; j < 2; j++) for (int y = 0; y < 3; y++) t.put(a + i, F + y, b + j, y == 0 ? "wood" : "rod");
        for (int i = -1; i < 4; i++) for (int j = -1; j < 3; j++) { String s = (i & 1) == 0 ? "ivory_slab" : "wall_" + k + "_slab"; t.put(a + i, F + 3, b + j, s + (j < 0 || j > 1 ? "[type=bottom]" : "[type=top]")); }
        t.put(a + 1, F + 2, b, "chandelier");
    }
    private static void grove(Street t, int a, int b, String leaf) {
        View v = t.v; for (int i = -1; i < 2; i++) for (int j = -1; j < 2; j++) { t.put(a + i, F, b + j, "planter_wood"); if (i != 0 || j != 0) t.put(a + i, F + 1, b + j, (i + j) % 2 == 0 ? "fern" : "flower_white"); }
        trunk(v, t.x(a), t.z(b), 5); crown(v, t.x(a), F + 6, t.z(b), leaf, 2.8, 2.2, a);
    }
    /** Paving: a broad runner on the axis with a lit edge, darker lanes before the shops, a rosette round the landmark. */
    private static void street(Street t, String k, String light, String dark, String mid, String lane, double cx) {
        View v = t.v; int g = duct(t);
        v.cells((x, z) -> {
            if (!View.inZone(x, z, t.zone())) return null; int a = t.a(x), b = z - 9, i = Math.abs(2 * b - 17) / 2; double r = Math.hypot(a - cx, b - 8.5), q = Math.max(Math.abs(a - g), Math.abs(b - 8)); String s;
            if (r < 5.6 && r > 3.6) s = r > 4.9 ? "inlay_" + k : (a + b & 1) == 0 ? light : dark;
            else if (q < 3) s = q < 2 ? "inlay_" + k : dark; else if (i >= 7) s = dark; else if (i == 6) s = lane; else if (i == 5) s = Math.floorMod(x, 3) == 0 ? "inlay_" + k : dark;
            else if (rib(x)) s = i == 0 ? "inlay_" + k : lane; else s = i == 0 ? lane : mid;
            v.floor(x, z, s); return null;
        });
    }

    // ------------------------------------------------------------------ east: the Museum of Flight
    private static void museum(Street t) {
        View v = t.v; vault(v, t.zone(), true, "atrium", "ivory", "alu_panel");
        facade(t, 0, "ivory", "titanium_panel", new String[]{"comms", "medical", "comms", "engineering", "comms", "engineering"}); facade(t, 1, "ivory", "titanium_panel", new String[]{"comms", "engineering", "comms", "life", "life", "engineering"});
        rocket(t);
        // dioramas behind glass and a reading wall along the sides
        diorama(t, 0, 11, "planet"); diorama(t, 0, 17, "engine"); diorama(t, 0, 23, "moon"); diorama(t, 1, 5, "moon"); diorama(t, 1, 11, "engine");
        shop(t, 1, 17, "comms", "kSkD", "h..o", false); shop(t, 0, 0, "comms", "pbD", null, false); shop(t, 1, 0, "comms", "Sbp", null, false); t.row(29, F, 0, "south", "comms", "D"); t.row(29, F, 17, "north", "comms", "p");
        // plinths in the hall
        engine(t, 23, 5); capsule(t, 22, 11); rotor(t, 12, 12);
        t.row(13, F, 5, "south", "comms", "bb"); kiosk(v, t.x(20), t.z(12), t.home(), "comms"); t.row(27, F, 8, t.home(), "comms", "g"); t.row(27, F, 9, t.home(), "comms", "v");
        t.row(12, F, 3, "south", "comms", "f"); t.row(19, F, 6, t.away(), "comms", "D"); t.row(19, F, 5, t.away(), "comms", "g");
        v.machine(t.x(14), F + 15, t.z(8), "airship");
        ducts(v, t.zone(), "leaves_violet", "ivory", "titanium_panel", "atrium"); street(t, "atrium", "ivory_tile", "titanium_tile", "floor_atrium", "floor2_comms", 6.5);
    }
    /** Fifteen blocks of rocket on an octagonal pad with a service mast. */
    private static void rocket(Street t) {
        for (int a = 3; a <= 10; a++) for (int b = 5; b <= 12; b++) {
            double p = Math.abs(a - 6.5), q = Math.abs(b - 8.5), r = Math.hypot(p, q); if (r > 3.7) continue;
            t.put(a, F, b, r > 3.1 ? p > 3 && q < 1 || q > 3 && p < 1 ? "hazard" : "ivory_panel" : r > 2.2 ? "titanium_panel" : "strip_engineering"); if (r > 3.1) t.put(a, F + 1, b, "rail_metal");
            boolean body = p + q < 2.5, core = p < 1 && q < 1; if (core) for (int y = 1; y < 3; y++) t.put(a, F + y, b, y == 1 ? "greeble" : "titanium_panel");
            if (body) for (int y = 3; y < 13; y++) if (!t.v.d.sealed(t.x(a), F + y, t.z(b))) t.put(a, F + y, b, y == 3 ? "titanium" : y == 5 || y == 11 ? "panel_engineering" : y == 8 && !core ? "screen_comms" : y == 12 ? "ivory_panel" : "ivory");
            if (core) for (int y = 13; y < 16; y++) t.put(a, F + y, b, y == 13 ? "panel_engineering" : "ivory");
            if (p == 1.5 && q == 1.5) for (int y = 1; y < 6; y++) t.put(a, F + y, b, y == 1 ? "titanium" : y == 5 ? "wall_engineering_slab" : "panel_engineering");
        }
    }
    /** Glass-fronted scene in a facade bay. */
    private static void diorama(Street t, int side, int a, String what) {
        int b0 = t.b(side, 0), b1 = t.b(side, 1); String f = t.out(side);
        for (int i = 0; i < 4; i++) {
            boolean prop = side == 0 ? i == 0 : i == 3; t.put(a + i, F, b1, prop ? face("drawers", f) : "titanium_panel"); t.put(a + i, F, b0, what.equals("engine") ? "titanium_tile" : "hull"); if (prop) { t.v.prop(t.x(a + i), F + 1, t.z(b1)); }
            for (int y = 1; y < 5; y++) { if (!prop) t.put(a + i, F + y, b1, "glass_clear"); else if (y > 1) t.put(a + i, F + y, b1, "titanium_panel"); }
            for (int y = 1; y < 5; y++) { double r = Math.hypot(i - 1.5, y - 2.5); String s = what.equals("planet") ? r < 1.6 ? (i + y & 1) == 0 ? "leaves_deep" : "water_block" : "inlay_comms" : what.equals("moon") ? y == 1 ? "hull" : r < 1.2 ? (i + y & 1) == 0 ? "hull" : "ivory_tile" : "inlay_lounge" : r < 1 ? "strip_engineering" : r < 1.6 ? "greeble" : "titanium_panel"; t.put(a + i, F + y, b0, s); }
        }
    }
    private static void plinth(Street t, int a0, int b0, int a1, int b1) { for (int a = a0; a <= a1; a++) for (int b = b0; b <= b1; b++) t.put(a, F, b, (a == a0 || a == a1) && (b == b0 || b == b1) ? "strip_comms" : a == a0 || a == a1 || b == b0 || b == b1 ? "titanium_panel" : "ivory_panel"); }
    /** An engine bell lying open, four blocks across. */
    private static void engine(Street t, int a, int b) {
        plinth(t, a - 2, b - 1, a + 2, b + 1);
        for (int i = -2; i <= 2; i++) for (int j = -1; j <= 1; j++) for (int y = 1; y < 4; y++) {
            boolean edge = Math.abs(j) == 1 || y != 2; if (i == -2 && j != 0 && y == 3) continue; if (i == -2 && !edge) { t.put(a + i, F + y, b + j, "strip_engineering[axis=x]"); continue; } if (i > 0 && edge && (Math.abs(j) == 1 && y != 2)) continue; if (i == 2 && edge) continue;
            t.put(a + i, F + y, b + j, i == -2 ? j == 0 ? "alu_panel" : "panel_engineering" : i == -1 ? "panel_engineering" : i == 2 ? "greeble" : "alu_panel");
        }
    }
    /** A landing capsule under a small canopy of light. */
    private static void capsule(Street t, int a, int b) {
        plinth(t, a - 1, b - 1, a + 2, b + 2);
        for (int i = -1; i <= 2; i++) for (int j = -1; j <= 2; j++) for (int y = 1; y < 5; y++) {
            double r = Math.hypot(i - .5, j - .5); if (r > 2.3 - y * .4) continue; t.put(a + i, F + y, b + j, y == 1 ? "titanium" : y == 4 ? "ivory_slab" : y == 2 ? "panel_engineering" : r > .8 && (i + j & 1) == 1 ? "screen_atrium" : "ivory");
        }
    }
    /** Upright propeller on a post. */
    private static void rotor(Street t, int a, int b) {
        plinth(t, a, b, a + 1, b + 1); for (int y = 1; y < 4; y++) t.put(a, F + y, b, y == 3 ? "greeble" : "titanium_rib[axis=y]"); t.put(a, F + 4, b, "alu"); t.put(a, F + 5, b, "alu_slab"); t.put(a + 1, F + 3, b, "alu"); t.put(a - 1, F + 3, b, "alu"); t.put(a + 1, F + 1, b, "ivory_slab"); t.put(a + 1, F + 1, b + 1, "ivory_slab"); t.put(a, F + 1, b + 1, "ivory_slab");
    }
}
