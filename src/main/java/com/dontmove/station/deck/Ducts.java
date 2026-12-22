package com.dontmove.station.deck;

import com.dontmove.core.Plan;
import com.dontmove.core.Room;

import java.util.HashSet;
import java.util.Set;

/**
 * The sealed overhead ducts: two trunks over the galleries, a fore and an aft crossing, and spurs into the rooms. Interior
 * is three wide and two high; the only openings are the grates. Every room has one, large rooms and corridors have more.
 */
final class Ducts {
    /** Centre lines, axis aligned: x0, z0, x1, z1. */
    static final int[][] RUN = {{-40, -24, 39, -24}, {-40, -24, -40, 12}, {39, -24, 39, 12}, {-52, 12, -28, 12}, {28, 12, 52, 12}, {-28, 12, -28, 50}, {36, 12, 36, 50}, {-28, 50, 36, 50},
            {7, -24, 7, -36}, {-34, -24, -34, -40}, {36, -24, 36, -38}, {39, -12, 54, -12}, {-40, -14, -54, -14}, {39, -2, 25, -2}, {-40, 2, -26, 2}, {-28, 18, -7, 18}, {10, -24, 10, -13}};
    /** Grate centres. The first thirteen are the rooms in order, the rest are extra ways in and out. */
    static final int[][] VENT = {{-7, 18}, {7, -36}, {36, -38}, {54, -12}, {25, -2}, {52, 12}, {30, 50}, {-2, 50}, {-28, 50}, {-52, 12}, {-26, 2}, {-54, -14}, {-34, -40},
            {10, -13}, {-40, -4}, {39, -15}, {-22, -24}, {20, -24}, {-28, 15}, {28, 12}};
    private Ducts() {}

    static void build(Deck d) {
        Set<Long> in = new HashSet<>();
        for (int[] r : RUN) for (int x = Math.min(r[0], r[2]) - 1; x <= Math.max(r[0], r[2]) + 1; x++) for (int z = Math.min(r[1], r[3]) - 1; z <= Math.max(r[1], r[3]) + 1; z++) in.add(Deck.key(x, 0, z));
        for (int i = 0; i < VENT.length; i++) {
            int gx = VENT[i][0], gz = VENT[i][1]; Room room = Plan.room(gx + .5, gz + .5);
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) in.add(Deck.key(gx + a, 0, gz + b));
            d.vents.add(new Deck.VentAt(i, room, gx, Deck.GRATE, gz));
        }
        for (int x = Plan.MINX; x < Plan.MINX + Plan.W; x++) for (int z = Plan.MINZ; z < Plan.MINZ + Plan.D; z++) {
            boolean inside = in.contains(Deck.key(x, 0, z)), near = inside;
            for (int i = -1; i <= 1 && !near; i++) for (int j = -1; j <= 1; j++) near |= in.contains(Deck.key(x + i, 0, z + j));
            if (!near) continue; d.ducts.add(Deck.key(x, 0, z));
            for (int y = Deck.GRATE; y <= Deck.DUCT + 2; y++) d.set(x, y, z, inside && (y == Deck.DUCT || y == Deck.DUCT + 1) ? null : "duct");
            if (inside && Math.floorMod(x * 3 + z * 5, 17) == 0) d.set(x, Deck.DUCT + 1, z, "light[level=12]");
        }
        int[][] part = {{0, -1}, {1, -1}, {1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}};
        for (Deck.VentAt v : d.vents) {
            d.set(v.x(), v.y(), v.z(), "vent_grate");
            for (int i = 0; i < 8; i++) d.set(v.x() + part[i][0], v.y(), v.z() + part[i][1], "vent_frame[part=" + i + "]");
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) {
                for (int y = v.y() - 1; y > 69; y--) d.set(v.x() + i, y, v.z() + j, (String) null);
                d.reserved.add(Deck.key(v.x() + i, 0, v.z() + j));
            }
        }
    }
}
