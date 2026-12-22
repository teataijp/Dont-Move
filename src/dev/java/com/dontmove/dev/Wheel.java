package com.dontmove.dev;

import com.dontmove.core.Room;

/** Bearings and radii on the first map, for fixtures that stand people at fixed places there. */
final class Wheel {
    private Wheel() {}
    static double bearing(Room r) { return Math.max(0, r.ordinal() - 1) * 30.0; }
    static double x(Room r, double radius, double off) { return Math.sin(Math.toRadians(bearing(r) + off)) * radius; }
    static double z(Room r, double radius, double off) { return -Math.cos(Math.toRadians(bearing(r) + off)) * radius; }
}
