package com.dontmove.round;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.DoubleSupplier;
import java.util.function.ToIntFunction;

/** Alien counts and the weighted private draw. Pure. */
public final class RoleDraw {
    private RoleDraw() {}

    /** One per full six, at least one from two players up, always leaving a citizen. setting 0 = automatic. A solo trial has none. */
    public static int alienCount(int players, int setting) {
        if (players < 2) return 0;
        return Math.min(setting > 0 ? setting : Math.max(1, players / 6), players - 1);
    }

    public static double weight(int citizenStreak) { return Math.min(2.5, 1 + 0.25 * Math.max(0, citizenStreak)); }

    /** Weighted sampling without replacement. rng supplies uniform values in [0,1). */
    public static <T> Set<T> draw(List<T> roster, ToIntFunction<T> streak, int count, DoubleSupplier rng) {
        List<T> pool = new ArrayList<>(roster);
        Set<T> out = new LinkedHashSet<>();
        while (out.size() < count && !pool.isEmpty()) {
            double total = 0;
            for (T t : pool) total += weight(streak.applyAsInt(t));
            double r = rng.getAsDouble() * total;
            int pick = pool.size() - 1;
            for (int i = 0; i < pool.size(); i++) { r -= weight(streak.applyAsInt(pool.get(i))); if (r < 0) { pick = i; break; } }
            out.add(pool.remove(pick));
        }
        return out;
    }
}
