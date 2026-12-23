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

/** The Reactor, an octagon round a burning core whose tokamak ring hangs half way up on three piers. Steam risers along the north-east corner, desks on the south wall, the floor is free. */
final class NovaWorksCore {
    private NovaWorksCore() {}
    private static final int CX = 38, CZ = 50;
    private static double off(int x, int z) { return Math.hypot(x - CX, z - CZ); }

    static void build(View v) {
        core(v); piers(v); organ(v);

        v.task("02/core", 37, 59, "north"); v.task("02/rack", 22, 50, "east"); v.task("02/valve1", 48, 47, "west"); v.task("02/valve2", 41, 34, "south"); v.task("02/valve3", 29, 34, "south"); v.area(14, 30, 41);
        v.hazard("vanes", Hazard.Kind.VANES, new double[]{CX + .5 - 4.4, F, CZ + .5 - 4.4, CX + .5 + 4.4, F + 2, CZ + .5 + 4.4}, new double[]{0, .3, .5}, 200, 0, 200, 0, 4);
        v.hazard("steam", Hazard.Kind.STEAM, new double[]{45, F, 43, 49, F + 2.4, 44}, new double[]{-.34, .16, 0}, 160, 30, 34, 60, 2);

        coolant(v); control(v); NovaOpen.group(v, 22, 46, "SCD"); NovaOpen.group(v, 22, 53, "lbl"); NovaOpen.group(v, 25, 37, "BDx"); NovaOpen.group(v, 49, 53, "mCr"); NovaOpen.group(v, 26, 58, "bDb");
        walls(v); ceiling(v); floor(v);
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
    /** Steam header along the cut corner: seven risers, each taller than the one before, all fed from one lit chest. */
    private static void organ(View v) {
        for (int i = 0; i < 6; i++) {
            int x = 43 + i, z = 35 + i, h = 9 + i * 3 - (i == 4 ? 5 : 0); v.put(x, z, i % 2 == 0 ? "greeble" : "titanium_panel"); v.put(x, F + 1, z, i % 2 == 0 ? "screen_reactor" : "panel_reactor");
            for (int y = 2; y < h; y++) v.put(x, F + y, z, y == 2 ? "tank_cap" : y == h - 1 ? "tank_top" : y % 7 == 6 ? "panel_reactor" : i % 2 == 0 ? "tank_reactor" : "titanium_rib"); v.up(x, F + h, z, i % 2 == 0 ? "pipe_reactor" : "pipe_alu");
        }
    }

    private static void coolant(View v) {
        // leaking valve on the east wall, exchangers in the bay behind it
        stack(v, 49, 43, "greeble", "pipe_reactor", "greeble", "pipe_reactor", "pipe_reactor", "greeble"); stack(v, 49, 42, "titanium_panel", "screen_reactor", "greeble"); stack(v, 49, 44, "greeble", "pipe_reactor", "greeble");
        v.put(49, 45, at("drawers", "west")); v.weapon(49, F + 1, 45); v.put(49, 46, "barrel"); v.prop(49, F + 1, 46);
    }
    /** South: control desks look at the core, the main desk stands with its back to the wall under the gallery. */
    private static void control(View v) {
        for (int x : new int[]{35, 36, 39, 40}) v.put(x, 60, at("console_reactor", "north")); for (int x : new int[]{36, 39}) { v.prop(x, F + .7, 60.38); v.onWall(x, F + 2, 60, "monitor_reactor"); }
        unit(v, 34, 60, "north"); unit(v, 41, 60, "north"); v.put(33, 60, at("drawers", "north")); v.weapon(33, F + 1, 60); low(v, 32, 60, "north", false);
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
        v.floors((x, z) -> {
            double r = off(x, z); if (r < 4.4) return "floor2_reactor"; if (r < 5.3) return "hazard"; if (r < 6.3) return "titanium_tile"; if (r < 7.3) return Math.floorMod(x + z, 3) == 0 ? "inlay_reactor" : "titanium_tile";
            if (in(x, z, 45, 43, 48, 43)) return "titanium_tile"; if (in(x, z, 44, 42, 48, 44)) return "hazard"; if (z > 56) return (x + z) % 2 == 0 ? "rubber" : "titanium_tile"; if (x > 45) return (x + z) % 2 == 0 ? "titanium_tile" : "floor2_reactor";
            // the way in bends towards the core
            double way = 34.5 + Math.max(0, z - 37) * .35; if (z < 46 && Math.abs(Math.abs(x - way) - 2.5) < .5) return "inlay_reactor"; if (z < 46 && Math.abs(x - way) < 2) return Math.floorMod(z, 4) < 2 ? "titanium_tile" : "floor2_reactor";
            // a second lit way from Ember Bridge
            if (x < 32 && (z == 43 || z == 47)) return x % 2 == 0 ? "inlay_reactor" : "titanium_tile"; if (x < 32 && z > 43 && z < 47) return x % 4 < 2 ? "titanium_tile" : "floor2_reactor"; return null;
        });
    }
}
