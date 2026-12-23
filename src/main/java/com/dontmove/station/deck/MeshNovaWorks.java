package com.dontmove.station.deck;

/** Moving set pieces of the fourth map. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshNovaWorks {
    private MeshNovaWorks() {}
    /** Half extents of what is drawn around the host block: x/z, down, up. */
    static double[] bounds(String kind) { return new double[]{5, 7, 5}; }
    static void build(String kind, Meshes.Pen p, double t) {}
}
