package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaYard.*;

/**
 * Cargo, the turning yard. Under a skylight stands the Carousel: four rings of containers circling a lit lift shaft on a deck
 * four blocks up, with an undercroft of piers below it. The crane lane passes north of it, a canyon of stacked containers with a
 * den lies south, a bonded corner west and the parcel hall with its sorting arm in the short leg of the L.
 */
final class NovaYardCargo {
    private NovaYardCargo() {}

    static void build(View v) {
        skylight(v); carousel(v); crane(v); stacks(v); den(v); cabin(v);
        v.task("05/manifest", -22, 14, "east"); v.task("05/pad1", -22, 30, "east"); v.task("05/pad2", -15, 32, "north"); v.task("05/pad3", 5, 13, "south"); v.task("05/parcels", 18, 32, "west"); v.area(14, -1, 17);
        sorter(v); manifest(v); cage(v); lane(v); undercroft(v); street(v); parcels(v); yard(v); high(v);
        PrimeWest.ductTrim(v); floors(v);
    }

    // ------------------------------------------------------------------------------------------------ structure
    /** Glass over the crane lane and the Carousel. */
    private static void skylight(View v) {
        for (int x = -11; x <= 6; x++) for (int z = 14; z <= 26; z++) {
            boolean rim = x == -11 || x == 6 || z == 14 || z == 26; int c = F + 17;
            if (rim) { v.set(x, c + 1, z, "titanium_panel"); if (z == 26 || x == 6 || x == -11) v.set(x, c, z, "strip_cargo[axis=" + (z == 26 ? "x" : "z") + "]"); continue; }
            boolean beam = x == -6 || x == 1 || z == 20; v.set(x, c - 1, z, null); v.set(x, c, z, beam ? "titanium_rib[axis=" + (z == 20 ? "x" : "z") + "]" : null); v.set(x, c + 2, z, beam ? "hull_dark" : "glass_clear");
        }
    }
    /** Deck, shaft and piers of the machine. The moving rings stay between y 69.2 and 79.4 and 1.4 to 2.9 off the shaft's middle. */
    private static void carousel(View v) {
        for (int x = -10; x <= 1; x++) for (int z = 20; z <= 25; z++) {
            boolean ex = x == -10 || x == 1, ez = z == 20 || z == 25; if (ex && ez) continue;
            boolean rim = ex || ez;
            v.put(x, F + 4, z, rim ? Math.floorMod(x + z, 5) == 0 ? "hazard" : "strip_cargo[axis=" + (ez ? "x" : "z") + "]" : (x == -9 || x == -4 || x == 0) && (z == 21 || z == 24) ? "lamp_warm" : "titanium_tile");
        }
        for (int y = F + 5; y <= F + 18; y++) for (int x = -8; x <= -1; x++) for (int z = 22; z <= 23; z++) {
            boolean shaft = x == -5 || x == -4; int h = y - F; if (shaft && y < F + 16) continue;
            v.set(x, y, z, shaft ? "greeble" : x == -6 || x == -3 ? "strip_cargo" : h % 4 == 0 ? "titanium_panel" : x == -8 || x == -1 ? "titanium_rib" : (x + h) % 5 == 0 ? "screen_cargo" : "greeble");
        }
        v.machine(-4, F + 12, 22, "carousel_crates");
        // piers in uneven bays and the two engine rooms that carry the shaft
        for (int[] p : new int[][]{{-10, 21}, {-10, 24}, {-8, 20}, {-3, 20}, {1, 21}, {1, 24}, {-6, 25}, {0, 25}}) pier(v, p[0], p[1], 4);
        for (int x = -9; x <= 0; x++) {
            if (x >= -5 && x <= -3) continue; boolean end = x == -9 || x == -6 || x == -2 || x == 0;
            for (int z = 22; z <= 23; z++) for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 3 ? "panel_cargo" : y == 0 ? "titanium" : end ? y == 1 ? "strip_cargo" : "titanium_panel" : y == 1 ? "rack_cargo[facing=" + (z == 22 ? "north" : "south") + "]" : "screen_cargo");
        }
    }
    private static void crane(View v) {
        for (int x = -11; x <= 6; x++) for (int z : new int[]{14, 19}) { boolean h = Math.floorMod(x, 5) == 1; v.put(x, F + 12, z, h ? "hazard" : "titanium_rib[axis=x]"); if (h) for (int y = F + 13; y < F + 17; y++) if (v.free(x, y, z)) v.set(x, y, z, "titanium_panel"); }
        for (int x : new int[]{-11, 6}) for (int z = 15; z <= 18; z++) v.put(x, F + 12, z, z == 15 || z == 18 ? "titanium_rib[axis=z]" : "hazard");
        // striker posts against the wall where the load comes to rest
        for (int z = 16; z <= 17; z++) for (int y = 5; y < 7; y++) v.put(6, F + y, z, y == 5 ? "hazard" : "greeble");
    }
    private static void stacks(View v) {
        // along the north wall behind the crane, falling towards the east
        stack(v, -10, 13, -7, 14, F, 4, 0, "west"); stack(v, -6, 13, -4, 14, F, 2, 2, "east"); stack(v, 2, 13, 3, 14, F, 3, 1, null);
        // avenue: one tall block opposite the Harbour door
        stack(v, -17, 20, -16, 23, F, 2, 1, "north");
        // south-west cliff around the first pad
        stack(v, -22, 28, -20, 29, F, 3, 3, "east"); stack(v, -22, 32, -20, 33, F, 6, 0, "east"); stack(v, -19, 32, -17, 33, F, 4, 2, "east");
        // canyon east of the way to Waste
        stack(v, 1, 28, 3, 30, F, 4, 2, "north"); stack(v, 1, 31, 3, 33, F, 4, 3, "south");
    }

    // ------------------------------------------------------------------------------------------------ den
    /** Night shift's room inside the southern block; more boxes above it up to the duct and, behind, almost to the roof. */
    private static void den(View v) {
        for (int x = -11; x <= -7; x++) for (int z = 28; z <= 33; z++) for (int y = 0; y < 14; y++) {
            boolean w = x == -11 || x == -7 || z == 28 || z == 33, gate = y < 3 && (z == 28 && (x == -10 || x == -9) || x == -7 && (z == 30 || z == 31)); if (z < 31 && y > 7) continue;
            if (!w && y < 3 || gate || !w && y > 3 && y != 13 && !(z == 31 && y > 7)) continue;
            boolean jamb = y < 4 && w && (z == 28 && x >= -11 && x <= -8 || x == -7 && z >= 29 && z <= 32); String c = C[Math.floorMod((x + 11) / 3 + (z - 28) / 3 * 2 + y / 2 * 3, 4)];
            v.put(x, F + y, z, jamb ? y == 3 ? "hazard" : y == 1 ? "strip_cargo" : "titanium_panel" : "container_" + c + (y % 2 == 0 ? "_b" : "_t"));
        }
        v.put(-10, 32, "sofa_lounge_arm[facing=east]"); v.put(-10, 31, "sofa_lounge_arm[facing=east]"); v.shelf(-9, F, 32, "north", true); v.put(-8, 32, "arcade_pink_low[facing=north]"); v.put(-8, F + 1, 32, "arcade_pink[facing=north]"); v.put(-10, 30, "drawers[facing=east]"); v.weapon(-10, F + 1, 30); v.put(-8, 29, "fridge[facing=west]"); v.put(-8, F + 1, 29, "fridge[facing=west]");
        v.put(-10, F + 2, 31, "banner_lounge[facing=east]"); v.put(-10, F + 1, 31, "banner_lounge_low[facing=east]"); v.put(-9, F + 2, 32, "sconce[facing=north]"); v.put(-10, F + 2, 29, "sconce[facing=east]");
        for (int x = -10; x <= -8; x++) for (int z = 29; z <= 32; z++) if (v.get(x, F, z) == null) v.set(x, F, z, "rug_lounge");
    }
    /** The crane driver's cabin hanging in the corner: scenery behind glass, closed up to the ceiling. */
    private static void cabin(View v) {
        int b = F + 6;
        for (int x = -22; x <= -18; x++) for (int z = 13; z <= 17; z++) {
            boolean e = x == -18, s = z == 17; v.put(x, b, z, e || s ? "hazard" : x == -20 && z == 15 ? "lamp_warm" : "titanium_panel");
            for (int y = 1; y < 11; y++) if (e || s) { if (v.free(x, b + y, z)) v.put(x, b + y, z, e && s || e && z == 13 || s && x == -22 ? "titanium_panel" : y == 1 ? "panel_cargo" : y == 5 ? "strip_cargo[axis=" + (e ? "z" : "x") + "]" : y == 6 ? "hazard" : y > 6 ? y == 10 ? "titanium" : "titanium_rib" : "glass_clear"); }
        }
        for (int z = 14; z <= 16; z++) v.put(-19, b + 1, z, "console_cargo[facing=west]"); v.put(-20, b + 1, 15, "throne[facing=east]"); v.put(-22, b + 1, 14, "rack_cargo[facing=east]"); v.put(-22, b + 2, 14, "rack_cargo[facing=east]"); v.put(-22, b + 1, 15, "locker[facing=east]"); v.put(-22, b + 2, 15, "locker[facing=east]"); v.put(-21, b + 1, 13, "drawers[facing=south]"); v.put(-21, b + 2, 13, "lantern"); v.put(-19, b + 5, 14, "chandelier");
        for (int i = 1; i < 4; i++) { v.put(-22, b - i, 17 - i, "titanium_rib[axis=y]"); }
    }

    // ------------------------------------------------------------------------------------------------ sorter
    /** The ship's island turned a quarter: inbound belt on the east side, outbound on the west, both running south. */
    private static void sorter(View v) {
        for (int x : new int[]{6, 10}) {
            for (int z = 25; z <= 30; z++) v.put(x, z, "conveyor[facing=south]");
            for (int z : new int[]{24, 31}) { boolean feed = (z == 24) == (x == 10); for (int y = 0; y < (feed ? 5 : 3); y++) v.put(x, F + y, z, y == 0 ? "greeble" : y == 1 ? feed ? "panel_cargo" : "titanium_panel" : !feed ? "titanium_slab" : y == 4 ? "hazard" : "titanium_rib"); }
        }
        v.put(8, 27, "greeble"); v.machine(8, F + 1, 27, "sorter", "west");
        for (int x = 7; x <= 9; x++) { v.put(x, 24, "rail_metal"); v.put(x, 31, "rail_metal"); } v.put(8, F + 1, 24, "rail_metal"); v.put(8, F + 1, 31, "rail_metal");
        v.put(8, 25, "rack_cargo[facing=north]"); v.put(8, F + 1, 25, "lantern"); v.put(8, 30, "console_cargo[facing=south]"); v.put(7, 30, "crate"); v.put(7, F + 1, 30, "crate"); v.put(7, 29, "crate"); v.put(7, 25, "barrel"); v.put(9, 30, "crate"); v.weapon(9, F + 1, 30);
    }

    // ------------------------------------------------------------------------------------------------ rooms on the floor
    private static void manifest(View v) {
        for (int z = 14; z <= 16; z++) for (int y = 0; y < 5; y++) v.put(-18, F + y, z, y == 0 || y == 4 ? "titanium" : z == 16 ? "strip_cargo" : y > 1 ? "screen_cargo" : "panel_cargo");
        v.put(-18, 13, "drawers[facing=west]"); v.prop(-18, F + 1, 13); v.shelf(-19, F, 13, "south", false); v.shelf(-20, F, 13, "south", true); v.put(-21, 13, "rack_cargo[facing=south]"); v.put(-21, F + 1, 13, "rack_cargo[facing=south]"); v.put(-22, 13, "rack_cargo[facing=south]"); v.put(-22, F + 1, 13, "monitor_cargo[facing=south]");
        v.shelf(-19, F + 1, 13, "south", false); v.shelf(-20, F + 1, 13, "south", false);
        v.put(-22, 16, "counter_cargo[facing=north]"); v.put(-21, 16, "counter_cargo[facing=north]"); v.put(-22, F + 1, 16, "monitor_cargo[facing=north]"); v.prop(-21, F + 1, 16); v.put(-21, 17, "crate"); v.weapon(-21, F + 1, 17);
        v.put(-22, 17, "barrel");
    }
    private static void cage(View v) {
        for (int x = -22; x <= -19; x++) for (int y = 0; y < 4; y++) v.put(x, F + y, 24, y == 3 ? "hazard" : x == -19 || x == -22 ? "titanium_panel" : "rail_metal");
        for (int z = 25; z <= 27; z++) for (int y = 0; y < 4; y++) if (y == 3) v.put(-19, F + y, z, "hazard"); else if (z == 25) v.put(-19, F + y, z, "rail_metal");
        v.shelf(-22, F, 25, "east", true); v.shelf(-22, F + 1, 25, "east", false); v.shelf(-22, F, 26, "east", false); v.shelf(-22, F + 1, 26, "east", false); lockers(v, "north", -22, 27); v.put(-21, 27, "container_yellow_b"); v.prop(-21, F + 1, 27); v.put(-20, 25, "crate"); v.weapon(-20, F + 1, 25); v.put(-21, F + 2, 27, "sconce[facing=north]");
    }
    private static void lane(View v) {
        // workshop front between the stacks
        v.put(-3, 13, "titanium_panel"); v.put(-3, F + 1, 13, "strip_cargo"); v.put(-3, F + 2, 13, "titanium_slab"); v.put(-2, 13, "counter_cargo[facing=south]"); v.put(-1, 13, "counter_cargo[facing=south]"); v.put(-1, F + 1, 13, "monitor_cargo[facing=south]"); v.prop(-2, F + 1, 13); v.shelf(0, F, 13, "south", true); v.shelf(0, F + 1, 13, "south", false); v.put(1, 13, "drawers[facing=south]"); v.prop(1, F + 1, 13); v.put(1, 14, "crate"); v.weapon(1, F + 1, 14);
        // forklift bringing a box from the avenue
        for (int x = -9; x <= -8; x++) for (int z = 18; z <= 19; z++) v.put(x, z, "container_yellow_b"); v.put(-8, F + 1, 18, "titanium_panel"); v.put(-8, F + 1, 19, "titanium_panel"); v.put(-9, F + 1, 19, "throne[facing=west]"); v.put(-9, F + 1, 18, "rod"); v.put(-9, F + 2, 18, "rod"); v.put(-8, F + 2, 19, "rod"); for (int x = -9; x <= -8; x++) for (int z = 18; z <= 19; z++) v.put(x, F + 3, z, "titanium_slab");
        for (int z = 18; z <= 19; z++) { v.put(-10, z, "greeble"); v.put(-10, F + 1, z, "pipe_alu"); v.put(-10, F + 2, z, "pipe_alu"); v.put(-11, z, z == 18 ? "crate" : "alu_slab"); } v.prop(-11, F + 1, 18); v.prop(-11, F + .5, 19);
        crate(v, 6, 20, true); v.put(6, 21, "crate"); v.put(6, F + 1, 21, "crate"); v.put(6, 19, "barrel"); v.weapon(6, F + 1, 19);
        v.put(4, 13, "locker_low[facing=south]"); v.prop(4, F + 1, 13);
    }
    /** Packing benches between the piers. */
    private static void undercroft(View v) {
        v.put(-8, 21, "bench[facing=north]"); v.put(-7, 21, "bench[facing=north]"); v.prop(-8, F + .57, 21); v.put(1, 22, "drawers[facing=east]"); v.prop(1, F + 1, 22); v.put(1, 23, "crate"); v.put(1, F + 1, 23, "barrel"); v.put(-10, 22, "locker_low[facing=west]"); v.weapon(-10, F + 1, 22); v.put(-10, 23, "crate"); v.prop(-10, F + 1, 23);
        v.put(0, 24, "barrel"); v.prop(0, F + 1, 24); v.put(-1, 24, "counter_cargo[facing=south]"); v.put(-2, 24, "counter_cargo[facing=south]"); v.prop(-2, F + 1, 24); v.put(-1, F + 1, 24, "lantern"); v.put(-8, 24, "crate"); v.put(-7, 24, "crate"); v.put(-7, F + 1, 24, "crate"); v.prop(-8, F + 1, 24);
    }
    private static void street(View v) {
        // arrivals board in the avenue and departures board before the way to Waste
        for (int x = -17; x <= -14; x++) for (int y = 0; y < 5; y++) v.put(x, F + y, 24, y == 0 || y == 4 ? "titanium" : x == -14 || x == -17 ? "strip_cargo" : y > 1 ? "screen_cargo" : "panel_cargo");
        for (int x = -4; x <= -2; x++) for (int y = 0; y < 5; y++) v.put(x, F + y, 29, y == 0 || y == 4 ? "titanium" : y == 1 ? "panel_cargo" : "screen_cargo");
        v.put(-15, 23, "bench[facing=north]"); v.put(-14, 23, "bench[facing=north]"); v.prop(-14, F + .57, 23); v.put(-15, 22, "crate"); v.prop(-15, F + 1, 22);
        v.put(-4, 30, "counter_cargo[facing=south]"); v.prop(-4, F + 1, 30); v.put(-2, 28, "crate"); v.prop(-2, F + 1, 28); v.put(-3, 28, "barrel");
        for (int x : new int[]{-9, -6, 2}) for (int z = 26; z <= 27; z++) v.put(x, F + 5, z, z == 26 ? "cable" : "lantern");
        v.put(0, 33, "crate"); v.put(0, 32, "crate"); v.put(0, F + 1, 33, "barrel"); v.prop(0, F + 1, 32); v.put(-6, 33, "drawers[facing=north]"); v.weapon(-6, F + 1, 33);
    }
    private static void parcels(View v) {
        for (int x = 16; x <= 19; x++) for (int y = 0; y < 3; y++) v.put(x, F + y, 31, y == 0 ? "titanium" : x == 16 ? "strip_cargo" : y == 1 ? "rack_cargo[facing=" + (x == 18 ? "south" : "north") + "]" : "screen_cargo");
        for (int x = 11; x <= 15; x++) { v.shelf(x, F, 33, "north", x == 13); v.shelf(x, F + 1, 33, "north", false); v.put(x, F + 2, 33, x == 13 ? "strip_cargo[axis=x]" : "titanium_panel"); }
        racks(v, "north", 6, 33, 7, 33); v.put(8, 33, "crate"); v.prop(8, F + 1, 33); v.put(9, 33, "bench[facing=north]"); v.put(10, 33, "bench[facing=north]");
        // customs counter in the north-east
        for (int x = 15; x <= 17; x++) v.put(x, 24, "counter_cargo[facing=south]"); v.put(16, F + 1, 24, "monitor_cargo[facing=south]"); v.prop(15, F + 1, 24); v.weapon(17, F + 1, 24); lockers(v, "south", 16, 22, 17, 22); v.put(18, 22, "drawers[facing=south]"); v.prop(18, F + 1, 22); v.put(19, 22, "rack_cargo[facing=south]"); v.put(19, F + 1, 22, "rack_cargo[facing=south]"); v.put(19, 23, "crate"); v.prop(19, F + 1, 23); v.put(15, 22, "stool_dark");
        v.put(14, 24, "planter_titanium"); v.put(14, F + 1, 24, "leaves_amber"); v.put(8, 22, "crate"); v.put(7, 22, "crate"); v.put(7, F + 1, 22, "crate"); v.prop(8, F + 1, 22);
    }
    private static void yard(View v) {
        v.put(-13, 33, "crate"); v.put(-12, 33, "crate"); v.put(-12, F + 1, 33, "crate"); v.put(-12, 32, "barrel"); v.prop(-13, F + 1, 33); v.weapon(-12, F + 1, 32); v.put(-16, 32, "titanium_panel"); v.put(-16, F + 1, 32, "strip_cargo"); v.put(-16, F + 2, 32, "titanium_slab"); v.put(-16, 33, "tank_cap");
        v.put(-12, 29, "crate"); v.prop(-12, F + 1, 29); v.put(-12, 30, "locker_low[facing=west]"); v.prop(-12, F + 1, 30);
    }

    // ------------------------------------------------------------------------------------------------ overhead
    private static void high(View v) {
        for (int x = -11; x <= 6; x++) air(v, x, F + 10, 13, Math.floorMod(x, 7) == 0 ? "greeble" : "pipe_alu"); for (int z = 14; z <= 33; z++) if (z > 23) { air(v, -22, F + 14, z, z % 6 == 0 ? "greeble" : "pipe_alu"); }
        for (int x = -16; x <= 19; x++) { air(v, x, F + 13, 33, Math.floorMod(x, 7) == 3 ? "greeble" : "pipe_engineering"); air(v, x, F + 14, 33, "pipe_alu"); }
        for (int x = 8; x <= 15; x++) air(v, x, F + 12, 22, x % 7 == 3 ? "greeble" : "pipe_engineering");
        for (int x = -6; x <= 19; x++) if (x < 1 || x > 3) air(v, x, F + 7, 30, Math.floorMod(x, 6) == 5 ? "greeble" : "pipe_engineering");
        // boxes stowed high on brackets over the parcel shelves
        stack(v, 12, 33, 16, 33, F + 8, 2, 1, null); for (int x = 12; x <= 16; x += 2) v.put(x, F + 7, 33, "titanium_rib");
        // trusses over the short leg and the avenue
        for (int x : new int[]{9, 15}) for (int z = 22; z <= 33; z++) { air(v, x, F + 14, z, "titanium_rib[axis=z]"); if (z % 3 == 0) air(v, x, F + 15, z, "titanium_panel"); }
        for (int[] p : new int[][]{{-20, 26, 11}, {-18, 30, 12}, {8, 24, 9}, {11, 32, 10}, {5, 32, 9}, {12, 24, 10}, {5, 21, 10}, {-13, 32, 9}, {17, 32, 8}, {-5, 31, 7}, {-2, 14, 10}}) lamp(v, p[0], F + p[2], p[1]);
        for (int[] q : new int[][]{{6, 21, 9}, {-22, 26, 12}, {19, 33, 9}, {9, 33, 10}}) if (v.free(q[0], F + q[2], q[1]) && v.free(q[0], F + q[2] - 1, q[1]) && v.wall(q[0], F + q[2], q[1]) != null) v.banner(q[0], F + q[2], q[1]);
    }
    private static void floors(View v) {
        v.floors((x, z) -> {
            if (String.valueOf(v.get(x, F, z)).equals("outline")) return null;
            if (x >= -10 && x <= 5 && z >= 15 && z <= 19) return z == 15 || z == 19 ? "hazard" : z == 17 && Math.floorMod(x, 3) == 0 ? "inlay_cargo" : (x + z & 3) == 0 ? "titanium_tile" : "floor2_cargo";
            if (x >= -10 && x <= 1 && z >= 20 && z <= 25) return z == 24 || z == 21 ? "titanium_tile" : "floor2_cargo";
            // guide lines: the avenue, the canyon and a slanting one through the parcel hall
            if (x == -13 && z > 14 && z < 27 && z % 3 == 0 || z == 27 && x > -12 && x < 5 && Math.floorMod(x, 3) == 1 || x == -6 && z > 28 && Math.floorMod(z, 2) == 0 || x == 11 && z > 23 && z < 33 && z % 3 == 0) return "inlay_cargo";
            if (x < -18 && z > 23 && z < 28) return (x + z & 1) == 0 ? "titanium_tile" : "floor2_cargo"; if (x < -16 && z > 29 && z < 32) return "titanium_tile";
            return (x * 3 + z * 5) % 13 == 0 ? "titanium_tile" : (x + z & 7) == 0 ? "floor2_cargo" : null;
        });
        v.ceiling(F + 17, (x, z) -> x > -12 && x < 7 && z > 13 && z < 27 ? null : Math.floorMod(x + z, 9) < 1 ? "lamp_warm" : Math.floorMod(x + z, 9) == 1 ? "strip_cargo[axis=x]" : "titanium_tile");
    }
}
