package com.dontmove.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Floor plan of Asterion: a long vessel, bow to the north, instead of the first deck's wheel. Pure data that every system
 * reads: the deck builder, the Tab map, acoustics, ambience and the lobby model. Units are blocks, north is -Z.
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

    /** An opening through a wall. alongX is the direction of the wall. upper ones are at the walkway level. */
    public record Door(Room a, Room b, int x0, int z0, int x1, int z1, boolean alongX, boolean upper) {
        public double cx() { return (x0 + x1) / 2.0; }
        public double cz() { return (z0 + z1) / 2.0; }
        public double half() { return (alongX ? x1 - x0 : z1 - z0) / 2.0; }
    }

    /** Cells covered by the raster below. */
    public static final int MINX = -76, MINZ = -68, W = 152, D = 136;
    /** Walkway level: feet height above the main floor. */
    public static final int UPPER = 6;

    public static final List<Zone> ZONES = new ArrayList<>();
    public static final List<Door> DOORS = new ArrayList<>();
    private static final byte[] CELL = new byte[W * D], NEAR = new byte[W * D];
    private static final short[] EDGE = new short[W * D];
    private static final double[] CX = new double[13], CZ = new double[13];

    private static void zone(String name, Room room, int ceiling, double cx, double cz, double... outline) { ZONES.add(new Zone(ZONES.size() + 1, name, room, ceiling, cx, cz, outline)); }
    private static void door(Room a, Room b, int x0, int z0, int x1, int z1, boolean alongX) { DOORS.add(new Door(a, b, x0, z0, x1, z1, alongX, false)); }
    private static void upper(Room a, Room b, int x0, int z0, int x1, int z1, boolean alongX) { DOORS.add(new Door(a, b, x0, z0, x1, z1, alongX, true)); }

    static {
        // ---- rooms, in Room order
        zone("Central Atrium", Room.ATRIUM, 22, 0, 4, -10, -19, 10, -19, 15, -14, 15, 21, 10, 26, -10, 26, -15, 21, -15, -14);
        zone("Command", Room.COMMAND, 13, 0, -40, -15, -28, 15, -28, 15, -42, 6, -57, -6, -57, -15, -42);
        zone("Communications", Room.COMMUNICATIONS, 11, 35, -41, 19, -30, 50, -30, 50, -47, 44, -53, 29, -53, 19, -42);
        zone("Laboratory", Room.LABORATORY, 11, 55, -11, 44, -26, 60, -26, 66, -20, 66, -2, 60, 4, 44, 4);
        zone("Medical", Room.MEDICAL, 10, 26, -7, 17, -19, 35, -19, 35, 6, 17, 6);
        zone("Engineering", Room.ENGINEERING, 13, 50, 17, 17, 8, 64, 8, 64, 30, 58, 36, 42, 36, 42, 24, 17, 24);
        zone("Reactor", Room.REACTOR, 18, 27, 42, 22, 27, 32, 27, 40, 35, 40, 49, 32, 57, 22, 57, 14, 49, 14, 35);
        zone("Life Support", Room.LIFE_SUPPORT, 11, 0, 43, -12, 30, 12, 30, 12, 52, 6, 58, -6, 58, -12, 52);
        zone("Waste", Room.WASTE, 12, -24, 40, -34, 24, -17, 24, -17, 28, -14, 28, -14, 48, -22, 56, -34, 56);
        zone("Cargo", Room.CARGO, 15, -50, 18, -64, 8, -17, 8, -17, 22, -36, 22, -36, 36, -56, 36, -64, 28);
        zone("Cafeteria", Room.CAFETERIA, 12, -26, -7, -35, -19, -17, -19, -17, 6, -35, 6);
        zone("Hydroponics", Room.HYDROPONICS, 14, -55, -11, -44, -26, -58, -26, -66, -18, -66, -2, -60, 4, -44, 4);
        zone("Lounge", Room.LOUNGE, 10, -34, -41, -19, -30, -19, -42, -27, -52, -43, -52, -50, -45, -50, -30);
        // ---- corridors
        zone("Foyer", Room.ATRIUM, 9, 0, -23.5, -11, -26, 11, -26, 11, -21, -11, -21);
        zone("Fore passage west", Room.ATRIUM, 8, -26, -23.5, -42, -26, -11, -26, -11, -21, -42, -21);
        zone("Fore passage east", Room.ATRIUM, 8, 26, -23.5, 11, -26, 42, -26, 42, -21, 11, -21);
        zone("West gallery", Room.ATRIUM, 8, -39.5, -8, -42, -21, -37, -21, -37, 6, -42, 6);
        zone("East gallery", Room.ATRIUM, 8, 39.5, -8, 37, -21, 42, -21, 42, 6, 37, 6);
        // ---- openings on the main floor
        Room at = Room.ATRIUM, co = Room.COMMAND, cm = Room.COMMUNICATIONS, la = Room.LABORATORY, me = Room.MEDICAL, en = Room.ENGINEERING, re = Room.REACTOR, li = Room.LIFE_SUPPORT, wa = Room.WASTE, ca = Room.CARGO, cf = Room.CAFETERIA, hy = Room.HYDROPONICS, lo = Room.LOUNGE;
        door(at, at, -8, -21, -4, -19, true); door(at, at, 4, -21, 8, -19, true);   // foyer to atrium, either side of its screen
        door(at, co, -3, -28, 3, -26, true);
        door(co, lo, -19, -38, -15, -34, false); door(co, cm, 15, -36, 19, -32, false);
        door(at, lo, -32, -30, -27, -26, true); door(at, cm, 24, -30, 29, -26, true);
        door(lo, hy, -49, -30, -45, -26, true); door(cm, la, 45, -30, 49, -26, true);
        door(at, hy, -44, -17, -42, -12, false); door(at, la, 42, -9, 44, -4, false);
        door(at, cf, -37, -4, -35, 1, false); door(at, me, 35, -17, 37, -12, false);
        door(cf, at, -17, -12, -15, -7, false); door(me, at, 15, -3, 17, 2, false);
        door(cf, ca, -25, 6, -20, 8, true); door(me, en, 27, 6, 32, 8, true);
        door(at, ca, -42, 6, -37, 8, true); door(at, en, 37, 6, 42, 8, true);
        door(ca, at, -17, 13, -15, 18, false); door(en, at, 15, 14, 17, 19, false);
        door(hy, ca, -59, 4, -54, 8, true); door(la, en, 52, 4, 57, 8, true);
        door(at, li, -6, 26, -1, 30, true);
        door(ca, wa, -30, 22, -25, 24, true); door(ca, wa, -36, 28, -34, 33, false);
        door(wa, li, -14, 34, -12, 39, false); door(li, re, 12, 42, 14, 47, false);
        door(en, re, 23, 24, 28, 27, true);
        // ---- openings on the walkway level
        upper(at, cf, -17, -2, -15, 2, false); upper(at, me, 15, -12, 17, -8, false);
        upper(at, ca, -17, 9, -15, 12, false); upper(at, en, 15, 9, 17, 12, false);
        upper(en, re, 30, 24, 33, 28, true); upper(at, li, 2, 26, 6, 30, true);

        for (int z = 0; z < D; z++) for (int x = 0; x < W; x++) for (Zone q : ZONES) if (q.contains(x + MINX + .5, z + MINZ + .5)) { CELL[x + z * W] = (byte) q.index; break; }
        // nearest zone and distance (in thirds of a block) from every cell; two sweeps of a 3-4 chamfer
        for (int i = 0; i < W * D; i++) { NEAR[i] = CELL[i]; EDGE[i] = (short) (CELL[i] != 0 ? 0 : 9999); }
        int[][] n = {{-1, 0, 3}, {0, -1, 3}, {-1, -1, 4}, {1, -1, 4}};
        for (int pass = 0; pass < 2; pass++) for (int k = 0; k < W * D; k++) {
            int i = pass == 0 ? k : W * D - 1 - k, x = i % W, z = i / W, s = pass == 0 ? 1 : -1;
            for (int[] o : n) { int X = x + o[0] * s, Z = z + o[1] * s; if (X < 0 || Z < 0 || X >= W || Z >= D) continue; int e = EDGE[X + Z * W] + o[2]; if (e < EDGE[i]) { EDGE[i] = (short) e; NEAR[i] = NEAR[X + Z * W]; } }
        }
        for (Zone q : ZONES) if (!q.corridor()) { CX[q.room.ordinal()] = q.cx; CZ[q.room.ordinal()] = q.cz; }
    }

    private static int i(double x, double z) { int a = (int) Math.floor(x) - MINX, b = (int) Math.floor(z) - MINZ; return a < 0 || b < 0 || a >= W || b >= D ? -1 : a + b * W; }
    /** Footprint covering a cell, or null for walls and space. */
    public static Zone zone(double x, double z) { int i = i(x, z); return i < 0 || CELL[i] == 0 ? null : ZONES.get(CELL[i] - 1); }
    /** Closest footprint, whatever the distance. */
    public static Zone nearest(double x, double z) { int i = i(x, z); return i < 0 ? null : ZONES.get(NEAR[i] - 1); }
    /** Blocks from a cell to the closest footprint; 0 inside one, large outside the plan. */
    public static double away(double x, double z) { int i = i(x, z); return i < 0 ? 999 : EDGE[i] / 3.0; }
    /** Room at a position, walls included, or null in space. */
    public static Room room(double x, double z) { return away(x, z) <= 3.4 ? nearest(x, z).room : null; }
    public static double centreX(Room r) { return CX[r.ordinal()]; }
    public static double centreZ(Room r) { return CZ[r.ordinal()]; }
    public static Zone of(Room r) { return ZONES.get(r.ordinal()); }
    public static Zone named(String n) { for (Zone z : ZONES) if (z.name.equals(n)) return z; throw new IllegalArgumentException(n); }
}
