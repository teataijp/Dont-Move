package com.dontmove.audio.client;

import com.dontmove.audio.dynamic.Levels;
import com.dontmove.audio.dynamic.Stems;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/** The player's own heart and breath. Nobody else hears any of it, and at rest there is nothing to hear. */
final class Body {
    private static final RandomSource RANDOM = RandomSource.create();
    private static float fear, beat, bpm = 60;
    private static int breath, ringing;
    private static boolean spent;

    private Body() {}

    static void tick(boolean human, float tension, float health, float stamina) {
        if (ringing > 0) ringing--;
        if (!human) { beat = 0; fear = 0; return; }
        fear += (tension - fear) * (tension > fear ? 0.06f : 0.02f);   // a heart needs a moment
        bpm = Stems.bpm(fear, health);
        if ((beat += bpm / 1200) >= 1) {
            beat -= 1;
            Cues.inner("self.heart", SoundSource.PLAYERS, Stems.heart(fear, health), 0.97f + RANDOM.nextFloat() * 0.06f);
        }
        spent = stamina < (spent ? 0.5f : 0.3f);
        if (--breath > 0) return;
        if (spent) breathe("self.breath_tired", Levels.BREATH_TIRED * (1.2f - stamina), 24 + Math.round(stamina * 30));
        else if (health < Levels.HURT_BREATH_BELOW && health > 0) breathe("self.breath_hurt", Levels.BREATH_HURT * (1 - health), 55 + RANDOM.nextInt(25));
        else if (fear > Levels.FEAR_BREATH_FROM) breathe("self.breath_fear", Levels.BREATH_FEAR * (0.4f + 0.6f * fear), Math.round(75 - 35 * fear) + RANDOM.nextInt(10));
        else breath = 6;
    }

    private static void breathe(String name, float volume, int pause) { breath = pause; Cues.inner(name, SoundSource.PLAYERS, volume, 0.95f + RANDOM.nextFloat() * 0.1f); }

    /** Our own breath replaces the public one that the server also sends to the person who breathes. */
    static boolean covers() { return spent && Cues.exists("self.breath_tired"); }

    static void ring(float strength) {
        if (ringing > 0) return;
        ringing = 240;
        Cues.inner("self.tinnitus", SoundSource.PLAYERS, Levels.TINNITUS * strength, 0.97f + RANDOM.nextFloat() * 0.06f);
    }

    static int bpm() { return Math.round(bpm); }
    static void reset() { fear = beat = 0; bpm = 60; breath = ringing = 0; spent = false; }
}
