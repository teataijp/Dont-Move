package com.dontmove.station.deck;

import com.dontmove.core.Room;

import java.util.HashSet;
import java.util.Set;

/** The sealed overhead duct ring with radial spurs. Interior is three wide and two high; the only openings are the 13 grates. */
final class WheelDucts {
    /** Grate centre per room in its canonical wedge (see View). */
    static final int[][] VENT = {{0, 25}, {3, -43}, {14, -35}, {27, -38}, {6, -48}, {23, -42}, {28, -39}, {7, -47}, {17, -41}, {21, -43}, {-5, -48}, {27, -40}, {24, -40}};
    static final double IN = 46.2, OUT = 49.4;
    private WheelDucts() {}

    static void build(Deck d) {
        Set<Long> in = new HashSet<>();
        for (int x = -50; x <= 50; x++) for (int z = -50; z <= 50; z++) { double r = Math.hypot(x, z); if (r >= IN && r < OUT) in.add(Deck.key(x, 0, z)); }
        for (Room room : Room.values()) {
            int[] c = VENT[room.ordinal()]; WheelView f = new WheelView(d, room, "", "");
            int gx = f.wx(c[0], c[1]), gz = f.wz(c[0], c[1]); double a = Math.atan2(gx, -gz);
            for (int i = -1; i <= 1; i++) for (int j = -1; j <= 1; j++) in.add(Deck.key(gx + i, 0, gz + j));
            double ex = Math.sin(a) * 47.8, ez = -Math.cos(a) * 47.8, len = Math.hypot(ex - gx, ez - gz);
            if (len > 1) for (int x = -50; x <= 50; x++) for (int z = -50; z <= 50; z++) {
                double t = Math.max(0, Math.min(1, ((x - gx) * (ex - gx) + (z - gz) * (ez - gz)) / (len * len)));
                if (Math.hypot(x - gx - t * (ex - gx), z - gz - t * (ez - gz)) < 1.45) in.add(Deck.key(x, 0, z));
            }
            d.vents.add(new Deck.VentAt(room.ordinal(), room, gx, Deck.GRATE, gz));
        }
        for (int x = -53; x <= 53; x++) for (int z = -53; z <= 53; z++) {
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
                for (int y = v.y() - 1; y > 70; y--) d.set(v.x() + i, y, v.z() + j, (String) null);
                d.reserved.add(Deck.key(v.x() + i, 0, v.z() + j));
            }
        }
    }
}
