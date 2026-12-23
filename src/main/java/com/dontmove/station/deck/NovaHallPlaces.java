package com.dontmove.station.deck;

import com.dontmove.core.Room;

import java.util.List;

/**
 * Everything in the Round Hall at human scale: a bar and its terrace under the old maple by the gate, a sunken lounge below the
 * star window, the purser's desk, a post counter, a reading corner, a living wall, and the night room inside the shell.
 */
final class NovaHallPlaces {
    private static final int F = Deck.F;
    /** Middle of the sunken lounge. */
    private static final int PX = -3, PZ = -20;
    private NovaHallPlaces() {}

    static void build(View v) {
        stop(v); maple(v); lounge(v); bar(v); purser(v); post(v); reading(v); green(v); night(v); passage(v); foot(v); lamps(v); walls(v);
    }

    // ------------------------------------------------------------------ helpers
    private static void at(View v, int x, int y, int z, String s) { int i = s.indexOf('>'); v.put(x, y, z, i < 0 ? s : s.substring(0, i) + "[facing=" + s.substring(i + 1) + "]"); }
    private static void low(View v, int x, int z, String... s) { for (int i = 0; i < s.length; i++) at(v, x, F + i, z, s[i]); }
    /** Like low, but only where the floor is still open. */
    private static boolean soft(View v, int x, int z, String... s) { if (!NovaHall.hall(x, z) || v.d.reserved.contains(Deck.key(x, 0, z))) return false; for (int i = 0; i < s.length; i++) if (!v.free(x, F + i, z)) return false; low(v, x, z, s); return true; }
    private static void chest(View v, int x, int z, String f, boolean gun) { low(v, x, z, "drawers>" + f); if (gun) v.weapon(x, F + 1, z); else v.prop(x, F + 1, z); }
    private static void stock(View v, int x, int z, String f, boolean gun) { v.shelf(x, F, z, f, gun); v.shelf(x, F + 1, z, f, false); }
    private static void pair(View v, int x, int z, boolean alongX) { low(v, x, z, "table_ivory"); v.prop(x + .1, F + 1, z); if (alongX) { low(v, x - 1, z, "chair>east"); low(v, x + 1, z, "chair>west"); } else { low(v, x, z - 1, "chair>south"); low(v, x, z + 1, "chair>north"); } }
    private static void hedge(View v, String leaf, int... p) { for (int i = 0; i + 1 < p.length; i += 2) if (soft(v, p[i], p[i + 1], "planter_ivory", leaf) && (i / 2 & 1) == 0) v.put(p[i], F + 2, p[i + 1], leaf); }
    private static boolean open(View v, int x, int z) { return v.free(x, F, z) && !v.d.reserved.contains(Deck.key(x, 0, z)); }
    private static double pit(int x, int z) { return sq((x - PX) / 4.35) + sq((z - PZ) / 3.35); }
    private static double sq(double a) { return a * a; }
    /** Cells of a counter: the inner edge of a band round the hall. */
    private static boolean arc(int x, int z, double r) { if (!NovaHall.hall(x, z) || NovaHall.rad(x, z) < r) return false; for (int i = -1; i < 2; i++) for (int j = -1; j < 2; j++) if (NovaHall.rad(x + i, z + j) < r) return true; return false; }

    // ------------------------------------------------------------------ floor
    static String ground(int x, int z) {
        double c = NovaHallShell.rad(x, z), r = NovaHall.rad(x, z), b = NovaHall.bearing(x, z), p = pit(x, z);
        if (c < 7.6 && NovaHallShell.inside(x, z) || c < 4.2) return c < 4.3 ? "floor2_life" : Math.floorMod(x * 5 + z * 3, 11) == 0 ? "inlay_comms" : "floor2_comms";
        if (p < 1.75) return p > 1.45 ? "floor2_atrium" : "wood_dark";
        if (r > 11.2 && b > 16 && b < 74 && r < 19) return r < 12 || b < 19 || b > 71 ? "floor2_atrium" : (int) (Math.sin(Math.toRadians(45)) * (x + z + 60)) % 3 == 0 ? "wood_dark" : "wood";
        if (r > 14.8 && r < 19 && b > 234 && b < 262) return r < 15.8 ? "floor2_atrium" : "floor2_command";
        if (r > 14.8 && r < 19 && b > 102 && b < 121) return r < 15.8 ? "floor2_atrium" : "floor2_cargo";
        if (r > 15.4 && r < 19 && b > 191 && b < 209) return r < 16.2 ? "floor2_atrium" : (x + z & 1) == 0 ? "wood" : "wood_dark";
        return null;
    }

    // ------------------------------------------------------------------ under the end of the line
    private static void stop(View v) {
        for (int z = -9; z <= -7; z++) low(v, -5, z, "titanium", z == -8 ? "screen_atrium" : "ivory_rib", z == -8 ? "screen_atrium" : "ivory");
        for (int y = F; y < 67; y++) v.put(-3, y, -8, y == F ? "titanium" : "titanium_rib"); v.put(-4, 67, -8, "hazard");
        low(v, -4, -7, "bench>east"); low(v, -4, -9, "bench>east"); low(v, -6, -7, "bench>west"); chest(v, -6, -9, "west", true); low(v, -6, -8, "bench>west");
        low(v, 0, -7, "console_atrium>north"); chest(v, 1, -7, "north", false);
    }
    /** The old maple: a second landmark, lower, wider and warmer than the tower. */
    private static void maple(View v) {
        int x = -4, z = -2, h = 9;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { if (Math.abs(i) == 2 && Math.abs(j) == 2) continue; boolean rim = Math.abs(i) == 2 || Math.abs(j) == 2; v.put(x + i, z + j, rim ? "planter_ivory" : "moss"); if (i == 0 && j == 0) continue; int c = v.rnd.nextInt(8); v.put(x + i, F + 1, z + j, !rim && Math.abs(i) + Math.abs(j) == 1 && c < 4 ? "bark" : c < 4 ? "fern" : c == 4 ? "flower_white" : c == 5 ? "flower_amber" : c == 6 ? "flower_amber" : "leaves_deep"); }
        for (int y = 1; y <= h; y++) v.put(x, F + y, z, "bark"); for (int y = 2; y < 6; y++) v.put(x + 1, F + y, z, "bark");
        int top = F + h;
        for (int k = 0; k < 5; k++) { double a = k * 1.2566 + .4; for (int i = 1; i <= 3; i++) leaf(v, (int) Math.round(x + Math.cos(a) * i), top - 1 + i / 2 + (k & 1), (int) Math.round(z + Math.sin(a) * i), Math.abs(Math.cos(a)) > .7 ? "bark[axis=x]" : "bark[axis=z]"); }
        for (int l = 0; l < 9; l++) {
            double a = l * 2.4 + 1, q = l == 0 ? 0 : l < 6 ? 3 : 1.5, cx = x + Math.cos(a) * q, cz = z + Math.sin(a) * q, cy = top + (l == 0 ? 2.4 : l < 6 ? l * 3 % 4 * .6 : 2.2), w = 2.3;
            for (int X = (int) (cx - w - 1); X <= cx + w + 1; X++) for (int Z = (int) (cz - w - 1); Z <= cz + w + 1; Z++) for (int Y = (int) cy - 2; Y <= cy + 2; Y++) { double e = sq((X - cx) / w) + sq((Z - cz) / w) + sq((Y - cy) / 1.6); if (e < 1 && (e < .6 || v.rnd.nextInt(4) > 0)) leaf(v, X, Y, Z, "leaves_amber"); }
        }
        // tufts: nowhere on the crown is there a level patch to stand on
        for (int X = x - 7; X <= x + 7; X++) for (int Z = z - 7; Z <= z + 7; Z++) if (Math.floorMod(X, 2) == 0 && Math.floorMod(Z, 2) == 0) for (int Y = 84; Y > 72; Y--) if (v.get(X, Y - 1, Z) != null && v.get(X, Y - 1, Z).def != null && v.get(X, Y - 1, Z).def.leaves) { leaf(v, X, Y, Z, "leaves_amber"); break; }
    }
    private static void leaf(View v, int x, int y, int z, String s) { if (y < 72 || v.get(x, y, z) != null || NovaHall.shaft(x, z)) return; NovaHall.fit(v, x, y, z, s); }

    // ------------------------------------------------------------------ the sunken lounge below the star window
    private static void lounge(View v) {
        for (int x = PX - 5; x <= PX + 5; x++) for (int z = PZ - 4; z <= PZ + 4; z++) if (pit(x, z) <= 1 && v.free(x, F, z)) { v.set(x, F - 1, z, null); v.set(x, F - 2, z, (x + z & 1) == 0 ? "wood" : "wood_dark"); }
        // seats with their backs to the hall
        for (int x = PX - 2; x <= PX + 1; x++) if (pit(x, PZ + 3) <= 1) v.put(x, F - 1, PZ + 3, "sofa_atrium" + (x == PX - 1 || x == PX + 1 ? "_arm" : "") + "[facing=north]");
        for (int z = PZ - 1; z <= PZ + 1; z++) v.put(PX - 4, F - 1, z, "sofa_atrium" + (z == PZ ? "" : "_arm") + "[facing=east]");
        for (int x = PX - 1; x <= PX + 1; x++) for (int z = PZ - 1; z <= PZ + 1; z++) v.put(x, F - 1, z, x == PX && z == PZ ? "hotplate" : x == PX || z == PZ ? "table_low" : "rug_atrium");
        v.put(PX, F, PZ, "lantern"); v.prop(PX - 1, F - .5, PZ); v.prop(PX + 1, F - .5, PZ); v.prop(PX, F - .5, PZ + 1);
        v.put(PX + 4, F - 1, PZ, "wood_stairs[facing=east]"); v.put(PX + 4, F - 1, PZ + 1, "wood_stairs[facing=east]"); v.put(PX + 1, F - 1, PZ - 2, "drawers[facing=south]"); v.weapon(PX + 1, F, PZ - 2); v.put(PX - 2, F - 1, PZ - 2, "shelf[facing=south]"); v.prop(PX - 2, F - .9, PZ - 1.9); v.prop(PX - 2, F - .43, PZ - 1.9);
        // a hedge closes the hall side, low flowers the window side
        hedge(v, "leaves_magenta", PX - 5, PZ - 1, PX - 5, PZ, PX - 5, PZ + 1, PX - 5, PZ + 2, PX - 4, PZ + 3, PX - 3, PZ + 4, PX - 2, PZ + 4, PX - 1, PZ + 4); hedge(v, "leaves_deep", PX, PZ + 4, PX + 1, PZ + 4, PX + 2, PZ + 4);
        for (int[] p : new int[][]{{PX - 1, PZ - 4}, {PX, PZ - 4}, {PX + 1, PZ - 4}}) soft(v, p[0], p[1], "planter_ivory", p[0] == PX ? "flower_magenta" : "fern");
        // bench under the panes, and a telescope
        int i = 0; for (int[] c : NovaHall.rim(302, 334)) { i++; if (pit(c[0], c[1]) <= 1) continue; if (i % 7 == 0) soft(v, c[0], c[1], "planter_ivory", "leaves_deep"); else if (i % 7 != 3) soft(v, c[0], c[1], "bench>" + NovaHall.inward(c[0], c[1])); }
        low(v, 2, -18, "titanium", "titanium_rib"); v.put(2, F + 2, -18, "alu"); v.put(3, F + 2, -18, "pipe_alu"); low(v, 0, -16, "console_atrium>east"); chest(v, 0, -17, "east", false);
    }

    // ------------------------------------------------------------------ bar with its terrace
    private static void bar(View v) {
        int n = 0;
        for (int[] c : NovaHall.rim(50, 71)) { String f = NovaHall.inward(c[0], c[1]); n++; if (!open(v, c[0], c[1])) continue; if (n % 5 == 0) stock(v, c[0], c[1], f, n % 2 == 0); else if (n % 5 == 3) low(v, c[0], c[1], n < 6 ? "stove>" + f : "fridge>" + f, n < 6 ? "ivory_slab" : "fridge>" + f); else low(v, c[0], c[1], "bottle_shelf>" + f, "bottle_shelf>" + f); }
        n = 0;
        for (int x = -12; x < 5; x++) for (int z = -4; z < 11; z++) { double b = NovaHall.bearing(x, z); if (b < 48 || b > 74 || !arc(x, z, 15.4)) continue; low(v, x, z, "counter_cafeteria>" + NovaHall.inward(x, z)); if (n % 5 == 4) v.put(x, F + 1, z, "lantern"); else if (n % 2 == 0) v.prop(x, F + 1, z); if (n == 3) v.weapon(x, F + 1, z); v.put(x, F + 4, z, n % 4 == 1 ? "lamp_warm" : "wood"); if (n % 5 == 0) v.up(x, F + 5, z, "rod"); n++; }
        for (int x = -12; x < 5; x++) for (int z = -4; z < 11; z++) { double b = NovaHall.bearing(x, z); if (b > 49 && b < 73 && arc(x, z, 14.2) && (x + z & 1) == 0) soft(v, x, z, "stool"); }
        pair(v, 1, 0, false); pair(v, 0, 3, true); hedge(v, "leaves_green", 1, -4, 2, -4, 0, -4);
        for (int[] c : NovaHall.rim(26, 46)) if (v.free(c[0], F, c[1]) && v.rnd.nextInt(3) > 0) soft(v, c[0], c[1], "planter_ivory", v.rnd.nextBoolean() ? "leaves_amber" : "fern"); else soft(v, c[0], c[1], "bench>" + NovaHall.inward(c[0], c[1]));
    }

    // ------------------------------------------------------------------ desks along the wall
    private static void purser(View v) {
        int n = 0; for (int[] c : NovaHall.rim(236, 262)) { String f = NovaHall.inward(c[0], c[1]); n++; if (!open(v, c[0], c[1])) continue; if (n % 6 == 2) stock(v, c[0], c[1], f, n == 2 || n == 14); else if (n % 6 == 5) low(v, c[0], c[1], "locker>" + f, "locker>" + f); else low(v, c[0], c[1], "rack_atrium>" + f, n % 2 == 0 ? "rack_atrium>" + f : "monitor_atrium>" + f); }
        n = 0; for (int x = -28; x < -12; x++) for (int z = -29; z < -18; z++) { double b = NovaHall.bearing(x, z); if (b < 235 || b > 260 || !arc(x, z, 15.6)) continue; low(v, x, z, "counter_atrium>" + NovaHall.inward(x, z)); if (n % 4 == 3) v.put(x, F + 1, z, "monitor_atrium[facing=" + View.opp(NovaHall.inward(x, z)) + "]"); else if (n % 2 == 0) v.prop(x, F + 1, z); if (n == 1) v.weapon(x, F + 1, z); n++; }
    }
    private static void post(View v) {
        int n = 0; for (int[] c : NovaHall.rim(101, 117)) { String f = NovaHall.inward(c[0], c[1]); n++; if (!open(v, c[0], c[1])) continue; if (n % 3 == 0) stock(v, c[0], c[1], f, n == 6); else if (n % 3 == 1) low(v, c[0], c[1], "crate", n % 2 == 0 ? "crate" : "barrel"); else low(v, c[0], c[1], "locker>" + f, "locker>" + f); }
        n = 0; for (int x = -27; x < -15; x++) for (int z = 2; z < 11; z++) { double b = NovaHall.bearing(x, z); if (b < 106 || b > 118 || !arc(x, z, 15.8)) continue; low(v, x, z, "counter_cargo>" + NovaHall.inward(x, z)); if (n == 2) v.weapon(x, F + 1, z); else v.prop(x, F + 1, z); n++; }
    }
    private static void reading(View v) {
        int n = 0; for (int[] c : NovaHall.rim(193, 207)) { String f = NovaHall.inward(c[0], c[1]); n++; if (!open(v, c[0], c[1])) continue; if (n % 4 == 2) stock(v, c[0], c[1], f, n == 2); else low(v, c[0], c[1], "bookcase>" + f, "bookcase>" + f); }
        soft(v, -30, -15, "chair>west"); soft(v, -30, -17, "chair>west"); if (soft(v, -30, -16, "table_low")) v.prop(-30, F + .5, -16);
    }
    /** Living wall between the garden door and the lounge. */
    private static void green(View v) {
        for (int[] c : NovaHall.rim(147, 167)) { if (!open(v, c[0], c[1])) continue; low(v, c[0], c[1], "planter_ivory", "leaves_deep", (c[0] + c[1]) % 3 == 0 ? "leaves_magenta" : "leaves_green"); for (int y = 3; y < 7; y++) if (v.rnd.nextInt(7) > y - 2) NovaHall.fit(v, c[0], F + y, c[1], y % 2 == 0 ? "leaves_deep" : "leaves_green"); else break; }
        soft(v, -30, -1, "bench>east"); soft(v, -30, 0, "bench>east"); if (soft(v, -28, 0, "table_low")) v.prop(-28, F + .5, 0); chest(v, -30, -2, "east", true);
    }

    // ------------------------------------------------------------------ inside the shell, and round its foot
    private static void night(View v) {
        for (double p = 212; p < 318; p += 6) { double a = Math.toRadians(p), r = NovaHallShell.radius(p) - 1.25; int x = (int) Math.round(NovaHallShell.X + Math.cos(a) * r), z = (int) Math.round(NovaHallShell.Z + Math.sin(a) * r); String f = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? Math.cos(a) > 0 ? "west" : "east" : Math.sin(a) > 0 ? "north" : "south";
            if (!v.free(x, F, z) || NovaHallShell.rad(x, z) < 4.3) continue; int k = (int) ((p - 212) / 6) % 6; if (k == 3) chest(v, x, z, f, true); else if (k == 5) low(v, x, z, "planter_ivory", "flower_violet"); else low(v, x, z, "bench>" + f); }
    }
    /** The blind end of the curl: a quiet passage with a bench, a chest and something forgotten. */
    private static void passage(View v) {
        String[] s = {"planter_ivory", "bench", "bench", "chest", "planter_ivory", "bench", "shelf"}; int i = 0;
        for (double p = 30; p < 118; p += 13) { double a = Math.toRadians(p), r = NovaHallShell.radius(p) + 1.45; int x = (int) Math.round(NovaHallShell.X + Math.cos(a) * r), z = (int) Math.round(NovaHallShell.Z + Math.sin(a) * r); String f = Math.abs(Math.cos(a)) > Math.abs(Math.sin(a)) ? "east" : "south", k = s[i++]; if (!open(v, x, z)) continue;
            if (k.equals("chest")) chest(v, x, z, f, true); else if (k.equals("shelf")) stock(v, x, z, f, false); else if (k.equals("bench")) low(v, x, z, "bench>" + f); else low(v, x, z, k, i < 3 ? "leaves_violet" : "fern"); }
    }
    /** Beds between the buttresses. */
    private static void foot(View v) {
        for (int x = -32; x < -5; x++) for (int z = -24; z < 5; z++) { double[] w = NovaHallShell.wall(x, z, .95, 1.75); if (w == null || w[1] < 128 || w[1] > 440 || Math.abs(w[1] - 337) < 22 || Math.abs(w[1] - 196) < 27 || Math.abs(w[1] - 428) < 16) continue; int c = Math.floorMod(x * 7 + z * 5, 9); soft(v, x, z, "planter_ivory", c < 3 ? "fern" : c < 5 ? "leaves_deep" : c == 5 ? "flower_white" : c == 6 ? "flower_violet" : "leaves_green"); }
    }
    private static void lamps(View v) { for (int[] p : new int[][]{{-8, -17}, {-8, 2}, {-27, -2}, {-26, -17}, {-20, 4}}) soft(v, p[0], p[1], "rod", "rod", "rod", "lantern"); }
    /** Timber along the foot of the walls, and the colours of each department beside its door. */
    private static void walls(View v) {
        for (int x = -37; x < 9; x++) for (int z = -32; z < 14; z++) { if (Frame.zone(x, z) != null) continue; boolean by = false; for (String f : Defs.DIRS) by |= NovaHall.hall(x + View.dx(f), z + View.dz(f)); if (!by) continue;
            for (int y = F + 1; y < F + 4; y++) { Spec s = v.get(x, y, z); if (s != null && s.def != null && s.def.id.equals("wall_atrium")) v.set(x, y, z, y == F + 3 ? "wood_dark" : "wood"); } }
        Object[][] flag = {{263.0, "command"}, {288.0, "command"}, {207.0, "cafeteria"}, {232.0, "cafeteria"}, {168.0, "hydro"}, {192.0, "hydro"}, {146.0, "lounge"}, {116.0, "lounge"}, {103.0, "cargo"}, {77.0, "cargo"}};
        for (Object[] o : flag) for (int[] c : NovaHall.rim((Double) o[0] - 4, (Double) o[0] + 4)) { int y = F + 6; if (!v.free(c[0], y, c[1]) || !v.free(c[0], y - 1, c[1]) || v.wall(c[0], y, c[1]) == null || v.wall(c[0], y - 1, c[1]) == null) continue; PrimeHall.flag(v, c[0], y, c[1], (String) o[1]); break; }
    }

    static void spawns(View v) {
        int[][] p = {{-7, -14}, {-5, -14}, {-3, -14}, {-6, -12}, {-4, -12}, {-2, -14}, {-7, -10}, {-3, -10}, {-5, -11}, {-6, -5}, {-7, -7}, {0, -9}, {1, -14}, {0, -15}, {-7, 1}, {-8, -3}};
        for (int i = 0; i < p.length; i++) { int x = p[i][0], z = p[i][1]; v.d.spawns.add(new Deck.Mark("spawn" + i, Room.ATRIUM, x + .5, F, z + .5, (float) Math.toDegrees(Math.atan2(x - NovaHallShell.X, NovaHallShell.Z - z)))); v.d.reserved.add(Deck.key(x, 0, z)); }
    }
}
