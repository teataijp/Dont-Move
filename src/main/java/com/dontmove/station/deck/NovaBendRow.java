package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaBendKit.*;

/** Lantern Row, the arm from the Round Hall to the corner, and the corner itself under its clock. */
final class NovaBendRow {
    private NovaBendRow() {}

    static void build(View v) {
        Side n = new Side(v, true, -15, 1), s = new Side(v, true, -4, -1);
        // ---- north side, under the arcade: post office, tea house, lamp maker, clockmaker
        n.shop(8, 12, "command", "wood", "wood_dark", ".S.", null); sign(n, 9, 11, "command");
        n.shop(18, 22, "cafeteria", "wood", "wood_dark", "C.C", null);
        n.shop(30, 37, "command", "wood", "wood_dark", ".D..C.", null); sign(n, 32, 35, "command");

        // ---- south side, tall fronts under the open sky: florist, bakery, bookbinder
        s.shop(8, 12, "hydro", "ivory", "wood_dark", "f.D", null); s.awning(9, 11, "hydro"); s.house(8, 12, "wall_hydro", "wood_dark", "hydro", F + 11, 3);
        s.house(13, 17, "wall_cafeteria", "wood", "cafeteria", F + 9, 5);
        s.shop(18, 22, "cafeteria", "wall_cafeteria", "wood_dark", "C.S", null); s.awning(19, 21, "cafeteria"); s.house(18, 22, "wall_medical", "wood_dark", "cafeteria", F + 12, 1);
        s.shop(27, 30, "lounge", "wood", "wood_dark", ".D", null); s.house(26, 29, "wall_lounge", "wood_dark", "lounge", F + 10, 2); for (int y = F + 5; y < F + 9; y++) s.soft(30, y, 1, "wood_dark"); s.soft(30, F + 9, 1, "lantern"); // the corner post stays below the clock
        for (int x = 23; x <= 26; x++) for (int y = F + 1; y < F + 6; y++) s.paint(x, y, y < F + 3 && hash(x, y, 3) == 0 ? "moss" : "wood_dark");
        v.put(24, -5, face("bench", "north")); v.put(25, -5, face("bench", "north"));
        // the clock hangs from the frame of its own skylight over bare paving
        v.machine(32, 76, -7, "clockwork");
    }
    /** Hanging board over a shop: colour, lit edge above and below. */
    static void sign(Side s, int a0, int a1, String k) { for (int a = a0; a <= a1; a++) { s.soft(a, F + 5, 1, "panel_" + k); s.soft(a, F + 6, 1, "neon_" + k + "[facing=" + s.f() + ",half=bottom]"); } }


    /** The iron the clock hangs from; drawn after the skylights. */
    static void hanger(View v) {
        for (int x : new int[]{30, 35}) for (int z = -9; z <= -5; z++) v.set(x, SKY + 1, z, "titanium_rib[axis=z]"); for (int x = 31; x <= 34; x++) v.set(x, SKY + 1, -7, "titanium_rib[axis=x]");
    }
}
