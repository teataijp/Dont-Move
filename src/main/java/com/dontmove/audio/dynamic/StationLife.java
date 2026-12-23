package com.dontmove.audio.dynamic;

import com.dontmove.core.Layout;
import com.dontmove.core.Plan;
import com.dontmove.core.Room;

import java.util.Random;

/**
 * The station's own rare noises. The whole timetable follows from the round and the map, so every client works out the same
 * event at the same tick and place without a packet, and nothing in it depends on what players do.
 */
public final class StationLife {
    /** rank 0..1 is dealt with the event; tense listeners leave out the high ones. district events belong inside a room. */
    public record Event(int tick, String name, double x, double y, double z, float pitch, float rank, boolean district) {}

    private static final int LATE = 40, FLOOR = 64;
    private static final double VENT_CLEAR = 8;
    private static final int ABOVE = 1, BELOW = 2, BEYOND = 4;
    private record Kind(String name, int weight, int places) {}
    /** Knocks and pipes never come from overhead, where the ventilation is. */
    private static final Kind[] KINDS = {
            new Kind("ship.groan", 3, ABOVE | BELOW | BEYOND), new Kind("ship.settle", 3, ABOVE | BEYOND), new Kind("ship.rumble", 2, BELOW), new Kind("ship.sigh", 2, ABOVE | BELOW),
            new Kind("ship.knock", 2, BELOW | BEYOND), new Kind("ship.pipe", 2, BELOW), new Kind("ship.whine", 1, BEYOND), new Kind("ship.relay", 1, BELOW)};
    private static final Room[] DISTRICTS = {Room.ATRIUM, Room.ENGINEERING, Room.CARGO, Room.WASTE, Room.REACTOR, Room.HYDROPONICS, Room.LIFE_SUPPORT};

    private final Random random;
    private final Layout map;
    private final double[][] vents;
    private Event next;
    private String last = "";

    /** vents: x and z of every grate on this map. */
    public StationLife(int round, Layout map, double[][] vents) {
        this.map = map; this.vents = vents;
        random = new Random(round * 0x9E3779B97F4A7C15L ^ map.index * 0x5DEECE66DL);
        next = deal(300);
    }

    /** The event due at this tick of the round, once; null most of the time. Whatever a late joiner missed is skipped. */
    public Event poll(int tick) {
        while (next.tick <= tick) {
            Event e = next; next = deal(e.tick + Levels.SHIP_MIN);
            if (tick - e.tick <= LATE) return e;
        }
        return null;
    }

    private Event deal(int from) {
        int tick = from + random.nextInt(Levels.SHIP_MAX - Levels.SHIP_MIN + 1);
        float pitch = 0.94f + random.nextFloat() * 0.12f, rank = random.nextFloat();
        if (random.nextInt(100) < 35) {
            Room r = DISTRICTS[random.nextInt(DISTRICTS.length)];
            String n = switch (r) { case ATRIUM -> "ship.hall_far"; case REACTOR -> "ship.reactor_far"; case HYDROPONICS, LIFE_SUPPORT -> "ship.wet_far"; default -> "ship.works_far"; };
            if (!n.equals(last)) { last = n; Plan.Zone z = map.of(r); return new Event(tick, n, z.cx, FLOOR + 4, z.cz, pitch, rank, true); }
        }
        Kind k; do k = kind(); while (k.name.equals(last));
        last = k.name;
        int place; do place = 1 << random.nextInt(3); while ((k.places & place) == 0);
        if (place == BEYOND) {
            // straight out from the middle until well clear of the plan
            double a = random.nextDouble() * Math.PI * 2, dx = Math.sin(a), dz = -Math.cos(a), d = 0;
            while (inside(map.midX + dx * d, map.midZ + dz * d)) d += 2;
            d += 4 + random.nextInt(14);
            return new Event(tick, k.name, map.midX + dx * d, FLOOR + random.nextInt(14), map.midZ + dz * d, pitch, rank, false);
        }
        Plan.Zone z = map.zones.get(random.nextInt(Room.values().length));
        double x = z.cx, y = place == ABOVE ? FLOOR + z.ceiling + 14 + random.nextInt(8) : FLOOR - 14 - random.nextInt(12), q = z.cz;
        for (int i = 0; i < 12; i++) {
            x = z.cx + random.nextInt(17) - 8; q = z.cz + random.nextInt(17) - 8;
            if (place != ABOVE || clear(x, q)) return new Event(tick, k.name, x, y, q, pitch, rank, false);
        }
        return new Event(tick, k.name, x, FLOOR - 16, q, pitch, rank, false);
    }

    private Kind kind() {
        int sum = 0; for (Kind k : KINDS) sum += k.weight;
        int n = random.nextInt(sum);
        for (Kind k : KINDS) if ((n -= k.weight) < 0) return k;
        return KINDS[0];
    }
    private boolean inside(double x, double z) { return x > map.minX && z > map.minZ && x < map.minX + map.w && z < map.minZ + map.d; }
    private boolean clear(double x, double z) { for (double[] v : vents) if (Math.hypot(v[0] - x, v[1] - z) < VENT_CLEAR) return false; return true; }

    /** Level at a listener this far away; nothing for a district noise when standing in it. */
    public static float level(double distance, boolean district) {
        if (district && distance < 14) return 0;
        return (float) Math.pow(Tension.clamp((float) (1 - (distance - Levels.SHIP_NEAR) / (Levels.SHIP_GONE - Levels.SHIP_NEAR))), 1.3);
    }
    /** Whether a listener this tense still gets the event: silence is worth more then. */
    public static boolean fits(Event e, float tension) { return e.rank <= 1 - 0.85f * Tension.clamp((tension - 0.35f) / 0.4f); }
}
