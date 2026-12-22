package com.dontmove.audio;

import com.dontmove.api.*;
import com.dontmove.audio.acoustic.*;
import com.dontmove.core.NoiseKind;
import com.dontmove.core.RoundPhase;
import com.dontmove.core.Setting;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Turns gameplay noises into private pulses for the transformed aliens that can really hear them. Noises are collected
 * during the tick and judged once at its end, so repeats in one tick cost one acoustic query.
 */
public final class NoiseEngine implements NoiseService {
    private static final int MAX_WORLD = 24, MERGE_TICKS = 5;
    private static final double MERGE_DISTANCE = 1.5;

    private static final class Body {
        final Entity emitter; float radius; int ticks; boolean voice;
        Body(Entity e) { emitter = e; }
    }
    private record Place(ServerLevel level, Vec3 pos, float radius, int ticks) {}
    private record Recent(Vec3 pos, int tick) {}

    private final Map<UUID, Body> bodies = new LinkedHashMap<>();
    private final List<Place> places = new ArrayList<>();
    private final Map<UUID, Integer> listening = new HashMap<>();
    /** Alien -> emitter -> tick at which the silhouette ends. */
    private final Map<UUID, Map<UUID, Integer>> tracked = new HashMap<>();
    private final Map<UUID, ArrayDeque<Recent>> ripples = new HashMap<>();
    private int now;

    @Override public void player(Entity emitter, NoiseKind kind, float scale) { emit(emitter, kind.radius * scale, kind.ticks, kind == NoiseKind.VOICE); }

    void voice(ServerPlayer p, float radius) { emit(p, radius, NoiseKind.VOICE.ticks, true); }

    private void emit(Entity e, float radius, int ticks, boolean voice) {
        if (e == null || radius <= 0 || Services.round.phase() != RoundPhase.ACTIVE) return;
        if (!(e instanceof ServerPlayer)) { if (e.level() instanceof ServerLevel l) add(l, e.position(), radius, ticks); return; }
        Body b = bodies.computeIfAbsent(e.getUUID(), k -> new Body(e));
        if (radius > b.radius) { b.radius = radius; b.voice = voice; }
        b.ticks = Math.max(b.ticks, ticks);
    }

    @Override public void world(ServerLevel level, Vec3 pos, NoiseKind kind, float scale) {
        if (Services.round.phase() == RoundPhase.ACTIVE && scale > 0) add(level, pos, kind.radius * scale, kind.ticks);
    }

    private void add(ServerLevel level, Vec3 pos, float radius, int ticks) {
        for (int i = 0; i < places.size(); i++) {
            Place p = places.get(i);
            if (p.level == level && p.pos.distanceToSqr(pos) < MERGE_DISTANCE * MERGE_DISTANCE) {
                if (radius > p.radius) places.set(i, new Place(level, pos, radius, Math.max(ticks, p.ticks)));
                return;
            }
        }
        if (places.size() < MAX_WORLD) { places.add(new Place(level, pos, radius, ticks)); return; }
        int quiet = 0;
        for (int i = 1; i < places.size(); i++) if (places.get(i).radius < places.get(quiet).radius) quiet = i;
        if (places.get(quiet).radius < radius) places.set(quiet, new Place(level, pos, radius, ticks));
    }

    @Override public void setListening(UUID alien, int ticks) { if (ticks > 0) listening.put(alien, ticks); else listening.remove(alien); }

    @Override public void flush(UUID source) {
        bodies.remove(source); listening.remove(source);
        tracked.remove(source); ripples.remove(source);
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        ServerPlayer dead = server.getPlayerList().getPlayer(source);
        for (var t : tracked.entrySet()) {
            Integer end = t.getValue().remove(source);
            ServerPlayer alien = end == null || end <= now ? null : server.getPlayerList().getPlayer(t.getKey());
            if (alien != null && dead != null) Net.to(alien, new AudioPayloads.Pulse(dead.getId(), 0));
        }
    }

    @Override public void clearAll() { bodies.clear(); places.clear(); listening.clear(); tracked.clear(); ripples.clear(); }

    /** End of a server tick. Listening counts down here, so exactly the given number of ticks are heard doubled. */
    void tick(MinecraftServer server, StationAcoustics acoustics) {
        now = server.getTickCount();
        if (Services.round.phase() != RoundPhase.ACTIVE) { if (!bodies.isEmpty() || !places.isEmpty() || !tracked.isEmpty() || !listening.isEmpty()) clearAll(); return; }
        if (!bodies.isEmpty() || !places.isEmpty()) {
            double sensitivity = Services.round.settings().get(Setting.DETECTION);
            for (Participant a : Services.round.participants()) {
                if (!a.isAlien() || !a.alive || !a.connected || !Services.alien.isTransformed(a.uuid)) continue;
                ServerPlayer alien = server.getPlayerList().getPlayer(a.uuid);
                if (alien == null || alien.level() != acoustics.level()) continue;
                boolean listen = listening.containsKey(a.uuid);
                for (Body b : bodies.values()) hearBody(acoustics, alien, b, listen, sensitivity);
                for (Place p : places) if (p.level == alien.level()) hearPlace(acoustics, alien, p, listen, sensitivity);
            }
            bodies.clear(); places.clear();
        }
        if (!listening.isEmpty()) listening.entrySet().removeIf(e -> { int left = e.getValue() - 1; e.setValue(left); return left <= 0; });
        if (now % 40 == 0) for (var m : tracked.values()) m.values().removeIf(end -> end <= now);
    }

    private void hearBody(StationAcoustics ac, ServerPlayer alien, Body b, boolean listen, double sensitivity) {
        ServerPlayer p = (ServerPlayer) b.emitter;
        // the entity may have died, left or changed form since the noise was queued
        if (p == alien || p.isRemoved() || !Services.round.isLiving(p) || Services.alien.isTransformed(p.getUUID()) || p.level() != alien.level()) return;
        if (!hears(ac, p.position().add(0, 0.9, 0), Services.alien.isInVent(p.getUUID()), alien, b.radius, b.voice, listen, sensitivity)) return;
        Map<UUID, Integer> mine = tracked.computeIfAbsent(alien.getUUID(), k -> new HashMap<>());
        int end = now + b.ticks, old = mine.getOrDefault(p.getUUID(), 0);
        if (end < old + Math.min(4, b.ticks) && old > now) return;   // still visible for about as long
        mine.put(p.getUUID(), Math.max(end, old));
        Net.to(alien, new AudioPayloads.Pulse(p.getId(), b.ticks));
    }

    private void hearPlace(StationAcoustics ac, ServerPlayer alien, Place p, boolean listen, double sensitivity) {
        ArrayDeque<Recent> mine = ripples.computeIfAbsent(alien.getUUID(), k -> new ArrayDeque<>());
        while (!mine.isEmpty() && mine.peek().tick + MERGE_TICKS <= now) mine.poll();
        for (Recent r : mine) if (r.pos.distanceToSqr(p.pos) < MERGE_DISTANCE * MERGE_DISTANCE) return;
        if (mine.size() >= MAX_WORLD || !hears(ac, p.pos.add(0, 0.4, 0), false, alien, p.radius, false, listen, sensitivity)) return;
        mine.add(new Recent(p.pos, now));
        Net.to(alien, new AudioPayloads.Disturbance((float) p.pos.x, (float) p.pos.y, (float) p.pos.z, p.ticks));
    }

    private boolean hears(StationAcoustics ac, Vec3 at, boolean inDuct, ServerPlayer alien, float radius, boolean voice, boolean listen, double sensitivity) {
        Vec3 ear = alien.position().add(0, 0.9, 0);
        double reach = radius * (listen ? 2 : 1) * sensitivity;
        if (at.distanceTo(ear) > reach) return false;
        boolean earDuct = Services.alien.isInVent(alien.getUUID());
        float machinery = Hearing.machinery(StationAcoustics.point(at), StationAcoustics.point(ear));
        if (Hearing.detects(ac.route(at, ear, inDuct, earDuct), radius, machinery, listen, sensitivity)) return true;
        if (voice || inDuct == earDuct) return false;
        // Knocks and steps carry through a ceiling grate. Speech never uses the ducts.
        Vec3 duct = inDuct ? at : ear, room = inDuct ? ear : at;
        for (StationService.Vent v : Services.station.vents()) {
            Vec3 grate = Vec3.atCenterOf(v.grate());
            double along = duct.distanceTo(grate);
            if (along > reach) continue;
            Route r = ac.route(room, grate.add(0, -1.2, 0), false, false);
            if (r != null && Hearing.detects(new Route(r.distance() + along, r.transmission() * 0.6f, r.treble(), r.arrival(), r.bends() + 1), radius, machinery, listen, sensitivity)) return true;
        }
        return false;
    }
}
