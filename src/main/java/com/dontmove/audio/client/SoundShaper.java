package com.dontmove.audio.client;

import com.dontmove.DontMove;
import com.dontmove.api.Sfx;
import com.dontmove.audio.SoundRanges;
import com.dontmove.audio.StationAcoustics;
import com.dontmove.audio.acoustic.Route;
import com.dontmove.audio.dynamic.Levels;
import com.dontmove.audio.dynamic.Space;
import com.dontmove.audio.mixin.ChannelAccessor;
import com.dontmove.audio.mixin.SoundEngineAccessor;
import com.dontmove.audio.mixin.SoundInstanceAccessor;
import com.dontmove.core.Layout;
import com.dontmove.core.Plan;
import com.dontmove.core.Room;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.sound.SoundEvent.SoundSourceEvent;

import java.util.*;
import java.util.function.Consumer;

/** Runs every sound effect on the station through the same acoustic model as voice and hunting. */
final class SoundShaper {
    private record Shape(float gain, float treble, float send, Space space) {
        Shape toward(Shape o) { return new Shape((gain + o.gain) / 2, (treble + o.treble) / 2, (send + o.send) / 2, o.space); }
    }
    private static final class Live { Shape shape; int age; Live(Shape s) { shape = s; } }

    /** One-shots older than this are long enough to follow the listener too; at most this many of them per pass. */
    private static final int LONG = 8, FOLLOWED = 8;
    /** Shapes computed on the main thread, waiting for the sound thread to open their source. */
    private static final Map<SoundInstance, Shape> PENDING = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<SoundInstance, Live> LIVE = new WeakHashMap<>();
    private static SoundEngine engine;
    static StationAcoustics acoustics;
    private static Space space = Space.SHUTTLE;
    private static float deaf;
    private static int ticks;

    private SoundShaper() {}

    /** Main thread, before the sound starts. */
    static void onPlay(PlaySoundEvent e) {
        SoundInstance s = e.getSound();
        if (s == null || !AudioClient.station()) return;
        String namespace = s.getLocation().getNamespace(), path = s.getLocation().getPath();
        // The station has its own sound world. Vanilla steps, hurts, ambience and music stay out; menus get our click.
        if (namespace.equals("minecraft")) {
            if (!path.startsWith("ui.")) e.setSound(null);
            else if (s.getLocation().equals(SoundEvents.UI_BUTTON_CLICK.value().getLocation()) && Cues.exists("ui.click")) e.setSound(SimpleSoundInstance.forUI(Sfx.event("ui.click"), 1, Levels.UI_CLICK));
            return;
        }
        engine = e.getEngine();
        boolean ours = namespace.equals(DontMove.MODID);
        Vec3 ear = ear(), at = new Vec3(s.getX(), s.getY(), s.getZ());
        double d = ear.distanceTo(at);
        if (ours && !s.isRelative()) {
            var me = Minecraft.getInstance().player;
            if (path.equals("player.breath_heavy") && me != null && at.distanceToSqr(me.position()) < 0.1 && Body.covers()) { e.setSound(null); return; }
            boolean shotgun = path.equals("weapon.shotgun_fire");
            if (shotgun || path.equals("weapon.pistol_fire")) {
                if (d < 12) deaf = Math.max(deaf, (float) (1 - d / 12) * (shotgun ? 0.8f : 0.6f));
                String far = shotgun ? "weapon.shotgun_far" : "weapon.pistol_far";
                if (d > Levels.GUN_FAR && Cues.exists(far)) {
                    float pitch = s instanceof SoundInstanceAccessor a ? a.dontmove$pitch() : 1;
                    e.setSound(s = new SimpleSoundInstance(Sfx.event(far).getLocation(), s.getSource(), volume(s), pitch, RandomSource.create(), false, 0, s.getAttenuation(), at.x, at.y, at.z, false));
                }
            }
        }
        if (!(s instanceof Loop) && (s.isRelative() || s.getAttenuation() == SoundInstance.Attenuation.NONE && !s.isLooping())) return;
        Shape shape = shape(s, ear);
        PENDING.put(s, shape);
        LIVE.put(s, new Live(shape));
        if (ours && (path.startsWith("alien.") || path.startsWith("weapon."))) {
            float v = volume(s);
            Director.heard(path, shape.gain * v * (float) Math.max(0, 1 - d / Math.max(1, SoundRanges.range(path) * Math.max(1, v))), d);
        }
    }

    private static float volume(SoundInstance s) { return s instanceof SoundInstanceAccessor a ? a.dontmove$volume() : 1; }

    /** Escape closes a menu. */
    static void back() { if (Cues.exists("ui.back")) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Sfx.event("ui.back"), 1, Levels.UI_BACK)); }

    /** Sound thread, right after the source began to play. */
    static void onSource(SoundSourceEvent e) {
        Shape s = PENDING.remove(e.getSound());
        if (s != null) apply(e.getChannel(), s);
    }

    private static void apply(Channel c, Shape s) { Efx.apply(((ChannelAccessor) c).dontmove$source(), s.gain, s.treble, s.send, s.space); }

    /** Runs something where the OpenAL context lives, if this sound still has its channel. */
    static void onSoundThread(SoundInstance s, Consumer<Channel> what) {
        var handle = engine == null ? null : ((SoundEngineAccessor) engine).dontmove$channels().get(s);
        if (handle != null) handle.execute(what);
    }

    private static Vec3 ear() { return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(); }

    private static Shape shape(SoundInstance s, Vec3 ear) {
        float tone = s instanceof Loop l ? l.tone : 1;
        if (s.isRelative()) return new Shape(1, tone, 0, space);
        Vec3 at = new Vec3(s.getX(), s.getY(), s.getZ());
        float gain = 1, treble = 1;
        double d = ear.distanceTo(at);
        if (acoustics != null && d > 1.5) {
            Route r = acoustics.route(at.add(0, 0.3, 0), ear, false, duct(ear));
            if (r == null) { gain = 0.06f; treble = 0.04f; }
            else {
                gain = Math.max(0.06f, r.transmission() * (float) Math.min(1, (d + 4) / (r.distance() + 4)));
                treble = Math.max(0.04f, r.treble());
            }
        }
        // air takes the top off anything far away; the far shots were made that way
        if (d > Levels.AIR_FROM && s.getAttenuation() != SoundInstance.Attenuation.NONE && !s.getLocation().getPath().endsWith("_far")) treble *= (float) Math.exp((Levels.AIR_FROM - d) * Levels.AIR_LOSS);
        float send = (float) Math.min(1, (0.25 + d / 40) * (0.35 + space.decay() / 3) * space.wet()) * (0.4f + 0.6f * gain);
        // beds and score are ducked at their own level
        float hurt = s instanceof Loop ? 1 : Director.DUCKS.all();
        return new Shape(gain * hurt * (1 - 0.25f * deaf), treble * tone * (1 - 0.8f * deaf), send, space);
    }

    /** Inside the ventilation. */
    private static boolean duct(Vec3 ear) { Room below = ear.z < -98 ? null : Room.at(ear.x, ear.z); return below != null && ear.y > 64.5 + below.ceiling(); }

    private static Space here(Vec3 ear) {
        if (ear.z < -98) return Space.SHUTTLE;
        Room r = Room.at(ear.x, ear.z);
        if (r == null) return Space.OUTSIDE;
        if (duct(ear)) return Space.DUCT;
        Plan.Zone z = r == Room.ATRIUM ? Layout.now().nearest(ear.x, ear.z) : null;
        return z != null && z.corridor() ? Space.CORRIDOR : Space.of(r);
    }

    static String space() { return String.format(Locale.ROOT, "%.1fs/%.2f", space.decay(), space.density()); }

    /** Loops and long one-shots follow the listener around corners; the room changes over about a second while walking. */
    static void tick() {
        ClientVoice.deafness = deaf;
        deaf = deaf < 0.02f ? 0 : deaf * 0.9f;   // about a second and a half
        if (++ticks % 4 != 0) return;
        Vec3 ear = ear();
        space = space.toward(here(ear), 0.2f);
        if (engine == null || LIVE.isEmpty()) return;
        var playing = ((SoundEngineAccessor) engine).dontmove$channels();
        int followed = 0;
        for (var i = LIVE.entrySet().iterator(); i.hasNext(); ) {
            var e = i.next();
            SoundInstance s = e.getKey(); Live live = e.getValue();
            var handle = playing.get(s);
            live.age += 4;
            if (handle == null) { if (live.age > 20 && !engine.isActive(s)) i.remove(); continue; }
            if (!s.isLooping() && (live.age <= LONG || ++followed > FOLLOWED)) continue;
            Shape shape = live.shape = live.shape.toward(shape(s, ear));
            handle.execute(c -> apply(c, shape));
        }
    }

    static void reset() { PENDING.clear(); LIVE.clear(); acoustics = null; space = Space.SHUTTLE; deaf = 0; ClientVoice.deafness = 0; }
}
