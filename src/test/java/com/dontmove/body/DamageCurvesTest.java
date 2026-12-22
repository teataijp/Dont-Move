package com.dontmove.body;

import com.dontmove.core.DamageCurves;

public final class DamageCurvesTest {
    static void eq(double a, double b, String s) { if (Math.abs(a - b) > 1e-6) throw new AssertionError(s + ": " + a + " != " + b); }
    static void ok(boolean b, String s) { if (!b) throw new AssertionError(s); }

    public static void main(String[] x) {
        double[][] table = {{0, 16}, {0.5, 16}, {1, 16}, {2, 14}, {3, 12}, {5, 9}, {8, 6}, {12, 4}, {16, 2}, {40, 2}};
        for (double[] r : table) eq(DamageCurves.throwFull(r[0]), r[1], "table at " + r[0]);
        eq(DamageCurves.throwFull(4), 10.5, "interpolated"); eq(DamageCurves.throwFull(10), 5, "interpolated");
        eq(DamageCurves.throwFull(Double.NaN), 16, "nan");
        double last = 99;
        for (double d = 0; d < 20; d += 0.05) { double h = DamageCurves.throwFull(d); ok(h <= last, "monotonic"); last = h; }
        last = -1;
        for (double v = 0; v < 2; v += 0.01) { double h = DamageCurves.thrown(3, v); ok(h >= last && h <= 12, "scale monotonic"); last = h; }
        eq(DamageCurves.thrown(1, 0.2), 0, "brush"); eq(DamageCurves.thrown(1, 1), 16, "square hit");

        eq(DamageCurves.fall(DamageCurves.landing(1.25)), 0, "jump"); eq(DamageCurves.fall(DamageCurves.landing(3)), 0, "three blocks");
        eq(DamageCurves.fall(DamageCurves.landing(DamageCurves.RAGDOLL_DROP)), 0, "ragdoll threshold is below the damage threshold");
        ok(DamageCurves.fall(DamageCurves.landing(6)) > 0, "six blocks hurt");
        ok(DamageCurves.fall(DamageCurves.landing(12)) > 5 && DamageCurves.fall(DamageCurves.landing(12)) < 12, "twelve blocks hurt badly");
        ok(DamageCurves.fall(DamageCurves.landing(30)) >= 18, "thirty blocks are nearly always fatal");
        ok(DamageCurves.collision(1, 0) > DamageCurves.collision(1, 1) && DamageCurves.collision(9, 0) <= 8, "chain decays and is capped");
        eq(DamageCurves.collision(0.4, 0), 0, "a shove is harmless");
    }

}
