package com.dontmove.alien;

import com.dontmove.core.Struggle;
import java.util.function.IntUnaryOperator;

public final class StruggleTest {
    /** side(tick) gives this tick's key press, 0 for none. */
    static int escape(IntUnaryOperator side) {
        Struggle s = new Struggle();
        for (int t = 1; t < 500; t++) { s.edge(side.applyAsInt(t)); if (s.tick()) return t; }
        return -1;
    }
    static void eq(int got, int want, String what) { if (got != want) throw new AssertionError(what + ": " + got + " != " + want); }

    public static void main(String[] a) {
        eq(escape(t -> 0), 120, "idle");
        eq(escape(t -> t % 2 == 0 ? 1 : -1), 60, "perfect");
        eq(escape(t -> t % 5 != 0 ? 0 : t % 10 == 0 ? 1 : -1), 60, "twelve edges are enough");
        eq(escape(t -> -1), 115, "A alone only counts once");
        eq(escape(t -> t % 20 != 0 ? 0 : t % 40 == 0 ? 1 : -1), 100, "slow alternation");
        Struggle s = new Struggle();
        if (!s.edge(-1) || s.edge(1)) throw new AssertionError("two edges in one tick");
        s.tick();
        if (s.edge(-1) || !s.edge(1) || s.edge(0) || s.edge(2)) throw new AssertionError("edge rules");
    }
}
