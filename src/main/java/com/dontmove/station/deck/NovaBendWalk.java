package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaBendKit.*;

/** The Kite Walk, the arm from the corner south to the reactor gate. */
final class NovaBendWalk {
    private NovaBendWalk() {}

    static void build(View v) {
        Side w = new Side(v, false, 29, 1), e = new Side(v, false, 40, -1);
        // ---- west side, tall fronts: kite maker, noodle bar, arcade, a window on the little court of space
        w.shop(-4, 3, "lab", "wood", "wood_dark", ".S..C.", null); w.awning(-3, 2, "lab"); w.house(-4, 3, "wall_lab", "wood_dark", "lab", F + 9, 4);
        w.house(4, 9, "wall_life", "titanium_panel", "life", F + 12, 7);
        w.shop(10, 15, "reactor", "wood", "wood_dark", ".C.S", null); w.house(10, 15, "wall_cafeteria", "wood_dark", "reactor", F + 10, 2);
        w.shop(15, 20, "comms", "wall_comms", "titanium_panel", "....", null); w.house(16, 20, "wall_comms", "titanium_panel", "comms", F + 12, 5);
        for (int z = 16; z < 20; z++) { if (z == 18) { PrimeWaysKit.item(v, 30, F, z, "east", 'S', "comms"); continue; } String a = z % 2 == 0 ? "arcade_pink" : "arcade_lime"; v.put(30, F, z, face(a + "_low", "east")); v.put(30, F + 1, z, face(a, "east")); }
        w.row(22, 1, "life", "ob"); w.house(21, 25, "wall_hydro", "ivory_panel", "hydro", F + 8, 1);
        w.house(26, 31, "wall_reactor", "titanium_panel", "reactor", F + 11, 6);

        // ---- east side, under the arcade: ship's chandler, reading room, aquarium keeper, the long window
        e.shop(-6, 2, "engineering", "titanium_panel", "titanium_panel", ".S..D..", null); NovaBendRow.sign(e, -4, 0, "engineering");
        e.shop(2, 11, "life", "wood", "wood_dark", "k.o.o.kD", null); NovaBendRow.sign(e, 4, 9, "life"); for (int z = 4; z <= 8; z++) soft(v, 38, F, z, "rug_life");
        for (int z = 17; z <= 19; z++) for (int y = F + 1; y < F + 5; y++) e.paint(z, y, y == F + 1 ? "panel_lab" : y == F + 4 ? "wood_dark" : z == 18 ? "screen_lab" : "wall_lab");
        e.shop(20, 24, "comms", "wall_comms", "titanium_panel", ".C.", null); NovaBendRow.sign(e, 21, 23, "comms");
        e.row(25, 1, "reactor", ".b...b.");

        // ---- the street itself is clear but for the drum that holds the dragon's line
        v.put(35, 10, "titanium"); v.put(34, 10, "titanium_panel"); v.put(36, 10, "titanium_panel"); v.put(34, F + 1, 10, "titanium_rib[axis=y]"); v.put(36, F + 1, 10, "titanium_rib[axis=y]");
        v.machine(33, 75, 10, "kite"); gate(v);
    }
    /** The duct that crosses before the reactor is the lintel of its gate. */
    private static void gate(View v) {
        for (int x = 30; x < 40; x++) for (int z = 25; z <= 31; z++) {
            if (duct(v, x, z)) { if (!sweep(x, 71, z)) soft(v, x, 71, z, z == 28 ? "strip_reactor[axis=x]" : (z & 1) == 0 ? "titanium_panel" : "titanium_tile"); continue; }
            for (int y = 72; y < 76; y++) soft(v, x, y, z, y == 72 ? "hazard" : y == 74 ? "strip_reactor[axis=x]" : "titanium_panel");
        }
    }
}
