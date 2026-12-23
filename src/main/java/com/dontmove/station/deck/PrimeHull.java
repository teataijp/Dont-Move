package com.dontmove.station.deck;

import com.dontmove.core.Plan;
import com.dontmove.core.Room;

import java.util.ArrayList;

/**
 * Everything outside the walls of Asterion Prime. This file dresses walls, roofs, bridges and boulevards and places the light;
 * {@link PrimeHullCrown} has the hall and the bow, {@link PrimeHullRoofs} one landmark per pavilion, {@link PrimeHullSpace} what
 * floats around them. Nothing here can be reached; it is seen from the shuttle at (0, 91, -103) and through the windows.
 */
final class PrimeHull extends PrimeHullPen {
    private PrimeHull(Deck d) { super(d, new ArrayList<>()); }
    static void build(Deck d) {
        survey(d); PrimeHull h = new PrimeHull(d);
        h.fields(); h.facade(); h.corners(); h.bridges(); h.boulevards();
        new PrimeHullCrown(h).draw(); new PrimeHullRoofs(h).draw(); new PrimeHullSpace(h).draw();
        h.floodlights();
    }

    /** One more course outside every wall: fins on the piers, every other one a stepped buttress with a pinnacle, a sill and a cornice. */
    private void facade() {
        for (int x = Frame.X0 - 2; x < Frame.X0 + Frame.W + 2; x++) for (int z = Frame.Z0 - 2; z < Frame.Z0 + Frame.D + 2; z++) {
            if (Frame.hull(x, z)) continue; int n = 0, wx = 0, wz = 0;
            for (String f : Defs.DIRS) if (Frame.hull(x + View.dx(f), z + View.dz(f))) { n++; wx = View.dx(f); wz = View.dz(f); }
            if (n == 0) continue; Plan.Zone q = Frame.map.nearest(x + .5, z + .5); String k = Frame.key(q.room); int t = top(x + wx, z + wz); boolean slant = n > 1 || Frame.inner(x + wx, z + wz); int along = mod(wx != 0 ? z : x, 12);
            add(x, F - 1, z, "hull_dark"); add(x, t, z, slant ? "hull_dark" : "hull_stairs[facing=" + face(wx, wz) + ",half=top]"); if (!slant) { add(x, t + 1, z, "hull_slab"); add(x, F - 2, z, "hull_stairs[facing=" + face(wx, wz) + ",half=top]"); }
            if (slant || along != 0 && along != 11 && along != 5 && along != 6) continue;
            // two thick fins sit exactly on the dark piers between the windows
            boolean bow = q.room == Room.COMMAND && z < -88, big = (along == 0 || along == 11) && !q.corridor() && !bow; int up = t + (big ? 5 : bow ? 0 : 1), low = F - (big ? 7 : 3);
            // bridges keep their panes open to the sides
            for (int y = low; y <= up; y++) if (!q.corridor() || y < F || y > t - 4) set(x, y, z, y == up ? big ? "strip_" + k : "hull_dark" : y == t || y == F - 1 ? "hull_dark" : y > F + 4 && y < F + 7 ? "strip_" + k : y == t - 3 ? "panel_" + k : "hull");
            if (big && !Frame.hull(x - wx * 2, z - wz * 2)) for (int y = low + 2; y <= t + 1; y++) add(x - wx, y, z - wz, y > t - 4 ? y == t + 1 ? "hull_stairs[facing=" + face(wx, wz) + "]" : "hull" : y < F - 1 ? "hull" : y == F - 1 ? "hull_stairs[facing=" + face(wx, wz) + "]" : null);
        }
    }
    static String face(int dx, int dz) { return dx > 0 ? "east" : dx < 0 ? "west" : dz > 0 ? "south" : "north"; }

    /** Turrets on the outer corners of the pavilions. */
    private void corners() {
        for (Plan.Zone q : Frame.map.zones) {
            if (q.corridor() || q.index == 1) continue; double[] o = q.outline; int n = o.length / 2; String k = Frame.key(q.room); int t = Frame.roof(q);
            for (int i = 0; i < n; i++) {
                int a = (i + n - 1) % n * 2, b = (i + 1) % n * 2; double X = o[i * 2], Z = o[i * 2 + 1], ax = X - o[a], az = Z - o[a + 1], bx = X - o[b], bz = Z - o[b + 1], la = Math.hypot(ax, az), lb = Math.hypot(bx, bz), ox = ax / la + bx / lb, oz = az / la + bz / lb, l = Math.hypot(ox, oz); ox /= l; oz /= l;
                double px = X + ox * 3.6, pz = Z + oz * 3.6; if (Frame.map.zone(X + ox, Z + oz) == q || pz < -80 || Frame.map.away(X + ox * 5.5, Z + oz * 5.5) <= 2.1) continue;
                boolean court = Frame.map.away(X + ox * 10, Z + oz * 10) < 9; // corbelled out below the cornice where a full turret would stand in a window
                spire(Math.round(px), Math.round(pz), 1.6, court ? t - 8 : F - 12, t + 3, Math.min(TOP, t + 10), k);
            }
        }
    }

    /** Roof plating: a glowing outline in the room's colour inside the parapet, plates and seams in the field. The greenhouse keeps its glass. */
    private void fields() {
        for (int x = Frame.X0; x < Frame.X0 + Frame.W; x++) for (int z = Frame.Z0; z < Frame.Z0 + Frame.D; z++) {
            Plan.Zone q = Frame.zone(x, z); if (q == null || q.room == Room.HYDROPONICS) continue; int rim = Frame.rim(x, z), gx = mod(q.cx == 0 ? (int) side(x) : x, 8), gz = mod(z, 8); String k = Frame.key(q.room);
            if (q.corridor()) { roof(x, z, rim == 1 ? "hull_dark" : "titanium_tile"); continue; }
            roof(x, z, rim == 1 ? "hull_dark" : rim == 2 ? mod(x + z, 9) == 0 ? "titanium" : "inlay_" + k : gx == 0 || gz == 0 ? "titanium_tile" : (gx == 4 || gx == 3) && (gz == 4 || gz == 3) ? "alu_panel" : mod(x / 8 * 3 + z / 8 * 5 + (x < 0 ? 1 : 0), 4) == 0 ? "hull_dark" : "hull");
        }
    }

    /** Every bridge: hoops over the roof, a light line, and a deep arch below that carries it. */
    private void bridges() {
        for (Plan.Zone q : Frame.map.zones) {
            if (!q.corridor() || q.ceiling != 13) continue; boolean ax = q.x1 - q.x0 > q.z1 - q.z0 || q.name.equals("Captain's Bridge") || q.name.equals("Signal Bridge"); if (q.name.equals("Velvet Bridge") || q.name.equals("Echo Bridge")) ax = false;
            int a0 = (int) (ax ? q.x0 : q.z0), a1 = (int) (ax ? q.x1 : q.z1), c = (int) Math.floor(ax ? q.cz : q.cx), y = Frame.roof(q); int len = a1 - a0;
            for (int i = a0; i < a1; i++) {
                double u = (i + .5 - a0) / len; int drop = 2 + (int) Math.round(9 * Math.pow(Math.abs(u * 2 - 1), 2)); boolean hoop = mod(i - a0 - len / 2 % 4, 4) == 0;
                for (int j = -6; j <= 5; j++) {
                    double t = Math.abs(j + .5 + (ax ? q.cz : q.cx) - c), h = 3.4 * Math.sqrt(Math.max(0, 1 - t * t / 42)); int x = ax ? i : c + j, z = ax ? c + j : i;
                    if (hoop) for (int k = 1; k <= h + 1; k++) if (k > h - .9 || t > 4.6) add(x, y + k, z, k > 3 ? "titanium" : "hull"); if (t < 1) { add(x, y + 1, z, hoop ? "titanium" : mod(i, 2) == 0 ? "strip_atrium" + (ax ? "[axis=x]" : "[axis=z]") : "titanium_rib" + (ax ? "[axis=x]" : "[axis=z]")); }
                    // spandrels: two ribs with verticals between a level chord and the arch
                    if (t > 3 && t < 5.2) for (int k = 0; k <= drop; k++) if (k == drop || k == drop - 1 || k == 0 || mod(i - a0, 4) == 0 || i == a0 || i == a1 - 1) add(x, 61 - k, z, k == drop ? "hull_dark" : k == drop - 1 ? "hull" : "titanium");
                    if (t <= 3 && mod(i - a0, 4) == 0) add(x, 61 - drop, z, t < 1 ? "lamp_warm" : "titanium");
                }
            }
        }
    }

    /** The four boulevards wear glass vaults over a glowing spine, so the axes of the plan can be read from outside. */
    private void boulevards() {
        for (Plan.Zone q : Frame.map.zones) {
            if (!q.corridor() || q.ceiling != 18) continue; boolean ax = q.x1 - q.x0 > q.z1 - q.z0; int a0 = (int) (ax ? q.x0 : q.z0) + 1, a1 = (int) (ax ? q.x1 : q.z1) - 2, c = (int) (ax ? q.cz : q.cx), y = Frame.roof(q); double half = 7.6, rise = 3.9;
            for (int i = a0; i <= a1; i++) for (int j = -9; j <= 8; j++) {
                double t = side(j), h = rise * Math.sqrt(Math.max(0, 1 - t * t / half / half)), in = t + 1 > half ? 0 : rise * Math.sqrt(1 - (t + 1) * (t + 1) / half / half); int x = ax ? i : c + j, z = ax ? c + j : i; boolean end = i == a0 || i == a1, rib = mod(i - a0, 6) == 0 || end;
                if (t < 7) roof(x, z, t < 1 ? "lamp_warm" : t < 2 ? "titanium" : t < 5 ? mod(i, 6) == 3 ? "inlay_atrium" : "ivory" : "titanium");
                if (t > half) { add(x, y + 1, z, t > 8 ? "hull_dark" : mod(i, 3) == 0 ? "strip_atrium" + (ax ? "[axis=x]" : "[axis=z]") : "titanium"); continue; }
                for (int k = 1; k <= Math.round(h) + 1; k++) if (end || k > Math.round(in)) set(x, y + k, z, rib ? "ivory" : t < 1 ? "titanium_rib" + (ax ? "[axis=x]" : "[axis=z]") : "glass_clear");
            }
        }
    }

    /** Invisible lights in front of every large surface, only in open space. */
    private void floodlights() {
        for (int[] l : lamps) glow(l[0], l[1], l[2]);
        for (int x = Frame.X0 - 8; x < Frame.X0 + Frame.W + 8; x++) for (int z = Math.max(NORTH, Frame.Z0 - 8); z < Frame.Z0 + Frame.D + 8; z++) {
            double e = Frame.map.away(x + .5, z + .5); Plan.Zone q = Frame.map.nearest(x + .5, z + .5);
            if (e <= 2.1) { if (mod(x, 6) == 0 && mod(z, 6) == (mod(x, 12) == 0 ? 0 : 3)) for (int k = 3; k < 7; k++) if (get(x, top(x, z) + k, z) == null) { glow(x, top(x, z) + k, z); break; } if (mod(x, 8) == 0 && mod(z, 8) == 0) glow(x, 53, z); }
            else if (e > 5 && e < 6 && mod(x * 2 + z * 3, 11) == 0) for (int y = 60; y < Frame.roof(q) + 3; y += 7) glow(x, y + mod(x + z, 2), z);
        }
    }
}
