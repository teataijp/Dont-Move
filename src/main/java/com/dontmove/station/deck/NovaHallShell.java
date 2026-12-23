package com.dontmove.station.deck;

/** The tide pool west of the middle: a round basin with the moon over it, and high above, on four posts, the mirror that turns with the sun. */
final class NovaHallShell {
    private static final int F = Deck.F;
    /** Middle cell of the pool, radius of the inner end and growth per turn. */
    static final int X = -18, Z = -11;
    static final double R0 = 4.2, GROW = 2.15, END = 486;
    /** Arches: bearing along the curl, half width in blocks, height. */
    private static final double[][] ARCH = {{337, 2.3, 3.6}, {196, 2.3, 4.6}, {428, 1.9, 3}};
    private NovaHallShell() {}

    static double rad(int x, int z) { return Math.hypot(x - X, z - Z); }
    static double angle(int x, int z) { return (Math.toDegrees(Math.atan2(z - Z, x - X)) + 360) % 360; }
    static boolean pool(int x, int z) { return rad(x, z) < 3.2; }

    static void build(View v) {
        // four slim posts carry the mirror's seat; between them the hall is open from wall to wall
        for (int[] c : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) for (int y = 0; y < 15; y++) v.set(X + c[0], F + y, Z + c[1], y == 0 ? "titanium" : y == 14 ? "strip_command" : y == 1 || y == 13 ? "ivory_panel" : "ivory_rib");
        pool(v); ring(v);
        v.machine(X, F + 5, Z, "tides"); v.machine(X, F + 17, Z, "heliostat");
    }
    private static void pool(View v) {
        for (int x = X - 3; x <= X + 3; x++) for (int z = Z - 3; z <= Z + 3; z++) if (pool(x, z)) { v.set(x, F - 1, z, null); v.set(x, F - 2, z, "floor2_life"); }
        for (int y = -1; y < 4; y++) v.set(X, F + y, Z, y == 3 ? "ivory_panel" : y < 1 ? "titanium" : "strip_command");
        v.set(X, F + 4, Z, "ivory");
    }
    /** Seat of the mirror on top of the tower: a ring one block wide. */
    private static void ring(View v) {
        for (int x = X - 5; x <= X + 5; x++) for (int z = Z - 5; z <= Z + 5; z++) { double r = rad(x, z); if (r >= 3.3 && r < 4.4 && v.free(x, F + 15, z)) v.set(x, F + 15, z, (x + z & 3) == 0 ? "ivory_panel" : "ivory"); }
    }
}
