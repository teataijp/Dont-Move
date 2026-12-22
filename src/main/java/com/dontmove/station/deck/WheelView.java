package com.dontmove.station.deck;

import com.dontmove.core.Layout;
import com.dontmove.core.Room;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * A drawing frame for one room. Every department is authored in a canonical wedge: north rooms point at -Z, diagonal rooms
 * lean 30 degrees east of it. The view mirrors and quarter-turns that onto the real bearing without any rounding.
 */
final class WheelView {
    static final int F = Deck.F;
    final Deck d; final Room room; final String k; final boolean diag, mirror; final int q; final SplittableRandom rnd;
    private final String area;

    WheelView(Deck d, Room room, String key, String area) {
        this.d = d; this.room = room; k = key; this.area = area; int w = Math.max(0, (room.ordinal() - 1));
        diag = w % 3 != 0; mirror = w % 3 == 2; q = (mirror ? (w + 1) / 3 : w / 3) & 3; rnd = new SplittableRandom(w * 7919L + 17);
    }

    // ---- frame
    double bearing() { return diag ? 30 : 0; }
    int px(double r, double off) { return (int) Math.round(Math.sin(Math.toRadians(bearing() + off)) * r); }
    int pz(double r, double off) { return (int) Math.round(-Math.cos(Math.toRadians(bearing() + off)) * r); }
    int wx(int x, int z) { if (mirror) x = -x; return switch (q) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; }; }
    int wz(int x, int z) { if (mirror) x = -x; return switch (q) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; }; }
    double wxd(double x, double z) { if (mirror) x = -x; return switch (q) { case 1 -> -z; case 2 -> -x; case 3 -> z; default -> x; }; }
    double wzd(double x, double z) { if (mirror) x = -x; return switch (q) { case 1 -> x; case 2 -> -z; case 3 -> -x; default -> z; }; }
    static double r(double x, double z) { return Math.sqrt(x * x + z * z); }
    double off(double x, double z) { return Math.toDegrees(Math.atan2(x, -z)) - bearing(); }
    float yaw(String facing) { return switch (Defs.dir(d.spec("chair[facing=" + facing + "]").turn(mirror, q).get("facing"))) { case 0 -> 180; case 1 -> -90; case 2 -> 0; default -> 90; }; }
    static String opp(String f) { return Defs.DIRS[(Defs.dir(f) + 2) & 3]; }
    static String cw(String f) { return Defs.DIRS[(Defs.dir(f) + 1) & 3]; }
    static int dx(String f) { return switch (f) { case "east" -> 1; case "west" -> -1; default -> 0; }; }
    static int dz(String f) { return switch (f) { case "south" -> 1; case "north" -> -1; default -> 0; }; }

    // ---- blocks
    Spec get(int x, int y, int z) { Spec s = d.get(wx(x, z), y, wz(x, z)); return s; }
    boolean free(int x, int y, int z) { if (d.sealed(wx(x, z), y, wz(x, z))) return false; Spec s = get(x, y, z); return s == null || s.def != null && (s.def.decal || s.def.id.startsWith("rug_")); }
    void set(int x, int y, int z, String s) { if (!d.sealed(wx(x, z), y, wz(x, z))) d.set(wx(x, z), y, wz(x, z), s == null ? null : d.spec(s).turn(mirror, q)); }
    void box(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
    }
    /** Furniture: refuses walls, other furniture and reserved floor, so authoring mistakes surface in the tests. */
    void put(int x, int y, int z, String s) {
        if (!free(x, y, z)) { bad(s, x, y, z, "on " + get(x, y, z)); return; }
        if (y < F + 3 && d.reserved.contains(Deck.key(wx(x, z), 0, wz(x, z))) && !d.spec(s).def.kind.equals("neon") && !d.spec(s).def.id.startsWith("banner")) { bad(s, x, y, z, "in reserved space"); return; }
        set(x, y, z, s);
    }
    void put(int x, int z, String s) { put(x, F, z, s); }
    void row(int x0, int z0, int x1, int z1, String s) { for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) put(x, F, z, s); }
    void fill(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) put(x, y, z, s);
    }
    void bad(String s, int x, int y, int z, String why) { d.problems.add(room + ": " + s + " at " + x + "," + y + "," + z + " " + why); }
    void floor(int x, int z, String s) { Spec b = get(x, F - 1, z); if (b != null && b.def != null && b.def.id.startsWith("floor")) set(x, F - 1, z, s); }

    interface Cell { String at(int x, int z, double r, double off); }
    /** Repaints this wedge's floor. Null keeps what is there. */
    void floors(Cell c) {
        for (int x = -16; x <= 45; x++) for (int z = -57; z <= -7; z++) {
            double r = r(x, z), o = off(x, z); if (r < 29.5 || r > 54 || Math.abs(o) > 15.5) continue;
            String s = c.at(x, z, r, o); if (s != null) floor(x, z, s);
        }
    }
    /** Repaints the ceiling course this wedge owns. */
    void ceiling(int y, Cell c) {
        for (int x = -16; x <= 45; x++) for (int z = -57; z <= -7; z++) {
            double r = r(x, z), o = off(x, z); if (r < 31.4 || r > 53.6 || Math.abs(o) > 15) continue;
            if (Math.sin(Math.toRadians(15 - Math.abs(o))) * r < 1.2) continue;
            String s = c.at(x, z, r, o); if (s == null) continue;
            if (y == F + Layout.WHEEL.of(room).ceiling || get(x, y, z) == null) set(x, y, z, s.equals("air") ? null : s);
        }
    }

    // ---- fixed data
    Deck.Mark mark(String n, double x, double y, double z, String facing) { return new Deck.Mark(n, room, wxd(x, z) + .5, y, wzd(x, z) + .5, yaw(facing)); }
    /** Keeps floor columns clear up to head height. */
    void reserve(int x0, int z0, int x1, int z1) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
            for (int y = F; y < F + 3; y++) if (!free(x, y, z)) bad("reserve", x, y, z, "blocked by " + get(x, y, z));
            d.reserved.add(Deck.key(wx(x, z), 0, wz(x, z)));
        }
    }
    /** Like reserve but tolerates what already stands there. */
    void reserve2(int x0, int z0, int x1, int z1) { for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) d.reserved.add(Deck.key(wx(x, z), 0, wz(x, z))); }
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
    void prop(double x, double y, double z) { d.props.add(new Deck.Mark(area, room, wxd(x, z) + .5, y, wzd(x, z) + .5, rnd.nextInt(360) - 180)); }
    void weapon(double x, double y, double z) { d.weapons.add(new Deck.Mark("weapon/" + k + "/" + d.weapons.size(), room, wxd(x, z) + .5, y, wzd(x, z) + .5, rnd.nextInt(360) - 180)); }
    void hazard(String n, Hazard.Kind kind, double[] b, double[] dir, int period, int warn, int on, int offset, double dmg) {
        double[] w = {wxd(b[0] - .5, b[2] - .5) + .5, b[1], wzd(b[0] - .5, b[2] - .5) + .5, wxd(b[3] - .5, b[5] - .5) + .5, b[4], wzd(b[3] - .5, b[5] - .5) + .5};
        d.hazards.add(new Hazard(k + "/" + n, kind, room, w, new double[]{wxd(dir[0], dir[2]), dir[1], wzd(dir[0], dir[2])}, period, warn, on, offset, (float) dmg));
    }
    void machine(int x, int y, int z, String kind) { set(x, y, z, "machine[kind=" + Meshes.index(kind) + "]"); }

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

    /** Interior cell next to the radial wall on a side (-1 anticlockwise, +1 clockwise) at a radius: {x, z, facing}. */
    Object[] wall(int side, double radius, int y) {
        for (double o = side * 15; Math.abs(o) > 5; o -= side * .15) {
            int x = px(radius, o), z = pz(radius, o);
            if (!free(x, y, z)) continue;
            String best = null; double bd = -9; double a = Math.toRadians(bearing() + side * 15);
            double nx = -side * Math.cos(a), nz = -side * Math.sin(a);
            for (String f : Defs.DIRS) { double dot = dx(f) * nx + dz(f) * nz; Spec b = get(x - dx(f), y, z - dz(f)); if (b != null && b.opaque() && dot > bd) { bd = dot; best = f; } }
            if (best != null) return new Object[]{x, z, best};
        }
        throw new IllegalStateException(room + " no wall cell at " + radius);
    }
    void onWall(int side, double radius, int y, String id) { Object[] c = wall(side, radius, y); put((int) c[0], y, (int) c[1], id + "[facing=" + c[2] + "]"); }
    void banner(int side, double radius, int top) {
        Object[] c = wall(side, radius, top); int x = (int) c[0], z = (int) c[1]; String f = "[facing=" + c[2] + "]";
        if (free(x, top, z) && free(x, top - 1, z)) { put(x, top, z, "banner_" + k + f); put(x, top - 1, z, "banner_" + k + "_low" + f); }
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
