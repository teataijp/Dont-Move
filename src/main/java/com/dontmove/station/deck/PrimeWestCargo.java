package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeWest.air;
import static com.dontmove.station.deck.PrimeWest.lamp;

/**
 * Cargo, the harbour hall. The crane lane is its nave: portal frames, rails and the sorting ring the load flies through. East of it
 * stands a container town with streets, a den and a roof terrace; the west wing is a berth with a freighter, quay and jetty. Two
 * systems of catwalks, one from the Great Hall and one from Hydroponics, meet at the southern crane stop.
 */
final class PrimeWestCargo {
    private static final int F = View.F, UP = View.UP, SKY = F + 20;
    private static final String[] C = {"teal", "rust", "white", "yellow"};
    private PrimeWestCargo() {}

    static void build(View v) {
        frames(v); decks(v); town(v); freighter(v);
        v.task("05/manifest", -40, 36, "north"); v.task("05/pad1", -62, 42, "east"); v.task("05/pad2", -80, 66, "east"); v.task("05/pad3", -36, 51, "west"); v.task("05/parcels", -44, 66, "west"); v.area(14, -56, 59);
        nave(v); receiving(v); den(v); bay(v); street(v); roofTown(v); sorter(v); avenue(v); quay(v); walls(v);
        v.rails("rail_metal"); for (int[] g : new int[][]{{-54, 33}, {-54, 34}, {-54, 53}, {-54, 54}, {-59, 54}}) if (PrimeWest.is(v, g[0], UP, g[1], "rail")) v.set(g[0], UP, g[1], null);
        v.cells((x, z) -> { if (PrimeWest.is(v, x, UP, z, "rail") && (z > 62 || x < -53 && x > -60 && z > 54)) v.set(x, UP, z, null); return null; });
        PrimeWest.ductTrim(v); floors(v);
    }

    // ------------------------------------------------------------------------------------------------ structure
    /** Portal frames over the crane lane, the rails they carry and the seat of the sorting ring. */
    private static void frames(View v) {
        for (int z : new int[]{31, 37, 45, 52}) {
            for (int x : new int[]{-62, -50}) for (int y = 0; y < 20; y++) if (v.free(x, F + y, z)) v.put(x, F + y, z, y == 0 ? "titanium" : y == 1 ? "hazard" : y == 3 || y == 4 ? "strip_cargo" : y % 6 == 5 ? "titanium_panel" : "titanium_rib");
            for (int i = 1; i <= 3; i++) for (int y = 19 - (3 - i) * 2; y < 20; y++) { v.put(-62 + i, F + y, z, y == 19 - (3 - i) * 2 ? "hazard" : "titanium_panel"); v.put(-50 - i, F + y, z, y == 19 - (3 - i) * 2 ? "hazard" : "titanium_panel"); }
            for (int x = -58; x <= -54; x++) for (int y = 18; y < 20; y++) if (v.free(x, F + y, z)) v.put(x, F + y, z, y == 18 ? Math.abs(x + 56) < 1 ? "lamp_warm" : "titanium_rib[axis=x]" : "titanium_panel");
            for (int x : new int[]{-59, -54}) for (int y = 13; y < 18; y++) if (v.free(x, F + y, z)) v.put(x, F + y, z, y == 13 ? "hazard" : "titanium_rib");
        }
        for (int z = 30; z <= 56; z++) for (int x : new int[]{-59, -54}) v.put(x, F + 12, z, z == 30 || z == 56 ? "hazard" : Math.floorMod(z, 5) == 0 ? "panel_cargo" : "titanium_rib[axis=z]");
        for (int x = -58; x <= -55; x++) { v.put(x, F + 12, 30, "titanium_rib[axis=x]"); v.put(x, F + 12, 56, "titanium_rib[axis=x]"); }
        // sorting ring: cradle below, slot in the wall beside it
        for (int x = -58; x <= -55; x++) for (int z = 40; z <= 42; z++) v.put(x, z, x == -58 || x == -55 ? "hazard" : z == 41 ? "greeble" : "titanium_panel");
        for (int z = 40; z <= 42; z++) for (int y = 4; y <= 13; y++) v.set(-63, F + y, z, y == 4 || y == 13 ? "hazard" : null);
        for (int z = 39; z <= 43; z += 4) for (int y = 4; y <= 13; y++) v.set(-63, F + y, z, y % 3 == 1 ? "strip_cargo" : "titanium_panel");
        v.machine(-56, F + 8, 41, "sortwheel");
        // trusses across the rest of the hall
        v.cells((x, z) -> { if (x > -49 && Math.floorMod(z, 6) == 2 || x < -62 && Math.floorMod(x, 6) == 2) for (int y = 17; y < 20; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 18 ? Math.floorMod(x > -49 ? x : z, 4) == 0 ? "titanium_panel" : null : "titanium_rib[axis=" + (x > -49 ? "x" : "z") + "]"); return null; });
    }
    private static void decks(View v) {
        String c = "catwalk";
        v.walkway(-41, 33, -33, 37, c); v.walkway(-49, 35, -42, 37, c); v.walkway(-54, 31, -50, 37, c); // from the Great Hall to the north stop
        v.walkway(-38, 38, -36, 47, c); // over the first block and the street
        v.walkway(-50, 53, -45, 55, c); v.walkway(-54, 53, -51, 56, c); v.walkway(-58, 56, -55, 56, c); // south stop
        v.walkway(-80, 54, -59, 56, c); v.walkway(-65, 53, -59, 53, c); v.walkway(-61, 51, -59, 52, c); v.walkway(-62, 53, -62, 53, c); v.flight(-62, 54, "south", 2, "titanium", "titanium_rib"); v.walkway(-80, 52, -73, 53, c); // west wing to the opening of Hydroponics
        v.flight(-42, 33, "west", 2, "titanium", "titanium_rib"); v.flight(-80, 57, "south", 2, "titanium", "titanium_rib");
        for (int[] p : new int[][]{{-42, 37}, {-35, 33}, {-54, 31}, {-54, 37}, {-54, 56}, {-51, 56}, {-59, 56}, {-64, 56}, {-66, 56}, {-73, 56}, {-73, 54}, {-77, 56}}) post(v, p[0], p[1]);
    }
    private static void post(View v, int x, int z) { if (v.d.reserved.contains(Deck.key(x, 0, z))) return; for (int y = 0; y < 5; y++) if (v.free(x, F + y, z)) v.put(x, F + y, z, y == 1 ? "hazard" : y == 3 ? "strip_cargo" : y == 0 ? "titanium" : "titanium_panel"); }

    // ------------------------------------------------------------------------------------------------ container town
    private interface Gate { boolean at(int x, int z); }
    /** A block of stacked containers with rooms inside. Colours change along the front so that single boxes stay readable. */
    private static void shell(View v, int x0, int z0, int x1, int z1, int h, int seed, Gate g) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = 0; y < h; y++) {
            boolean w = x == x0 || x == x1 || z == z0 || z == z1, gate = g.at(x, z) && y < 3; if (!w && y < h - 1 || gate) continue;
            int bay = (x - x0) / 4 + (z - z0) / 4 * 3 + y / 2 * 2 + seed; boolean frame = (g.at(x - 1, z) || g.at(x + 1, z) || g.at(x, z - 1) || g.at(x, z + 1)) && w && y < 4;
            v.put(x, F + y, z, y == h - 1 ? h == 4 ? "container_" + C[Math.floorMod(bay, 4)] + "_t" : "titanium_tile" : frame ? y == 3 ? "hazard" : y == 1 ? "strip_cargo" : "titanium_panel" : "container_" + C[Math.floorMod(bay, 4)] + (y % 2 == 0 ? "_b" : "_t"));
        }
    }
    private static void town(View v) {
        shell(v, -44, 38, -34, 43, 4, 0, (x, z) -> z == 43 && (x == -42 || x == -41) || z == 38 && (x == -36 || x == -35));
        shell(v, -44, 48, -34, 55, 6, 1, (x, z) -> z == 48 && x >= -40 && x <= -38 || x == -44 && (z == 53 || z == 54) || z == 55 && (x == -41 || x == -40));
    }
    private static void den(View v) {
        v.flight(-42, 50, "west", 2, "titanium", "titanium_rib"); // terrace to alley, through the front of the block
        v.put(-43, 42, "sofa_lounge_arm[facing=north]"); v.put(-43, 41, "sofa_lounge[facing=east]"); v.put(-43, 40, "sofa_lounge_arm[facing=east]"); v.put(-41, 40, "table_low"); v.prop(-41, F + .5, 40); v.put(-43, 39, "locker_low[facing=east]"); v.put(-43, F + 1, 39, "lantern"); v.shelf(-41, F, 39, "south", true); v.shelf(-40, F, 39, "south", false); v.put(-39, 39, "arcade_lime_low[facing=south]"); v.put(-39, F + 1, 39, "arcade_lime[facing=south]"); v.put(-38, 39, "arcade_pink_low[facing=south]"); v.put(-38, F + 1, 39, "arcade_pink[facing=south]"); v.put(-39, 41, "stool_dark");
        v.put(-35, 42, "bed_head[facing=west]"); v.put(-36, 42, "bed_foot[facing=west]"); v.put(-38, 42, "drawers[facing=north]"); v.weapon(-38, F + 1, 42); v.put(-39, 42, "fridge[facing=north]"); v.put(-43, F + 2, 41, "banner_lounge[facing=east]"); v.put(-43, F + 1, 41, "banner_lounge_low[facing=east]"); v.put(-37, F + 2, 42, "sconce[facing=north]"); v.put(-42, F + 2, 39, "sconce[facing=south]");
        for (int x = -42; x <= -37; x++) for (int z = 40; z <= 41; z++) if (v.free(x, F, z)) v.set(x, F, z, "rug_lounge");
    }
    /** Loading bay under the terrace. */
    private static void bay(View v) {
        for (int x = -43; x <= -42; x++) { v.put(x, 49, "rack_cargo[facing=south]"); v.put(x, F + 1, 49, x == -43 ? "rack_cargo[facing=south]" : "monitor_cargo[facing=south]"); } v.put(-41, 49, "crate"); v.prop(-41, F + 1, 49); v.shelf(-35, F, 50, "west", true); v.shelf(-35, F + 1, 50, "west", false);
        v.put(-35, 54, "crate"); v.put(-36, 54, "crate"); v.put(-35, F + 1, 54, "barrel"); v.prop(-36, F + 1, 54); v.put(-37, 54, "drawers[facing=north]"); v.weapon(-37, F + 1, 54); v.put(-35, 49, "locker[facing=west]"); v.put(-35, F + 1, 49, "locker[facing=west]"); v.put(-36, 49, "locker_low[facing=south]"); v.prop(-36, F + 1, 49);
        for (int x = -39; x <= -38; x++) v.put(x, 54, "bench[facing=north]"); v.put(-42, 54, "barrel"); v.weapon(-42, F + 1, 54);
        for (int[] q : new int[][]{{-41, 51}, {-38, 53}}) v.put(q[0], F + 4, q[1], "lantern"); for (int x = -43; x <= -35; x++) if (v.free(x, F + 4, 50)) v.put(x, F + 4, 50, "pipe_alu");
    }
    private static void street(View v) {
        // stalls, awnings and strings of lights between the two fronts
        for (int x = -44; x <= -34; x++) if (x % 3 == 0) for (int z = 44; z <= 47; z++) if (v.free(x, F + 5, z)) v.set(x, F + 5, z, z == 45 && x % 2 == 0 ? "lantern" : "cable");
        v.put(-33, 45, "counter_cargo[facing=west]"); v.put(-33, 46, "counter_cargo[facing=west]"); v.put(-33, 44, "fridge[facing=west]"); v.put(-33, F + 1, 44, "fridge[facing=west]"); v.put(-33, 47, "locker[facing=west]"); v.put(-33, F + 1, 47, "locker[facing=west]"); v.prop(-33, F + 1, 46); v.put(-33, F + 1, 45, "monitor_cargo[facing=west]");
        for (int z = 44; z <= 47; z++) { v.put(-33, F + 3, z, "hazard"); v.put(-34, F + 3, z, z % 2 == 0 ? "container_yellow_t" : "container_white_t"); } v.put(-33, F + 2, 45, "sconce[facing=west]"); v.put(-36, 46, "stool_dark"); v.put(-36, 45, "stool_dark"); 
        v.put(-36, 44, "crate"); v.weapon(-36, F + 1, 44); v.put(-37, 44, "barrel"); v.put(-43, 47, "crate"); v.put(-42, 47, "crate"); v.put(-43, F + 1, 47, "crate"); v.prop(-42, F + 1, 47); v.drawers(-35, 47, "north", false);
        v.put(-33, 39, "crate"); v.put(-33, 40, "barrel"); v.put(-33, 41, "crate"); v.put(-33, F + 1, 41, "crate"); v.prop(-33, F + 1, 39); v.put(-33, 43, "rack_cargo[facing=west]"); v.put(-33, F + 1, 43, "rack_cargo[facing=west]"); v.put(-33, 42, "crate"); v.put(-33, F + 1, 42, "crate");
        // alley below the trunk duct
        for (int z = 39; z <= 43; z++) if (z != 41) { v.put(-49, z, z % 2 == 0 ? "greeble" : "titanium_panel"); v.put(-49, F + 1, z, z == 40 ? "screen_cargo" : "pipe_alu"); } v.put(-49, 41, "bench[facing=east]"); v.put(-45, 40, "crate"); v.prop(-45, F + 1, 40); v.put(-45, 41, "barrel"); v.weapon(-45, F + 1, 41);
    }
    /** Terrace, foreman's cabin and the stacks that rise behind it to the roof. */
    private static void roofTown(View v) {
        // cabin
        for (int x = -39; x <= -35; x++) for (int z = 51; z <= 55; z++) { boolean w = x == -39 || x == -35 || z == 51 || z == 55, door = x == -39 && (z == 52 || z == 53); for (int y = 0; y < 3; y++) if (w && !(door && y < 3)) v.put(x, UP + y, z, (x == -39 || x == -35) && (z == 51 || z == 55) ? "titanium_panel" : y == 0 ? "container_yellow_b" : y == 2 ? "titanium" : "glass_clear"); v.put(x, UP + 3, z, w ? "hazard" : x == -37 && z == 53 ? "lamp_warm" : "titanium_panel"); }
        v.put(-36, UP, 52, "console_cargo[facing=west]"); v.put(-36, UP, 53, "console_cargo[facing=west]"); v.put(-37, UP, 53, "chair[facing=east]"); v.put(-36, UP, 54, "drawers[facing=west]"); v.weapon(-36, UP + 1, 54); v.put(-38, UP, 54, "locker_low[facing=north]"); v.prop(-38, UP + 1, 54);
        // seats, crates, planting on the terrace
        v.put(-43, UP, 54, "crate"); v.put(-42, UP, 54, "barrel"); v.prop(-43, UP + 1, 54); v.put(-41, UP, 49, "bench[facing=south]"); v.put(-42, UP, 49, "bench[facing=south]"); v.prop(-42, UP + .57, 49); v.put(-43, UP, 49, "planter_titanium"); v.put(-43, UP + 1, 49, "leaves_amber"); v.put(-40, UP, 49, "planter_titanium"); v.put(-40, UP + 1, 49, "fern"); v.put(-42, UP, 53, "table_low"); v.weapon(-42, UP + .5, 53);
        // high-bay stacks along the inner wall
        for (int z = 43; z <= 56; z++) for (int y = UP + (z >= 48 && z <= 55 ? 0 : 0); y < F + 17; y++) { int k = (y - UP) / 2, bay = (z - 43) / 5; int top = new int[]{F + 12, F + 16, F + 14}[bay]; if (y >= top) continue; if (v.free(-33, y, z)) v.put(-33, y, z, "container_" + C[Math.floorMod(k * 3 + bay * 2 + 1, 4)] + ((y - UP) % 2 == 0 ? "_b" : "_t")); if (y > UP + 5 && bay != 0 && y < top - 2 && v.free(-34, y, z)) v.put(-34, y, z, "container_" + C[Math.floorMod(k * 3 + bay * 2 + 2, 4)] + ((y - UP) % 2 == 0 ? "_b" : "_t")); }
        for (int z = 48; z <= 56; z++) for (int y = UP + 4; y < UP + 6; y++) if (v.free(-34, y, z)) v.put(-34, y, z, y == UP + 4 ? "titanium_panel" : "hazard");
    }

    // ------------------------------------------------------------------------------------------------ nave and receiving
    private static void nave(View v) {
        // cold boxes and tools along the west wall
        v.container(-62, F, 32, -61, 36, "teal", "south"); v.container(-62, F + 2, 32, -61, 36, "white", "south"); v.container(-62, F + 4, 33, -61, 36, "rust", "south"); v.container(-62, F + 6, 32, -62, 36, "yellow", "south");
        v.put(-60, 32, "crate"); v.put(-60, 33, "crate"); v.put(-60, F + 1, 32, "crate"); v.prop(-60, F + 1, 33); v.put(-60, 36, "barrel"); v.weapon(-60, F + 1, 36);
        v.put(-62, 38, "counter_cargo[facing=east]"); v.put(-62, 39, "counter_cargo[facing=east]"); v.put(-62, F + 1, 38, "monitor_cargo[facing=east]"); v.prop(-62, F + 1, 39); v.put(-62, 44, "titanium_panel"); v.put(-62, F + 1, 44, "strip_cargo"); v.put(-62, F + 2, 44, "titanium_slab");
        v.put(-62, 47, "titanium_panel"); v.put(-62, F + 1, 47, "strip_cargo"); v.put(-62, F + 2, 47, "titanium_slab"); v.shelf(-62, F, 48, "east", true); v.shelf(-62, F + 1, 48, "east", false); v.shelf(-62, F, 49, "east", false); v.put(-62, F + 1, 49, "crate"); v.put(-62, 50, "locker[facing=east]"); v.put(-62, F + 1, 50, "locker[facing=east]"); v.put(-62, 51, "drawers[facing=east]"); v.prop(-62, F + 1, 51);
        // under the north stop: ready room behind a rack wall
        for (int z = 32; z <= 36; z++) { v.put(-54, z, z == 34 ? "rack_cargo[facing=west]" : "titanium_panel"); v.put(-54, F + 1, z, z == 34 ? "monitor_cargo[facing=west]" : z % 2 == 0 ? "screen_cargo" : "rack_cargo[facing=west]"); v.put(-54, F + 2, z, z == 34 ? "titanium_panel" : "strip_cargo[axis=z]"); }
        v.put(-53, 32, "bench[facing=east]"); v.put(-53, 33, "bench[facing=east]"); v.put(-53, 35, "locker[facing=east]"); v.put(-53, F + 1, 35, "locker[facing=east]"); v.put(-53, 36, "locker_low[facing=east]"); v.weapon(-53, F + 1, 36); v.prop(-53, F + .57, 33);
        // on the stop: signal desk
        v.put(-53, UP, 37, "console_cargo[facing=north]"); v.put(-52, UP, 37, "drawers[facing=north]"); v.prop(-52, UP + 1, 37); v.put(-53, UP, 31, "crate"); v.weapon(-53, UP + 1, 31); v.put(-52, UP, 31, "barrel"); v.put(-51, UP, 31, "locker_low[facing=south]"); v.prop(-51, UP + 1, 31);
        v.put(-52, UP, 56, "console_cargo[facing=north]"); v.put(-53, UP, 56, "crate"); v.prop(-53, UP + 1, 56);
        // stair to the tunnels: warning lamps
        v.put(-58, 46, "titanium_panel"); v.put(-58, F + 1, 46, "strip_cargo"); v.put(-58, F + 2, 46, "lantern"); v.put(-58, 49, "titanium_panel"); v.put(-58, F + 1, 49, "strip_cargo"); v.put(-58, F + 2, 49, "lantern");
        v.put(-52, 45, "crate"); v.put(-51, 45, "crate"); v.put(-51, F + 1, 45, "crate"); v.prop(-52, F + 1, 45); v.put(-52, 44, "barrel");
        v.put(-52, 38, "crate"); v.prop(-52, F + 1, 38); v.put(-51, 38, "crate"); v.put(-50, 38, "crate"); v.put(-51, F + 1, 38, "crate");
    }
    private static void receiving(View v) {
        // a wall of arrivals screens hides the hall from the door to the Great Hall
        for (int z = 29; z <= 32; z++) for (int y = 0; y < 5; y++) v.put(-37, F + y, z, y == 0 || y == 4 ? "titanium" : z == 32 ? "strip_cargo" : y > 1 ? "screen_cargo" : "panel_cargo");
        v.put(-36, 29, "crate"); v.put(-36, 30, "crate"); v.put(-36, F + 1, 29, "crate"); v.prop(-36, F + 1, 30); v.put(-36, 31, "bench[facing=east]"); v.put(-38, 29, "counter_cargo[facing=west]"); v.put(-38, 30, "counter_cargo[facing=west]"); v.put(-38, 31, "counter_cargo[facing=west]"); v.put(-38, F + 1, 30, "monitor_cargo[facing=west]"); v.prop(-38, F + 1, 31); v.weapon(-38, F + 1, 29); v.put(-39, 30, "stool");
        v.put(-41, 36, "titanium_panel"); v.put(-41, 37, "titanium_panel"); v.put(-41, F + 1, 37, "strip_cargo"); v.put(-41, F + 1, 36, "rack_cargo[facing=north]"); v.put(-38, 37, "counter_cargo[facing=north]"); v.put(-37, 37, "counter_cargo[facing=north]"); v.prop(-38, F + 1, 37); v.put(-37, F + 1, 37, "monitor_cargo[facing=north]");
        for (int x = -47; x <= -42; x++) { v.shelf(x, F, 29, "south", x == -45); v.shelf(x, F + 1, 29, "south", false); v.put(x, F + 2, 29, x % 2 == 0 ? "crate" : "titanium_slab"); } v.put(-41, 29, "titanium_panel"); v.put(-41, F + 1, 29, "strip_cargo"); v.put(-41, F + 2, 29, "titanium_slab");
        v.put(-43, 31, "crate"); v.put(-42, 31, "crate"); v.put(-42, F + 1, 31, "barrel"); v.prop(-43, F + 1, 31); v.put(-44, 31, "alu_slab"); v.put(-33, 36, "locker[facing=west]"); v.put(-33, F + 1, 36, "locker[facing=west]"); v.put(-33, 35, "drawers[facing=west]"); v.weapon(-33, F + 1, 35); v.put(-33, 37, "barrel");
        // jetty furniture
        v.put(-41, UP, 35, "crate"); v.prop(-41, UP + 1, 35); v.put(-40, UP, 35, "barrel"); v.put(-35, UP, 35, "locker_low[facing=south]"); v.weapon(-35, UP + 1, 35);
    }

    // ------------------------------------------------------------------------------------------------ sorter
    /** Fenced island: two belts and the arm that moves parcels between them. */
    private static void sorter(View v) {
        int X = 9, Z = 52;
        for (int z : new int[]{12, 16}) { for (int x = -49; x <= -44; x++) v.put(x + X, z + Z, "conveyor[facing=east]"); for (int x : new int[]{-50, -43}) { boolean feed = (x == -50) == (z == 12); for (int y = 0; y < (feed ? 6 : 3); y++) v.put(x + X, F + y, z + Z, y == 0 ? "greeble" : y == 1 ? feed ? "panel_cargo" : "titanium_panel" : feed ? y == 5 ? "greeble" : "titanium_rib" : "titanium_slab"); } }
        v.put(-47 + X, 14 + Z, "greeble"); v.machine(-47 + X, F + 1, 14 + Z, "sorter");
        for (int z = 13; z <= 15; z++) { v.put(-50 + X, z + Z, "rail_metal"); v.put(-43 + X, z + Z, "rail_metal"); } v.put(-50 + X, F + 1, 14 + Z, "rail_metal"); v.put(-43 + X, F + 1, 14 + Z, "rail_metal");
        v.put(-49 + X, 14 + Z, "rack_cargo[facing=west]"); v.put(-49 + X, F + 1, 14 + Z, "lantern"); v.put(-44 + X, 14 + Z, "console_cargo[facing=east]"); v.put(-45 + X, 15 + Z, "crate"); v.put(-44 + X, 15 + Z, "crate"); v.put(-44 + X, F + 1, 15 + Z, "crate"); v.put(-49 + X, 15 + Z, "barrel");
        // chutes from the wall racks feed the island
        for (int x = -41; x <= -34; x++) for (int y = 0; y < 2; y++) { v.put(x, F + y, 69, y == 1 && x % 3 == 0 ? "screen_cargo" : x % 2 == 0 ? "titanium_panel" : "greeble"); } for (int x = -41; x <= -34; x++) v.put(x, F + 2, 69, "hazard");
        for (int z = 62; z <= 68; z++) { v.put(-33, z, z % 3 == 0 ? "rack_cargo[facing=west]" : "container_" + C[z / 2 % 4] + "_b"); v.put(-33, F + 1, z, z % 3 == 0 ? "rack_cargo[facing=west]" : "container_" + C[z / 2 % 4] + "_t"); if (z > 63) { v.put(-33, F + 2, z, "titanium_panel"); v.put(-33, F + 3, z, z % 2 == 0 ? "strip_cargo[axis=z]" : "greeble"); } }
        // pigeonholes hide the parcel desk from the avenue
        for (int x = -44; x <= -42; x++) { v.shelf(x, F, 63, "north", x == -43); v.shelf(x, F + 1, 63, "north", false); v.put(x, F + 2, 63, x == -43 ? "strip_cargo[axis=x]" : "titanium_panel"); } v.put(-44, 65, "counter_cargo[facing=west]"); v.prop(-44, F + 1, 65); v.put(-44, 64, "counter_cargo[facing=west]"); v.put(-44, F + 1, 64, "monitor_cargo[facing=west]"); v.put(-43, 65, "crate"); v.put(-43, 64, "crate"); v.put(-43, F + 1, 64, "crate"); v.put(-43, 68, "crate"); v.put(-44, 68, "barrel"); v.weapon(-44, F + 1, 68); v.put(-43, F + 1, 68, "barrel"); v.put(-44, 69, "locker[facing=north]"); v.put(-44, F + 1, 69, "locker[facing=north]");
        v.put(-37, 62, "crate"); v.put(-36, 62, "crate"); v.prop(-37, F + 1, 62); v.put(-36, F + 1, 62, "barrel"); v.drawers(-39, 62, "north", true);
        // departures board above
        for (int x = -42; x <= -35; x++) for (int y = 9; y <= 12; y++) v.put(x, F + y, 63, y == 9 || y == 12 || x == -42 || x == -35 ? "titanium_panel" : "screen_cargo"); for (int x : new int[]{-41, -36}) for (int y = 13; y < 17; y++) v.put(x, F + y, 63, "titanium_rib");
    }

    // ------------------------------------------------------------------------------------------------ avenue, berth, quay
    private static void avenue(View v) {
        // dispatch kiosk in the middle of the avenue
        for (int x = -53; x <= -50; x++) for (int z = 58; z <= 60; z++) { boolean mid = z == 59 && (x == -52 || x == -51); if (mid) { for (int y = 0; y < 6; y++) v.put(x, F + y, z, y < 1 ? "titanium" : y == 5 ? "hazard" : y == 1 ? "rack_cargo[facing=" + (x == -52 ? "west" : "east") + "]" : "screen_cargo"); } else { boolean corner = (x == -53 || x == -50) && z != 59; v.put(x, z, corner ? "titanium_panel" : "counter_cargo[facing=" + (x == -53 ? "west" : x == -50 ? "east" : z == 58 ? "north" : "south") + "]"); if (corner) { for (int y = 1; y < 4; y++) v.put(x, F + y, z, y == 2 ? "strip_cargo" : "titanium_panel"); } } if (!mid) v.put(x, F + 4, z, "container_yellow_t"); }
        v.prop(-52, F + 1, 58); v.prop(-51, F + 1, 60); v.weapon(-53, F + 1, 59); v.prop(-50, F + 1, 59);
        // pallets that break the long view under the duct
        for (int[] q : new int[][]{{-41, 57}, {-40, 57}, {-41, 58}}) v.put(q[0], q[1], "crate"); v.put(-41, F + 1, 57, "crate"); v.prop(-41, F + 1, 58); v.weapon(-40, F + 1, 57);
        v.container(-46, F, 57, -45, 58, "rust", "south"); v.container(-46, F + 2, 57, -45, 58, "white", "south");
        // forklift with a load on its forks
        int x = -73, z = 60; for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) v.put(x + i, z + j, "container_yellow_b"); v.put(x + 1, F + 1, z, "titanium_panel"); v.put(x + 1, F + 1, z + 1, "titanium_panel"); v.put(x, F + 1, z, "throne[facing=west]"); for (int y = 1; y < 3; y++) { v.put(x, F + y, z + 1, "rod"); v.put(x + 1, F + y + 1, z, "rod"); } v.put(x, F + 3, z + 1, "titanium_slab"); v.put(x, F + 3, z, "titanium_slab"); v.put(x + 1, F + 3, z + 1, "titanium_slab"); v.put(x + 1, F + 4, z, "lantern");
        for (int j = 0; j < 2; j++) { v.put(x - 1, z + j, "greeble"); v.put(x - 1, F + 1, z + j, "pipe_alu"); v.put(x - 1, F + 2, z + j, "pipe_alu"); }
        // screen of boxes beside the Hydroponics door
        v.container(-66, F, 52, -65, 53, "teal", "west"); v.put(-66, F + 2, 52, "crate"); v.put(-65, F + 2, 52, "crate"); v.put(-65, F + 2, 53, "barrel"); v.put(-64, 52, "crate"); v.prop(-64, F + 1, 52); v.put(-64, 53, "locker_low[facing=south]"); v.weapon(-64, F + 1, 53);
        v.put(-74, 52, "rack_cargo[facing=south]"); v.put(-75, 52, "rack_cargo[facing=south]"); v.put(-74, F + 1, 52, "rack_cargo[facing=south]"); v.put(-75, F + 1, 52, "monitor_cargo[facing=south]"); v.put(-76, 52, "drawers[facing=south]"); v.prop(-76, F + 1, 52); v.put(-77, 52, "crate"); v.put(-78, 52, "crate"); v.put(-78, F + 1, 52, "crate"); v.weapon(-77, F + 1, 52); for (int k = 53; k <= 55; k++) { v.put(-80, k, k == 54 ? "crate" : "barrel"); } v.prop(-80, F + 1, 54); v.put(-80, 52, "tank_cap"); v.put(-80, F + 1, 52, "tank_cap");
        v.put(-76, 59, "bench[facing=east]"); v.put(-76, 60, "bench[facing=east]"); v.prop(-76, F + .57, 60); v.put(-76, 58, "planter_titanium"); v.put(-76, F + 1, 58, "leaves_deep"); v.put(-76, 61, "planter_titanium"); v.put(-76, F + 1, 61, "fern");
        // jetty
        v.put(-74, UP, 55, "crate"); v.prop(-74, UP + 1, 55); v.put(-74, UP, 53, "locker[facing=west]"); v.put(-74, UP + 1, 53, "locker[facing=west]"); v.put(-67, UP, 55, "crate"); v.weapon(-67, UP + 1, 55); v.put(-65, UP, 55, "bench[facing=north]"); v.prop(-65, UP + .57, 55); v.put(-61, UP, 51, "barrel"); v.put(-60, UP, 51, "crate"); v.prop(-60, UP + 1, 51);
    }
    /** A freighter on its skids: hold open towards the quay, cockpit at the east end, twin fins astern. */
    private static void freighter(View v) {
        int a = -72, b = -55, m = 65; // length along x, centre line between z 65 and 66
        for (int x = a; x <= b; x++) for (int z = 63; z <= 68; z++) {
            int w = Math.min(z - 63, 68 - z), nose = b - x, y1 = nose == 0 ? 3 : nose == 1 ? 5 : nose < 4 ? 6 : 7; boolean stripe = Math.floorMod(x, 5) == 0;
            for (int y = 0; y < y1; y++) {
                boolean side = w == 0, roof = y == y1 - 1, end = x == a || nose < 1, floor = y == 0, hatch = side && z == 63 && x >= -67 && x <= -64 && y > 0 && y < 4;
                if (nose == 0 && w == 0 || y == 6 && w == 0 || nose == 1 && w == 0 && y > 3) continue; if (hatch) continue;
                if (!(side || roof || end || floor || y == 5 && w == 1 && nose > 3 && false)) continue;
                boolean pane = nose <= 3 && y >= 2 && y <= 4 && !roof || side && y == 3 && x > -63 && x < -58;
                String s = floor ? w == 0 ? "hull_dark" : "titanium_tile" : pane ? "glass_clear" : roof ? w == 2 && y == 6 ? "hull_dark" : "ivory_tile" : side && y == 2 ? "container_yellow_b" : side && y == 1 ? "titanium_tile" : side && y == 5 ? "titanium_tile" : "ivory_tile";
                v.put(x, F + y, z, s);
            }
        }
        for (int x = -67; x <= -64; x++) { v.put(x, 62, "titanium_stairs[facing=south]"); v.set(x, F + 4, 63, "strip_cargo[axis=x]"); }
        // engines and fins
        for (int z : new int[]{63, 67}) for (int i = 0; i < 2; i++) for (int y = 2; y < 5; y++) for (int x = a - 2; x < a; x++) v.put(x, F + y, z + i, x == a - 2 ? y == 3 ? "reactor_core" : "hull_dark" : y == 3 ? "container_yellow_b" : "hull_dark"); for (int z = 63; z <= 68; z++) if (z != 65 && z != 66) for (int y = 0; y < 2; y++) v.put(a - 1, F + y, z, y == 0 ? "titanium" : "titanium_rib");
        for (int z : new int[]{63, 68}) for (int i = 0; i < 6; i++) for (int y = 6; y < 13 - i; y++) if (y > 6 + 0 * i) { int x = a + i - (y > 9 ? 1 : 0); if (v.free(x, F + y, z)) v.put(x, F + y, z, y == 12 - i ? "titanium_tile" : i == 1 && y > 7 ? "strip_cargo" : y == 8 ? "container_yellow_b" : "ivory_tile"); } for (int z : new int[]{63, 68}) for (int i = -1; i < 6; i++) if (v.free(a + i, F + 6, z)) v.put(a + i, F + 6, z, "titanium_panel");
        // antennae, spine lights
        for (int x = a + 6; x < b - 4; x += 3) v.put(x, F + 7, 65, "lantern"); v.put(-60, F + 7, 66, "titanium_panel"); for (int y = 8; y < 11; y++) v.put(-60, F + y, 66, "rod");
        // hold and cockpit; feet at F + 1
        int y = F + 1; v.put(-57, y, 65, "throne[facing=east]"); v.put(-57, y, 66, "throne[facing=east]"); v.put(-56, y, 65, "console_cargo[facing=west]"); v.put(-56, y, 66, "console_cargo[facing=west]"); v.put(-58, y, 67, "drawers[facing=north]"); v.weapon(-58, y + 1, 67); v.put(-58, y, 64, "rack_cargo[facing=south]"); v.put(-58, y + 1, 64, "rack_cargo[facing=south]");
        for (int z : new int[]{64, 67}) for (int h = 0; h < 4; h++) v.put(-60, y + h, z, h == 1 ? "strip_cargo" : "titanium_panel"); 
        v.container(-71, y, 66, -69, 67, "teal", "east"); v.put(-71, y, 64, "crate"); v.put(-71, y, 65, "crate"); v.put(-71, y + 1, 64, "crate"); v.prop(-71, y + 1, 65); v.put(-67, y, 67, "bench[facing=north]"); v.put(-66, y, 67, "bench[facing=north]"); v.prop(-66, y + .57, 67); v.shelf(-63, y, 67, "north", true); v.shelf(-62, y, 67, "north", false); v.put(-61, y, 67, "barrel"); v.prop(-61, y + 1, 67); v.put(-62, y, 64, "locker[facing=south]"); v.put(-62, y + 1, 64, "locker[facing=south]"); v.put(-61, y, 64, "crate"); v.weapon(-61, y + 1, 64);
        for (int x : new int[]{-69, -65, -61}) v.set(x, F + 6, 66, "lamp_warm");
        // berth: service wall behind the hull
        for (int x = -73; x <= -52; x++) for (int h = 0; h < 3; h++) if (v.free(x, F + h, 69)) v.put(x, F + h, 69, h == 2 ? "hazard" : x % 4 == 0 ? "greeble" : h == 1 ? "titanium_rib[axis=x]" : "titanium_panel");
    }
    private static void quay(View v) {
        // west end: dock gate, pad 2 behind a crate wall
        v.put(-80, 65, "titanium_panel"); v.put(-80, F + 1, 65, "strip_cargo"); v.put(-80, F + 2, 65, "titanium_slab"); v.put(-80, 68, "titanium_panel"); v.put(-80, F + 1, 68, "strip_cargo"); v.put(-80, F + 2, 68, "titanium_slab"); v.shelf(-79, F, 69, "north", true); v.shelf(-78, F, 69, "north", false); v.shelf(-78, F + 1, 69, "north", false); v.put(-80, 69, "locker[facing=north]"); v.put(-80, F + 1, 69, "locker[facing=north]"); v.put(-77, 69, "crate"); v.put(-76, 69, "crate"); v.put(-76, F + 1, 69, "barrel"); v.prop(-77, F + 1, 69); v.put(-75, 69, "drawers[facing=north]"); v.prop(-75, F + 1, 69);
        // fuel bowser between the stair and the engines
        v.put(-76, 63, "tank_cap"); v.put(-76, 64, "tank_cap"); for (int z = 63; z <= 64; z++) { for (int h = 1; h < 4; h++) v.put(-76, F + h, z, "tank_waste"); v.put(-76, F + 4, z, "tank_top"); }
        // bollards along the edge of the berth and signal masts
        for (int x : new int[]{-70, -60, -57}) { v.put(x, 62, "titanium_panel"); v.put(x, F + 1, 62, "lantern"); }
        for (int x : new int[]{-53}) { v.put(x, 62, "titanium"); for (int h = 1; h < 12; h++) v.put(x, F + h, 62, h == 3 || h == 4 ? "strip_cargo" : h == 11 ? "hazard" : "titanium_rib"); v.put(x, F + 12, 62, "lantern"); }
        v.put(-52, 66, "crate"); v.put(-52, 67, "crate"); v.put(-52, F + 1, 67, "crate"); v.prop(-52, F + 1, 66); v.put(-53, 67, "barrel"); v.weapon(-53, F + 1, 67); v.put(-53, 66, "crate"); v.put(-51, 69, "rack_cargo[facing=north]"); v.put(-51, F + 1, 69, "rack_cargo[facing=north]");
    }
    private static void walls(View v) {
        for (int z = 30; z <= 69; z++) if (v.free(-33, F + 15, z) && z % 2 == 0) air(v, -33, F + 18, z, "pipe_alu");
        for (int[] q : new int[][]{{-62, 34, 17}, {-62, 48, 16}, {-33, 30, 11}, {-33, 60, 9}, {-80, 60, 15}}) { if (v.wall(q[0], F + q[2], q[1]) != null && v.free(q[0], F + q[2], q[1]) && v.free(q[0], F + q[2] - 1, q[1])) v.banner(q[0], F + q[2], q[1]); }
        // stowage racks high on the inner wall of the nave
        for (int[] q : new int[][]{{46, 51, 8}, {46, 51, 12}, {53, 56, 10}, {53, 56, 14}}) for (int z = q[0]; z <= q[1]; z++) { if (v.free(-62, F + q[2], z)) v.put(-62, F + q[2], z, z == q[0] || z == q[1] ? "hazard" : "titanium_rib[axis=z]"); int n = Math.floorMod(z / 3 + q[2], 4); for (int y = 1; y < 3; y++) if (v.free(-62, F + q[2] + y, z)) v.put(-62, F + q[2] + y, z, "container_" + C[n] + (y == 1 ? "_b" : "_t")); }
        // numerals of light over the avenue and the north door
        for (int x = -80; x <= -72; x += 4) for (int y = 8; y < 19; y++) if (v.free(x, F + y, 69)) v.put(x, F + y, 69, y == 8 || y == 18 ? "hazard" : y > 9 && y < 15 ? "strip_cargo" : "titanium_rib");
        // work lights
        for (int[] p : new int[][]{{-40, 32, 9}, {-45, 32, 7}, {-41, 45, 13}, {-41, 52, 14}, {-38, 66, 14}, {-76, 58, 12}, {-76, 66, 12}, {-66, 65, 14}, {-60, 65, 14}, {-52, 65, 12}, {-64, 54, 13}}) lamp(v, p[0], F + p[2], p[1], "lamp_warm");
        // cable trays beside the ducts
        for (int z = 29; z <= 69; z++) for (int x : new int[]{-50, -44}) air(v, x, F + 11, z, z % 7 == 0 ? "greeble" : "pipe_engineering"); for (int x = -72; x <= -50; x++) for (int z : new int[]{56, 62}) air(v, x, F + 11, z, x % 7 == 0 ? "greeble" : "pipe_alu");
    }
    private static void floors(View v) {
        v.floors((x, z) -> {
            if (v.d.reserved.contains(Deck.key(x, 0, z)) && String.valueOf(v.get(x, F, z)).equals("outline")) return null;
            if (x >= -59 && x <= -54 && z <= 57) return x == -59 || x == -54 ? "hazard" : (x == -57 || x == -56) && Math.floorMod(z, 4) == 0 ? "inlay_cargo" : "titanium_tile";
            if (z >= 57 && z <= 61 && x < -34) return z == 57 || z == 61 ? "floor2_cargo" : z == 59 && Math.floorMod(x, 3) == 0 ? "inlay_cargo" : null; if (z == 62 && x < -53) return "hazard";
            double r = Math.hypot(x + 48.5, z - 65); if (r < 4.6 && x > -54) return r > 3.6 ? "hazard" : r < .9 ? "inlay_cargo" : Math.abs(Math.abs(x + 48.5) - Math.abs(z - 65)) < 1 ? "floor2_cargo" : "titanium_tile"; r = Math.hypot(x + 77, z - 66); if (r < 3.6 && x < -73) return r > 2.6 ? "floor2_cargo" : "titanium_tile";
            if (z >= 44 && z <= 47 && x > -50) return (x + z & 1) == 0 ? "titanium_tile" : "floor2_cargo"; if (x >= -43 && x <= -35 && (z > 38 && z < 43 || z > 48 && z < 55)) return z < 43 ? "wood_dark" : (x + z & 1) == 0 ? "floor2_cargo" : "titanium_tile";
            if (z <= 33 && x > -50) return Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 2 ? "inlay_cargo" : (x & 3) == 0 || (z & 3) == 2 ? "floor2_cargo" : null; return (x * 3 + z * 5) % 13 == 0 ? "titanium_tile" : (x + z & 7) == 0 ? "floor2_cargo" : null;
        });
    }
}
