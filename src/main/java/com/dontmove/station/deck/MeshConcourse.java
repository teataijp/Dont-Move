package com.dontmove.station.deck;

/** Moving set pieces of Concourse. t is the machine clock in ticks; everything must be a pure function of it. */
final class MeshConcourse {
    private MeshConcourse() {}
    static double[] bounds(String kind) { return new double[]{5, 7, 5}; }
    static void build(String kind, Meshes.Pen p, double t) {}
}
