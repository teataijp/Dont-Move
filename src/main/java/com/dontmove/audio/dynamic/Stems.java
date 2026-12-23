package com.dontmove.audio.dynamic;

import static com.dontmove.audio.dynamic.Levels.*;

/** Levels of the fear layers and of everything that wanders slowly. */
public final class Stems {
    private Stems() {}

    /** Fills out with hollow, unease, dread and hunt for this tension. Equal-power entries, total power limited. */
    public static void levels(float tension, double seconds, float[] out) {
        float rest = HOLLOW_REST * (1 + HOLLOW_DRIFT * drift(3, seconds) * (1 - enter(tension, UNEASE_AT)));
        out[0] = rest + (1 - rest) * enter(tension, 0.08f);
        out[1] = enter(tension, UNEASE_AT); out[2] = enter(tension, DREAD_AT); out[3] = enter(tension, HUNT_AT);
        float power = 0; for (int i = 0; i < 4; i++) power += out[i] * out[i];
        float k = power > SCORE_POWER ? (float) Math.sqrt(SCORE_POWER / power) : 1;
        out[0] *= k * HOLLOW; out[1] *= k * UNEASE; out[2] *= k * DREAD; out[3] *= k * HUNT;
    }

    private static float enter(float t, float at) { return (float) Math.sin(Math.PI / 2 * Tension.clamp((t - at) / LAYER_WIDTH)); }

    /** Aimless motion between -1 and 1 over some minutes, different for every seed. */
    public static float drift(int seed, double seconds) { return (float) (0.6 * Math.sin(seconds / (23 + seed % 5 * 3.1) + seed * 1.7) + 0.4 * Math.sin(seconds / (61 + seed % 7 * 4.3) + seed * 2.9)); }

    /** 0 while the beds are free to breathe, 1 while the station holds its breath. */
    public static float hush(float tension) { return Tension.clamp((tension - BED_HOLD_FROM) / (BED_HOLD_FULL - BED_HOLD_FROM)); }

    public static float bpm(float tension, float health) { return 60 + 90 * Math.max((float) Math.pow(Tension.clamp(tension), 1.3), 0.75f * Tension.clamp((HEART_HEALTH - health) / HEART_HEALTH)); }
    public static float heart(float tension, float health) {
        float v = Math.max(Tension.clamp((tension - HEART_FROM) / (1 - HEART_FROM)), 0.8f * Tension.clamp((HEART_HEALTH - health) / HEART_HEALTH));
        return HEART * (float) Math.pow(v, 0.8);
    }

    /** How many room beds may play beside this many score streams. */
    public static int beds(int streams, int score) { return Math.max(1, streams - score); }
    /** Streams we allow ourselves on a device with this many streaming channels: one always stays free for others. */
    public static int budget(int channels) { return Math.max(2, Math.min(7, channels - 1)); }
}
