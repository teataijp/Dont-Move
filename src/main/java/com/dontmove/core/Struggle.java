package com.dontmove.core;

/** A captive's escape meter: one progress per tick, five per alternating A/D edge (60 bonus at most), 120 to escape, never before tick 60. */
public final class Struggle {
    public static final int NEEDED = 120, MIN_TICKS = 60, EDGE = 5, MAX_BONUS = 60;
    private int elapsed, bonus, last;
    private boolean edgeThisTick;

    /** side is -1 (A) or +1 (D). Returns true when the edge counted. Repeating the same side, or a second edge in one tick, does not. */
    public boolean edge(int side) {
        if (side != -1 && side != 1 || side == last || edgeThisTick) return false;
        last = side;
        edgeThisTick = true;
        if (bonus < MAX_BONUS) bonus += EDGE;
        return true;
    }

    /** One server tick. Returns true once the captive is free. */
    public boolean tick() {
        elapsed++;
        edgeThisTick = false;
        return free();
    }

    public boolean free() { return elapsed >= MIN_TICKS && progress() >= NEEDED; }
    public int progress() { return elapsed + bonus; }
    public int elapsed() { return elapsed; }
    public int last() { return last; }
}
