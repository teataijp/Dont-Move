package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaBendKit.*;

/** Lantern Row, the arm from the Round Hall to the corner, and the corner itself under its clock. */
final class NovaBendRow {
    private NovaBendRow() {}

    static void build(View v) {
        Side n = new Side(v, true, -15, 1), s = new Side(v, true, -4, -1);
        // ---- north side, under the arcade: post office, tea house, lamp maker, clockmaker
        n.shop(8, 12, "command", "wood", "wood_dark", "lSl", null); sign(n, 9, 11, "command");
        n.shop(18, 22, "cafeteria", "wood", "wood_dark", "wSw", "C.n"); n.awning(19, 21, "cafeteria"); v.put(21, F + 1, -13, "lantern");
        n.shop(22, 26, "lounge", "wood_dark", "wood_dark", "sSk", ".nD"); sign(n, 23, 25, "lounge"); v.put(24, F + 1, -13, "lantern");
        n.row(27, 1, "cafeteria", "fbg"); for (int x = 27; x <= 29; x++) { n.paint(x, F + 1, "wood"); n.paint(x, F + 2, x == 28 ? "lamp_warm" : "wood"); n.paint(x, F + 3, "wood_dark"); }
        n.shop(30, 37, "command", "wood", "wood_dark", "kSmdSr", "C.nD.."); sign(n, 32, 35, "command"); v.put(33, F + 1, -13, "lantern"); n.row(38, 1, "command", "yp");

        // ---- south side, tall fronts under the open sky: florist, bakery, the plane tree, bookbinder
        s.shop(8, 12, "hydro", "ivory", "wood_dark", "vSf", null); s.awning(9, 11, "hydro"); s.house(8, 12, "wall_hydro", "wood_dark", "hydro", F + 11, 3); s.balcony(9, 11, F + 9, "flower_magenta");
        s.house(13, 17, "wall_cafeteria", "wood", "cafeteria", F + 9, 5);
        s.shop(18, 22, "cafeteria", "wall_cafeteria", "wood_dark", "wCS", null); s.awning(19, 21, "cafeteria"); s.house(18, 22, "wall_medical", "wood_dark", "cafeteria", F + 12, 1);
        s.shop(27, 30, "lounge", "wood", "wood_dark", "kD", null); s.house(26, 29, "wall_lounge", "wood_dark", "lounge", F + 10, 2); for (int y = F + 5; y < F + 9; y++) s.soft(30, y, 1, "wood_dark"); s.soft(30, F + 9, 1, "lantern"); // the corner post stays below the clock
        for (int x = 23; x <= 26; x++) for (int y = F + 1; y < F + 6; y++) s.paint(x, y, y < F + 3 && hash(x, y, 3) == 0 ? "moss" : "wood_dark");
        tree(v);

        // ---- in the street
        kiosk(v); stall(v);
        v.put(25, -9, "planter_wood"); v.put(25, F + 1, -9, "leaves_amber"); v.put(26, -9, face("bench", "south"));
        corner(v);
        strings(v);
    }
    /** Hanging board over a shop: colour, lit edge above and below. */
    static void sign(Side s, int a0, int a1, String k) { for (int a = a0; a <= a1; a++) { s.soft(a, F + 5, 1, "panel_" + k); s.soft(a, F + 6, 1, "neon_" + k + "[facing=" + s.f() + ",half=bottom]"); } }

    /** The old plane tree: trunk against the south wall, crown above the carriage. */
    private static void tree(View v) {
        for (int x = 23; x <= 26; x++) for (int z = -6; z <= -5; z++) { v.put(x, z, "planter_wood"); if (x == 25 && z == -6 || x == 24 && z == -5) continue; v.put(x, F + 1, z, hash(x, z, 3) == 0 ? "flower_amber" : hash(x, z, 3) == 1 ? "fern" : "leaves_deep"); }
        for (int y = 1; y < 13; y++) soft(v, 25, F + y, -6, "bark"); for (int y = 1; y < 4; y++) soft(v, 24, F + y, -5, "bark"); soft(v, 24, F + 4, -6, "bark"); 
        for (int i = 1; i < 4; i++) { leaf(v, 25 - i, F + 6 + i / 2, -6, "bark[axis=x]"); leaf(v, 25 + i, F + 8 + i / 2, -6, "bark[axis=x]"); }
        // trained along the wall, so the clock stays in sight from the hall
        for (int x = 19; x <= 30; x++) for (int y = F + 6; y < F + 14; y++) for (int z = -6; z <= -5; z++) { double p = (x - 24.6) / 5.2, q = (y - F - 9.3) / 4.1, r = p * p + q * q + .35 * Math.sin(x * 1.7 + y * 1.1); if (r < (z == -5 ? 1 : .72) && hash(x + y, z, 7) != 0) leaf(v, x, y, z, hash(x, y, 9) == 0 ? "leaves_green" : "leaves_amber"); }
        soft(v, 22, 69, -6, "chandelier");
    }
    /** The Daily Orbit: a little newsstand with a face to every side; behind it nobody at the hall door sees down the row. */
    private static void kiosk(View v) {
        for (int x = 10; x <= 12; x += 2) for (int z = -11; z <= -9; z += 2) for (int y = 0; y < 3; y++) v.put(x, F + y, z, y == 0 ? "wood_dark" : "rod");
        for (int y = 0; y < 3; y++) v.put(11, F + y, -10, y == 0 ? "wood_dark" : y == 1 ? "screen_command" : "lamp_warm");
        PrimeWaysKit.item(v, 10, F, -10, "west", 'S', "command"); PrimeWaysKit.item(v, 12, F, -10, "east", 'C', "command"); PrimeWaysKit.item(v, 11, F, -11, "north", 's', "command"); PrimeWaysKit.item(v, 11, F, -9, "south", 'D', "command");
        for (int x = 9; x <= 13; x++) for (int z = -12; z <= -9; z++) { boolean rim = x == 9 || x == 13 || z == -12; soft(v, x, F + 3, z, rim ? (x + z & 1) == 0 ? "wall_reactor_slab[type=bottom]" : "ivory_slab[type=bottom]" : "wood_dark"); }
        for (int x = 10; x <= 12; x++) for (int z = -11; z <= -10; z++) soft(v, x, F + 4, z, x == 11 ? "panel_command" : "wood_slab"); 
    }
    /** Fruit stall under striped cloth, half beneath the arcade. */
    private static void stall(View v) {
        String[] back = {"X", "D", "B"}, front = {"C", "n", "C"};
        for (int i = 0; i < 3; i++) { PrimeWaysKit.item(v, 19 + i, F, -10, "north", back[i].charAt(0) == 'X' ? 'C' : back[i].charAt(0), "hydro"); PrimeWaysKit.item(v, 19 + i, F, -9, "south", front[i].charAt(0), "hydro"); }
        v.put(20, F + 1, -9, "crop"); 
        for (int x : new int[]{18, 22}) for (int y = 0; y < 3; y++) v.put(x, F + y, -10, y == 0 ? "wood" : "rod");
        for (int x = 18; x <= 22; x++) for (int z = -11; z <= -9; z++) { String s = (x & 1) == 0 ? "wall_hydro_slab" : "ivory_slab"; soft(v, x, F + 3, z, s + (z == -10 ? "[type=top]" : "[type=bottom]")); }
        for (int x = 18; x <= 22; x++) soft(v, x, F + 4, -10, x % 2 == 0 ? "wall_hydro_slab" : "ivory_slab");
        v.put(20, F + 2, -10, "chandelier");
    }

    /** Below the clock: a ring of seats and green round the carriage post, on a dial in the paving. */
    private static void corner(View v) {
        for (int x = 32; x <= 34; x++) for (int z = -9; z <= -7; z++) { if (x == 33 && z == -8) continue; boolean c = x != 33 && z != -8; if (c) { v.put(x, z, "planter_wood"); v.put(x, F + 1, z, x < z + 41 ? "leaves_amber" : "leaves_deep"); } else v.put(x, z, face("bench", x < 33 ? "west" : x > 33 ? "east" : z < -8 ? "north" : "south")); }
        // porter's cart between the engineering door and the row
        v.put(36, -11, "crate"); v.put(36, -10, face("drawers", "south")); v.weapon(36, F + 1, -10); v.put(37, -11, "crate"); v.put(37, F + 1, -11, "crate"); v.put(37, -10, "barrel");
        // the clock hangs from the frame of its own skylight
        v.machine(32, 76, -7, "clockwork");
    }
    /** The iron the clock hangs from; drawn after the skylights. */
    static void hanger(View v) {
        for (int x : new int[]{30, 35}) for (int z = -9; z <= -5; z++) v.set(x, SKY + 1, z, "titanium_rib[axis=z]"); for (int x = 31; x <= 34; x++) v.set(x, SKY + 1, -7, "titanium_rib[axis=x]");
    }
    /** Lanterns across the open part of the row. */
    private static void strings(View v) {
        for (int x : new int[]{11, 17}) for (int z = -8; z <= -6; z++) { soft(v, x, F + 13, z, "cable"); if (z != -7) soft(v, x, F + 12, z, "chandelier"); }
    }
}
