package com.dontmove.dev;

import com.dontmove.api.*;
import com.dontmove.audio.*;
import com.dontmove.audio.acoustic.Mix;
import com.dontmove.audio.voice.VoicePlugin;
import com.dontmove.audio.voice.VoiceRouter;
import com.dontmove.core.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ConcurrentLinkedQueue;

/** Runs against scripted round and alien services, so it does not depend on those modules. */
public final class AudioTests {
    private static final class FakeRound implements RoundService {
        volatile RoundPhase phase = RoundPhase.ACTIVE; int id = 9000;
        final Map<UUID, Participant> who = new LinkedHashMap<>();
        RoundSettings settings = RoundSettings.DEFAULT;
        @Override public RoundPhase phase() { return phase; }
        @Override public int roundId() { return id; }
        @Override public RoundSettings settings() { return settings; }
        @Override public Participant participant(UUID u) { return who.get(u); }
        @Override public Collection<Participant> participants() { return who.values(); }
        @Override public boolean isLiving(ServerPlayer p) { Participant q = who.get(p.getUUID()); return phase == RoundPhase.ACTIVE && q != null && q.alive; }
        @Override public boolean isGhost(UUID u) { Participant q = who.get(u); return q != null && !q.alive; }
        @Override public void stat(UUID u, Stat s, double v) { Participant q = who.get(u); if (q != null) q.add(s, v); }
    }
    private static final class FakeAlien implements AlienService {
        final Set<UUID> creatures = new HashSet<>(), vents = new HashSet<>();
        @Override public boolean isCreature(UUID u) { return creatures.contains(u); }
        @Override public boolean isTransformed(UUID u) { return creatures.contains(u); }
        @Override public boolean isInVent(UUID u) { return vents.contains(u); }
    }

    private static final class Stage {
        final TestCtx t; final FakeRound round = new FakeRound(); final FakeAlien alien = new FakeAlien();
        Stage(TestCtx t) { this.t = t; }
        Bot bot(String n, Role r, double x, double z) {
            Bot b = t.bot(n);
            t.run(() -> { b.physics = false; round.who.put(b.id(), new Participant(b.id(), n, r, new HealthPools(20, 40, 60))); move(b, x, 64, z); });
            return b;
        }
        Bot creature(String n, double x, double z) { Bot b = bot(n, Role.ALIEN, x, z); t.run(() -> alien.creatures.add(b.id())); return b; }
        int pulses(Bot b) { return t.get(() -> b.received(AudioPayloads.Pulse.class).size()); }
        int ripples(Bot b) { return t.get(() -> b.received(AudioPayloads.Disturbance.class).size()); }
        void clear(Bot... bs) { t.run(() -> { for (Bot b : bs) b.clearInbox(); }); }
    }
    static void move(Bot b, double x, double y, double z) { b.player.teleportTo(x, y, z); b.player.setPos(x, y, z); }

    private record Lane(double x, double z, double dx, double dz) {
        Vec3 at(double d) { return new Vec3(x + dx * d, 64, z + dz * d); }
        void put(Bot b, double d) { move(b, x + dx * d, 64, z + dz * d); }
    }
    /** A straight stretch of the real deck with nothing between knee and head height, found by the model itself. */
    private static Lane lane(TestCtx t, double length) {
        Lane l = t.get(() -> {
            StationAcoustics ac = new StationAcoustics(t.level()); ac.tick(1);
            for (double x = -28.5; x < 29; x++) for (double z = -28.5; z < 29; z++) next: for (int a = 0; a < 360; a += 5) {
                Lane c = new Lane(x, z, Math.cos(Math.toRadians(a)), Math.sin(Math.toRadians(a)));
                if (c.at(length).horizontalDistance() > 29 || c.at(0).horizontalDistance() > 29) continue;
                for (double h : new double[]{.4, .9, 1.27, 1.62}) { var r = ac.route(c.at(0).add(0, h, 0), c.at(length).add(0, h, 0), false, false); if (r == null || r.transmission() < 1) continue next; }
                return c;
            }
            return null;
        });
        t.check(l != null, "the deck has a clear lane of " + length + " blocks"); return l;
    }

    private interface Body { void run(TestCtx t, Stage s) throws Exception; }
    private static void add(String name, Body b) {
        DevMod.add("audio/" + name, t -> {
            Stage s = new Stage(t); RoundService r = Services.round; AlienService a = Services.alien;
            t.run(() -> { Services.round = s.round; Services.alien = s.alien; });
            try { t.ticks(3); b.run(t, s); }
            finally { t.run(() -> { Services.round = r; Services.alien = a; Services.noise.clearAll(); }); }
        });
    }
    private static VoiceRouter.Leg leg(TestCtx t, Bot from, Bot to) {
        return t.get(() -> { var s = AudioModule.VOICE.speaker(from.id()); return s == null ? null : s.legs().stream().filter(l -> l.listener().equals(to.id()) && Mix.decode(l.mix()).gain() > 0).findFirst().orElse(null); });
    }

    public static void register() {
        add("pulse-entitled-only", (t, s) -> {
            Bot far = s.creature("Far", 40, 5), claw = s.creature("Claw", 0, 5), human = s.bot("Sleeper", Role.ALIEN, 1, 5), cit = s.bot("Cit", Role.CITIZEN, 2, 5), loud = s.bot("Loud", Role.CITIZEN, 9, 5);
            t.ticks(3); s.clear(far, claw, human, cit, loud);
            t.run(() -> Services.noise.player(loud.player, NoiseKind.WALK, 1)); t.ticks(2);
            var p = t.get(() -> claw.last(AudioPayloads.Pulse.class));
            t.check(p != null && p.entity() == loud.player.getId() && p.ticks() == NoiseKind.WALK.ticks, "creature in range tracks the walker, got " + p);
            for (Bot b : List.of(far, human, cit, loud)) t.check(s.pulses(b) == 0, b.player.getScoreboardName() + " must not receive a pulse");
            s.clear(claw);
            t.run(() -> { Services.noise.player(claw.player, NoiseKind.SPRINT, 1); Services.noise.player(far.player, NoiseKind.SPRINT, 1); }); t.ticks(2);
            t.check(s.pulses(claw) == 0, "creatures do not reveal themselves or each other");
            t.run(() -> { s.round.phase = RoundPhase.RESULTS; Services.noise.player(loud.player, NoiseKind.SPRINT, 1); }); t.ticks(2);
            t.check(s.pulses(claw) == 0, "no pulses outside play");
        });
        add("radii-and-listen", (t, s) -> {
            Bot claw = s.creature("Claw", 0, 9), w = s.bot("Walker", Role.CITIZEN, 1, 9); t.ticks(20);
            Lane lane = lane(t, 30); t.run(() -> lane.put(claw, 0));
            double[][] cases = {{11.5, 1}, {12.5, 0}, {23.5, 0}, {24.5, 0}};
            for (int listen = 0; listen < 2; listen++) for (double[] c : cases) {
                boolean want = c[0] < (listen == 1 ? 24 : 12);
                int l = listen;
                t.run(() -> { Services.noise.clearAll(); claw.clearInbox(); lane.put(w, c[0]); if (l == 1) Services.noise.setListening(claw.id(), 5); Services.noise.player(w.player, NoiseKind.WALK, 1); });
                t.ticks(2);
                t.check((s.pulses(claw) > 0) == want, "walk at " + c[0] + " listening=" + listen);
            }
            // exactly the given ticks: one new noise per tick, all beyond the open radius of 15
            t.run(() -> { Services.noise.clearAll(); lane.put(w, 20); });
            int[] start = {0}, heard = {0};
            for (int i = 0; i < 12; i++) {
                int k = i;
                boolean want = t.get(() -> {
                    int now = t.server.getTickCount();
                    if (k == 0) { start[0] = now; Services.noise.setListening(claw.id(), 7); }
                    claw.clearInbox(); Services.noise.world(t.level(), lane.at(16.2 + k % 6 * 2.4), NoiseKind.DROP, 1);
                    return now < start[0] + 7;
                });
                t.ticks(1);
                boolean got = s.ripples(claw) > 0; if (got) heard[0]++;
                t.check(got == want, "listening tick " + k);
            }
            t.check(heard[0] >= 5 && heard[0] <= 7, "listening lasts exactly seven ticks: " + heard[0]);
            t.run(() -> claw.clearInbox());
            t.run(() -> { s.round.settings = RoundSettings.DEFAULT.with(Setting.DETECTION, 2); Services.noise.clearAll(); claw.clearInbox(); Services.noise.player(w.player, NoiseKind.WALK, 1); }); t.ticks(2);
            t.check(s.pulses(claw) == 1, "sensitivity setting doubles reach");
        });
        add("tracking-expiry", (t, s) -> {
            Bot claw = s.creature("Claw", 0, 5), w = s.bot("Walker", Role.CITIZEN, 8, 5);
            t.ticks(2); s.clear(claw);
            t.run(() -> Services.noise.player(w.player, NoiseKind.WALK, 1)); t.ticks(30);
            t.check(s.pulses(claw) == 1, "one noise, one pulse, nothing after it expires");
            s.clear(claw);
            for (int i = 0; i < 20; i++) { t.run(() -> { for (int k = 0; k < 5; k++) Services.noise.player(w.player, NoiseKind.WALK, 1); }); t.ticks(1); }
            int n = s.pulses(claw);
            t.check(n >= 4 && n <= 7, "repeats are merged but keep the silhouette alive: " + n);
            t.check(t.get(() -> claw.received(AudioPayloads.Pulse.class).stream().allMatch(p -> p.ticks() <= NoiseKind.WALK.ticks)), "never longer than one pulse ahead");
        });
        add("death-flush", (t, s) -> {
            Bot claw = s.creature("Claw", 0, 5), w = s.bot("Victim", Role.CITIZEN, 8, 5);
            t.ticks(2); s.clear(claw);
            t.run(() -> { Services.noise.player(w.player, NoiseKind.SPRINT, 1); s.round.who.get(w.id()).alive = false; Services.noise.flush(w.id()); }); t.ticks(3);
            t.check(s.pulses(claw) == 0, "queued noise dies with its source");
            t.run(() -> Services.noise.player(w.player, NoiseKind.SPRINT, 1)); t.ticks(2);
            t.check(s.pulses(claw) == 0, "ghosts make no noise");
            t.run(() -> { s.round.who.get(w.id()).alive = true; Services.noise.player(w.player, NoiseKind.SPRINT, 1); }); t.ticks(2);
            t.check(s.pulses(claw) == 1, "alive again for the test");
            t.run(() -> { s.round.who.get(w.id()).alive = false; Services.noise.flush(w.id()); });
            var last = t.get(() -> claw.last(AudioPayloads.Pulse.class));
            t.check(last.entity() == w.player.getId() && last.ticks() == 0, "running silhouette is ended");
        });
        add("world-is-anonymous", (t, s) -> {
            Bot claw = s.creature("Claw", 0, 5), thrower = s.bot("Thrower", Role.CITIZEN, 12, 5);
            t.ticks(2); s.clear(claw, thrower);
            t.run(() -> { for (int i = 0; i < 6; i++) Services.noise.world(t.level(), new Vec3(-6 + i * .1, 64, 5), NoiseKind.METAL, 1); }); t.ticks(3);
            t.check(s.pulses(claw) == 0, "no player is named"); t.check(s.ripples(claw) == 1, "bounces in one spot merge");
            var d = t.get(() -> claw.last(AudioPayloads.Disturbance.class));
            t.check(Math.abs(d.x() + 6) < 1 && Math.abs(d.z() - 5) < .1, "ripple at the impact");
            t.check(s.ripples(thrower) == 0, "citizens get nothing");
            t.check(Arrays.stream(AudioPayloads.Disturbance.class.getRecordComponents()).allMatch(c -> c.getType().isPrimitive()), "payload carries coordinates only");
        });
        add("wall-and-vent", (t, s) -> {
            Bot claw = s.creature("Claw", 0.5, 5.5), w = s.bot("Runner", Role.CITIZEN, 10.5, 5.5);
            List<BlockPos> wall = new ArrayList<>();
            for (int y = 64; y <= 74; y++) for (int z = -8; z <= 19; z++) for (int x = 5; x <= 6; x++) wall.add(new BlockPos(x, y, z));
            t.run(() -> { for (BlockPos p : wall) t.level().setBlock(p, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), 2); }); t.ticks(2); s.clear(claw);
            try {
                t.run(() -> Services.noise.player(w.player, NoiseKind.WALK, 1)); t.ticks(2);
                t.check(s.pulses(claw) == 0, "a walk ten blocks away behind a thick wall is not heard");
                t.run(() -> { Services.noise.setListening(claw.id(), 5); Services.noise.player(w.player, NoiseKind.WALK, 1); }); t.ticks(2);
                t.check(s.pulses(claw) == 1, "listening reaches it with the loss intact");
                t.ticks(25);   // routes between people standing still are refreshed once a second
                VoiceRouter.Leg l = leg(t, w, claw);
                t.check(l != null && Mix.decode(l.mix()).cutoff() < 9000, "voice through the wall is dull");
            } finally { t.run(() -> { for (BlockPos p : wall) t.level().setBlock(p, Blocks.AIR.defaultBlockState(), 2); }); }
            t.run(() -> { s.alien.vents.add(claw.id()); move(claw, -34, 77, 3); move(w, -26, 64, 3); }); t.ticks(25);
            t.check(leg(t, w, claw) == null && leg(t, claw, w) == null, "ducts do not carry voices to the next room");
        });
        add("voice-audiences", (t, s) -> {
            Bot a = s.bot("Ann", Role.CITIZEN, -14.5, 5), b = s.bot("Bob", Role.CITIZEN, 14.4, 5), c = s.bot("Cat", Role.CITIZEN, -10, 5), late = s.bot("Late", Role.CITIZEN, -12, 5);
            t.run(() -> s.round.who.remove(late.id())); t.ticks(25);
            t.check(leg(t, a, b) != null, "29 blocks is audible"); t.check(leg(t, a, late) == null && leg(t, late, a) == null, "observers are isolated");
            float near = Mix.decode(leg(t, a, c).mix()).gain(), far = Mix.decode(leg(t, a, b).mix()).gain();
            t.check(near > far * 3 && far > 0, "level falls with distance");
            t.run(() -> move(b, 16.6, 64, 5)); t.ticks(25); t.check(leg(t, a, b) == null, "31 blocks is silent");
            t.run(() -> { move(b, -5.6, 64, 5); a.player.setShiftKeyDown(true); }); t.ticks(2); t.check(leg(t, a, b) != null, "9 blocks crouched is audible");
            t.run(() -> move(b, -3.4, 64, 5)); t.ticks(2); t.check(leg(t, a, b) == null && leg(t, b, a) != null, "11 blocks crouched is silent, the other way is not");
            t.run(() -> a.player.setShiftKeyDown(false)); t.ticks(3); t.check(leg(t, a, b) != null, "standing up restores reach");
            int epoch = t.get(() -> AudioModule.VOICE.speaker(a.id()).epoch());
            s.clear(b, c, late);
            t.run(() -> { s.round.who.get(a.id()).alive = false; Services.voice.refreshAudiences();
                var me = AudioModule.VOICE.speaker(a.id());
                if (!me.legs().isEmpty() || me.epoch() == epoch) throw new AssertionError("cut in the same tick");
                if (AudioModule.VOICE.speaker(b.id()).legs().stream().noneMatch(l -> l.listener().equals(a.id()))) throw new AssertionError("the new ghost goes on hearing the living"); });
            var cut = t.get(() -> b.last(AudioPayloads.VoiceCut.class));
            t.check(cut != null && cut.speaker().equals(a.id()) && cut.epoch() == (epoch + 1 & 15), "living listeners drop buffered words");
            t.check(t.get(() -> late.received(AudioPayloads.VoiceCut.class).isEmpty()), "others are not told");
            t.run(() -> s.round.who.get(c.id()).alive = false); t.ticks(4);
            t.check(leg(t, a, c) != null && leg(t, c, a) != null, "ghosts hear ghosts"); t.check(leg(t, b, a) != null && leg(t, b, c) != null, "ghosts hear the living");
            t.check(leg(t, a, b) == null && leg(t, c, b) == null, "the living never hear ghosts"); t.check(leg(t, late, a) == null && leg(t, a, late) == null, "ghosts and the shuttle stay apart");
            t.run(() -> { a.clearInbox(); s.round.who.get(a.id()).alive = true; Services.voice.refreshAudiences();
                if (AudioModule.VOICE.speaker(c.id()).legs().stream().anyMatch(l -> l.listener().equals(a.id()))) throw new AssertionError("ghost speech to someone alive again"); });
            var back = t.get(() -> a.last(AudioPayloads.VoiceCut.class)); t.check(back != null && back.speaker().equals(c.id()), "buffered ghost words are dropped on coming back to life");
            t.ticks(4); t.check(leg(t, c, a) == null && leg(t, b, a) != null && leg(t, a, b) != null, "alive again among the living"); t.run(() -> s.round.who.get(a.id()).alive = false); t.ticks(4);
            t.check(leg(t, c, a) != null && leg(t, b, a) != null && leg(t, a, b) == null, "and a ghost once more");
            t.run(() -> { s.round.phase = RoundPhase.RESULTS; Services.voice.refreshAudiences(); }); t.ticks(4);
            for (Bot x : List.of(b, c, late)) t.check(leg(t, a, x) != null && leg(t, x, a) != null, "everyone reunites at results");
        });
        add("voice-detection", (t, s) -> {
            Bot claw = s.creature("Claw", 0, 9), v = s.bot("Talker", Role.CITIZEN, 1, 9); t.ticks(20);
            Lane lane = lane(t, 31); t.run(() -> lane.put(claw, 0)); t.ticks(3);
            Object[][] cases = {{0, false, 11.0, true}, {0, false, 13.0, false}, {1, false, 19.0, true}, {1, false, 21.0, false}, {2, false, 25.0, true}, {2, false, 27.0, false}, {3, false, 29.0, true}, {3, false, 31.0, false}, {0, true, 4.5, true}, {0, true, 6.0, false}, {3, true, 9.5, true}, {3, true, 11.0, false}};
            for (Object[] c : cases) {
                t.run(() -> { Services.noise.clearAll(); lane.put(v, (double) c[2]); v.player.setShiftKeyDown((boolean) c[1]); }); t.ticks(8);
                t.run(() -> { claw.clearInbox(); for (int i = 0; i < 3; i++) AudioModule.VOICE.report(v.id(), (int) c[0]); }); t.ticks(3);
                t.check((s.pulses(claw) > 0) == (boolean) c[3], "loudness " + c[0] + " crouched " + c[1] + " at " + c[2]);
            }
            double before = t.get(() -> s.round.who.get(v.id()).stat(Stat.SPEAKING_TICKS));
            for (int i = 0; i < 20; i++) { t.run(() -> AudioModule.VOICE.report(v.id(), 1)); t.ticks(1); }
            t.near(t.get(() -> s.round.who.get(v.id()).stat(Stat.SPEAKING_TICKS)) - before, 20, 6, "speaking time");
        });
        add("voicechat-pipeline", (t, s) -> {
            var api = VoicePlugin.api(); t.check(api != null, "voice chat server started and our plugin was found");
            Bot a = s.bot("Ann", Role.CITIZEN, 0, 5), b = s.bot("Bob", Role.CITIZEN, 6, 5), late = s.bot("Late", Role.CITIZEN, 3, 5), claw = s.creature("Claw", 10, 5);
            t.run(() -> s.round.who.remove(late.id())); t.ticks(25); s.clear(claw);
            t.check(Services.voice.status(a.id()) != VoiceService.Status.CONNECTED, "bots have no voice client: " + Services.voice.status(a.id()));
            var got = new ConcurrentLinkedQueue<Object[]>();
            var ears = new ArrayList<de.maxhenkel.voicechat.api.audiolistener.AudioListener>();
            for (Bot x : List.of(a, b, late)) { var l = api.playerAudioListenerBuilder().setPlayer(x.id()).setPacketListener(p -> got.add(new Object[]{x, p})).build(); api.registerAudioListener(l); ears.add(l); }
            var server = de.maxhenkel.voicechat.Voicechat.SERVER.getServer(); var enc = api.createEncoder();
            try {
                // both in one voice chat group: the station must not care
                t.run(() -> { var g = api.groupBuilder().setName("bypass").build(); for (Bot x : List.of(a, late)) { var c = api.getConnectionOf(x.id()); if (c != null) c.setGroup(g); } });
                int[] seq = {0};
                for (int i = 0; i < 25; i++) {
                    short[] pcm = new short[960]; for (int k = 0; k < 960; k++) pcm[k] = (short) (9000 * Math.sin((seq[0] * 960 + k) * 2 * Math.PI * 220 / 48000));
                    byte[] data = enc.encode(pcm); int n = seq[0]++;
                    server.onMicPacket(a.id(), new de.maxhenkel.voicechat.voice.common.MicPacket(data, false, n));
                    if (i % 2 == 1) t.ticks(1);
                }
                t.ticks(3);
                t.check(got.size() == 25, "exactly one copy per packet for the one entitled listener besides the creature: " + got.size());
                for (Object[] o : got) {
                    t.check(o[0] == b, "only Bob");
                    t.check(o[1] instanceof de.maxhenkel.voicechat.api.packets.LocationalSoundPacket p && p.getSender().equals(a.id()) && Mix.decode(p.getDistance()) != null && Math.abs(p.getPosition().getX()) < .5, "placed at the speaker with our mix");
                }
                t.check(s.pulses(claw) >= 2, "decoded loudness reveals the speaker: " + s.pulses(claw));
                got.clear(); t.run(() -> { s.round.who.get(a.id()).alive = false; Services.voice.refreshAudiences(); });
                server.onMicPacket(a.id(), new de.maxhenkel.voicechat.voice.common.MicPacket(enc.encode(new short[960]), false, seq[0]++));
                t.check(got.isEmpty(), "nothing after death");
            } finally { enc.close(); ears.forEach(api::unregisterAudioListener); }
        });
        // speech and steps on the authored deck: arches carry, walls muffle, furniture does not silence
        add("deck-reach", (t, s) -> {
            s.bot("Ann", Role.CITIZEN, 0, 5); s.bot("Bob", Role.CITIZEN, 1, 5); t.ticks(40);
            List<String> bad = t.get(() -> survey(t)); t.check(bad.isEmpty(), String.join("; ", bad));
        });
        add("machines-heard", (t, s) -> {
            Bot b = s.bot("Ann", Role.CITIZEN, 0, 5); Map<Room, Set<String>> heard = new EnumMap<>(Room.class);
            for (Room r : List.of(Room.ENGINEERING, Room.REACTOR, Room.LIFE_SUPPORT, Room.WASTE, Room.CARGO, Room.CAFETERIA, Room.HYDROPONICS)) {
                t.run(() -> { move(b, Wheel.x(r, 40, 0), 64, Wheel.z(r, 40, 0)); b.clearInbox(); }); /* the crane sounds twice in 480 ticks */ t.ticks(250);
                heard.put(r, t.get(() -> { Set<String> n = new TreeSet<>(); for (var p : b.received(ClientboundSoundPacket.class)) if (Math.hypot(p.getX() - b.player.getX(), p.getZ() - b.player.getZ()) < 26) n.add(p.getSound().value().getLocation().getPath()); return n; }));
            }
            t.log(heard.toString());
            for (var e : heard.entrySet()) t.check(e.getValue().stream().anyMatch(n -> n.startsWith("station.")), "machinery sounds in " + e.getKey());
        });
        add("sound-range", (t, s) -> {
            t.check(SoundRanges.count() > 100, "sounds.json is packed: " + SoundRanges.count());
            Bot a = s.bot("Ann", Role.CITIZEN, -20, 5), b = s.bot("Bob", Role.CITIZEN, 20, 5); t.ticks(2); s.clear(a, b);
            t.run(() -> { Sfx.play(t.level(), new Vec3(-20, 64, 5), "weapon.shotgun_fire", 1, 1); Sfx.play(t.level(), new Vec3(-20, 64, 5), "ui.tick", 1, 1); });
            t.check(t.get(() -> b.received(ClientboundSoundPacket.class).size()) == 1, "gunfire is sent across the deck, small sounds are not");
        });
        add("announcer", (t, s) -> {
            Announcer an = new Announcer(); int prev = -1;
            for (int r = 0; r < 20; r++) { Set<Integer> seen = new HashSet<>(); for (int i = 0; i < Announcer.LINES; i++) { int l = an.next(); t.check(l != prev && seen.add(l), "no repeats"); prev = l; } }
        });
    }

    /** Standing places of a room on the main deck, spread evenly. */
    private static List<Vec3> standing(TestCtx t, Room room) {
        List<Vec3> out = new ArrayList<>();
        for (int x = -56; x <= 56; x += 2) for (int z = -56; z <= 56; z += 2) {
            BlockPos p = new BlockPos(x, 64, z);
            if (Room.at(x + .5, z + .5) != room || Math.hypot(x, z) > 54) continue;
            if (t.level().getBlockState(p).getCollisionShape(t.level(), p).isEmpty() && t.level().getBlockState(p.above()).getCollisionShape(t.level(), p.above()).isEmpty()
                    && !t.level().getBlockState(p.below()).getCollisionShape(t.level(), p.below()).isEmpty()) out.add(new Vec3(x + .5, 65.6, z + .5));
        }
        return out;
    }
    /** Share of its open-air range a sound keeps between two places: 10th percentile and median over all pairs up to max blocks. */
    private static double[] kept(StationAcoustics ac, List<Vec3> a, List<Vec3> b, double max) {
        List<Double> k = new ArrayList<>();
        for (Vec3 p : a) for (Vec3 q : b) { double d = p.distanceTo(q); if (d < 3 || d > max) continue; var r = ac.route(p, q, false, false); k.add(r == null ? 0 : d / r.effective()); }
        Collections.sort(k); return k.isEmpty() ? new double[]{0, 0} : new double[]{k.get(k.size() / 10), k.get(k.size() / 2)};
    }
    private static List<String> survey(TestCtx t) {
        StationAcoustics ac = new StationAcoustics(t.level()); ac.tick(1); t.log(ac.describe());
        Map<Room, List<Vec3>> at = new EnumMap<>(Room.class); for (Room r : Room.values()) at.put(r, standing(t, r));
        List<String> bad = new ArrayList<>(); Room[] v = Room.values();
        for (int i = 0; i <= 12; i++) {
            Room r = v[i]; double[] own = kept(ac, at.get(r), at.get(r), 20), next = i == 0 ? null : kept(ac, at.get(r), at.get(v[i % 12 + 1]), 24), hub = i == 0 ? null : kept(ac, at.get(r), at.get(Room.ATRIUM), 24);
            double wall = 0;   // three blocks either side of the radial wall, away from its arch
            if (i > 0) for (double rad : new double[]{33.5, 36, 50, 53}) {
                double k = Math.toDegrees(3 / rad); var w = ac.route(new Vec3(Wheel.x(r, rad, 15 - k), 65.6, Wheel.z(r, rad, 15 - k)), new Vec3(Wheel.x(r, rad, 15 + k), 65.6, Wheel.z(r, rad, 15 + k)), false, false);
                if (w != null) wall = Math.max(wall, 6 / w.effective());
            }
            t.log(String.format("%-14s range kept p10/p50: inside %.2f/%.2f", r, own[0], own[1]) + (i == 0 ? "" : String.format("  next room %.2f/%.2f  promenade %.2f/%.2f  best through wall %.2f", next[0], next[1], hub[0], hub[1], wall)));
            if (own[0] < .55 || own[1] < .9) bad.add(r + " furniture silences"); if (i == 0) continue;
            if (next[1] < .65) bad.add(r + " arch to next room"); if (hub[1] < .75) bad.add(r + " arch to promenade"); if (wall > .6) bad.add(r + " wall leaks " + wall);
        }
        return bad;
    }
}
