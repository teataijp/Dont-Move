package com.dontmove.audio.acoustic;

/**
 * Per-packet mix settings carried inside the voice packet itself, in the 23 mantissa bits of its "distance" float. The value
 * always lies in [2^20, 2^21), so the voice mod's own distance curve is flat and only ours applies, the settings can never
 * arrive out of step with the audio, and the epoch lets the client drop packets from before a death.
 */
public record Mix(float gain, float cutoff, float wet, float decay, int epoch) {
    private static final int EXPONENT = (127 + 20) << 23;

    public float encode() {
        int g = q(Math.sqrt(gain), 255), c = q(Math.log(cutoff / 300) / Math.log(60), 31), w = q(Math.sqrt(wet / 0.5), 7), d = q((decay - 0.3) / 3.15, 7);
        return Float.intBitsToFloat(EXPONENT | g << 15 | c << 10 | w << 7 | d << 4 | epoch & 15);
    }

    /** Null when the distance is an ordinary one, i.e. the packet did not come from our router. */
    public static Mix decode(float distance) {
        int b = Float.floatToRawIntBits(distance);
        if ((b & 0xFF800000) != EXPONENT) return null;
        float g = (b >> 15 & 255) / 255f;
        int w = b >> 7 & 7;   // square law: the steps are finest where little echo is wanted
        return new Mix(g * g, (float) (300 * Math.pow(60, (b >> 10 & 31) / 31.0)), w * w / 98f, 0.3f + (b >> 4 & 7) * 0.45f, b & 15);
    }

    /** Serial-number comparison: true when packet epoch e is not older than the newest known one. */
    public static boolean fresh(int e, int newest) { return ((e - newest) & 15) < 8; }

    private static int q(double v, int max) { return (int) Math.round(Math.max(0, Math.min(1, v)) * max); }
}
