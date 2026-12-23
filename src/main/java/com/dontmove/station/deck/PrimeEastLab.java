package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeEast.*;

/**
 * The Laboratory, x 38..73, z 76..107: a research court with glass pavilions. A strand fourteen blocks high turns in a violet pool
 * on the axis of the Core Bridge, under a skylight. North-west the chemistry pavilion with the archive loft on its roof, north the
 * cold store, a specimen rotunda in front of the skyway door, south-west the clean room. From its roof a glass-railed walk
 * follows the windows around the helix.
 */
final class PrimeEastLab {
    private PrimeEastLab() {}
    private static final int HX = 60, HZ = 97, SX = 69, SZ = 83;
    private static double helix(int x, int z) { return Math.hypot(x - HX, z - HZ); }

    private static boolean loft(int x, int z) { return in(x, z, 38, 79, 43, 93) || in(x, z, 44, 91, 46, 93); }
    private static boolean walk(int x, int z) { return in(x, z, 38, 100, 50, 107) || in(x, z, 51, 105, 65, 107) || in(x, z, 71, 93, 73, 99) || x + z >= 166 && z >= 97 && x >= 60; }
    private static boolean gallery(int x, int z) { return loft(x, z) || walk(x, z); }

    static void build(View v) {
        deck(v, PrimeEastLab::gallery, (x, z) -> (x + z) % 7 == 0 && Math.floorMod(x, 3) == 1 ? "lamp_cool" : loft(x, z) && x == 43 || walk(x, z) && (z == 105 || z == 100 && x < 51) ? "panel_lab" : "ivory_tile");
        v.flight(44, 90, "north", 2, "ivory", "wall_lab"); v.flight(51, 102, "east", 2, "ivory", "wall_lab"); v.flight(72, 92, "north", 2, "ivory", "wall_lab");
        chemistry(v); cold(v); clean(v); strand(v); rotunda(v);
        edges(v, PrimeEastLab::gallery, "rail_glass", (ew, k) -> Math.floorMod(k, 4) == 0 ? "ivory_panel" : "strip_lab[axis=" + (ew == 1 ? "z" : "x") + "]");
        columns(v);

        v.task("01/dispenser", 38, 81, "east"); v.task("01/analyzer", 38, 87, "east"); v.task("01/delivery", 56, 76, "south"); v.task("01/terminal", 72, 95, "west"); v.area(14, 64, 87);

        furnish(v); garden(v); upstairs(v); overhead(v); floor(v);
    }

    // ------------------------------------------------------------------ pavilions
    /** Chemistry: a glass front of two storeys below the loft, both wet benches at the back wall. */
    private static void chemistry(View v) {
        glazing(v, 43, 79, 43, 93, 5, "wall_lab", "glass_clear", "panel_lab", "ivory_rib", 3); glazing(v, 38, 79, 43, 79, 5, "wall_lab", "glass_frost", "panel_lab", "ivory_rib", 3); glazing(v, 38, 93, 43, 93, 5, "wall_lab", "glass_frost", "panel_lab", "strip_lab", 5);
        gate(v, 43, 81, 43, 82, 4); gate(v, 40, 93, 41, 93, 4); gate(v, 43, 91, 43, 92, 4);
    }
    /** Cold store: a closed glass hall with a lit roof, the cryostat standing in it through the roof. */
    private static void cold(View v) {
        glazing(v, 55, 76, 55, 82, 8, "wall_lab", "glass_frost", "panel_lab", "strip_lab", 3); glazing(v, 63, 76, 63, 82, 8, "wall_lab", "glass_frost", "panel_lab", "strip_lab", 3); glazing(v, 55, 82, 63, 82, 8, "wall_lab", "glass_clear", "panel_lab", "ivory_rib", 4);
        for (int x = 56; x <= 62; x++) for (int z = 76; z <= 81; z++) v.set(x, F + 7, z, x == 59 ? "lamp_cool" : z == 76 || z == 81 ? "panel_lab" : "glass_frost");
        gate(v, 55, 79, 55, 80, 4); gate(v, 57, 82, 58, 82, 4);
        for (int x = 60; x <= 62; x++) for (int z = 77; z <= 79; z++) { boolean mid = x == 61 && z == 78, corner = x != 61 && z != 78; v.set(x, F, z, "titanium_panel"); for (int y = 1; y < 7; y++) if (!mid) v.set(x, F + y, z, "glass_clear"); v.set(x, F + 7, z, mid ? "lamp_cool" : "titanium_panel"); for (int y = 8; y < 16; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, corner ? "alu" : y % 3 == 0 ? "panel_lab" : "tank_lab"); }
        v.set(61, F, 78, "lamp_cool"); v.machine(61, F + 4, 78, "cryo", "west");
    }
    /** Clean room under the south-west deck. */
    private static void clean(View v) {
        glazing(v, 38, 100, 50, 100, 5, "wall_lab", "glass_frost", "panel_lab", "ivory_rib", 4); glazing(v, 50, 100, 50, 107, 5, "wall_lab", "glass_clear", "panel_lab", "strip_lab", 4);
        gate(v, 43, 100, 44, 100, 4); gate(v, 50, 105, 50, 106, 4);
    }
    /** The strand in its pool: water behind a glass rim, a plinth of three steps in the middle, four light masts. */
    private static void strand(View v) {
        for (int x = HX - 5; x <= HX + 5; x++) for (int z = HZ - 5; z <= HZ + 5; z++) {
            double r = helix(x, z); if (r > 4.6) continue; boolean rim = r > 3.7; v.put(x, z, rim ? Math.floorMod(x + z, 4) == 0 ? "ivory_panel" : "glass_lab" : r < 1.5 ? "titanium_panel" : "water_block"); if (!rim) v.set(x, F - 1, z, r < 2.6 ? "lamp_cool" : "inlay_lab");
        }
        v.put(HX, F + 1, HZ, "lamp_cool"); v.machine(HX, F + 8, HZ, "helix");
        // lens under the skylight
        for (int x = HX - 7; x <= HX + 7; x++) for (int z = HZ - 7; z <= HZ + 7; z++) { double r = helix(x, z); if (r > 4.5 && r < 6.5) air(v, x, F + 15, z, r > 5.5 ? "ivory" : "strip_lab[axis=" + (Math.abs(x - HX) > Math.abs(z - HZ) ? "z" : "x") + "]"); }
    }
    /** The specimen rotunda: the small helix on a planted plinth under a ring of light, in front of the skyway. */
    private static void rotunda(View v) {
        String[] plant = {"flower_violet", "fern", "flower_magenta", "leaves_violet"}; int n = 0;
        for (int x = SX - 2; x <= SX + 2; x++) for (int z = SZ - 2; z <= SZ + 2; z++) {
            double r = Math.hypot(x - SX, z - SZ); if (r > 2.5) continue; boolean rim = r > 1.6, post = x == SX && rim || z == SZ && rim;
            v.put(x, z, r < .5 ? "inlay_lab" : rim && !post ? "planter_ivory" : post ? "ivory" : "titanium_panel"); if (rim && !post) v.put(x, F + 1, z, plant[n++ % 4]);
            if (post) for (int y = 1; y < 6; y++) v.put(x, F + y, z, y == 1 ? "strip_lab" : "ivory_rib"); if (rim) { v.put(x, F + 6, z, post ? "panel_lab" : "ivory"); v.put(x, F + 7, z, "ivory_panel"); }
        }
        v.machine(SX, F + 3, SZ, "samples");
    }

    /** Slender columns in pairs along the court, each with a capital that opens under the ceiling. */
    private static void columns(View v) {
        for (int[] c : new int[][]{{53, 90}, {67, 93}, {53, 104}, {67, 101}, {46, 79}, {46, 87}, {65, 79}}) {
            if (!v.free(c[0], F, c[1])) continue; v.put(c[0], F, c[1], "titanium"); for (int y = 1; y < 16; y++) if (v.free(c[0], F + y, c[1])) v.set(c[0], F + y, c[1], y < 6 ? "strip_lab" : y == 6 ? "panel_lab" : "ivory_rib");
            for (int y = 12; y < 16; y++) for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) if (Math.abs(i) + Math.abs(j) == y - 12 && (i == 0 || j == 0) || y == 15 && Math.abs(i) + Math.abs(j) < 4) air(v, c[0] + i, F + y, c[1] + j, y == 15 ? "ivory_panel" : "ivory");
        }
    }

    // ------------------------------------------------------------------ furniture
    private static void furnish(View v) {
        // chemistry
        v.shelf(38, F, 80, "east", true); v.shelf(38, F + 1, 80, "east", false); v.put(38, 83, at("counter_lab", "east")); v.prop(38, F + 1, 83); v.put(38, 84, at("sink", "east")); v.put(38, 85, at("counter_lab", "east")); v.weapon(38, F + 1, 85); v.put(38, 86, at("counter_lab", "east")); v.prop(38, F + 1, 86); v.onWall(38, F + 2, 83, "monitor_lab"); 
        v.put(38, 89, at("rack_lab", "east")); v.shelf(38, F + 1, 89, "east", false); v.put(38, 90, at("fridge", "east")); v.put(38, F + 1, 90, at("fridge", "east")); v.put(38, 91, at("drawers", "east")); v.weapon(38, F + 1, 91); v.put(38, 92, "planter_ivory"); v.put(38, F + 1, 92, "leaves_violet");
        v.counter(42, 85, 42, 88, "west", 2); v.put(42, F + 1, 86, at("monitor_lab", "west")); v.put(42, 84, "stool_dark"); v.put(42, F + 1, 88, "lantern");
        // gowning strip along the north wall
        lockers(v, 40, 76, 43, 76, "south"); v.put(44, 76, at("bench", "south")); v.put(45, 76, at("bench", "south")); v.put(39, 76, at("drawers", "south")); v.weapon(39, F + 1, 76); v.put(38, 76, "planter_ivory"); v.put(38, F + 1, 76, "leaves_magenta"); v.put(38, 78, "planter_ivory"); v.put(38, F + 1, 78, "fern");
        // built into the loft stair, seen from the court
        for (int z = 86; z <= 90; z++) { v.set(45, F, z, at(z % 2 == 0 ? "drawers" : "locker_low", "east")); if (z > 86) v.set(45, F + 1, z, z == 88 ? "screen_lab" : at("rack_lab", "east")); if (z > 88) v.set(45, F + 2, z, "panel_lab"); }
        // cold store
        for (int y = 0; y < 3; y++) v.put(59, F + y, 81, at(y == 2 ? "rack_lab" : "fridge", "north")); for (int x = 60; x <= 61; x++) for (int y = 0; y < 3; y++) v.put(x, F + y, 81, at(y == 2 ? "rack_lab" : "fridge", "north")); v.put(62, 81, at("counter_lab", "north")); v.weapon(62, F + 1, 81); v.put(58, 76, at("counter_lab", "south")); v.prop(58, F + 1, 76); v.put(59, 76, at("drawers", "south")); v.prop(59, F + 1, 76); v.put(56, 81, at("locker_low", "north")); v.weapon(56, F + 1, 81);
        // outside the cold store, by the tunnel stair
        v.put(53, 76, at("bench", "south")); v.put(54, 76, "planter_ivory"); v.put(54, F + 1, 76, "leaves_violet"); v.put(54, 78, at("console_lab", "west")); v.prop(53.62, F + .7, 78); v.put(54, 82, at("drawers", "west")); v.prop(54, F + 1, 82);
        // specimen wall: tanks that break the view from the west door
        for (int x = 44; x <= 46; x++) stack(v, x, 94, x == 45 ? "tank_cap" : "titanium_panel", x == 45 ? "tank_lab" : "partition", x == 45 ? "tank_lab" : "partition", x == 45 ? "tank_top" : "titanium_slab");
        for (int[] c : new int[][]{{52, 95}, {52, 99}}) { v.put(c[0], c[1], "tank_cap"); for (int y = 1; y < 5; y++) v.put(c[0], F + y, c[1], "tank_lab"); v.put(c[0], F + 5, c[1], "tank_top"); v.put(c[0] - 1, c[1] == 95 ? 94 : 100, "planter_ivory"); v.put(c[0] - 1, F + 1, c[1] == 95 ? 94 : 100, "leaves_magenta"); }
        // clean room
        for (int x = 40; x <= 47; x++) { v.put(x, 107, at(x == 43 ? "sink" : "counter_lab", "north")); if (x % 2 == 0) v.prop(x, F + 1, 107); if (x == 41 || x == 46) v.put(x, F + 1, 107, at("monitor_lab", "north")); } v.weapon(47, F + 1, 107); v.put(41, 105, "stool_dark"); v.put(45, 105, "stool_dark"); v.put(48, 107, at("rack_lab", "north")); v.put(48, F + 1, 107, "screen_lab"); v.put(49, 107, at("rack_lab", "north")); v.put(38, 107, at("fridge", "east")); v.put(38, F + 1, 107, at("fridge", "east")); v.put(39, 107, at("fridge", "north")); v.put(39, F + 1, 107, at("fridge", "north"));
        for (int z = 102; z <= 105; z++) { v.shelf(38, F, z, "east", z == 103); v.shelf(38, F + 1, z, "east", false); } v.counter(43, 103, 47, 103, "north", 2); v.put(45, F + 1, 103, "lantern"); v.put(44, F + 1, 103, at("monitor_lab", "south"));
        // built into the south stair
        for (int x = 51; x <= 54; x++) { v.set(x, F, 102, at(x % 2 == 0 ? "drawers" : "locker_low", "north")); if (x < 54) v.set(x, F + 1, 102, x == 52 ? "screen_lab" : at("rack_lab", "north")); }
        // window walk below the deck: reading corner in the chamfer
        v.sofa(56, 107, 58, 107, "north"); v.put(57, 105, "table_low"); v.prop(57, F + .5, 105); v.put(59, 107, "planter_ivory"); v.put(59, F + 1, 107, "leaves_violet"); v.put(55, 107, at("bookcase", "north")); v.put(54, 107, at("bookcase", "north")); v.put(54, F + 1, 107, at("bookcase", "north")); v.put(55, F + 1, 107, "lantern"); v.put(63, 107, at("drawers", "north")); v.weapon(63, F + 1, 107); v.put(62, 107, at("counter_lab", "north")); v.prop(62, F + 1, 107); v.put(61, 107, at("counter_lab", "north")); v.prop(61, F + 1, 107);
        // terminal bay
        v.put(73, 97, at("rack_lab", "west")); v.put(73, F + 1, 97, "screen_lab");  v.put(72, 98, at("drawers", "north")); v.prop(72, F + 1, 98); v.put(73, 93, at("counter_lab", "west")); v.weapon(73, F + 1, 93);
        for (int z = 88; z <= 91; z++) { v.set(72, F, z, at(z % 2 == 0 ? "drawers" : "locker_low", "west")); if (z > 88) v.set(72, F + 1, z, z == 90 ? "screen_lab" : at("rack_lab", "west")); }
        v.put(73, 76, "planter_ivory"); v.put(73, F + 1, 76, "leaves_magenta"); v.put(73, 78, at("counter_lab", "west")); v.prop(73, F + 1, 78); v.put(73, 79, at("counter_lab", "west")); v.weapon(73, F + 1, 79); v.put(73, 80, at("console_lab", "west")); v.put(73, 81, "planter_ivory"); v.put(73, F + 1, 81, "leaves_violet"); v.put(64, 76, at("bench", "south")); v.put(65, 76, at("bench", "south"));
    }
    /** Violet beds around the strand, with gaps on the axes, and the vats that stand in them. */
    private static void garden(View v) {
        String[] plant = {"leaves_violet", "flower_violet", "fern", "leaves_magenta", "flower_magenta"}; int n = 0;
        for (int[] c : new int[][]{{54, 92}, {55, 91}, {56, 91}, {64, 91}, {65, 92}, {66, 93}, {66, 94}, {66, 100}, {65, 101}, {64, 102}, {63, 103}, {57, 91}, {63, 91}}) if (v.free(c[0], F, c[1]) && !v.d.reserved.contains(Deck.key(c[0], 0, c[1]))) bed(v, c[0], c[1], "planter_ivory", plant[n++ % plant.length]);
        for (int[] c : new int[][]{{62, 91}, {66, 95}, {63, 104}}) { v.put(c[0], c[1], "tank_cap"); int h = c[1] == 95 ? 7 : c[1] == 104 ? 3 : 5; for (int y = 1; y < h; y++) v.put(c[0], F + y, c[1], "tank_lab"); v.put(c[0], F + h, c[1], "tank_top"); v.up(c[0], F + h + 1, c[1], "pipe_alu"); }
        v.put(58, 91, at("bench", "south")); v.put(59, 91, at("bench", "south")); v.put(66, 98, at("bench", "west")); v.put(66, 99, at("bench", "west"));
        for (int[] c : new int[][]{{47, 89}, {47, 90}, {47, 88}}) v.put(c[0], c[1], c[1] == 89 ? at("bench", "east") : "planter_ivory"); v.put(47, F + 1, 88, "leaves_violet"); v.put(47, F + 1, 90, "leaves_magenta");
        v.divider(57, 87, 61, 87); v.put(58, 88, at("bench", "south")); v.put(60, 88, at("bench", "south"));
    }
    private static void upstairs(View v) {
        // archive loft
        for (int z = 80; z <= 86; z++) { v.put(38, UP, z, at("bookcase", "east")); if (z != 83) v.put(38, UP + 1, z, at("bookcase", "east")); else v.put(38, UP + 1, z, "lantern"); } 
        v.put(40, UP, 81, "table_ivory"); v.prop(40, UP + 1, 81); v.put(40, UP, 82, "table_ivory"); v.prop(40, UP + 1, 82); v.put(41, UP, 81, at("chair", "west")); v.put(41, UP, 82, at("chair", "west")); v.put(38, UP, 88, at("drawers", "east")); v.weapon(38, UP + 1, 88); v.put(38, UP, 89, at("console_lab", "east")); v.put(38, UP, 90, at("console_lab", "east")); v.put(38, UP, 91, at("rack_lab", "east")); v.put(40, UP, 86, at("sofa_lab_arm", "south")); v.put(41, UP, 86, at("sofa_lab_arm", "south"));
        // roof of the clean room: seminar table, planters
        for (int x = 42; x <= 45; x++) { v.put(x, UP, 104, "table_ivory"); if (x % 2 == 0) v.prop(x, UP + 1, 104); } for (int x = 42; x <= 45; x++) { v.put(x, UP, 103, at("chair", "south")); v.put(x, UP, 105, at("chair", "north")); }
        for (int x = 39; x <= 41; x++) v.put(x, UP, 107, at("bookcase", "north")); v.put(40, UP + 1, 107, "lantern"); v.put(38, UP, 104, "screen_lab"); v.put(38, UP + 1, 104, "screen_lab"); v.put(38, UP, 103, "screen_lab"); v.put(38, UP + 1, 103, "screen_lab"); v.put(38, UP, 102, "planter_ivory"); v.put(38, UP + 1, 102, "leaves_magenta"); v.put(48, UP, 107, at("drawers", "north")); v.weapon(48, UP + 1, 107); v.put(47, UP, 107, at("counter_lab", "north")); v.prop(47, UP + 1, 107);
        for (int x : new int[]{55, 61}) { v.put(x, UP, 107, "planter_ivory"); v.put(x, UP + 1, 107, "leaves_violet"); v.put(x + 1, UP, 107, at("bench", "north")); }
        v.put(73, UP, 96, at("counter_lab", "west")); v.prop(73, UP + 1, 96); v.put(73, UP, 97, at("console_lab", "west"));
        for (int[] p : new int[][]{{40, 84}, {40, 90}, {41, 102}, {46, 102}}) v.pendant(p[0], UP + 5, p[1]);
    }

    // ------------------------------------------------------------------ surfaces
    private static void overhead(View v) {
        skin(v, (a, y) -> y == 5 || y == 11 ? "panel_lab" : y > 5 ? a == 3 ? "ivory_rib" : "alu_panel" : a == 2 || a == 4 ? "ivory_panel" : a == 3 && y > 1 ? "ivory_tile" : null);
        straps(v, false, 47, 51, 79, 87); straps(v, true, 88, 92, 55, 61); straps(v, true, 95, 99, 41);
        for (int[] p : new int[][]{{54, 80}, {64, 94}, {57, 85}, {66, 86}, {70, 102}, {47, 103}}) if (v.free(p[0], F + 11, p[1]) && !v.d.sealed(p[0], F + 11, p[1])) for (int y = 12; y < 16; y++) air(v, p[0], F + y, p[1], "lightline");
        // skylight over the strand, coffers elsewhere
        v.cells((x, z) -> {
            double r = helix(x, z); int c = F + 16; if (r < 5.2) { boolean bar = x == HX || z == HZ; v.set(x, c, z, bar ? "ivory" : "glass_clear"); v.set(x, Frame.roof(Frame.zone(x, z)), z, bar ? "titanium" : "glass_clear"); if (v.get(x, c - 1, z) != null && r < 4.5) v.set(x, c - 1, z, null); return null; }
            if (Frame.rim(x, z) < 3) return null; int a = Math.floorMod(x - 38, 6), b = Math.floorMod(z - 76, 6); boolean edge = a == 0 || b == 0; if (v.get(x, c - 1, z) != null && Math.floorMod(x, 8) == 0 && r > 6.6 && v.get(x, c - 1, z).toString().startsWith("alu_panel")) v.set(x, c - 1, z, null);
            v.set(x, c, z, r < 8 ? "inlay_lab" : edge ? "ivory" : a == 1 || a == 5 || b == 1 || b == 5 ? "panel_lab" : "lamp_cool"); if (edge) air(v, x, c - 1, z, "ivory_panel"); return null;
        });
        v.banner(38, F + 9, 78);
    }
    private static void floor(View v) {
        v.floors((x, z) -> {
            double r = helix(x, z), q = Math.hypot(x - SX, z - SZ);
            if (r < 6) return "ivory_tile"; if (r < 7.2) return Math.floorMod(x + z, 3) == 0 ? "inlay_lab" : "floor2_lab"; if (q < 3.7) return q > 2.6 ? "floor2_lab" : "ivory_tile"; if (q < 4.6) return Math.floorMod(x + z, 2) == 0 ? "inlay_lab" : null;
            if (in(x, z, 38, 79, 43, 93)) return (x + z) % 2 == 0 ? "ivory_tile" : "floor2_lab"; if (in(x, z, 38, 100, 50, 107)) return (x + z) % 2 == 0 ? "ivory_tile" : "alu_panel"; if (in(x, z, 55, 76, 63, 82)) return (x + z) % 2 == 0 ? "ivory_tile" : "alu_panel";
            if (z >= 95 && z <= 99 && x < 54) return z == 95 || z == 99 ? "floor2_lab" : z == 97 && x % 2 == 0 ? "inlay_lab" : "ivory_tile"; if (x >= 47 && x <= 51 && z < 83) return x == 47 || x == 51 ? "floor2_lab" : x == 49 && z % 2 == 0 ? "inlay_lab" : "ivory_tile";
            return Math.floorMod(x - z, 8) == 0 || Math.floorMod(x + z, 8) == 0 ? "floor2_lab" : null;
        });
    }
}
