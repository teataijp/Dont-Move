package com.dontmove.station.deck;

import com.dontmove.core.Room;

/**
 * The Great Hall of Asterion Prime. A bronze titan carries the heavens in the middle of a round pool, between four colossal columns
 * whose capitals open into a ring of light under a glazed oculus. North of him a pendulum swings over an hour dial, south of him
 * the Grand Stair climbs to a tribune at his back. Balconies run round both flanks, with stairs beside the side portals.
 */
final class PrimeHall {
    static final int F = Deck.F, UP = View.UP, C = F + 36;
    /** Top of the titan's plinth. */
    static final int PLINTH = F + 5;
    /** Middle cells of the four giant columns. */
    private static final int[][] GIANT = {{-12, 7}, {11, 7}, {-12, 28}, {11, 28}};
    private PrimeHall() {}

    static void build(Deck d) {
        View v = new View(d, Room.ATRIUM, "dressing");
        levels(v); titan(v); giants(v); tribune(v); dial(v);
        walls(v); vault(v); crests(v); ducts(v);
        PrimeHallPlaces.build(v);
        floor(v); spawns(d);
    }

    // ------------------------------------------------------------------ plan
    static boolean hall(int x, int z) { return View.inZone(x, z, "Great Hall"); }
    /** Cell mirrored across the long axis. */
    static int mx(int x) { return -1 - x; }
    /** Cell mirrored across the short axis. */
    static int mz(int z) { return 35 - z; }
    /** Distance of a cell's middle from the closest wall. */
    static double rim(int x, int z) {
        double a = Math.abs(x + .5), b = Math.abs(z + .5 - 18); return Math.min(Math.min(30 - a, 32 - b), (50 - a - b) / Math.sqrt(2));
    }
    static double rad(int x, int z) { return Math.hypot(x + .5, z + .5 - 18); }
    /** Both balconies; a slim bridge of glass crosses the side portals and carries the jetty of the carriages. */
    static boolean gallery(int x, int z) {
        if (!hall(x, z)) return false; int a = Math.min(x, mx(x));
        if (a > -7) return false;
        return z >= 11 && z <= 24 ? a <= -28 || a <= -19 && z >= 17 && z <= 19 : (Math.abs(x + .5) < 29 - 3.6 && Math.abs(z + .5 - 18) < 27 ? rim(x, z) < 4.2 : rim(x, z) < 5) && !grate(x, z);
    }
    static boolean glass(int x, int z) { return z >= 11 && z <= 24; }
    static boolean tribune(int x, int z) { return x >= -8 && x <= 7 && z >= 30 && z <= 35; }
    private static boolean deck(int x, int z) { return gallery(x, z) || tribune(x, z); }
    static boolean open(int x, int z) { return hall(x, z) && !deck(x, z); }
    /** Columns under a grate, with a hand's width around them. */
    static boolean shaft(int x, int z) { for (int[] g : Ducts.PRIME_VENT) if (Math.abs(g[0] - x) < 3 && Math.abs(g[1] - z) < 3) return true; return false; }
    private static boolean grate(int x, int z) { for (int[] g : Ducts.PRIME_VENT) if (Math.abs(g[0] - x) < 2 && Math.abs(g[1] - z) < 2) return true; return false; }
    /** Everything a carriage sweeps, one cell wider. */
    static boolean swept(int x, int z) {
        int a = Math.min(x, mx(x)), b = Math.min(z, mz(z));
        return a >= -7 && a <= -3 && b <= -4 || b >= -8 && b <= -4 && a >= -19 && a <= -3 || a >= -19 && a <= -15 && b >= -8;
    }

    // ------------------------------------------------------------------ balconies and stairs
    private static void levels(View v) {
        for (int x = -30; x < 30; x++) for (int z = -14; z < 50; z++) if (gallery(x, z)) {
            boolean edge = false; for (String f : Defs.DIRS) edge |= open(x + View.dx(f), z + View.dz(f)); double r = rim(x, z);
            v.set(x, UP - 1, z, glass(x, z) ? edge ? "ivory_panel" : "glass_frost" : edge ? "ivory" : r > 2 && r < 3 && Math.floorMod(x - z, 5) == 0 ? "lamp_warm" : r < 1 ? "floor2_atrium" : "ivory_tile");
        }
        // the thresholds of the fore and aft portals, where the boulevard galleries come in
        for (int s : new int[]{0, 1}) for (int z : new int[]{-16, -15, 50, 51}) for (int x = -8; x <= -7; x++) { v.set(s == 0 ? x : mx(x), UP - 1, z, x == -7 ? "ivory" : "ivory_tile"); if (x == -7) v.set(s == 0 ? x : mx(x), UP, z, "rail_glass"); }
        for (int s : new int[]{0, 1}) for (int z : new int[]{6, 25}) { v.flight(s == 0 ? -25 : 24, z, s == 0 ? "east" : "west", 5, "ivory", "ivory"); for (int w : new int[]{z - 1, z + 5}) cascade(v, s, w); }
        // carriages stop here: no rail, and nobody may add one later
        for (int x : new int[]{-19, 18}) for (int z = 17; z <= 19; z++) v.d.stairs.add(Deck.key(x, 0, z));
        v.rails("rail_glass");
        for (int x = -30; x < 30; x++) for (int z = -14; z < 50; z++) if (gallery(x, z) && v.free(x, UP, z) && !v.d.stairs.contains(Deck.key(x, 0, z)))
            for (int k = 0; k < 4; k++) { int X = x + (k & 1) * 2 - 1, Z = z + (k & 2) - 1; if (open(X, Z) && !v.d.stairs.contains(Deck.key(X, 0, Z)) && v.free(x, UP, z)) v.set(x, UP, z, "rail_glass"); }
        // a lit beam under every free edge
        for (int x = -30; x < 30; x++) for (int z = -14; z < 50; z++) if (gallery(x, z)) {
            boolean ew = open(x - 1, z) || open(x + 1, z), ns = open(x, z - 1) || open(x, z + 1); if (!ew && !ns || v.d.stairs.contains(Deck.key(x, 0, z))) continue;
            if (v.free(x, UP - 2, z)) v.set(x, UP - 2, z, ew && ns || glass(x, z) && Math.floorMod(ew ? z : x, 5) != 2 || Math.floorMod(ew ? z : x, 6) == 2 ? "ivory" : "strip_atrium[axis=" + (ew ? "z" : "x") + "]");
        }
        // square posts carry the balcony edge
        for (int s = 0; s < 2; s++) for (int t = 0; t < 2; t++) for (int[] p : new int[][]{{-26, -1}, {-28, 11}, {-22, -7}, {-18, -10}, {-13, -10}, {-9, -10}}) { int x = s == 0 ? p[0] : mx(p[0]), z = t == 0 ? p[1] : mz(p[1]); if (gallery(x, z)) post(v, x, z); }
    }
    private static void post(View v, int x, int z) { for (int y = F; y < UP - 1; y++) v.set(x, y, z, y == F ? "titanium" : y == UP - 2 ? "ivory_panel" : "ivory_rib"); }
    /** Planted wall that steps down beside a flight. */
    private static void cascade(View v, int side, int z) {
        for (int i = 0; i < 6; i++) {
            int x = side == 0 ? -25 + i : 24 - i, y = UP - 1 - i;
            for (int h = F; h < y; h++) v.set(x, h, z, h == F ? "titanium" : h == y - 1 ? "ivory_panel" : i % 3 == 1 ? "moss" : h == F + 1 && i > 0 && h < y - 2 ? "strip_command[axis=x]" : i == 0 || i == 3 ? "ivory_rib" : "ivory");
            v.set(x, y, z, "planter_ivory"); v.set(x, y + 1, z, new String[]{"leaves_deep", "fern", "leaves_green", "flower_magenta", "leaves_deep", "flower_white"}[i]);
        }
    }

    // ------------------------------------------------------------------ the titan
    private static void titan(View v) {
        v.cells((x, z) -> {
            double r = rad(x, z); if (!hall(x, z) || r >= 9.6) return null;
            if (r > 5.4) { v.set(x, F - 1, z, null); v.set(x, F - 2, z, "water_block"); v.set(x, F - 3, z, r > 8.6 ? "strip_life[axis=x]" : (x + z & 3) == 0 ? "lamp_cool" : "panel_life"); return null; }
            for (int y = F - 1; y < PLINTH; y++) {
                double q = y < F ? 5.4 : y == F ? 5.4 : y == F + 1 ? 4.6 : y == PLINTH - 1 ? 4.6 : 3.8; if (r > q) continue; boolean shell = r > q - 1.05;
                v.set(x, y, z, y <= F ? shell ? "titanium" : "ivory_tile" : y == F + 1 ? shell ? "ivory" : "ivory_tile" : y == PLINTH - 1 ? shell ? "ivory_panel" : "titanium_tile" : !shell ? "ivory" : Math.min(Math.abs(x + .5), Math.abs(z + .5 - 18)) < 1 ? "screen_command" : Math.abs(Math.abs(x + .5) - Math.abs(z + .5 - 18)) < .6 ? "strip_command" : "titanium_panel");
            }
            return null;
        });
        v.machine(0, F + 14, 18, "titan", "north"); v.machine(0, F + 26, 18, "constellation", "north");
    }

    // ------------------------------------------------------------------ the giant order
    private static void giants(View v) {
        for (int[] g : GIANT) {
            for (int y = F; y < F + 26; y++) {
                int h = y - F; boolean band = h == 7 || h == 14 || h == 15 || h == 21;
                double flare = h < 20 ? 0 : (h - 19) * (h - 19) * .055 + (h - 19) * .12;
                for (int i = -6; i <= 6; i++) for (int j = -6; j <= 6; j++) {
                    int a = Math.abs(i), b = Math.abs(j), hi = Math.max(a, b), lo = Math.min(a, b); String s = null;
                    if (h < 2) { if (hi <= 2) s = h == 0 ? "titanium" : hi == 2 && lo == 0 ? "screen_atrium" : "titanium_panel"; }
                    else if (h < 20 || band) { if (hi == 2 && lo == 1) s = band ? "ivory_panel" : "ivory_rib"; else if (hi == 2 && lo == 0 && (band || h == 2)) s = band ? "panel_atrium" : "ivory"; else if (hi == 1 && lo == 0) s = "strip_command"; else if (hi == 1) s = "ivory"; }
                    if (h >= 20) { double r = Math.hypot(i, j), q = 2.4 + flare; if (r <= q && r > q - 2.2) s = a == 0 || b == 0 ? "strip_command" : r > q - .8 && h == 25 ? "ivory_panel" : "ivory"; }
                    if (s != null) v.set(g[0] + i, y, g[1] + j, s);
                }
            }
        }
        // the ring the capitals carry
        for (int x = -17; x <= 16; x++) for (int z = 1; z <= 34; z++) {
            double r = rad(x, z); if (r < 13.4 || r > 16.4) continue; boolean in = r < 14.4, out = r > 15.4; double a = Math.toDegrees(Math.atan2(z + .5 - 18, x + .5)) + 360;
            v.set(x, F + 26, z, in || out ? "ivory" : (int) (a / 3.75) % 6 == 0 ? "ivory_panel" : "lamp_warm");
            v.set(x, F + 27, z, in || out ? (int) (a / 5.625) % 4 == 0 ? "ivory_panel" : "strip_atrium[axis=" + (Math.abs(x + .5) > Math.abs(z + .5 - 18) ? "z" : "x") + "]" : "ivory");
            v.set(x, F + 28, z, in || out ? "ivory" : "planter_ivory"); if (!in && !out) v.set(x, F + 29, z, (int) (a / 7.5) % 3 == 0 ? "leaves_magenta" : "leaves_green");
            // short piers from the ring to the ceiling
            boolean pier = (a + 11.25) % 22.5 < 5; if (pier) for (int y = F + 29; y < C; y++) if (!in && !out || y > C - 3) v.set(x, y, z, y > C - 3 ? "ivory" : "ivory_rib");
        }
        for (int[] g : GIANT) for (int k = 0; k < 5; k++) { double a = k * 1.2566; vine(v, (int) Math.floor(g[0] + .5 + 5.2 * Math.cos(a)), F + 25, (int) Math.floor(g[1] + .5 + 5.2 * Math.sin(a)), 2 + k % 3); }
    }
    static void vine(View v, int x, int y, int z, int n) { for (int i = 0; i < n; i++) if (v.get(x, y - i, z) == null) v.set(x, y - i, z, i == n - 1 ? "vine_low" : "vine"); }

    // ------------------------------------------------------------------ the tribune at the titan's back
    private static void tribune(View v) {
        for (int x = -8; x <= 7; x++) for (int z = 30; z <= 35; z++) v.set(x, UP - 1, z, x == -8 || x == 7 || z == 30 || z == 35 ? "ivory" : Math.abs(x + .5) < 1 || (x + z) % 4 == 0 ? "ivory_panel" : "ivory_tile");
        v.flight(-3, 36, "south", 6, "ivory", "ivory"); v.flight(8, 31, "east", 4, "ivory", "ivory");
        // two cascades of planters run down beside the Grand Stair, clear of the carriages
        for (int x : new int[]{-4, 3}) for (int i = 0; i < 6; i++) { int y = UP - 1 - i, z = 36 + i; for (int h = F; h < y; h++) v.set(x, h, z, h == F ? "titanium" : h == y - 1 ? "ivory_panel" : "ivory"); v.set(x, y, z, "planter_ivory"); if (i < 4 || i == 5) v.set(x, y + 1, z, i % 2 == 0 ? "leaves_magenta" : "fern"); else v.set(x, y + 1, z, "flower_white"); }
        for (int x = -8; x <= 7; x++) for (int z = 30; z <= 35; z++) { boolean n = z == 30 || z == 35 && (x < -3 || x > 2), e = x == -8 || x == 7 && (z == 30 || z == 35); if (n || e) v.set(x, UP, z, "rail_glass"); }
        for (int x = -7; x <= 6; x++) { v.set(x, UP - 2, 30, x == -4 || x == 3 ? "ivory" : "strip_atrium[axis=x]"); if (x < -4 || x > 3) v.set(x, UP - 2, 35, "strip_atrium[axis=x]"); }
        for (int[] p : new int[][]{{-8, 30}, {7, 30}, {-8, 35}, {7, 35}}) post(v, p[0], p[1]);
        for (int[] p : new int[][]{{-6, 32}, {-3, 32}, {2, 32}, {5, 32}, {2, 34}}) v.set(p[0], UP - 1, p[1], "lamp_warm");
    }

    // ------------------------------------------------------------------ the hour dial
    private static void dial(View v) {
        // a spire hangs from the ceiling and holds the wire
        for (int x = -3; x <= 2; x++) for (int z = -3; z <= 2; z++) { int a = Math.max(Math.abs(2 * x + 1), Math.abs(2 * z + 1)) / 2, b = Math.min(Math.abs(2 * x + 1), Math.abs(2 * z + 1)) / 2;
            for (int y = a == 0 ? F + 24 : a == 1 ? F + 27 : F + 32; y < C; y++) v.set(x, y, z, a == 2 && b == 2 ? null : y == F + 24 ? "titanium_panel" : a == 0 ? "strip_command" : y == F + 27 || y == F + 32 ? "ivory_panel" : a == 1 && b == 1 && y < F + 32 ? "ivory_rib" : a == 1 ? y < F + 32 ? "strip_atrium" : "ivory" : "ivory"); }
        v.machine(0, F + 12, 0, "pendulum", "north");
        for (int i = 0; i < 12; i++) { double a = i * Math.PI / 6 + Math.PI / 12; int x = (int) Math.floor(5.6 * Math.cos(a)), z = (int) Math.floor(5.6 * Math.sin(a)); v.put(x, z, i % 3 == 1 ? "planter_ivory" : "ivory_slab"); if (i % 3 == 1) v.put(x, F + 1, z, "leaves_deep"); }
    }

    // ------------------------------------------------------------------ walls: pilasters, the upper terrace and its arches
    private static final int LEDGE = F + 17;
    private static boolean crest(int x, int z, int y) { double a = Math.abs(rim(x, z) - (30 - Math.abs(x + .5))) < .01 ? z + .5 - 18 : x + .5; return Math.abs(a) < 7 && y >= F + 14 && y <= F + 27; }
    private static void walls(View v) {
        for (int x = -30; x < 30; x++) for (int z = -14; z < 50; z++) {
            if (!hall(x, z)) continue; double r = rim(x, z); int a = Math.abs(2 * x + 1) / 2, b = Math.abs(2 * z - 35) / 2; boolean side = a == 29, end = b == 31, diag = !side && !end;
            if (r < 1.1) {
                int m = Math.floorMod(side ? z : x, 6); boolean pier = diag ? Math.floorMod(x, 3) == 0 : m == 0 || m == 5; int low = side && z >= 11 && z <= 24 || end && a <= 8 ? F + 14 : side ? F + 8 : UP + 4;
                if (pier) for (int y = low; y < C; y++) if (v.free(x, y, z) && !crest(x, z, y)) v.set(x, y, z, y == LEDGE - 1 || y == C - 5 ? "ivory_panel" : "ivory_rib");
                // round heads between the piers
                if (!diag) for (int y = C - 4; y < C; y++) { int e = m == 1 || m == 4 ? 4 : m == 2 || m == 3 ? 2 : 0; if (!pier && C - y <= e) v.set(x, y, z, C - y == e ? "ivory_stairs[half=top,facing=" + (side ? m < 3 ? "north" : "south" : m < 3 ? "west" : "east") + "]" : "ivory"); }
            }
            // a planted terrace far overhead, for the eye only
            if (r < 3.3 && !crest(x, z, LEDGE)) { boolean lip = r >= 2.3; if (v.free(x, LEDGE, z)) v.set(x, LEDGE, z, lip ? "ivory" : r > 1.3 ? "lamp_warm" : "ivory_tile"); if (lip) { if (v.free(x, LEDGE - 1, z)) v.set(x, LEDGE - 1, z, "strip_atrium[axis=" + (side || Math.abs(a - 27) < 2 && !end && b < 20 ? "z" : "x") + "]"); if (v.free(x, LEDGE + 1, z)) v.set(x, LEDGE + 1, z, "planter_ivory"); int q = Math.floorMod(x * 5 + z * 3, 11); v.set(x, LEDGE + 2, z, q < 3 ? "leaves_magenta" : q < 6 ? "leaves_green" : q < 9 ? "leaves_deep" : "fern"); } }
        }
        for (int x = -30; x < 30; x++) for (int z = -14; z < 50; z++) { double r = rim(x, z); if (!hall(x, z) || r < 3.3 || r > 4.3 || crest(x, z, LEDGE) || shaft(x, z)) continue; int q = Math.floorMod(x * 7 + z * 11, 13); if (q < 5) vine(v, x, LEDGE + 1, z, 2 + q % 4); }
    }

    /** Crest over each portal in the colours of the pavilion at its far end. */
    private static final String[] STAR = {"....##....", "....##....", "...####...", "##########", ".########.", "..######..", "..######..", ".###..###.", ".##....##.", "#........#"},
            ATOM = {"...####...", "..#....#..", ".#......#.", "#...##...#", "#..####..#", "#..####..#", "#...##...#", ".#......#.", "..#....#..", "...####..."},
            LEAF = {".....#####", "...#######", "..#####.##", ".#####.###", ".####.####", ".###.####.", ".##.#####.", ".#.#####..", ".#..###...", "#........."},
            GEAR = {"...#..#...", ".########.", ".########.", "####..####", ".##....##.", ".##....##.", "####..####", ".########.", ".########.", "...#..#..."};
    private static void crests(View v) { crest(v, 0, "command", STAR); crest(v, 1, "engineering", GEAR); crest(v, 2, "reactor", ATOM); crest(v, 3, "hydro", LEAF); }
    private static void crest(View v, int side, String k, String[] art) {
        for (int i = -7; i <= 6; i++) for (int j = -7; j <= 6; j++) {
            double r = Math.hypot(i + .5, j + .5); if (r > 7.2) continue; int y = F + 20 - j, x = side == 1 ? 29 : side == 3 ? -30 : i, z = side == 0 ? -14 : side == 2 ? 49 : i + 18, col = (side == 1 || side == 0 ? i : -1 - i) + 5, row = j + 5;
            boolean on = col >= 0 && col < 10 && row >= 0 && row < 10 && art[row].charAt(col) == '#';
            v.set(x, y, z, r > 6.3 ? "ivory" : r > 5.6 && !on ? "strip_" + k + "[axis=" + (Math.abs(j + .5) > 3.6 ? side % 2 == 0 ? "x" : "z" : "y") + "]" : on ? k.equals("command") ? "panel_cargo" : "ivory" : k.equals("command") ? "floor2_comms" : "panel_" + k);
        }
        for (int s : new int[]{-9, 8}) { int x = side == 1 ? 29 : side == 3 ? -30 : s, z = side == 0 ? -14 : side == 2 ? 49 : s + 18; if (v.free(x, F + 15, z) && v.free(x, F + 14, z) && v.wall(x, F + 15, z) != null) flag(v, x, F + 15, z, k); }
    }

    static void flag(View v, int x, int y, int z, String k) { String f = v.wall(x, y, z); if (f == null) { v.bad("flag", x, y, z, "no wall"); return; } v.put(x, y, z, "banner_" + k + "[facing=" + f + "]"); v.put(x, y - 1, z, "banner_" + k + "_low[facing=" + f + "]"); }

    // ------------------------------------------------------------------ ceiling
    /** Stars of the painted night around the oculus, as angle in degrees and radius: the Bull, the Crown, the Ship, the Lyre. */
    private static final double[][] STARS = {{20, 11}, {28, 12.4}, {34, 10.6}, {41, 12.8}, {47, 11.2}, {72, 12}, {80, 10.8}, {88, 12.6}, {97, 11.4}, {118, 12.8}, {126, 11}, {133, 12.2}, {141, 10.7}, {165, 11.6}, {172, 12.9}, {181, 10.9}, {190, 12.2}, {214, 11}, {221, 12.6}, {230, 11.8}, {238, 10.6}, {262, 12.4}, {270, 11}, {279, 12.7}, {288, 11.5}, {310, 10.8}, {318, 12.3}, {327, 11.4}, {336, 12.8}, {350, 11.8}};
    private static void vault(View v) {
        for (int x = -30; x < 30; x++) for (int z = -14; z < 50; z++) {
            if (!hall(x, z)) continue; double r = rad(x, z), w = rim(x, z); int a = Math.abs(2 * x + 1) / 2, b = Math.abs(2 * z - 35) / 2;
            boolean spire = x >= -3 && x <= 2 && z >= -3 && z <= 2; Spec s = v.get(x, C - 1, z);
            if (s != null && !spire && w > 1.1 && !(r >= 13.4 && r <= 16.4 && s.def != null && s.def.id.startsWith("ivory"))) v.set(x, C - 1, z, null);
            if (r < 9.2) {
                // the oculus: a wheel of glass, open to the stars
                double t = Math.atan2(z + .5 - 18, x + .5); boolean spoke = r > 3 && Math.abs(Math.sin(t * 4 + Math.PI / 2 * 0)) * r / 4 < .55 || r > 2.2 && r < 3.2;
                v.set(x, C, z, r > 8.2 ? "ivory" : spoke ? "titanium" : null); v.set(x, C + 1, z, r > 8.2 ? "titanium" : null); v.set(x, C + 2, z, "glass_clear"); if (r > 8.2) v.set(x, C - 1, z, "strip_command[axis=" + (a > b ? "z" : "x") + "]"); continue;
            }
            if (r < 13.4) { v.set(x, C, z, r < 10 || r > 12.8 + .4 ? "ivory_panel" : "floor2_comms"); continue; }
            if (r < 16.4) { v.set(x, C, z, "ivory"); continue; }
            // coffers: ribs run on from the piers, deep fields between them hold a lamp
            int mx = Math.floorMod(x, 6), mz = Math.floorMod(z, 6); boolean rx = mx == 0 || mx == 5, rz = mz == 0 || mz == 5;
            if (rx || rz) { v.set(x, C, z, "ivory"); if (!spire) v.set(x, C - 1, z, rx && rz ? "ivory_panel" : "ivory"); }
            else v.set(x, C, z, (mx == 2 || mx == 3) && (mz == 2 || mz == 3) ? "lamp_warm" : "wall_comms");
        }
        for (double[] q : STARS) { double t = Math.toRadians(q[0]); int x = (int) Math.floor(q[1] * Math.cos(t)), z = (int) Math.floor(18 + q[1] * Math.sin(t)); v.set(x, C, z, "lamp_cool"); }
        // star lanterns in the four corners and over the side courts
        for (int s = 0; s < 2; s++) for (int t = 0; t < 2; t++) { int x = s == 0 ? -20 : 19, z = t == 0 ? -4 : 39; v.machine(x, F + 25, z, "constellation", "east"); for (int y = F + 28; y < C; y++) if (v.free(x, y, z)) v.set(x, y, z, "rod"); }
    }

    /** The four duct spurs wear hangers, light and a roof garden, so they read as part of the hall. */
    private static void ducts(View v) {
        for (int x = -30; x < 30; x++) for (int z = -14; z < 50; z++) {
            if (!hall(x, z) || !v.d.ducts.contains(Deck.key(x, 0, z))) continue; int y = Deck.DUCT + 3; boolean edge = false;
            for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (!hall(X, Z) || v.d.ducts.contains(Deck.key(X, 0, Z))) continue; edge = true; int m = Math.floorMod(x + z, 4);
                if (m == 0) { for (int k = Deck.GRATE; k < y; k++) if (v.free(X, k, Z)) v.set(X, k, Z, "strip_atrium"); } else if (v.rnd.nextInt(3) > 0) { int n = 1 + v.rnd.nextInt(3); for (int k = 0; k < n; k++) if (v.free(X, y - 1 - k, Z)) v.set(X, y - 1 - k, Z, k == n - 1 ? "vine_low" : "vine"); } }
            if (v.free(x, y, z)) v.set(x, y, z, edge ? "planter_titanium" : "soil"); if (v.free(x, y + 1, z)) v.set(x, y + 1, z, edge ? v.rnd.nextInt(3) == 0 ? "leaves_magenta" : "leaves_green" : "leaves_deep");
        }
    }

    // ------------------------------------------------------------------ floor
    private static void floor(View v) {
        v.floors((x, z) -> {
            if (!hall(x, z)) return null; int a = Math.abs(2 * x + 1) / 2, b = Math.abs(2 * z - 35) / 2; double r = rad(x, z), w = rim(x, z), h = Math.hypot(x + .5, z + .5);
            if (r < 10.6) return "ivory_panel"; if (r < 11.5) return "floor2_atrium"; if (r < 12.3) return Math.floorMod(x + z, 3) == 0 ? "inlay_atrium" : "ivory_tile";
            if (h < 5) { double t = Math.atan2(z + .5, x + .5); return h < 1.3 ? "inlay_command" : h > 4.1 ? "floor2_command" : Math.abs(Math.sin(t * 3)) < .3 ? "inlay_command" : "floor2_comms"; } if (h < 6.2) return "ivory_tile";
            String own = PrimeHallPlaces.ground(x, z); if (own != null) return own;
            if (w < 1) return "floor2_atrium"; if (w >= 5 && w < 6) return "floor2_atrium";
            if (w < 5) return Math.floorMod(x, 4) == 0 && Math.floorMod(z, 4) == 0 ? "inlay_atrium" : null;
            // the track below the beams and the two great axes
            if ((a == 16 && b <= 23 || b == 23 && a >= 4 && a <= 16 || a == 4 && b > 23)) return "floor2_atrium";
            if (a == 7 && b > 12 || b == 6 && a > 12 && a < 25) return Math.floorMod(a == 7 ? z : x, 3) == 0 ? "inlay_atrium" : "floor2_atrium"; if (a < 7 && b > 12 || b < 6 && a > 12 && a < 25) return (x + z & 1) == 0 ? "floor2_atrium" : null;
            return Math.floorMod(x, 6) == 0 || Math.floorMod(z, 6) == 0 ? "ivory_tile" : null;
        });
    }

    private static void spawns(Deck d) {
        for (int i = 0; i < 16; i++) { int k = i < 6 ? 0 : i < 12 ? 1 : 2, n = i - k * 6, x = k == 0 ? -12 : k == 1 ? 11 : new int[]{-5, -2, 1, 4}[n], z = k < 2 ? 12 + n * 2 + (n > 2 ? 1 : 0) : 7;
            d.spawns.add(new Deck.Mark("spawn" + i, Room.ATRIUM, x + .5, F, z + .5, (float) Math.toDegrees(Math.atan2(x + .5, 18 - z - .5)))); d.reserved.add(Deck.key(x, 0, z)); }
    }
}
