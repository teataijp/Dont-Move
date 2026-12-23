package com.dontmove.station.deck;

import static com.dontmove.station.deck.PrimeEast.*;

/**
 * The Reactor, a rotunda of forty-four blocks round (0, 104). The core climbs through all of it: control vanes and gimbal rings at the
 * foot, a glass vessel with the plasma above, the rod bundle over that, and a crown on eight flying buttresses under the
 * roof. The ring gallery is a horseshoe, open to the boulevard, with a grand stair at either end; a bridge leads from it to
 * the balcony over the control room. Around the ring: cask vault, steam header, coolant works, control room, fuel pool.
 */
final class PrimeEastCore {
    private PrimeEastCore() {}
    private static final int CX = 0, CZ = 104;
    private static double off(int x, int z) { return Math.hypot(x - CX, z - CZ); }
    /** Low corners of the eight piers, two by two. */
    private static final int[][] PIER = {{8, 84}, {17, 91}, {17, 116}, {8, 123}, {-8, 123}, {-17, 116}, {-17, 91}, {-8, 84}};

    private static boolean ring(int x, int z) { double r = off(x, z); return r > 6.9 && r < 10.95 && z >= 99 || in(Math.abs(x), z, 8, 99, 10, 101); }
    private static boolean gallery(int x, int z) { return ring(x, z) || in(x, z, -1, 114, 1, 117) || z >= 118 && Math.abs(x) <= 11 || z == 117 && Math.abs(x) <= 6; }

    static void build(View v) {
        core(v); buttresses(v);
        deck(v, PrimeEastCore::gallery, (x, z) -> z >= 117 ? (x + z) % 6 == 0 ? "lamp_warm" : "titanium_tile" : off(x, z) > 10 || off(x, z) < 7.9 ? "titanium_tile" : (x + z) % 4 == 0 && Math.abs(x) > 5 ? "titanium_panel" : "catwalk");
        for (int s = -1; s <= 1; s += 2) { int x = s < 0 ? -10 : 8; v.flight(x, 98, "north", 3, "titanium", "titanium_panel"); hollow(v, x, 98, "north", 3, "panel_reactor", "strip_reactor[axis=z]"); }
        v.flight(11, 108, "east", 2, "titanium", null); hollow(v, 11, 108, "east", 2, "panel_reactor", "strip_reactor[axis=x]");
        edges(v, PrimeEastCore::gallery, "rail_metal", (ew, k) -> Math.floorMod(k, 3) == 0 ? "titanium_panel" : "strip_reactor[axis=" + (ew == 1 ? "z" : "x") + "]");
        // columns under the ring, one per eighth
        for (int[] c : new int[][]{{9, 103}, {-9, 103}, {-9, 106}, {8, 110}, {4, 113}, {-4, 113}, {11, 118}, {-11, 118}, {5, 118}, {-5, 118}}) pillar(v, c[0], c[1]);

        v.task("02/core", -1, 122, "north"); v.task("02/rack", -20, 106, "east"); v.task("02/valve1", 18, 112, "west"); v.task("02/valve2", 12, 87, "south"); v.task("02/valve3", -19, 95, "east"); v.area(14, 0, 90);
        v.hazard("vanes", Hazard.Kind.VANES, new double[]{CX + .5 - 4.4, F, CZ + .5 - 4.4, CX + .5 + 4.4, F + 2, CZ + .5 + 4.4}, new double[]{0, .3, .5}, 200, 0, 200, 0, 4);
        v.hazard("steam", Hazard.Kind.STEAM, new double[]{12, F, 93, 16, F + 2.4, 94}, new double[]{-.34, .16, 0}, 160, 30, 34, 60, 2);

        header(v); casks(v); coolant(v); control(v); pool(v); balcony(v); overhead(v); floor(v);
    }

    // ------------------------------------------------------------------ core
    private static void core(View v) {
        v.disc(CX, CZ, 1.6, F, F, "titanium_panel");
        for (int x = CX - 1; x <= CX + 1; x++) for (int z = CZ - 1; z <= CZ + 1; z++) for (int y = 1; y < 25; y++) {
            boolean mid = x == CX && z == CZ, cor = x != CX && z != CZ; if (cor && (y >= 11 || y > 2 && y < 8)) continue;
            v.put(x, F + y, z, cor ? "titanium_rib" : mid ? "reactor_core" : y < 10 ? y % 5 == 2 ? "panel_reactor" : y == 1 ? "titanium_panel" : "strip_reactor" : y > 11 && y < 23 ? y % 4 == 0 ? "panel_reactor" : "strip_reactor" : "titanium_panel");
        }
        v.machine(CX, F + 5, CZ + 2, "rings");
        // vessel: a flared collar, thirteen courses of glass between eight ribs, a lid with the rod well
        for (int x = -6; x <= 6; x++) for (int z = CZ - 6; z <= CZ + 6; z++) {
            double r = off(x, z); boolean rib = r > 3.6 && (x == 0 || z == CZ || Math.abs(Math.abs(x) - Math.abs(z - CZ)) < 1);
            if (r > 1.5 && r < 3.3) v.put(x, F + 9, z, r > 2.5 ? "panel_reactor" : "inlay_reactor"); if (r > 1.5 && r < 4.7) v.put(x, F + 10, z, r > 3.6 ? "strip_reactor[axis=" + (Math.abs(x) > Math.abs(z - CZ) ? "z" : "x") + "]" : "titanium_tile"); if (r > 1.5 && r < 4.7 && r > 3.6) v.put(x, F + 11, z, "panel_reactor");
            if (r > 3.6 && r < 4.7) for (int y = 12; y < 24; y++) v.put(x, F + y, z, rib ? "titanium_rib" : y == 17 ? "strip_reactor[axis=" + (Math.abs(x) > Math.abs(z - CZ) ? "z" : "x") + "]" : "glass_reactor");
            if (r > 1.5 && r < 4.7) v.put(x, F + 24, z, r > 3.6 ? "panel_reactor" : "titanium_panel"); if (r > 2.3 && r < 3.7) v.put(x, F + 25, z, "titanium_panel");
            // crown under the roof
            if (r > 4.4 && r < 6.6) { v.put(x, F + 31, z, r > 5.5 ? "strip_reactor[axis=" + (Math.abs(x) > Math.abs(z - CZ) ? "z" : "x") + "]" : "titanium_panel"); v.put(x, F + 32, z, "panel_reactor"); v.set(x, F + 33, z, "titanium_panel"); }
        }
        v.set(CX, F + 17, CZ, null); v.machine(CX, F + 17, CZ, "plasma"); v.machine(CX, F + 28, CZ, "rods");
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) for (int y = 26; y < 34; y++) v.put(c[0], F + y, CZ + c[1], y == 30 ? "panel_reactor" : "titanium_rib");
    }
    /** Eight piers on the corners of the hall, each throwing an arch to the crown. */
    private static void buttresses(View v) {
        for (int[] c : PIER) {
            boolean ns = Math.abs(c[0]) == 8;
            for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) for (int y = 0; y < 22; y++) {
                int x = c[0] + (c[0] < 0 ? -i : i), z = c[1] + j; if (!room(v, x, z)) continue; boolean face = (c[1] < CZ ? j == 1 : j == 0) && i == 0;
                v.set(x, F + y, z, y == 0 ? "titanium" : y == 8 || y == 16 ? "panel_reactor" : face ? y < 16 ? "strip_reactor" : "titanium_panel" : y % 8 == 4 ? "greeble" : "titanium_rib");
            }
            double px = c[0] + (c[0] < 0 ? 0 : 1), pz = c[1] + 1 - .0, dx = CX + .5 - px, dz = CZ + .5 - pz, l = Math.hypot(dx, dz); dx /= l; dz /= l; double run = l - 5.6;
            for (double u = 0; u <= run; u += .3) {
                double k = u / run, top = 20 + 12 * Math.sqrt(1 - (1 - k) * (1 - k)); int thick = k < .12 ? 7 : k < .3 ? 4 : 3;
                for (double w = -.5; w <= .5; w += 1) { int x = (int) Math.floor(px + dx * u - dz * w * .9), z = (int) Math.floor(pz + dz * u + dx * w * .9); for (int t = 0; t < thick; t++) { int y = (int) Math.round(top) - t; if (y > 33) continue; air(v, x, F + y, z, t == thick - 1 ? (int) (u / .3) % 14 < 3 ? "lamp_warm" : "panel_reactor" : t == 0 ? "titanium_panel" : "titanium_tile"); } }
            }
        }
        // upper storey between the piers: a cornice at the window transom with cold columns standing on it
        v.cells((x, z) -> {
            int rim = Frame.rim(x, z); if (rim > 2) return null; int k = Math.floorMod(x + z, 6);
            air(v, x, F + 17, z, rim == 1 ? "titanium_panel" : "panel_reactor"); if (rim == 2 && k == 3) air(v, x, F + 16, z, "strip_reactor[axis=" + (Math.abs(x) > Math.abs(z - CZ) ? "z" : "x") + "]");
            if (rim == 1 && k == 0 && x % 2 == 0) { air(v, x, F + 18, z, "tank_cap"); for (int y = 19; y < 24; y++) air(v, x, F + y, z, "tank_reactor"); air(v, x, F + 24, z, "tank_top"); for (int y = 25; y < 33; y++) air(v, x, F + y, z, "pipe_reactor"); }
            return null;
        });
    }
    private static void pillar(View v, int x, int z) { v.put(x, F, z, "titanium"); for (int y = 1; y < 5; y++) if (v.free(x, F + y, z)) v.set(x, F + y, z, y == 4 ? "panel_reactor" : y == 1 ? "titanium_panel" : "strip_reactor"); }

    // ------------------------------------------------------------------ places round the ring
    /** North-east: risers along the cut corner, the leaking valve on the pier, a lead screen that hides the bay from the entrance. */
    private static void header(View v) {
        for (int i = 0; i < 6; i++) { int x = 11 + i, z = 84 + i; if (!room(v, x, z) || !v.free(x, F, z) || v.d.reserved.contains(Deck.key(x, 0, z))) continue; v.put(x, z, i % 2 == 0 ? "greeble" : "titanium_panel"); v.put(x, F + 1, z, i % 2 == 0 ? "screen_reactor" : "greeble"); for (int y = 2; y < 16; y++) air(v, x, F + y, z, y % 6 == 4 ? "greeble" : "pipe_reactor"); }
        stack(v, 16, 93, "greeble", "pipe_reactor", "greeble", "pipe_reactor", "pipe_reactor", "greeble"); stack(v, 17, 93, "titanium_panel", "screen_reactor", "greeble"); stack(v, 18, 93, "greeble", "pipe_reactor", "greeble");
        v.screen(10, 87, 10, 90, 3); v.set(10, F + 1, 88, "screen_reactor"); v.set(10, F + 1, 89, "screen_reactor");
        v.put(15, 91, at("locker_low", "west")); v.weapon(15, F + 1, 91); v.put(15, 90, "crate"); v.prop(15, F + 1, 90); v.put(17, 90, "barrel"); v.prop(17, F + 1, 90); v.put(16, 90, "crate"); v.put(16, F + 1, 90, "crate");
        for (int z = 101; z <= 103; z++) { v.put(21, z, at("rack_reactor", "west")); v.put(21, F + 1, z, z == 102 ? "screen_reactor" : at("rack_reactor", "west")); v.put(21, F + 2, z, "titanium_panel"); } v.put(21, 104, at("drawers", "west")); v.weapon(21, F + 1, 104); v.put(21, 105, at("drawers", "west")); v.prop(21, F + 1, 105);
        for (int s = -1; s <= 1; s += 2) for (int z : new int[]{86, 92}) { stack(v, s * 5, z, "titanium", "screen_reactor", "strip_reactor", "panel_reactor", "lamp_warm"); v.put(s * 5, z + 1, "planter_titanium"); v.put(s * 5, F + 1, z + 1, "leaves_magenta"); }
        v.divider(16, 101, 16, 105); for (int z = 102; z <= 104; z++) v.put(17, z, at("bench", "east"));
    }
    /** North-west: transport casks in two rows, the test place on the west wall. */
    private static void casks(View v) {
        for (int[] c : new int[][]{{-12, 85}, {-14, 87}, {-16, 89}, {-12, 88}, {-14, 90}, {-10, 86}}) if (v.free(c[0], F, c[1])) { stack(v, c[0], c[1], "tank_cap", "tank_reactor", "tank_reactor", "tank_top"); v.set(c[0], F + 4, c[1], "titanium_slab"); }
        v.put(-13, 86, "greeble"); v.put(-13, F + 1, 86, "pipe_reactor"); v.put(-13, F + 2, 86, "greeble"); v.put(-15, 88, "titanium_panel"); v.put(-15, F + 1, 88, "screen_reactor"); v.put(-15, F + 2, 88, "greeble");
        v.screen(-10, 87, -10, 90, 3); v.set(-10, F + 1, 88, "screen_reactor"); v.set(-10, F + 1, 89, "screen_reactor");
        v.put(-20, 93, "crate"); v.prop(-20, F + 1, 93); v.put(-19, 93, at("locker_low", "south")); v.weapon(-19, F + 1, 93); v.put(-19, 97, "crate"); v.put(-19, F + 1, 97, "crate"); v.prop(-19, F + 2, 97); v.put(-20, 97, at("drawers", "east")); v.prop(-20, F + 1, 97); v.put(-20, 94, at("drawers", "east")); v.prop(-20, F + 1, 94); v.onWall(-22, F + 2, 96, "monitor_reactor");
        v.put(-15, 92, "barrel"); v.prop(-15, F + 1, 92); v.put(-22, 105, at("locker_low", "east")); v.weapon(-22, F + 1, 105); v.put(-22, 106, at("rack_reactor", "east")); v.put(-22, 107, at("rack_reactor", "east")); v.put(-22, F + 1, 106, at("rack_reactor", "east")); v.put(-22, F + 1, 107, "greeble"); lockers(v, -22, 108, -22, 110, "east");
        v.divider(-16, 105, -16, 108); 
    }
    /** South-east: exchangers in a double row, the pump, and the channel that feeds them from the moat. */
    private static void coolant(View v) {
        for (int[] c : new int[][]{{20, 115}, {15, 120}, {13, 122}, {15, 115}, {12, 118}}) if (v.free(c[0], F, c[1])) PrimeEast.vessel(v, c[0], c[1], 7, "pipe_reactor");
        for (int x = 13; x <= 14; x++) for (int z = 112; z <= 113; z++) { v.put(x, z, "titanium_panel"); v.put(x, F + 1, z, x == 13 && z == 112 ? "screen_reactor" : "greeble"); v.put(x, F + 2, z, z == 112 ? "tank_cap" : "titanium_slab"); } v.put(13, F + 3, 112, "pipe_reactor"); v.put(14, F + 3, 112, "pipe_alu"); v.up(13, F + 4, 112, "pipe_reactor"); v.up(14, F + 4, 112, "pipe_alu");
        v.put(14, 119, "greeble"); v.put(14, F + 1, 119, "pipe_reactor"); v.put(14, F + 2, 119, "greeble"); v.put(13, 115, "titanium_panel"); v.weapon(13, F + 1, 115); v.put(14, 115, "greeble"); v.put(14, F + 1, 115, "screen_reactor");
        v.put(21, 111, "crate"); v.prop(21, F + 1, 111); v.put(20, 114, "barrel"); v.prop(20, F + 1, 114); v.put(21, 107, "crate"); v.put(21, F + 1, 107, "crate"); v.prop(21, F + 2, 107); v.put(21, 106, "barrel"); v.prop(21, F + 1, 106); v.put(16, 118, "crate"); v.prop(16, F + 1, 118);
    }
    /** South: the control room under the balcony. Two rows of desks look at the core, the main desk turns its back on it. */
    private static void control(View v) {
        for (int s = -1; s <= 1; s += 2) {
            for (int x = 3; x <= 6; x++) { int X = s * x; v.put(X, 119, at("counter_reactor", "north")); if (x % 2 == 1) v.prop(X, F + 1, 119); else v.put(X, F + 1, 119, at("monitor_reactor", "south")); } v.put(s * 4, 120, at("chair", "north")); v.put(s * 6, 120, at("chair", "north")); v.put(s * 7, 119, at("drawers", "north")); v.weapon(s * 7, F + 1, 119);
            for (int x = 3; x <= 7; x++) { v.put(s * x, 125, at("rack_reactor", "north")); v.put(s * x, F + 1, 125, x % 2 == 0 ? "screen_reactor" : at("rack_reactor", "north")); v.put(s * x, F + 2, 125, "titanium_panel"); }
            v.put(s * 2, 125, at("locker_low", "north")); v.prop(s * 2, F + 1, 125); v.put(s * 7, 123, at("console_reactor", s < 0 ? "east" : "west")); v.put(s * 7, 122, at("console_reactor", s < 0 ? "east" : "west"));
        }
        v.put(1, 122, "greeble"); v.put(1, F + 1, 122, "pipe_reactor"); v.put(-2, 122, at("drawers", "north")); v.prop(-2, F + 1, 122);
        v.put(9, 121, at("bench", "west")); v.put(9, 120, at("bench", "west"));
        lockers(v, -10, 119, -10, 121, "east");
    }
    /** South-west: the glass-walled fuel pool beside the tunnel stair, with its own rods under a gantry. */
    private static void pool(View v) {
        for (int x = -21; x <= -17; x++) for (int z = 111; z <= 115; z++) { if (!room(v, x, z)) continue; boolean e = x == -21 || x == -17 || z == 111 || z == 115, c = (x == -21 || x == -17) && (z == 111 || z == 115); v.put(x, z, c ? "titanium" : e ? "glass_reactor" : "coolant"); if (c) for (int y = 1; y < 8; y++) v.put(x, F + y, z, y == 7 ? "panel_reactor" : y < 5 ? "strip_reactor" : "titanium_rib"); }
        v.machine(-19, F + 3, 113, "rods"); for (int z = 112; z <= 114; z++) for (int x : new int[]{-21, -17}) air(v, x, F + 7, z, "titanium_rib[axis=z]"); for (int x = -20; x <= -18; x++) for (int z : new int[]{111, 115}) air(v, x, F + 7, z, "titanium_rib[axis=x]");
        v.put(-13, 114, "crate"); v.weapon(-13, F + 1, 114); v.put(-14, 114, "crate"); v.put(-14, F + 1, 114, "crate"); v.put(-14, 115, "barrel"); v.prop(-14, F + 1, 115); v.shelf(-13, F, 118, "east", true); v.shelf(-13, F + 1, 118, "east", false); v.shelf(-13, F, 119, "east", false); v.shelf(-13, F + 1, 119, "east", false); v.put(-14, 119, "titanium_panel"); v.put(-14, 118, "titanium_panel"); v.put(-14, F + 1, 119, "greeble"); v.put(-14, F + 1, 118, "greeble"); v.put(-12, 121, "crate"); v.prop(-12, F + 1, 121); v.put(-12, 122, "barrel");
    }
    /** The balcony under the south window: the supervisor's bench, a chart table and planters of warm lamps. */
    private static void balcony(View v) {
        for (int x = -2; x <= 2; x++) v.put(x, UP, 121, at("console_reactor", "south")); v.put(0, UP, 122, at("throne", "north")); v.put(-3, UP, 121, at("drawers", "south")); v.weapon(-3, UP + 1, 121); v.put(3, UP, 121, at("drawers", "south")); v.prop(3, UP + 1, 121);
        for (int s = -1; s <= 1; s += 2) { v.put(s * 7, UP, 121, "table_low"); v.prop(s * 7, UP + .5, 121); v.put(s * 7, UP, 122, "table_low"); v.prop(s * 7, UP + .5, 122); v.put(s * 8, UP, 121, at("bench", s < 0 ? "east" : "west")); v.put(s * 8, UP, 122, at("bench", s < 0 ? "east" : "west")); v.put(s * 5, UP, 125, at("rack_reactor", "north")); v.put(s * 5, UP + 1, 125, "screen_reactor"); v.put(s * 4, UP, 125, at("locker_low", "north")); v.prop(s * 4, UP + 1, 125); }
    }

    // ------------------------------------------------------------------ surfaces
    private static void overhead(View v) {
        skin(v, (a, y) -> y == 1 ? "titanium_panel" : y == 8 || y == 26 ? "panel_reactor" : a == 1 || a == 5 ? "titanium_rib" : a == 0 ? y > 8 && y < 16 ? "strip_reactor" : null : y > 8 ? "titanium_tile" : a == 3 ? "titanium_panel" : null);
        straps(v, true, 99, 103, -20, -15); straps(v, true, 95, 99, 20, 15);
        v.cells((x, z) -> { if (Frame.rim(x, z) != 1 || z < 85) return null; int k = Math.floorMod(x + z, 6); if (k == 0 && !v.d.sealed(x, F + 9, z)) for (int y = 9; y < 16; y++) if (y != 12) air(v, x, F + y, z, "titanium_rib"); return null; });
        for (int[] b : new int[][]{{-22, 97}, {-22, 111}, {21, 106}, {21, 112}}) v.banner(b[0], F + 7, b[1]);
        v.ceiling(F + 34, (x, z) -> { double r = off(x, z); if (r < 6.6) return r < 4 ? "reactor_core" : "titanium_panel"; double a = Math.toDegrees(Math.atan2(z - CZ, x - CX)); boolean ray = Math.abs(Math.floorMod((int) Math.round(a) + 11, 23) - 11) < 2 && r > 8; return r < 8 ? "inlay_reactor" : Math.abs(r - 13.5) < .6 ? "inlay_reactor" : ray ? "lamp_warm" : r > 13.5 ? "titanium_tile" : "titanium_panel"; });
    }
    private static void floor(View v) {
        // the moat: coolant under a grating, all the way round the vanes
        v.cells((x, z) -> { double r = off(x, z); if (r > 5.6 && r < 6.7) { v.set(x, F - 1, z, Math.abs(x) < 2 && z < CZ ? "titanium_tile" : "catwalk"); v.set(x, F - 2, z, "coolant"); } return null; });
        for (int x = 7; x <= 12; x++) for (int z = 105; z <= 106; z++) { v.set(x, F - 1, z, "catwalk"); v.set(x, F - 2, z, "coolant"); }
        v.floors((x, z) -> {
            double r = off(x, z); if (r < 4.4) return "floor2_reactor"; if (r < 5.6) return "hazard"; if (r < 7.6) return "titanium_tile"; if (r > 10.9 && r < 12) return Math.floorMod(x + z, 2) == 0 ? "inlay_reactor" : "titanium_tile";
            if (z < 94 && Math.abs(x) < 7) return Math.abs(x) == 6 || Math.abs(x) == 5 && z % 4 == 0 ? "inlay_reactor" : Math.abs(x) == 4 ? "titanium_tile" : Math.floorMod(z + Math.abs(x), 5) == 0 ? "floor2_reactor" : null;
            if (r < 11) return Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z - CZ, x - CX)) / 15), 2) == 0 ? "floor2_reactor" : "titanium_tile";
            if (z > 117) return (x + z) % 2 == 0 ? "rubber" : "titanium_tile"; if (in(x, z, 12, 93, 15, 93)) return "titanium_tile"; if (in(x, z, 11, 92, 15, 94)) return "hazard"; if (x < -12 && z > 109 && z < 117) return "titanium_tile";
            int d8 = Math.floorMod((int) Math.round(Math.toDegrees(Math.atan2(z - CZ, x - CX))), 45); return r > 16.5 && r < 17.5 ? "inlay_reactor" : Math.floorMod(x * 3 + z * 5, 11) == 0 || d8 < 3 ? "floor2_reactor" : null;
        });
    }
}
