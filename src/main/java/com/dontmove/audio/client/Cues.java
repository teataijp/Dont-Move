package com.dontmove.audio.client;

import com.dontmove.DontMove;
import com.dontmove.api.Sfx;
import com.dontmove.audio.dynamic.Stems;
import com.dontmove.client.render.VisualConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** One-shots of the dynamic layer, and what this sound engine can do. */
final class Cues {
    private static final Pattern STREAMS = Pattern.compile("\\+ \\d+/(\\d+)");
    private static int budget = 7, asked;

    private Cues() {}

    /** Has at least one playable file. */
    static boolean exists(String name) {
        var e = Minecraft.getInstance().getSoundManager().getSoundEvent(DontMove.id(name));
        return e != null && e.getWeight() > 0;
    }

    static boolean muted(SoundSource s) {
        var o = Minecraft.getInstance().options;
        return o.getSoundSourceVolume(s) <= 0 || o.getSoundSourceVolume(SoundSource.MASTER) <= 0;
    }

    /** Heard by this player only, inside the head. */
    static void inner(String name, SoundSource source, float volume, float pitch) {
        if (!exists(name) || muted(source)) return;
        volume *= VisualConfig.get().atmosphere;
        if (volume > 0.004f) Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(DontMove.id(name), source, volume, pitch, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }

    /** From a place, at a level we chose ourselves: it bypasses distance, walls and room reverb. */
    static void placed(String name, Vec3 at, float volume, float pitch) {
        if (!exists(name) || muted(SoundSource.AMBIENT)) return;
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(Sfx.event(name).getLocation(), SoundSource.AMBIENT, volume * VisualConfig.get().atmosphere, pitch, RandomSource.create(), false, 0, SoundInstance.Attenuation.NONE, at.x, at.y, at.z, false));
    }

    /**
     * Streams the station may use. Library gives clamp(sqrt(sources), 2, 8) channels to streams: 8 on an ordinary device, 5 when
     * the driver does not say how many sources it has. The debug line is the only public place that tells.
     */
    static int budget() {
        if (asked-- <= 0) {
            asked = 100;
            Matcher m = STREAMS.matcher(Minecraft.getInstance().getSoundManager().getDebugString());
            if (m.find() && !m.group(1).equals("0")) budget = Stems.budget(Integer.parseInt(m.group(1)));
        }
        return budget;
    }
}
