package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Asterion Nova: Engineering and Reactor. This file holds what the two share. */
final class NovaWorks {
    static final int F = View.F;
    private NovaWorks() {}
    static void build(Deck d) {
        NovaWorksEngine.build(new View(d, Room.ENGINEERING, "engineering"));
        NovaWorksCore.build(new View(d, Room.REACTOR, "engineering"));
    }

    /** A thick conduit, a plus in cross-section so that nobody finds room on top of it. Bands of light every few blocks. */
    static void conduit(View v, int x0, int y, int z0, int x1, int z1, String body, String band, int every) {
        boolean ew = x0 != x1; String ax = ew ? "x" : "z"; int n = Math.max(Math.abs(x1 - x0), Math.abs(z1 - z0)), sx = Integer.signum(x1 - x0), sz = Integer.signum(z1 - z0);
        for (int i = 0; i <= n; i++) {
            int x = x0 + sx * i, z = z0 + sz * i; boolean b = i % every == every / 2; String s = b ? band : body + "[axis=" + ax + "]";
            for (int k = -1; k <= 1; k++) { PrimeEast.air(v, x, F + y + k, z, s); if (k != 0) PrimeEast.air(v, x + (ew ? 0 : k), F + y, z + (ew ? k : 0), s); }
        }
    }
    /** A task place dressed on both sides is easier to read: one tall unit with a screen. */
    static void unit(View v, int x, int z, String facing) { v.put(x, z, PrimeEast.at("rack_" + v.k, facing)); v.put(x, F + 1, z, "screen_" + v.k); v.put(x, F + 2, z, "titanium_panel"); }
    static void crates(View v, int x, int z, int h, boolean gun) { for (int i = 0; i < h; i++) v.put(x, F + i, z, "crate"); if (gun) v.weapon(x, F + h, z); else v.prop(x, F + h, z); }
    static void barrel(View v, int x, int z) { v.put(x, z, "barrel"); v.prop(x, F + 1, z); }
    static void low(View v, int x, int z, String facing, boolean gun) { v.put(x, z, PrimeEast.at("locker_low", facing)); if (gun) v.weapon(x, F + 1, z); else v.prop(x, F + 1, z); }
    static void lamp(View v, int x, int y, int z) { v.put(x, y, z, "chandelier"); PrimeEast.hang(v, x, y + 1, z); }
}
