package com.dontmove.audio.acoustic;

/**
 * Judges how loud a speaker really is from decoded 20 ms frames, after rejecting the microphone's noise floor. Keeps only a
 * few running numbers, never audio. Runs before any playback processing, so nothing a listener sets can influence it.
 */
public final class Loudness {
    public static final int SILENT = -1, QUIET = 0, NORMAL = 1, LOUD = 2, PEAK = 3;
    private static final float GATE = -52, MARGIN = 9, MAX_FLOOR = -42;
    private float floor = -62, level = -90;
    private int voiced;

    /** Returns SILENT or one of the four loudness classes for this frame. */
    public int frame(short[] pcm) {
        if (pcm == null || pcm.length == 0) { end(); return SILENT; }
        double sum = 0, sq = 0;
        for (short s : pcm) { sum += s; sq += (double) s * s; }
        double mean = sum / pcm.length, ms = Math.max(0, sq / pcm.length - mean * mean) / (32768.0 * 32768.0);
        float db = (float) (10 * Math.log10(ms + 1e-9));
        floor = Math.min(MAX_FLOOR, db < floor ? floor + (db - floor) * 0.3f : floor + 0.02f);
        if (db < Math.max(GATE, floor + MARGIN)) { voiced = 0; level = -90; return SILENT; }
        level = db > level ? db : level + (db - level) * 0.25f;
        return ++voiced < 2 ? SILENT : classify(level);
    }

    public void end() { voiced = 0; level = -90; }

    public static int classify(float db) { return db < -36 ? QUIET : db < -23 ? NORMAL : db < -13 ? LOUD : PEAK; }
}
