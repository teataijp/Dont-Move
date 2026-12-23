package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaBendKit.*;

/** The Kite Walk, the arm from the corner south to the reactor gate. */
final class NovaBendWalk {
    private NovaBendWalk() {}

    static void build(View v) {
        Side w = new Side(v, false, 29, 1), e = new Side(v, false, 40, -1);
        // ---- west side, tall fronts: kite maker, noodle bar, arcade, a window on the little court of space
        w.shop(-4, 3, "lab", "wood", "wood_dark", "SvSkCs", ".n.C.."); w.awning(-3, 2, "lab"); w.house(-4, 3, "wall_lab", "wood_dark", "lab", F + 9, 4); w.balcony(-2, 1, F + 5, "flower_violet");
        w.house(4, 9, "wall_life", "titanium_panel", "life", F + 12, 7);
        w.shop(10, 15, "reactor", "wood", "wood_dark", "wwSk", "nC.C"); w.house(10, 15, "wall_cafeteria", "wood_dark", "reactor", F + 10, 2); w.balcony(11, 14, F + 9, "leaves_green");
        for (int z = 11; z <= 14; z++) if (z != 12) v.put(32, z, "stool"); for (int z = 10; z <= 15; z++) w.soft(z, F + 3, 2, (z & 1) == 0 ? "wall_reactor_slab[type=top]" : "ivory_slab[type=top]");
        w.shop(15, 20, "comms", "wall_comms", "titanium_panel", "....", null); w.house(16, 20, "wall_comms", "titanium_panel", "comms", F + 12, 5);
        for (int z = 16; z < 20; z++) { if (z == 18) { PrimeWaysKit.item(v, 30, F, z, "east", 'S', "comms"); continue; } String a = z % 2 == 0 ? "arcade_pink" : "arcade_lime"; v.put(30, F, z, face(a + "_low", "east")); v.put(30, F + 1, z, face(a, "east")); }
        w.row(21, 1, "life", "poof"); w.house(21, 25, "wall_hydro", "ivory_panel", "hydro", F + 8, 1);
        w.house(26, 31, "wall_reactor", "titanium_panel", "reactor", F + 11, 6); w.row(31, 1, "reactor", "D"); v.put(31, 31, "barrel");

        // ---- east side, under the arcade: ship's chandler, reading room, aquarium keeper, the long window
        e.shop(-6, 2, "engineering", "titanium_panel", "titanium_panel", "lSxdSrB", "C..C.D."); NovaBendRow.sign(e, -4, 0, "engineering");
        e.shop(2, 11, "life", "wood", "wood_dark", "kkoSokkD", null); NovaBendRow.sign(e, 4, 9, "life"); for (int z = 4; z <= 8; z++) soft(v, 38, F, z, "rug_life");
        for (int z = 17; z <= 19; z++) for (int y = F + 1; y < F + 5; y++) e.paint(z, y, y == F + 1 ? "panel_lab" : y == F + 4 ? "wood_dark" : z == 18 ? "screen_lab" : "wall_lab");
        e.shop(20, 24, "comms", "wall_comms", "titanium_panel", "SCs", null); NovaBendRow.sign(e, 21, 23, "comms");
        e.row(25, 1, "reactor", "gf...fg"); for (int z = 27; z <= 29; z++) v.put(38, z, face("bench", "east"));

        // ---- in the street, staggered so that no line of sight runs its whole length
        for (int x = 34; x <= 36; x++) { v.put(x, -2, "planter_wood"); v.put(x, F + 1, -2, x == 35 ? "leaves_violet" : "leaves_deep"); } for (int y = 2; y < 4; y++) soft(v, 35, F + y, -2, y == 2 ? "leaves_violet" : "wall_lab_slab"); v.put(34, -1, face("bench", "south")); v.put(35, -1, face("bench", "south"));
        PrimeWaysKit.item(v, 36, F, -1, "south", 'C', "lab");
        column(v); winch(v); tables(v); anchor(v);
        for (int z = 26; z <= 28; z++) { v.put(34, z, "planter_titanium"); v.put(34, F + 1, z, z == 27 ? "leaves_magenta" : "fern"); }
        v.machine(33, 75, 10, "kite"); gate(v);
    }
    /** The duct that crosses before the reactor is the lintel of its gate. */
    private static void gate(View v) {
        for (int x = 30; x < 40; x++) for (int z = 25; z <= 31; z++) {
            if (duct(v, x, z)) { if (!sweep(x, 71, z)) soft(v, x, 71, z, z == 28 ? "strip_reactor[axis=x]" : (z & 1) == 0 ? "titanium_panel" : "titanium_tile"); continue; }
            for (int y = 72; y < 76; y++) soft(v, x, y, z, y == 72 ? "hazard" : y == 74 ? "strip_reactor[axis=x]" : "titanium_panel");
        }
    }
    /** Poster column: news, weather and lost property on four sides. */
    private static void column(View v) {
        for (int x = 35; x <= 36; x++) for (int z = 4; z <= 5; z++) for (int y = 0; y < 7; y++) v.put(x, F + y, z, y == 0 ? "titanium" : y == 1 ? "wood_dark" : y == 6 ? "titanium_panel" : y == 5 ? "strip_lounge" + (z == 4 ? "[axis=x]" : "[axis=z]") : (x + y + z) % 3 == 0 ? "screen_command" : (x + y + z) % 3 == 1 ? "screen_reactor" : "screen_lounge");
        v.put(34, 4, face("bench", "west")); v.put(34, 5, face("bench", "west"));
    }
    /** Where the dragon is held: a drum in an iron frame between crates of spare line. */
    private static void winch(View v) {
        v.put(35, 10, "titanium"); v.put(34, 10, "titanium_panel"); v.put(36, 10, "titanium_panel"); v.put(34, F + 1, 10, "titanium_rib[axis=y]"); v.put(36, F + 1, 10, "titanium_rib[axis=y]");
        PrimeWaysKit.item(v, 36, F, 11, "east", 'D', "cargo"); v.put(34, 11, "barrel"); v.put(35, 11, "crate"); v.prop(35, F + 1, 11); v.put(35, 9, "hazard"); 
    }
    private static void tables(View v) {
        v.put(35, 14, "table_wood"); v.prop(35, F + 1, 14); v.put(35, 13, face("chair", "south")); v.put(36, 14, face("chair", "west")); v.put(34, 16, "table_wood"); v.prop(34, F + 1, 16); v.put(35, 16, face("chair", "west")); v.put(34, 17, face("chair", "north")); 
        v.put(34, F + 1, 16, "lantern");
    }
    /** The first ship's anchor on its plinth, in sight of the reactor door and the freight passage. */
    private static void anchor(View v) {
        for (int x = 34; x <= 36; x++) for (int z = 21; z <= 23; z++) v.put(x, z, z == 22 ? "titanium_panel" : "strip_reactor[axis=x]");
        // crown and flukes, too steep to climb; shank, stock and a riding light
        for (int z = 21; z <= 23; z++) for (int y = 1; y < 3; y++) if (z != 22) v.put(35, F + y, z, "alu_panel"); for (int y = 1; y < 6; y++) v.put(35, F + y, 22, "alu_panel");
        v.put(35, F + 2, 20, "alu"); v.put(35, F + 2, 24, "alu"); v.put(35, F + 3, 20, face("alu_stairs", "north")); v.put(35, F + 3, 24, face("alu_stairs", "south"));
        v.put(35, F + 5, 21, "wood_dark"); v.put(35, F + 5, 23, "wood_dark"); v.put(35, F + 6, 22, "lantern");
        v.put(34, F + 1, 21, "planter_titanium"); v.put(34, F + 2, 21, "fern");
    }
}
