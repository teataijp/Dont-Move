package com.dontmove.station.deck;

import com.dontmove.core.Plan;

/** Room lettering over every doorway, on both sides, and a digital clock beside the first doorway of each room. */
final class Signs {
    private Signs() {}
    static void build(Deck d) {
        boolean[] clock = new boolean[Frame.map.zones.size() + 1];
        for (Plan.Door o : Frame.map.doors) {
            if (o.upper()) continue;
            for (int s = -1; s <= 1; s += 2) {
                Plan.Zone here = Frame.side(o, s), there = Frame.side(o, -s); int x = o.alongX() ? (o.x0() + o.x1()) / 2 : s < 0 ? o.x0() - 1 : o.x1(), z = o.alongX() ? s < 0 ? o.z0() - 1 : o.z1() : (o.z0() + o.z1()) / 2;
                String face = o.alongX() ? s < 0 ? "north" : "south" : s < 0 ? "west" : "east"; int rot = Defs.dir(face) * 6, y = Deck.F + Frame.height(o);
                if (here.room != there.room) hang(d, x, y, z, "room_sign[rot=" + rot + ",room=" + there.room.ordinal() + "]");
                if (!clock[here.index]) for (int k = 5; k < 9 && !clock[here.index]; k++) for (int t = -1; t <= 1 && !clock[here.index]; t += 2) {
                    int X = x + (o.alongX() ? t * k : 0), Z = z + (o.alongX() ? 0 : t * k); Spec w = d.get(X - View.dx(face), y - 1, Z - View.dz(face));
                    if (d.get(X, y - 1, Z) == null && Frame.zone(X, Z) == here && w != null && w.opaque()) { d.set(X, y - 1, Z, "wall_clock[rot=" + rot + "]"); clock[here.index] = true; }
                }
            }
        }
    }
    private static void hang(Deck d, int x, int y, int z, String id) {
        Spec s = d.get(x, y, z); if (s == null || s.def == null || s.def.decal) d.set(x, y, z, id); else d.problems.add("no space for " + id + " at " + x + "," + y + "," + z + " because of " + s);
    }
}
