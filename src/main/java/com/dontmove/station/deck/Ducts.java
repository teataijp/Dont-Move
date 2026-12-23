package com.dontmove.station.deck;

import com.dontmove.core.Layout;
import com.dontmove.core.Room;

import java.util.HashSet;
import java.util.Set;

/**
 * The sealed overhead ducts: two trunks over the galleries, a fore and an aft crossing, and spurs into the rooms. Interior
 * is three wide and two high; the only openings are the grates. Every room has one, large rooms and corridors have more.
 */
final class Ducts {
    /** Centre lines, axis aligned: x0, z0, x1, z1. */
    private static final int[][] SHIP_RUN = {{-40, -24, 39, -24}, {-40, -24, -40, 12}, {39, -24, 39, 12}, {-52, 12, -28, 12}, {28, 12, 52, 12}, {-28, 12, -28, 50}, {36, 12, 36, 50}, {-28, 50, 36, 50},
            {7, -24, 7, -36}, {-34, -24, -34, -40}, {36, -24, 36, -38}, {39, -12, 54, -12}, {-40, -14, -54, -14}, {39, -2, 25, -2}, {-40, 2, -26, 2}, {-28, 18, -7, 18}, {10, -24, 10, -13}};
    /** Grate centres. The first thirteen are the rooms in order, the rest are extra ways in and out. */
    static final int[][] SHIP_VENT = {{-7, 18}, {7, -36}, {36, -38}, {54, -12}, {25, -2}, {52, 12}, {30, 50}, {-2, 50}, {-28, 50}, {-52, 12}, {-26, 2}, {-54, -14}, {-34, -40},
            {10, -13}, {-40, -4}, {39, -15}, {-22, -24}, {20, -24}, {-28, 15}, {28, 12}};
    /** Asterion Prime: two long trunks, crossings over the bridges and boulevards, spurs into the outer pavilions. */
    private static final int[][] PRIME_RUN = {{-47, -59, -47, 101}, {49, -59, 49, 97}, {-60, -59, 60, -59}, {-47, -25, 49, -25}, {-47, 59, 49, 59}, {-47, 101, -13, 101}, {13, 97, 49, 97}, {-47, 2, -21, 2}, {21, 2, 49, 2}, {-47, 40, -20, 40}, {20, 40, 49, 40},
            {-88, 11, -47, 11}, {49, 11, 88, 11}, {-70, -50, -70, 2}, {-70, -50, -47, -50}, {71, -50, 71, 2}, {49, -50, 71, -50}, {-70, 38, -70, 59}, {-70, 59, -47, 59}, {69, 32, 69, 90}, {49, 90, 69, 90}};
    static final int[][] PRIME_VENT = {{-21, 2}, {-12, -59}, {58, -59}, {49, 95}, {49, -12}, {86, 11}, {-13, 101}, {49, 48}, {-47, 94}, {-47, 46}, {-47, -12}, {-86, 11}, {-58, -59},
            {21, 2}, {-20, 40}, {20, 40}, {12, -59}, {0, -25}, {0, 59}, {-47, 17}, {49, 17}, {-70, -5}, {71, -5}, {-68, 59}, {69, 36}, {66, 90}, {13, 97}, {-65, -50}, {66, -50}, {-70, 42}};
    /** Asterion Nova: one network with a grate in every room, passage and bridge. */
    private static final int[][] NOVA_RUN = {{-12, -51, 20, -51}, {20, -51, 20, -12}, {-12, -51, -12, -24}, {-12, -34, -38, -34}, {-38, -34, -38, 21}, {-38, 21, -14, 21}, {-38, -6, -28, -6}, {-38, -12, -56, -12}, {-14, 5, -14, 28}, {-14, 28, 18, 28}, {0, -12, 52, -12}, {20, -43, 52, -43}, {52, -43, 52, 6}, {52, -24, 61, -24}, {38, -12, 38, 38}, {18, -12, 18, 28}, {18, 28, 38, 28}, {2, 28, 2, 46}, {2, 46, 26, 46}};
    static final int[][] NOVA_VENT = {{-12, -25}, {-12, -44}, {20, -46}, {52, 5}, {20, -26}, {52, -38}, {26, 46}, {18, 8}, {2, 42}, {13, 28}, {-34, -34}, {-38, -20}, {-38, 12}, {-28, -6}, {0, -12}, {-14, 5}, {-56, -12}, {-38, 21}, {28, -12}, {38, 18}, {38, 38}, {61, -24}, {52, -8}, {-14, 28}, {8, -51}, {38, -43}, {17, 46}, {25, 28}, {-26, 21}};
    private Ducts() {}

    static void build(Deck d) {
        boolean prime = d.layout == Layout.PRIME; int[][] RUN = d.layout == Layout.NOVA ? NOVA_RUN : prime ? PRIME_RUN : SHIP_RUN, VENT = d.layout == Layout.NOVA ? NOVA_VENT : prime ? PRIME_VENT : SHIP_VENT; Layout m = d.layout;
        Set<Long> in = new HashSet<>();
        for (int[] r : RUN) for (int x = Math.min(r[0], r[2]) - 1; x <= Math.max(r[0], r[2]) + 1; x++) for (int z = Math.min(r[1], r[3]) - 1; z <= Math.max(r[1], r[3]) + 1; z++) in.add(Deck.key(x, 0, z));
        for (int i = 0; i < VENT.length; i++) {
            int gx = VENT[i][0], gz = VENT[i][1]; Room room = m.room(gx + .5, gz + .5);
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) in.add(Deck.key(gx + a, 0, gz + b));
            d.vents.add(new Deck.VentAt(i, room, gx, Deck.GRATE, gz));
        }
        for (int x = m.minX; x < m.minX + m.w; x++) for (int z = m.minZ; z < m.minZ + m.d; z++) {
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
