package com.dontmove.core;

/** Transformation deadlines, all in active-clock ticks. Each lock is stored on its own; the latest one decides. */
public final class MorphRules {
    public static final int TRANSITION = 30;
    private MorphRules() {}

    public static int morphAt(int nextMorph, int initialLock) { return Math.max(nextMorph, initialLock); }
    public static boolean canMorph(int now, int nextMorph, int initialLock) { return now >= morphAt(nextMorph, initialLock); }
    public static int revertAt(int minStay, int attackLock, int damageLock) { return Math.max(minStay, Math.max(attackLock, damageLock)); }
    public static boolean canRevert(int now, int minStay, int attackLock, int damageLock) { return now >= revertAt(minStay, attackLock, damageLock); }
}
