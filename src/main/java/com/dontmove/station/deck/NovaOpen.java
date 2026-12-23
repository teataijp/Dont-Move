package com.dontmove.station.deck;

import java.util.ArrayList;
import java.util.List;

/**
 * Open plan of Asterion Nova. Floors stay clear: a room has its landmark, its jobs, and small groups of furniture against the walls,
 * with bare wall between them. Nothing here ever stands free in the room.
 */
final class NovaOpen {
    private static final int F = View.F;
    private NovaOpen() {}

    /** Direction away from the hull for a cell on the rim of its zone, or null inside the room. */
    private static String away(int x, int z) { for (String f : Defs.DIRS) if (Frame.zone(x - View.dx(f), z - View.dz(f)) == null) return f; return null; }
    /**
     * One group of furniture, items as in PrimeWaysKit. The first item takes the wall cell nearest to x, z, the next ones the cells
     * beside it, so a group follows any wall, straight or curved. Doors, jobs and grates keep their floor.
     */
    static void group(View v, int x, int z, String items) {
        List<int[]> l = new ArrayList<>(); com.dontmove.core.Plan.Zone q = null; double best = 9;
        for (int a = x - 5; a <= x + 5; a++) for (int b = z - 5; b <= z + 5; b++) { var o = Frame.zone(a, b); double e = Math.hypot(a - x, b - z); if (o != null && o.room == v.room && e < best) { best = e; q = o; } }
        if (q == null) { v.bad("group " + items, x, F, z, "outside"); return; }
        for (int a = x - 7; a <= x + 7; a++) for (int b = z - 7; b <= z + 7; b++) {
            if (Frame.zone(a, b) != q || away(a, b) == null || v.d.reserved.contains(Deck.key(a, 0, b))) continue; boolean free = true;
            for (int y = 0; y < 3; y++) free &= v.free(a, F + y, b); if (free) l.add(new int[]{a, b});
        }
        l.sort((a, b) -> Double.compare(Math.hypot(a[0] - x, a[1] - z), Math.hypot(b[0] - x, b[1] - z)));
        if (l.size() < items.length()) { v.bad("group " + items, x, F, z, "no wall"); return; }
        for (int i = 0; i < items.length(); i++) PrimeWaysKit.item(v, l.get(i)[0], F, l.get(i)[1], away(l.get(i)[0], l.get(i)[1]), items.charAt(i), v.k);
    }
}
