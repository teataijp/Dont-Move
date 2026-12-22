package com.dontmove.station.deck;

import com.dontmove.core.Room;

/**
 * The bow of the vessel. Command is a bridge in the pointed nose: chart hall with the orrery, bulkhead of star screens, twin
 * thrones on a dais, a sunken helm well under the forward windows and the captain's cabin with a loft. Communications is split
 * by the thick calibration wall into call deck, reading bay and mast hall with a switch loft. The Lounge winds from the dance
 * floor round a free-standing aquarium and the jelly column to a sunken conversation pit.
 */
final class Bow {
    private static final int F = View.F, UP = View.UP;
    private Bow() {}

    static void build(Deck d) {
        command(new View(d, Room.COMMAND, "command"));
        comms(new View(d, Room.COMMUNICATIONS, "office"));
        lounge(new View(d, Room.LOUNGE, "recreation"));
    }

    // ---- shared pieces
    /** Lowers the floor by depth blocks and lines the sides. */
    private static void sink(View v, int x0, int z0, int x1, int z1, int depth, String floor, String side) {
        for (int x = x0 - 1; x <= x1 + 1; x++) for (int z = z0 - 1; z <= z1 + 1; z++) {
            boolean in = x >= x0 && x <= x1 && z >= z0 && z <= z1;
            for (int y = 1; y < depth; y++) v.set(x, F - 1 - y, z, in ? null : side);
            v.set(x, F - 1 - depth, z, in ? floor : side);
            if (in) v.set(x, F - 1, z, null);
        }
    }
    /** Something on a surface at any height, with an item spot on it. */
    private static void top(View v, int x, int y, int z, String block, double height, boolean gun) { v.put(x, y, z, block); if (gun) v.weapon(x, y + height, z); else v.prop(x, y + height, z); }
    /** Wide display in a dark frame, one block proud of the wall. */
    private static void framed(View v, int x0, int z0, int x1, int z1, int y, int h, String facing) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int i = 0; i < h; i++) { boolean end = (x == x0 && z == z0 || x == x1 && z == z1); v.put(x, y + i, z, end || i == h - 1 ? "titanium_panel" : "screen_" + v.k); }
    }
    /** Light tube along the low edge of the sealed duct beside this run of cells. */
    private static void trim(View v, int x, int z0, int z1, String side) { for (int z = z0; z <= z1; z++) if (v.free(x, Deck.GRATE, z)) v.set(x, Deck.GRATE, z, "neon_" + v.k + "[facing=" + side + ",half=bottom]"); }
    private static int hash(int x, int z) { int h = x * 374761393 + z * 668265263; h = (h ^ h >>> 13) * 1274126177; return (h ^ h >>> 16) & 0x7FFFFFFF; }
    /** Clears the default beams so a room can hang its own. */
    private static void noBeams(View v, int y) { v.cells((x, z) -> { Spec s = v.get(x, y, z); if (Math.floorMod(x, 8) == 0 && Frame.rim(x, z) > 2 && s != null) v.set(x, y, z, null); return null; }); }

    // ---------------------------------------------------------------- Command
    private static void command(View v) {
        // helm well: one step down under the forward windows
        sink(v, -4, -56, 3, -51, 1, "floor2_command", "panel_command");
        for (int z = -54; z <= -51; z++) { v.put(-4, F - 1, z, "titanium_stairs[facing=west]"); v.put(3, F - 1, z, "titanium_stairs[facing=east]"); }
        v.fill(-1, F - 1, -53, 0, F - 1, -52, "titanium_panel"); v.machine(-1, F + 1, -53, "helm");
        for (int x = -4; x <= 3; x++) { v.put(x, F - 1, -56, x == -4 || x == 3 ? "greeble" : "console_command[facing=south]"); if (x == -3 || x == 2) v.prop(x, F - .3, -56); }
        v.put(-2, F - 1, -55, "chair[facing=north]"); v.put(1, F - 1, -55, "chair[facing=north]");
        for (int x = -1; x <= 0; x++) v.set(x, F - 2, -55, "inlay_command");

        // bulkhead of star screens with full-height columns, the back of the dais
        for (int x = -5; x <= 4; x++) for (int y = 0; y < 4; y++) {
            boolean end = x == -5 || x == 4; v.put(x, F + y, -43, y == 0 ? "titanium" : end ? "strip_command" : y == 3 ? "panel_command" : x == -1 || x == 0 || (x + y) % 3 != 0 ? "screen_command" : "greeble");
        }
        for (int x : new int[]{-6, 5}) v.column(x, -43, "titanium_rib");
        // dais, two tiers, twin thrones
        v.fill(-3, F, -47, 2, F, -44, "titanium_panel"); v.row(-3, -48, 2, -48, "titanium_stairs[facing=south]");
        v.row(-4, -47, -4, -44, "titanium_stairs[facing=east]"); v.row(3, -47, 3, -44, "titanium_stairs[facing=west]"); v.put(-4, -48, "titanium_stairs[facing=south]"); v.put(3, -48, "titanium_stairs[facing=south]");
        for (int x = -3; x <= 2; x++) v.set(x, F, -47, x == -1 || x == 0 ? "inlay_command" : "titanium_panel");
        for (int x = -2; x <= 1; x++) { v.put(x, F + 1, -46, "titanium_stairs[facing=south]"); v.put(x, F + 1, -45, "titanium_panel"); v.put(x, F + 1, -44, "titanium_panel"); }
        for (int x = -1; x <= 0; x++) { v.put(x, F + 2, -45, "throne[facing=north]"); v.put(x, F + 3, -45, "throne_top[facing=north]"); }
        v.put(-3, F + 1, -46, "console_command[facing=north]"); v.prop(-3, F + 1.72, -46); v.put(2, F + 1, -46, "console_command[facing=north]"); v.prop(2, F + 1.72, -46);
        v.put(-3, F + 1, -44, "planter_titanium"); v.put(-3, F + 2, -44, "leaves_amber"); top(v, 2, F + 1, -44, "drawers[facing=north]", 1, true);

        // captain's cabin and chart loft, port side aft
        v.walkway(-15, -34, -11, -29, "wood_dark"); v.walkway(-10, -34, -6, -31, "wood_dark"); v.flight(-10, -30, "east", 2, "wood", "wood_dark");
        for (int x = -15; x <= -5; x++) v.set(x, UP - 1, -34, x == -15 ? "titanium" : "titanium_rib[axis=x]"); for (int z = -34; z <= -31; z++) v.set(-5, UP - 1, z, "titanium_rib[axis=z]");
        for (int x = -15; x <= -5; x++) {
            if (x == -13 || x == -12) continue; boolean post = x == -15 || x == -14 || x == -11 || x == -5 || x == -8;
            for (int y = 0; y < 5; y++) v.put(x, F + y, -34, post ? (y == 0 ? "titanium" : y < 4 && x != -14 && x != -15 ? "strip_command" : "titanium_rib") : y == 0 ? "panel_command" : y == 4 ? "wood_dark" : "glass_frost");
        }
        for (int y = 3; y < 5; y++) for (int x = -13; x <= -12; x++) v.put(x, F + y, -34, y == 3 ? "titanium_stairs[facing=" + (x == -13 ? "west" : "east") + ",half=top]" : "panel_command");
        for (int y = 0; y < 5; y++) v.put(-5, F + y, -31, y == 0 ? "titanium" : "wall_command"); for (int z = -33; z <= -32; z++) for (int y = 3; y < 5; y++) v.put(-5, F + y, z, y == 3 ? "titanium_slab[type=top]" : "panel_command");
        v.row(-15, -29, -14, -29, "sofa_command[facing=north]"); v.put(-13, -29, "sofa_command_arm[facing=north]"); v.rug(-14, -32, -10, -31); v.rug(-14, -30, -12, -30); v.pendant(-11, F + 3, -32);
        for (int z = -33; z <= -31; z++) { v.put(-15, F, z, "bookcase[facing=east]"); v.put(-15, F + 1, z, z == -32 ? "monitor_command[facing=east]" : "bookcase[facing=east]"); }
        v.prop(-15, F + 2, -33); v.weapon(-15, F + 2, -31);
        top(v, -9, F, -32, "table_wood", 1, false); top(v, -8, F, -32, "table_wood", 1, false); v.put(-9, F, -33, "chair[facing=south]"); v.put(-8, F + 1, -32, "lantern");
        v.put(-11, F, -30, "locker_low[facing=north]"); v.weapon(-11, F + 1, -30); v.put(-11, F, -29, "planter_wood"); v.put(-11, F + 1, -29, "leaves_deep"); v.put(-12, F, -29, "drawers[facing=north]"); v.prop(-12, F + 1, -29);
        // loft: charts, telescope, reading chair
        for (int z = -33; z <= -30; z++) { v.put(-15, UP, z, "bookcase[facing=east]"); if (z != -32) v.put(-15, UP + 1, z, "bookcase[facing=east]"); } v.prop(-15, UP + 1, -32); v.put(-15, UP, -29, "planter_wood"); v.put(-15, UP + 1, -29, "leaves_amber");
        top(v, -14, UP, -29, "drawers[facing=north]", 1, true); v.put(-13, UP, -29, "bookcase[facing=north]"); v.put(-12, UP, -29, "bookcase[facing=north]"); v.prop(-13, UP + 1, -29);
        top(v, -9, UP, -32, "table_wood", 1, false); top(v, -8, UP, -32, "table_wood", 1, false); v.put(-10, UP, -32, "chair[facing=east]"); v.put(-14, UP, -31, "chair[facing=north]");
        v.put(-12, UP, -33, "titanium_slab"); v.put(-12, UP + 1, -33, "rod");
        v.rails("rail_glass");

        // orrery on a stepped square plinth in a star of brass light
        for (int x = -4; x <= 2; x++) for (int z = -41; z <= -35; z++) {
            int a = Math.abs(x + 1), c = Math.abs(z + 38); if (a + c > 4 || a > 3 || c > 3) continue;
            if (a <= 1 && c <= 1) v.put(x, z, a + c == 0 ? "titanium_panel" : a + c == 1 ? "inlay_command" : "titanium_panel"); else if (a + c <= 3 && a < 3 && c < 3) v.put(x, z, "titanium_slab");
        }
        v.put(-1, F + 1, -38, "titanium_slab"); v.machine(-1, F + 4, -38, "orrery");
        for (int[] c : new int[][]{{-2, -39}, {0, -39}, {-2, -37}, {0, -37}}) v.prop(c[0], F + 1, c[1]);

        // ring bench task on the port bow, back to the room; sensor deck one step up on the starboard bow
        v.task("10/rings", -11, -47, "east"); v.area(14, -9, -40);
        for (int x = 8; x <= 13; x++) for (int z = -49; z <= -43; z++) if (Frame.zone(x, z) != null && v.free(x, F, z)) v.put(x, z, x == 8 ? "titanium_stairs[facing=east]" : z == -43 ? "titanium_stairs[facing=north]" : (x + z) % 3 == 0 ? "titanium_panel" : "titanium_tile");
        for (int[] c : new int[][]{{12, -46}, {12, -45}, {11, -47}, {10, -49}, {10, -48}}) v.put(c[0], F + 1, c[1], "console_command[facing=west]"); v.prop(12, F + 1.72, -45); v.prop(10, F + 1.72, -49);
        v.put(13, F + 1, -44, "rack_command[facing=west]"); v.put(13, F + 2, -44, "rack_command[facing=west]"); v.put(11, F + 1, -46, "stool_dark"); v.put(9, F + 1, -48, "stool_dark"); top(v, 9, F + 1, -49, "drawers[facing=south]", 1, true);

        // tactical corner, starboard aft: plot counter, racks, arms lockers
        v.reserve(6, -37, 8, -35);
        v.divider(10, -39, 10, -35);
        v.counter(5, -32, 8, -32, "north", 2); v.put(9, -32, "planter_titanium"); v.put(9, F + 1, -32, "leaves_amber"); v.put(6, F + 1, -32, "monitor_command[facing=north]"); v.put(6, -30, "chair[facing=north]"); v.put(8, -30, "chair[facing=north]");
        for (int z = -32; z <= -30; z++) { v.put(14, z, "rack_command[facing=west]"); v.put(14, F + 1, z, z == -31 ? "screen_command" : "rack_command[facing=west]"); v.put(14, F + 2, z, "titanium_panel"); }
        v.put(12, -29, "locker[facing=north]"); v.put(13, -29, "locker[facing=north]"); v.put(12, F + 1, -29, "locker[facing=north]"); v.put(13, F + 1, -29, "locker[facing=north]"); v.put(14, -29, "titanium_panel"); v.shelf(11, F, -29, "north", true); v.shelf(11, F + 1, -29, "north", false); v.drawers(10, -29, "north", true); v.pot(4, -29, "flower_amber"); framed(v, 5, -29, 9, -29, F + 2, 3, "north");
        // crew bench and coffee corner on the starboard side between door and sensor deck
        v.sofa(14, -41, 14, -38, "west"); framed(v, 14, -42, 14, -38, F + 3, 3, "west"); v.put(12, -40, "table_low"); v.prop(12, F + .5, -40); v.put(12, F, -39, "table_low"); v.put(12, F + 1, -39, "lantern");
        // port side: plotting desks and charts on the hull
        v.counter(-15, -42, -15, -40, "east", 2); v.put(-13, -41, "chair[facing=west]"); v.shelf(-14, F, -43, "south", true); v.pot(-15, -43, "leaves_green"); v.drawers(-13, -45, "east", false);
        framed(v, -15, -42, -15, -39, F + 2, 3, "east"); v.divider(-12, -43, -9, -43); 
        // lookouts either side of the well
        v.put(-7, -53, "bench[facing=west]"); v.put(-7, -52, "bench[facing=west]"); v.pot(-7, -56, "leaves_amber"); v.put(-9, -52, "planter_titanium"); v.put(-9, F + 1, -52, "flower_amber"); v.drawers(-8, -54, "south", true); v.put(-10, -50, "console_command[facing=east]"); v.put(-9, -50, "stool_dark");
        v.pot(6, -56, "leaves_deep"); v.put(7, -54, "counter_command[facing=south]"); v.prop(7, F + 1, -54); v.put(8, -53, "counter_command[facing=west]"); v.put(8, F + 1, -53, "monitor_command[facing=west]"); v.put(8, -52, "counter_command[facing=west]"); v.prop(8, F + 1, -52); v.put(6, -52, "chair[facing=east]");
        // display band over the forward windows, cornice with cove light all round
        for (int x = -4; x <= 3; x++) for (int y = F + 8; y <= F + 10; y++) v.put(x, y, -57, y == F + 9 ? (x == -1 || x == 0 ? "greeble" : "screen_command") : "titanium_panel");
        v.cells((x, z) -> { if (Frame.rim(x, z) == 1 && v.free(x, F + 9, z) && v.wall(x, F + 9, z) != null) { v.set(x, F + 9, z, "titanium_panel"); if (v.free(x, F + 8, z) && v.wall(x, F + 8, z) != null) v.set(x, F + 8, z, "neon_command[facing=" + v.wall(x, F + 8, z) + ",half=top]"); } return null; });

        // floor: fore and aft guide lines, compass rose of eight points
        v.floors((x, z) -> {
            int a = (int) (Math.abs(x + .5)), w = Math.floorMod(z - a, 8);
            if (a == 0 && (z > -35 || z == -42)) return "inlay_command";
            if (z > -43 && a < 9) return w < 2 ? "floor2_command" : a == 8 && w == 4 ? "inlay_command" : null;
            if (z <= -49 && z >= -50) return x % 3 == 0 ? "inlay_command" : "floor2_command";
            return null;
        });
        // planetarium ceiling: dark sky, stars, steel frames that close towards the nose
        noBeams(v, F + 12);
        v.ceiling(F + 13, (x, z) -> { int h = hash(x, z) % 100; return h < 5 ? "lamp_warm" : h < 12 ? "inlay_command" : "hull_dark"; });
        for (int z : new int[]{-54, -49, -43, -33}) for (int x = -15; x < 15; x++) {
            if (Frame.zone(x, z) == null) continue; int e = 0; while (Frame.zone(x - e, z) != null && Frame.zone(x + e, z) != null) e++;
            for (int y = F + 12; y >= F + 12 - Math.max(0, 3 - e); y--) { Spec s = v.get(x, y, z); if (s == null || y == F + 12) v.set(x, y, z, e % 5 == 4 ? "strip_command[axis=x]" : "titanium_rib[axis=x]"); }
        }
        for (int z = -56; z <= -30; z++) for (int x = -1; x <= 0; x++) v.set(x, F + 12, z, "titanium_rib[axis=z]");
        trim(v, 4, -38, -29, "west"); trim(v, 10, -38, -29, "east");
        for (int[] c : new int[][]{{-15, -39}, {14, -37}}) v.banner(c[0], F + 7, c[1]);
    }

    // ---------------------------------------------------------------- Communications
    private static final int PX = 29, PZ = -36;
    private static void comms(View v) {
        // calibration pad and the thick wall behind it; the geometry between pad, monitor and reader is fixed
        for (int x = 0; x < 3; x++) for (int z = 0; z < 3; z++) {
            String s = x == 1 && z == 1 ? "pad_centre" : x == 1 ? "pad_arrow[facing=" + (z == 0 ? "north" : "south") + "]" : z == 1 ? "pad_arrow[facing=" + (x == 0 ? "west" : "east") + "]" : "pad_corner[facing=" + (z == 0 ? (x == 0 ? "north" : "east") : x == 0 ? "west" : "south") + "]";
            v.put(PX - 1 + x, PZ - 1 + z, s);
        }
        v.reserve2(PX - 2, PZ - 2, PX + 2, PZ + 2);
        for (int x = PX - 2; x <= PX + 2; x++) for (int z = PZ - 2; z <= PZ + 2; z++) if (Math.abs(x - PX) == 2 || Math.abs(z - PZ) == 2) v.floor(x, z, (x + z) % 2 == 0 ? "inlay_comms" : "floor2_comms");
        v.d.tasks.add(v.mark("task/16/pad", PX, F + 1, PZ, "south"));
        for (int x = PX - 4; x <= PX + 4; x++) for (int z = PZ - 6; z <= PZ - 4; z++) {
            boolean edge = x == PX - 4 || x == PX + 4, south = z == PZ - 4, north = z == PZ - 6; int a = Math.abs(x - PX);
            for (int y = 0; y < 11 && v.free(x, F + y, z); y++)
                v.put(x, F + y, z, y == 0 ? "titanium" : y == 7 || y == 10 ? "titanium_rib[axis=x]" : y > 7 ? (a % 2 == 0 ? "panel_comms" : "wall_comms") : edge ? (y < 5 ? "strip_comms" : "panel_comms") : y == 6 ? "panel_comms"
                        : north && y >= 2 && y <= 5 && a < 3 ? "titanium" : south && a == 3 ? "strip_comms" : south && a == 2 && y > 1 && y < 6 ? "screen_comms" : south && a == 0 && y > 1 && y < 6 ? "greeble" : "panel_comms");
        }
        for (int x = PX - 3; x <= PX + 3; x++) { v.put(x, F + 6, PZ - 7, "neon_comms[facing=north,half=bottom]"); v.put(x, F + 7, PZ - 3, "neon_comms[facing=south,half=bottom]"); }
        v.reserve(PX - 2, PZ - 11, PX + 2, PZ - 7);
        v.d.tasks.add(v.mark("task/16/monitor", PX, F, PZ - 7.5, "north")); v.d.tasks.add(v.mark("task/16/reader", PX, F, PZ - 10.5, "north"));
        for (int x = PX - 1; x <= PX + 1; x++) for (int z = PZ - 11; z <= PZ - 10; z++) v.floor(x, z, "floor2_comms");

        // mast hall: transmitter mast on an island, cut corners
        for (int x = 42; x <= 46; x++) for (int z = -49; z <= -45; z++) {
            boolean ex = x == 42 || x == 46, ez = z == -49 || z == -45; if (ex && ez) continue;
            v.put(x, z, ez && z == -45 ? "titanium_stairs[facing=north]" : ex && x == 42 ? "titanium_stairs[facing=east]" : (x + z) % 2 == 0 ? "greeble" : "titanium_panel");
        }
        v.fill(43, F + 1, -48, 45, F + 1, -48, "titanium_panel"); v.set(44, F, -47, "inlay_comms"); v.machine(44, F + 6, -47, "mast");
        v.put(43, F + 2, -48, "lantern"); top(v, 45, F + 2, -48, "alu_slab", .5, false); v.put(46, F + 1, -47, "rack_comms[facing=east]"); v.put(44, F + 2, -48, "monitor_comms[facing=south]");

        // switch loft with two stairs and a catwalk between them
        v.walkway(39, -36, 44, -31, "titanium_tile"); v.walkway(39, -42, 40, -37, "catwalk"); v.flight(43, -37, "north", 2, "titanium", "panel_comms"); v.flight(39, -43, "north", 2, "titanium", "panel_comms");
        for (int x = 39; x <= 44; x++) v.set(x, UP - 1, -36, "titanium_rib[axis=x]"); for (int z = -36; z <= -31; z++) { v.set(39, UP - 1, z, "titanium_rib[axis=z]"); v.set(44, UP - 1, z, "titanium_rib[axis=z]"); }
        for (int x = 41; x <= 44; x++) { v.put(x, UP, -31, "rack_comms[facing=north]"); v.put(x, UP + 1, -31, x == 42 ? "screen_comms" : "rack_comms[facing=north]"); } v.put(40, UP, -31, "locker_low[facing=north]"); v.weapon(40, UP + 1, -31); v.put(39, UP, -31, "planter_titanium"); v.put(39, UP + 1, -31, "leaves_magenta");
        top(v, 41, UP, -34, "console_comms[facing=south]", .72, false); v.put(42, UP, -34, "console_comms[facing=south]"); v.put(41, UP, -33, "stool_dark"); 
        top(v, 44, UP, -34, "drawers[facing=west]", 1, false);
        v.rails("rail_glass");
        // receiver cellar under it
        v.task("08/receiver", 41, -33, "north");
        for (int x = 40; x <= 43; x++) { v.put(x, F, -31, x == 40 ? "drawers[facing=north]" : "rack_comms[facing=north]"); if (x > 40) v.put(x, F + 1, -31, x == 42 ? "screen_comms" : "rack_comms[facing=north]"); } v.weapon(40, F + 1, -31);
        for (int z = -34; z <= -31; z++) { for (int y = 0; y < 5; y++) { v.put(44, F + y, z, y == 0 ? "titanium" : z == -34 ? "strip_comms" : y == 4 ? "panel_comms" : y < 3 ? "rack_comms[facing=west]" : "wall_comms"); v.put(39, F + y, z, y == 0 ? "titanium" : z == -34 ? "strip_comms" : y < 3 ? "rack_comms[facing=west]" : "panel_comms"); } }
        for (int x = 40; x <= 43; x++) v.set(x, UP - 2, -33, "pipe_alu"); v.set(41, UP - 2, -31, "lightline"); 
        // under the catwalk: cable trunks and spares
        v.put(40, F, -40, "crate"); v.put(40, F + 1, -40, "crate"); top(v, 40, F, -39, "crate", 1, false); v.put(39, F, -40, "barrel");
        for (int z = -42; z <= -37; z++) v.set(39, UP - 2, z, "pipe_alu");

        v.task("08/dials", 47, -42, "west"); v.task("08/screen", 36, -52, "south"); v.area(14, 22, -39);
        for (int z : new int[]{-44, -39}) { v.put(49, F, z, "rack_comms[facing=west]"); v.put(49, F + 1, z, "titanium_panel"); } v.put(49, F, -40, "counter_comms[facing=west]"); v.prop(49, F + 1, -40); v.put(49, F, -38, "counter_comms[facing=west]"); v.prop(49, F + 1, -38); v.divider(45, -38, 46, -38); v.shelf(49, F, -37, "west", true); v.shelf(49, F + 1, -37, "west", false); v.pot(49, -36, "leaves_magenta"); v.pot(49, -33, "flower_violet");
        v.put(48, -45, "stool_dark"); v.sofa(47, -48, 47, -48, "west");

        // reading bay: wave wall to the east, dish at the windows
        v.divider(34, -47, 34, -43); v.machine(34, F + 5, -45, "wave", "west");
        for (int y = F + 7; y < F + 11; y++) { if (v.free(34, y, -47)) v.set(34, y, -47, "rod"); if (v.free(34, y, -43)) v.set(34, y, -43, "rod"); }
        v.fill(29, F, -52, 33, F, -50, "titanium_panel"); v.row(31, -49, 33, -49, "titanium_stairs[facing=north]"); v.put(31, F + 1, -51, "greeble"); v.machine(31, F + 4, -51, "dish");
        v.put(29, F + 1, -50, "lantern"); v.put(33, F + 1, -52, "lantern"); top(v, 33, F + 1, -50, "titanium_slab", .5, false);
        v.put(29, F, -53, "greeble"); v.row(30, -53, 33, -53, "titanium_panel");
        for (int x = 38; x <= 42; x++) { v.put(x, -53, x % 2 == 0 ? "rack_comms[facing=south]" : "drawers[facing=south]"); if (x == 39) v.weapon(x, F + 1, -53); else if (x == 41) v.prop(x, F + 1, -53); }
        v.put(43, -53, "planter_titanium"); v.put(43, F + 1, -53, "leaves_green");

        // call deck by the west door: operator desks, sofa, plants
        v.counter(19, -41, 19, -38, "east", 1); v.put(19, F + 1, -40, "monitor_comms[facing=east]"); v.put(20, -40, "chair[facing=west]"); v.put(19, -42, "drawers[facing=east]"); v.weapon(19, F + 1, -42);
        v.pot(20, -44, "leaves_green"); v.pot(22, -46, "leaves_magenta"); v.put(21, -45, "rack_comms[facing=east]"); v.put(21, F + 1, -45, "rack_comms[facing=east]"); v.shelf(24, F, -48, "east", false); v.put(26, -50, "crate"); v.prop(26, F + 1, -50);
        v.shelf(19, F, -31, "north", true); v.shelf(19, F + 1, -31, "north", false); v.pot(20, -31, "leaves_magenta"); v.sofa(21, -31, 22, -31, "north");
        v.pot(24, -36, "leaves_violet"); v.put(24, -35, "titanium_panel"); v.put(24, F + 1, -35, "screen_comms"); v.put(24, F + 2, -35, "titanium_slab");
        // despatch desk between the reading bay and the mast hall
        for (int x = 35; x <= 36; x++) { v.put(x, -42, "rack_comms[facing=north]"); v.put(x, F + 1, -42, "rack_comms[facing=north]"); v.put(x, F + 2, -42, x == 35 ? "lantern" : "planter_titanium"); v.put(x, -41, "counter_comms[facing=south]"); } v.put(36, F + 3, -42, "leaves_magenta"); v.put(35, F + 1, -41, "monitor_comms[facing=south]"); v.weapon(36, F + 1, -41); v.put(35, -40, "stool_dark");
        // listening bench under the duct, facing the pad
        v.sofa(31, -31, 34, -31, "north"); v.put(33, -33, "table_low"); v.prop(33, F + .5, -33); v.drawers(30, -31, "north", false); v.divider(33, -37, 33, -35);
        // call booths: a line home, two at a time
        for (int x = 35; x <= 37; x += 2) for (int z = -32; z <= -31; z++) { v.put(x, F, z, "titanium_panel"); for (int y = 1; y < 3; y++) v.put(x, F + y, z, z == -32 ? "partition" : "strip_comms"); v.put(x, F + 3, z, "titanium_panel"); }
        for (int x = 36; x <= 38; x += 2) { v.put(x, F, -31, "counter_comms[facing=north]"); v.put(x, F + 1, -31, "monitor_comms[facing=north]"); v.put(x, F, -32, "stool_dark"); v.put(x, F + 2, -31, "panel_comms"); v.put(x, F + 3, -31, "titanium_panel"); v.put(x, F + 3, -32, "lamp_cool"); }
        framed(v, 30, -31, 34, -31, F + 3, 3, "north"); framed(v, 19, -41, 19, -38, F + 3, 3, "east");
        v.reserve(35, -39, 37, -37);

        noBeams(v, F + 10);
        int[][] trace = {{44, -47, 44, -40}, {44, -40, 40, -40}, {44, -47, 31, -47}, {31, -47, 31, -51}, {46, -47, 46, -34}, {46, -34, 48, -34}, {42, -47, 42, -44}, {42, -44, 24, -44}, {24, -44, 24, -34}, {24, -34, 21, -34}, {44, -49, 37, -49}, {37, -49, 37, -51}, {26, -36, 32, -36}, {24, -36, 26, -36}};
        java.util.Set<Long> lit = new java.util.HashSet<>(); for (int[] t : trace) for (int x = Math.min(t[0], t[2]); x <= Math.max(t[0], t[2]); x++) for (int z = Math.min(t[1], t[3]); z <= Math.max(t[1], t[3]); z++) lit.add(Deck.key(x, 0, z));
        v.ceiling(F + 11, (x, z) -> lit.contains(Deck.key(x, 0, z)) ? "inlay_comms" : Math.abs(x - 44) < 2 && Math.abs(z + 47) < 2 ? "lamp_cool" : hash(x / 2, z / 2) % 9 == 0 ? "titanium_tile" : "wall_comms");
        v.floors((x, z) -> lit.contains(Deck.key(x, 0, z)) ? (hash(x, z) % 4 == 0 ? "inlay_comms" : "floor2_comms") : null);
        trim(v, 33, -40, -31, "west"); trim(v, 39, -40, -31, "east");
        v.banner(19, F + 7, -42); v.banner(49, F + 7, -31);
    }

    // ---------------------------------------------------------------- Lounge
    private static void lounge(View v) {
        // conversation pit, two steps down
        sink(v, -48, -45, -42, -38, 2, "floor2_lounge", "panel_lounge");
        for (int x = -46; x <= -45; x++) { v.put(x, F - 1, -38, "wall_lounge_stairs[facing=south]"); v.put(x, F - 2, -38, "wall_lounge"); v.put(x, F - 2, -39, "wall_lounge_stairs[facing=south]"); }
        for (int z = -42; z <= -41; z++) { v.put(-42, F - 1, z, "wall_lounge_stairs[facing=east]"); v.put(-42, F - 2, z, "wall_lounge"); v.put(-43, F - 2, z, "wall_lounge_stairs[facing=east]"); }
        for (int z = -44; z <= -38; z++) v.put(-48, F - 2, z, "sofa_lounge" + (z == -38 ? "_arm" : "") + "[facing=east]"); for (int x = -47; x <= -42; x++) v.put(x, F - 2, -45, "sofa_lounge" + (x == -42 ? "_arm" : "") + "[facing=south]"); v.put(-48, F - 2, -45, "sofa_lounge_corner[facing=south]");
        v.put(-42, F - 2, -44, "planter_titanium"); v.put(-42, F - 1, -44, "leaves_violet"); v.put(-42, F - 2, -39, "drawers[facing=west]"); v.prop(-42, F - 1, -39); v.put(-42, F - 2, -38, "planter_titanium"); v.put(-42, F - 1, -38, "leaves_magenta");
        for (int z = -45; z <= -38; z++) v.set(-48, F - 1, z, "neon_lounge[facing=east,half=top]"); for (int x = -47; x <= -43; x++) v.set(x, F - 1, -45, "neon_lounge[facing=south,half=top]");
        for (int x = -46; x <= -45; x++) for (int z = -43; z <= -42; z++) v.put(x, F - 2, z, "table_low"); v.put(-46, F - 1, -43, "lantern"); v.prop(-45, F - 1.5, -42); v.prop(-46, F - 1.5, -42); v.prop(-45, F - 1.5, -43);

        // aquarium, free standing, glass on both long sides
        for (int x = -39; x <= -37; x++) for (int z = -49; z <= -41; z++) for (int y = 0; y < 6; y++) {
            boolean end = z == -49 || z == -41, mid = x == -38; String s = y == 0 ? "titanium_panel" : y == 5 ? (mid ? "titanium_panel" : "strip_lounge[axis=z]") : end ? (mid ? "panel_lounge" : "titanium") : !mid ? "glass_clear" : y == 1 ? (z % 3 == 0 ? "leaves_magenta" : z % 3 == -1 ? "moss" : "water_block") : "water_block";
            v.put(x, F + y, z, s);
        }
        v.machine(-36, F + 5, -45, "aquarium", "east");
        for (int z = -48; z <= -42; z += 3) for (int y = F + 6; y < F + 10; y++) if (v.free(-38, y, z)) v.set(-38, y, z, "pipe_alu");
        v.task("15/filter", -41, -48, "west"); v.task("15/feeder", -36, -48, "east"); v.task("15/temperature", -36, -45, "east"); v.task("15/card", -24, -32, "north"); v.area(14, -32, -36);

        // jelly column
        for (int x = -40; x <= -36; x++) for (int z = -37; z <= -33; z++) {
            int a = Math.abs(x + 38), b = Math.abs(z + 35); if (a == 2 && b == 2) continue; boolean wall = a == 2 || b == 2, post = a + b == 3;
            v.put(x, z, wall ? "panel_lounge" : "titanium_panel"); if (!wall) v.set(x, F, z, a + b == 0 ? "lamp_cool" : "inlay_lounge");
            for (int y = 1; y < 7 && wall; y++) v.put(x, F + y, z, post && y == 6 ? "titanium" : "glass_clear");
            v.put(x, F + 7, z, wall ? "titanium_rib" : "titanium_panel"); for (int y = 8; y < 10; y++) if (!wall && v.free(x, F + y, z)) v.put(x, F + y, z, y == 8 && a + b == 2 ? "strip_lounge" : "titanium_panel");
        }
        v.machine(-38, F + 4, -35, "jelly");

        // dance floor, stage with the booth, disco
        for (int x = -31; x <= -25; x++) for (int z = -46; z <= -41; z++) if (Frame.zone(x, z) != null) v.floor(x, z, "dance_floor");
        v.machine(-28, F + 6, -44, "disco");
        for (int x = -30; x <= -25; x++) for (int z = -51; z <= -48; z++) if (Frame.zone(x, z) != null) v.put(x, z, z == -48 ? "wall_lounge_stairs[facing=north]" : "panel_lounge");
        for (int x = -29; x <= -28; x++) v.put(x, F + 1, -49, "console_lounge[facing=north]"); v.weapon(-28, F + 1.72, -49); v.put(-30, F + 1, -49, "titanium_panel"); v.put(-30, F + 2, -49, "lamp_cool"); v.put(-27, F + 1, -49, "titanium_panel"); v.put(-27, F + 2, -49, "lamp_cool"); v.shelf(-28, F + 1, -51, "south", false); v.put(-30, F + 1, -51, "rack_lounge[facing=south]"); v.put(-29, F + 1, -51, "rack_lounge[facing=south]"); v.put(-28, F, -52, "panel_lounge"); v.put(-29, F, -52, "panel_lounge"); v.put(-30, F, -52, "panel_lounge");
        v.put(-31, F, -48, "greeble"); v.put(-31, F + 1, -48, "greeble"); v.put(-31, F + 2, -48, "strip_lounge"); v.put(-26, F + 1, -49, "greeble"); v.put(-26, F + 2, -49, "greeble");
        for (int x = -30; x <= -27; x += 3) for (int y = F + 3; y < F + 6; y++) v.put(x, y, -49, "rod"); for (int x = -31; x <= -26; x++) v.put(x, F + 6, -49, x % 3 == 0 ? "titanium_panel" : "strip_lounge[axis=x]");
        // grand piano by the forward windows, lid up
        for (int x = -34; x <= -32; x++) { v.put(x, F, -52, "titanium"); v.put(x, F, -51, "titanium"); v.put(x, F, -50, "ivory_slab[type=top]"); v.put(x, F + 1, -52, "titanium_stairs[facing=north]"); if (x > -34) v.put(x, F + 1, -51, "titanium_slab"); } v.prop(-34, F + 1, -51); v.put(-33, -49, "stool_dark");
        // sofas at the edge of the floor
        v.divider(-26, -39, -22, -39); v.sofa(-22, -42, -22, -41, "west"); v.put(-20, -40, "planter_titanium"); v.put(-20, F + 1, -40, "leaves_violet"); v.put(-20, -42, "drawers[facing=west]"); v.weapon(-20, F + 1, -42); v.put(-20, -41, "drawers[facing=west]"); v.prop(-20, F + 1, -41);
        v.reserve(-35, -41, -33, -39);
        // listening bar: bottles on its lit back, books towards the hall
        for (int z = -37; z <= -34; z++) {
            v.put(-25, z, z == -34 ? "titanium_panel" : "counter_lounge[facing=east]"); v.put(-28, z, "panel_lounge"); for (int y = 1; y < 3; y++) v.put(-28, F + y, z, z == -37 || z == -34 ? "strip_lounge" : (y + z) % 3 == 0 && y == 2 ? "screen_lounge" : "bottle_shelf[facing=east]"); v.put(-28, F + 3, z, "wood_dark");
            v.put(-27, F + 3, z, "wood_slab[type=top]"); v.put(-26, F + 3, z, "wood_slab[type=top]"); v.put(-25, F + 3, z, "wood_slab[type=top]"); if (z > -37 && z < -34) v.put(-24, z, "stool_dark");
        }
        v.prop(-25, F + 1, -37); v.prop(-25, F + 1, -35); v.weapon(-25, F + 1, -36); v.put(-25, F + 1, -34, "lantern"); for (int z = -37; z <= -34; z += 3) for (int y = F + 4; y < F + 9; y++) if (v.free(-26, y, z)) v.set(-26, y, z, "rod");
        for (int z = -36; z <= -35; z++) for (int y = 0; y < 3; y++) v.put(-29, F + y, z, y < 2 ? "bookcase[facing=west]" : "planter_wood"); v.put(-29, F + 3, -36, "leaves_violet"); v.put(-29, F + 3, -35, "leaves_deep");
        // library
        for (int x = -43; x <= -41; x++) for (int y = 0; y < 3; y++) v.put(x, F + y, -31, x == -42 && y == 1 ? "monitor_lounge[facing=north]" : "bookcase[facing=north]"); v.prop(-41, F + 3, -31);
        for (int z = -34; z <= -31; z++) for (int y = 0; y < 4; y++) v.put(-44, F + y, z, y == 3 ? "wood_dark" : z == -34 ? "titanium_rib" : "bookcase[facing=east]");
        v.table(-42, -34, "table_wood"); v.table(-42, -33, "table_wood"); v.put(-43, -33, "chair[facing=east]"); v.put(-41, -34, "chair[facing=west]"); v.pendant(-42, F + 5, -34); v.shelf(-39, F, -31, "north", true); v.shelf(-39, F + 1, -31, "north", false); v.put(-38, -31, "drawers[facing=north]"); v.prop(-38, F + 1, -31); v.pot(-37, -31, "leaves_magenta");
        // windows on the port bow
        v.sofa(-50, -42, -50, -40, "east"); v.pot(-50, -44, "leaves_violet"); v.shelf(-50, F, -38, "east", true); v.shelf(-50, F + 1, -38, "east", false); v.put(-50, -37, "rack_lounge[facing=east]"); v.put(-50, F + 1, -37, "rack_lounge[facing=east]"); v.pot(-50, -36, "leaves_magenta"); v.pot(-45, -50, "leaves_violet"); v.put(-43, -51, "sofa_lounge_arm[facing=south]"); v.put(-42, -51, "table_low"); v.prop(-42, F + .5, -51); v.put(-41, -51, "sofa_lounge_arm[facing=south]");
        // starboard aft corner
        for (int z = -33; z <= -31; z++) { v.put(-20, z, z == -32 ? "drawers[facing=west]" : "locker_low[facing=west]"); } v.weapon(-20, F + 1, -33); v.prop(-20, F + 1, -32); v.prop(-20, F + 1, -31); v.pot(-26, -31, "leaves_magenta"); v.put(-21, -31, "rack_lounge[facing=north]"); v.weapon(-21, F + 1, -31);

        // drifting light bands overhead
        noBeams(v, F + 9);
        v.ceiling(F + 10, (x, z) -> { double w = z + 3.2 * Math.sin(x * .21) + 1.4 * Math.sin(x * .53 + 1), m = ((w % 7) + 7) % 7; return m < 1 ? "inlay_lounge" : m < 2 ? "panel_lounge" : m > 5.4 && Math.floorMod(x, 7) < 2 ? "lamp_cool" : m > 5 ? "titanium_tile" : "wall_lounge"; });
        v.floors((x, z) -> { double w = z + 3.2 * Math.sin(x * .21) + 1.4 * Math.sin(x * .53 + 1), m = ((w % 7) + 7) % 7; return m < 1.5 ? "floor2_lounge" : x == -32 && z >= -47 && z <= -40 || x == -24 && z >= -46 && z <= -40 || z == -40 && x >= -32 && x <= -24 || z == -47 && x >= -32 && x <= -24 ? "inlay_lounge" : null; });
        trim(v, -37, -34, -31, "west"); trim(v, -31, -42, -31, "east");
        v.banner(-20, F + 7, -33);
    }
}
