package com.dontmove.station.deck;

import com.dontmove.core.Plan;
import com.dontmove.core.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/** Drawing helpers for one room, in world coordinates. Room files draw through this, so mistakes surface in the layout checks. */
final class View {
    static final int F = Deck.F;
    /** Feet height on walkways and galleries. */
    static final int UP = F + Plan.UPPER;
    static final List<String> PROBLEMS = new ArrayList<>();
    final Deck d; final Room room; final String k; final SplittableRandom rnd;
    private final String area;

    View(Deck d, Room room, String area) { this.d = d; this.room = room; k = Frame.key(room); this.area = area; rnd = new SplittableRandom(room.ordinal() * 7919L + 17); }

    static float yaw(String facing) { return switch (Defs.dir(facing)) { case 0 -> 180; case 1 -> -90; case 2 -> 0; default -> 90; }; }
    static String opp(String f) { return Defs.DIRS[(Defs.dir(f) + 2) & 3]; }
    static String cw(String f) { return Defs.DIRS[(Defs.dir(f) + 1) & 3]; }
    static int dx(String f) { return switch (f) { case "east" -> 1; case "west" -> -1; default -> 0; }; }
    static int dz(String f) { return switch (f) { case "south" -> 1; case "north" -> -1; default -> 0; }; }

    // ---- blocks
    Spec get(int x, int y, int z) { Spec s = d.get(x, y, z); return s; }
    boolean free(int x, int y, int z) { if (d.sealed(x, y, z)) return false; Spec s = get(x, y, z); return s == null || s.def != null && (s.def.decal || s.def.id.startsWith("rug_")); }
    void set(int x, int y, int z, String s) { if (!d.sealed(x, y, z)) d.set(x, y, z, s == null ? null : d.spec(s)); }
    void box(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
    }
    /** Furniture: refuses walls, other furniture and reserved floor, so authoring mistakes surface in the tests. */
    void put(int x, int y, int z, String s) {
        if (!free(x, y, z)) { bad(s, x, y, z, "on " + get(x, y, z)); return; }
        if (y < F + 3 && d.reserved.contains(Deck.key(x, 0, z)) && !d.spec(s).def.kind.equals("neon") && !d.spec(s).def.id.startsWith("banner")) { bad(s, x, y, z, "in reserved space"); return; }
        set(x, y, z, s);
    }
    void put(int x, int z, String s) { put(x, F, z, s); }
    void row(int x0, int z0, int x1, int z1, String s) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) put(x, F, z, s); }
    void fill(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) put(x, y, z, s);
    }
    void bad(String s, int x, int y, int z, String why) { PROBLEMS.add(room + ": " + s + " at " + x + "," + y + "," + z + " " + why); }
    void floor(int x, int z, String s) { Spec b = get(x, F - 1, z); if (b != null && b.def != null && b.def.id.startsWith("floor")) set(x, F - 1, z, s); }

    interface Cell { String at(int x, int z); }
    /** Repaints the floor of this room's footprints (corridors included for the Atrium). Null keeps what is there. */
    void floors(Cell c) { cells((x, z) -> { String s = c.at(x, z); if (s != null) floor(x, z, s); return null; }); }
    /** Replaces the ceiling course of this room where it is still plain ceiling, or draws at another height into free air. "air" clears. */
    void ceiling(int y, Cell c) {
        cells((x, z) -> { String s = c.at(x, z); if (s != null && (y == F + Plan.zone(x + .5, z + .5).ceiling || get(x, y, z) == null)) set(x, y, z, s.equals("air") ? null : s); return null; });
    }
    /** Calls c for every cell of the room. */
    void cells(Cell c) { for (int x = Plan.MINX; x < Plan.MINX + Plan.W; x++) for (int z = Plan.MINZ; z < Plan.MINZ + Plan.D; z++) { Plan.Zone q = Plan.zone(x + .5, z + .5); if (q != null && q.room == room) c.at(x, z); } }
    static boolean inZone(int x, int z, String name) { Plan.Zone q = Plan.zone(x + .5, z + .5); return q != null && q.name.equals(name); }

    // ---- fixed data
    Deck.Mark mark(String n, double x, double y, double z, String facing) { return new Deck.Mark(n, room, x + .5, y, z + .5, yaw(facing)); }
    /** Keeps floor columns clear up to head height. */
    void reserve(int x0, int z0, int x1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
            for (int y = F; y < F + 3; y++) if (!free(x, y, z)) bad("reserve", x, y, z, "blocked by " + get(x, y, z));
            d.reserved.add(Deck.key(x, 0, z));
        }
    }
    /** Like reserve but tolerates what already stands there. */
    void reserve2(int x0, int z0, int x1, int z1) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) d.reserved.add(Deck.key(x, 0, z)); }
    /** A 2x2 workstation with its low corner at x,z plus two clear blocks in front. facing is where the user stands. */
    void task(String name, int x, int z, String facing) {
        int ux = dx(facing), uz = dz(facing);
        reserve(x, z, x + 1, z + 1); reserve(x + (ux > 0 ? 2 : 0) + (ux < 0 ? -2 : 0), z + (uz > 0 ? 2 : 0) + (uz < 0 ? -2 : 0), x + 1 + (ux > 0 ? 2 : 0) + (ux < 0 ? -2 : 0), z + 1 + (uz > 0 ? 2 : 0) + (uz < 0 ? -2 : 0));
        d.tasks.add(mark("task/" + name, x + .5, F, z + .5, facing));
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) floor(x + i, z + j, "floor2_" + k);
        for (int i = 0; i < 2; i++) for (int j = 0; j < 2; j++) if (free(x + i, F, z + j)) set(x + i, F, z + j, "outline");
    }
    void area(int task, int x, int z) {
        d.tasks.add(mark("task/" + task + "/" + room.name().toLowerCase(java.util.Locale.ROOT), x, F, z, "south"));
        reserve(x - 1, z - 1, x + 1, z + 1);
    }
    void prop(double x, double y, double z) { d.props.add(new Deck.Mark(area, room, x + .5, y, z + .5, rnd.nextInt(360) - 180)); }
    void weapon(double x, double y, double z) { d.weapons.add(new Deck.Mark("weapon/" + k + "/" + d.weapons.size(), room, x + .5, y, z + .5, rnd.nextInt(360) - 180)); }
    void hazard(String n, Hazard.Kind kind, double[] b, double[] dir, int period, int warn, int on, int offset, double dmg) {
        d.hazards.add(new Hazard(k + "/" + n, kind, room, b, dir, period, warn, on, offset, (float) dmg));
    }
    void machine(int x, int y, int z, String kind) { machine(x, y, z, kind, "south"); }
    /** Machines are modelled facing south. */
    void machine(int x, int y, int z, String kind, String facing) { set(x, y, z, "machine[facing=" + facing + ",kind=" + Meshes.index(kind) + "]"); }

    // ---- furniture
    void table(int x, int z, String type) { put(x, z, type); prop(x, F + 1, z); }
    void counter(int x0, int z0, int x1, int z1, String facing) { counter(x0, z0, x1, z1, facing, 2); }
    /** Every n-th cell becomes a prop spot. */
    void counter(int x0, int z0, int x1, int z1, String facing, int every) {
        int i = 0;
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++, i++) { put(x, z, "counter_" + k + "[facing=" + facing + "]"); if (every > 0 && i % every == 0) prop(x, F + 1, z); }
    }
    void shelf(int x, int y, int z, String facing, boolean gun) {
        put(x, y, z, (room.masking > .25f ? "shelf_dark" : "shelf") + "[facing=" + facing + "]"); double ox = dx(facing) * .1, oz = dz(facing) * .1;
        if (gun) weapon(x + ox, y + .1, z + oz); else prop(x + ox, y + .1, z + oz);
        prop(x + ox, y + .57, z + oz);
    }
    void drawers(int x, int z, String facing, boolean gun) { put(x, z, "drawers[facing=" + facing + "]"); if (gun) weapon(x, F + 1, z); else prop(x, F + 1, z); }
    /** A sofa run along the wall behind it, with armrests at both ends. */
    void sofa(int x0, int z0, int x1, int z1, String facing) {
        boolean first = true;
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
            boolean end = first || x == Math.max(x0, x1) && z == Math.max(z0, z1); first = false;
            put(x, z, "sofa_" + k + (end ? "_arm" : "") + "[facing=" + facing + "]");
        }
    }
    void rug(int x0, int z0, int x1, int z1) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) if (free(x, F, z)) set(x, F, z, "rug_" + k); }
    void pot(int x, int z, String plant) { put(x, z, "planter_" + (room.masking > .25f || k.equals("lounge") || k.equals("comms") || k.equals("command") ? "titanium" : "ivory")); put(x, F + 1, z, plant); }

    /** Bonsai-like tree in a raised bed. leaf is the canopy block, h the trunk height. */
    void tree(int x, int z, String leaf, int h, int bed) {
        for (int i = -bed; i <= bed; i++) for (int j = -bed; j <= bed; j++) {
            if (bed > 1 && Math.abs(i) == bed && Math.abs(j) == bed) continue;
            put(x + i, z + j, "planter_ivory");
            if (i != 0 || j != 0) { int c = rnd.nextInt(9); if (c < 7) put(x + i, F + 1, z + j, c < 4 ? "fern" : c == 4 ? "flower_magenta" : c == 5 ? "flower_white" : "flower_violet"); }
        }
        for (int y = 1; y <= h; y++) put(x, F + y, z, "bark");
        int top = F + h; int[][] lobes = {{0, 1, 0, 2}, {-2, 0, 1, 2}, {2, 0, -1, 2}, {1, -1, 2, 1}, {-1, -1, -2, 1}};
        put(x - 1, top - 1, z, "bark[axis=x]"); put(x + 1, top, z, "bark[axis=x]");
        for (int[] l : lobes) for (int i = -l[3]; i <= l[3]; i++) for (int j = -1; j <= 1; j++) for (int m = -l[3]; m <= l[3]; m++) {
            double e = (i * i + m * m) / (l[3] + .35) / (l[3] + .35) + j * j * .55; if (e > 1) continue;
            int X = x + l[0] + i, Y = top + l[1] + j, Z = z + l[2] + m;
            if (Y > F + 2 && get(X, Y, Z) == null && rnd.nextInt(12) > 0) set(X, Y, Z, leaf);
        }
    }
    void shrub(int x, int y, int z, String leaf) { put(x, y, z, leaf); }
    /** Hanging light on a rod from the first solid block above. */
    void pendant(int x, int y, int z) { put(x, y, z, "chandelier"); for (int i = y + 1; i < y + 12 && free(x, i, z); i++) set(x, i, z, "rod"); }

    /** Facing for something hung on the wall next to this free cell, or null when there is none. */
    String wall(int x, int y, int z) { for (String f : Defs.DIRS) { Spec b = get(x - dx(f), y, z - dz(f)); if (b != null && b.opaque()) return f; } return null; }
    /** Hangs a facing block (screen, sconce, monitor) on the wall beside a free cell. */
    void onWall(int x, int y, int z, String id) { String f = wall(x, y, z); if (f == null) bad(id, x, y, z, "no wall"); else put(x, y, z, id + "[facing=" + f + "]"); }
    /** Two-block banner in the room colour, top at y. */
    void banner(int x, int y, int z) { String f = wall(x, y, z); if (f == null) { bad("banner", x, y, z, "no wall"); return; } put(x, y, z, "banner_" + k + "[facing=" + f + "]"); put(x, y - 1, z, "banner_" + k + "_low[facing=" + f + "]"); }
    /** Floor-to-ceiling column with light bars on its lower half. */
    void column(int x, int z, String body) { put(x, F, z, "titanium"); for (int y = 1; y < 5; y++) put(x, F + y, z, "strip_" + k); up(x, F + 5, z, body); }
    /** Waist-high planter wall with a frosted screen: breaks sight lines without closing a route. */
    void divider(int x0, int z0, int x1, int z1) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean end = x == x0 && z == z0 || x == x1 && z == z1; put(x, z, end ? "titanium_panel" : "panel_" + k);
            if (end) { put(x, F + 1, z, "strip_" + k); put(x, F + 2, z, "titanium_slab"); } else { put(x, F + 1, z, "partition"); put(x, F + 2, z, "partition"); }
        }
    }
    /** Solid partition from the floor to height h with a light bar at both ends. */
    void screen(int x0, int z0, int x1, int z1, int h) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) { boolean end = x == x0 && z == z0 || x == x1 && z == z1; for (int y = 0; y < h; y++) put(x, F + y, z, y == 0 ? "titanium" : end && y < h - 1 ? "strip_" + k : y == h - 1 ? "panel_" + k : "wall_" + k); }
    }
    /** Walkway floor (surface at UP) with rails along every open edge; leave gaps with railGap afterwards. */
    void walkway(int x0, int z0, int x1, int z1, String floor) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) if (free(x, UP - 1, z)) set(x, UP - 1, z, floor); }
    /** Rails on all cells of this room's walkways that border a drop. Call once after every walkway and stair is drawn. */
    void rails(String rail) {
        cells((x, z) -> {
            if (get(x, UP - 1, z) == null || Defs.boxes(get(x, UP - 1, z)).length == 0 || !free(x, UP, z) || d.stairs.contains(Deck.key(x, 0, z))) return null;
            for (String f : Defs.DIRS) { int X = x + dx(f), Z = z + dz(f); if (Plan.zone(X + .5, Z + .5) != null && get(X, UP - 1, Z) == null && get(X, UP, Z) == null && !d.stairs.contains(Deck.key(X, 0, Z))) { put(x, UP, z, rail); return null; } }
            return null;
        });
    }
    /**
     * Straight stairs from a walkway down to the main floor. (x, z) is the top step's low corner, dir points down the
     * flight, width runs along the other axis (towards +x or +z). Takes UPPER steps; two cells beyond the foot stay clear.
     */
    void flight(int x, int z, String dir, int width, String block, String side) {
        int ax = dx(dir), az = dz(dir), px = az != 0 ? 1 : 0, pz = ax != 0 ? 1 : 0; String up = opp(dir);
        for (int i = 0; i < Plan.UPPER; i++) for (int w = 0; w < width; w++) {
            int X = x + ax * i + px * w, Z = z + az * i + pz * w, y = UP - 1 - i;
            for (int h = F; h < y; h++) set(X, h, Z, h == F ? "titanium" : side);
            set(X, y, Z, block + "_stairs[facing=" + up + "]"); for (int h = y + 1; h < y + 4; h++) set(X, h, Z, null);
            d.stairs.add(Deck.key(X, 0, Z));
        }
        for (int w = 0; w < width; w++) { for (int i = 0; i < 2; i++) d.reserved.add(Deck.key(x + ax * (Plan.UPPER + i) + px * w, 0, z + az * (Plan.UPPER + i) + pz * w)); d.stairs.add(Deck.key(x - ax + px * w, 0, z - az + pz * w)); }
    }
    /** Fills upward from y until something solid. */
    void up(int x, int y, int z, String s) { for (; y < 90 && free(x, y, z); y++) put(x, y, z, s); }
    /** Upright cylinder of cells within radius. */
    void disc(double cx, double cz, double rad, int y0, int y1, String s) {
        for (int x = (int) (cx - rad - 1); x <= cx + rad + 1; x++) for (int z = (int) (cz - rad - 1); z <= cz + rad + 1; z++) if (Math.hypot(x - cx, z - cz) <= rad) for (int y = y0; y <= y1; y++) put(x, y, z, s);
    }
    void discFloor(double cx, double cz, double r0, double r1, String s) {
        for (int x = (int) (cx - r1 - 1); x <= cx + r1 + 1; x++) for (int z = (int) (cz - r1 - 1); z <= cz + r1 + 1; z++) { double r = Math.hypot(x - cx, z - cz); if (r >= r0 && r < r1) floor(x, z, s); }
    }
    /** Two-high shipping unit; long axis chosen by the extent, doors on the given end. */
    void container(int x0, int y, int z0, int x1, int z1, String colour, String doors) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            boolean end = switch (doors) { case "north" -> z == z0; case "south" -> z == z1; case "west" -> x == x0; default -> x == x1; };
            for (int i = 0; i < 2; i++) put(x, y + i, z, "container_" + colour + (end ? "_door" : "") + (i == 0 ? "_b" : "_t") + (end ? "[facing=" + doors + "]" : ""));
        }
    }
    void clear(int x0, int y0, int z0, int x1, int y1, int z1) { box(x0, y0, z0, x1, y1, z1, null); }
}
