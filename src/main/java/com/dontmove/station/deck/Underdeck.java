package com.dontmove.station.deck;

import com.dontmove.core.Layout;

import java.util.HashSet;
import java.util.Set;

/**
 * The service run below the main floor: a low, dim tunnel from the cargo hold under Waste, Life Support and the Reactor to
 * Engineering, with a stair down in four of them. Everybody can use it; it is the quiet way round.
 */
final class Underdeck {
    private static final int LOW = Deck.LOW, F = Deck.F;
    /** Tunnel cells, inclusive: x0, z0, x1, z1. */
    private static final int[][] SHIP_RUN = {{-45, 32, -24, 34}, {-26, 32, -24, 48}, {-26, 46, 38, 48}, {36, 30, 38, 48}, {36, 30, 48, 32}};
    /** Top step low corner, direction down; two wide. */
    private static final Object[][] SHIP_STAIR = {{-51, 32, "east"}, {-32, 40, "east"}, {31, 38, "east"}, {54, 31, "west"}};
    /** Asterion Prime: a loop below the southern half with a branch to the Great Hall and seven stairs. */
    private static final int[][] PRIME_RUN = {{-50, 47, -46, 49}, {-48, 47, -46, 101}, {-48, 99, 1, 101}, {-1, 96, 49, 98}, {-1, 30, 1, 101}, {47, 45, 49, 98}, {47, 45, 80, 47}, {-16, 99, -14, 112}};
    private static final Object[][] PRIME_STAIR = {{-56, 47, "east"}, {-55, 86, "east"}, {-8, 110, "west"}, {55, 84, "west"}, {40, 54, "east"}, {86, 45, "west"}, {-7, 32, "east"}};
    private static int[][] run() { return Frame.map == Layout.NOVA ? new int[0][] : Frame.map == Layout.PRIME ? PRIME_RUN : SHIP_RUN; }
    private Underdeck() {}

    /** Columns room files must leave alone: the four stair openings. */
    static void build(Deck d) {
        Set<Long> in = new HashSet<>();
        for (int[] r : run()) for (int x = r[0]; x <= r[2]; x++) for (int z = r[1]; z <= r[3]; z++) in.add(Deck.key(x, 0, z));
        for (int x = Frame.map.minX; x < Frame.map.minX + Frame.map.w; x++) for (int z = Frame.map.minZ; z < Frame.map.minZ + Frame.map.d; z++) {
            boolean here = in.contains(Deck.key(x, 0, z)), near = here; for (int i = -1; i <= 1 && !near; i++) for (int j = -1; j <= 1; j++) near |= in.contains(Deck.key(x + i, 0, z + j));
            if (!near) continue;
            for (int y = LOW - 1; y < F - 1; y++) d.set(x, y, z, here && y >= LOW && y < LOW + 4 ? null : y == LOW - 1 && here ? (x + z) % 9 == 0 ? "inlay_engineering" : "catwalk" : y == F - 2 ? "titanium_panel" : y == LOW + 1 && Math.floorMod(x + z, 7) == 0 ? "strip_life" : "titanium_tile");
            if (here) d.set(x, LOW - 2, z, "hull_dark");
            if (here && y0(x, z)) d.set(x, F - 2, z, "lamp_warm");
        }
        // pipes along the ceiling edge of the long runs
        for (int[] r : run()) { boolean alongX = r[2] - r[0] > r[3] - r[1]; for (int i = alongX ? r[0] : r[1]; i <= (alongX ? r[2] : r[3]); i++) { int x = alongX ? i : r[0], z = alongX ? r[1] : i; if (d.get(x, LOW + 3, z) == null) d.set(x, LOW + 3, z, i % 11 == 0 ? "pipe_reactor" : "pipe_alu"); } }
        for (Object[] s : Frame.map == Layout.PRIME ? PRIME_STAIR : SHIP_STAIR) stair(d, (int) s[0], (int) s[1], (String) s[2]);
    }
    private static boolean y0(int x, int z) {
        if (Frame.map == Layout.PRIME) for (int[] r : PRIME_RUN) if (x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3]) { boolean ax = r[2] - r[0] > r[3] - r[1]; if (ax ? Math.floorMod(x, 10) == 4 && z == r[1] + 1 : Math.floorMod(z, 10) == 9 && x == r[0] + 1) return true; }
        if (Frame.map == Layout.PRIME) return false;
        return Math.floorMod(x, 10) == 4 && (z == 33 || z == 47) || Math.floorMod(z, 10) == 9 && (x == -25 || x == 37) || x == 42 && z == 31; }

    private static void stair(Deck d, int x, int z, String dir) {
        int ax = View.dx(dir); String up = View.opp(dir);
        for (int i = -1; i <= 7; i++) for (int w = -1; w <= 2; w++) {
            int X = x + ax * i, Z = z + w, y = F - 1 - i; boolean side = w < 0 || w > 1, open = i >= 0 && i <= 5;
            if (open && !side) {
                for (int k = LOW - 1; k < y; k++) d.set(X, k, Z, "titanium_panel");
                d.set(X, y, Z, "titanium_stairs[facing=" + up + "]"); for (int k = y + 1; k <= F + 2; k++) if (k < F - 1 || i < 6) d.set(X, k, Z, (String) null);
            } else if (open || i > 5) { for (int k = LOW - 1; k < F - 1; k++) if (side && d.get(X, k, Z) != null || side && open) if (!tunnel(X, Z) || k < LOW) d.set(X, k, Z, k % 3 == 0 ? "titanium_panel" : "titanium"); }
            if (open && side) { d.set(X, F - 1, Z, "hazard"); d.set(X, F, Z, "rail_metal"); }
            if (i == 6 && !side) { d.set(X, F - 1, Z, "hazard"); d.set(X, F, Z, "rail_metal"); for (int k = LOW; k < LOW + 4; k++) d.set(X, k, Z, (String) null); }
            if (i == 7 && !side) for (int k = LOW; k < LOW + 4; k++) d.set(X, k, Z, (String) null);
            if (i <= 6) d.reserved.add(Deck.key(X, 0, Z));
        }
        for (int w = 0; w < 2; w++) for (int i = 1; i <= 2; i++) d.reserved.add(Deck.key(x - ax * i, 0, z + w));
    }
    static boolean tunnel(int x, int z) { for (int[] r : run()) if (x >= r[0] && x <= r[2] && z >= r[1] && z <= r[3]) return true; return false; }
}
