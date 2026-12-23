package com.dontmove.station.deck;

import com.dontmove.core.Layout;
import com.dontmove.core.Room;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The authored main deck of one map as plain data: a block grid, fixed anchors, vents and hazards. Built once, no Minecraft types. */
public final class Deck {
    public static final int MIN = -144, SIZE = 288, Y0 = 48, H = 64;
    /** Standing height in the tunnels under the main floor. */
    public static final int LOW = 58;
    /** Standing height on the main floor. */
    public static final int F = 64;
    /** Duct interior floor (feet) and grate height. */
    public static final int DUCT = 73, GRATE = 72;

    /** pos in world coordinates; yaw is Minecraft yaw. */
    public record Mark(String name, Room room, double x, double y, double z, float yaw) {}
    public record VentAt(int index, Room room, int x, int y, int z) {}

    private static final java.util.concurrent.atomic.AtomicReferenceArray<Deck> BUILT = new java.util.concurrent.atomic.AtomicReferenceArray<>(Layout.ALL.size());
    /** The deck of the map in play. */
    public static Deck get() { return get(Layout.now()); }
    /** Null until somebody has built it. */
    public static Deck built(Layout l) { return BUILT.get(l.index); }
    public static Deck get(Layout l) {
        Deck d = BUILT.get(l.index);
        if (d == null) synchronized (Deck.class) { d = BUILT.get(l.index); if (d == null) BUILT.set(l.index, d = new Deck(l)); }
        return d;
    }

    private final short[] grid = new short[SIZE * SIZE * H];
    private final List<Spec> palette = new ArrayList<>();
    private final Map<Spec, Short> index = new HashMap<>();
    private final Map<String, Spec> parsed = new HashMap<>();
    /** Columns that must stay clear between feet height and +3 (workstations, vent landings, spawns). */
    final Set<Long> reserved = new HashSet<>();
    /** Columns taken by stairs and their landings; rails leave them open. */
    final Set<Long> stairs = new HashSet<>();
    /** Duct columns (interior and shell) that later parts may not touch between the grates and the duct roof. */
    final Set<Long> ducts = new HashSet<>();
    /** Cells a door sign or clock needs; nothing else may go there. */
    final Set<Long> signs = new HashSet<>();
    boolean sealed(int x, int y, int z) { return signs.contains(key(x, y, z)) || y >= GRATE && y <= DUCT + 2 && ducts.contains(key(x, 0, z)); }
    public final List<Mark> spawns = new ArrayList<>(), weapons = new ArrayList<>(), props = new ArrayList<>(), tasks = new ArrayList<>();
    public final List<VentAt> vents = new ArrayList<>();
    public final List<Hazard> hazards = new ArrayList<>();

    /** Authoring mistakes found while building. */
    final List<String> problems = new ArrayList<>();
    public final Layout layout;

    private Deck(Layout l) {
        layout = l; palette.add(null);
        Frame.map = l; if (l == Layout.WHEEL) wheel(); else if (l == Layout.SHIP) ship(); else if (l == Layout.PRIME) prime(); else nova();
        parsed.clear();
    }
    private void wheel() {
        WheelShell.build(this);
        WheelDucts.build(this);
        WheelAtrium.build(this);
        WheelRooms.build(this);
        WheelSigns.build(this);
        Finish.fitSigns(this);
        Finish.connect(this);
        Finish.checkAnchors(this);
        WheelLights.solve(this);
    }
    private void ship() {
        Frame.build(this);
        Ducts.build(this);
        Underdeck.build(this);
        Concourse.build(this);
        Bow.build(this);
        West.build(this);
        Wards.build(this);
        Works.build(this);
        Exterior.build(this);
        Signs.build(this);
        Finish.fitSigns(this);
        Finish.connect(this);
        Finish.checkAnchors(this);
        Lights.solve(this);
    }

    private void prime() {
        Frame.build(this);
        Ducts.build(this);
        Underdeck.build(this);
        Tram.build(this);
        PrimeHall.build(this);
        PrimeWays.build(this);
        PrimeBow.build(this);
        PrimeWest.build(this);
        PrimeEast.build(this);
        PrimeWards.build(this);
        PrimeHull.build(this);
        Tram.check(this);
        Signs.build(this);
        Finish.fitSigns(this);
        Finish.connect(this);
        Finish.checkAnchors(this);
        Lights.solve(this);
    }

    private void nova() {
        Frame.build(this);
        Ducts.build(this);
        Tram.build(this);
        Signs.reserve(this);
        NovaHall.build(this);
        NovaBend.build(this);
        NovaFan.build(this);
        NovaBow.build(this);
        NovaGreen.build(this);
        NovaYard.build(this);
        NovaWorks.build(this);
        NovaWards.build(this);
        NovaHull.build(this);
        Tram.check(this);
        signs.clear();
        Signs.build(this);
        Finish.fitSigns(this);
        Finish.connect(this);
        Finish.checkAnchors(this);
        Lights.solve(this);
    }

    static boolean inside(int x, int y, int z) { return x >= MIN && x < MIN + SIZE && z >= MIN && z < MIN + SIZE && y >= Y0 && y < Y0 + H; }
    static int idx(int x, int y, int z) { return ((y - Y0) * SIZE + (z - MIN)) * SIZE + (x - MIN); }
    public static long key(int x, int y, int z) { return ((long) (x & 0xFFFFF) << 40) | ((long) (z & 0xFFFFF) << 12) | (y & 0xFFF); }

    Spec spec(String s) { return parsed.computeIfAbsent(s, Spec::parse); }
    public Spec get(int x, int y, int z) { return inside(x, y, z) ? palette.get(grid[idx(x, y, z)]) : null; }
    void set(int x, int y, int z, Spec s) {
        if (!inside(x, y, z)) throw new IllegalArgumentException("outside deck grid " + x + " " + y + " " + z);
        short i = 0;
        if (s != null) { Short k = index.get(s); if (k == null) { k = (short) palette.size(); palette.add(s); index.put(s, k); } i = k; }
        grid[idx(x, y, z)] = i;
    }
    void set(int x, int y, int z, String s) { set(x, y, z, s == null ? null : spec(s)); }
    public boolean opaque(int x, int y, int z) { Spec s = get(x, y, z); return s != null && s.opaque(); }
}
