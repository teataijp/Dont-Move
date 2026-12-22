package com.dontmove.audio.acoustic;

import java.util.Arrays;

/**
 * Processing for one incoming voice, 48 kHz mono, in place: smoothed gain, a wall filter and a small room. No compressor and
 * no pitch or timbre change; the only nonlinearity is a soft knee just below full scale. Used by one audio thread at a time.
 */
public final class VoiceDsp {
    private static final float FS = 48000;
    private static final int[] LEN = {1423, 1811, 2239, 2777};
    private final float[][] line = new float[4][];
    private final int[] pos = new int[4];
    private final float[] damp = new float[4];
    private float gain, cut = 18000, wet, lp1, lp2;
    private boolean started;

    public VoiceDsp() { for (int i = 0; i < 4; i++) line[i] = new float[LEN[i]]; }

    public void reset() {
        for (float[] l : line) Arrays.fill(l, 0);
        Arrays.fill(damp, 0);
        gain = wet = lp1 = lp2 = 0; started = false;
    }

    public void process(short[] a, float gainTo, float cutTo, float wetTo, float decay) {
        int n = a.length;
        if (n == 0) return;
        if (!started) { cut = cutTo; wet = wetTo; started = true; }   // gain still fades in from silence
        float g = gain, dg = (gainTo - gain) / n, w = wet, dw = (wetTo - wet) / n;
        cut += (cutTo - cut) * 0.35f;
        float k = cut > 17000 ? 1 : 1 - (float) Math.exp(-2 * Math.PI * cut / FS);
        float f0 = fb(0, decay), f1 = fb(1, decay), f2 = fb(2, decay), f3 = fb(3, decay);
        for (int i = 0; i < n; i++) {
            g += dg; w += dw;
            float x = a[i] / 32768f * g;
            lp1 += (x - lp1) * k; lp2 += (lp1 - lp2) * k;
            float in = lp2 * 0.5f;
            float a0 = line[0][pos[0]], a1 = line[1][pos[1]], a2 = line[2][pos[2]], a3 = line[3][pos[3]];
            damp[0] += (a0 - damp[0]) * 0.42f; damp[1] += (a1 - damp[1]) * 0.42f; damp[2] += (a2 - damp[2]) * 0.42f; damp[3] += (a3 - damp[3]) * 0.42f;
            float h = (damp[0] + damp[1] + damp[2] + damp[3]) * 0.5f;
            put(0, in + (damp[0] - h) * f0); put(1, in + (damp[1] - h) * f1); put(2, in + (damp[2] - h) * f2); put(3, in + (damp[3] - h) * f3);
            a[i] = clip(lp2 + (a0 - a1 + a2 - a3) * w);
        }
        gain = gainTo; wet = wetTo;
    }

    private void put(int i, float v) { line[i][pos[i]] = Math.abs(v) < 1e-9f ? 0 : v; if (++pos[i] == LEN[i]) pos[i] = 0; }
    private static float fb(int i, float decay) { return (float) Math.pow(10, -3 * LEN[i] / (FS * decay)); }

    private static short clip(float v) {
        float m = Math.abs(v);
        if (m > 0.85f) v = Math.signum(v) * (0.85f + 0.14f * (float) Math.tanh((m - 0.85f) / 0.14f));
        return (short) (v * 32767);
    }
}
