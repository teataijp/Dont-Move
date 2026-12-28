package com.dontmove.audio.voice;

import com.dontmove.api.*;
import com.dontmove.audio.AudioPayloads;
import com.dontmove.audio.StationAcoustics;
import com.dontmove.audio.acoustic.*;
import com.dontmove.core.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Decides who hears whom on the station. All decisions happen on the server thread and are published as one immutable
 * table; the voice thread only looks its speaker up and copies the packet to the listed listeners. Nothing here depends on
 * the voice mod's own proximity, whisper, spectator or group rules.
 */
public final class VoiceRouter implements VoiceService {
    public enum Audience {
        ALL, LOBBY, LIVING, GHOST;
        /** Everyone hears their own kind. Ghosts also hear the living, never the other way round. */
        public boolean hears(Audience speaker) { return this == speaker || this == GHOST && speaker == LIVING; }
    }

    /** One listener of one speaker, ready to send. mix is a Mix encoded for the packet. */
    public record Leg(UUID listener, double x, double y, double z, float mix) {}
    public record Speaker(int epoch, List<Leg> legs) {}
    /** Loudness of one speaker over one 20 ms frame. Numbers only. */
    private record Heard(UUID speaker, int loudness) {}

    private static final class Pair {
        Route route; Vec3 from = Vec3.ZERO, to = Vec3.ZERO; int tick = -1000; boolean ducts; Point arrival; boolean open;
    }
    private static final class Voice {
        Audience audience; int epoch, lastFrame = -1000, loudness = -1, lastPulse = -1000; boolean crouched; List<Leg> legs = List.of();
    }

    /** Speakers known to the station. A player missing from it is not ours and keeps the voice mod's normal behaviour. */
    private volatile Map<UUID, Speaker> table = Map.of();
    private final ArrayBlockingQueue<Heard> heard = new ArrayBlockingQueue<>(512);
    private final Map<UUID, Voice> voices = new HashMap<>();
    private final Map<UUID, Map<UUID, Pair>> pairs = new HashMap<>();
    private final BiConsumer<ServerPlayer, Float> noise;
    private boolean dirty;
    private int now;
    /** Installed by the voice chat plugin. */
    public static volatile Function<UUID, Status> statusSource = id -> Status.UNKNOWN;

    public VoiceRouter(BiConsumer<ServerPlayer, Float> noise) { this.noise = noise; }

    // ---- any thread ----

    public Speaker speaker(UUID id) { return table.get(id); }

    /** Bounded and lossy on purpose: a stalled server drops measurements instead of piling them up. */
    public void report(UUID speaker, int loudness) { heard.offer(new Heard(speaker, loudness)); }

    // ---- server thread ----

    @Override public Status status(UUID player) { return statusSource.apply(player); }

    @Override public void refreshAudiences() {
        MinecraftServer s = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (s != null && s.isSameThread() && Services.station.isStation(s.overworld())) assign(s);
    }

    private static Audience audience(ServerPlayer p) {
        switch (Services.round.phase()) {
            case PREPARING, REVEAL, ACTIVE -> {
                if (Services.round.isGhost(p.getUUID())) return Audience.GHOST;
                Participant me = Services.round.participant(p.getUUID());
                return me != null && me.connected && me.alive ? Audience.LIVING : Audience.LOBBY; // the dead who wait aboard the shuttle talk to the others there
            }
            default -> { return Audience.ALL; }
        }
    }

    /** Applies audience changes at once. Whoever leaves an audience for a closed one gets a new epoch and is cut off. */
    private void assign(MinecraftServer server) {
        Map<UUID, Speaker> next = null;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!Services.station.isStation(p.level())) continue;
            Voice v = voices.computeIfAbsent(p.getUUID(), k -> new Voice());
            Audience a = audience(p);
            if (a == v.audience) continue;
            boolean cut = v.audience != null && a != Audience.ALL;
            v.audience = a; dirty = true;
            if (!cut) continue;
            v.epoch = v.epoch + 1 & 15; v.loudness = -1; v.lastFrame = -1000;
            for (Leg l : v.legs) cut(server, l.listener, p.getUUID(), v.epoch);
            v.legs = List.of();
            if (next == null) next = new HashMap<>(table);
            next.put(p.getUUID(), new Speaker(v.epoch, List.of()));
            // and stop everything on its way to this player that it may no longer hear
            for (var e : voices.entrySet()) {
                Voice o = e.getValue();
                if (o == v || a.hears(o.audience) || o.legs.stream().noneMatch(l -> l.listener.equals(p.getUUID()))) continue;
                o.legs = o.legs.stream().filter(l -> !l.listener.equals(p.getUUID())).toList();
                next.put(e.getKey(), new Speaker(o.epoch, o.legs));
                cut(server, p.getUUID(), e.getKey(), o.epoch);
            }
        }
        if (next != null) table = Map.copyOf(next);
    }

    private static void cut(MinecraftServer server, UUID listener, UUID speaker, int epoch) {
        ServerPlayer l = server.getPlayerList().getPlayer(listener);
        if (l != null) Net.to(l, new AudioPayloads.VoiceCut(speaker, epoch));
    }

    public void forget(UUID id) {
        voices.remove(id); pairs.remove(id);
        for (var m : pairs.values()) m.remove(id);
        Map<UUID, Speaker> next = new HashMap<>(table); next.remove(id); table = Map.copyOf(next);
        dirty = true;
    }

    public void clear() { voices.clear(); pairs.clear(); heard.clear(); table = Map.of(); }

    public void tick(MinecraftServer server, StationAcoustics acoustics) {
        now = server.getTickCount();
        assign(server);
        measure(server);
        List<ServerPlayer> all = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (p.level() == acoustics.level() && voices.containsKey(p.getUUID())) all.add(p);
        for (ServerPlayer p : all) {
            Voice v = voices.get(p.getUUID());
            if (crouched(p) != v.crouched) { v.crouched = !v.crouched; dirty = true; }
        }
        if (dirty || now % 2 == 0) publish(all, acoustics);
        dirty = false;
    }

    /** Reads what the voice thread measured, turns it into detection pulses and speaking time. */
    private void measure(MinecraftServer server) {
        for (Heard h; (h = heard.poll()) != null; ) {
            Voice v = voices.get(h.speaker);
            if (v == null || h.loudness < 0) continue;
            v.loudness = v.lastFrame == now ? Math.max(v.loudness, h.loudness) : h.loudness;
            v.lastFrame = now;
        }
        if (Services.round.phase() != RoundPhase.ACTIVE) return;
        for (var e : voices.entrySet()) {
            Voice v = e.getValue();
            if (v.audience != Audience.LIVING || v.loudness < 0 || now - v.lastFrame > 4) continue;
            Services.round.stat(e.getKey(), Stat.SPEAKING_TICKS, 1);
            if (now - v.lastPulse < 6) continue;
            ServerPlayer p = server.getPlayerList().getPlayer(e.getKey());
            if (p == null) continue;
            v.lastPulse = now;
            noise.accept(p, Hearing.voiceRadius(v.loudness, crouched(p)));
        }
    }

    private static boolean crouched(ServerPlayer p) { return p.isShiftKeyDown() || p.isCrouching(); }

    private void publish(List<ServerPlayer> all, StationAcoustics acoustics) {
        Map<UUID, Speaker> next = new HashMap<>();
        for (ServerPlayer s : all) {
            Voice v = voices.get(s.getUUID());
            boolean active = now - v.lastFrame < 40;
            List<Leg> legs = new ArrayList<>();
            Map<UUID, Pair> mine = pairs.computeIfAbsent(s.getUUID(), k -> new HashMap<>());
            for (ServerPlayer l : all) {
                if (l == s) continue;
                Pair pair = mine.computeIfAbsent(l.getUUID(), k -> new Pair());
                boolean entitled = voices.get(l.getUUID()).audience.hears(v.audience);
                Leg leg = entitled ? leg(s, l, v.crouched, pair, active, acoustics) : null;
                if (leg != null) { legs.add(leg); pair.open = true; }
                else if (pair.open) {   // one last interval at zero gain lets the client fade out inside a single packet
                    pair.open = false;
                    if (pair.arrival != null && entitled)
                        legs.add(new Leg(l.getUUID(), pair.arrival.x(), pair.arrival.y(), pair.arrival.z(), new Mix(0, 18000, 0, 1, v.epoch).encode()));
                    pair.arrival = null;
                }
            }
            v.legs = List.copyOf(legs);
            next.put(s.getUUID(), new Speaker(v.epoch, v.legs));
        }
        table = Map.copyOf(next);
    }

    private Leg leg(ServerPlayer s, ServerPlayer l, boolean crouched, Pair p, boolean active, StationAcoustics ac) {
        Vec3 from = s.getEyePosition(), to = l.getEyePosition();
        if (from.distanceTo(to) >= Hearing.cap(crouched)) return null;
        boolean sd = Services.alien.isInVent(s.getUUID()), ld = Services.alien.isInVent(l.getUUID()), ducts = sd || ld;
        int age = now - p.tick;
        if (age > 20 || ducts != p.ducts || (active || age > 8) && (from.distanceToSqr(p.from) > 0.09 || to.distanceToSqr(p.to) > 0.09)) {
            p.route = ac.route(from, to, sd, ld);
            p.from = from; p.to = to; p.tick = now; p.ducts = ducts;
        }
        Route r = p.route;
        if (r == null || r.transmission() < 0.02f) return null;
        // the cached route may be a moment old, so the cap also checks the live straight distance above
        float gain = Hearing.playback(r.distance(), crouched) * r.transmission();
        if (gain <= 0.0005f) return null;
        p.arrival = p.arrival == null || p.arrival.distance(r.arrival()) > 16 ? r.arrival() : p.arrival.lerp(r.arrival(), 0.5);
        Room room = to.z < -98 ? null : Room.at(to.x, to.z);
        float decay = room == null ? 0.9f : room.reverb;
        float wet = (float) Math.min(0.45, (0.05 + 0.2 * r.distance() / Hearing.STANDING_CAP + 0.05 * r.bends()) * (0.4 + decay / 2.4));
        return new Leg(l.getUUID(), p.arrival.x(), p.arrival.y(), p.arrival.z(), new Mix(gain, Hearing.cutoff(r.treble()), wet, decay, voices.get(s.getUUID()).epoch).encode());
    }
}
