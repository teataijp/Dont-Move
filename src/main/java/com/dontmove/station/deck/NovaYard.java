package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Asterion Nova: Cargo and Waste. */
final class NovaYard {
    static final int F = View.F;
    static final String[] C = {"teal", "rust", "white", "yellow"};
    private NovaYard() {}
    static void build(Deck d) {
        NovaYardCargo.build(new View(d, Room.CARGO, "engineering"));
        NovaYardWaste.build(new View(d, Room.WASTE, "engineering"));
    }

    // ---- shared pieces
    /** Stacked shipping units, one colour per tier and bay. Only the outer cells are drawn; nobody sees the rest. */
    static void stack(View v, int x0, int z0, int x1, int z1, int y0, int tiers, int seed, String doors) {
        for (int k = 0; k < tiers; k++) for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean in = x > x0 && x < x1 && z > z0 && z < z1; if (in) continue;
            boolean end = doors != null && switch (doors) { case "north" -> z == z0; case "south" -> z == z1; case "west" -> x == x0; default -> x == x1; };
            String c = C[Math.floorMod(seed + k * 3 + k / 2, 4)];
            for (int i = 0; i < 2; i++) v.put(x, y0 + 2 * k + i, z, "container_" + c + (end ? "_door" : "") + (i == 0 ? "_b" : "_t") + (end ? "[facing=" + doors + "]" : ""));
        }
    }
    static void air(View v, int x, int y, int z, String s) { YardKit.air(v, x, y, z, s); }
    static void lamp(View v, int x, int y, int z) { YardKit.lamp(v, x, y, z, "lamp_warm"); }
}
