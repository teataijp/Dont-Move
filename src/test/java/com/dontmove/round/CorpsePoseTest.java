package com.dontmove.round;

public final class CorpsePoseTest {
    public static void main(String[] a) {
        if (CorpsePose.values().length < 10) throw new AssertionError("at least ten arrangements");
        int prone = 0, supine = 0, side = 0;
        for (CorpsePose p : CorpsePose.values()) for (boolean slim : new boolean[]{false, true}) {
            float[] e = p.extremes(slim);
            float lift = p.lift(slim), height = e[1] - e[0], torso = lift - (float) (Math.abs(Math.cos(p.roll)) * 2 + Math.abs(Math.sin(p.roll)) * 4) / 16;
            if (Math.abs(e[0] + lift) > 1e-4) throw new AssertionError(p + " does not rest on the ground");
            // The head is 8 pixels deep, a lying torso 4 to 8: anything standing taller or floating is not a lying body.
            if (height > 1.1f) throw new AssertionError(p + " is " + height + " blocks tall");
            if (torso > 0.32f) throw new AssertionError(p + " torso floats " + torso + " blocks above the ground");
            if (!slim) { double c = Math.cos(p.roll); if (c > 0.7) supine++; else if (c < -0.7) prone++; else side++; }
        }
        if (prone < 3 || supine < 3 || side < 3) throw new AssertionError("needs prone, supine and side positions");
    }
}
