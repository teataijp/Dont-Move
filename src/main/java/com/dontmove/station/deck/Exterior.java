package com.dontmove.station.deck;

import com.dontmove.core.Plan;
import com.dontmove.core.Room;

/**
 * Everything outside the walls: Asterion as a ship. Prow and flying bridge, a skylight over the Atrium with the ship's name in
 * front, one landmark per room roof in the room's colour, solar sails, docking arms, five engines and a tail fin. Nothing in here
 * can be reached; it is seen from the shuttle at (0, 91, -103) and through the windows. Light blocks keep the hull readable.
 */
final class Exterior {
    private static final int F = Deck.F, NORTH = -72, TOP = 108;
    private final Deck d;
    /** Fill lights wanted by single parts, placed at the very end. */
    private final java.util.List<int[]> lamps = new java.util.ArrayList<>();
    private Exterior(Deck d) { this.d = d; }

    static void build(Deck d) {
        Exterior e = new Exterior(d);
        e.facade(); e.roofField(); e.tubes();
        e.skylight(); e.name(); e.bridge(); e.prow();
        e.comms(); e.lounge(); e.lab(); e.medical(); e.engineering(); e.reactor(); e.life(); e.waste(); e.cargo(); e.cafeteria(); e.hydro();
        e.sails(); e.docks(); e.engines(); e.belly();
        e.floodlights();
    }

    // ---- pen: everything clips to the allowed box and never touches the ducts
    private Spec get(int x, int y, int z) { return d.get(x, y, z); }
    private boolean ok(int x, int y, int z) { return Deck.inside(x, y, z) && z >= NORTH && y <= TOP && !d.sealed(x, y, z); }
    private void set(int x, int y, int z, String s) { if (ok(x, y, z)) d.set(x, y, z, s); }
    /** Only into free space, so parts can overlap without cutting each other. */
    private void add(int x, int y, int z, String s) { if (ok(x, y, z) && get(x, y, z) == null) d.set(x, y, z, s); }
    private void box(int x0, int y0, int z0, int x1, int y1, int z1, String s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
    }
    private interface Paint { String at(int x, int y, int z, double r); }
    /** Upright round body, middle in block edges. The painter may return null to leave a cell alone. */
    private void drum(double cx, double cz, double r, int y0, int y1, Paint p) {
        for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) { double q = Math.hypot(x + .5 - cx, z + .5 - cz); if (q <= r) for (int y = y0; y <= y1; y++) { String s = p.at(x, y, z, q); if (s != null) set(x, y, z, s); } }
    }
    /** Round body lying along z. */
    private void tube(double cx, double cy, double r, int z0, int z1, Paint p) {
        for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) for (int y = (int) Math.floor(cy - r); y <= cy + r; y++) { double q = Math.hypot(x + .5 - cx, y + .5 - cy); if (q <= r) for (int z = z0; z <= z1; z++) { String s = p.at(x, y, z, q); if (s != null) set(x, y, z, s); } }
    }
    /** Shell of a half dome standing on y0. */
    private void dome(double cx, double cz, double r, int y0, double flat, Paint p) {
        for (int x = (int) Math.floor(cx - r); x <= cx + r; x++) for (int z = (int) Math.floor(cz - r); z <= cz + r; z++) for (int y = y0; y <= y0 + r; y++) {
            double q = Math.hypot(Math.hypot(x + .5 - cx, z + .5 - cz), (y - y0) * flat); if (q <= r && q > r - 1.15) { String s = p.at(x, y, z, q); if (s != null) set(x, y, z, s); }
        }
    }
    private static int mod(int a, int b) { return Math.floorMod(a, b); }
    /** Distance from the keel line, the same for both sides. */
    private static double side(int x) { return Math.abs(x + .5); }
    /** Slender mast: rods with a light at the tip. */
    private void mast(int x, int y0, int y1, int z, String tip) { add(x, y0, z, "greeble"); for (int y = y0 + 1; y < y1; y++) set(x, y, z, "rod"); set(x, y1, z, tip); }

    // ---- walls
    /** One more course outside every wall: fins with light bars, a ledge and a coloured band; on slanted walls also the glazing. */
    private void facade() {
        for (int x = Plan.MINX - 2; x < Plan.MINX + Plan.W + 2; x++) for (int z = Plan.MINZ - 2; z < Plan.MINZ + Plan.D + 2; z++) {
            if (Frame.hull(x, z)) continue; int wx = 0, wz = 0, n = 0; boolean alongX = false;
            for (String f : Defs.DIRS) if (Frame.hull(x + View.dx(f), z + View.dz(f))) { wx = x + View.dx(f); wz = z + View.dz(f); n++; alongX = View.dx(f) == 0; }
            if (n == 0) continue; Plan.Zone q = Plan.nearest(x + .5, z + .5); String k = Frame.key(q.room); boolean slant = n > 1 || Frame.inner(wx, wz); int top = Frame.roof(q), c = Frame.ceil(q);
            int along = mod(slant ? q.room == Room.COMMAND ? z : x : alongX ? x : z, 6); boolean pier = along == 0 || along == 5;
            if (!slant && along == 0 || slant && pier) {
                for (int y = F - 3; y <= top; y++) add(x, y, z, y == F + 9 || y == F + 10 ? "strip_" + k : y < F || y == top ? "hull_dark" : slant && along == 5 ? "hull_dark" : "hull");
                if (!slant) add(x, top + 1, z, "hull_dark");
                continue;
            }
            add(x, F - 1, z, "hull_dark");
            if (slant) for (int y = F; y <= top; y++) { boolean open = get(wx, y, wz) == null || get(wx, y, wz).def == null; for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (Frame.hull(X, Z) && get(X, y, Z) == null) open = true; } add(x, y, z, open ? "glass_clear" : y == top - 2 ? "panel_" + k : y == F || y == F + 9 ? "hull_dark" : "hull"); }
            else { set(wx, top - 2, wz, "panel_" + k); if (along == 1 || along == 4) add(x, top, z, "hull_stairs[facing=" + face(wx - x, wz - z) + ",half=top]"); }
        }
    }
    private static String face(int dx, int dz) { return dx > 0 ? "east" : dx < 0 ? "west" : dz > 0 ? "south" : "north"; }

    /** Roof plating: a glowing outline in the room's colour inside the parapet, plates and seams in the field. */
    private void roofField() {
        for (int x = Plan.MINX; x < Plan.MINX + Plan.W; x++) for (int z = Plan.MINZ; z < Plan.MINZ + Plan.D; z++) {
            Plan.Zone q = Frame.zone(x, z); if (q == null) continue; int y = Frame.roof(q), rim = Frame.rim(x, z), gx = mod(x, 8), gz = mod(z, 8); String k = Frame.key(q.room);
            if (q.corridor()) { set(x, y, z, rim == 1 ? "hull_dark" : "titanium_tile"); continue; }
            set(x, y, z, rim == 1 ? "hull_dark" : rim == 2 ? (mod(x + z, 9) == 0 ? "titanium" : "inlay_" + k) : gx == 0 || gz == 0 ? "hull_dark" : (gx == 4 || gx == 3) && (gz == 4 || gz == 3) ? "titanium_tile" : gx == 1 && gz == 1 ? "alu_panel" : "hull");
        }
    }

    /** Ribbed pressure tubes over the passages: they tie the rooms together and carry the running lights. */
    private void tubes() {
        for (int i = -42; i < 42; i++) for (int t = -2; t < 2; t++) { boolean rib = mod(i, 6) == 0, mid = t == -1 || t == 0; int z = -23 + t; add(i, 78, z, rib ? "titanium" : mid ? "hull" : "hull_dark"); if (mid) add(i, 79, z, rib ? "strip_atrium[axis=x]" : "hull"); }
        for (int s : new int[]{-40, 39}) for (int i = -21; i < 6; i++) for (int t = -2; t < 2; t++) { boolean rib = mod(i, 6) == 0, mid = t == -1 || t == 0; int x = s + t; add(x, 78, i, rib ? "titanium" : mid ? "hull" : "hull_dark"); if (mid) add(x, 79, i, rib ? "strip_atrium[axis=z]" : "hull"); }
    }

    // ---- the middle
    private void skylight() {
        int roof = 88, ceil = 86; double half = 8.6, rise = 6.4;
        for (int z = -15; z <= 21; z++) for (int x = -9; x <= 8; x++) {
            double t = side(x), h = rise * Math.sqrt(Math.max(0, 1 - t * t / half / half)); boolean end = z == -15 || z == 21, rib = mod(z, 6) == 3 || end;
            if (t < 7 && !end) { set(x, roof, z, rib ? "ivory" : null); set(x, roof - 1, z, rib ? "ivory" : null); if (!rib) set(x, ceil, z, "glass_clear"); }
            double in = t + 1 > half ? -1 : rise * Math.sqrt(1 - (t + 1) * (t + 1) / half / half);
            for (int y = 1; y <= Math.round(h) + 1; y++) if (end || y > Math.min(Math.round(in), Math.round(h))) set(x, roof + y, z, end && y <= in ? (t < 1 || y == 3 ? "ivory" : "glass_clear") : t < 1 ? (rib ? "lamp_warm" : "titanium") : rib ? "ivory" : t > 8 ? "hull_dark" : "glass_clear");
            if (rib && !end && t < 7) set(x, roof + (int) Math.round(in < 0 ? 0 : in), z, t < 2 ? "lamp_warm" : "ivory");
        }
        // plant along both sides of the glass
        for (int s = -1; s <= 1; s += 2) for (int z = -16; z < 23; z++) {
            int a = s < 0 ? -12 : 11, m = mod(z, 13); if (m < 5) { set(a, 89, z, "greeble"); set(a - s, 89, z, "greeble"); if (m > 0 && m < 4) set(a, 90, z, m == 2 ? "strip_atrium" : "titanium_panel"); } else if (m > 6 && m < 12) { set(a, 89, z, "alu"); set(a, 90, z, m % 2 == 0 ? "titanium_rib" : "alu_slab"); }
        }
        // clerestory: lit panes between pilasters where the hall rises over its neighbours
        for (int x = -19; x < 19; x++) for (int z = -23; z < 30; z++) {
            if (!drumWall(x, z)) continue;
            for (String f : Defs.DIRS) {
                int X = x + View.dx(f), Z = z + View.dz(f); Plan.Zone o = Frame.zone(X, Z); if (drumWall(X, Z) || o != null && o.index == 1) continue; int a = mod(View.dx(f) != 0 ? z : x, 6);
                for (int y = 79; y < 88; y++) {
                    if (get(X, y, Z) != null && get(X, y, Z).def != null) continue;
                    if (a == 0) set(X, y, Z, y == 83 || y == 84 ? "strip_atrium" : y == 79 || y == 87 ? "hull_dark" : "hull");
                    else set(x, y, z, y == 81 || y == 86 ? "hull_dark" : y > 81 && y < 86 ? a == 1 || a == 5 ? "titanium" : mod(x * 5 + z * 7 + y / 2, 5) == 0 ? "titanium_panel" : "lamp_warm" : "hull");
                }
            }
        }
    }

    /** Wall columns that carry the hall roof. */
    private static boolean drumWall(int x, int z) { if (Frame.zone(x, z) != null) return false; for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) { Plan.Zone o = Frame.zone(x + i, z + j); if (o != null && o.index == 1) return true; } return false; }

    private static final String[] FONT = {"010101111101101", "111100111001111", "111010010010010", "111100110100111", "110101110101101", "111010010010111", "111101101101111", "1000111001101011001110001"};
    /** The ship's name in lights on the front edge of the hall roof. */
    private void name() {
        box(-18, 89, -21, 17, 95, -21, "hull_dark"); box(-19, 88, -21, -19, 96, -21, "strip_atrium"); box(18, 88, -21, 18, 96, -21, "strip_atrium"); box(-18, 96, -21, 17, 96, -21, "titanium_slab");
        for (int i = 0; i < 8; i++) { int w = FONT[i].length() / 5; for (int r = 0; r < 5; r++) for (int c = 0; c < w; c++) if (FONT[i].charAt(r * w + c) == '1') set(16 - (i * 4 + c), 94 - r, -21, "lamp_cool"); }
        for (int x : new int[]{-14, -7, 6, 13}) for (int i = 0; i < 5; i++) add(x, 94 - i, -20 + i, "titanium_stairs[facing=north]");
    }

    /** Flying bridge: a stepped tower with a real glazed cabin, wings with side lights and the main masts. */
    private void bridge() {
        int y0 = 80;
        for (int z = -52; z <= -31; z++) for (int x = -13; x < 13; x++) {
            double t = side(x), a = Math.min(9.6, (z + 55) * 1.5), b = Math.min(7.6, (z + 48) * 1.6);
            if (t < a) for (int y = y0; y < y0 + 3; y++) { boolean edge = t > a - 1.6 || z == -52 || z == -31; if (y == y0 + 2 || edge) set(x, y, z, y == y0 + 1 && mod(z, 4) == 1 ? "strip_command" : y == y0 + 2 && edge ? "hull_dark" : "hull"); }
            if (z >= -47 && t < b) {
                boolean edge = t > b - 1.7 || z == -47 || z == -31;
                set(x, y0 + 3, z, edge ? "titanium" : "floor2_command");
                for (int y = y0 + 4; y <= y0 + 5; y++) if (edge) set(x, y, z, z > -34 ? "hull" : mod(z, 5) == 0 && t > 6 ? "hull_dark" : "glass_clear");
                set(x, y0 + 6, z, edge ? "hull_dark" : "hull");
                if (z > -44 && t < 6) set(x, y0 + 7, z, z == -43 ? "hull_stairs[facing=south]" : t > 5 || z == -31 ? "hull_dark" : "hull");
                if (z > -40 && t < 3) set(x, y0 + 8, z, mod(z, 3) == 0 ? "strip_command[axis=x]" : "titanium_rib[axis=x]");
            }
            // open bridge wings
            if (z >= -39 && z <= -36 && t > 7 && t < 14) { set(x, y0 + 3, z, t > 12.6 ? "hull_dark" : "hull"); if (t > 12.6) { set(x, y0 + 4, z, z == -36 ? "hull" : "glass_clear"); if (z == -39) set(x, y0 + 4, z, x < 0 ? "strip_reactor[axis=x]" : "strip_hydro[axis=x]"); } }
        }
        // inside the cabin: consoles along the glass, a lit back wall
        for (int x = -5; x < 5; x++) { set(x, y0 + 4, -34, "titanium_panel"); set(x, y0 + 5, -34, mod(x, 3) == 1 ? "lamp_warm" : "screen_command"); if (x % 2 == 0) set(x, y0 + 4, -43, "console_command[facing=south]"); }
        for (int s : new int[]{-5, 4}) for (int z : new int[]{-41, -37}) set(s, y0 + 6, z, "lamp_warm");
        // twin masts with yards, clear of the name
        for (int s = -1; s <= 1; s += 2) {
            int x = s < 0 ? -20 : 19, z = -24; box(x - 1, 78, z - 1, x + 1, 81, z + 1, "titanium_panel");
            for (int y = 82; y <= 104; y++) { set(x, y, z, y % 6 == 0 ? "strip_command" : y < 96 ? "titanium_rib" : "rod"); }
            for (int i = 1; i < 6; i++) { set(x + s * i, 94, z, i == 5 ? "lamp_cool" : "alu"); if (i < 4) { set(x + s * i, 99, z, "alu_slab"); set(x - s * i, 99, z, "alu_slab"); } if (i < 5) set(x + s * i, 88, z, "alu_slab"); }
            set(x, 105, z, s < 0 ? "strip_reactor" : "strip_hydro"); for (int y = 89; y < 94; y++) set(x + s * 4, y, z, "rod");
        }
    }

    /** Pointed foredeck below the command windows. */
    private void prow() {
        for (int z = NORTH; z <= -58; z++) {
            double w = 1.1 + (z - NORTH) * .62; int deep = 2 + (int) ((z - NORTH) * .42);
            for (int i = 0; i <= deep; i++) for (int x = -12; x < 12; x++) {
                double t = side(x), h = w - i * i * .22; if (t > h) continue; boolean edge = t > h - 1.05; int y = F - 1 - i;
                String s = i == 0 ? (edge ? mod(z, 4) == 0 ? "lamp_cool" : "hull_dark" : t < 1 && z > -70 ? "inlay_command" : mod(z, 4) == 0 ? "hull_dark" : "hull") : i == 1 ? "panel_command" : (i & 1) == 0 ? "hull" : "hull_dark";
                if (i == 1 && mod(z, 4) == 2 && edge) s = "strip_command[axis=z]"; add(x, y, z, s);
            }
        }
        // lit chevrons on the brow, above the command windows
        for (int x = -6; x < 6; x++) for (int y = 73; y < 79; y++) { int v = y + (int) (side(x) * .6); set(x, y, -60, side(x) < 5.6 && (v == 78 || v == 76) ? "lamp_warm" : "titanium"); }
        // bollards, winch housing and the tip light
        for (int x : new int[]{-4, 3}) { add(x, F, -62, "greeble"); add(x, F, -65, "lantern"); } box(-1, F, -63, 0, F, -62, "greeble");
        mast(0, F, F + 3, -70, "strip_reactor"); set(-1, F, -70, "greeble");
        for (int s : new int[]{-3, 2}) for (int z = NORTH; z < -62; z++) add(s, F - 4, z, z == NORTH ? "lamp_warm" : "alu");
    }

    // ---- one landmark per roof
    /** A dish opening along (ax, ay, az) with its vertex at the given point. */
    private void dish(double vx, double vy, double vz, double ax, double ay, double az, double r, String k) {
        double l = Math.sqrt(ax * ax + ay * ay + az * az); ax /= l; ay /= l; az /= l; light(vx + ax * r, vy + ay * r, vz + az * r); double foc = r * .62; int n = (int) r + 3;
        for (int x = (int) vx - n; x <= vx + n; x++) for (int y = (int) vy - n; y <= vy + n; y++) for (int z = (int) vz - n; z <= vz + n; z++) {
            double px = x + .5 - vx, py = y + .5 - vy, pz = z + .5 - vz, u = px * ax + py * ay + pz * az, q = Math.sqrt(Math.max(0, px * px + py * py + pz * pz - u * u)); if (q > r) continue; double e = u - q * q / (r * 2.1);
            if (e > -.62 && e <= .5) set(x, y, z, q > r - 1 ? "hull_dark" : Math.abs(q - r * .6) < .55 ? "wall_" + k : "ivory");
            else if (q < 1.6 && e < 0 && u > -2.4) add(x, y, z, "titanium");
            else if (q < .72 && u > 0 && u < foc) add(x, y, z, "alu");
            else if (q < 1.3 && u >= foc && u < foc + 1.4) set(x, y, z, "strip_" + k);
        }
    }
    private void comms() {
        int y = 78; drum(34, -40, 3.6, y, y + 1, (a, b, c, r) -> r > 2.6 ? "hull_dark" : "titanium"); drum(34, -40, 1.7, y + 2, y + 6, (a, b, c, r) -> b == y + 4 ? "strip_comms" : "titanium_rib");
        dish(34, 87, -41, -.28, .62, -.8, 8.4, "comms");
        drum(46, -48, 1.2, y, y + 2, (a, b, c, r) -> "titanium_rib"); dish(46, 83, -48.5, .5, .5, -.8, 3.7, "comms");
        drum(25, -46, 1.2, y, y + 1, (a, b, c, r) -> "titanium_rib"); dish(25, 82, -46.5, -.5, .6, -.8, 3.2, "comms");
        // lattice mast
        for (int h = y; h <= 103; h++) { int w = h < 90 ? 1 : 0; for (int i = -w; i <= w; i++) for (int j = -w; j <= w; j++) if (w == 0 || Math.abs(i) + Math.abs(j) == 2 || mod(h, 4) == 0 && Math.abs(i) + Math.abs(j) == 1) set(45 + i, h, -35 + j, w == 0 && h > 96 ? "rod" : mod(h, 4) == 2 && w > 0 ? "strip_comms" : "titanium"); }
        for (int h : new int[]{91, 94}) for (int i = -3; i <= 3; i++) { add(45 + i, h, -35, "alu_slab"); add(45, h, -35 + i, "alu_slab"); } set(45, 104, -35, "strip_reactor");
        for (int x = 24; x < 31; x += 2) { mast(x, y, y + 4 + mod(x, 5), -33, "strip_comms"); } box(38, y, -33, 42, y, -32, "greeble");
    }
    /** Glass bubbles over a glowing floor; the big one holds a mirror ball. */
    private void lounge() {
        double[][] b = {{-35, -41, 7}, {-25, -45, 3.6}, {-44, -36, 3.6}, {-26, -35, 3}};
        for (double[] o : b) {
            drum(o[0], o[1], o[2] + 1, 78, 78, (x, y, z, r) -> r > o[2] ? "hull_dark" : r > o[2] - 1 ? "titanium" : mod(x + z, 2) == 0 ? "inlay_lounge" : mod(x, 3) == 0 ? "inlay_lab" : "panel_lounge");
            dome(o[0], o[1], o[2], 79, 1.15, (x, y, z, r) -> { double a = Math.toDegrees(Math.atan2(z + .5 - o[1], x + .5 - o[0])), w = Math.abs(((a + 720) % 45) - 22.5); double arc = (22.5 - w) * Math.PI / 180 * Math.hypot(x + .5 - o[0], z + .5 - o[1]); boolean big = o[2] > 5;
                return y == 79 ? "strip_lounge" : big ? y > 84 || arc < .55 && y < 84 || arc < .8 && y == 84 ? "wall_lounge" : y == 83 && w > 8 ? "glass_lounge" : "glass_clear" : y > 78 + o[2] * .8 ? "wall_lounge" : "glass_lounge"; });
        }
        drum(-35, -41, 1.6, 80, 83, (x, y, z, r) -> y == 82 || r < 1 ? "lamp_cool" : null); set(-35, 84, -41, "rod"); set(-36, 84, -41, "rod");
        for (int i = 0; i < 6; i++) { add(-46 + i, 78, -47, "leaves_violet"); add(-24 + i % 4, 78, -49 + i / 4, "leaves_magenta"); }
    }
    /** Observatory dome with an open slit and a telescope, specimen pods around it. */
    private void lab() {
        double cx = 56, cz = -13, r0 = 7.4;
        drum(cx, cz, 8.4, 78, 79, (x, y, z, r) -> r < 6.4 ? y == 78 ? "titanium" : null : r > 7.5 ? y == 78 ? "hull_dark" : null : y == 79 && mod((int) Math.toDegrees(Math.atan2(z + .5 - cz, x + .5 - cx)) + 720, 30) < 15 ? "strip_lab" : "hull");
        dome(cx, cz, r0, 80, 1, (x, y, z, r) -> { if (Math.abs((x + .5 - cx) * .8 + (z + .5 - cz) * .6) < 1.3 && -(x + .5 - cx) * .6 - (z + .5 - cz) * .8 > -1.5) return null; return mod((int) Math.toDegrees(Math.atan2(z + .5 - cz, x + .5 - cx)) + 720, 30) < 7 && y < 86 ? "wall_lab" : "ivory"; });
        for (int i = -2; i < 10; i++) { double s = i * .9; int x = (int) Math.floor(cx - s * .45), y = (int) Math.floor(82 + s * .62), z = (int) Math.floor(cz - s * .62); for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) set(x - a, y, z - b, i > 7 ? "strip_lab" : i % 3 == 0 ? "titanium" : "alu"); }
        double[][] pods = {{49, -22, 2.6}, {48, -2, 2.6}, {61, 0, 2.2}, {49, -8, 2}}; String[] leaf = {"leaves_violet", "leaves_magenta", "leaves_green", "leaves_violet"};
        for (int i = 0; i < 4; i++) { double[] o = pods[i]; String l = leaf[i]; drum(o[0], o[1], o[2], 78, 78, (x, y, z, r) -> r > o[2] - 1 ? "titanium" : "inlay_lab"); dome(o[0], o[1], o[2], 79, 1, (x, y, z, r) -> "glass_lab"); drum(o[0], o[1], 1, 79, 79, (x, y, z, r) -> l); }
    }
    /** Landing pad with a lit cross and an ambulance craft on it. */
    private void medical() {
        double cx = 26, cz = -8;
        drum(cx, cz, 9, 78, 78, (x, y, z, r) -> { double a = Math.abs(x + .5 - cx), b = Math.abs(z + .5 - cz); return r > 8.1 ? mod(x + z, 4) == 0 ? "lamp_cool" : "hull_dark" : r > 6.9 ? "inlay_medical" : a < 1.6 && b < 6 || b < 1.6 && a < 6 ? "inlay_medical" : a < 2.6 && b < 7 || b < 2.6 && a < 7 ? "titanium" : "ivory"; });
        // the craft: nose north
        int x0 = 24, z0 = -11, y = 80;
        for (int x = x0; x < x0 + 4; x++) for (int z = z0; z < z0 + 8; z++) { boolean out = x == x0 || x == x0 + 3; set(x, y, z, z == z0 ? "ivory_stairs[facing=south]" : out ? z % 2 == 0 ? "panel_medical" : "ivory" : "ivory"); if (z > z0) set(x, y + 1, z, z == z0 + 1 ? "glass_clear" : out && z < z0 + 4 ? "glass_clear" : z > z0 + 6 ? "hull_dark" : "ivory"); if (z > z0 + 1 && z < z0 + 7 && !out) set(x, y + 2, z, z == z0 + 4 ? "strip_reactor[axis=x]" : "ivory_slab"); }
        for (int s : new int[]{x0 - 1, x0 + 4}) { for (int z = z0 + 3; z < z0 + 8; z++) set(s, y, z, z == z0 + 7 ? "strip_atrium[axis=x]" : "hull_dark"); set(s, y + 1, z0 + 5, "alu_slab"); set(s, y - 1, z0 + 5, "titanium"); } set(x0 + 1, y - 1, z0 + 2, "titanium"); set(x0 + 2, y - 1, z0 + 2, "titanium");
        box(19, 78, 2, 21, 79, 4, "titanium_panel"); set(20, 80, 3, "lamp_cool"); for (int x = 29; x < 34; x++) { set(x, 78, 3, "greeble"); set(x, 79, 3, x % 2 == 0 ? "strip_medical" : "titanium_rib"); }
        mast(32, 78, 86, -17, "strip_medical");
    }
    /** Radiator fins in ranks, twin stacks and a pipe run towards the reactor. */
    private void engineering() {
        for (int x = 20; x < 62; x += 4) { if (x == 36 || x == 40) continue; int h = x > 42 ? 5 : 4; for (int z = 11; z < 21; z++) for (int y = 80; y < 80 + h; y++) { boolean e = z == 11 || z == 20; set(x, y, z, y == 80 ? "titanium" : e ? "strip_engineering" : y == 79 + h ? "hull_dark" : (z + y) % 3 == 0 ? "hotplate" : "titanium_rib[axis=z]"); } for (int z = 12; z < 20; z += 7) set(x + 1, 80, z, "greeble"); }
        for (int z : new int[]{15, 16}) for (int x = 19; x < 61; x++) add(x, 80, z, "panel_engineering");
        for (int cx : new int[]{48, 57}) { drum(cx, 30, 3, 80, 91, (x, y, z, r) -> r < 1.6 ? y == 89 ? "hotplate" : y < 89 ? "titanium" : null : y == 80 || y == 91 ? "hull_dark" : y == 84 || y == 88 ? "panel_engineering" : y == 90 ? "strip_engineering[axis=y]" : "hull"); for (int y = 81; y < 90; y++) set(cx + 3, y, 30, "rod"); }
        for (int x = 34; x < 46; x++) { add(x, 80, 25, "pipe_engineering"); add(x, 81, 27, "pipe_engineering"); } box(51, 80, 28, 53, 82, 32, "greeble"); box(51, 81, 29, 53, 81, 31, "strip_engineering");
    }
    /** The crown: a glowing core between eight inclined pylons under a ring. */
    private void reactor() {
        double cx = 27, cz = 42;
        drum(cx, cz, 11, 85, 86, (x, y, z, r) -> y == 86 ? r > 3.4 && r < 5 ? "hazard" : r <= 3.4 ? "titanium" : null : r > 10 ? "hull_dark" : r > 9 ? "inlay_reactor" : r < 5 ? "titanium" : "hull");
        drum(cx, cz, 2.6, 87, 97, (x, y, z, r) -> r < 1.5 ? "reactor_core" : y == 87 || y == 97 || y == 92 ? "titanium" : "glass_reactor");
        drum(cx, cz, 1.5, 98, 102, (x, y, z, r) -> y > 100 ? r < 1 ? "strip_reactor" : null : "titanium_rib");
        for (int i = 0; i < 8; i++) { double a = Math.PI / 8 + i * Math.PI / 4; for (int y = 86; y <= 97; y++) { double q = 9 - Math.pow((y - 86) / 11.0, 1.6) * 3.6; for (double e = 0; e < 2; e += .7) { int x = (int) Math.floor(cx + Math.cos(a) * (q + e)), z = (int) Math.floor(cz + Math.sin(a) * (q + e)); set(x, y, z, e == 0 && y > 87 && y < 96 ? "strip_reactor" : y < 88 ? "hull_dark" : "hull"); } } }
        drum(cx, cz, 7.2, 98, 98, (x, y, z, r) -> r > 5.2 ? r > 6.2 ? "hull_dark" : "inlay_reactor" : null); drum(cx, cz, 5.4, 98, 98, (x, y, z, r) -> Math.min(Math.abs(x + .5 - cx), Math.abs(z + .5 - cz)) < .8 && r > 1.4 ? "titanium" : null);
        for (int x : new int[]{17, 36}) for (int z : new int[]{31, 53}) { set(x, 85, z, "greeble"); mast(x, 85, 90, z, "strip_reactor"); }
    }
    /** Three tanks side by side, piped to the tail fin that stands over the stern. */
    private void life() {
        for (double cx : new double[]{-7.5, 7.5}) {
            tube(cx, 81, 3.3, 33, 50, (x, y, z, r) -> { double e = Math.max(0, Math.max(34.5 - z, z - 48.5)); if (r > 3.3 - e * .9) return null; int m = mod(z, 5); return m == 0 ? "hull_dark" : r > 2.4 ? m == 2 && y > 82 ? "strip_life[axis=x]" : m == 3 || m == 2 ? "panel_life" : "ivory" : z < 35 || z > 48 ? "ivory" : null; });
            for (int z = 36; z < 50; z += 6) for (int x = -3; x < 3; x++) set((int) cx + x, 78, z, "titanium_rib");
        }
        for (int z = 30; z < 44; z++) { set(-1, 78, z, "titanium"); set(0, 78, z, "titanium"); set(-1, 79, z, mod(z, 4) == 0 ? "strip_life[axis=x]" : "hull"); set(0, 79, z, mod(z, 4) == 0 ? "strip_life[axis=x]" : "hull"); if (mod(z, 5) == 1) for (int x : new int[]{-4, -3, -2, 1, 2, 3}) set(x, 80, z, "pipe_life"); if (mod(z, 5) == 1) { set(-1, 80, z, "greeble"); set(0, 80, z, "greeble"); } }
        // tail fin, two thick and swept aft
        for (int y = 78; y <= 105; y++) { int h = y - 78, lead = 43 + (int) (h * .62), tail = 57 + (int) (h * .3) - (h < 6 ? 0 : (h - 6) / 7); for (int z = lead; z <= tail; z++) for (int x = -1; x < 1; x++) {
            boolean e = z == lead || z == tail; String s = y == 105 ? "hull_dark" : e ? z == tail && y > 82 && y % 3 != 0 ? "strip_atrium" : "hull_dark" : y > 92 && y < 97 ? "panel_atrium" : y == 97 || y == 92 ? "inlay_atrium" : (y - 78) % 5 == 0 ? "hull_dark" : "hull"; set(x, y, z, s); } }
        set(-1, 106, 62, "strip_reactor"); set(0, 106, 62, "strip_reactor"); for (int z = 45; z < 57; z++) { set(-2, 78, z, "hull_stairs[facing=east]"); set(1, 78, z, "hull_stairs[facing=west]"); }
    }
    /** Three square flues with lime throats over a hazard-striped plinth, and a hopper. */
    private void waste() {
        box(-28, 79, 29, -19, 79, 48, "titanium_panel"); for (int z = 29; z <= 48; z++) { set(-29, 79, z, "hazard"); set(-18, 79, z, "hazard"); }
        for (int i = 0; i < 3; i++) { int z0 = 31 + i * 6, h = 91 - i * 2; for (int x = -26; x < -21; x++) for (int z = z0; z < z0 + 4; z++) for (int y = 80; y <= h; y++) { boolean e = x == -26 || x == -22 || z == z0 || z == z0 + 3, corner = (x == -26 || x == -22) && (z == z0 || z == z0 + 3); if (!e && y > h - 2) set(x, y, z, y == h - 1 ? "inlay_waste" : null); else if (e) set(x, y, z, corner ? "hull_dark" : y == h ? "hull_dark" : y == h - 2 || y == h - 3 ? "strip_waste" : y == 84 ? "panel_waste" : y % 4 == 1 ? "titanium_rib" : "wall_waste"); } }
        for (int y = 79; y < 84; y++) box(-31 - (y - 79) / 2, y, 50 - (y - 79) / 2, -26 + (y - 79) / 2, y, 53, y == 83 ? "hazard" : "panel_waste"); box(-31, 83, 50, -26, 83, 52, "greeble");
        for (int z = 26; z < 50; z++) add(-31, 79, z, "pipe_waste");
    }
    /** Lashed containers, a gantry over them and the bay number in lights. */
    private void cargo() {
        String[] c = {"yellow", "teal", "white", "rust"}; int[][] at = {{-61, 12, 0}, {-61, 17, 1}, {-61, 12, 2}, {-54, 12, 3}, {-54, 17, 0}, {-47, 17, 2}, {-33, 11, 1}, {-33, 16, 0}, {-26, 11, 3}, {-44, 25, 3}, {-44, 29, 1}, {-47, 11, 1}}; java.util.Set<Long> used = new java.util.HashSet<>();
        for (int[] o : at) { int y = used.add(Deck.key(o[0], 0, o[1])) ? 82 : 84; for (int x = 0; x < 6; x++) for (int z = 0; z < 3; z++) for (int h = 0; h < 2; h++) set(o[0] + x, y + h, o[1] + z, "container_" + c[o[2]] + (x == 0 ? "_door" : "") + (h == 0 ? "_b" : "_t") + (x == 0 ? "[facing=west]" : "")); }
        // gantry along x
        for (int x : new int[]{-63, -40}) for (int z : new int[]{10, 21}) { for (int y = 82; y < 91; y++) set(x, y, z, y == 82 ? "hazard" : y == 87 ? "strip_cargo" : "titanium"); }
        for (int z : new int[]{10, 21}) for (int x = -65; x < -37; x++) { set(x, 91, z, mod(x, 5) == 0 ? "hazard" : "panel_cargo"); }
        for (int z = 10; z <= 21; z++) for (int x : new int[]{-52, -51}) set(x, 92, z, z == 10 || z == 21 ? "hull_dark" : "panel_cargo"); box(-53, 91, 14, -50, 91, 17, "greeble"); for (int y = 88; y < 91; y++) { set(-52, y, 15, "cable"); set(-51, y, 16, "cable"); } box(-53, 87, 14, -50, 87, 17, "hazard");
        int[] dig = {0b111101101101111, 0b111100111001111}; for (int i = 0; i < 2; i++) for (int r = 0; r < 5; r++) for (int q = 0; q < 3; q++) for (int a = 0; a < 4; a++) if ((dig[i] >> (14 - r * 3 - q) & 1) == 1) set(-59 + i * 8 + q * 2 + a % 2, 81, 24 + r * 2 + a / 2, "inlay_cargo");
        mast(-38, 82, 96, 34, "strip_reactor"); box(-20, 82, 11, -19, 83, 19, "titanium_panel"); for (int z = 11; z < 20; z += 2) set(-19, 83, z, "strip_cargo");
    }
    /** The cafeteria announces itself with a coffee cup, steam and all. */
    private void cafeteria() {
        double cx = -26, cz = -8;
        drum(cx, cz, 6.6, 79, 79, (x, y, z, r) -> r > 5.6 ? "wood" : "ivory_tile"); drum(cx, cz, 5, 80, 87, (x, y, z, r) -> { double w = 3.3 + (y - 80) * .24; return r > w ? null : y == 87 ? r > w - 1.1 ? "ivory" : null : y == 86 && r < w - 1 ? "wood_dark" : r < w - 1.2 && y > 80 ? null : y == 83 || y == 84 ? "panel_cafeteria" : "ivory"; });
        for (int[] o : new int[][]{{0, 85}, {1, 85}, {2, 84}, {2, 83}, {2, 82}, {1, 81}, {0, 81}}) for (int z = -9; z < -7; z++) set(-31 - o[0], o[1], z, "ivory");
        for (int i = 0; i < 9; i++) { int x = -26 + (int) Math.round(Math.sin(i * .8) * 1.3), z = -8; set(x, 88 + i, z, i % 3 == 2 ? "strip_cafeteria" : "glass_frost"); if (i < 6) set(x - 2, 88 + i, z - 1, i % 3 == 1 ? "strip_cafeteria" : "glass_frost"); }
        for (int z = -16; z < 4; z += 6) { set(-20, 79, z, "titanium"); set(-20, 80, z, "titanium"); set(-20, 81, z, "inlay_cafeteria"); } box(-33, 79, 0, -30, 80, 3, "titanium_panel"); box(-32, 81, 1, -31, 82, 2, "titanium_rib"); set(-32, 83, 1, "hotplate"); set(-31, 83, 2, "hotplate"); for (int x = -33; x < -19; x++) if (x % 2 == 0) set(x, 79, -17, "lantern");
    }
    /** Greenhouse: the roof course becomes a pitched glass house, planted in the void above the ceiling. */
    private void hydro() {
        int roof = 80;
        for (int x = -66; x < -44; x++) for (int z = -26; z < 4; z++) {
            Plan.Zone q = Frame.zone(x, z); if (q == null || q.room != Room.HYDROPONICS || Frame.rim(x, z) < 2) continue; int h = pitch(x, z), low = h;
            for (String f : Defs.DIRS) low = Math.min(low, pitch(x + View.dx(f), z + View.dz(f)));
            boolean ridge = h >= 6 && (x == -55 || x == -56), rib = mod(z, 6) == 1, solid = d.opaque(x, 78, z);
            for (int y = roof; y < roof + h; y++) set(x, y, z, (String) null);
            for (int y = Math.max(roof, Math.min(roof + low + (low < h ? 1 : 0), roof + h) - (rib || ridge ? 1 : 0)); y <= roof + h; y++) set(x, y, z, ridge ? mod(z, 6) == 1 ? "lamp_cool" : "hull" : rib ? "ivory" : "glass_clear");
            if (!solid || get(x, 79, z) != null) continue;
            int m = mod(x * 7 + z * 13 + x * z, 11); boolean path = mod(x, 6) == 2;
            if (path) set(x, 79, z, mod(z, 4) == 0 ? "lamp_cool" : "inlay_hydro"); else { set(x, 79, z, m < 6 ? "leaves_green" : m < 8 ? "leaves_deep" : "moss"); if (h > 2 && m % 4 == 0) set(x, 80, z, m == 4 ? "leaves_magenta" : m == 8 ? "leaves_amber" : "leaves_green"); if (h > 4 && m == 4) set(x, 81, z, "leaves_magenta"); }
        }
        for (int z : new int[]{-20, -2}) mast(-46, 81, 88, z, "strip_hydro");
    }
    private static int pitch(int x, int z) { Plan.Zone q = Frame.zone(x, z); if (q == null || q.room != Room.HYDROPONICS || Frame.rim(x, z) < 2) return 0; double e = Math.min(11 - Math.abs(x + 55 + .5), Math.min(z + 26.5, 4.5 - z)); if (z < -18 && x < -58) e = Math.min(e, (x + 66 + z + 26 - 6) * .7); if (x < -58 && z > -4) e = Math.min(e, (x + 66 - z - 4) * .7 + 3); return (int) Math.max(0, Math.min(6, (e - 1) * .75)); }

    // ---- outriggers
    private void sails() {
        for (int s = -1; s <= 1; s += 2) {
            // boom out of the forward rooms, then two inclined sails either side of it
            for (int i = 52; i < 80; i++) { int x = s > 0 ? i : -1 - i; for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) set(x, 83 + a, -35 + b, mod(i, 7) == 0 ? "strip_comms[axis=x]" : "titanium_rib[axis=x]"); }
            for (int i = 48; i < 54; i++) { int x = s > 0 ? i : -1 - i; box(x, 80 + (i - 48) / 2, -35, x, 84, -34, i % 3 == 0 ? "strip_comms[axis=x]" : "titanium_panel"); if (i < 51) box(x, 78, -36, x, 82, -33, "titanium_panel"); }
            for (int i = 56; i < 80; i++) for (int r = -7; r <= 8; r++) {
                int x = s > 0 ? i : -1 - i, y = 83 + r, z = -35 + Math.floorDiv(r, 2) + 1; if (r == 0 || r == 1) continue; int a = i - 56; boolean fr = a == 0 || a == 23 || a == 11 || a == 12 || r == -7 || r == 8 || r == -1 || r == 2;
                set(x, y, z, fr ? a == 0 || a == 23 || r == -7 || r == 8 ? "alu" : "titanium" : mod(a, 4) == 3 ? "wall_comms" : "panel_comms");
            }
            int x = s > 0 ? 79 : -80; for (int y = 82; y < 87; y++) set(x, y, -35, y == 84 ? s < 0 ? "strip_reactor" : "strip_hydro" : "hull_dark");
        }
    }
    /** Docking arms out of Cargo (west) and Engineering (east): a braced tube with a lit collar. */
    private void docks() {
        for (int s = -1; s <= 1; s += 2) {
            String k = s < 0 ? "cargo" : "engineering"; double cy = 74.5, cz = 18;
            for (int i = 66; i < 80; i++) { int x = s > 0 ? i : -1 - i; for (int y = 68; y < 82; y++) for (int z = 11; z < 26; z++) {
                double r = Math.max(Math.hypot(y + .5 - cy, z + .5 - cz), 0); boolean collar = i > 74; double R = collar ? 5.6 : 3.4; if (r > R || r < R - 1.3 || i < 68 && get(x, y, z) != null) continue; int m = mod(i, 4);
                add(x, y, z, collar ? i == 79 ? mod(y + z, 3) == 0 ? "lamp_warm" : "hazard" : i == 77 ? "strip_" + k + "[axis=x]" : i == 75 ? "hull_dark" : "hull" : m == 0 ? "hull_dark" : m == 2 && Math.abs(z + .5 - cz) < 1 ? "strip_" + k + "[axis=x]" : m == 2 ? "panel_" + k : "hull"); }
                if (i == 76) for (int y = 71; y < 78; y++) for (int z = 14; z < 22; z++) if (Math.hypot(y + .5 - cy, z + .5 - cz) < 4.3) set(x, y, z, mod(y, 2) == 0 ? "titanium_panel" : "titanium_tile"); }
        }
    }

    /** Engine lying along z: intake, banded body, waist and a flaring bell with a glowing throat. */
    private void engine(double cx, double cy, double r, int z0, int z1, String band, String fire, boolean intake) {
        int bell = z1 - (int) (r * .9); light(cx, cy, z1 - 1); light(cx, cy, z1 + 1);
        tube(cx, cy, r + .9, z0, z1, (x, y, z, q) -> {
            double nose = z - z0, R = z >= bell ? r * .74 + (z - bell) * (r * .26 + .9) / (z1 - bell) : z > bell - 3 ? r * .78 : nose < 4 && intake ? r - (3 - nose) * .5 : nose < 4 ? r - (3 - nose) * .9 : r; if (q > R) return null; int m = mod(z - z0, 7);
            if (z >= bell) return q > R - 1.25 ? z == z1 ? "titanium" : z == z1 - 2 ? "strip_atrium[axis=z]" : mod(z, 2) == 0 ? "hull_dark" : "titanium_rib[axis=z]" : z < bell + 2 ? q < R * .42 ? "lamp_cool" : q < R * .56 ? "titanium" : fire : null;
            if (z > bell - 3) return q > R - 1.6 ? "greeble" : null;
            if (intake && nose < 3) return q > R - 1.2 ? nose == 0 ? "hull_dark" : "hull" : nose == 2 ? q < 1.5 ? "titanium" : mod((int) Math.toDegrees(Math.atan2(y + .5 - cy, x + .5 - cx)) + 720, 45) < 18 ? "titanium" : fire : null;
            if (q < R - 1.4 && nose > 3) return null; return m == 0 ? "hull_dark" : m == 3 && q > R - 1.1 ? Math.abs(y + .5 - cy) < 1 ? "strip_" + band + "[axis=z]" : "panel_" + band : "hull";
        });
    }
    private void engines() {
        for (int s = -1; s <= 1; s += 2) {
            String k = s < 0 ? "cargo" : "engineering"; double cx = s * 60;
            engine(cx, 68, 7, 44, 78, k, "strip_atrium", true);
            // pylons to the hull, above the window slits
            for (int z = 37; z < 52; z++) for (int i = 52; i < 58; i++) { int x = s > 0 ? i : -1 - i; for (int y = 72; y < 75; y++) add(x, y, z, y == 73 ? mod(z, 4) == 0 && (i == 52 || i == 57) ? "strip_" + k : "hull" : "hull_dark"); }
            int in = s > 0 ? 43 : 36; for (int i = in; i < 55; i++) { int x = s > 0 ? i : -1 - i; for (int z = 54; z < 60; z++) if (z > 53 + (i - in) / 6) for (int y = 71; y < 74; y++) if (z < 58 || i > in + 6) add(x, y, z, y == 72 ? "hull" : "hull_dark"); }
            // dorsal blade on each nacelle
            for (int y = 75; y < 86; y++) for (int z = 56 + (y - 75) / 2; z < 70 - (y - 75) / 4; z++) for (int x = (int) cx - 1; x <= (int) cx; x++) set(x, y, z, z == 56 + (y - 75) / 2 || y == 78 ? "hull_dark" : z == 69 - (y - 75) / 4 && y > 76 ? "strip_atrium" : y == 81 || y == 82 ? "panel_" + k : y == 85 ? "hull_dark" : "hull"); set((int) cx, 86, 65, s < 0 ? "strip_reactor" : "strip_hydro"); set((int) cx - 1, 86, 65, s < 0 ? "strip_reactor" : "strip_hydro");
            engine(s * 24, 57, 4.6, 52, 72, s < 0 ? "waste" : "reactor", "strip_atrium", false);
        }
        engine(0, 56, 6.4, 50, 78, "life", "strip_atrium", false);
    }

    /** Underside: a keel blade, a sensor blister and a lit patch in each room's colour. */
    private void belly() {
        for (Plan.Zone q : Plan.ZONES) if (!q.corridor()) { String k = Frame.key(q.room); for (int x = (int) q.cx - 5; x < q.cx + 5; x++) for (int z = (int) q.cz - 5; z < q.cz + 5; z++) { double r = Math.hypot(x + .5 - q.cx, z + .5 - q.cz); int y = bottom(x, z); if (r < 5 && y > 50 && y < 63) set(x, y, z, r > 4 ? "titanium" : r > 3 ? "inlay_" + k : r < 1.6 ? "lamp_cool" : "hull_dark"); } }
        for (int z = -50; z < 50; z++) for (int x = -1; x < 1; x++) { int y = bottom(x, z), h = 2 + (int) (3 * Math.sin(Math.PI * (z + 50) / 100)); for (int i = 1; i <= h; i++) add(x, y - i, z, i == h ? "hull_dark" : i == 1 && mod(z, 6) == 0 ? "strip_atrium[axis=z]" : "hull"); }
        double cz = -10; for (int x = -7; x < 7; x++) for (int z = -17; z < -3; z++) for (int y = 49; y < 58; y++) { double r = Math.hypot(Math.hypot(x + .5, z + .5 - cz), (57 - y) * .9); if (r < 6.6 && r > 5.4 && (get(x, y, z) == null || y < 55)) set(x, y, z, mod(x, 5) == 0 || mod(z, 5) == 0 ? "titanium" : "glass_life"); else if (r < 3 && y < 56) set(x, y, z, "inlay_atrium"); }
    }
    private int bottom(int x, int z) { for (int y = Deck.Y0; y < F; y++) if (get(x, y, z) != null && get(x, y, z).def != null) return y; return 0; }

    /** Invisible lights in front of every large surface, only in open space. */
    private void floodlights() {
        for (int[] l : lamps) glow(l[0], l[1], l[2]);
        for (int x = -79; x < 80; x++) for (int z = NORTH; z < 80; z++) {
            double e = Plan.away(x + .5, z + .5); Plan.Zone q = Plan.nearest(x + .5, z + .5);
            if (e <= 2.1) { if (mod(x, 6) == 0 && mod(z, 6) == (mod(x, 12) == 0 ? 0 : 3)) glow(x, Frame.roof(q) + 4, z); if (mod(x, 8) == 0 && mod(z, 8) == 0) glow(x, 54, z); }
            else if (e > 4.6 && e < 5.4 && mod(x * 2 + z * 3, 11) == 0) for (int y : new int[]{60, 67, 74, 81}) if (y < Frame.roof(q) + 2) glow(x, y + mod(x + z, 2), z);
        }
        for (int s = -1; s <= 1; s += 2) { for (int i = 58; i < 80; i += 5) for (int y = 77; y < 94; y += 4) glow(s * i, y, -38 + (y - 77) / 2); for (int z = 44; z < 79; z += 7) { glow(s * 50, 70, z); glow(s * 70, 70, z); glow(s * 60, 79, z); glow(s * 60, 57, z); } }
        for (int y = 82; y < 106; y += 6) for (int z = 40; z < 66; z += 7) { glow(-4, y, z); glow(3, y, z); } for (int x = -18; x < 20; x += 6) { glow(x, 92, -25); glow(x, 98, -8); glow(x, 98, 14); }
        for (int z = -70; z < -56; z += 5) { glow(-9, 66, z); glow(8, 66, z); glow(-6, 57, z); glow(5, 57, z); }
    }
    private void light(double x, double y, double z) { lamps.add(new int[]{(int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z)}); }
    private void glow(int x, int y, int z) { if (ok(x, y, z) && get(x, y, z) == null) d.set(x, y, z, "light[level=15]"); }
}
