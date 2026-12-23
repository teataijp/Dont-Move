package com.dontmove.station.deck;

import com.dontmove.core.Room;

import static com.dontmove.station.deck.PrimeWards.*;

/**
 * Medical, x 32..61, z -30..6: a hospital court under a round skylight. On the axis of the south door a heart of light beats over a
 * pool, a wide stair rises behind it to the gallery. Laboratory and theatre forward, wards and quarantine to starboard.
 */
final class PrimeWardsMedical {
    private PrimeWardsMedical() {}
    static void build(Deck d) {
        View v = new View(d, Room.MEDICAL, "medical");
        levels(v); court(v); spine(v);
        v.task("06/centrifuge", 36, -30, "south"); v.task("06/microscope", 42, -30, "south"); v.task("06/samples", 59, 3, "west"); v.area(14, 45, -2);
        theatre(v); laboratory(v); reception(v); ward(v); quarantine(v); gallery(v); surfaces(v);
    }

    private static void levels(View v) {
        v.walkway(32, -22, 34, 0, "ivory_tile"); v.walkway(35, -22, 53, -20, "ivory_tile"); v.walkway(52, -30, 53, -23, "ivory_tile"); v.walkway(54, -22, 61, -20, "ivory_tile");
        for (int x = 35; x <= 61; x++) if (x < 37 || x > 42) v.set(x, UP - 1, -20, "panel_medical"); for (int z = -19; z <= 0; z++) v.set(34, UP - 1, z, "panel_medical"); for (int z = -30; z <= -23; z++) v.set(53, UP - 1, z, "panel_medical"); for (int x = 54; x <= 61; x++) v.set(x, UP - 1, -22, "panel_medical");
        lights(v, "lamp_cool", 33, -17, 33, -12, 33, -7, 33, -2, 36, -21, 43, -21, 47, -21, 51, -21, 56, -21, 59, -21, 52, -26);
        v.flight(37, -19, "south", 6, "ivory", "wall_medical"); v.flight(60, -19, "south", 2, "ivory", "wall_medical");
        // the window beside the small stair is glazed flush, so nobody drops into its recess
        for (int z = -20; z <= -13; z++) for (int y = F; y < UP + 1; y++) if (v.get(62, y, z) == null) v.set(62, y, z, "glass_clear");
        // cheeks of the great stair, stepping down with a light line
        for (int i = 0; i < 6; i++) for (int x : new int[]{36, 43}) { int y = UP - 1 - i, z = -19 + i; for (int h = F; h <= y; h++) v.put(x, h, z, h == F ? "titanium" : h == y ? "strip_medical[axis=z]" : "ivory_panel"); v.put(x, y + 1, z, "ivory_slab"); }
        for (int z : new int[]{-18, -12, -6, 0}) { for (int y = 0; y < 5; y++) v.put(34, F + y, z, y == 0 ? "titanium" : y == 4 ? "panel_medical" : "ivory_rib"); }
        for (int x : new int[]{56, 59}) for (int y = 0; y < 5; y++) v.put(x, F + y, -20, y == 0 ? "titanium" : y == 4 ? "panel_medical" : "strip_medical");
        // reredos between the court and the laboratory lane
        for (int x = 35; x <= 44; x++) for (int y = F; y < 72; y++) v.put(x, y, -23, y == F ? "titanium" : y == UP - 1 ? "panel_medical" : x == 35 || x == 44 ? "ivory_rib" : x == 39 || x == 40 ? "strip_medical" : "ivory_panel");
    }

    /** Pool, beating heart, garden beds with tall trees, skylight. */
    private static void court(View v) {
        pool(v, 39.5, -8, 4.1, "ivory_slab", "ivory_tile", "inlay_medical");
        for (int x = 38; x <= 41; x++) for (int z = -9; z <= -7; z++) { boolean mid = x == 39 || x == 40; if (!mid && z != -8) continue; for (int y = F - 2; y <= F + 1; y++) v.set(x, y, z, y == F + 1 ? mid && z == -8 ? "lamp_cool" : "ivory_slab" : y == F ? "strip_medical[axis=" + (z == -8 ? "z" : "x") + "]" : "ivory"); }
        v.machine(39, F + 7, -8, "heart");
        for (int s = 0; s < 2; s++) {
            // tall beds beside the stair
            int a = s == 0 ? 35 : 44, b = s == 0 ? 36 : 43, seed = s == 0 ? 0 : 1;
            for (int z = -13; z <= -12; z++) { bed(v, a, z, z == -13 ? null : seed == 0 ? "flower_white" : "fern", "planter_ivory"); bed(v, b, z, z == -13 ? "fern" : "flower_magenta", "planter_ivory"); }
            trunk(v, a, -13, F + 1, 10); crown(v, a + (s == 0 ? 1.2 : -1.2), F + 11, -13.2, 2.6, 2.2, "leaves_green", "leaves_deep");
            // low beds with a bench towards the door
            int c = s == 0 ? 36 : 43; for (int z = -3; z <= -1; z++) { if (s == 1) break; bed(v, c, z, z == -2 ? "leaves_deep" : "flower_white", "planter_ivory"); bed(v, c - 1, z, z == -2 ? "leaves_green" : "fern", "planter_ivory"); }
        }
        v.put(35, 0, at("bench", "south")); v.put(36, 0, at("bench", "south"));
        // skylight: a drum through the ceiling void, glazed at roof level, with a hanging ring below
        for (int x = 32; x <= 46; x++) for (int z = -17; z <= 0; z++) {
            double e = Math.hypot(x - 39.5, z + 8); int c = F + 14;
            if (e < 5.2) { for (int y = c - 1; y <= c + 1; y++) v.set(x, y, z, null); v.set(x, c + 2, z, x == 39 || x == 40 || z == -8 ? "titanium_tile" : "glass_clear"); }
            else if (e < 6.4) { v.set(x, c + 1, z, "ivory"); v.set(x, c, z, "strip_medical[axis=" + (Math.abs(x - 39.5) > Math.abs(z + 8) ? "z" : "x") + "]"); soft(v, x, c - 1, z, "ivory_panel"); }
        }
    }

    /** The trunk duct as the backbone of the building: ribbed beam on paired piers, green between them. */
    private static void spine(View v) {
        String[] m = {"ivory_panel", "ivory_rib", "panel_medical"};
        beam(v, 46, -30, 46, 6, m[0], m[1], m[2]); beam(v, 52, -30, 52, 6, m[0], m[1], m[2]); beam(v, 32, -28, 46, -28, m[0], m[1], m[2]); beam(v, 32, -1, 46, -1, m[0], m[1], m[2]); beam(v, 32, 5, 46, 5, m[0], m[1], m[2]);
        // the face towards the court carries the cross
        for (int x = 32; x <= 45; x++) for (int y = 72; y <= 77; y++) { boolean c = (x == 39 || x == 40) || (y == 74 || y == 75) && x > 36 && x < 43; soft(v, x, y, -22, c ? "strip_medical" + (x == 39 || x == 40 ? "" : "[axis=x]") : x < 36 || x > 43 ? Math.floorMod(x, 3) == 0 ? "ivory_rib" : "ivory_panel" : "titanium_panel"); }
        for (int z : new int[]{-17, -5}) for (int x : new int[]{46, 52}) pier(v, x, z, false, "ivory_rib", "ivory");
        // hedges with frosted glass between the piers
        for (int z = -16; z <= -15; z++) { bed(v, 46, z, "leaves_deep", "planter_ivory"); v.put(46, F + 2, z, z == -15 ? "fern" : "leaves_green"); }
        for (int z = -7; z <= -6; z++) { bed(v, 52, z, "leaves_green", "planter_ivory"); v.put(52, F + 2, z, z == -7 ? "fern" : "leaves_deep"); }
        for (int z = -4; z <= -3; z++) { bed(v, 52, z, "leaves_deep", "planter_ivory"); v.put(52, F + 2, z, "leaves_green"); }
        // seats in the shade of the beam
        v.sofa(49, -7, 49, -4, "west"); v.sofa(50, -7, 50, -4, "east"); v.put(47, -5, "table_low"); v.prop(47, F + .5, -5);
        v.put(49, -8, "planter_ivory"); v.put(49, F + 1, -8, "leaves_green"); v.put(50, -8, "planter_ivory"); v.put(50, F + 1, -8, "fern"); v.put(49, -3, "planter_ivory"); v.put(49, F + 1, -3, "fern"); v.put(50, -3, "planter_ivory"); v.put(50, F + 1, -3, "leaves_green");
    }

    /** Glass theatre in the corner of the building, two storeys of stars behind it, watched from the gallery. */
    private static void theatre(View v) {
        glazing(v, 54, -30, 54, -23, 5, "wall_medical", "glass_clear", "panel_medical"); glazing(v, 54, -23, 61, -23, 5, "wall_medical", "glass_clear", "panel_medical");
        for (int[] p : new int[][]{{54, -23}, {54, -28}, {58, -23}}) for (int y = 0; y < 5; y++) v.set(p[0], F + y, p[1], y == 0 ? "titanium" : y == 4 ? "panel_medical" : "strip_medical");
        gate(v, 54, -26, 54, -25); gate(v, 59, -23, 60, -23);
        v.put(58, -28, at("bed_head", "south")); v.put(58, -27, at("bed_foot", "south")); v.machine(58, F + 7, -27, "surgeon");
        // the robot's gantry hangs from the ceiling
        for (int x : new int[]{57, 59}) for (int z : new int[]{-30, -25}) for (int y = F + 10; y < F + 14; y++) soft(v, x, y, z, "rod"); for (int x : new int[]{57, 59}) for (int z = -30; z <= -24; z++) soft(v, x, F + 10, z, "titanium_rib[axis=z]");
        v.counter(55, -30, 56, -30, "south", 1); v.weapon(56, F + 1, -30); v.put(57, -30, at("sink", "south")); v.put(59, -30, at("rack_medical", "south")); v.put(59, F + 1, -30, at("monitor_medical", "south")); v.put(60, -30, at("rack_medical", "south")); v.put(60, F + 1, -30, "tank_medical"); v.put(61, -30, at("drawers", "west")); v.prop(61, F + 1, -30);
        v.put(61, -28, at("console_medical", "west")); v.put(61, -27, at("monitor_medical", "west")); v.put(61, -26, at("drawers", "west")); v.weapon(61, F + 1, -26); v.put(56, -28, at("drawers", "east")); v.prop(56, F + 1, -28); v.put(55, -24, at("locker_low", "north")); v.prop(55, F + 1, -24); v.put(56, -24, at("rack_medical", "north"));
    }

    private static void laboratory(View v) {
        // along the windows, two benches with their backs to the lane
        v.put(32, -30, at("fridge", "south")); v.put(32, F + 1, -30, at("fridge", "south")); v.put(33, -30, at("fridge", "south")); v.put(33, F + 1, -30, at("rack_medical", "south")); v.counter(34, -30, 35, -30, "south", 1);
        v.counter(38, -30, 41, -30, "south", 1); v.put(38, F + 1, -30, at("monitor_medical", "south")); v.put(41, F + 1, -30, at("rack_medical", "south")); v.weapon(40, F + 1, -30);
        v.put(44, -30, at("rack_medical", "south")); v.put(44, F + 1, -30, "tank_medical"); v.put(45, -30, at("drawers", "south")); v.prop(45, F + 1, -30); v.put(46, -30, "tank_cap"); for (int y = 1; y < 5; y++) v.put(46, F + y, -30, "tank_medical"); v.put(46, F + 5, -30, "tank_top");
        for (int x : new int[]{35, 38, 41, 44}) for (int y = 0; y < 4; y++) if (v.free(x, F + y, -29) && !v.d.reserved.contains(Deck.key(x, 0, -29))) v.put(x, F + y, -29, y == 0 ? "titanium" : y == 3 ? "ivory_slab" : "partition");
        // dispensary on the back of the reredos
        for (int x = 36; x <= 43; x++) { if (x % 3 == 0) { v.put(x, -24, at("drawers", "north")); v.prop(x, F + 1, -24); v.put(x, F + 2, -24, at("monitor_medical", "north")); } else { v.shelf(x, F, -24, "north", x == 37); v.shelf(x, F + 1, -24, "north", false); v.put(x, F + 2, -24, at("bottle_shelf", "north")); } }
        v.put(35, -24, "planter_ivory"); v.put(35, F + 1, -24, "leaves_deep"); v.put(44, -24, "planter_ivory"); v.put(44, F + 1, -24, "leaves_green");
        // under the gallery, either side of the stair: stores and a scrub corner
        for (int z = -22; z <= -21; z++) { bank(v, 35, z, "west", 3); v.put(44, z, at("rack_medical", "east")); v.put(44, F + 1, z, at("rack_medical", "east")); v.put(44, F + 2, z, at("monitor_medical", "east")); }
        v.put(44, -20, at("sink", "east")); v.put(44, -19, at("drawers", "east")); v.weapon(44, F + 1, -19); v.put(35, -20, at("bench", "west")); v.put(35, -19, at("bench", "west"));
        // gurneys parked at the windows of the west aisle
        v.put(32, -20, at("bed_head", "south")); v.put(32, -19, at("bed_foot", "south")); v.prop(32, F + .7, -19); v.put(32, -15, at("chair", "east")); v.put(32, -14, "planter_ivory"); v.put(32, F + 1, -14, "leaves_green"); v.put(32, -13, at("chair", "east")); v.put(32, -9, "table_low"); v.prop(32, F + .5, -9); v.put(32, -10, at("chair", "south")); v.put(32, -8, at("chair", "north")); v.put(32, -4, "planter_ivory"); v.put(32, F + 1, -4, "fern"); v.put(32, -3, "planter_ivory"); v.put(32, F + 1, -3, "leaves_deep");
    }

    /** Triage desk before a lit cross, on the axis of the hall door. */
    private static void reception(View v) {
        for (int z = 1; z <= 6; z++) for (int y = 0; y < 7; y++) { boolean cross = y == 4 && z > 1 && z < 6 || (z == 3 || z == 4) && y > 1 && y < 6; v.put(46, F + y, z, y == 0 ? "titanium" : cross ? "strip_medical" + (y == 4 && z != 3 && z != 4 ? "[axis=z]" : "") : y == 6 ? "panel_medical" : "ivory_panel"); }
        v.counter(44, 2, 44, 5, "west", 1); v.put(45, 3, at("chair", "west")); v.put(44, F + 1, 5, "lantern"); v.put(45, 6, at("drawers", "north")); v.weapon(45, F + 1, 6); v.put(45, 1, at("rack_medical", "north"));
        v.sofa(34, 6, 36, 6, "north"); v.put(35, 4, "table_low"); v.prop(35, F + .5, 4); v.put(43, 6, "planter_ivory"); v.put(43, F + 1, 6, "leaves_deep"); v.put(43, F + 2, 6, "fern");
        // back of the wall: files and a waiting bench under the beam
        for (int z = 1; z <= 6; z++) if (z % 3 != 0) { v.shelf(47, F, z, "east", false); v.put(47, F + 1, z, at("bookcase", "east")); } else { v.put(47, z, at("drawers", "east")); v.prop(47, F + 1, z); v.put(47, F + 2, z, at("monitor_medical", "east")); }
        v.put(50, 6, at("bench", "north")); v.put(51, 6, at("bench", "north")); v.put(52, 6, "planter_ivory"); v.put(52, F + 1, 6, "leaves_green"); v.put(49, 6, "planter_ivory"); v.put(49, F + 1, 6, "fern");
    }

    private static void ward(View v) {
        // scanner bay under the observation deck
        v.put(55, -18, at("bed_head", "south")); v.put(55, -17, at("bed_foot", "south")); v.machine(55, F + 1, -16, "scanner"); v.prop(55, F + .7, -17);
        v.put(53, -19, at("rack_medical", "south")); v.put(53, F + 1, -19, at("monitor_medical", "south")); v.put(54, -19, at("console_medical", "south")); v.put(56, -19, at("rack_medical", "south")); v.put(57, -19, at("drawers", "south")); v.weapon(57, F + 1, -19); v.divider(58, -19, 58, -16);
        // four open bays along the hull, a garden shelf over them
        for (int z = -11; z < 0; z += 3) for (int x = 59; x <= 61; x++) for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 0 ? x == 59 ? "titanium" : "panel_medical" : y == 3 ? "ivory" : x == 59 ? "strip_medical" : "partition");
        for (int z = -11; z <= 0; z++) for (int x = 60; x <= 61; x++) { v.set(x, F + 4, z, x == 60 ? "planter_ivory" : "ivory_panel"); if (x == 60) v.put(x, F + 5, z, new String[]{"leaves_deep", "fern", "leaves_green", "flower_white", "leaves_green"}[Math.floorMod(z * 7, 5)]); else v.put(x, F + 5, z, "leaves_deep"); if (x == 60 && z % 3 != 0 && z % 2 == 0) v.put(59, F + 4, z, "vine_low"); }
        for (int b = 0; b < 4; b++) {
            int z = -10 + b * 3; v.put(61, F + 2, z + (b > 0 ? 1 : 0), at("monitor_medical", "west"));
            if (b == 2) { v.put(61, z, "tank_cap"); for (int y = 1; y < 3; y++) v.put(61, F + y, z, "tank_medical"); v.put(61, F + 3, z, "tank_top"); v.put(60, z, at("console_medical", "south")); v.put(61, z + 1, at("drawers", "west")); v.prop(61, F + 1, z + 1); continue; }
            v.put(61, z, at("bed_head", "west")); v.put(60, z, at("bed_foot", "west")); v.put(61, z + 1, at("drawers", "west")); if (b == 0) v.weapon(61, F + 1, z + 1); else v.prop(61, F + 1, z + 1); if (b != 1) v.prop(60, F + .7, z); else v.put(60, z + 1, "stool");
        }
        // nurses' island
        v.counter(55, -9, 55, -6, "east", 1); v.put(54, -8, at("chair", "east")); v.put(55, F + 1, -9, at("monitor_medical", "west")); v.put(54, -10, at("drawers", "south")); v.prop(54, F + 1, -10); v.put(55, -10, at("rack_medical", "east")); v.put(54, -5, at("rack_medical", "north")); v.put(55, -5, at("rack_medical", "east")); v.put(55, F + 1, -5, "lantern");
        // light fins on the high wall above the garden shelf
        for (int z = -14; z <= 5; z += 1) for (int y = F + 6; y < F + 13; y++) if (Math.floorMod(z, 3) == 0) soft(v, 61, y, z, y == F + 6 || y == F + 12 ? "ivory_panel" : Math.floorMod(z, 6) == 0 ? "strip_medical" : "ivory_rib");
    }

    private static void quarantine(View v) {
        glazing(v, 55, 1, 61, 1, 5, "hazard", "glass_medical", "panel_medical"); glazing(v, 55, 1, 55, 6, 5, "hazard", "glass_medical", "panel_medical");
        for (int[] p : new int[][]{{55, 1}, {59, 1}, {55, 6}}) for (int y = 0; y < 5; y++) v.set(p[0], F + y, p[1], y == 0 ? "titanium" : y == 4 ? "panel_medical" : "strip_medical");
        gate(v, 55, 3, 55, 4); gate(v, 57, 1, 58, 1); for (int x = 56; x <= 61; x++) for (int z = 2; z <= 6; z++) v.put(x, F + 4, z, (x + z) % 3 == 0 ? "lamp_cool" : "glass_frost");
        v.put(61, 6, "tank_cap"); for (int y = 1; y < 4; y++) v.put(61, F + y, 6, "tank_medical"); v.put(60, 6, "tank_cap"); for (int y = 1; y < 4; y++) v.put(60, F + y, 6, "tank_medical"); v.put(59, 6, at("console_medical", "north")); v.put(58, 6, at("rack_medical", "north")); v.prop(58, F + 1, 6); v.put(57, 6, at("drawers", "north")); v.weapon(57, F + 1, 6); v.put(58, F + 2, 6, at("monitor_medical", "north"));
        v.put(61, 2, at("rack_medical", "west")); v.put(61, F + 1, 2, at("rack_medical", "west")); v.put(61, 5, at("locker_low", "west")); v.put(60, 2, at("drawers", "south")); v.prop(60, F + 1, 2);
    }

    private static void gallery(View v) {
        v.rails("rail_glass");
        // reading room of the archive along the west windows
        for (int z : new int[]{-18, -17, -11, -10}) { v.put(32, UP, z, at("bookcase", "east")); v.put(32, UP + 1, z, at("bookcase", "east")); }
        v.put(32, UP, -15, at("chair", "south")); v.put(32, UP, -14, "table_low"); v.prop(32, UP + .5, -14); v.put(32, UP, -13, at("chair", "north")); v.put(32, UP, -8, at("drawers", "east")); v.weapon(32, UP + 1, -8); v.put(32, UP, -7, "planter_ivory"); v.put(32, UP + 1, -7, "leaves_green"); v.put(32, UP, -5, at("bench", "east")); v.put(32, UP, -4, at("bench", "east")); v.put(32, UP, -21, at("console_medical", "east"));
        // observers' benches over the theatre
        for (int x : new int[]{56, 57, 59, 60}) v.put(x, UP, -21, at("bench", "north")); v.put(58, UP, -21, at("console_medical", "north")); 
    }

    private static void surfaces(View v) {
        for (int[] p : new int[][]{{49, -17}, {57, -9}, {57, -3}}) lantern(v, p[0], F + 7, p[1], "chandelier");
        for (int x : new int[]{53, 57}) for (int z : new int[]{-12, -2}) lantern(v, x, F + 9, z, "tank_top", "strip_medical", "strip_medical", "ivory");
        skin(v, (a, y) -> y == 5 ? "panel_medical" : y > 5 ? a == 3 ? "ivory_rib" : "ivory_tile" : a == 3 ? "ivory_rib" : y == 4 ? "ivory_panel" : null);
        v.floors((x, z) -> {
            double e = Math.hypot(x - 39.5, z + 8);
            if (x >= 55 && z <= -24) return x == 55 || x == 61 || z == -24 || z == -30 ? "floor2_medical" : x == 56 || x == 60 ? "inlay_medical" : "ivory_tile";
            if (x >= 55 && z >= 1) return (x + z) % 2 == 0 ? "ivory_tile" : "floor2_medical";
            if (z >= -27 && z <= -23 && x < 54) return z == -25 && x % 2 == 0 ? "inlay_medical" : z == -27 || z == -23 ? "floor2_medical" : "ivory_tile";
            if (x >= 37 && x <= 42 && z > -3) return x == 37 || x == 42 ? "floor2_medical" : (x == 39 || x == 40) && z % 2 == 0 ? "inlay_medical" : "ivory_tile";
            if (x < 47 && x > 34 && z > -14 && z < -1) return e < 6.3 ? "floor2_medical" : e < 7.3 ? "ivory_tile" : null;
            if (x == 46 || x == 52) return "floor2_medical"; if (x > 46 && x < 52) return Math.floorMod(z, 4) == 0 || x == 49 ? "ivory_tile" : null;
            if (x == 58 && z > -14 && z < 1) return "inlay_medical"; if (x > 58 && z > -13) return "floor2_medical"; if (x > 52 && x < 58 && z < -14 && z > -20) return x == 53 || x == 57 || z == -15 ? "inlay_medical" : "floor2_medical";
            return null;
        });
        v.ceiling(F + 14, (x, z) -> x > 52 && z > -22 ? Math.floorMod(z, 6) == 0 ? "ivory_panel" : x == 57 ? "lamp_cool" : "ivory_tile" : x > 54 && z < -22 ? x == 55 || x == 61 || z == -30 || z == -24 ? "inlay_medical" : "ivory_panel" : null);
    }
}
