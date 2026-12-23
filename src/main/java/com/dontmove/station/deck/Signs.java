package com.dontmove.station.deck;

import com.dontmove.core.Plan;

/** Room lettering over every doorway, on both sides, and a digital clock beside the first doorway of each room. */
final class Signs {
    private Signs() {}
    /** Puts all signs up, keeps the cells they need, takes them down again. Rooms are drawn around those cells. */
    static void reserve(Deck d) {
        build(d); Finish.fitSigns(d);
        for (int y = Deck.F; y < Deck.F + 24; y++) for (int x = Frame.map.minX; x < Frame.map.minX + Frame.map.w; x++) for (int z = Frame.map.minZ; z < Frame.map.minZ + Frame.map.d; z++) {
            Spec s = d.get(x, y, z); if (s == null || s.def == null) continue; boolean sign = s.def.kind.equals("sign"); if (!sign && !s.def.kind.equals("clock")) continue;
            double full = sign ? Meshes.signHalf(Integer.parseInt(s.get("room"))) : Meshes.CLOCK_HALF, half = Math.min(full, Integer.parseInt(s.get("fit")) * .5);
            Finish.plate(x, y, z, Integer.parseInt(s.get("rot")), half, Math.min(1, half / full), (a, b, c) -> { d.signs.add(Deck.key(a, b, c)); return true; }); d.set(x, y, z, (Spec) null);
        }
    }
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
