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

    /** A task place dressed on both sides is easier to read: one tall unit with a screen. */
    static void unit(View v, int x, int z, String facing) { v.put(x, z, WorksKit.at("rack_" + v.k, facing)); v.put(x, F + 1, z, "screen_" + v.k); v.put(x, F + 2, z, "titanium_panel"); }
    static void low(View v, int x, int z, String facing, boolean gun) { v.put(x, z, WorksKit.at("locker_low", facing)); if (gun) v.weapon(x, F + 1, z); else v.prop(x, F + 1, z); }
}
