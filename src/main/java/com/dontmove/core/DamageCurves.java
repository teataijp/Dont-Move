package com.dontmove.core;

/** Impact maths for living bodies (section 04). Speeds are blocks per tick along the contact normal, distances blocks. */
public final class DamageCurves {
    private static final double[] DIST = {1, 2, 3, 5, 8, 12, 16}, HP = {16, 14, 12, 9, 6, 4, 2};

    /** Contacts slower than this are brushes: no sound, no damage, and they never end a throw. */
    public static final double BRUSH = 0.25;
    /** Contacts at least this fast resolve a throw. Floors need more, so a skid along the ground is not the impact. */
    public static final double THROW_WALL = 0.35, THROW_FLOOR = 0.45;
    /** Full-strength contact. */
    private static final double FULL = 0.80;
    /** About a five block drop. Jumps land near 0.44. */
    public static final double SAFE_FALL = 0.80;
    /** A walking player who has dropped this far goes limp in the air. Deliberately below the damaging height. */
    public static final double RAGDOLL_DROP = 4.5;
    /** Another person is softer than a wall, but a slower hit already knocks them over. */
    public static final double KNOCKDOWN = 0.40, SAFE_COLLISION = 0.50;
    public static final double EJECT = 0.62;
    /** Knock-on ragdolls stop here, whatever energy is left. */
    public static final int MAX_CHAIN = 3;

    private DamageCurves() {}

    /** Damage of a full-speed perpendicular impact after travelling this far from the hand. */
    public static double throwFull(double distance) {
        if (!(distance > DIST[0])) return HP[0];
        for (int i = 1; i < DIST.length; i++) if (distance <= DIST[i])
            return HP[i - 1] + (HP[i] - HP[i - 1]) * (distance - DIST[i - 1]) / (DIST[i] - DIST[i - 1]);
        return HP[HP.length - 1];
    }

    /** 0 for a brush, 1 for a square hit at throwing speed. */
    public static double contactScale(double normalSpeed) {
        return Math.max(0, Math.min(1, (normalSpeed - BRUSH) / (FULL - BRUSH)));
    }

    public static double thrown(double distance, double normalSpeed) { return throwFull(distance) * contactScale(normalSpeed); }

    /** Falls and any other hard contact that is not the end of a throw. */
    public static double fall(double normalSpeed) { return Math.max(0, Math.min(40, (normalSpeed - SAFE_FALL) * 21)); }

    /** Speed after free fall over this height, with the game's gravity and drag. */
    public static double landing(double height) {
        double v = 0;
        for (double y = 0; v < 3; ) {
            double next = (v + 0.08) * 0.98;
            if (y + next >= height) return v + (next - v) * Math.max(0, height - y) / next;
            y += next; v = next;
        }
        return v;
    }

    /** Body against body. Each link of a chain reaction loses 40 percent. */
    public static double collision(double normalSpeed, int chain) {
        return Math.max(0, Math.min(8, (normalSpeed - SAFE_COLLISION) * 14)) * Math.pow(0.6, Math.max(0, chain));
    }
}
