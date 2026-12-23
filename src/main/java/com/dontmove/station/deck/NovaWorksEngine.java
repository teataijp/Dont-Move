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

/** Engineering, x 42..65, z -47..-3: one long clear hall. The dynamo stands at its south end, the great turbine opens from the east wall, the small one lies along the west wall. */
final class NovaWorksEngine {
    private NovaWorksEngine() {}
    /** Middle of the dynamo's foot. */
    private static final int DX = 60, DZ = -12;

    static void build(View v) {
        dynamo(v); great(v); small(v); coils(v); ribs(v); mains(v);

        v.task("13/bench", 42, -21, "east"); v.task("13/blueprint", 42, -17, "east");
        v.task("03/terminal", 57, -4, "east"); v.task("03/panel", 64, -4, "west");
        v.task("12/gauge2", 64, -25, "west"); v.area(14, 51, -21);
        v.hazard("blades", Hazard.Kind.BLADES, new double[]{56.35, F, -32, 57, F + 3, -29}, new double[]{-.5, .3, 0}, 200, 0, 200, 0, 5);
        v.hazard("exhaust", Hazard.Kind.FAN, new double[]{43, F, -36, 46, F + 3, -31}, new double[]{0, .06, -.16}, 200, 30, 60, 40, 0);
        v.hazard("arc", Hazard.Kind.ARC, new double[]{58, F, -42, 59, F + 2.2, -40}, new double[]{0, .28, .4}, 120, 30, 30, 0, 3);

        NovaOpen.group(v, 48, -47, "cccm"); NovaOpen.group(v, 42, -19, "SCS"); NovaOpen.group(v, 42, -38, "lbl"); NovaOpen.group(v, 61, -3, "mDm"); NovaOpen.group(v, 65, -19, "CDr"); NovaOpen.group(v, 53, -3, "cCc"); NovaOpen.group(v, 44, -3, "lD"); NovaOpen.group(v, 61, -41, "xBx"); NovaOpen.group(v, 65, -8, "bC");
        skin(v); ceiling(v); floor(v);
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
    }

    /** The coil yard in the cut corner: a live arc between two posts, under one tall storage coil and a short one. */
    private static void coils(View v) {
        for (int x : new int[]{57, 59}) { stack(v, x, -42, "greeble", "pipe_alu", "lamp_warm"); stack(v, x, -41, "titanium_panel", "pipe_alu", "greeble"); }
    }

    /** Half arches that spring from the west wall and die in the eastern ceiling: the hall leans towards its machine. */
    private static void ribs(View v) {
        int[] at = {-39, -34, -28, -20, -16, -4};
        for (int k = 0; k < at.length; k++) for (int x = 42; x <= 65; x++) {
            int z = at[k]; if (!room(v, x, z)) continue; double u = (x - 42) / 23.0; int low = (int) Math.round(18 - 7.4 * Math.pow(1 - u, 2.6)); if (x == 42) low = 8;
            for (int y = low; y < 19; y++) air(v, x, F + y, z, y == low ? k % 2 == 0 && x > 42 ? "strip_engineering[axis=x]" : "panel_engineering" : y == low + 1 || x == 42 ? "titanium_panel" : x % 4 == 0 ? "titanium_rib" : "titanium_tile");
        }
    }
    /** The steam main joins both turbines above the ducts and runs on to the crown of the dynamo. */
    private static void mains(View v) {
        // hoops that carry the trunk duct, and cables beside it
        for (int z : new int[]{-46, -33, -29, -18}) { for (int x = 50; x <= 54; x++) air(v, x, F + 7, z, x == 50 || x == 54 ? "greeble" : "titanium_rib[axis=x]"); for (int x : new int[]{50, 54}) hang(v, x, F + 12, z); }
        for (int x : new int[]{45, 48}) { for (int z = -14; z <= -10; z++) air(v, x, F + 7, z, z == -14 || z == -10 ? "greeble" : "titanium_rib[axis=z]"); for (int z : new int[]{-14, -10}) hang(v, x, F + 12, z); }
    }


    // ------------------------------------------------------------------ surfaces
    private static void skin(View v) {
        PrimeEast.skin(v, (a, y) -> y == 1 ? "titanium_panel" : y == 8 || y == 17 ? "panel_engineering" : a == 1 || a == 5 ? "titanium_rib" : a == 3 && y < 4 ? "titanium_tile" : y > 11 ? "titanium_tile" : null);
        v.cells((x, z) -> { if (Frame.rim(x, z) != 1) return null; int k = Math.floorMod(x + z, 6); air(v, x, F + 9, z, k == 0 ? "greeble" : "pipe_engineering"); if (k == 0) air(v, x, F + 10, z, "cable"); return null; });
        v.banner(42, F + 7, -3); v.banner(53, F + 7, -47);
    }
    private static void ceiling(View v) {
        // two lamp lines that converge on the crown of the dynamo, in a dark field
        v.ceiling(F + 19, (x, z) -> {
            if (Frame.rim(x, z) < 3) return null; double r = Math.hypot(x - DX, z - DZ); if (r < 5.3) return r > 4.4 ? "lamp_warm" : "titanium_panel";
            double a = 47 + (z + 47) * .30, b = 58 + (z + 47) * .02; return z < DZ - 4 && (Math.abs(x - a) < .8 || Math.abs(x - b) < .6) ? "lamp_warm" : z < DZ - 4 && Math.abs(x - a) < 1.8 ? "inlay_engineering" : r > 7 && r < 8 ? "inlay_engineering" : (x + z) % 5 == 0 ? "titanium_panel" : "titanium_tile";
        });
    }
    private static void floor(View v) {
        // the power line under a grating, from the small turbine down the walk to the kiosk
        for (int z = -36; z <= -23; z++) { v.set(47, F - 1, z, "catwalk"); v.set(47, F - 2, z, z % 4 == 0 ? "lamp_warm" : "pipe_engineering"); v.set(47, F - 3, z, "hull_dark"); for (int x : new int[]{46, 48}) v.set(x, F - 2, z, "titanium_tile"); }
        v.floors((x, z) -> {
            double r = Math.hypot(x - DX, z - DZ); if (r < 3.4) return null; if (r < 4.5) return "hazard"; if (r < 5.3 && z < -7) return "titanium_tile";
            // from the boulevard door a broad lit road runs to the machine
            if (x < 56 && x > 43) { double e = z + 9.5 + (x - 43) * .16; if (Math.abs(e) < 1.6) return Math.floorMod(x, 4) < 2 ? "floor2_engineering" : "titanium_tile"; if (Math.abs(e) < 2.6) return "inlay_engineering"; }
            if (x == 55 && z >= -34 && z <= -28 || x == 54 && z >= -33 && z <= -29) return "hazard"; if (in(x, z, 43, -36, 45, -32)) return "titanium_tile"; if (in(x, z, 42, -37, 46, -32)) return "hazard";
            if (in(x, z, 57, -43, 59, -39)) return x == 58 && z < -39 ? "hotplate" : "hazard"; if (x > 53 && z < -34) return (x + z) % 2 == 0 ? "rubber" : "titanium_tile";
            return null;
        });
    }
}
