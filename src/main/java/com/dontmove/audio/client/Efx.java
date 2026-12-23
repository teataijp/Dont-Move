package com.dontmove.audio.client;

import com.dontmove.DontMove;
import com.dontmove.audio.dynamic.Space;
import org.lwjgl.openal.*;

import static org.lwjgl.openal.EXTEfx.*;

/**
 * Room reverb and wall muffling for ordinary sound effects through OpenAL EFX. Every method runs on the game's sound thread,
 * whose context is current there. If the driver lacks EFX or anything goes wrong the whole feature switches itself off and
 * sounds simply play dry. Never leaves an OpenAL error behind for the game to trip over.
 */
final class Efx {
    private static volatile long context;
    private static volatile boolean broken;
    private static int slot, effect, filter;
    private static Space loaded;

    private Efx() {}

    private static boolean ready() {
        long c = ALC10.alcGetCurrentContext();
        if (c == 0) return false;
        if (c == context) return !broken;
        context = c; broken = true; loaded = null;   // first use, or the sound device was reopened: old handles died with their context
        try {
            if (!ALC10.alcIsExtensionPresent(ALC10.alcGetContextsDevice(c), "ALC_EXT_EFX")) return false;
            AL10.alGetError();
            slot = alGenAuxiliaryEffectSlots(); effect = alGenEffects(); filter = alGenFilters();
            alEffecti(effect, AL_EFFECT_TYPE, AL_EFFECT_REVERB);
            alFilteri(filter, AL_FILTER_TYPE, AL_FILTER_LOWPASS);
            broken = AL10.alGetError() != AL10.AL_NO_ERROR;
        } catch (RuntimeException | LinkageError e) { fail(e); }
        return !broken;
    }

    private static void fail(Throwable e) { broken = true; DontMove.LOG.info("Room acoustics for sound effects are unavailable: {}", e.toString()); }

    static String state() { return context == 0 ? "unused" : broken ? "off" : "on"; }

    /** gain and treble shape the direct sound, send is how much reaches the room reverb. */
    static void apply(int source, float gain, float treble, float send, Space space) {
        if (!ready()) return;
        try {
            AL10.alGetError();
            if (space != loaded) {
                loaded = space;
                alEffectf(effect, AL_REVERB_DENSITY, space.density());
                alEffectf(effect, AL_REVERB_DIFFUSION, space.diffusion());
                alEffectf(effect, AL_REVERB_GAIN, 0.3f);
                alEffectf(effect, AL_REVERB_GAINHF, space.bright());
                alEffectf(effect, AL_REVERB_DECAY_TIME, Math.max(0.2f, space.decay()));
                alEffectf(effect, AL_REVERB_DECAY_HFRATIO, space.hf());
                alEffectf(effect, AL_REVERB_REFLECTIONS_GAIN, space.early());
                alEffectf(effect, AL_REVERB_REFLECTIONS_DELAY, space.earlyDelay());
                alEffectf(effect, AL_REVERB_LATE_REVERB_GAIN, space.late());
                alEffectf(effect, AL_REVERB_LATE_REVERB_DELAY, space.lateDelay());
                alAuxiliaryEffectSloti(slot, AL_EFFECTSLOT_EFFECT, effect);
            }
            alFilterf(filter, AL_LOWPASS_GAIN, gain);
            alFilterf(filter, AL_LOWPASS_GAINHF, treble);
            AL10.alSourcei(source, AL_DIRECT_FILTER, filter);
            alFilterf(filter, AL_LOWPASS_GAIN, send);
            alFilterf(filter, AL_LOWPASS_GAINHF, Math.min(1, treble + 0.2f));
            AL11.alSource3i(source, AL_AUXILIARY_SEND_FILTER, slot, 0, filter);
            if (AL10.alGetError() != AL10.AL_NO_ERROR) fail(new IllegalStateException("OpenAL rejected the filter"));
        } catch (RuntimeException | LinkageError e) { fail(e); }
    }
}
