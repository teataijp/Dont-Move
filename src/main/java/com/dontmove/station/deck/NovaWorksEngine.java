package com.dontmove.station.deck;

import static com.dontmove.station.deck.NovaWorks.*;
import static com.dontmove.station.deck.PrimeEast.air;
import static com.dontmove.station.deck.PrimeEast.at;
import static com.dontmove.station.deck.PrimeEast.hang;
import static com.dontmove.station.deck.PrimeEast.in;
import static com.dontmove.station.deck.PrimeEast.line;
import static com.dontmove.station.deck.PrimeEast.lockers;
import static com.dontmove.station.deck.PrimeEast.room;
import static com.dontmove.station.deck.PrimeEast.stack;

/**
 * Engineering, x 42..65, z -47..-3: one drive train read from north to south. The great turbine breathes in from the walk, the gear
 * wall takes its power through a shaft over the gauge court, and all of it ends in the dynamo, an upright machine twelve blocks high
 * that turns over the heads of whoever walks round its foot. In the west, out of its sight: the small turbine that blows north, and the
 * fitting shop. Behind the dynamo stands the superintendent's tower: switch cabin below, lit offices above that nobody can enter.
 */
final class NovaWorksEngine {
    private NovaWorksEngine() {}
    /** Middle of the dynamo's foot. */
    private static final int DX = 60, DZ = -12;

    static void build(View v) {
        tower(v); dynamo(v); gearwall(v); great(v); small(v); coils(v); ribs(v); mains(v);

        v.task("13/bench", 42, -21, "east"); v.task("13/blueprint", 42, -17, "east");
        v.task("03/terminal", 57, -4, "east"); v.task("03/panel", 64, -4, "west");
        v.task("12/gauge2", 64, -25, "west"); v.area(14, 51, -21);
        v.hazard("blades", Hazard.Kind.BLADES, new double[]{56.35, F, -32, 57, F + 3, -29}, new double[]{-.5, .3, 0}, 200, 0, 200, 0, 5);
        v.hazard("exhaust", Hazard.Kind.FAN, new double[]{43, F, -36, 46, F + 3, -31}, new double[]{0, .06, -.16}, 200, 30, 60, 40, 0);
        v.hazard("arc", Hazard.Kind.ARC, new double[]{58, F, -42, 59, F + 2.2, -40}, new double[]{0, .28, .4}, 120, 30, 30, 0, 3);

        shop(v); walk(v); north(v); gauges(v); court(v); cabin(v); skin(v); ceiling(v); floor(v);
    }

    // ------------------------------------------------------------------ the big pieces
    /** The office tower closes the south-east corner up to the roof. Its upper storeys are pictures behind glass. */
    private static void tower(View v) {
        for (int x = 56; x <= 65; x++) for (int z = -6; z <= -3; z++) {
            boolean n = z == -6, w = x == 56, post = n && (x == 56 || x == 61 || x == 65) || w && z == -3;
            for (int y = 0; y < 19; y++) {
                if (!v.free(x, F + y, z)) continue; boolean slab = y == 5 || y == 10 || y == 14;
                if (!n && !w) { if (slab) v.set(x, F + y, z, (x == 59 || x == 63) && z == -4 ? "lamp_warm" : "titanium_tile"); continue; }
                if (n && y < 4 && (x == 58 || x == 59 || x == 62 || x == 63)) continue;
                String s = post ? y == 0 ? "titanium" : y < 5 || y > 14 ? "titanium_panel" : "strip_engineering" : slab ? "panel_engineering" : y == 0 ? "titanium_panel" : y < 5 ? y == 4 ? "titanium_panel" : "glass_frost"
                        : y == 6 || y == 11 || y == 18 ? "titanium_panel" : y == 9 || y == 13 ? "titanium_tile" : "glass_clear";
                v.set(x, F + y, z, s);
            }
        }
        // somebody is still at work up there
        v.set(58, F + 6, -4, at("rack_engineering", "north")); v.set(57, F + 6, -3, at("locker", "north")); v.set(57, F + 7, -3, at("locker", "north")); for (int x = 59; x <= 60; x++) { v.set(x, F + 6, -5, at("console_engineering", "south")); v.set(x, F + 7, -3, "screen_engineering"); } v.set(60, F + 6, -4, at("chair", "north"));
        for (int x = 62; x <= 64; x++) { v.set(x, F + 6, -3, "shelf_dark[facing=north]"); v.set(x, F + 7, -3, "shelf_dark[facing=north]"); } v.set(64, F + 6, -5, "planter_titanium"); v.set(64, F + 7, -5, "leaves_amber"); v.set(62, F + 7, -4, null);
        v.set(58, F + 11, -5, "planter_titanium"); v.set(58, F + 12, -5, "leaves_amber"); for (int x = 59; x <= 62; x++) v.set(x, F + 12, -3, x % 2 == 0 ? "screen_engineering" : "panel_engineering"); v.set(63, F + 11, -5, "planter_titanium"); v.set(63, F + 12, -5, "leaves_amber");
        for (int x = 57; x <= 64; x += 3) { v.set(x, F + 15, -3, at("rack_engineering", "north")); v.set(x, F + 16, -3, "screen_engineering"); } v.set(60, F + 17, -4, "lamp_warm");
        v.banner(61, F + 9, -7);
    }

    /** Foot, shaft and crown of the dynamo. Everything that turns belongs to the machine. */
    private static void dynamo(View v) {
        v.disc(DX, DZ, 3.3, F, F, "titanium"); v.disc(DX, DZ, 2.3, F + 1, F + 1, "titanium_panel"); v.disc(DX, DZ, 2.3, F + 2, F + 2, "titanium_panel"); v.disc(DX, DZ, 2.3, F + 3, F + 3, "titanium_tile");
        for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) {
            double r = Math.hypot(i, j); if (r > 3.3) continue; int x = DX + i, z = DZ + j;
            if (r > 2.3) v.put(x, F + 1, z, "rail_metal"); else if (r > 1.9) for (int y = 1; y < 3; y++) v.set(x, F + y, z, (i + j & 1) != 0 ? y == 1 ? "strip_engineering" : "panel_engineering" : y == 1 ? "greeble" : "titanium_rib"); else if (r > 1.2) v.set(x, F + 3, z, "panel_engineering");
        }
        for (int[] c : new int[][]{{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}}) for (int y = 4; y < 19; y++) v.put(DX + c[0], F + y, DZ + c[1], y % 4 == 0 ? "panel_engineering" : c[0] == 0 && c[1] == 0 || y > 8 && y < 12 ? "strip_engineering" : "titanium_rib");
        v.machine(DX, F + 10, DZ, "dynamo");
        for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) { double r = Math.hypot(i, j); if (r > 4.3 || r < 1.3) continue; int x = DX + i, z = DZ + j; if (r > 3.3) air(v, x, F + 18, z, "strip_engineering[axis=" + (Math.abs(i) > Math.abs(j) ? "z" : "x") + "]"); else { v.set(x, F + 18, z, "titanium_panel"); if (r < 2.4) air(v, x, F + 17, z, "panel_engineering"); } }
        // collector arm from the hull: a stepped yoke that grips the upper wheel, and the busbars that leave it
        for (int z = DZ - 2; z <= DZ + 2; z++) for (int y = 6; y < 17; y++) { boolean e = Math.abs(z - DZ) == 2; if (e && (y < 8 || y > 14)) continue; air(v, 65, F + y, z, e ? "titanium_rib" : y == 6 || y == 16 ? "panel_engineering" : z == DZ ? "strip_engineering" : y % 3 == 0 ? "greeble" : "alu_panel"); }
        for (int z : new int[]{DZ - 3, DZ + 3}) for (int y = 9; y < 12; y++) air(v, 65, F + y, z, "pipe_alu");
    }

    /** The gear train in its recess, turned to the walk. Its shaft crosses the gauge court and drives the foot of the dynamo. */
    private static void gearwall(View v) {
        for (int z = -25; z <= -17; z++) for (int y = 0; y < 8; y++) {
            boolean side = z == -25 || z == -17;
            if (side) { for (int x = 56; x <= 58; x++) v.put(x, F + y, z, y == 0 ? "titanium" : y == 7 ? "panel_engineering" : x == 56 ? "strip_engineering" : x == 57 ? "titanium_panel" : y == 4 ? "strip_engineering" : "titanium_panel"); continue; }
            boolean bore = (z == -20 || z == -19) && (y == 4 || y == 5);
            v.put(58, F + y, z, bore ? "barrier" : y == 0 ? "titanium" : y == 7 ? "panel_engineering" : (y + z & 3) == 0 ? "greeble" : y == 3 ? "titanium_rib[axis=z]" : "titanium_tile");
            if (y == 7) { v.put(57, F + y, z, "titanium_panel"); v.put(56, F + y, z, z % 2 == 0 ? "lamp_warm" : "panel_engineering"); } else v.put(56, F + y, z, "barrier");
        }
        v.machine(56, F + 3, -21, "gears", "west");
        for (int z = -25; z <= -17; z++) if (!v.d.sealed(57, F + 8, z)) v.put(57, F + 8, z, z == -17 ? "greeble" : "pipe_engineering");
        // bevel box at the hull where the shaft arrives
        for (int z = -21; z <= -18; z++) for (int y = 0; y < 8; y++) if (y > 3 || z == -21 || z == -18) v.put(65, F + y, z, y == 0 ? "titanium" : y == 7 || y == 3 ? "panel_engineering" : z == -21 || z == -18 ? "titanium_rib" : y == 5 ? "greeble" : "titanium_panel");
        for (int y = 8; y < 15; y++) air(v, 65, F + y, -19, y == 11 ? "greeble" : "pipe_engineering");
    }

    /** The great turbine: a barrel seven wide and eight high that ends in the hull, its mouth on the walk, two stacks to the roof. */
    private static void great(View v) {
        int zc = -31, m = 56;
        for (int x = m; x <= 65; x++) for (int w = -3; w <= 3; w++) for (int y = 0; y < 8; y++) {
            int a = Math.abs(w), i = x - m; if (y == 7 && a > 1 || y == 6 && a > 2) continue; if (a < 3 && y < 6 && y > 0 && i > 1) continue; if (i == 0 && a < 2 && y > 0 && y < 4) continue;
            String s;
            if (i == 1 && a < 2 && y > 0 && y < 4) s = w == 0 && y == 2 ? "lamp_warm" : "greeble";
            else if (i == 0) s = a == 2 && y < 5 || y == 4 || y == 0 && a < 3 ? "panel_engineering" : y == 0 ? "titanium" : "titanium_panel";
            else if (y == 0) s = "titanium";
            else if (i == 1) s = "strip_engineering[axis=" + (y > 5 ? "z" : "y") + "]";
            else if (i == 5 || i == 6) s = i == 5 ? "panel_engineering" : "titanium_panel";
            else s = y == 3 && a == 3 ? "strip_engineering[axis=x]" : i % 3 == 0 ? "titanium_rib" : i % 3 == 1 ? "alu_panel" : y > 5 ? "alu_panel" : "alu";
            v.put(x, F + y, zc + w, s);
        }
        v.machine(m, F + 2, zc, "turbine", "west"); for (int w = -1; w <= 1; w++) for (int y = 1; y < 4; y++) if (v.free(m, F + y, zc + w)) v.set(m, F + y, zc + w, "barrier");
        // cowl over the intake: a hood of three steps
        for (int w = -3; w <= 3; w++) v.put(m - 1, F + (Math.abs(w) == 3 ? 5 : 6), zc + w, "titanium_stairs[facing=east,half=top]");
        for (int x = m; x <= 65; x++) if (x < 58 || x > 60) air(v, x, F + 8, zc, x == 57 || x == 61 ? "greeble" : "pipe_engineering");
        // stacks of different height and girth
        for (int x = 58; x <= 60; x++) for (int w = -1; w <= 1; w++) for (int y = 8; y < 19; y++) air(v, x, F + y, zc + w, y == 8 || y == 12 || y == 17 ? "panel_engineering" : x != 59 && w != 0 ? y % 5 == 0 ? "lamp_warm" : "titanium_rib" : y > 12 ? "titanium_panel" : "alu_panel");
        for (int w = 1; w <= 2; w++) for (int y = w == 2 ? 7 : 8; y < 15; y++) air(v, 64, F + y, zc + w, y == 14 ? "panel_engineering" : y == 11 ? "strip_engineering" : "alu_panel");
        for (int w = -3; w <= -2; w++) for (int x = 61; x <= 63; x++) air(v, x, F + 7 + (w == -3 ? -1 : 0), zc + w, w == -3 ? "pipe_alu" : x == 62 ? "greeble" : "pipe_alu");
    }

    /** The small turbine in the west bay. It blows north, against a blast wall. */
    private static void small(View v) {
        int xc = 44;
        for (int z = -31; z <= -24; z++) for (int w = -2; w <= 2; w++) for (int y = 0; y < 5; y++) {
            int a = Math.abs(w), i = z + 31; boolean inn = a < 2 && y > 0 && y < 4; if (i == 0 && inn || a == 2 && y == 4 && i != 0 || inn && i > 1 && z < -24) continue; boolean rim = i == 0 || i == 4;
            v.put(xc + w, F + y, z, i == 1 && inn ? w == 0 && y == 2 ? "lamp_warm" : "greeble" : y == 0 ? i == 0 && a < 2 ? "panel_engineering" : "titanium" : rim ? "panel_engineering" : z == -24 ? y == 2 && w == 0 ? "screen_engineering" : "greeble" : y == 2 && a == 2 ? "strip_engineering[axis=z]" : i % 2 == 0 ? "titanium_panel" : "alu_panel");
        }
        v.machine(xc, F + 2, -31, "turbine", "north"); for (int w = -1; w <= 1; w++) for (int y = 1; y < 4; y++) if (v.free(xc + w, F + y, -31)) v.set(xc + w, F + y, -31, "barrier");
        for (int z = -30; z <= -28; z++) v.put(xc, F + 5, z, z == -30 ? "greeble" : "pipe_engineering");
        for (int x = 43; x <= 45; x++) for (int z = -27; z <= -25; z++) for (int y = 5; y < 15; y++) { boolean c = x != 44 && z != -26; if (c && y > 6) continue; air(v, x, F + y, z, y == 5 || y == 6 ? "panel_engineering" : y == 9 ? "strip_engineering" : y == 14 ? "panel_engineering" : "alu_panel"); }
        for (int y = 15; y < 19; y++) air(v, 44, F + y, -26, "titanium_rib");
        // blast wall: ribbed, scorched, with warning lamps
        for (int x = 43; x <= 47; x++) for (int y = 0; y < 4; y++) v.put(x, F + y, -38, y == 0 ? "titanium" : x == 43 || x == 47 ? y == 3 ? "lamp_warm" : "strip_engineering" : y == 3 ? "hazard" : x % 2 == 0 ? "titanium_rib" : "greeble");
    }

    /** The coil yard in the cut corner: a live arc between two posts, under one tall storage coil and a short one. */
    private static void coils(View v) {
        for (int x : new int[]{57, 59}) { stack(v, x, -42, "greeble", "pipe_alu", "lamp_warm"); stack(v, x, -41, "titanium_panel", "pipe_alu", "greeble"); }
        coil(v, 61, -37, 2, 12); coil(v, 55, -45, 1, 6);
        for (int[] c : new int[][]{{56, -38}, {60, -41}, {56, -36}}) stack(v, c[0], c[1], "titanium", "alu_panel", "strip_engineering", "alu_panel", "lamp_warm");
    }
    private static void coil(View v, int x, int z, int r, int h) {
        for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) {
            if (!room(v, x + i, z + j)) continue; int m = Math.max(Math.abs(i), Math.abs(j)); boolean mid = m == 0, corner = r > 1 && Math.abs(i) == r && Math.abs(j) == r;
            for (int y = 0; y < h; y++) {
                int reach = y == 0 || y == h - 1 ? r : y == 1 && r > 1 ? 1 : y > h * 2 / 3 ? y % 2 == 1 ? r : 0 : y % 2 == 0 ? 1 : 0; if (m > reach || corner) continue;
                air(v, x + i, F + y, z + j, mid ? "strip_engineering" : y == 0 ? "titanium" : y == 1 ? "panel_engineering" : y > h * 2 / 3 ? "alu" : y % 4 == 2 ? "titanium_panel" : "alu_panel");
            }
        }
        air(v, x, F + h, z, "titanium_rib"); air(v, x, F + h + 1, z, "lamp_warm"); for (int y = h + 2; y < 19; y++) air(v, x, F + y, z, "pipe_alu");
    }

    /** Half arches that spring from the west wall and die in the eastern ceiling: the hall leans towards its machine. */
    private static void ribs(View v) {
        int[] at = {-39, -34, -28, -20, -16, -4};
        for (int k = 0; k < at.length; k++) for (int x = 42; x <= 65; x++) {
            int z = at[k]; if (!room(v, x, z) || x > 55 && z > -7) continue; double u = (x - 42) / 23.0; int low = (int) Math.round(18 - 7.4 * Math.pow(1 - u, 2.6)); if (x == 42) low = 8;
            for (int y = low; y < 19; y++) air(v, x, F + y, z, y == low ? k % 2 == 0 && x > 42 ? "strip_engineering[axis=x]" : "panel_engineering" : y == low + 1 || x == 42 ? "titanium_panel" : x % 4 == 0 ? "titanium_rib" : "titanium_tile");
        }
    }
    /** The steam main joins both turbines above the ducts and runs on to the crown of the dynamo. */
    private static void mains(View v) {
        conduit(v, 46, 14, -26, 62, -26, "titanium_rib", "strip_engineering", 5);
        for (int k = -1; k <= 1; k++) for (int j = -1; j <= 1; j++) for (int i = 0; i < 2; i++) if (k == 0 || j == 0) { air(v, 63 + i, F + 14 + k, -26 + j, "panel_engineering"); air(v, 45 - i, F + 14 + k, -26 + j, "panel_engineering"); }
        for (int z = -29; z <= -25; z++) air(v, 64, F + 13, z, "titanium_rib[axis=z]"); for (int z = -24; z <= -17; z++) air(v, 63, F + 14, z, z % 4 == 0 ? "greeble" : "pipe_engineering");
        for (int x : new int[]{49, 57}) hang(v, x, F + 16, -26);
        // hoops that carry the trunk duct, and cables beside it
        for (int z : new int[]{-46, -33, -29, -18}) { for (int x = 50; x <= 54; x++) air(v, x, F + 7, z, x == 50 || x == 54 ? "greeble" : "titanium_rib[axis=x]"); for (int x : new int[]{50, 54}) hang(v, x, F + 12, z); }
        for (int x : new int[]{45, 48}) { for (int z = -14; z <= -10; z++) air(v, x, F + 7, z, z == -14 || z == -10 ? "greeble" : "titanium_rib[axis=z]"); for (int z : new int[]{-14, -10}) hang(v, x, F + 12, z); }
        for (int z = -37; z <= -15; z++) { air(v, 49, F + 9, z, "pipe_engineering"); air(v, 49, F + 10, z, "cable"); }
        for (int z = -36; z <= -27; z++) air(v, 55, F + 10, z, "pipe_alu");
    }

    // ------------------------------------------------------------------ places on the floor
    /** Fitting shop behind the main door: both benches at the hull side, tool racks towards the walk, three ways out. */
    private static void shop(View v) {
        for (int x = 43; x <= 48; x++) for (int y = 0; y < 5; y++) v.put(x, F + y, -14, y == 0 ? "titanium" : x == 48 ? y < 4 ? "strip_engineering" : "panel_engineering" : y == 4 ? "panel_engineering" : y == 2 && x % 2 == 0 ? "screen_engineering" : y == 3 ? "titanium_rib[axis=x]" : "titanium_panel");
        for (int[] s : new int[][]{{-22, -20}, {-17, -15}}) for (int z = s[0]; z <= s[1]; z++) { boolean e = z == s[0] && z == -22 || z == s[1] && z == -15 || z == -20 || z == -17; v.put(48, z, e ? "titanium" : at("rack_engineering", "east")); v.put(48, F + 1, z, e ? "strip_engineering" : "screen_engineering"); v.put(48, F + 2, z, e ? "strip_engineering" : "partition"); v.put(48, F + 3, z, e ? "panel_engineering" : "titanium_panel"); }
        v.shelf(42, F, -19, "east", true); v.shelf(42, F + 1, -19, "east", false); v.shelf(42, F, -18, "east", false); v.shelf(42, F + 1, -18, "east", true);
        v.put(42, -22, at("drawers", "east")); v.prop(42, F + 1, -22); v.onWall(42, F + 2, -22, "monitor_engineering"); v.put(42, -15, at("drawers", "east")); v.weapon(42, F + 1, -15);
        v.counter(44, -15, 46, -15, "north", 2); v.put(45, F + 1, -15, "lantern"); v.put(47, -15, at("locker_low", "north")); v.prop(47, F + 1, -15);
        v.put(47, -21, at("bench", "west")); v.put(47, -22, at("bench", "west")); v.put(47, -17, "stool_dark");
        // an opened motor on the island bench between the two work places
        v.counter(44, -19, 45, -19, "north", 1); v.counter(44, -18, 45, -18, "south", 0); v.put(44, F + 1, -18, "greeble"); v.put(45, F + 1, -18, "pipe_alu"); v.put(44, F + 2, -18, "titanium_slab");
        lamp(v, 45, F + 6, -20); lamp(v, 45, F + 6, -17);
        // stock behind the small turbine
        for (int x = 42; x <= 43; x++) { v.shelf(x, F, -23, "south", false); v.shelf(x, F + 1, -23, "south", x == 43); }
    }
    /** The walk under the trunk duct: a switchboard set across it on the diagonal, a relay kiosk, and a bench of plants. */
    private static void walk(View v) {
        for (int i = 0; i < 5; i++) {
            int x = 49 + i, z = -28 + i; boolean end = i == 0 || i == 4;
            stack(v, x, z, end ? "titanium" : i == 2 ? "greeble" : at("rack_engineering", "north"), end ? "strip_engineering" : "screen_engineering", end ? "strip_engineering" : i == 2 ? "screen_engineering" : "greeble", end ? "strip_engineering" : "titanium_panel"); if (end) for (int y = 4; y < 7; y++) v.put(x, F + y, z, y == 6 ? "panel_engineering" : "titanium_rib");
            if (i < 4) { v.put(x + 1, z, i == 1 ? at("drawers", "north") : at("locker_low", "north")); if (i == 1) v.weapon(x + 1, F + 1, z); else v.prop(x + 1, F + 1, z); }
        }
        for (int x = 50; x <= 54; x++) { boolean end = x == 50 || x == 54; for (int y = 0; y < 8; y++) if (end || y < 3) v.put(x, F + y, -16, y == 0 ? "titanium" : end ? y == 7 ? "panel_engineering" : y < 5 ? "strip_engineering" : "titanium_rib" : y == 1 ? x == 52 ? "greeble" : "screen_engineering" : "titanium_panel"); }
        v.put(51, -17, at("console_engineering", "north")); v.put(52, -17, at("console_engineering", "north")); v.prop(51, F + .7, -16.62); v.put(53, -17, at("drawers", "north")); v.weapon(53, F + 1, -17);
        v.put(51, -15, at("bench", "south")); v.put(52, -15, at("bench", "south")); v.put(53, -15, "planter_titanium"); v.put(53, F + 1, -15, "leaves_amber");
        // spare blades for the great turbine, stood on end beside its mouth
        crates(v, 54, -35, 1, false); crates(v, 55, -35, 2, true); v.put(54, -36, "barrel");
        for (int z = -35; z <= -33; z++) { v.put(49, z, z == -34 ? "greeble" : "titanium_panel"); v.put(49, F + 1, z, z == -34 ? "titanium_slab" : "alu_panel"); } v.put(48, -34, at("locker_low", "west")); v.prop(48, F + 1, -34);
    }
    /** North bay between the signal bridge and the coils: load dispatch along the wall, lockers behind the blast wall. */
    private static void north(View v) {
        for (int x = 46; x <= 50; x++) { v.put(x, -47, at("console_engineering", "south")); if (x % 2 == 0) v.prop(x, F + .7, -47.38); if (x < 50) v.onWall(x, F + 2, -47, "monitor_engineering"); } v.put(48, -45, at("chair", "north")); 
        low(v, 45, -47, "south", true); unit(v, 51, -47, "south"); v.put(52, -47, at("drawers", "south")); v.prop(52, F + 1, -47); v.put(44, -47, "crate"); v.put(44, F + 1, -47, "crate"); v.put(43, -47, "barrel"); v.prop(43, F + 1, -47);
        lockers(v, 42, -39, 42, -37, "east"); v.put(43, -37, at("bench", "north")); 
        // screen between the bridge and the walk: planters with frosted glass, off the axis of the door
        v.divider(48, -43, 48, -40); v.put(49, -42, at("bench", "east")); v.put(49, -41, at("bench", "east"));
        low(v, 57, -44, "south", true); barrel(v, 62, -40); crates(v, 57, -35, 1, false); v.put(58, -35, "crate"); v.put(58, F + 1, -35, "crate");
    }
    /** Behind the gear wall: the gauge place, a capacitor bank, and the shaft turning overhead. */
    private static void gauges(View v) {
        for (int z = -23; z <= -21; z++) { v.put(59, z, at("rack_engineering", "east")); v.put(59, F + 1, z, z == -22 ? "screen_engineering" : at("rack_engineering", "east")); v.put(59, F + 2, z, z == -22 ? "titanium_panel" : "greeble"); }
        low(v, 59, -20, "east", true); v.put(59, -19, at("drawers", "east")); v.prop(59, F + 1, -19);
        stack(v, 65, -27, "titanium_panel", "screen_engineering", "greeble"); stack(v, 64, -27, "greeble", "pipe_engineering", "pipe_engineering", "greeble"); stack(v, 65, -26, "greeble", "pipe_engineering", "greeble"); v.put(65, -23, at("drawers", "west")); v.prop(65, F + 1, -23); v.put(65, -22, "barrel"); v.prop(65, F + 1, -22);
        v.put(62, -18, "stool_dark"); v.put(61, -18, "table_low"); v.prop(61, F + .5, -18);
        stack(v, 61, -21, "titanium", "screen_engineering", "greeble", "panel_engineering"); stack(v, 62, -21, "titanium_panel", "greeble", "titanium_slab"); v.put(61, -20, at("bench", "south")); v.put(62, -20, at("bench", "south"));
        lamp(v, 63, F + 6, -22);
    }
    /** South end: what one passes between the boulevard, the laboratory and the dynamo. */
    private static void court(View v) {
        lockers(v, 42, -5, 42, -3, "east"); v.put(43, -3, at("bench", "north")); low(v, 44, -3, "north", true);
        v.divider(45, -6, 48, -6); v.put(46, -7, "planter_titanium"); v.put(46, F + 1, -7, "leaves_amber"); v.put(47, -7, at("bench", "north"));
        v.put(53, -3, at("console_engineering", "north")); v.put(54, -3, at("console_engineering", "north")); v.prop(53, F + .7, -2.62); v.onWall(53, F + 2, -3, "monitor_engineering"); v.onWall(54, F + 2, -3, "monitor_engineering"); v.put(55, -3, at("drawers", "north")); v.weapon(55, F + 1, -3);
        for (int z : new int[]{-11, -10}) { v.put(56, z, z == -11 ? "greeble" : at("console_engineering", "west")); } v.prop(56.38, F + .7, -10); v.put(56, F + 1, -11, "screen_engineering"); v.put(56, F + 2, -11, "titanium_slab");
        crates(v, 65, -16, 1, false); v.put(65, -15, "crate"); v.put(65, F + 1, -15, "crate"); v.put(65, -9, "barrel"); v.prop(65, F + 1, -9); low(v, 65, -8, "west", true); v.put(65, -14, at("bench", "west")); v.put(65, -13, at("bench", "west"));
        crates(v, 43, -13, 1, false); 
    }
    private static void cabin(View v) {
        v.put(61, -3, at("rack_engineering", "north")); v.put(61, F + 1, -3, "screen_engineering"); v.put(61, F + 2, -3, "titanium_panel"); 
        v.shelf(57, F, -5, "east", true); v.shelf(57, F + 1, -5, "east", false); v.put(65, -5, at("drawers", "west")); v.prop(65, F + 1, -5); v.put(60, -5, at("locker_low", "south")); v.prop(60, F + 1, -5); v.put(61, -5, at("console_engineering", "south"));
    }

    // ------------------------------------------------------------------ surfaces
    private static void skin(View v) {
        PrimeEast.skin(v, (a, y) -> y == 1 ? "titanium_panel" : y == 8 || y == 17 ? "panel_engineering" : a == 1 || a == 5 ? "titanium_rib" : a == 3 && y < 4 ? "titanium_tile" : y > 11 ? "titanium_tile" : null);
        v.cells((x, z) -> { if (Frame.rim(x, z) != 1 || x > 55 && z > -7) return null; int k = Math.floorMod(x + z, 6); air(v, x, F + 9, z, k == 0 ? "greeble" : "pipe_engineering"); if (k == 0) air(v, x, F + 10, z, "cable"); return null; });
        v.banner(42, F + 7, -3); v.banner(53, F + 7, -47);
    }
    private static void ceiling(View v) {
        // two lamp lines that converge on the crown of the dynamo, in a dark field
        v.ceiling(F + 19, (x, z) -> {
            if (Frame.rim(x, z) < 3 || x > 55 && z > -7) return null; double r = Math.hypot(x - DX, z - DZ); if (r < 5.3) return r > 4.4 ? "lamp_warm" : "titanium_panel";
            double a = 47 + (z + 47) * .30, b = 58 + (z + 47) * .02; return z < DZ - 4 && (Math.abs(x - a) < .8 || Math.abs(x - b) < .6) ? "lamp_warm" : z < DZ - 4 && Math.abs(x - a) < 1.8 ? "inlay_engineering" : r > 7 && r < 8 ? "inlay_engineering" : (x + z) % 5 == 0 ? "titanium_panel" : "titanium_tile";
        });
    }
    private static void floor(View v) {
        // the power line under a grating, from the small turbine down the walk to the kiosk
        for (int z = -36; z <= -23; z++) { v.set(47, F - 1, z, "catwalk"); v.set(47, F - 2, z, z % 4 == 0 ? "lamp_warm" : "pipe_engineering"); v.set(47, F - 3, z, "hull_dark"); for (int x : new int[]{46, 48}) v.set(x, F - 2, z, "titanium_tile"); }
        v.floors((x, z) -> {
            double r = Math.hypot(x - DX, z - DZ); if (r < 3.4) return null; if (r < 4.5) return "hazard"; if (r < 5.3 && z < -7) return "titanium_tile"; if (z > -7 && x > 55) return (x + z) % 2 == 0 ? "titanium_tile" : "rubber";
            // from the boulevard door a broad lit road runs to the machine
            if (x < 56 && x > 43) { double e = z + 9.5 + (x - 43) * .16; if (Math.abs(e) < 1.6) return Math.floorMod(x, 4) < 2 ? "floor2_engineering" : "titanium_tile"; if (Math.abs(e) < 2.6) return "inlay_engineering"; }
            if (x == 55 && z >= -34 && z <= -28 || x == 54 && z >= -33 && z <= -29) return "hazard"; if (in(x, z, 43, -36, 45, -32)) return "titanium_tile"; if (in(x, z, 42, -37, 46, -32)) return "hazard";
            if (in(x, z, 57, -43, 59, -39)) return x == 58 && z < -39 ? "hotplate" : "hazard"; if (x > 53 && z < -34) return (x + z) % 2 == 0 ? "rubber" : "titanium_tile";
            if (in(x, z, 42, -23, 47, -14)) return (x + z) % 2 == 0 ? "titanium_tile" : "rubber"; if (x > 58 && z > -28 && z < -16) return (x + z) % 2 == 0 ? "titanium_tile" : "floor2_engineering";
            // a second line follows the diagonal of the switchboard through the walk
            int g = x - z; if (z < -15 && z > -40 && (g == 81 || g == 74) && x > 48 && x < 56) return "inlay_engineering"; return Math.floorMod(x * 5 + z * 3, 11) == 0 || Math.floorMod(x - z, 9) == 0 ? "floor2_engineering" : null;
        });
    }
}
