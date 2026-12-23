package com.dontmove.station.deck;

import com.dontmove.core.Room;

import static com.dontmove.station.deck.PrimeWards.*;

/**
 * Life Support, x 32..61, z 29..65: a cathedral of water. A channel runs down the eastern nave between glowing columns to a whirling
 * column in its basin; the compressor hall lies to port, a waterfall ends the axis of the hall door, an organ of pipes hangs over all.
 */
final class PrimeWardsLife {
    private PrimeWardsLife() {}
    static void build(Deck d) {
        View v = new View(d, Room.LIFE_SUPPORT, "engineering");
        levels(v); nave(v); pumps(v); beams(v);
        v.task("11/charger1", 32, 36, "east"); v.task("11/charger2", 32, 40, "east"); v.task("11/rack", 44, 29, "south"); v.task("11/socket1", 35, 64, "north"); v.task("11/socket2", 60, 40, "south"); v.task("11/socket3", 58, 64, "north");
        v.task("12/reader", 45, 44, "west"); v.task("12/gauge1", 32, 48, "east"); v.area(14, 44, 36);
        narthex(v); aisles(v); cloister(v); gallery(v); surfaces(v);
    }

    private static void levels(View v) {
        v.walkway(32, 35, 34, 42, "catwalk"); v.walkway(35, 40, 51, 42, "catwalk"); v.walkway(50, 43, 51, 46, "catwalk");
        // the crossing of the nave is glass, so the great column stays in view beneath and through it
        for (int x = 52; x <= 61; x++) for (int z = 43; z <= 46; z++) v.set(x, UP - 1, z, x == 55 || x == 56 ? "glass_clear" : z == 43 || z == 46 ? x % 3 == 1 ? "titanium_panel" : "glass_life" : "glass_clear");
        for (int x = 35; x <= 49; x++) if (x < 36 || x > 37) v.set(x, UP - 1, 42, "panel_life"); for (int x = 35; x <= 49; x++) v.set(x, UP - 1, 40, "panel_life"); for (int z = 35; z < 40; z++) v.set(34, UP - 1, z, "panel_life");
        lights(v, "lamp_cool", 33, 37, 33, 41, 39, 41, 43, 41, 47, 41, 51, 44);
        v.flight(36, 43, "south", 2, "alu", "wall_life"); v.flight(60, 47, "south", 2, "alu", "wall_life");
        for (int[] p : new int[][]{{34, 39}, {40, 40}, {46, 40}, {50, 43}}) for (int y = 0; y < 5; y++) v.put(p[0], F + y, p[1], y == 0 ? "titanium" : y == 4 ? "panel_life" : "strip_life");
    }

    /** One slender water column from the floor to the vault. */
    private static void column(View v, int x, int z) {
        for (int y = 0; y < 16; y++) v.put(x, F + y, z, y == 0 || y == 15 ? "titanium" : y == 1 || y == 14 ? "panel_life" : y == 8 ? "titanium_panel" : "tank_life");
        for (int s = -1; s <= 1; s += 2) { soft(v, x, F + 15, z + s, "alu_stairs[facing=" + (s > 0 ? "north" : "south") + ",half=top]"); soft(v, x, F + 8, z + s, "alu_slab"); }
    }

    private static void nave(View v) {
        // channel from the narthex to the basin; the service tunnel looks up through it
        for (int x = 55; x <= 56; x++) for (int z = 33; z <= 52; z++) { v.set(x, F - 1, z, null); v.set(x, F - 2, z, "water_block"); if (z < 44 || z > 48) v.set(x, F - 3, z, z % 4 == 0 ? "inlay_life" : "panel_life"); if (z >= 35 && z <= 37 || z >= 44 && z <= 45) v.set(x, F - 1, z, "catwalk"); }
        pool(v, 55.5, 57, 4.2, "alu_slab", "panel_life", "inlay_life");
        for (int z : new int[]{33, 39, 41, 48, 50}) { column(v, 52, z); column(v, 59, z); }
        // dais and frame of the great whirl
        for (int x = 53; x <= 58; x++) for (int z = 54; z <= 60; z++) { double e = Math.hypot(x - 55.5, z - 57); if (e < 1.6) { for (int y = F - 2; y <= F; y++) v.set(x, y, z, y == F ? "titanium_panel" : "titanium"); } if (e < 2.8) { soft(v, x, F + 15, z, e < 1.6 ? "lamp_cool" : "titanium_panel"); } }
        for (int[] p : new int[][]{{52, 54}, {59, 54}, {52, 60}, {59, 60}}) for (int y = -2; y < 16; y++) v.set(p[0], F + y, p[1], y < 0 ? "titanium" : y == 0 || y == 15 ? "titanium_panel" : y % 5 == 0 ? "panel_life" : y < 12 ? "titanium_rib" : "alu_panel");
        v.machine(55, F + 8, 57, "vortex");
    }

    /** The compressor on its island in a shallow pool, pipes climbing from it to the vault. */
    private static void pumps(View v) {
        for (int x = 39; x <= 44; x++) for (int z = 46; z <= 50; z++) { if (x >= 39 && x <= 43 && z >= 47 && z <= 49) continue; if (x >= 46) continue; v.set(x, F - 1, z, null); v.set(x, F - 2, z, "water_block"); v.set(x, F - 3, z, "panel_life"); }
        for (int x = 39; x <= 43; x++) for (int z = 47; z <= 49; z++) for (int y = 0; y < 3; y++) v.put(x, F + y, z, y == 2 ? Math.abs(x - 41) == 2 ? "titanium" : "panel_life" : z != 48 && Math.abs(x - 41) < 2 ? y == 1 ? "screen_life" : "titanium_panel" : (x + z + y) % 3 == 0 ? "greeble" : "titanium_panel");
        v.machine(41, F + 5, 48, "pistons");
        // riser towers at both ends
        for (int x : new int[]{38, 44}) for (int y = 0; y < 16; y++) { v.put(x, F + y, 48, y == 0 ? "titanium" : y == 5 || y == 10 ? "titanium_panel" : "pipe_life"); }
        for (int z = 43; z <= 56; z++) for (int x : new int[]{37, 45}) soft(v, x, F + 13, z, x == 37 ? "pipe_life" : "pipe_alu"); for (int x = 33; x <= 45; x++) { soft(v, x, F + 11, 46, "pipe_alu"); soft(v, x, F + 12, 51, "pipe_life"); }
        // the cracked line on the south shore
        v.put(44, 51, "greeble"); v.put(44, F + 1, 51, "pipe_life"); v.put(44, F + 2, 51, "pipe_life"); v.hazard("burst", Hazard.Kind.WATER, new double[]{38, F, 51, 44, F + 2.2, 52}, new double[]{-.3, .1, 0}, 160, 24, 40, 0, 1);
    }

    private static void beams(View v) {
        String p = "alu_panel", r = "titanium_rib", c = "panel_life";
        beam(v, 46, 29, 46, 65, p, r, c); beam(v, 52, 29, 52, 65, p, r, c); beam(v, 32, 37, 46, 37, p, r, c); beam(v, 32, 43, 46, 43, p, r, c); beam(v, 32, 56, 46, 56, p, r, c); beam(v, 32, 62, 46, 62, p, r, c);
        for (int z : new int[]{34, 51, 62}) pier(v, 46, z, false, "titanium_rib", "alu"); pier(v, 52, 65, false, "titanium_rib", "alu"); 
    }

    private static void narthex(View v) {
        // waterfall at the end of the hall door's axis
        for (int z = 29; z <= 33; z++) for (int y = 0; y < 16; y++) soft(v, 61, F + y, z, y == 0 ? "titanium" : z == 29 || z == 33 ? y % 5 == 4 ? "panel_life" : "titanium_rib" : y == 15 || y == 14 ? "titanium_panel" : z == 31 ? y % 5 == 4 ? "panel_life" : "strip_life" : y % 5 == 4 ? "titanium_panel" : "tank_life");
        for (int z = 30; z <= 32; z++) { v.put(60, z, "planter_titanium"); v.put(60, F + 1, z, z == 31 ? "leaves_deep" : "fern"); } v.put(60, 29, "planter_titanium"); v.put(60, F + 1, 29, "leaves_green"); v.put(60, F + 2, 29, "fern");
        // organ of pipes over the north door, longest in the middle
        for (int x = 53; x <= 60; x++) { int n = x < 57 ? x - 53 : 60 - x; for (int y = F + 7 + (3 - Math.min(3, n)); y < F + 15; y++) soft(v, x, y, 29, (x & 1) == 0 ? "pipe_alu" : "pipe_life"); }
        // suit bay
        for (int x : new int[]{38, 39, 42, 43}) bank(v, x, 29, "south", 3); v.shelf(40, F, 29, "south", true); v.shelf(40, F + 1, 29, "south", false); v.shelf(41, F, 29, "south", false); v.put(41, F + 1, 29, at("monitor_life", "south")); v.put(46, 29, at("drawers", "south")); v.prop(46, F + 1, 29); v.put(47, 29, at("bench", "south")); v.put(48, 29, at("bench", "south")); v.put(49, 29, at("drawers", "south")); v.weapon(49, F + 1, 29); bank(v, 50, 29, "south", 3); bank(v, 51, 29, "south", 3);
        v.put(35, 29, at("rack_life", "south")); v.put(35, F + 1, 29, at("rack_life", "south")); v.put(36, 29, at("console_life", "south")); v.put(37, 29, at("rack_life", "south")); v.put(37, F + 1, 29, at("rack_life", "south"));
        // living filter wall between the hall lane and the crossing
        for (int x = 36; x <= 42; x++) for (int y = 0; y < 6; y++) { boolean end = x == 36 || x == 42; v.put(x, F + y, 34, end ? y == 0 ? "titanium" : y == 5 ? "panel_life" : "strip_life" : y == 0 ? "planter_titanium" : y == 5 ? "panel_life" : (x * 3 + y * 5) % 4 == 0 ? "leaves_deep" : (x + y) % 3 == 0 ? "leaves_amber" : "leaves_green"); }
        // settling drum behind it, lit from within
        for (int x = 37; x <= 41; x++) for (int z = 35; z <= 39; z++) { double e = Math.hypot(x - 39, z - 37); if (e > 2.3) continue; for (int y = 0; y < 8; y++) v.put(x, F + y, z, y == 0 || y == 7 ? "titanium_panel" : y == 1 || y == 6 ? "panel_life" : e > 1.3 ? "glass_life" : e < .5 ? "strip_life" : "water_block"); }
        v.put(42, 35, at("drawers", "south")); v.weapon(42, F + 1, 35); v.put(36, 35, "planter_titanium"); v.put(36, F + 1, 35, "leaves_deep");
        v.put(47, 35, at("bench", "west")); v.put(47, 36, at("bench", "west"));
    }

    private static void aisles(View v) {
        // charger wall under the port gallery
        v.put(32, 38, at("rack_life", "east")); v.put(32, F + 1, 38, at("rack_life", "east")); v.put(32, 39, at("drawers", "east")); v.weapon(32, F + 1, 39); v.put(32, 42, at("locker_low", "east")); v.prop(32, F + 1, 42); v.put(32, 43, "barrel"); v.put(32, 44, "barrel"); v.put(32, 45, "crate"); v.prop(32, F + 1, 45); v.put(32, 47, at("rack_life", "east")); v.put(32, F + 1, 47, at("monitor_life", "east"));
        // switchgear under the crossing
        for (int x = 41; x <= 45; x++) { v.put(x, 41, at(x % 2 == 0 ? "rack_life" : "console_life", "north")); if (x % 2 == 0) v.put(x, F + 1, 41, at("rack_life", "north")); v.put(x, 42, x == 43 ? "greeble" : "titanium_panel"); v.put(x, F + 1, 42, x == 43 ? "screen_life" : "greeble"); }
        // starboard aisle
        v.put(61, 39, at("drawers", "west")); v.prop(61, F + 1, 39); v.put(61, 45, at("counter_life", "west")); v.prop(61, F + 1, 45); v.put(61, 46, at("counter_life", "west")); v.weapon(61, F + 1, 46); v.put(61, 44, at("rack_life", "west"));
        // beds of fern between the columns
        for (int x : new int[]{52, 59}) for (int z : new int[]{40, 49, 51}) if (x == 52 || z != 40) bed(v, x, z, z == 40 ? "leaves_deep" : z == 49 ? "leaves_green" : "fern", "planter_titanium"); bed(v, 59, 40, null, "titanium");
        // under the beam: valve benches around the grate, screens between the halls
        for (int z = 36; z <= 38; z++) { v.put(49, z, z == 37 ? "titanium_panel" : "titanium"); for (int y = 1; y < 4; y++) v.put(49, F + y, z, y == 3 ? "panel_life" : z == 37 ? "screen_life" : "strip_life"); } v.put(50, 37, at("console_life", "east")); v.put(48, 37, at("counter_life", "west")); v.prop(48, F + 1, 37);
        v.put(49, 52, "planter_titanium"); v.put(50, 52, "planter_titanium"); v.put(51, 52, "planter_titanium"); v.put(49, F + 1, 52, "leaves_green"); v.put(50, F + 1, 52, "leaves_deep"); v.put(51, F + 1, 52, "leaves_green"); v.put(50, F + 2, 52, "fern");
    }

    /** Algae garden south of the stair and seats along the stars. */
    private static void cloister(View v) {
        for (int x = 39; x <= 45; x++) if (x % 2 == 1) vat(v, x, 62, 6, null); else { v.put(x, 62, "planter_titanium"); v.put(x, F + 1, 62, x == 42 ? "leaves_deep" : "fern"); v.put(x, F + 6, 62, "panel_life"); }
        for (int[] p : new int[][]{{33, 52}, {33, 54}, {35, 53}, {35, 55}}) vat(v, p[0], p[1], 9, "pipe_alu"); for (int[] p : new int[][]{{34, 53}, {34, 54}, {33, 53}, {35, 54}}) bed(v, p[0], p[1], (p[0] + p[1]) % 2 == 0 ? "leaves_deep" : "fern", "planter_titanium");
        for (int x : new int[]{39, 40, 43, 44}) v.put(x, 65, at("bench", "north")); v.put(41, 65, "planter_titanium"); v.put(41, F + 1, 65, "leaves_green"); v.put(42, 65, "planter_titanium"); v.put(42, F + 1, 65, "fern"); v.put(38, 65, "crate"); v.prop(38, F + 1, 65); v.put(46, 65, at("drawers", "north")); v.prop(46, F + 1, 65); v.put(37, 65, at("drawers", "north")); v.weapon(37, F + 1, 65); v.put(34, 65, at("counter_life", "north")); v.prop(34, F + 1, 65); v.put(33, 65, at("counter_life", "north")); v.prop(33, F + 1, 65); v.put(32, 65, at("rack_life", "north")); v.put(32, 64, at("locker_low", "east")); v.prop(32, F + 1, 64);
        v.put(54, 65, at("bench", "north")); v.put(55, 65, at("bench", "north")); v.put(56, 65, "planter_titanium"); v.put(56, F + 1, 65, "leaves_deep"); v.put(57, 65, at("drawers", "north")); v.weapon(57, F + 1, 65); v.put(60, 65, "crate"); v.prop(60, F + 1, 65); v.put(61, 65, "crate"); v.put(61, 64, at("drawers", "west")); v.prop(61, F + 1, 64);
    }

    private static void gallery(View v) {
        // the pump desk stands in place of the railing
        for (int x = 40; x <= 45; x++) { boolean con = x == 41 || x == 44; v.put(x, UP, 42, at(con ? "console_life" : "counter_life", "north")); if (!con) v.prop(x, UP + 1, 42); }
        for (int x = 52; x <= 61; x++) for (int z : new int[]{43, 46}) if (!v.d.stairs.contains(Deck.key(x, 0, z))) v.set(x, UP, z, "rail_glass");
        v.rails("rail_glass");
        // valve deck over the pumps and a lookout by the port windows
        v.shelf(32, UP, 39, "east", true); v.put(32, UP, 38, at("rack_life", "east")); v.put(32, UP + 1, 38, at("rack_life", "east")); v.put(32, UP, 41, at("bench", "east")); v.put(32, UP, 40, "crate"); v.prop(32, UP + 1, 40);

    }

    private static void surfaces(View v) {
        for (int z : new int[]{37, 45, 52}) lantern(v, 55, F + 11, z, "tank_top", "tank_life", "tank_life", "titanium");
        for (int[] p : new int[][]{{35, 47}, {41, 53}}) lantern(v, p[0], F + 8, p[1], "chandelier");
        skin(v, (a, y) -> y == 1 ? "titanium_panel" : y == 5 || y == 11 ? "panel_life" : y > 5 ? a == 3 ? "titanium_rib" : "alu_panel" : a == 3 ? "titanium_rib" : a == 2 && y == 3 ? "greeble" : null);
        v.floors((x, z) -> {
            if (x == 54 || x == 57) return z > 32 && z < 53 ? "inlay_life" : "floor2_life"; if (x == 53 || x == 58) return "floor2_life";
            if (z >= 29 && z <= 33 && x < 53) return z == 31 ? x % 3 == 0 ? "inlay_life" : "alu_panel" : z == 29 || z == 33 ? "floor2_life" : null;
            if (z >= 57 && z <= 61 && x < 50) return z == 59 ? x % 3 == 0 ? "inlay_life" : null : z == 57 || z == 61 ? "floor2_life" : null;
            if (z == 51 && x > 37 && x < 45) return "hazard"; if (x > 34 && x < 43 && z > 33 && z < 41 || x > 37 && x < 46 && z > 44 && z < 53) return "floor2_life"; if (x < 46 && z > 43 && z < 57) return (x + z) % 4 == 0 ? "floor2_life" : null;
            return x > 46 && x < 52 ? Math.floorMod(z, 4) == 0 ? "floor2_life" : null : null;
        });
        v.ceiling(F + 16, (x, z) -> x > 52 ? x == 55 || x == 56 ? "lamp_cool" : Math.floorMod(z, 8) == 1 ? "titanium_panel" : "panel_life" : null);
    }
}
