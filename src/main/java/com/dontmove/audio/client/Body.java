package com.dontmove.audio.client;

import com.dontmove.audio.dynamic.Levels;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** What only the player hears of their own body: being out of breath after a long run, and ringing ears. Nothing here reacts to danger. */
final class Body {
    private static final RandomSource RANDOM = RandomSource.create();
    private static int breath, ringing;
    private static boolean spent;

    private Body() {}

    static void tick(boolean human, float stamina) {
        if (ringing > 0) ringing--;
        if (!human) { spent = false; return; }
        spent = stamina < (spent ? 0.5f : 0.3f);
        if (--breath <= 0 && spent) breathe("self.breath_tired", Levels.BREATH_TIRED * (1.2f - stamina), 24 + Math.round(stamina * 30));
    }

    private static void breathe(String name, float volume, int pause) { breath = pause; Cues.inner(name, SoundSource.PLAYERS, volume, 0.95f + RANDOM.nextFloat() * 0.1f); }

    /** Our own breath replaces the public one that the server also sends to the person who breathes. */
    static boolean covers() { return spent && Cues.exists("self.breath_tired"); }

    static void ring(float strength) {
        if (ringing > 0) return;
        ringing = 240;
        Cues.inner("self.tinnitus", SoundSource.PLAYERS, Levels.TINNITUS * strength, 0.97f + RANDOM.nextFloat() * 0.06f);
    }

    static void reset() { breath = ringing = 0; spent = false; }
}
