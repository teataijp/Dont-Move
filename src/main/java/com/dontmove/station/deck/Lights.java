package com.dontmove.station.deck;

import com.dontmove.core.Plan;

import java.util.ArrayDeque;

/** Adds invisible fill lights so every standing place is evenly lit; computes block light the way the game does. */
public final class Lights {
    private static final int W = Deck.SIZE, H = Deck.H;
    private final Deck d; public final byte[] lvl = new byte[W * W * H];
    private final ArrayDeque<int[]> q = new ArrayDeque<>();

    public Lights(Deck d) {
        this.d = d;
        for (int y = Deck.Y0; y < Deck.Y0 + H; y++) for (int z = Deck.MIN; z < Deck.MIN + W; z++) for (int x = Deck.MIN; x < Deck.MIN + W; x++) {
            Spec s = d.get(x, y, z); if (s != null && s.emission() > 0) seed(x, y, z, s.emission());
        }
        run();
    }
    public int at(int x, int y, int z) { return Deck.inside(x, y, z) ? lvl[Deck.idx(x, y, z)] : 0; }
    void seed(int x, int y, int z, int l) { int i = Deck.idx(x, y, z); if (lvl[i] < l) { lvl[i] = (byte) l; q.add(new int[]{x, y, z}); } }
    /** Slabs and stairs count as closed here, so the real engine is never darker than this. */
    private static boolean blocks(Spec s) { return s != null && (s.opaque() || s.def != null && (s.def.kind.equals("slab") || s.def.kind.equals("stairs"))); }
    void run() {
        int[] p;
        while ((p = q.poll()) != null) {
            int l = at(p[0], p[1], p[2]) - 1; if (l <= 0) continue;
            for (int i = 0; i < 6; i++) {
                int x = p[0] + (i == 0 ? 1 : i == 1 ? -1 : 0), y = p[1] + (i == 2 ? 1 : i == 3 ? -1 : 0), z = p[2] + (i == 4 ? 1 : i == 5 ? -1 : 0);
                if (!Deck.inside(x, y, z) || at(x, y, z) >= l || blocks(d.get(x, y, z))) continue;
                lvl[Deck.idx(x, y, z)] = (byte) l; q.add(new int[]{x, y, z});
            }
        }
    }
    public static boolean solidTop(Spec s) { return s != null && Defs.boxes(s).length > 0; }

    static void solve(Deck d) {
        // regular grid first for even floors, then whatever is still dim
        int x0 = Frame.map.minX, x1 = x0 + Frame.map.w, z0 = Frame.map.minZ, z1 = z0 + Frame.map.d;
        boolean tall = Frame.map == com.dontmove.core.Layout.PRIME; int[] levels = tall ? new int[]{67, 71, 79, 87, 95} : new int[]{67, 71, 79}; int top = tall ? 99 : 85;
        for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) {
            if (Math.floorMod(x, 5) != 0 || Math.floorMod(z + (Math.floorMod(x, 10) == 0 ? 0 : 3), 6) != 0 || Frame.zone(x, z) == null) continue;
            for (int y : levels) if (d.get(x, y, z) == null && !enclosed(d, x, y, z) && d.get(x, y - 1, z) == null) d.set(x, y, z, "light[level=15]");
        }
        Lights l = new Lights(d);
        for (int pass = 0; pass < 2; pass++) for (int y = Deck.LOW; y <= top; y++) for (int x = x0; x < x1; x++) for (int z = z0; z < z1; z++) {
            if (d.get(x, y, z) != null || enclosed(d, x, y, z)) continue;
            boolean low = y < Deck.F - 2, stand = solidTop(d.get(x, y - 1, z)) && d.get(x, y + 1, z) == null;
            int want = pass == 0 ? low ? 6 : 12 : low ? 0 : 11, give = low ? 9 : pass == 0 ? 15 : 14;
            if (pass == 0 && !stand || pass == 1 && (x + y + z) % 3 != 0) continue;
            if (l.at(x, y, z) >= want) continue;
            for (int[] o : new int[][]{{2, 2, 2}, {1, 2, 1}, {0, 2, 0}, {2, 1, 0}, {0, 1, 2}, {0, 1, 0}, {0, 0, 0}}) {
                int X = x + o[0], Y = y + o[1], Z = z + o[2];
                if (!Deck.inside(X, Y, Z) || d.get(X, Y, Z) != null || enclosed(d, X, Y, Z)) continue;
                if (o[0] + o[2] > 1 && (d.opaque(x + 1, Y, z) || d.opaque(x, Y, z + 1) || d.opaque(x + 1, Y, z + 1))) continue;
                d.set(X, Y, Z, "light[level=" + give + "]"); l.seed(X, Y, Z, give); l.run(); break;
            }
        }
    }
    private static boolean duct(Deck d, int x, int y, int z) { Spec s = d.get(x, Deck.DUCT + 2, z), f = d.get(x, Deck.GRATE, z); return y >= Deck.DUCT && y <= Deck.DUCT + 1 && s != null && s.def != null && s.def.id.equals("duct") && f != null && f.opaque(); }
    /** Voids above ceilings, inside ducts and in the keel need no light. */
    private static boolean enclosed(Deck d, int x, int y, int z) {
        if (duct(d, x, y, z)) return true; Plan.Zone q = Frame.zone(x, z);
        if (y < Deck.F - 1) return !(Underdeck.tunnel(x, z) || d.get(x, y - 1, z) != null && d.reserved.contains(Deck.key(x, 0, z)));
        if (q == null) { for (Plan.Door o : Frame.map.doors) if (x >= o.x0() && x < o.x1() && z >= o.z0() && z < o.z1()) return y > (o.upper() ? View.UP + 2 : Deck.F + Math.max(4, o.high() - 1)); return true; }
        return y >= Frame.ceil(q);
    }
}
