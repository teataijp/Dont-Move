package com.dontmove.station.deck;

import com.dontmove.core.Room;

import java.util.ArrayList;
import java.util.List;

/**
 * The Round Hall of Asterion Nova. West of its middle a wall of ivory curls in on itself like a shell and climbs from head height
 * to a tower; the tower carries a mirror that catches the sun from an off-centre oculus and sends it round the walls, and the
 * moon turns over the tide pool at its foot. Floor and vault repeat the curl. Flats, a winter garden and a library look down from
 * behind glass at different heights, the north-east side is open to the stars.
 */
final class NovaHall {
    static final int F = Deck.F, C = F + 26;
    /** Middle of the hall. */
    static final double MX = -14, MZ = -9;
    /** Bearings (degrees, east = 0, south = 90) of the piers that carry the vault; deliberately uneven. */
    private static final double[] PIER = {24, 47, 71, 108, 149, 166, 203, 239, 263, 300, 318, 338};
    /** Upper storeys behind glass: from, to, inner radius, floor course, clear height, kind. */
    private static final double[][] FLAT = {{21, 78, 16.6, 75, 4, 0}, {101, 163, 17.1, 77, 3, 1}, {197, 264, 16.4, 75, 5, 2}, {209, 252, 17.4, 83, 3, 0}};
    private NovaHall() {}

    static void build(Deck d) {
        View v = new View(d, Room.ATRIUM, "dressing");
        NovaHallShell.build(v);
        glaze(v); storeys(v); piers(v); cornice(v); portals(v); ducts(v); vault(v);
        NovaHallPlaces.build(v);
        floor(v); NovaHallPlaces.spawns(v);
    }

    // ------------------------------------------------------------------ plan
    static boolean hall(int x, int z) { return View.inZone(x, z, "Round Hall"); }
    static double rad(int x, int z) { return Math.hypot(x + .5 - MX, z + .5 - MZ); }
    static double bearing(int x, int z) { return (Math.toDegrees(Math.atan2(z + .5 - MZ, x + .5 - MX)) + 360) % 360; }
    /** Cell at a bearing and distance from the middle. */
    static int[] cell(double b, double r) { double a = Math.toRadians(b); return new int[]{(int) Math.floor(MX + Math.cos(a) * r), (int) Math.floor(MZ + Math.sin(a) * r)}; }
    static double turn(double a, double b) { return Math.abs(((a - b) % 360 + 540) % 360 - 180); }
    interface Each { void at(int x, int z); }
    static void cells(Each e) { for (int x = -34; x < 6; x++) for (int z = -29; z < 11; z++) if (hall(x, z)) e.at(x, z); }
    /** Cells along the wall between two bearings, in order. */
    static List<int[]> rim(double a, double b) {
        List<int[]> l = new ArrayList<>(); cells((x, z) -> { double t = bearing(x, z); if (t < a || t > b) return; for (String f : Defs.DIRS) if (!hall(x + View.dx(f), z + View.dz(f))) { l.add(new int[]{x, z}); return; } });
        l.sort((p, q) -> Double.compare(bearing(p[0], p[1]), bearing(q[0], q[1]))); return l;
    }
    /** Columns under a grate. */
    static boolean shaft(int x, int z) { for (int[] g : Ducts.NOVA_VENT) if (Math.abs(g[0] - x) < 2 && Math.abs(g[1] - z) < 2) return true; return false; }
    /** The tall opening towards the Bend, with the space the carriage sweeps. */
    static boolean gate(int x, int z) { return x > -5 && z >= -14 && z <= -5; }
    /** Sets only what is still empty. */
    static void fit(View v, int x, int y, int z, String s) { if (hall(x, z) && y < C && v.free(x, y, z) && !(y < 72 && shaft(x, z)) && !(y < F + 3 && v.d.reserved.contains(Deck.key(x, 0, z)))) v.set(x, y, z, s); }
    static String along(int x, int z) { return Math.abs(x + .5 - MX) > Math.abs(z + .5 - MZ) ? "[axis=z]" : "[axis=x]"; }
    static String inward(int x, int z) { double a = x + .5 - MX, b = z + .5 - MZ; return Math.abs(a) > Math.abs(b) ? a > 0 ? "west" : "east" : b > 0 ? "north" : "south"; }
    /** Department whose door lies closest to a bearing; colours the clock of light. */
    static String key(double b) {
        Object[][] k = {{0, "atrium"}, {20, "life"}, {42, "reactor"}, {62, "waste"}, {90, "cargo"}, {129, "lounge"}, {180, "hydro"}, {219, "cafeteria"}, {270, "command"}, {303, "comms"}, {322, "medical"}, {334, "engineering"}, {344, "lab"}};
        String s = ""; double best = 999; for (Object[] o : k) { double t = turn((Integer) o[0], b); if (t < best) { best = t; s = (String) o[1]; } } return s;
    }

    // ------------------------------------------------------------------ upper storeys, for the eye only
    private static boolean flat(double[] q, int x, int z) { double b = bearing(x, z); return hall(x, z) && rad(x, z) > q[2] && b >= q[0] && b <= q[1]; }
    private static void storeys(View v) {
        for (double[] q : FLAT) cells((x, z) -> {
            if (!flat(q, x, z)) return; int y0 = (int) q[3], h = (int) q[4], top = y0 + h + 1; boolean front = false, end = false, back = false; double b = bearing(x, z), r = rad(x, z);
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) if (!flat(q, x + i, z + j)) { if (!hall(x + i, z + j)) back |= i == 0 || j == 0; else if (rad(x + i, z + j) <= q[2]) front = true; else end = true; }
            int n = (int) Math.floor(b * r * Math.PI / 180); boolean bar = front && Math.floorMod(n, 5) == 0;
            v.set(x, y0, z, front ? "ivory" : q[5] == 0 ? "wood" : q[5] == 1 ? "wood_dark" : "ivory_tile"); if (front) fit(v, x, y0 - 1, z, "ivory"); else fit(v, x, y0 - 1, z, Math.floorMod(n, 6) == 2 ? "lamp_warm" : "ivory_tile");
            for (int y = y0 + 1; y < top; y++) if (end && !front || end && y == top - 1) v.set(x, y, z, "ivory_rib"); else if (front) v.set(x, y, z, bar || end ? "ivory_rib" : "glass_clear");
            v.set(x, top, z, front || end ? "ivory" : Math.floorMod(n, 4) == 1 ? "lamp_warm" : q[5] == 2 ? "ivory_tile" : "wood");
            if (!front && !end) scene(v, x, y0 + 1, z, h, n, back, (int) q[5]);
            // the roof steps back towards the wall, one block deep at a time
            if (top < C - 4) for (int k = 1; k <= 3 && r > q[2] + .1 + k; k++) fit(v, x, top + k, z, k == 1 ? "ivory" : k == 2 ? Math.floorMod(n, 5) == 0 ? "panel_" + key(b) : "strip_command" + along(x, z) : "planter_ivory");
            if (top < C - 4 && r > q[2] + 3.1) fit(v, x, top + 4, z, Math.floorMod(n, 3) == 0 ? "leaves_deep" : "fern");
        });
    }
    /** What people keep behind the glass. */
    private static void scene(View v, int x, int y, int z, int h, int n, boolean back, int kind) {
        String f = inward(x, z); int m = Math.floorMod(n, 9);
        if (kind == 2) { // winter garden
            if (back || m % 3 == 0) { v.set(x, y, z, "planter_ivory"); int k = 1 + Math.floorMod(n * 7 + x, h - 1); for (int i = 1; i <= k; i++) v.set(x, y + i, z, m < 3 ? "leaves_green" : m < 6 ? "leaves_deep" : i == 1 && k > 1 ? "bark" : "leaves_magenta"); }
            else if (m == 4) v.set(x, y, z, "bench[facing=" + f + "]"); else if (m % 2 == 0) v.set(x, y + h - 1, z, "vine_low"); return;
        }
        if (kind == 1) { // reading room
            if (back) { for (int i = 0; i < h - 1; i++) v.set(x, y + i, z, "bookcase[facing=" + f + "]"); if (m == 4) v.set(x, y + h - 1, z, "lantern"); }
            else if (m == 2) { v.set(x, y, z, "table_wood"); v.set(x, y + 1, z, "lantern"); } else if (m == 3 || m == 7) v.set(x, y, z, "chair[facing=" + f + "]"); return;
        }
        int home = Math.floorMod(n / 9, 4); String[] wall = {"wall_cafeteria", "wood", "wall_life", "wall_lounge"}; // flats, each in its own colour
        if (m == 8) { for (int i = 0; i < h; i++) v.set(x, y + i, z, "ivory"); return; }
        if (back) { if (m < 3) v.set(x, y, z, m == 1 ? "bed_head[facing=" + f + "]" : "drawers[facing=" + f + "]"); else if (m < 5) { v.set(x, y, z, "bookcase[facing=" + f + "]"); v.set(x, y + 1, z, "bookcase[facing=" + f + "]"); } else if (m == 6) { v.set(x, y, z, "planter_ivory"); v.set(x, y + 1, z, home % 2 == 0 ? "leaves_green" : "leaves_amber"); } if (m != 6) v.set(x, y + h - 1, z, wall[home]); if (m == 2) v.set(x, y + 1, z, "lantern"); }
        else if (m == 1 && !v.free(x + View.dx(View.opp(f)), y, z + View.dz(View.opp(f)))) v.set(x, y, z, "rug_" + (home == 0 ? "cafeteria" : home == 1 ? "atrium" : home == 2 ? "life" : "lounge")); else if (m == 5) v.set(x, y, z, "chair[facing=" + View.opp(f) + "]"); else if (m == 4) v.set(x, y, z, "table_low");
    }

    // ------------------------------------------------------------------ wall order
    /** Clerestory openings that would look straight out over the roof of a lower neighbour get their pane here. */
    private static void glaze(View v) {
        for (int x = -38; x < 10; x++) for (int z = -33; z < 15; z++) { if (Frame.zone(x, z) != null) continue; for (int y = F + 13; y < C + 1; y++) { if (v.get(x, y, z) != null) continue;
            for (String f : Defs.DIRS) { int a = x + View.dx(f), b = z + View.dz(f); var q = Frame.zone(a, b); if (q != null && !hall(a, b) && y > Frame.roof(q)) { v.set(x, y, z, "glass_clear"); break; } } } }
    }
    private static void piers(View v) {
        cells((x, z) -> {
            double r = rad(x, z), b = bearing(x, z); if (r < 17.9) return;
            for (double p : PIER) { double w = Math.sin(Math.toRadians(turn(p, b))) * r; if (turn(p, b) > 20 || w > 1.15) continue; boolean face = r < 18.9;
                for (int y = F; y < C; y++) { int h = y - F; if (gate(x, z) && h < 17) continue; fit(v, x, y, z, h == 0 ? "titanium" : h == 1 || h == 7 ? "ivory_panel" : h == 17 ? "panel_" + key(p) : face && w < .6 ? h < 7 ? h == 5 ? "lamp_warm" : "wood_dark" : h < 25 && h % 9 != 0 ? "ivory_rib" : "ivory" : "ivory"); }
                return; }
        });
    }
    /** The ducts end in a ring beam of their own height; it stays open at the gate and slims down across the window. */
    private static void cornice(View v) {
        cells((x, z) -> {
            double r = rad(x, z), b = bearing(x, z); if (gate(x, z)) return; boolean window = b > 299 && b < 337; double in = window ? 19.1 : 18.1; if (r < in) return; boolean edge = r < in + 1;
            if (window) { fit(v, x, 73, z, "ivory"); fit(v, x, 74, z, "strip_atrium" + along(x, z)); fit(v, x, 81, z, "ivory"); fit(v, x, 82, z, "strip_command" + along(x, z)); return; }
            for (int y = 72; y < 76; y++) fit(v, x, y, z, y == 72 ? edge ? "ivory" : Math.floorMod((int) (b * r / 57.3), 5) == 2 ? "lamp_warm" : "ivory_tile" : y == 74 && edge && Math.floorMod((int) (b * r / 57.3), 5) > 0 ? "ivory_rib" + along(x, z) : y == 75 ? "ivory_panel" : "ivory");
            if (r > 19) { fit(v, x, 81, z, "ivory"); fit(v, x, 82, z, Math.floorMod((int) (b * r / 57.3), 5) == 0 ? "panel_" + key(b) : "strip_command" + along(x, z)); }
        });
    }
    /** Slim pylons in the colour of the room behind each door. */
    private static void portals(View v) {
        Object[][] door = {{279, "command"}, {219, "cafeteria"}, {180, "hydro"}, {129, "lounge"}, {90, "cargo"}};
        for (Object[] o : door) cells((x, z) -> {
            if (rad(x, z) < 17.6 || turn((Integer) o[0], bearing(x, z)) > 24 || v.d.reserved.contains(Deck.key(x, 0, z))) return; boolean by = false;
            for (String f : Defs.DIRS) { int i = x + View.dx(f), j = z + View.dz(f); by |= v.d.reserved.contains(Deck.key(i, 0, j)) && hall(i, j); } if (!by || shaft(x, z)) return;
            for (int y = F; y < 72; y++) fit(v, x, y, z, y == F ? "titanium" : y == F + 1 || y == F + 6 ? "ivory_panel" : y > F + 6 || y == F + 2 ? "panel_" + o[1] : y > F + 2 && y < F + 6 ? "ivory_rib" : "ivory");
        });
        // the gate towards the Bend reaches higher than all others
        for (int z = -15; z <= -4; z++) for (int y = 76; y < 81; y++) for (int x = 4; x <= 5; x++) fit(v, x, y, z, y == 76 ? "strip_atrium[axis=z]" : y == 80 ? "ivory_panel" : z < -13 || z > -6 ? "ivory_rib" : y == 78 && x == 4 ? "screen_atrium" : "ivory");
    }
    /** The four spurs read as beams of the ring: lit trims below, straps, and a planted ridge on top. */
    private static void ducts(View v) {
        cells((x, z) -> {
            boolean in = v.d.ducts.contains(Deck.key(x, 0, z)); int near = 0; for (String f : Defs.DIRS) if (v.d.ducts.contains(Deck.key(x + View.dx(f), 0, z + View.dz(f)))) near++;
            if (in) { if (near < 4 && !shaft(x, z)) fit(v, x, 71, z, "ivory");
                boolean ridge = Math.abs(x + .5 - MX) > Math.abs(z + .5 - MZ) ? z == (x < -14 ? -6 : -12) : x == (z < -9 ? -12 : -14); if (ridge && rad(x, z) < 16) { fit(v, x, 76, z, "planter_titanium"); fit(v, x, 77, z, (x + z & 1) == 0 ? "leaves_deep" : "fern"); } }
            else if (near > 0) { int m = Math.floorMod(x + z, 5); if (m == 0) for (int y = 72; y < 76; y++) fit(v, x, y, z, y == 75 ? "ivory_panel" : "ivory_rib"); else if (m == 2) { int n = 1 + v.rnd.nextInt(3); for (int k = 0; k < n; k++) fit(v, x, 75 - k, z, k == n - 1 ? "vine_low" : "vine"); } }
        });
    }

    // ------------------------------------------------------------------ vault
    /** Curling ribs, n of them, leaning like the blades of an iris: which one a cell follows, and its distance from it in blocks. */
    static double[] curl(int x, int z, int n) { double r = Math.max(1, NovaHallShell.rad(x, z)), u = n * (NovaHallShell.angle(x, z) / 360 - Math.log(r / NovaHallShell.R0) * LEAN / 2 / Math.PI), k = Math.round(u); return new double[]{Math.floorMod((int) Math.floor(u), n), Math.abs(u - k) * 2 * Math.PI * r / n / Math.sqrt(1 + LEAN * LEAN)}; }
    private static final double LEAN = 1.15;
    private static void vault(View v) {
        // lamps let down along one of the curls
        for (int[] p : new int[][]{{-8, -14, 85}, {-3, -13, 84}, {1, -7, 86}, {-8, 2, 84}, {-10, 6, 85}, {-22, 6, 84}, {-28, -1, 86}, {-7, -24, 84}, {-19, -25, 86}}) v.pendant(p[0], p[2], p[1]);
        cells((x, z) -> {
            double r = NovaHallShell.rad(x, z), e = 20 - rad(x, z); Spec low = v.get(x, C - 1, z); if (low != null && e > 1.3 && low.def != null && !low.def.id.startsWith("ivory")) v.set(x, C - 1, z, v.get(x, C - 2, z) != null && v.get(x, C - 2, z).def.id.equals("rod") ? "rod" : null);
            if (r < 5.7) { boolean ring = r > 4.6; v.set(x, C, z, ring ? "ivory" : null); if (ring) { v.set(x, C + 1, z, "titanium"); fit(v, x, C - 1, z, "strip_command" + (Math.abs(x + 17.5) > Math.abs(z + 10.5) ? "[axis=z]" : "[axis=x]")); } else { v.set(x, C + 1, z, null); v.set(x, C + 2, z, "glass_clear"); } return; }
            double w = curl(x, z, 11)[1]; int h = Math.floorMod(x * 31 + z * 57 + x * z * 7, 29);
            v.set(x, C, z, h == 0 ? "lamp_cool" : "floor2_comms");
            if (w < .8) { int deep = 1 + (int) Math.max(r > 10 ? 1 : 0, e < 3 ? 2 : 0); for (int k = 1; k <= deep; k++) fit(v, x, C - k, z, "ivory"); v.set(x, C, z, "ivory"); }
        });
    }

    // ------------------------------------------------------------------ floor
    private static void floor(View v) {
        cells((x, z) -> {
            String s = NovaHallPlaces.ground(x, z); if (s == null) { double[] c = curl(x, z, 8); double r = NovaHallShell.rad(x, z); s = rad(x, z) > 19 ? "floor2_atrium" : c[1] < .62 ? Math.floorMod((int) r, 7) == 0 && c[1] < .5 ? "inlay_atrium" : "floor2_atrium" : c[0] % 2 == 0 ? "ivory_tile" : null; }
            if (s != null) v.floor(x, z, s);
        });
    }
}
