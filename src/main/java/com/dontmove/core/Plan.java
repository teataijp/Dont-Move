package com.dontmove.core;

/**
 * The shapes floor plans are described with. {@link Layout} knows the map in play. Units are blocks, north is -Z.
 *
 * Zones are footprints in block edges (x0..x1 covers the cells x0 to x1-1). The two-block strips between them are walls,
 * openings are cut through those strips. Wider gaps between footprints are open space with windows on both sides.
 */
public final class Plan {
    private Plan() {}

    /** A footprint: an outline of x,z pairs in block edges. Corridors belong to the Atrium. ceiling is counted from the floor. */
    public static final class Zone {
        public final String name; public final Room room; public final int ceiling; public final double[] outline; public final int index;
        /** Middle of the footprint, always inside it. */
        public final double cx, cz;
        public double x0 = 1e9, z0 = 1e9, x1 = -1e9, z1 = -1e9;
        Zone(int index, String name, Room room, int ceiling, double cx, double cz, double... outline) {
            this.index = index; this.name = name; this.room = room; this.ceiling = ceiling; this.cx = cx; this.cz = cz; this.outline = outline;
            for (int i = 0; i < outline.length; i += 2) { x0 = Math.min(x0, outline[i]); x1 = Math.max(x1, outline[i]); z0 = Math.min(z0, outline[i + 1]); z1 = Math.max(z1, outline[i + 1]); }
        }
        public boolean corridor() { return index > 13; }
        boolean contains(double x, double z) {
            boolean in = false;
            for (int i = 0, j = outline.length - 2; i < outline.length; j = i, i += 2) {
                double ax = outline[i], az = outline[i + 1], bx = outline[j], bz = outline[j + 1];
                if (az > z != bz > z && x < (bx - ax) * (z - az) / (bz - az) + ax) in = !in;
            }
            return in;
        }
    }

    /** An opening through a wall. high is its clear height, 0 for the usual one. alongX is the direction of the wall. upper ones are at the walkway level. */
    public record Door(Room a, Room b, int x0, int z0, int x1, int z1, boolean alongX, boolean upper, int high) {
        Door(Room a, Room b, int x0, int z0, int x1, int z1, boolean alongX, boolean upper) { this(a, b, x0, z0, x1, z1, alongX, upper, 0); }
        public double cx() { return (x0 + x1) / 2.0; }
        public double cz() { return (z0 + z1) / 2.0; }
        public double half() { return (alongX ? x1 - x0 : z1 - z0) / 2.0; }
    }

    /** Walkway level: feet height above the main floor. */
    public static final int UPPER = 6;
}
