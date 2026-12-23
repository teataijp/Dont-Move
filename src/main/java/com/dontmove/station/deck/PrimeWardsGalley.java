package com.dontmove.station.deck;

import com.dontmove.core.Room;

import static com.dontmove.station.deck.PrimeWards.*;

/**
 * The Cafeteria, x -62..-33, z -30..6: a food hall under a timber vault. The south door leads under the mezzanine and out to the bar,
 * from which a copper brew tower climbs to the ridge. Open kitchen in the corner, market stalls forward, booths and an arcade to port.
 */
final class PrimeWardsGalley {
    private PrimeWardsGalley() {}
    static void build(Deck d) {
        View v = new View(d, Room.CAFETERIA, "cafeteria");
        levels(v); beams(v); bar(v);
        v.task("04/stove", -62, -28, "east"); v.task("04/prep", -62, -24, "east"); v.task("04/serve", -58, -18, "south"); v.task("04/order", -48, -3, "south"); v.area(14, -39, -7);
        kitchen(v); market(v); hall(v); booths(v); arcade(v); lobby(v); mezzanine(v); lid(v);
    }

    private static String plank(int x, int z) { return (x + z & 1) == 0 ? "wood" : "wood_dark"; }

    private static void levels(View v) {
        for (int x = -62; x <= -33; x++) for (int z = -3; z <= 6; z++) if (x < -50 || x > -37 && z <= 0) v.set(x, UP - 1, z, z == -3 || x == -51 || x == -36 ? "wood_dark" : plank(x, z));
        // round the hall: over the windows, across behind the tower, back along the trunk beam
        for (int z = -22; z < -3; z++) for (int x = -52; x <= -33; x++) if (x < -50 || x > -37 && (x < -34 || z < -10) || z < -19) v.set(x, UP - 1, z, x == -36 || x == -51 || z == -20 && x > -51 && x < -36 ? "wood_dark" : plank(x, z));
        for (int x = -50; x <= -37; x++) soft(v, x, UP - 2, -20, "strip_cafeteria[axis=x]"); for (int z = -20; z <= 0; z++) soft(v, -36, UP - 2, z, "strip_cafeteria[axis=z]");
        v.flight(-34, -4, "north", 2, "wood", "wood_dark"); v.flight(-55, -4, "north", 2, "wood", "wood_dark");
        // light line and timber posts along both edges
        for (int x = -62; x <= -33; x++) for (int z : new int[]{-3}) if (x < -52 && v.free(x, UP - 2, z)) v.set(x, UP - 2, z, x % 6 == 0 ? "wood_dark" : "strip_cafeteria[axis=x]"); for (int z = 0; z <= 6; z++) v.set(-51, UP - 2, z, "strip_cafeteria[axis=z]");
        for (int[] p : new int[][]{{-36, 0}, {-36, -5}, {-36, -10}, {-51, -3}, {-57, -3}, {-51, 1}, {-51, 6}, {-52, -9}, {-52, -15}, {-42, -20}, {-38, -20}}) for (int y = 0; y < 5; y++) v.set(p[0], F + y, p[1], y == 0 ? "titanium" : y == 4 ? "wood_dark" : "wood");
        for (int[] q : new int[][]{{-56, -53}}) for (int i = 0; i < 6; i++) for (int x : new int[]{q[0], q[1]}) { int y = UP - 1 - i, z = -4 - i; if (x == q[1] && q[0] == q[1] && !v.free(x, F, z)) continue; for (int h = F; h <= y; h++) v.put(x, h, z, h == F ? "titanium" : h == y ? "strip_cafeteria[axis=z]" : "wood"); v.put(x, y + 1, z, "wood_slab"); }
        // a green niche in the end of the window stair, seen from the south door
        for (int x = -34; x <= -33; x++) for (int y = 1; y < 5; y++) v.set(x, F + y, -4, y == 1 ? "panel_cafeteria" : y == 4 ? "strip_cafeteria[axis=x]" : (x + y) % 2 == 0 ? "leaves_amber" : "leaves_green");
        // living pictures between the pilasters of the inner wall
        for (int[] b : new int[][]{{-15, 8}, {-7, 8}, {1, 7}}) for (int z = b[0]; z < b[0] + 3; z++) for (int y = b[1]; y < b[1] + 5; y++) { boolean edge = y == b[1] || y == b[1] + 4; v.set(-63, F + y, z, edge ? "wood_dark" : (z * 5 + y * 3) % 4 == 0 ? "leaves_amber" : (z + y) % 3 == 0 ? "moss" : "leaves_green"); }
        for (int z = -7; z <= -4; z++) for (int y = 1; y < Math.min(4, -z); y++) { v.set(-53, F + y, z, y == 1 ? at("rack_cafeteria", "east") : z == -7 ? "wood" : "screen_cafeteria"); if (z < -4) v.set(-56, F + y, z, y == 2 ? "panel_cafeteria" : at("bookcase", "west")); }
    }

    private static void beams(View v) {
        String p = "wood", r = "wood_dark", c = "wood_dark";
        beam(v, -50, -30, -50, 6, p, r, c); beam(v, -44, -30, -44, 6, p, r, c); beam(v, -44, -28, -33, -28, p, r, c); beam(v, -44, -22, -33, -22, p, r, c); beam(v, -44, -1, -33, -1, p, r, c); beam(v, -44, 5, -33, 5, p, r, c);
        for (int z : new int[]{-17, -8}) for (int x : new int[]{-50, -44}) pier(v, x, z, false, "wood", "wood");
    }

    /** Bar island: dishes ride round it on a belt, bottles fill the core, the brew tower stands on it. */
    private static void bar(View v) {
        for (int x = -44; x <= -38; x++) for (int z = -14; z <= -11; z++) if (x == -44 || x == -38 || z == -14 || z == -11) v.put(x, z, at("counter_cafeteria", z == -11 ? "south" : z == -14 ? "north" : x == -44 ? "west" : "east"));
        for (int x = -42; x <= -40; x++) { v.put(x, -13, "wood"); for (int y = 1; y < 5; y++) v.put(x, F + y, -13, y == 4 ? "wood" : at("bottle_shelf", "south")); }
        v.machine(-41, F + 5, -13, "neon", "west"); v.machine(-41, F + 8, -12, "brew");
        // the copper stands on a ring beam carried by four slim posts at the corners of the bar
        for (int x : new int[]{-43, -39}) for (int y = 0; y < 5; y++) v.put(x, F + y, -13, y == 0 ? "wood_dark" : "strip_cafeteria"); for (int x = -43; x <= -39; x++) v.set(x, F + 4, -13, "wood_dark");
        for (int x : new int[]{-43, -41, -39}) { v.put(x, -10, "stool"); v.put(x, -15, "stool"); } v.put(-37, -13, "stool"); v.put(-37, -12, "stool"); v.put(-45, -13, "stool");
    }

    private static void kitchen(View v) {
        // cooking line under a steel hood, stars over the pans
        String[] line = {"stove", "stove", "sink", "counter_cafeteria", "counter_cafeteria", "stove", "fridge"};
        for (int i = 0; i < line.length; i++) { int x = -58 + i; v.put(x, -30, at(line[i], "south")); for (int y = 4; y < 6; y++) v.put(x, F + y, -30, y == 4 ? "alu" : "alu_panel"); v.put(x, F + 4, -29, "alu_slab[type=top]"); v.put(x, F + 5, -29, "alu_panel"); }
        for (int x : new int[]{-57, -53}) for (int y = 6; y < 14; y++) soft(v, x, F + y, -30, "alu"); v.put(-52, F + 1, -30, at("fridge", "south")); v.prop(-55, F + 1, -30); v.prop(-54, F + 1, -30);
        v.shelf(-59, F, -30, "south", true); v.shelf(-59, F + 1, -30, "south", false); v.put(-60, -30, "crate"); v.put(-60, F + 1, -30, "crate");
        v.hazard("stove", Hazard.Kind.HEAT, new double[]{-58, F + .9, -30, -56, F + 1.6, -29}, new double[]{0, .2, .25}, 160, 40, 80, 0, 2);
        v.floor(-57, -29, "hotplate"); v.hazard("spill", Hazard.Kind.HEAT, new double[]{-57, F, -29, -56, F + .4, -28}, new double[]{0, .15, .2}, 140, 30, 60, 50, 1);
        // butcher's island with a pot rack
        v.counter(-57, -24, -54, -24, "north", 1); v.counter(-57, -23, -54, -23, "south", 2); v.weapon(-55, F + 1, -23); for (int x = -57; x <= -54; x++) for (int z = -24; z <= -23; z++) if ((x + z) % 2 == 0) soft(v, x, F + 4, z, "lantern"); for (int x = -57; x <= -54; x++) for (int z = -24; z <= -23; z++) soft(v, x, F + 5, z, "wood_dark"); for (int x : new int[]{-57, -54}) for (int y = 6; y < 14; y++) soft(v, x, F + y, -24, "rod");
        // wall between kitchen and lane, half glass, with a door
        glazing(v, -51, -30, -51, -18, 5, "wood_dark", "glass_clear", "wood"); for (int z : new int[]{-30, -27, -24, -21, -18}) for (int y = 0; y < 5; y++) v.set(-51, F + y, z, y == 0 ? "titanium" : y == 4 ? "wood_dark" : "strip_cafeteria"); gate(v, -51, -26, -51, -25);
        // the great oven: a domed hearth under a chimney that climbs to the ceiling
        for (int x = -57; x <= -54; x++) for (int z = -21; z <= -20; z++) for (int y = 0; y < 14; y++) { boolean mid = x == -56 || x == -55; if (y > 4 && !mid) continue; soft(v, x, F + y, z, y == 0 ? "titanium" : y < 3 && mid && z == -21 ? "hotplate" : y == 4 || y == 9 ? "wood_dark" : y > 4 ? "panel_cafeteria" : "wall_cafeteria"); }
        for (int x : new int[]{-57, -54}) soft(v, x, F + 5, -20, "wood_slab"); v.put(-58, -21, "crate"); v.prop(-58, F + 1, -21); v.put(-58, -20, "crate"); v.put(-58, F + 1, -20, "crate");
        // larder shelves high on the tiled wall, a board with the day's orders above
        for (int z = -29; z <= -19; z++) { v.put(-62, F + 4, z, "wood_slab[type=top]"); int m = Math.floorMod(z, 4); v.put(-62, F + 5, z, m == 0 ? "leaves_green" : m == 1 ? at("bottle_shelf", "east") : m == 2 ? "fern" : at("shelf", "east")); }
        for (int z = -28; z <= -20; z++) for (int y = 8; y < 12; y++) { boolean edge = z == -28 || z == -20 || y == 8 || y == 11; v.set(-63, F + y, z, edge ? "wood_dark" : z == -24 ? "wood" : "screen_cafeteria"); }
        for (int x = -57; x <= -54; x++) if (x % 2 == 0) v.put(x, F + 1, -24, x == -56 ? at("bottle_shelf", "north") : "lantern");
        // the pass
        v.counter(-62, -18, -60, -18, "south", 1); v.put(-62, F + 1, -18, "lantern"); v.counter(-55, -18, -54, -18, "south", 1); v.put(-59, -18, "titanium_panel"); v.put(-59, F + 1, -18, "lantern"); gate(v, -53, -18, -52, -18);
        for (int x = -62; x <= -52; x++) { v.set(x, F + 5, -18, x % 5 == 0 ? "wood_dark" : "strip_cafeteria[axis=x]"); v.set(x, F + 6, -18, "wood"); } for (int x : new int[]{-60, -55}) for (int y = 7; y < 14; y++) soft(v, x, F + y, -18, "rod");
        v.put(-62, -26, at("drawers", "east")); v.prop(-62, F + 1, -26); v.put(-62, -25, at("rack_cafeteria", "east")); v.put(-62, F + 1, -25, at("shelf", "east")); v.put(-62, -22, at("fridge", "east")); v.put(-62, F + 1, -22, at("fridge", "east")); v.put(-62, -21, at("fridge", "east")); v.put(-62, F + 1, -21, at("fridge", "east")); v.shelf(-62, F, -20, "east", true); v.shelf(-62, F + 1, -20, "east", false);
        v.machine(-57, F + 9, -17, "neon", "south");
    }

    /** Three stalls under coloured awnings at the windows of the Rose Bridge lane. */
    private static void market(View v) {
        String[] cloth = {"lounge", "hydro", "reactor"};
        for (int i = 0; i < 3; i++) {
            int x = -43 + i * 3; String c = cloth[i];
            for (int k = 0; k < 3; k++) {
                v.put(x + k, -29, at("counter_" + (i == 0 ? "cafeteria" : c), "south")); if (k != 1) v.prop(x + k, F + 1, -29); else v.put(x + k, F + 1, -29, i == 0 ? "lantern" : i == 1 ? "flower_white" : at("monitor_cafeteria", "south"));
                v.put(x + k, -30, i == 1 ? "planter_wood" : at(i == 0 ? "drawers" : "fridge", "south")); v.put(x + k, F + 1, -30, i == 1 ? k == 1 ? "leaves_amber" : "leaves_green" : at("bottle_shelf", "south"));
                v.put(x + k, F + 4, -30, k % 2 == 0 ? "wall_" + c : "ivory"); v.put(x + k, F + 4, -29, (k % 2 == 0 ? "wall_" + c : "ivory") + "_slab[type=top]"); v.put(x + k, F + 3, -28, (k % 2 == 0 ? "wall_" + c : "ivory") + "_slab[type=top]"); v.put(x + k, F + 5, -30, "neon_" + c + "[facing=south,half=bottom]");
            }
            if (i < 2) for (int y = 2; y < 4; y++) v.put(x + 2, F + y, -30, "wood_dark");
        }
        for (int z = -30; z <= -29; z++) { v.put(-34, z, "crate"); v.prop(-34, F + 1, z); } v.put(-33, -30, "barrel"); v.put(-33, -29, at("drawers", "west")); v.weapon(-33, F + 1, -29);
    }

    private static void hall(View v) {
        // two amber trees behind the bar, crowns spread under the vault
        for (int x : new int[]{-42, -38}) { for (int i = -1; i <= 1; i++) for (int j = -1; j <= 0; j++) if (i != 0 || j != 0) bed(v, x + i, -17 + j, new String[]{"fern", "flower_amber", "leaves_amber", "fern", "flower_white"}[Math.floorMod(i * 3 + j * 5 + x, 5)], "planter_wood"); v.put(x, -17, "planter_wood"); trunk(v, x, -17, F + 1, 9); crown(v, x, F + 11, -16.8, 3.1, 2.3, "leaves_amber", "leaves_amber"); }
        v.put(-40, -18, at("bench", "north")); v.put(-40, -17, at("bench", "south"));
        // window booths
        for (int z = -20; z <= -14; z += 3) { v.row(-34, z, -33, z, at("booth", "south")); v.table(-34, z + 1, "table_wood"); v.table(-33, z + 1, "table_wood"); v.row(-34, z + 2, -33, z + 2, at("booth", "north")); }
        
        // round table beside the bar
        v.put(-46, -16, "table_wood"); v.prop(-46, F + 1, -16); v.put(-47, -16, at("chair", "east")); v.put(-45, -16, at("chair", "west"));
        v.put(-46, -20, "planter_wood"); v.put(-46, F + 1, -20, "leaves_green"); v.put(-46, F + 2, -20, "fern"); v.put(-47, -20, "planter_wood"); v.put(-47, F + 1, -20, "leaves_amber"); v.put(-48, -20, "planter_wood"); v.put(-48, F + 1, -20, "leaves_green"); v.put(-48, F + 2, -20, "leaves_amber");
        for (int x = -49; x <= -47; x++) { v.put(x, -7, "planter_wood"); v.put(x, F + 1, -7, x == -48 ? "leaves_amber" : "leaves_green"); v.put(x, F + 2, -7, x == -48 ? "lantern" : "fern"); }
        // tables towards the mezzanine
        for (int[] t : new int[][]{{-42, -6}, {-46, -10}}) { v.table(t[0], t[1], "table_wood"); v.put(t[0] - 1, t[1], at("chair", "east")); v.put(t[0] + 1, t[1], at("chair", "west")); }
        v.shelf(-36, F, -7, "west", true); v.shelf(-36, F + 1, -7, "west", false); v.put(-36, -8, at("drawers", "west")); v.prop(-36, F + 1, -8); v.put(-36, -6, "planter_wood"); v.put(-36, F + 1, -6, "leaves_amber");
    }

    /** Dining cars: booths in timber frames along the inner wall. */
    private static void booths(View v) {
        for (int z = -14; z <= -5; z += 3) {
            if (z > -14) { for (int y = 0; y < 5; y++) v.put(-59, F + y, z, y == 0 ? "titanium" : y == 4 ? "wood_dark" : y == 2 ? "strip_cafeteria" : "wood"); for (int x = -62; x <= -60; x++) v.put(x, F + 4, z, "wood_dark"); for (int x = -62; x <= -60; x++) v.put(x, F + 5, z, x == -61 ? "leaves_green" : x == -62 ? "leaves_amber" : "fern"); }
            if (z == -5) break;
            v.row(-62, z, -60, z, at("booth", "south")); v.row(-62, z + 1, -61, z + 1, "table_wood"); v.prop(-61, F + 1, z + 1); if (z != -11) v.prop(-62, F + 1, z + 1); v.row(-62, z + 2, -60, z + 2, at("booth", "north"));
        }
        for (int z : new int[]{-13, -10, -7}) lantern(v, -61, F + 3, z, "chandelier");
        v.put(-62, -5, at("drawers", "south")); v.weapon(-62, F + 1, -5); v.put(-61, -5, "planter_wood"); v.put(-61, F + 1, -5, "leaves_green"); v.put(-60, -5, "planter_wood"); v.put(-60, F + 1, -5, "leaves_amber");
        v.row(-57, -14, -55, -14, at("booth", "south")); v.row(-57, -13, -56, -13, "table_wood"); v.prop(-56, F + 1, -13); v.prop(-57, F + 1, -13); v.row(-57, -12, -55, -12, at("booth", "north")); lantern(v, -56, F + 4, -13, "chandelier");
        // high table along the flank of the stair
        for (int z = -13; z <= -11; z++) v.put(-53, z - 1, "table_wood"); v.prop(-53, F + 1, -14); v.prop(-53, F + 1, -12); 
    }

    private static void arcade(View v) {
        int i = 0;
        for (int z = -2; z <= 5; z++) { if (z == 1) { v.put(-62, z, at("drawers", "east")); v.weapon(-62, F + 1, z); continue; } cabinet(v, -62, z, "east", i++); }
        for (int x = -60; x <= -53; x++) { if (x == -57) { v.put(x, 6, at("locker", "north")); v.put(x, F + 1, 6, at("locker", "north")); continue; } cabinet(v, x, 6, "north", i++); }
        for (int z = 0; z <= 2; z++) { cabinet(v, -57, z, "west", i++); cabinet(v, -56, z, "east", i++); }
        for (int x = -60; x <= -59; x++) for (int z = 0; z <= 3; z++) v.set(x, F - 1, z, "dance_floor"); for (int x = -55; x <= -53; x++) for (int z = 2; z <= 3; z++) if (x > -55) v.set(x, F - 1, z, "dance_floor");
        for (int z = -2; z <= 5; z++) soft(v, -62, F + 3, z, "neon_lounge[facing=east,half=bottom]"); for (int x = -60; x <= -53; x++) soft(v, x, F + 3, 6, "neon_lounge[facing=north,half=bottom]");
        v.put(-61, 0, "stool_dark"); v.put(-61, 3, "stool_dark"); v.put(-55, 5, "stool_dark"); v.shelf(-52, F, 6, "north", false); v.shelf(-57, F, 3, "south", false); v.put(-56, 3, at("drawers", "south")); v.prop(-56, F + 1, 3); v.put(-57, -1, "stool_dark");
        // lit portal towards the hall door
        for (int z = 2; z <= 5; z++) v.set(-51, F + 4, z, "strip_lounge[axis=z]");
    }
    private static void cabinet(View v, int x, int z, String f, int i) { String c = i % 2 == 0 ? "pink" : "lime"; v.put(x, z, at("arcade_" + c + "_low", f)); v.put(x, F + 1, z, at("arcade_" + c, f)); }

    private static void lobby(View v) {
        // small amber tree on the axis of the hall door
        for (int x = -48; x <= -46; x++) for (int z = 3; z <= 4; z++) bed(v, x, z, x == -47 && z == 3 ? null : (x + z) % 2 == 0 ? "fern" : "flower_amber", "planter_wood"); trunk(v, -47, 3, F + 1, 5); crown(v, -47, F + 6, 3.2, 2.4, 1.7, "leaves_amber", "leaves_green");
        v.put(-48, 5, at("bench", "south")); v.put(-47, 5, at("bench", "south")); v.put(-49, 3, at("bench", "west"));
        // coats, umbrellas, a menu
        v.sofa(-37, 6, -35, 6, "north"); v.put(-36, 4, "table_low"); v.prop(-36, F + .5, 4); v.put(-44, 6, at("drawers", "north")); v.prop(-44, F + 1, 6); v.put(-45, 6, "planter_wood"); v.put(-45, F + 1, 6, "leaves_green"); v.put(-46, 6, at("bookcase", "north")); v.put(-46, F + 1, 6, at("bookcase", "north"));
        v.put(-50, 6, "planter_wood"); v.put(-50, F + 1, 6, "leaves_amber"); v.shelf(-49, F, 6, "north", true); v.shelf(-49, F + 1, 6, "north", false);
        for (int y = 0; y < 5; y++) { v.set(-48, F + 4, -4, "wood_dark"); v.set(-47, F + 4, -4, "wood_dark"); v.put(-49, F + y, -4, y == 0 ? "titanium" : y == 4 ? "wood_dark" : "screen_cafeteria"); v.put(-46, F + y, -4, y == 0 ? "titanium" : y == 4 ? "wood_dark" : "screen_cafeteria"); }
        v.put(-33, -1, at("bench", "west")); v.put(-33, -2, "planter_wood"); v.put(-33, F + 1, -2, "leaves_green");
    }

    private static void mezzanine(View v) {
        v.rails("rail_glass");
        for (int[] t : new int[][]{{-59, -2}, {-60, 2}, {-56, 3}}) { v.put(t[0], UP, t[1], "table_wood"); v.prop(t[0], UP + 1, t[1]); v.put(t[0] - 1, UP, t[1], at("chair", "east")); v.put(t[0] + 1, UP, t[1], at("chair", "west")); }
        for (int x = -61; x <= -54; x++) v.put(x, UP, 6, "sofa_cafeteria" + (x == -61 || x == -54 ? "_arm" : "") + "[facing=north]"); for (int x : new int[]{-59, -56}) { v.put(x, UP, 5, "table_low"); v.prop(x, UP + .5, 5); }
        v.put(-62, UP, 5, at("bookcase", "east")); v.put(-62, UP + 1, 5, at("bookcase", "east")); v.put(-62, UP, 4, at("drawers", "east")); v.weapon(-62, UP + 1, 4); v.put(-62, UP, 0, "planter_wood"); v.put(-62, UP + 1, 0, "leaves_amber"); v.put(-62, UP, 1, "planter_wood"); v.put(-62, UP + 1, 1, "leaves_green");
        for (int x : new int[]{-60, -55}) lantern(v, x, UP + 4, 2, "chandelier");
    }

    /** Barrel vault of boards on dark ribs, lit along its ridge, with a round lantern left open over the brew tower. Ribs stand where z leaves a remainder of 3 by 4. */
    private static void vault(View v, int x0, int x1, int z0, int z1, double drop, int from) {
        double c = (x0 + x1) / 2.0, half = (x1 - x0) / 2.0;
        for (int x = x0; x <= x1; x++) { double q = Math.abs(x - c) / half; int y = F + 13 - (int) Math.round(drop * q * q); boolean ridge = Math.abs(x - c) < 1; for (int z = z0; z <= z1; z++) { double e = Math.hypot(x + 41, z + 12.5); if (e < 3.1) { if (e > 2.4) for (int k = y; k < F + 14; k++) soft(v, x, k, z, "wood_dark"); continue; } if (Math.floorMod(z, 4) == 3) { soft(v, x, y - 1, z, "wood_dark"); soft(v, x, y, z, "wood_dark"); } else soft(v, x, y, z, ridge && Math.floorMod(z, 4) < from ? "lamp_warm" : q > .55 && q < .75 ? "panel_cafeteria" : "wood"); } }
    }

    private static void lid(View v) {
        // boarded ceiling carried by arched ribs
        vault(v, -43, -33, -21, -2, 4, 3); vault(v, -62, -51, -16, 6, 3, 2);
        for (int[] p : new int[][]{{-56, -10}}) { int x = p[0], z = p[1], y = F + 8; for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int k = 0; k < 3; k++) soft(v, x + i, y + k, z + j, i == 0 && j == 0 ? "lamp_warm" : i != 0 && j != 0 ? k == 1 ? "rod" : "wood_dark" : k == 1 ? "glass_cafeteria" : "wood_dark"); for (int k = y + 3; k < F + 14; k++) soft(v, x, k, z, "rod"); }
        for (int x = -63; x <= -32; x++) for (int z = -32; z <= 8; z++) {
            if (Frame.zone(x, z) != null) continue; boolean ew = z < -30 || z > 6; int m = Math.floorMod(ew ? x : z, 4);
            for (int y = F + 1; y < F + 14; y++) { Spec b = v.get(x, y, z); if (b == null || b.def == null || !b.def.id.equals("wall_cafeteria")) continue; int h = y - F; boolean galley = z < -17 && x < -51; String s = h == 9 ? "wood_dark" : h > 9 ? m == 0 ? "wood" : null : galley ? "ivory_tile" : h < 3 ? "wood" : m == 0 ? "wood_dark" : h == 7 ? "panel_cafeteria" : null; if (s != null) v.set(x, y, z, s); }
        }
        v.floors((x, z) -> x < -51 && z < -18 ? (x + z & 1) == 0 ? "ivory_tile" : "titanium_tile" : x < -51 && z > -3 ? (x + z & 1) == 0 ? "floor2_lounge" : "floor2_cafeteria" : z >= -27 && z <= -23 ? z == -25 ? x % 2 == 0 ? "inlay_cafeteria" : "ivory_tile" : z == -27 || z == -23 ? "wood_dark" : "ivory_tile"
                : x >= -45 && x <= -36 && z >= -16 && z <= -9 ? x == -45 || x == -36 || z == -16 || z == -9 ? "inlay_cafeteria" : "wood_dark" : x > -44 && z < -3 && z > -23 ? Math.floorMod(z, 4) == 3 ? "wood_dark" : "wood" : x < -51 ? Math.floorMod(z, 3) == 1 ? "wood_dark" : "wood" : z > -1 && x >= -43 && x <= -38 ? x == -43 || x == -38 ? "wood_dark" : "ivory_tile" : null);
        v.ceiling(F + 14, (x, z) -> Math.hypot(x + 41, z + 12.5) < 2.5 ? Math.hypot(x + 41, z + 12.5) > 1.5 ? "lamp_warm" : "wood_dark" : x < -50 && z < -17 ? Math.floorMod(x, 4) == 1 && Math.floorMod(z, 3) != 0 ? "lamp_warm" : "wood" : null);
    }
}
