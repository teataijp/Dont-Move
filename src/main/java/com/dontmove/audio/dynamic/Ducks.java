package com.dontmove.audio.dynamic;

import static com.dontmove.audio.dynamic.Levels.*;

/** What announcements, talk, blasts and wounds take from the quieter buses. */
public final class Ducks {
    private float pa, speech, blast, hurt;

    public void reset() { pa = speech = blast = hurt = 0; }
    /** strength 0..1, at once; it recovers over about two seconds. */
    public void blast(float strength) { blast = Math.max(blast, Tension.clamp(strength)); }

    public void tick(boolean announcing, float voice, float health) {
        pa = follow(pa, announcing ? 1 : 0, 0.15f, 0.04f);
        speech = follow(speech, Tension.clamp((voice - SPEECH_FROM) / (SPEECH_FULL - SPEECH_FROM)), 0.3f, 0.05f);
        blast = follow(blast, 0, 1, 0.07f);
        hurt = follow(hurt, Tension.clamp((0.3f - health) / 0.25f), 0.1f, 0.03f);
    }

    private static float follow(float v, float to, float up, float down) { v += (to - v) * (to > v ? up : down); return v < 0.001f ? 0 : v; }

    public float all() { return 1 - HURT_ALL * hurt; }
    public float beds() { return all() * (1 - PA_BEDS * pa) * (1 - SPEECH_BEDS * speech) * (1 - BLAST_BEDS * blast); }
    public float score() { return all() * (1 - PA_SCORE * pa) * (1 - SPEECH_SCORE * speech) * (1 - BLAST_SCORE * blast); }
    public boolean announcing() { return pa > 0.05f; }
}
