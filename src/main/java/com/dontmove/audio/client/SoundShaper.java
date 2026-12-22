package com.dontmove.audio.client;

import com.dontmove.DontMove;
import com.dontmove.audio.StationAcoustics;
import com.dontmove.audio.acoustic.Route;
import com.dontmove.audio.mixin.ChannelAccessor;
import com.dontmove.audio.mixin.SoundEngineAccessor;
import com.dontmove.core.Room;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.sound.SoundEvent.SoundSourceEvent;

import java.util.*;

/** Runs every sound effect on the station through the same acoustic model as voice and hunting. */
final class SoundShaper {
    private record Shape(float gain, float treble, float send, float decay) {}

    /** Shapes computed on the main thread, waiting for the sound thread to open their source. */
    private static final Map<SoundInstance, Shape> PENDING = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Set<SoundInstance> LOOPS = Collections.newSetFromMap(new WeakHashMap<>());
    private static SoundEngine engine;
    static StationAcoustics acoustics;
    private static float deaf;
    private static int ticks;

    private SoundShaper() {}

    /** Main thread, before the sound starts. */
    static void onPlay(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || !AudioClient.station()) return;
        String space = s.getLocation().getNamespace(), path = s.getLocation().getPath();
        // The station has its own sound world. Vanilla steps, hurts, ambience and music stay out; menu clicks remain.
        if (space.equals("minecraft")) { if (!path.startsWith("ui.")) e.setSound(null); return; }
        engine = e.getEngine();
        if (space.equals(DontMove.MODID) && (path.equals("weapon.shotgun_fire") || path.equals("weapon.pistol_fire"))) {
            double d = ear().distanceTo(new Vec3(s.getX(), s.getY(), s.getZ()));
            if (d < 12) deaf = Math.max(deaf, (float) (1 - d / 12) * (path.contains("shotgun") ? 0.8f : 0.6f));
        }
        if (s.isRelative() || s.getAttenuation() == SoundInstance.Attenuation.NONE && !s.isLooping()) return;
        PENDING.put(s, shape(s));
        if (s.isLooping()) LOOPS.add(s);
    }

    /** Sound thread, right after the source began to play. */
    static void onSource(SoundSourceEvent e) {
        Shape s = PENDING.remove(e.getSound());
        if (s != null) apply(e.getChannel(), s);
    }

    private static void apply(Channel c, Shape s) { Efx.apply(((ChannelAccessor) c).dontmove$source(), s.gain, s.treble, s.send, s.decay); }

    private static Vec3 ear() { return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(); }

    private static Shape shape(SoundInstance s) {
        Vec3 ear = ear(), at = new Vec3(s.getX(), s.getY(), s.getZ());
        float gain = 1, treble = 1;
        double d = ear.distanceTo(at);
        if (acoustics != null && d > 1.5) {
            Room above = ear.z < -98 ? null : Room.at(ear.x, ear.z);
            boolean duct = above != null && ear.y > 64.5 + above.ceiling();   // inside the ventilation
            Route r = acoustics.route(at.add(0, 0.3, 0), ear, false, duct);
            if (r == null) { gain = 0.06f; treble = 0.04f; }
            else {
                gain = Math.max(0.06f, r.transmission() * (float) Math.min(1, (d + 4) / (r.distance() + 4)));
                treble = Math.max(0.04f, r.treble());
            }
        }
        float decay = decay(ear), send = (float) Math.min(1, (0.25 + d / 40) * (0.35 + decay / 3)) * (0.4f + 0.6f * gain);
        return new Shape(gain * (1 - 0.25f * deaf), treble * (1 - 0.8f * deaf), send, decay);
    }

    private static float decay(Vec3 ear) {
        Room r = ear.z < -98 ? null : Room.at(ear.x, ear.z);
        return r == null ? 0.9f : r.reverb;
    }

    /** Loops and long machinery follow the listener around corners. */
    static void tick() {
        ClientVoice.deafness = deaf;
        deaf = deaf < 0.02f ? 0 : deaf * 0.9f;   // about a second and a half
        if (engine == null || LOOPS.isEmpty() || ++ticks % 4 != 0) return;
        var playing = ((SoundEngineAccessor) engine).dontmove$channels();
        for (Iterator<SoundInstance> i = LOOPS.iterator(); i.hasNext(); ) {
            SoundInstance s = i.next();
            var handle = playing.get(s);
            if (handle == null) { if (!engine.isActive(s) && ticks % 80 == 0) i.remove(); continue; }
            Shape shape = shape(s);
            handle.execute(c -> apply(c, shape));
        }
    }

    static void reset() { PENDING.clear(); LOOPS.clear(); acoustics = null; deaf = 0; ClientVoice.deafness = 0; }
}
