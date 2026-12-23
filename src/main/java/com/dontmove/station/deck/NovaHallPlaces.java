package com.dontmove.station.deck;

import com.dontmove.core.Room;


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
        stop(v); maple(v); lounge(v); green(v); walls(v);
        NovaOpen.group(v, -3, 6, "nCDCn"); NovaOpen.group(v, -27, -20, "mCSCm"); NovaOpen.group(v, -22, 7, "SCD"); NovaOpen.group(v, -20, -27, "bDb");
    }

    // ------------------------------------------------------------------ helpers
    private static void at(View v, int x, int y, int z, String s) { int i = s.indexOf('>'); v.put(x, y, z, i < 0 ? s : s.substring(0, i) + "[facing=" + s.substring(i + 1) + "]"); }
    private static void low(View v, int x, int z, String... s) { for (int i = 0; i < s.length; i++) at(v, x, F + i, z, s[i]); }
    private static boolean open(View v, int x, int z) { return v.free(x, F, z) && !v.d.reserved.contains(Deck.key(x, 0, z)); }
    private static double pit(int x, int z) { return sq((x - PX) / 4.35) + sq((z - PZ) / 3.35); }
    private static double sq(double a) { return a * a; }

    // ------------------------------------------------------------------ floor
    static String ground(int x, int z) {
        double c = NovaHallShell.rad(x, z), r = NovaHall.rad(x, z), b = NovaHall.bearing(x, z), p = pit(x, z);
        if (c < 4.6) return "floor2_life"; if (c < 5.6) return "inlay_life";
        if (p < 1.75) return p > 1.45 ? "floor2_atrium" : "wood_dark";
        return null;
    }

    // ------------------------------------------------------------------ under the end of the line
    private static void stop(View v) { for (int y = F; y < 67; y++) v.put(-3, y, -8, y == F ? "titanium" : "titanium_rib"); v.put(-4, 67, -8, "hazard"); }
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
    }


    /** Living wall between the garden door and the lounge. */
    private static void green(View v) {
        for (int[] c : NovaHall.rim(147, 167)) { if (!open(v, c[0], c[1])) continue; low(v, c[0], c[1], "planter_ivory", "leaves_deep", (c[0] + c[1]) % 3 == 0 ? "leaves_magenta" : "leaves_green"); for (int y = 3; y < 7; y++) if (v.rnd.nextInt(7) > y - 2) NovaHall.fit(v, c[0], F + y, c[1], y % 2 == 0 ? "leaves_deep" : "leaves_green"); else break; }
        
    }

    /** Timber along the foot of the walls, and the colours of each department beside its door. */
    private static void walls(View v) {
        for (int x = -37; x < 9; x++) for (int z = -32; z < 14; z++) { if (Frame.zone(x, z) != null) continue; boolean by = false; for (String f : Defs.DIRS) by |= NovaHall.hall(x + View.dx(f), z + View.dz(f)); if (!by) continue;
            for (int y = F + 1; y < F + 4; y++) { Spec s = v.get(x, y, z); if (s != null && s.def != null && s.def.id.equals("wall_atrium")) v.set(x, y, z, y == F + 3 ? "wood_dark" : "wood"); } }
        Object[][] flag = {{263.0, "command"}, {288.0, "command"}, {207.0, "cafeteria"}, {232.0, "cafeteria"}, {168.0, "hydro"}, {192.0, "hydro"}, {146.0, "lounge"}, {116.0, "lounge"}, {103.0, "cargo"}, {77.0, "cargo"}};
        for (Object[] o : flag) for (int[] c : NovaHall.rim((Double) o[0] - 4, (Double) o[0] + 4)) { int y = F + 6; if (!v.free(c[0], y, c[1]) || !v.free(c[0], y - 1, c[1]) || v.wall(c[0], y, c[1]) == null || v.wall(c[0], y - 1, c[1]) == null) continue; flag(v, c[0], y, c[1], (String) o[1]); break; }
    }

    static void spawns(View v) {
        int[][] p = {{-7, -14}, {-5, -14}, {-3, -14}, {-6, -12}, {-4, -12}, {-1, -12}, {-7, -10}, {-3, -10}, {-5, -11}, {-6, -5}, {-7, -7}, {0, -9}, {1, -14}, {0, -15}, {-7, 1}, {-8, -3}};
        for (int i = 0; i < p.length; i++) { int x = p[i][0], z = p[i][1]; v.d.spawns.add(new Deck.Mark("spawn" + i, Room.ATRIUM, x + .5, F, z + .5, (float) Math.toDegrees(Math.atan2(x - NovaHallShell.X, NovaHallShell.Z - z)))); v.d.reserved.add(Deck.key(x, 0, z)); }
    }
    /** A banner on the wall, two blocks long. */
    private static void flag(View v, int x, int y, int z, String k) { String f = v.wall(x, y, z); if (f == null) { v.bad("flag", x, y, z, "no wall"); return; } v.put(x, y, z, "banner_" + k + "[facing=" + f + "]"); v.put(x, y - 1, z, "banner_" + k + "_low[facing=" + f + "]"); }
}
