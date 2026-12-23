package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaWorks.*;
import static com.dontmove.station.deck.PrimeEast.air;
import static com.dontmove.station.deck.PrimeEast.at;
import static com.dontmove.station.deck.PrimeEast.hang;
import static com.dontmove.station.deck.PrimeEast.in;
import static com.dontmove.station.deck.PrimeEast.lockers;
import static com.dontmove.station.deck.PrimeEast.room;
import static com.dontmove.station.deck.PrimeEast.stack;
import static com.dontmove.station.deck.PrimeEast.vessel;

/**
 * The Reactor, an octagon of twenty-eight blocks round (36, 47.5) whose core stands off the middle at (38, 50). The core burns through a
 * tokamak ring that hangs half way up on three unequal piers; one single arch, the Span, springs from the north-west corner to the
 * south-east one and carries the crown with the control rods. Along the north-east corner steam pipes rise like an organ. On the floor:
 * cask vault, header, coolant works, control desks, fuel pool and an open yard in the west.
 */
final class NovaWorksCore {
    private NovaWorksCore() {}
    private static final int CX = 38, CZ = 50;
    private static double off(int x, int z) { return Math.hypot(x - CX, z - CZ); }

    static void build(View v) {
        core(v); piers(v); span(v); organ(v); pool(v); gallery(v);

        v.task("02/core", 37, 59, "north"); v.task("02/rack", 22, 50, "east"); v.task("02/valve1", 48, 47, "west"); v.task("02/valve2", 41, 34, "south"); v.task("02/valve3", 29, 34, "south"); v.area(14, 30, 41);
        v.hazard("vanes", Hazard.Kind.VANES, new double[]{CX + .5 - 4.4, F, CZ + .5 - 4.4, CX + .5 + 4.4, F + 2, CZ + .5 + 4.4}, new double[]{0, .3, .5}, 200, 0, 200, 0, 4);
        v.hazard("steam", Hazard.Kind.STEAM, new double[]{45, F, 43, 49, F + 2.4, 44}, new double[]{-.34, .16, 0}, 160, 30, 34, 60, 2);

        entrance(v); vault(v); coolant(v); control(v); yard(v); walls(v); ceiling(v); floor(v);
    }

    // ------------------------------------------------------------------ the core and what hangs round it
    private static void core(View v) {
        v.disc(CX, CZ, 1.6, F, F, "titanium_panel");
        for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) for (int y = 1; y < 19; y++) {
            boolean mid = i == 0 && j == 0, cor = i != 0 && j != 0; if (cor && (y > 2 && y < 10 || y == 14 || y == 15 || y == 16)) continue;
            v.put(CX + i, F + y, CZ + j, cor ? y == 18 ? "panel_reactor" : "titanium_rib" : mid ? "reactor_core" : y == 1 || y == 18 ? "titanium_panel" : y == 10 || y == 12 ? "panel_reactor" : y > 12 || y % 5 == 2 ? "strip_reactor" : "glass_reactor");
        }
        v.machine(CX, F + 5, CZ + 2, "rings"); v.machine(CX, F + 15, CZ, "tokamak"); v.machine(CX, F + 22, CZ, "rods");
        // nobody finds a floor on the head of the core
        v.put(CX, F + 19, CZ, "barrier"); v.put(CX, F + 20, CZ, "barrier");
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) for (int y = 17; y < 26; y++) v.put(CX + c[0], F + y, CZ + c[1], y == 21 ? "panel_reactor" : y == 17 ? "titanium_panel" : "titanium_rib");
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) { double r = Math.hypot(i, j); if (r > 3.3) continue; if (r > 2) air(v, CX + i, F + 26, CZ + j, r > 2.9 ? "strip_reactor[axis=" + (Math.abs(i) > Math.abs(j) ? "z" : "x") + "]" : "titanium_panel"); air(v, CX + i, F + 27, CZ + j, "panel_reactor"); }
    }
    /** Three piers of different build carry the tokamak. The machine starts a hand's breadth above them. */
    private static void piers(View v) {
        int[][] c = {{33, 45}, {44, 51}, {33, 54}};
        for (int k = 0; k < 3; k++) for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) for (int y = 0; y < 13; y++) {
            int x = c[k][0] + i, z = c[k][1] + j; boolean in = Math.hypot(x - CX, z - CZ) < 6.1;
            v.put(x, F + y, z, y == 0 ? "titanium" : y == 12 ? "panel_reactor" : y == 1 && k != 1 ? "titanium_panel" : y == 11 ? "lamp_warm" : in ? "strip_reactor" : k == 0 ? y % 4 == 2 ? "greeble" : "titanium_rib" : k == 1 ? y % 5 == 3 ? "panel_reactor" : "titanium_tile" : y < 5 ? "titanium_panel" : "titanium_rib");
        }
        // coolant feeds climb the piers and lean over to the ring
        for (int y = 1; y < 12; y++) { v.put(46, F + y, 51, y == 5 ? "greeble" : "pipe_reactor"); v.put(32, F + y, 46, y == 4 || y == 8 ? "greeble" : "pipe_alu"); }
        v.put(46, 51, "titanium_panel"); v.put(32, 46, "titanium_panel"); v.put(46, F + 12, 51, "titanium_panel"); v.put(32, F + 12, 46, "titanium_panel");
    }
    /** One arch across the whole room on the diagonal; the core hangs near its southern shoulder. */
    private static void span(View v) {
        double s = Math.sqrt(.5); for (double t = -17.6; t <= 10.7; t += .25) for (double w = -.7; w <= .71; w += .7) {
            double u = Math.abs(t + 3.45) / 14.2, top = 27.4 * Math.pow(Math.max(0, 1 - Math.pow(u, 4)), .25); int thick = u > .93 ? 30 : u > .8 ? 7 : u > .6 ? 4 : 3;
            int x = (int) Math.floor(CX + .5 + t * s - w * s), z = (int) Math.floor(CZ + .5 + t * s + w * s), h = (int) Math.round(top); if (u > .93) h = 21;
            double near = Math.hypot(Math.max(0, Math.abs(x - CX) - .5), Math.max(0, Math.abs(z - CZ) - .5)); // the ring and the rods below need their room
            for (int k = 0; k < thick; k++) { int y = h - k; if (y < 0) break; if (t > 0 && y < 18 && near < 8.65 || near < 2.2 && y < 26) continue; boolean mid = w > -.1 && w < .1, foot = u > .93; air(v, x, F + y, z, foot ? y == 0 ? "titanium" : y % 7 == 6 ? "panel_reactor" : mid && y < 15 ? "strip_reactor" : y % 7 == 5 || y % 7 == 0 ? "titanium_panel" : "alu_panel" : k == thick - 1 ? mid ? Math.floorMod((int) Math.floor(t), 6) < 1 ? "lamp_warm" : "strip_reactor" : "panel_reactor" : Math.floorMod((int) Math.floor(t), 6) < 1 ? "titanium_panel" : "alu_panel"); }
        }
    }
    /** Steam header along the cut corner: seven risers, each taller than the one before, all fed from one lit chest. */
    private static void organ(View v) {
        for (int i = 0; i < 6; i++) {
            int x = 43 + i, z = 35 + i, h = 9 + i * 3 - (i == 4 ? 5 : 0); v.put(x, z, i % 2 == 0 ? "greeble" : "titanium_panel"); v.put(x, F + 1, z, i % 2 == 0 ? "screen_reactor" : "panel_reactor");
            for (int y = 2; y < h; y++) v.put(x, F + y, z, y == 2 ? "tank_cap" : y == h - 1 ? "tank_top" : y % 7 == 6 ? "panel_reactor" : i % 2 == 0 ? "tank_reactor" : "titanium_rib"); v.up(x, F + h, z, i % 2 == 0 ? "pipe_reactor" : "pipe_alu");
        }
    }
    /** Glass-walled fuel pool in the south-west corner under its own small bundle of rods and a gantry. */
    private static void pool(View v) {
        for (int x = 27; x <= 31; x++) for (int z = 54; z <= 58; z++) {
            boolean ex = x == 27 || x == 31, ez = z == 54 || z == 58; v.put(x, z, ex && ez ? "titanium" : ex || ez ? "glass_reactor" : "coolant");
            if (ex && ez) for (int y = 1; y < 8; y++) v.put(x, F + y, z, y == 7 ? "panel_reactor" : y < 4 ? "strip_reactor" : "titanium_rib"); else if (ex || ez) air(v, x, F + 7, z, "titanium_rib[axis=" + (ex ? "z" : "x") + "]");
        }
        v.machine(29, F + 3, 56, "rods"); for (int[] c : new int[][]{{27, 54}, {31, 54}, {31, 58}}) hang(v, c[0], F + 8, c[1]);
    }
    /** Watchmen's gallery high in the south wall: two blocks deep, glazed, lit, and without a door. */
    private static void gallery(View v) {
        for (int x = 28; x <= 41; x++) for (int z = 59; z <= 60; z++) for (int y = 18; y <= 23; y++) {
            if (!room(v, x, z) || !v.free(x, F + y, z)) continue; boolean front = z == 59 || x == 28 || x == 41, end = x == 28 || x == 41 || x == 36;
            if (y == 18 || y == 23) air(v, x, F + y, z, y == 18 && z == 59 && x % 3 != 0 ? "strip_reactor[axis=x]" : "titanium_panel"); else if (front) air(v, x, F + y, z, end ? "titanium_panel" : y == 19 ? "panel_reactor" : "glass_clear"); else if (y == 22) air(v, x, F + y, z, x % 4 == 1 ? "lamp_warm" : "titanium_tile"); else if (y == 19) air(v, x, F + y, z, x % 3 == 0 ? at("rack_reactor", "north") : at("console_reactor", "north")); else if (y == 20 && x % 3 == 0) air(v, x, F + y, z, "screen_reactor");
        }
    }

    // ------------------------------------------------------------------ places on the floor
    /** Between the Bend's door and the core: lead screens on both sides and lamps that frame the first sight of it. */
    private static void entrance(View v) {
        v.screen(31, 34, 31, 37, 4); v.set(31, F + 1, 35, "screen_reactor"); v.set(31, F + 1, 36, "screen_reactor"); v.screen(40, 34, 40, 36, 4); v.set(40, F + 1, 35, "screen_reactor");
        for (int[] c : new int[][]{{33, 39}, {41, 40}}) { stack(v, c[0], c[1], "titanium", "screen_reactor", "strip_reactor", "panel_reactor", "lamp_warm"); }
        v.put(34, 39, "planter_titanium"); v.put(34, F + 1, 39, "leaves_magenta"); v.put(42, 40, "planter_titanium"); v.put(42, F + 1, 40, "leaves_magenta"); v.put(33, 40, at("bench", "south"));
        v.put(28, 36, at("drawers", "south")); v.weapon(28, F + 1, 36); v.put(42, 38, "table_low"); v.prop(42, F + .5, 38); v.put(41, 38, at("chair", "east"));
    }
    /** North-west: transport casks between the foot of the Span and the yard. */
    private static void vault(View v) {
        for (int[] c : new int[][]{{23, 41, 4}, {24, 40, 5}, {24, 42, 3}, {29, 39, 3}, {28, 41, 4}}) if (v.free(c[0], F, c[1])) { v.put(c[0], c[1], "tank_cap"); for (int y = 1; y < c[2]; y++) v.put(c[0], F + y, c[1], "tank_reactor"); v.put(c[0], F + c[2], c[1], "tank_top"); v.put(c[0], F + c[2] + 1, c[1], "titanium_slab"); }
        low(v, 25, 42, "south", true); barrel(v, 26, 42); v.put(22, 42, at("drawers", "east")); v.prop(22, F + 1, 42); 
    }
    private static void coolant(View v) {
        // leaking valve on the east wall, exchangers in the bay behind it
        stack(v, 49, 43, "greeble", "pipe_reactor", "greeble", "pipe_reactor", "pipe_reactor", "greeble"); stack(v, 49, 42, "titanium_panel", "screen_reactor", "greeble"); stack(v, 49, 44, "greeble", "pipe_reactor", "greeble");
        v.put(49, 45, at("drawers", "west")); v.weapon(49, F + 1, 45); v.put(49, 46, "barrel"); v.prop(49, F + 1, 46);
        vessel(v, 49, 50, 9, "pipe_reactor"); vessel(v, 49, 52, 6, "pipe_reactor"); vessel(v, 47, 54, 11, "pipe_reactor"); stack(v, 49, 51, "greeble", "pipe_reactor", "greeble"); unit(v, 49, 53, "west"); low(v, 49, 49, "west", false);
        v.put(48, 54, "greeble"); v.put(48, F + 1, 54, "pipe_reactor"); v.put(48, F + 2, 54, "greeble"); barrel(v, 47, 53); crates(v, 44, 53, 1, true); v.put(45, 53, "crate"); v.put(45, F + 1, 53, "crate"); v.prop(45, F + 2, 53);
        stack(v, 32, 43, "titanium", "screen_reactor", "strip_reactor", "panel_reactor", "lamp_warm"); low(v, 33, 43, "north", false);
        for (int x = 46; x <= 47; x++) v.put(x, 41, at("bench", "north")); low(v, 48, 41, "west", true); crates(v, 45, 39, 1, false);
        v.divider(43, 40, 43, 42);
    }
    /** South: control desks look at the core, the main desk stands with its back to the wall under the gallery. */
    private static void control(View v) {
        for (int x : new int[]{35, 36, 39, 40}) v.put(x, 60, at("console_reactor", "north")); for (int x : new int[]{36, 39}) { v.prop(x, F + .7, 60.38); v.onWall(x, F + 2, 60, "monitor_reactor"); }
        unit(v, 34, 60, "north"); unit(v, 41, 60, "north"); v.put(33, 60, at("drawers", "north")); v.weapon(33, F + 1, 60); low(v, 32, 60, "north", false);
        v.counter(39, 57, 42, 57, "north", 2); v.put(40, F + 1, 57, at("monitor_reactor", "south")); v.put(42, F + 1, 57, at("monitor_reactor", "south")); v.put(40, 58, at("chair", "north")); v.put(42, 58, at("chair", "north"));
        v.put(43, 58, at("drawers", "north")); v.weapon(43, F + 1, 58);
        v.put(35, 56, "table_low"); v.prop(35, F + .5, 56); 
        v.put(30, 60, at("bench", "north")); v.put(31, 60, at("bench", "north"));
    }
    /** West: the yard between Ember Bridge and the core, with the rack place on the hull and a lead wall in the axis of the door. */
    private static void yard(View v) {
        v.screen(29, 47, 29, 51, 4); for (int z = 48; z <= 50; z++) v.set(29, F + 1, z, z == 49 ? "greeble" : "screen_reactor"); v.put(30, 48, at("console_reactor", "east")); v.put(30, 49, at("console_reactor", "east")); v.prop(30.38, F + .7, 49); v.put(30, 50, at("drawers", "east")); v.weapon(30, F + 1, 50);
        v.put(28, 49, at("bench", "west")); v.put(28, 50, at("bench", "west"));
        v.shelf(22, F, 48, "east", true); v.shelf(22, F + 1, 48, "east", false); v.put(22, 49, at("rack_reactor", "east")); v.put(22, F + 1, 49, at("rack_reactor", "east")); v.put(22, F + 2, 49, "titanium_panel"); unit(v, 22, 52, "east"); low(v, 22, 53, "east", true);
        lockers(v, 23, 54, 23, 54, "east"); crates(v, 24, 55, 1, false); v.put(24, 54, "barrel"); v.prop(24, F + 1, 54); v.put(25, 56, "crate"); v.put(25, F + 1, 56, "crate"); v.prop(25, F + 2, 56); v.put(26, 57, "crate"); v.prop(26, F + 1, 57);
        for (int z = 51; z <= 53; z += 2) v.put(26, z, z == 51 ? "planter_titanium" : "greeble"); v.put(26, F + 1, 51, "leaves_magenta"); v.put(26, 52, at("counter_reactor", "north")); v.prop(26, F + 1, 52); v.put(26, F + 1, 53, "screen_reactor");
    }

    // ------------------------------------------------------------------ surfaces
    private static void walls(View v) {
        PrimeEast.skin(v, (a, y) -> y == 1 ? "titanium_panel" : y == 8 || y == 17 || y == 26 ? "panel_reactor" : a == 1 || a == 5 ? "titanium_rib" : a == 0 ? y > 8 && y < 17 ? "strip_reactor" : null : y > 8 ? "titanium_tile" : a == 3 ? "titanium_panel" : null);
        v.cells((x, z) -> { if (Frame.rim(x, z) != 1) return null; int k = Math.floorMod(x + z, 6); air(v, x, F + 9, z, k == 0 ? "greeble" : "pipe_reactor"); air(v, x, F + 25, z, "titanium_panel"); if (k == 0) for (int y = 18; y < 25; y++) air(v, x, F + y, z, "titanium_rib"); return null; });
        // hoops and hangers for both ducts
        for (int x : new int[]{24}) { for (int z = 44; z <= 48; z++) air(v, x, F + 7, z, z == 44 || z == 48 ? "greeble" : "titanium_rib[axis=z]"); hang(v, x, F + 12, 44); hang(v, x, F + 12, 48); }
        for (int x : new int[]{36, 40}) for (int z : new int[]{36, 40}) hang(v, x, F + 12, z); for (int x = 36; x <= 40; x++) air(v, x, F + 7, 40, x == 36 || x == 40 ? "greeble" : "titanium_rib[axis=x]");
        v.banner(22, F + 7, 49); v.banner(49, F + 7, 46); v.banner(30, F + 7, 60);
    }
    private static void ceiling(View v) {
        v.ceiling(F + 28, (x, z) -> {
            double r = off(x, z); if (r < 4) return r < 2 ? "reactor_core" : "titanium_panel"; int i = Math.abs(x - CX), j = Math.abs(z - CZ); if (r < 5.2 || Math.abs(r - 13) < .55) return "inlay_reactor";
            // eight straight lamp rays that stop at the ring, longer ones in the open west
            boolean ray = i == 0 || j == 0 || i == j; if (ray && r > 6.5 && (r < 11.5 || x < CX && r > 14.5 && r < 19)) return "lamp_warm"; return r > 13 ? "titanium_tile" : "titanium_panel";
        });
    }
    private static void floor(View v) {
        // coolant runs under a grating from the pool to the core and on to the exchangers
        for (int x = 32; x <= 47; x++) { int z = x < 43 ? 56 : 55; if (x == 35 || x > 44) continue; v.set(x, F - 1, z, "catwalk"); v.set(x, F - 2, z, "coolant"); v.set(x, F - 3, z, "hull_dark"); }
        v.floors((x, z) -> {
            double r = off(x, z); if (r < 4.4) return "floor2_reactor"; if (r < 5.3) return "hazard"; if (r < 6.3) return "titanium_tile"; if (r < 7.3) return Math.floorMod(x + z, 3) == 0 ? "inlay_reactor" : "titanium_tile";
            if (in(x, z, 45, 43, 48, 43)) return "titanium_tile"; if (in(x, z, 44, 42, 48, 44)) return "hazard"; if (z > 56) return (x + z) % 2 == 0 ? "rubber" : "titanium_tile"; if (x > 45) return (x + z) % 2 == 0 ? "titanium_tile" : "floor2_reactor";
            // the way in bends towards the core
            double way = 34.5 + Math.max(0, z - 37) * .35; if (z < 46 && Math.abs(Math.abs(x - way) - 2.5) < .5) return "inlay_reactor"; if (z < 46 && Math.abs(x - way) < 2) return Math.floorMod(z, 4) < 2 ? "titanium_tile" : "floor2_reactor";
            // a second lit way from Ember Bridge, broken by the lead wall
            if (x < 32 && (z == 43 || z == 47)) return x % 2 == 0 ? "inlay_reactor" : "titanium_tile"; if (x < 32 && z > 43 && z < 47) return x % 4 < 2 ? "titanium_tile" : "floor2_reactor"; return Math.floorMod(x * 3 + z * 5, 11) == 0 || Math.floorMod(x + z, 9) == 0 ? "floor2_reactor" : null;
        });
    }
}
