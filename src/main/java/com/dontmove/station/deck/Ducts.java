package com.dontmove.station.deck;

import com.dontmove.core.Layout;
import com.dontmove.core.Room;

import java.util.HashSet;
import java.util.Set;

/**
 * The sealed overhead ducts: one network with a grate in every room, passage and bridge of Asterion Nova. Interior is
 * three wide and two high; the only openings are the grates.
 */
final class Ducts {
    /** Centre lines, axis aligned: x0, z0, x1, z1. */
    private static final int[][] RUN = {{-12, -51, 20, -51}, {20, -51, 20, -12}, {-12, -51, -12, -24}, {-12, -34, -38, -34}, {-38, -34, -38, 21}, {-38, 21, -14, 21}, {-38, -6, -28, -6}, {-38, -12, -56, -12}, {-14, 5, -14, 28}, {-14, 28, 18, 28}, {0, -12, 52, -12}, {20, -43, 52, -43}, {52, -43, 52, 6}, {52, -24, 61, -24}, {38, -12, 38, 38}, {18, -12, 18, 28}, {18, 28, 38, 28}, {2, 28, 2, 46}, {2, 46, 26, 46}};
    /** Grate centres. The first thirteen are the rooms in order, the rest are extra ways in and out. */
    static final int[][] VENT = {{-12, -25}, {-12, -44}, {20, -46}, {52, 5}, {20, -26}, {52, -38}, {26, 46}, {18, 8}, {2, 42}, {13, 28}, {-34, -34}, {-38, -20}, {-38, 12}, {-28, -6}, {0, -12}, {-14, 5}, {-56, -12}, {-38, 21}, {28, -12}, {38, 18}, {38, 38}, {61, -24}, {52, -8}, {-14, 28}, {8, -51}, {38, -43}, {17, 46}, {25, 28}, {-26, 21}};
    private Ducts() {}

    static void build(Deck d) {
        Layout m = d.layout;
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
