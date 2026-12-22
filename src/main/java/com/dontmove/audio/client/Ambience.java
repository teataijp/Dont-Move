package com.dontmove.audio.client;

import com.dontmove.api.Sfx;
import com.dontmove.core.Room;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Steady room beds. They depend only on where the listener stands, so they never give anything away. */
final class Ambience {
    private static final Bed[] ROOMS = new Bed[Room.values().length];
    private static Bed deck, shuttle;

    private Ambience() {}

    private static final class Bed extends AbstractTickableSoundInstance {
        float target;
        private int quiet;

        Bed(String name, Vec3 at) {
            super(Sfx.event("ambient." + name), SoundSource.AMBIENT, RandomSource.create());
            looping = true; delay = 0; volume = 0.001f;
            attenuation = Attenuation.NONE;
            if (at == null) relative = true; else { x = at.x; y = at.y; z = at.z; }
        }
        float level() { return volume; }
        @Override public boolean canStartSilent() { return true; }
        @Override public void tick() {
            volume += (target - volume) * 0.05f;
            if (target > 0) quiet = 0; else if (++quiet > 100 || !AudioClient.station()) stop();
        }
    }

    static void tick(Vec3 ear) {
        boolean aboard = ear.z < -98;
        shuttle = keep(shuttle, "shuttle", null, aboard ? 0.5f : 0);
        deck = keep(deck, "deck", null, aboard ? 0 : 0.35f);
        Room here = aboard ? null : Room.at(ear.x, ear.z);
        for (Room r : Room.values()) {
            Vec3 at = r == Room.ATRIUM ? new Vec3(0, 70, 0) : new Vec3(r.x(43, 0), 67, r.z(43, 0));
            double d = Math.hypot(ear.x - at.x, ear.z - at.z), reach = r == Room.ATRIUM ? 34 : 24;
            float v = here == null ? 0 : (float) Math.max(0, 1 - d / reach) * (r == here ? 1 : 0.3f);
            if (r == here) v = Math.max(v, 0.3f);
            ROOMS[r.ordinal()] = keep(ROOMS[r.ordinal()], r.name().toLowerCase(Locale.ROOT), at, v < 0.02f ? 0 : v * 0.8f);
        }
    }

    private static Bed keep(Bed b, String name, Vec3 at, float target) {
        if (b != null && b.isStopped()) b = null;
        if (b == null) {
            if (target <= 0) return null;
            Minecraft.getInstance().getSoundManager().play(b = new Bed(name, at));
        } else if (target > 0 && b.quiet == 0 && b.level() > 0.01f && !Minecraft.getInstance().getSoundManager().isActive(b)) {
            return null;   // the engine dropped it (device change, resource reload): start again next tick
        }
        b.target = target;
        return b;
    }

    /** Beds the sound engine is really playing, with their current level. */
    static String playing() {
        StringBuilder s = new StringBuilder(); var m = Minecraft.getInstance().getSoundManager();
        for (Bed b : java.util.stream.Stream.concat(java.util.stream.Stream.of(deck, shuttle), java.util.Arrays.stream(ROOMS)).toList())
            if (b != null && m.isActive(b)) s.append(s.isEmpty() ? "" : " ").append(b.getLocation().getPath()).append('=').append(Math.round(b.level() * 100));
        return s.toString();
    }

    static void reset() {
        for (int i = 0; i < ROOMS.length; i++) { if (ROOMS[i] != null) ROOMS[i].target = 0; ROOMS[i] = null; }
        if (deck != null) deck.target = 0;
        if (shuttle != null) shuttle.target = 0;
        deck = shuttle = null;
    }
}
