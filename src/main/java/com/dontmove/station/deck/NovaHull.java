package com.dontmove.station.deck;

import com.dontmove.core.Plan;
import com.dontmove.core.Room;

import java.util.ArrayList;

/**
 * Asterion Nova from outside: a station grown in three ages round an off-centre hall, and no two sides alike. This file dresses
 * walls, plain roofs, the little houses over the Bend and the bridges, and places the light. {@link NovaHullCrown} has the snail
 * shell over the hall, the beacon tower and the harp, {@link NovaHullRoofs} one landmark per room and {@link NovaHullSpace} what
 * floats around. Nothing here can be reached.
 */
final class NovaHull extends NovaHullPen {
    /** Middle of the round hall. */
    static final double HX = -14, HZ = -9;
    private NovaHull(Deck d) { super(d, new ArrayList<>()); }
    static void build(Deck d) {
        survey(d); NovaHull h = new NovaHull(d); h.glaze();
        h.fields(); h.facade(); h.kerbs(); h.attics(); h.bridges();
        new NovaHullCrown(h).draw(); new NovaHullRoofs(h).draw(); new NovaHullSpace(h).draw();
        h.floodlights();
    }
    /** The rooms fanned round the hall keep the soft lines of the first map. */
    static boolean fan(Plan.Zone q) { return q.room == Room.ATRIUM && q.index == 1 || q.room == Room.COMMAND || q.room == Room.CAFETERIA || q.room == Room.HYDROPONICS || q.room == Room.LOUNGE; }
    static String face(int dx, int dz) { return dx > 0 ? "east" : dx < 0 ? "west" : dz > 0 ? "south" : "north"; }

    /** Panes for clerestory openings that look out over a neighbour's roof: the frame leaves those next to a slanted wall open. */
    private void glaze() {
        for (int x = Frame.X0; x < Frame.X0 + Frame.W; x++) for (int z = Frame.Z0; z < Frame.Z0 + Frame.D; z++) {
            if (!Frame.hull(x, z) || Frame.zone(x, z) != null) continue; int t = top(x, z);
            for (int y = 77; y < t; y++) if (get(x, y, z) == null) for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (y > top(X, Z) && get(X, y, Z) == null) { d.set(x, y, z, "glass_clear"); break; } }
        }
    }

    /** Plating: rays and rings round the hall in the west, riveted plates in the east, a lit outline in the room's colour everywhere. */
    private void fields() {
        for (int x = Frame.X0; x < Frame.X0 + Frame.W; x++) for (int z = Frame.Z0; z < Frame.Z0 + Frame.D; z++) {
            Plan.Zone q = Frame.zone(x, z); if (q == null || q.room == Room.HYDROPONICS) continue; Spec now = get(x, top(x, z), z); if (now == null || !now.opaque()) continue;
            int rim = Frame.rim(x, z); String k = Frame.key(q.room), s; double a = x + .5 - HX, b = z + .5 - HZ, r = Math.hypot(a, b);
            if (rim == 1) s = "hull_dark"; else if (q.corridor()) s = "titanium_tile"; else if (rim == 2) s = mod(x + z, 9) == 0 ? "titanium" : "inlay_" + k;
            else if (fan(q)) s = mod((int) r, 7) == 0 ? "hull_dark" : rib(a, b, 40, 0) < .5 ? "titanium_tile" : mod((int) r / 7 + deg(a, b) / 9, 3) == 0 ? "alu_panel" : "hull";
            else { int gx = mod(x + z / 16 * 3, 9), gz = mod(z, 7); s = gx == 0 || gz == 0 ? "titanium_tile" : gx == 4 && gz == 3 ? "greeble" : mod(x / 9 * 5 + z / 7 * 3, 4) == 0 ? "hull_dark" : "hull"; }
            roof(x, z, s);
        }
    }

    private boolean glazed(int x, int y, int z) { if (!Frame.hull(x, z)) return false; Spec s = get(x, y, z); return s == null || s.def == null || !s.opaque(); }
    /** One more course outside every wall. Its fins stand only on the piers between the windows and end at different heights. */
    private void facade() {
        for (int x = Frame.X0 - 2; x < Frame.X0 + Frame.W + 2; x++) for (int z = Frame.Z0 - 2; z < Frame.Z0 + Frame.D + 2; z++) {
            if (Frame.hull(x, z)) continue; int n = 0, wx = 0, wz = 0, t = 0; boolean open = false, near = false;
            for (String f : Defs.DIRS) { int X = x + View.dx(f), Z = z + View.dz(f); if (!Frame.hull(X, Z)) continue; n++; wx = View.dx(f); wz = View.dz(f); t = Math.max(t, top(X, Z)); for (int h : new int[]{3, 5, 12, 15}) if (F + h < top(X, Z) - 3 && glazed(X, F + h, Z)) open = true; }
            if (n == 0) continue; Plan.Zone q = Frame.map.nearest(x + .5, z + .5); String k = Frame.key(q.room); boolean fan = fan(q);
            for (int i = -2; i <= 2; i++) for (int j = -2; j <= 2; j++) for (int h : new int[]{5, 12}) if (F + h < t - 3 && glazed(x + i, F + h, z + j)) near = true;
            add(x, F - 1, z, "hull_dark"); add(x, t, z, n > 1 || fan ? fan ? "ivory" : "hull_dark" : "hull_stairs[facing=" + face(wx, wz) + ",half=top]");
            if (open || q.corridor()) continue; boolean fin = near || mod(wx != 0 ? z : x, 6) == 0; if (!fin) continue;
            double a = Math.atan2(z + .5 - HZ, x + .5 - HX); int up = t + 1 + (fan ? (int) Math.round(1.6 + 1.6 * Math.sin(a * 5 + 1)) : mod((int) Math.floor((wx != 0 ? z : x) / 6.0) * 5, 4)), low = F - 2 - (fan ? (int) Math.round(1 + Math.sin(a * 4)) : 1);
            if (q.room == Room.COMMAND && z < -54) up = 80; else if (q.room == Room.COMMAND && x > -8) up = t; // they carry the name, and keep the tower in view
            for (int y = low; y <= up; y++) {
                String s = y == up ? fan ? "lamp_warm" : "hull_dark" : y == low ? "hull_dark" : y == F - 1 || y == t ? "hull_dark" : y == t - 2 ? "panel_" + k : y > F + 8 && y < F + 12 ? "strip_" + k : fan ? "ivory" : "hull"; set(x, y, z, s);
            }
        }
    }

    /** A raised, lit kerb round every skylight, so the glass looks set in on purpose. The hall's becomes the shaft of the shell. */
    private void kerbs() {
        for (int x = Frame.X0; x < Frame.X0 + Frame.W; x++) for (int z = Frame.Z0; z < Frame.Z0 + Frame.D; z++) {
            Plan.Zone q = Frame.zone(x, z); if (q == null || q.index == 1 || q.room == Room.HYDROPONICS || sky(x, z) || !sky(x - 1, z - 1, x + 1, z + 1)) continue;
            add(x, top(x, z) + 1, z, mod(x + z, 4) == 0 ? "strip_" + Frame.key(q.room) : "titanium"); if (mod(x, 5) == 0 && mod(z, 5) == 0) light(x, top(x, z) + 3, z);
        }
    }

    private static final String[] COAT = {"wall_cafeteria", "ivory", "wall_lounge", "wood", "wall_command", "wall_life", "ivory_panel"};
    /** The attics of the street: a crooked row of little gabled houses along the outer kerb of the Bend, no two alike. Nobody lives there. */
    private void attics() {
        for (int x = 9; x < 34; ) { int n = 9 - x, w = 4 + mod(n * 3, 3); if (x + w > 34) break; house(x, -13, w, 4, true, 2 + mod(x * 5, 3), COAT[mod(x, 7)], x); x += w + mod(x, 2); }
        for (int z = -8; z < 30; ) { int l = 4 + mod(z * 5, 3); if (z + l > 30) break; house(36, z, 3, l, false, 2 + mod(z * 3, 4), COAT[mod(z + 2, 7)], z); z += l + mod(z, 2); }
        // the corner house has a turret
        drum(37, -11, 2.4, 81, 89, (x, y, z, r) -> y == 89 || y == 81 ? "hull_dark" : r < 1.2 ? null : y == 84 || y == 87 ? mod(x + z, 2) == 0 ? "lamp_warm" : "ivory" : "ivory"); drum(37, -11, 1.6, 90, 91, (x, y, z, r) -> "wall_reactor"); drum(37, -11, .8, 92, 93, (x, y, z, r) -> y == 93 ? "lamp_warm" : "wall_reactor"); light(33, 88, -11); light(37, 86, -7);
    }
    /** A gabled block; the ridge runs along the longer side of the street. */
    private void house(int x0, int z0, int w, int l, boolean ax, int h, String coat, int seed) {
        if (sky(x0, z0, x0 + w - 1, z0 + l - 1)) return; int y = 80, across = ax ? l : w, along = ax ? w : l; String tile = mod(seed, 3) == 0 ? "titanium" : "hull";
        for (int i = 0; i < along; i++) for (int j = 0; j < across; j++) {
            int x = x0 + (ax ? i : j), z = z0 + (ax ? j : i), rise = Math.min(j, across - 1 - j); boolean gable = i == 0 || i == along - 1, side = rise == 0;
            for (int k = 1; k <= h + rise; k++) if (gable || side) add(x, y + k, z, k <= h && k > 1 && (gable ? rise > 0 : mod(i, 2) == 1) && mod(k * 3 + i + seed, 4) != 0 ? "lamp_warm" : k == 1 ? "hull_dark" : coat);
            boolean ridge = across % 2 == 1 && j == across / 2, low = j < across / 2; add(x, y + h + rise + 1, z, ridge ? tile + "_slab" : tile + "_stairs[facing=" + (ax ? low ? "south" : "north" : low ? "east" : "west") + "]");
        }
        int cx = x0 + (ax ? 1 : 0), cz = z0 + (ax ? 0 : 1); if (mod(seed, 2) == 0) for (int k = h + 1; k < h + 5; k++) set(cx, y + k, cz, k == h + 4 ? "hull_dark" : "wall_engineering");
        light(x0 + (ax ? w / 2 : -2), y + h + 2, z0 + (ax ? l + 1 : l / 2)); light(x0 + w / 2, y + h + 5, z0 + l / 2);
    }

    /** The bridges: a pointed glass lantern above and a boat-shaped belly below, each with its own number of lamps. */
    private void bridges() {
        int no = 0;
        for (Plan.Zone q : Frame.map.zones) {
            if (!q.corridor() || q.name.equals("The Bend")) continue; no++; int y = Frame.roof(q), x0 = (int) q.x0, x1 = (int) q.x1, z0 = (int) q.z0, z1 = (int) q.z1;
            for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) {
                double a = Math.min(x - x0, x1 - 1 - x), b = Math.min(z - z0, z1 - 1 - z); int h = (int) (Math.min(a, b) * 1.6) + 1; roof(x, z, Math.min(a, b) < 1 ? "hull_dark" : "lamp_cool"); if (Math.min(a, b) < 1) continue; boolean edge = Math.abs(a - b) < .5 || Math.min(a, b) == 1 && mod(x + z, 3) == 0;
                for (int k = Math.max(1, h - 1); k <= h; k++) add(x, y + k, z, k == h && Math.min(a, b) >= (x1 - x0) / 2 - 1 ? "strip_atrium" : edge ? "ivory" : "glass_clear");
                int drop = (int) Math.round(Math.min(a + 1, b + 1) * 1.5); for (int k = 0; k <= drop; k++) if (k >= drop - 1) add(x, 60 - k, z, k == drop && a > 0 && b > 0 && mod(z, no + 1) == 0 ? "lamp_warm" : k == drop ? "hull_dark" : "hull");
            }
            light(q.cx, y + 7, q.cz); light(q.cx, 52, q.cz);
        }
    }

    /** Invisible lights in front of every large surface, only in open space. */
    private void floodlights() {
        for (int[] l : lamps) glow(l[0], l[1], l[2]);
        for (int x = Frame.X0 - 8; x < Frame.X0 + Frame.W + 8; x++) for (int z = Math.max(WALL, Frame.Z0 - 8); z < Frame.Z0 + Frame.D + 8; z++) {
            double e = Frame.map.away(x + .5, z + .5); Plan.Zone q = Frame.map.nearest(x + .5, z + .5);
            if (e <= 2.1) { if (mod(x, 6) == 0 && mod(z, 6) == (mod(x, 12) == 0 ? 0 : 3)) for (int k = 3; k < 7; k++) if (get(x, top(x, z) + k, z) == null) { glow(x, top(x, z) + k, z); break; } if (mod(x, 8) == 0 && mod(z, 8) == 0) glow(x, 53, z); }
            else if (e > 5 && e < 6 && mod(x * 2 + z * 3, 11) == 0) for (int y = 60; y < Frame.roof(q) + 3; y += 7) glow(x, y + mod(x + z, 2), z);
        }
    }
}
