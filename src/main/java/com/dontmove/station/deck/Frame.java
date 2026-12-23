package com.dontmove.station.deck;

import com.dontmove.core.Layout;
import com.dontmove.core.Plan;
import com.dontmove.core.Room;

/** Architecture that follows from the floor plan alone: floors, walls, windows, doorways, ceilings, roofs and the hull below. */
final class Frame {
    static final String[] KEY = {"atrium", "command", "comms", "lab", "medical", "engineering", "reactor", "life", "waste", "cargo", "cafeteria", "hydro", "lounge"};
    static final int F = Deck.F;
    /** The map being drawn. Decks are built one at a time, under the lock of {@link Deck#get}. */
    static Layout map = Layout.SHIP;
    static int X0, Z0, W, D;
    /** Distance in blocks from open space for cells inside the hull. */
    private static double[] DEEP;
    private Frame() {}

    static String key(Room r) { return KEY[r.ordinal()]; }
    static int ceil(Plan.Zone q) { return F + q.ceiling; }
    static int roof(Plan.Zone q) { return Math.max(77, ceil(q) + 2); }
    static boolean dark(Room r) { return r == Room.ENGINEERING || r == Room.REACTOR || r == Room.WASTE || r == Room.CARGO; }
    static Plan.Zone zone(int x, int z) { return map.zone(x + .5, z + .5); }
    /** Footprints plus their walls. */
    static boolean hull(int x, int z) { return map.away(x + .5, z + .5) <= 2.1; }
    static double deep(int x, int z) { int a = x - X0, b = z - Z0; return a < 0 || b < 0 || a >= W || b >= D ? 0 : DEEP[a + b * W]; }

    /** Wall cells cut open for the tall windows of the third map. */
    private static final java.util.Set<Long> CUT = new java.util.HashSet<>();

    static void build(Deck d) {
        depth(); CUT.clear();
        for (int x = X0; x < X0 + W; x++) for (int z = Z0; z < Z0 + D; z++) {
            if (!hull(x, z)) continue;
            Plan.Zone q = zone(x, z);
            if (q != null) interior(d, x, z, q); else wall(d, x, z);
            keel(d, x, z);
        }
        // a cut cell on the very edge of the hull is glazed itself
        for (long k : CUT) { int x = (int) (k << 4 >> 44), y = (int) (k & 0xFFF), z = (int) (k << 32 >> 44); for (String f : Defs.DIRS) { int a = x + View.dx(f), b = z + View.dz(f); Plan.Zone o = zone(a, b); if ((o == null || map == Layout.NOVA && y > roof(o)) && d.get(a, y, b) == null && !CUT.contains(Deck.key(a, y, b))) { d.set(x, y, z, "glass_clear"); break; } } }
        for (Plan.Door o : map.doors) doorway(d, o);
    }

    private static void depth() {
        X0 = map.minX; Z0 = map.minZ; W = map.w; D = map.d; DEEP = new double[W * D];
        for (int i = 0; i < W * D; i++) DEEP[i] = hull(i % W + X0, i / W + Z0) ? 999 : 0;
        int[][] n = {{-1, 0}, {0, -1}, {-1, -1}, {1, -1}};
        for (int pass = 0; pass < 2; pass++) for (int k = 0; k < W * D; k++) {
            int i = pass == 0 ? k : W * D - 1 - k, x = i % W, z = i / W, s = pass == 0 ? 1 : -1;
            for (int[] o : n) { int a = x + o[0] * s, b = z + o[1] * s; double v = a < 0 || b < 0 || a >= W || b >= D ? 0 : DEEP[a + b * W]; DEEP[i] = Math.min(DEEP[i], v + (o[0] != 0 && o[1] != 0 ? 1.4 : 1)); }
        }
    }

    /** True when a wall cell touches a footprint. */
    static boolean inner(int x, int z) { return map.away(x + .5, z + .5) < 1.4; }
    /** How far the closest wall is from an interior cell, up to 3. */
    static int rim(int x, int z) { for (int r = 1; r < 3; r++) for (int i = -r; i <= r; i++) for (int j = -r; j <= r; j++) if (zone(x + i, z + j) == null) return r; return 3; }

    private static void interior(Deck d, int x, int z, Plan.Zone q) {
        String k = key(q.room); int c = ceil(q), top = roof(q), rim = rim(x, z); boolean dark = dark(q.room);
        d.set(x, F - 1, z, rim == 1 ? "floor2_" + k : "floor_" + k);
        // default ceiling: tiles, a soffit with cove light along the walls, beams and lamp panels on a regular grid
        int gx = Math.floorMod(x, 8), gz = Math.floorMod(z, 8); boolean lamp = gx >= 3 && gx <= 5 && gz >= 3 && gz <= 4 && rim > 2;
        boolean warm = dark || q.room == Room.CAFETERIA || q.room == Room.COMMAND;
        if (q.corridor()) lamp = Math.floorMod(q.x1 - q.x0 > q.z1 - q.z0 ? x : z, 6) < 2 && rim == 3;
        d.set(x, c, z, lamp ? (warm ? "lamp_warm" : "lamp_cool") : dark ? "titanium_tile" : "wall_" + k);
        if (!q.corridor()) {
            if (rim == 1) d.set(x, c - 1, z, dark ? "titanium_panel" : "panel_" + k);
            else if (rim == 2) d.set(x, c, z, "inlay_" + k);
            else if (gx == 0) d.set(x, c - 1, z, dark ? "titanium_rib[axis=z]" : "alu_panel");
        }
        d.set(x, top, z, gx == 0 || gz == 0 ? "hull_dark" : "hull");
    }

    /** Direction from a wall cell to open space across the wall, or null for walls between rooms. */
    private static int[] outside(int x, int z) {
        for (String f : Defs.DIRS) { int i = View.dx(f), j = View.dz(f); if (zone(x - i, z - j) != null && !hull(x + i * 2, z + j * 2)) return new int[]{i, j}; if (zone(x - i * 2, z - j * 2) != null && zone(x - i, z - j) == null && !hull(x + i, z + j)) return new int[]{i, j}; }
        return null;
    }

    private static void wall(Deck d, int x, int z) {
        Plan.Zone q = map.nearest(x + .5, z + .5); String k = key(q.room); boolean inner = inner(x, z), dark = dark(q.room); int top = 0;
        for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { Plan.Zone o = zone(x + i, z + j); if (o != null) top = Math.max(top, roof(o)); }
        int[] out = outside(x, z); int c = ceil(q), along = Math.floorMod(out != null ? (out[0] != 0 ? z : x) : zone(x, z - 1) != null || zone(x, z + 1) != null ? x : z, 6);
        // tall panes in light rooms, high slits in the industrial ones; piers between them carry light bars
        boolean pane = map.index < 2 && out != null && !q.corridor() && along != 0 && along != 5; int sill = F + (dark ? 4 : 1), head = dark ? F + 7 : Math.min(c - 2, F + 8);
        d.set(x, F - 1, z, "titanium");
        for (int y = F; y <= top; y++) {
            String s;
            if (map.index > 1 && window(x, y, z, q, out, along, inner, dark)) { boolean cut = inner && touches(x, z, tallest(x, z)); if (cut) CUT.add(Deck.key(x, y, z)); d.set(x, y, z, cut ? null : "glass_clear"); continue; }
            if (y > c + 1) s = "hull";
            else if (inner) s = y == F ? "titanium" : y == F + 1 && !dark && out == null ? "wall_" + k : y >= c - 1 ? "panel_" + k : along == 0 && y > F + 1 && y < Math.min(c - 2, F + 7) && !q.corridor() ? "strip_" + k : y == F + 5 && q.corridor() ? "panel_" + k : "wall_" + k;
            else s = out == null ? "hull" : y == F + 9 || y == F ? "hull_dark" : along == 0 && y == F + 5 ? "strip_" + k : along == 0 || along == 5 ? "hull_dark" : "hull";
            if (pane && y >= sill && y < head) s = inner ? null : "glass_clear"; else if (pane && inner && y == sill - 1) s = dark ? "titanium_panel" : "alu";
            d.set(x, y, z, s);
        }
        if (!hullAround(x, z)) d.set(x, top + 1, z, Math.floorMod(x + z, 8) == 0 ? "lamp_cool" : "hull_dark");
    }
    private static Plan.Zone tallest(int x, int z) { Plan.Zone t = null; for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { Plan.Zone o = zone(x + i, z + j); if (o != null && (t == null || o.ceiling > t.ceiling)) t = o; } return t; }
    private static boolean touches(int x, int z, Plan.Zone q) { for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (zone(x + i, z + j) == q) return true; return false; }
    /** The third map's glazing: full height towards space, and a clerestory wherever a tall room looks over its neighbour's roof. */
    private static boolean window(int x, int y, int z, Plan.Zone q, int[] out, int along, boolean inner, boolean dark) {
        if (along == 0 || along == 5) return false; Plan.Zone t = tallest(x, z); if (t == null) return false; int h = y - F, c = t.ceiling;
        if (h % 9 == 8 || h >= c - 1) return false;
        if (out != null && t == q) return dark ? h >= 4 && h < 7 || c >= 18 && h >= 11 : h >= 1;
        int other = 0; for (int i = -3; i <= 3; i++) for (int j = -3; j <= 3; j++) { Plan.Zone o = zone(x + i, z + j); if (o != null && o != t) other = Math.max(other, roof(o)); }
        return other > 0 && y > other + 2;
    }
    private static boolean hullAround(int x, int z) { return hull(x + 1, z) && hull(x - 1, z) && hull(x, z + 1) && hull(x, z - 1); }

    /** Clear height of a doorway: walkways above need the lower one. */
    static int height(Plan.Door o) { return o.high() > 0 ? o.high() : o.upper() ? 2 : o.a() == Room.ATRIUM && map.zone(o.cx(), o.z0() - 1.5) != null && low(o) ? 4 : 5; }
    private static boolean low(Plan.Door o) { for (int s = -1; s <= 1; s += 2) { Plan.Zone q = side(o, s); if (q != null && q.index == 1) return true; } return false; }
    /** Footprint on the low (-1) or high (+1) side of an opening. */
    static Plan.Zone side(Plan.Door o, int s) { return o.alongX() ? map.zone(o.cx(), s < 0 ? o.z0() - .5 : o.z1() + .5) : map.zone(s < 0 ? o.x0() - .5 : o.x1() + .5, o.cz()); }

    private static void doorway(Deck d, Plan.Door o) {
        int y0 = o.upper() ? View.UP : F, h = height(o), len = o.alongX() ? o.x1() - o.x0() : o.z1() - o.z0();
        for (int x = o.x0() - (o.alongX() ? 1 : 0); x < o.x1() + (o.alongX() ? 1 : 0); x++) for (int z = o.z0() - (o.alongX() ? 0 : 1); z < o.z1() + (o.alongX() ? 0 : 1); z++) {
            if (zone(x, z) != null) { if (map == Layout.NOVA && !o.upper()) d.reserved.add(Deck.key(x, 0, z)); continue; }
            int a = o.alongX() ? x - o.x0() : z - o.z0(); boolean jamb = a < 0 || a >= len; boolean first = o.alongX() ? z < o.cz() : x < o.cx(); Plan.Zone near = side(o, first ? -1 : 1), far = side(o, first ? 1 : -1);
            // the frame wears the colour of the room it leads to
            String k = key(far.room), own = key(near.room);
            if (jamb) { d.set(x, y0, z, "titanium"); for (int y = y0 + 1; y < y0 + h; y++) d.set(x, y, z, "strip_" + k); d.set(x, y0 + h, z, "panel_" + k); continue; }
            for (int y = y0; y < y0 + h; y++) d.set(x, y, z, (String) null);
            if (!o.upper() && (a == 0 || a == len - 1)) d.set(x, y0 + h - 1, z, "titanium_stairs[facing=" + (o.alongX() ? a == 0 ? "west" : "east" : a == 0 ? "north" : "south") + ",half=top]");
            d.set(x, y0 + h, z, "panel_" + k);
            d.set(x, y0 - 1, z, o.upper() ? "titanium_tile" : a == len / 2 ? "inlay_" + own : "floor2_" + own);
        }
        // keep the approach clear
        for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 2; i++) for (int a = 0; a < len; a++) { int x = o.alongX() ? o.x0() + a : s < 0 ? o.x0() - 1 - i : o.x1() + i, z = o.alongX() ? s < 0 ? o.z0() - 1 - i : o.z1() + i : o.z0() + a; if (!o.upper()) d.reserved.add(Deck.key(x, 0, z)); }
    }

    /** Underside: a stepped keel that follows the outline, with running lights along its upper edge. */
    private static final double[] STEP = {0, .5, 1.6, 3.2, 5.5, 8.5, 12};
    private static void keel(Deck d, int x, int z) {
        double e = deep(x, z);
        for (int i = 1; i < STEP.length; i++) {
            if (e <= STEP[i]) break; boolean bottom = i == STEP.length - 1 || e <= STEP[i + 1] + 1.5;
            if (bottom || i == 1) d.set(x, F - 1 - i, z, i == 1 && e < 1.7 && Math.floorMod(x + z, 6) < 2 ? "lamp_cool" : (i + (Math.floorMod(x, 8) == 0 ? 1 : 0)) % 2 == 0 ? "hull" : "hull_dark");
        }
    }
}
