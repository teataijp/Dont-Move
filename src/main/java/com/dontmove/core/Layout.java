package com.dontmove.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The maps a host can choose from, as floor plans: footprints, the openings between them and a raster for quick lookups.
 * Pure data that every system reads: Tab map, acoustics, ambience, lobby model. Units are blocks, north is -Z.
 * {@link #now()} is the map standing in this world; the server decides it and tells every client.
 */
public final class Layout {
    /** Anywhere two footprints meet openly. tx, tz run along the wall; y is the feet height above the main floor. */
    public record Link(Plan.Zone a, Plan.Zone b, double x, double z, double half, double tx, double tz, int y) {}

    /** The first Asterion: a wheel of twelve departments around the Atrium. */
    public static final Layout WHEEL = new Layout(0, "Asterion", wheel(), List.of());
    /** Asterion II: a long vessel, bow to the north. */
    public static final Layout SHIP = new Layout(1, "Asterion II", Plan.ZONES, Plan.DOORS);
    /** Asterion Prime: a palace of pavilions around a great hall, twice the length of the others. */
    public static final Layout PRIME = new Layout(2, "Asterion Prime", Grand.ZONES, Grand.DOORS);
    /** Asterion Nova: an uneven mix of the other three on one level, about the size of the first. */
    public static final Layout NOVA = new Layout(3, "Asterion Nova", Nova.ZONES, Nova.DOORS);
    public static final List<Layout> ALL = List.of(WHEEL, SHIP, PRIME, NOVA);
    private static volatile Layout now = WHEEL;

    public static Layout now() { return now; }
    public static void use(Layout l) { now = l; }
    public static Layout get(int i) { return ALL.get(Math.floorMod(i, ALL.size())); }

    public final int index;
    public final String title;
    public final List<Plan.Zone> zones;
    public final List<Link> links = new ArrayList<>();
    public final List<Plan.Door> doors;
    /** Raster bounds: every footprint plus ten blocks. */
    public final int minX, minZ, w, d;
    /** Middle of the plan and half its longer side, for everything that shows it whole. */
    public final double midX, midZ, reach;
    private final byte[] cell, near;
    private final short[] edge;

    private Layout(int index, String title, List<Plan.Zone> zones, List<Plan.Door> doors) {
        this.index = index; this.title = title; this.zones = zones; this.doors = doors;
        double x0 = 0, x1 = 0, z0 = 0, z1 = 0;
        for (Plan.Zone q : zones) { x0 = Math.min(x0, q.x0); x1 = Math.max(x1, q.x1); z0 = Math.min(z0, q.z0); z1 = Math.max(z1, q.z1); }
        minX = (int) Math.floor(x0) - 10; minZ = (int) Math.floor(z0) - 10; w = (int) Math.ceil(x1) + 10 - minX; d = (int) Math.ceil(z1) + 10 - minZ;
        boolean big = index > 1; midX = big ? (x0 + x1) / 2 : 0; midZ = big ? (z0 + z1) / 2 : 0; reach = big ? Math.max(x1 - x0, z1 - z0) / 2 : 62;
        cell = new byte[w * d]; near = new byte[w * d]; edge = new short[w * d];
        for (int z = 0; z < d; z++) for (int x = 0; x < w; x++) for (Plan.Zone q : zones) if (q.contains(x + minX + .5, z + minZ + .5)) { cell[x + z * w] = (byte) q.index; break; }
        // nearest zone and distance (in thirds of a block) from every cell; two sweeps of a 3-4 chamfer
        for (int i = 0; i < w * d; i++) { near[i] = cell[i]; edge[i] = (short) (cell[i] != 0 ? 0 : 9999); }
        int[][] n = {{-1, 0, 3}, {0, -1, 3}, {-1, -1, 4}, {1, -1, 4}};
        for (int pass = 0; pass < 2; pass++) for (int k = 0; k < w * d; k++) {
            int i = pass == 0 ? k : w * d - 1 - k, x = i % w, z = i / w, s = pass == 0 ? 1 : -1;
            for (int[] o : n) { int X = x + o[0] * s, Z = z + o[1] * s; if (X < 0 || Z < 0 || X >= w || Z >= d) continue; int e = edge[X + Z * w] + o[2]; if (e < edge[i]) { edge[i] = (short) e; near[i] = near[X + Z * w]; } }
        }
        for (Plan.Door o : doors) {
            Plan.Zone a = o.alongX() ? zone(o.cx(), o.z0() - .5) : zone(o.x0() - .5, o.cz()), b = o.alongX() ? zone(o.cx(), o.z1() + .5) : zone(o.x1() + .5, o.cz());
            links.add(new Link(a, b, o.cx(), o.cz(), o.half(), o.alongX() ? 1 : 0, o.alongX() ? 0 : 1, o.upper() ? Plan.UPPER : 0));
        }
        if (doors.isEmpty()) { // every wheel department opens onto the promenade and both neighbours
            for (int i = 0; i < 12; i++) { double a = Math.toRadians(i * 30 + 15); links.add(new Link(zones.get(i + 1), zones.get((i + 1) % 12 + 1), Math.sin(a) * 43, -Math.cos(a) * 43, 3.5, Math.sin(a), -Math.cos(a), 0)); }
            for (int i = 0; i < 12; i++) { double a = Math.toRadians(i * 30); links.add(new Link(zones.get(i + 1), zones.get(0), Math.sin(a) * 30, -Math.cos(a) * 30, 3.5, Math.cos(a), Math.sin(a), 0)); }
        } else if (index == 1) { // corridors run into each other without a doorway
            Plan.Zone foyer = Plan.named("Foyer"), fw = Plan.named("Fore passage west"), fe = Plan.named("Fore passage east");
            links.add(new Link(foyer, fw, -11, -23.5, 2.5, 0, 1, 0)); links.add(new Link(foyer, fe, 11, -23.5, 2.5, 0, 1, 0));
            links.add(new Link(fw, Plan.named("West gallery"), -39.5, -21, 2.5, 1, 0, 0)); links.add(new Link(fe, Plan.named("East gallery"), 39.5, -21, 2.5, 1, 0, 0));
        }
    }

    private static List<Plan.Zone> wheel() {
        int[] ceiling = {22, 11, 9, 9, 8, 11, 16, 10, 10, 14, 9, 11, 9};
        List<Plan.Zone> out = new ArrayList<>();
        double[] hub = new double[96]; arc(hub, 0, 48, 30, 0, 360 - 7.5);
        out.add(new Plan.Zone(1, "Central Atrium", Room.ATRIUM, ceiling[0], 0, 0, hub));
        for (int i = 0; i < 12; i++) {
            double[] o = new double[28]; arc(o, 0, 5, 30, i * 30 - 15, i * 30 + 15); arc(o, 10, 9, 54, i * 30 + 15, i * 30 - 15);
            double a = Math.toRadians(i * 30); Room r = Room.values()[i + 1];
            out.add(new Plan.Zone(i + 2, r.title, r, ceiling[i + 1], Math.sin(a) * 43, -Math.cos(a) * 43, o));
        }
        return List.copyOf(out);
    }
    private static void arc(double[] o, int at, int n, double r, double from, double to) {
        for (int i = 0; i < n; i++) { double a = Math.toRadians(from + (to - from) * i / (n - 1)); o[at + i * 2] = Math.sin(a) * r; o[at + i * 2 + 1] = -Math.cos(a) * r; }
    }

    private int i(double x, double z) { int a = (int) Math.floor(x) - minX, b = (int) Math.floor(z) - minZ; return a < 0 || b < 0 || a >= w || b >= d ? -1 : a + b * w; }
    /** Footprint covering a cell, or null for walls and space. */
    public Plan.Zone zone(double x, double z) { int i = i(x, z); return i < 0 || cell[i] == 0 ? null : zones.get(cell[i] - 1); }
    /** Closest footprint, whatever the distance. */
    public Plan.Zone nearest(double x, double z) { int i = i(x, z); return i < 0 ? null : zones.get(near[i] - 1); }
    /** Blocks from a cell to the closest footprint; 0 inside one, large outside the plan. */
    public double away(double x, double z) { int i = i(x, z); return i < 0 ? 999 : edge[i] / 3.0; }
    /** Room at a position, walls included, or null in space. Corridors belong to the Atrium. */
    public Room room(double x, double z) {
        if (this == WHEEL) { // exact, so the first map is built and judged as it always was
            double r = Math.sqrt(x * x + z * z); if (r > 56) return null; if (r <= 30) return Room.ATRIUM;
            return Room.values()[Math.floorMod((int) Math.floor((Math.toDegrees(Math.atan2(x, -z)) + 15) / 30), 12) + 1];
        }
        return away(x, z) <= 3.4 ? nearest(x, z).room : null;
    }
    public Plan.Zone of(Room r) { return zones.get(r.ordinal()); }
}
