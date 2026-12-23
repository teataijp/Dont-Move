package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeWest.air;
import static com.dontmove.station.deck.PrimeWest.lamp;

/**
 * Waste, the reclamation foundry. Scrap comes in high under the roof, falls through the great grinder, is lifted by the claw onto the
 * line along the south wall and ends in the blast furnace, whose metal runs through the floor to the casting beds. Sludge is
 * cleared in tall columns on the east side. A gallery runs behind the grinder, with a stair at each end.
 */
final class PrimeWestWaste {
    private static final int F = View.F, UP = View.UP, SKY = F + 18;
    private static final String[] JUNK = {"greeble", "crate", "container_rust_b", "hull_dark", "tank_cap", "container_teal_b", "titanium_panel", "alu_panel"};
    private PrimeWestWaste() {}

    static void build(View v) {
        line(v); furnace(v); pit(v); grinder(v);
        v.walkway(-64, 82, -58, 84, "catwalk"); v.walkway(-64, 85, -62, 100, "catwalk"); v.flight(-57, 82, "east", 3, "titanium", "titanium_rib"); v.flight(-61, 98, "east", 3, "titanium", "titanium_rib");
        v.task("09/bin1", -64, 91, "east"); v.task("09/bin2", -64, 94, "east"); v.task("09/bin3", -38, 84, "west"); v.task("09/lever", -42, 105, "west"); v.task("09/intake", -38, 92, "west"); v.area(14, -45, 98);
        columns(v); booth(v); sorting(v); casting(v); stores(v); high(v); v.rails("rail_metal"); PrimeWest.ductTrim(v); floors(v);
    }

    // ------------------------------------------------------------------------------------------------ the line
    private static void line(View v) {
        for (int x = -57; x <= -56; x++) for (int z = 108; z <= 109; z++) if (Frame.zone(x, z) != null) for (int y = 0; y < 5; y++) v.put(x, F + y, z, y == 4 ? "panel_waste" : y == 1 ? "hazard" : y == 2 && z == 108 ? "screen_waste" : "greeble");
        for (int x = -55; x <= -41; x++) for (int z = 109; z <= 110; z++) if (Frame.zone(x, z) != null) v.put(x, z, "conveyor[facing=east]");
        for (int x = -54; x <= -41; x++) if (x < -50 || x > -46) { if (v.free(x, F, 111)) { v.put(x, 111, x % 3 == 0 ? "greeble" : "titanium_panel"); v.put(x, F + 1, 111, "pipe_waste"); } }
        // crusher: a portal the height of three men with its press towering over the line
        for (int x : new int[]{-50, -46}) for (int y = 0; y < 7; y++) for (int z : new int[]{108, 111}) v.put(x, F + y, z, y % 3 == 1 ? "hazard" : "titanium_panel");
        for (int x = -50; x <= -46; x++) for (int z = 108; z <= 111; z++) v.put(x, F + 7, z, z == 108 || z == 111 ? "panel_waste" : "greeble");
        for (int x = -49; x <= -47; x++) for (int y = 5; y < 7; y++) { v.put(x, F + y, 108, "panel_waste"); v.put(x, F + y, 111, "panel_waste"); }
        for (int x = -49; x <= -47; x++) for (int y = 0; y < 5; y++) v.put(x, F + y, 111, y == 2 ? "screen_waste" : "titanium_rib");
        for (int y = 8; y < 18; y++) for (int x : new int[]{-50, -46}) for (int z = 109; z <= 110; z++) if (v.free(x, F + y, z)) v.put(x, F + y, z, y % 4 == 0 ? "hazard" : "titanium_rib");
        for (int y = 8; y < 16; y++) for (int z = 109; z <= 110; z++) { v.put(-48, F + y, z, y < 11 ? "alu_panel" : "greeble"); if (y > 10) { v.put(-49, F + y, z, "titanium_panel"); v.put(-47, F + y, z, "titanium_panel"); } }
        for (int x = -50; x <= -46; x++) for (int y = 11; y < 15; y++) v.put(x, F + y, 108, y == 11 || y == 14 ? "titanium_panel" : x == -50 || x == -46 ? "strip_waste" : "screen_waste");
        v.machine(-48, F + 6, 109, "crusher", "north"); v.hazard("crusher", Hazard.Kind.CRUSHER, new double[]{-49, F + .8, 109, -46, F + 3, 111}, new double[]{0, .1, -.45}, 140, 40, 46, 0, 24);
    }
    /** Furnace mouth at the end of the belt and the stack above it, banded and glowing up to the roof. */
    private static void furnace(View v) {
        for (int x = -40; x <= -37; x++) for (int z = 108; z <= 111; z++) for (int y = 0; y < 5; y++) { boolean in = x < -38 && z > 108 && z < 111 && y < 3; if (in) { if (y == 0) v.put(x, F, z, "hotplate"); } else v.put(x, F + y, z, y == 4 ? "panel_waste" : y == 3 ? "hazard" : x == -39 && y > 0 ? "strip_engineering[axis=x]" : x == -37 && y == 1 ? "strip_engineering[axis=z]" : y == 0 ? "titanium" : "titanium_rib"); }
        v.machine(-39, F + 1, 110, "fire", "south"); v.hazard("incinerator", Hazard.Kind.INCINERATOR, new double[]{-40, F, 109, -38, F + 3, 111}, new double[]{-.5, .2, 0}, 160, 40, 60, 70, 7);
        double cx = -39.4, cz = 109.2;
        for (int y = 5; y < 18; y++) { double r = y < 7 ? 3.3 : y < 11 ? 2.9 : y < 15 ? 2.4 : 1.9; for (int x = -43; x <= -37; x++) for (int z = 106; z <= 111; z++) { double e = Math.hypot(x - cx, z - cz); if (e > r || e < r - 1.5 && y > 5 || !v.free(x, F + y, z)) continue; double a = Math.atan2(z - cz, x - cx); boolean slot = Math.floorMod((int) Math.floor(a * 4), 3) == 0; v.put(x, F + y, z, y == 5 || y == 10 || y == 14 ? "hazard" : y == 6 ? "titanium_panel" : slot && (y == 8 || y == 9 || y == 12) ? "hotplate" : slot && y == 13 ? "strip_engineering" : y % 2 == 0 ? "titanium_tile" : "titanium_rib"); } }
        // downcomer and hot blast main
        for (int y = 6; y < 16; y++) if (v.free(-37, F + y, 105)) v.put(-37, F + y, 105, y % 5 == 0 ? "greeble" : "pipe_reactor"); for (int x = -45; x <= -43; x++) if (v.free(x, F + 9, 110)) v.put(x, F + 9, 110, "pipe_reactor");
    }
    private static void pit(View v) {
        for (int x = -57; x <= -53; x++) for (int z = 102; z <= 106; z++) { v.set(x, F - 1, z, null); v.set(x, F - 2, z, "titanium_tile"); }
        for (int x = -57; x <= -53; x++) for (int z = 102; z <= 106; z++) { double e = Math.hypot(x + 55, z - 103.6); int h = e < 1 ? 3 : e < 1.9 ? 2 : e < 2.6 ? 1 : 0; for (int y = 0; y < h; y++) v.set(x, F - 1 + y, z, JUNK[Math.floorMod(x * 5 + z * 3 + y * 7, 8)]); if (h == 0 && v.rnd.nextInt(3) == 0) v.set(x, F - 1, z, "barrel"); }
        v.weapon(-57, F - 1 + top(v, -57, 104), 104); v.prop(-53, F - 1 + top(v, -53, 104), 104); v.prop(-55, F - 1 + top(v, -55, 105), 105);
        for (int z = 101; z <= 110; z++) if (Frame.zone(-55, z) != null) v.put(-55, F + 11, z, z % 3 == 0 ? "hazard" : "titanium_rib[axis=z]"); for (int z : new int[]{101, 110}) for (int y = 12; y < 18; y++) if (v.free(-55, F + y, z)) v.put(-55, F + y, z, "titanium_rib");
        v.machine(-55, F + 10, 106, "claw", "east");
    }
    private static int top(View v, int x, int z) { int h = 0; while (v.get(x, F - 1 + h, z) != null) h++; return h; }

    // ------------------------------------------------------------------------------------------------ grinder
    private static void grinder(View v) {
        // four legs, two bearing walls, the hopper and the bunker
        for (int x : new int[]{-61, -51}) for (int z : new int[]{89, 96}) for (int y = 0; y < 18; y++) if (v.free(x, F + y, z)) v.put(x, F + y, z, y == 0 ? "titanium" : y == 1 ? "hazard" : y == 3 || y == 4 ? "strip_waste" : y % 5 == 2 ? "titanium_panel" : "titanium_rib");
        for (int x : new int[]{-61, -51}) for (int z = 90; z <= 95; z++) for (int y : new int[]{6, 12}) v.put(x, F + y, z, y == 6 ? "hazard" : "titanium_rib[axis=z]");
        for (int x = -60; x <= -52; x++) for (int y = 8; y <= 12; y++) for (int z : new int[]{88, 97}) { boolean hub = y == 10 && (x == -58 || x == -57 || x == -54 || x == -53); if (Math.abs(y - 10) == 2 || hub || x == -60 || x == -52 || x == -56) v.put(x, F + y, z, hub ? "greeble" : y == 8 ? "hazard" : y == 12 ? "panel_waste" : "titanium_panel"); }
        for (int x : new int[]{-61, -51}) for (int y = 8; y <= 12; y++) for (int z : new int[]{88, 97}) if (y == 8 || y == 12) v.put(x, F + y, z, "titanium_panel");
        for (int y = 13; y < 18; y++) { int o = (y - 13) / 2; for (int x = -60 - o; x <= -52 + o; x++) for (int z = 89 - o; z <= 96 + o; z++) { boolean w = x == -60 - o || x == -52 + o || z == 89 - o || z == 96 + o; if (w && v.free(x, F + y, z)) v.put(x, F + y, z, y == 13 ? "hazard" : Math.floorMod(x + z, 3) == 0 ? "titanium_panel" : "glass_waste"); } }
        v.machine(-56, F + 10, 92, "grinder");
        for (int x = -58; x <= -54; x++) for (int z = 90; z <= 94; z++) { boolean w = x == -58 || x == -54 || z == 90 || z == 94, c = (x == -58 || x == -54) && (z == 90 || z == 94); if (w) { v.put(x, z, "titanium_panel"); v.put(x, F + 1, z, c ? "strip_waste" : "glass_waste"); if (c) v.put(x, F + 2, z, "titanium_slab"); } else { v.set(x, F, z, Math.floorMod(x * 3 + z, 4) == 0 ? "crate" : "greeble"); } }
        // the high belt that feeds it, crossing above the duct from the shuttle side
        for (int x = -51; x <= -37; x++) for (int z = 92; z <= 93; z++) if (v.free(x, F + 15, z)) { v.set(x, F + 14, z, x % 5 == 0 ? "hazard" : "titanium_rib[axis=x]"); v.set(x, F + 15, z, "conveyor[facing=west]"); if (x % 3 == 0) v.set(x, F + 16, z, JUNK[Math.floorMod(x * 3 + z, 8)]); }
        for (int x = -51; x <= -37; x++) for (int z : new int[]{91, 94}) if (v.free(x, F + 15, z)) v.set(x, F + 15, z, "rail_metal"); for (int x : new int[]{-44, -37}) for (int z : new int[]{91, 94}) for (int y = 14; y < 18; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, "titanium_rib");
    }

    // ------------------------------------------------------------------------------------------------ east side
    /** Clearing columns: lit sludge behind glass, banded in steel. */
    private static void columns(View v) {
        for (int[] q : new int[][]{{-38, 88, 16}, {-38, 96, 13}}) {
            for (int x = q[0] - 1; x <= q[0] + 1; x++) for (int z = q[1] - 1; z <= q[1] + 1; z++) for (int y = 0; y < q[2]; y++) { boolean corner = x != q[0] && z != q[1], core = x == q[0] && z == q[1]; if (!v.free(x, F + y, z)) continue; v.put(x, F + y, z, y == 0 || y == q[2] - 1 ? "titanium" : y % 5 == 0 ? "titanium_panel" : corner ? "titanium_rib" : core ? "strip_waste" : "glass_waste"); }
            for (int y = q[2]; y < 18; y++) if (v.free(q[0], F + y, q[1])) v.put(q[0], F + y, q[1], "pipe_waste");
        }
        // twin smaller tanks and pumps between them and the walk
        for (int[] q : new int[][]{{-37, 90, 5}, {-37, 94, 4}}) { v.put(q[0], q[1], "tank_cap"); for (int y = 1; y <= q[2]; y++) v.put(q[0], F + y, q[1], "tank_waste"); v.put(q[0], F + q[2] + 1, q[1], "tank_top"); }
        v.put(-38, 90, "greeble"); v.put(-38, F + 1, 90, "pipe_waste"); v.put(-38, 94, "drawers[facing=west]"); v.prop(-38, F + 1, 94); v.put(-39, 94, "crate"); v.prop(-39, F + 1, 94); v.put(-39, 90, "barrel"); v.weapon(-39, F + 1, 90);
        // intake chute over the job
        for (int z = 91; z <= 94; z++) { v.put(-37, F + 7, z, "hazard"); if (z == 92 || z == 93) for (int y = 5; y < 7; y++) v.put(-37, F + y, z, y == 5 ? "greeble" : "panel_waste"); }
        // glass gutter in the floor with sludge below
        for (int z = 88; z <= 97; z++) { v.set(-41, F - 1, z, "glass_waste"); v.set(-41, F - 2, z, z % 3 == 0 ? "strip_waste[axis=z]" : "inlay_waste"); }
    }
    private static void booth(View v) {
        for (int x = -44; x <= -41; x++) for (int z = 82; z <= 86; z++) { boolean w = x == -44, s = z == 86, door = s && (x == -42 || x == -41); v.put(x, F + 4, z, w || s ? "hazard" : x == -42 && z == 84 ? "lamp_warm" : "titanium_panel"); if (!w && !s || door) continue; for (int y = 0; y < 4; y++) v.put(x, F + y, z, y == 0 ? "panel_waste" : w && s || z == 82 ? "titanium_panel" : y == 3 ? "titanium" : "glass_clear"); }
        v.put(-43, 83, "console_waste[facing=east]"); v.put(-43, 84, "console_waste[facing=east]"); v.put(-43, 82, "rack_waste[facing=south]"); v.put(-43, F + 1, 82, "rack_waste[facing=south]"); v.put(-42, 82, "drawers[facing=south]"); v.weapon(-42, F + 1, 82); v.put(-41, 82, "locker_low[facing=south]"); v.prop(-41, F + 1, 82); v.put(-42, 84, "stool_dark");
        // on its roof: relay box and dish
        v.put(-43, F + 5, 83, "greeble"); v.put(-43, F + 6, 83, "lantern"); v.put(-42, F + 5, 83, "titanium_panel");
        v.put(-37, 82, "locker[facing=south]"); v.put(-37, F + 1, 82, "locker[facing=south]"); v.put(-38, 82, "crate"); v.prop(-38, F + 1, 82); v.put(-37, 86, "barrel"); v.put(-37, 83, "titanium_panel"); v.put(-37, F + 1, 83, "strip_waste"); v.put(-37, F + 2, 83, "titanium_slab");
        for (int y = 0; y < 3; y++) v.put(-40, F + y, 82, y == 1 ? "strip_waste" : "titanium_panel");
    }
    /** Alcoves under the gallery: colour-coded skips, bins, a bench wall. */
    private static void sorting(View v) {
        for (int z : new int[]{86, 90, 93, 97}) { int x = -64; for (int y = 0; y < 5; y++) v.put(x, F + y, z, y == 1 ? "hazard" : y == 3 ? "strip_waste" : "titanium_panel"); if (z == 93 || z == 90) { v.put(-63, z, "titanium_panel"); v.put(-63, F + 1, z, "strip_waste"); v.put(-63, F + 2, z, "titanium_slab"); } }
        for (int z = 87; z <= 89; z++) for (int x = -64; x <= -63; x++) { v.put(x, z, "container_" + (z == 88 ? "teal" : "rust") + "_b"); if ((x + z) % 3 != 0) v.put(x, F + 1, z, JUNK[Math.floorMod(x + z * 3, 8)]); }
        v.prop(-63, F + (v.get(-63, F + 1, 87) == null ? 1 : 2), 87); v.put(-62, 87, "crate"); v.weapon(-62, F + 1, 87);
        v.put(-64, 82, "locker[facing=south]"); v.put(-64, F + 1, 82, "locker[facing=south]"); for (int z = 83; z <= 85; z++) if (v.free(-64, F, z)) { v.shelf(-64, F, z, "east", z == 83); v.shelf(-64, F + 1, z, "east", false); } v.put(-63, 82, "locker[facing=south]"); v.put(-63, F + 1, 82, "locker[facing=south]"); v.put(-62, 82, "locker[facing=south]"); v.put(-62, F + 1, 82, "locker[facing=south]"); v.put(-61, 82, "bench[facing=south]"); v.put(-60, 82, "bench[facing=south]"); v.prop(-60, F + .57, 82); v.put(-59, 82, "drawers[facing=south]"); v.weapon(-59, F + 1, 82); v.put(-58, 82, "barrel");
        v.put(-64, 98, "crate"); v.put(-64, 99, "crate"); v.put(-64, F + 1, 98, "barrel"); v.prop(-64, F + 1, 99); v.put(-63, 97, "counter_waste[facing=east]"); v.prop(-63, F + 1, 97); v.put(-62, 97, "counter_waste[facing=east]"); v.put(-62, F + 1, 97, "monitor_waste[facing=east]");
        // gallery fittings
        v.put(-64, UP, 86, "locker[facing=east]"); v.put(-64, UP + 1, 86, "locker[facing=east]"); v.put(-64, UP, 90, "bench[facing=east]"); v.put(-64, UP, 91, "bench[facing=east]"); v.prop(-64, UP + .57, 90); v.put(-64, UP, 94, "console_waste[facing=east]"); v.put(-64, UP, 95, "drawers[facing=east]"); v.weapon(-64, UP + 1, 95); v.put(-64, UP, 82, "crate"); v.prop(-64, UP + 1, 82); v.put(-64, UP, 100, "crate"); v.prop(-64, UP + 1, 100);
    }
    /** Runner from the furnace and moulds with cooling bars. */
    private static void casting(View v) {
        for (int x = -45; x <= -38; x++) { v.set(x, F - 1, 107, "hotplate"); }
        for (int x = -39; x <= -37; x++) for (int z = 104; z <= 106; z++) { if (!v.free(x, F, z)) continue; if (x == -38 && z != 105) { v.put(x, z, "hotplate"); continue; } v.put(x, z, "titanium_panel"); if (x == -39) v.put(x, F + 1, z, z == 105 ? "strip_engineering[axis=z]" : "titanium_slab"); }
        v.put(-40, 104, "locker_low[facing=north]"); v.prop(-40, F + 1, 104); v.put(-44, 108, "crate"); v.put(-43, 108, "barrel"); v.weapon(-44, F + 1, 108); v.put(-42, 108, "titanium_panel"); v.put(-42, F + 1, 108, "lantern"); v.put(-51, 108, "locker_low[facing=north]"); v.prop(-51, F + 1, 108); v.put(-52, 108, "console_waste[facing=north]"); v.put(-45, 108, "crate"); v.prop(-45, F + 1, 108);
        // bars stacked to cool
        for (int[] q : new int[][]{{-50, 104, 2}, {-49, 104, 3}, {-50, 105, 1}, {-49, 105, 2}}) for (int y = 0; y < q[2]; y++) v.put(q[0], F + y, q[1], y % 2 == 0 ? "alu_panel" : "titanium_rib[axis=x]"); v.prop(-50, F + 1, 105); v.put(-48, 104, "titanium_panel"); v.put(-48, F + 1, 104, "strip_waste"); v.put(-48, F + 2, 104, "titanium_slab"); v.put(-48, 105, "drawers[facing=east]"); v.weapon(-48, F + 1, 105);
    }
    private static void stores(View v) {
        // pressed bales along the slanted window
        String[] c = {"greeble", "container_rust_t", "hull_dark", "container_teal_b", "container_white_b"};
        for (int[] q : new int[][]{{-63, 102, 4}, {-62, 103, 3}, {-61, 104, 4}, {-60, 105, 3}, {-59, 106, 3}, {-62, 102, 2}, {-61, 103, 2}, {-60, 104, 2}, {-59, 105, 1}, {-60, 103, 1}, {-61, 102, 1}, {-63, 103, 5}, {-62, 104, 4}, {-61, 105, 5}, {-60, 106, 4}, {-59, 107, 4}, {-58, 107, 2}, {-58, 108, 3}}) if (Frame.zone(q[0], q[1]) != null) for (int y = 0; y < q[2]; y++) v.put(q[0], F + y, q[1], c[Math.floorMod(q[0] * 3 + q[1] + y * 2, 5)]);
        v.prop(-61, F + 1, 102); v.weapon(-60, F + 1, 103); v.prop(-59, F + 1, 105);
        // buttress screen between the bay and the grinder, breaks the view from the bridge
        for (int z = 90; z <= 91; z++) for (int y = 0; y < 5; y++) v.put(-49, F + y, z, y == 0 || y == 4 ? "titanium" : y == 1 ? "panel_waste" : "screen_waste"); v.put(-49, 92, "bench[facing=east]"); v.put(-49, 89, "crate"); v.prop(-49, F + 1, 89); v.prop(-49, F + .57, 92); v.put(-50, 90, "rack_waste[facing=west]"); v.put(-50, F + 1, 90, "rack_waste[facing=west]"); v.put(-50, 91, "counter_waste[facing=west]"); v.prop(-50, F + 1, 91);
        for (int z = 97; z <= 98; z++) { v.put(-51, z, "barrel"); } v.weapon(-51, F + 1, 97); v.put(-50, 97, "tank_cap"); v.put(-50, F + 1, 97, "tank_waste"); v.put(-50, F + 2, 97, "tank_top");
        v.put(-44, 88, "titanium_panel"); v.put(-44, F + 1, 88, "rack_waste[facing=west]"); v.put(-44, F + 2, 88, "strip_waste[axis=z]"); v.put(-44, 89, "titanium_panel"); v.put(-44, F + 1, 89, "screen_waste"); v.put(-44, F + 2, 89, "strip_waste[axis=z]"); v.put(-43, 88, "crate"); v.put(-43, 89, "drawers[facing=east]"); v.prop(-43, F + 1, 88); v.weapon(-43, F + 1, 89); v.put(-44, F + 3, 88, "titanium_slab"); v.put(-44, F + 3, 89, "titanium_slab");
        v.put(-44, 93, "container_teal_b"); v.put(-44, 94, "container_teal_b"); v.put(-44, F + 1, 93, "alu_panel"); v.prop(-44, F + 1, 94);
        v.put(-37, 98, "crate"); v.put(-38, 98, "barrel"); v.prop(-37, F + 1, 98);
    }
    /** Trusses, service runs, lights and banners. */
    private static void high(View v) {
        v.cells((x, z) -> { if (Math.floorMod(z, 7) == 2 && z != 93) for (int y = 15; y < 18; y++) if (v.free(x, F + y, z) && (y != 16 || Math.floorMod(x, 4) == 0)) v.set(x, F + y, z, y == 16 ? "titanium_panel" : "titanium_rib[axis=x]"); return null; });
        for (int z = 82; z <= 111; z++) { air(v, -44, F + 11, z, z % 6 == 0 ? "greeble" : "pipe_waste"); if (z < 100) air(v, -50, F + 11, z, z % 6 == 3 ? "greeble" : "pipe_alu"); air(v, -37, F + 13, z, z % 6 == 0 ? "greeble" : "pipe_waste"); }
        for (int x = -64; x <= -50; x++) air(v, x, F + 14, 82, x % 6 == 0 ? "greeble" : "pipe_waste");
        for (int[] p : new int[][]{{-59, 86, 13}, {-52, 100, 11}, {-59, 101, 12}, {-45, 105, 12}, {-43, 97, 12}, {-42, 90, 12}, {-52, 107, 13}, {-41, 86, 11}}) lamp(v, p[0], F + p[2], p[1], "lamp_warm");
        for (int[] q : new int[][]{{-55, 82, 12}, {-51, 82, 12}, {-37, 101, 10}}) if (v.free(q[0], F + q[2], q[1]) && v.free(q[0], F + q[2] - 1, q[1]) && v.wall(q[0], F + q[2], q[1]) != null) v.banner(q[0], F + q[2], q[1]);
    }
    private static void floors(View v) {
        v.floors((x, z) -> {
            if (v.d.reserved.contains(Deck.key(x, 0, z)) && String.valueOf(v.get(x, F, z)).equals("outline")) return null;
            if (z == 108 && x > -56 && x < -40 || z == 106 && x > -46 && x < -37 || (x == -52 || x == -58) && z > 101 && z < 108 || (z == 101 || z == 107) && x > -58 && x < -52) return "hazard";
            if (x >= -60 && x <= -52 && z >= 89 && z <= 96) return x == -60 || x == -52 || z == 89 || z == 96 ? "hazard" : "titanium_tile"; double r = Math.hypot(x + 45, z - 98); if (r < 4.6 && x > -50) return r > 3.4 ? "titanium_tile" : r < 1 ? "inlay_waste" : "floor2_waste";
            if (z == 101 && x > -50 && Math.floorMod(x, 3) == 0 || x == -47 && z < 93 && Math.floorMod(z, 3) == 0 || x == -43 && z > 90 && z < 96 && z % 2 == 0) return "inlay_waste";
            return Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0 ? "floor2_waste" : (x * 5 + z * 3) % 17 == 0 ? "titanium_tile" : null;
        });
    }
}
