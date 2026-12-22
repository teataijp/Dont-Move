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
            Bot claw = s.creature("Claw", -14.5, 5), w = s.bot("Walker", Role.CITIZEN, 0, 5);
            double[][] cases = {{11.5, 1}, {12.5, 0}, {23.5, 0}, {24.5, 0}};
            for (int listen = 0; listen < 2; listen++) for (double[] c : cases) {
                boolean want = c[0] < (listen == 1 ? 24 : 12);
                int l = listen;
                t.run(() -> { Services.noise.clearAll(); claw.clearInbox(); move(w, -14.5 + c[0], 64, 5); if (l == 1) Services.noise.setListening(claw.id(), 5); Services.noise.player(w.player, NoiseKind.WALK, 1); });
                t.ticks(2);
                t.check((s.pulses(claw) > 0) == want, "walk at " + c[0] + " listening=" + listen);
            }
            // exactly the given ticks: one new noise per tick at 20 blocks, beyond the open radius of 15
            t.run(() -> { Services.noise.clearAll(); move(w, 5.5, 64, 5); });
            int[] start = {0}, heard = {0};
            for (int i = 0; i < 12; i++) {
                double ang = Math.toRadians(-60 + i * 10); int k = i;
                boolean want = t.get(() -> {
                    int now = t.server.getTickCount();
                    if (k == 0) { start[0] = now; Services.noise.setListening(claw.id(), 7); }
                    claw.clearInbox(); Services.noise.world(t.level(), new Vec3(-14.5 + 20 * Math.cos(ang), 64, 5 + 20 * Math.sin(ang)), NoiseKind.DROP, 1);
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
                t.run(() -> Services.noise.player(w.player, NoiseKind.LAND, 1)); t.ticks(2);
                t.check(s.pulses(claw) == 0, "a landing ten blocks away behind a thick wall is not heard");
                t.run(() -> { Services.noise.setListening(claw.id(), 5); Services.noise.player(w.player, NoiseKind.LAND, 1); }); t.ticks(2);
                t.check(s.pulses(claw) == 1, "listening reaches it with the loss intact");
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
                for (Bot x : List.of(b, c)) if (AudioModule.VOICE.speaker(x.id()).legs().stream().anyMatch(l -> l.listener().equals(a.id()))) throw new AssertionError("living speech to the new ghost"); });
            var cut = t.get(() -> b.last(AudioPayloads.VoiceCut.class));
            t.check(cut != null && cut.speaker().equals(a.id()) && cut.epoch() == (epoch + 1 & 15), "living listeners drop buffered words");
            t.check(t.get(() -> late.received(AudioPayloads.VoiceCut.class).isEmpty()), "others are not told");
            t.run(() -> s.round.who.get(c.id()).alive = false); t.ticks(4);
            t.check(leg(t, a, c) != null && leg(t, c, a) != null, "ghosts hear ghosts"); t.check(leg(t, a, b) == null && leg(t, b, a) == null, "and nobody else");
            t.run(() -> { s.round.phase = RoundPhase.RESULTS; Services.voice.refreshAudiences(); }); t.ticks(4);
            for (Bot x : List.of(b, c, late)) t.check(leg(t, a, x) != null && leg(t, x, a) != null, "everyone reunites at results");
        });
        add("voice-detection", (t, s) -> {
            Bot claw = s.creature("Claw", -14.5, 5), v = s.bot("Talker", Role.CITIZEN, 10, 5);
            t.ticks(3);
            Object[][] cases = {{0, false, 11.0, true}, {0, false, 13.0, false}, {1, false, 19.0, true}, {1, false, 21.0, false}, {2, false, 25.0, true}, {2, false, 27.0, false}, {3, false, 29.0, true}, {3, false, 31.0, false}, {0, true, 4.5, true}, {0, true, 6.0, false}, {3, true, 9.5, true}, {3, true, 11.0, false}};
            for (Object[] c : cases) {
                t.run(() -> { Services.noise.clearAll(); move(v, -14.5 + (double) c[2], 64, 5); v.player.setShiftKeyDown((boolean) c[1]); }); t.ticks(8);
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
}
