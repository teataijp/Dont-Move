package com.dontmove.lobby.sim;

/** Moving pop-up targets. Lane coordinates: x across, y up from the floor, z distance down range. Everything follows from (tick, up-tick). */
public final class RangeSim {
    public static final int N = 5, UP = 64;
    public static final double RADIUS = .42;
    public static final double[] DIST = {8, 11, 14, 17, 20}, HEIGHT = {1.3, 2.4, 1.5, 3.0, 2.0}, AMP = {1.3, 1.5, 1.6, 1.5, 1.6}, RATE = {.05, .038, .06, .045, .07};
    public int tick;
    /** Tick each target last popped up, or its next pop time while down. */
    public final int[] pop = new int[N];
    public final boolean[] up = new boolean[N];
    private final java.util.Random random;

    public RangeSim(long seed) { random = new java.util.Random(seed); for (int i = 0; i < N; i++) pop[i] = 10 + i * 22; }

    public static double x(int i, double tick) { return Math.sin(tick * RATE[i] + i * 1.7) * AMP[i]; }

    /** Returns true when a target flipped. */
    public boolean step() {
        tick++;
        boolean changed = false;
        for (int i = 0; i < N; i++) {
            if (!up[i] && tick >= pop[i]) { up[i] = true; pop[i] = tick; changed = true; }
            else if (up[i] && tick - pop[i] >= UP) { drop(i); changed = true; }
        }
        return changed;
    }

    private void drop(int i) { up[i] = false; pop[i] = tick + 18 + random.nextInt(40); }

    /**
     * Fires a ray (origin and unit direction in lane coordinates, z positive down range) at the world as it was lag ticks ago.
     * Returns the reaction time in ticks of the nearest target hit within maxDist, which drops, or -1.
     */
    public int fire(double ox, double oy, double oz, double dx, double dy, double dz, double maxDist, int lag) {
        if (!(dz > 1e-3) || !Double.isFinite(ox + oy + oz + dx + dy)) return -1;
        int seen = tick - Math.max(0, Math.min(6, lag));
        for (int i = 0; i < N; i++) { // DIST ascends, so the first hit is the nearest
            double t = (DIST[i] - oz) / dz;
            if (!up[i] || pop[i] > seen || t <= 0 || t > maxDist) continue;
            if (Math.hypot(ox + dx * t - x(i, seen), oy + dy * t - HEIGHT[i]) > RADIUS) continue;
            int reaction = seen - pop[i];
            drop(i);
            return reaction;
        }
        return -1;
    }

    /** One player's running session on a single practice gun. */
    public static final class Score {
        public int shots, hits, reaction;
        public int accuracy() { return shots == 0 ? 0 : Math.round(100f * hits / shots); }
        public int millis() { return hits == 0 ? 0 : reaction * 50 / hits; }
        /** Board order: hits, then accuracy, then speed. */
        public int rating() { return hits * 100000 + accuracy() * 100 + Math.max(0, 99 - millis() / 40); }
    }
}
