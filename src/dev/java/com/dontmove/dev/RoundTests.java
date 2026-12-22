package com.dontmove.dev;

import com.dontmove.api.*;
import com.dontmove.core.*;
import com.dontmove.round.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;

import java.lang.reflect.Method;
import java.nio.file.Path;
import java.util.*;

/** T03, T04, T05, T21 and the round half of T22, against a real server. */
public final class RoundTests {
    private static final AABB EVERYWHERE = new AABB(-400, 0, -400, 400, 250, 400);

    // ---- helpers

    private static List<Bot> crew(TestCtx t, int n) { List<Bot> l = new ArrayList<>(); for (int i = 0; i < n; i++) l.add(t.bot("Crew" + i)); return l; }
    private static RoundPhase phase() { return Services.round.phase(); }
    private static Participant part(Bot b) { return Services.round.participant(b.id()); }
    private static void kill(Bot b, Bot by) { Services.round.onDeath(b.player, Hit.of(20, DamageKind.CLAW, by == null ? null : by.id())); }
    private static List<CorpseEntity> corpses(TestCtx t) { return t.level().getEntitiesOfClass(CorpseEntity.class, EVERYWHERE); }
    private static RoundNet.Action act(RoundNet.Op op, String arg, double v) { return new RoundNet.Action(Services.round.roundId(), op, arg, v); }

    private static void begin(TestCtx t) throws Exception {
        t.until(400, "lobby before start", () -> phase() == RoundPhase.LOBBY);
        String error = t.get(() -> Services.round.start(t.server, Services.round.host()));
        t.check(error == null, "start refused: " + error);
        t.until(200, "active play", () -> phase() == RoundPhase.ACTIVE);
    }
    private static void fast(TestCtx t, int ticks) { t.run(() -> t.server.tickRateManager().requestGameToSprint(ticks)); }
    private static Victory.Cause cause(Bot b) { RoundNet.Results r = b.last(RoundNet.Results.class); return r == null ? null : r.cause(); }
    private static List<Bot> aliens(TestCtx t, List<Bot> c) { return t.get(() -> c.stream().filter(b -> part(b) != null && part(b).isAlien()).toList()); }
    private static List<Bot> citizens(TestCtx t, List<Bot> c) { return t.get(() -> c.stream().filter(b -> part(b) != null && !part(b).isAlien()).toList()); }
    private static int ledger(TestCtx t) { return t.get(() -> RoundRecords.last() == null ? 0 : RoundRecords.last().id()); }

    /** Results last exactly 200 ticks, then everyone is back in a clean lobby. */
    private static void backToLobby(TestCtx t) throws Exception {
        fast(t, 230);
        t.until(330, "lobby after results", () -> phase() == RoundPhase.LOBBY);
        t.run(() -> t.server.tickRateManager().stopSprinting());
        t.check(t.get(() -> corpses(t).isEmpty() && Services.round.participants().isEmpty()), "clean lobby");
        t.check(t.get(() -> t.level().players().stream().allMatch(p -> Services.station.shuttleBounds().contains(p.position()))), "everyone in the shuttle");
    }

    private static final class Tasks implements TaskService {
        int done, total = 1;
        @Override public int completed() { return done; }
        @Override public int total() { return total; }
    }
    private static Bot citizens(List<Bot> c) { return c.stream().filter(b -> !part(b).isAlien()).findFirst().orElseThrow(); }
    private interface Body { void run() throws Exception; }
    private static void withTasks(TaskService s, Body b) throws Exception { var old = Services.tasks; Services.tasks = s; try { b.run(); } finally { Services.tasks = old; } }

    /** Server ticks at which the last results began and the lobby came back, watched from inside the tick loop. */
    private static int resultsAt, lobbyAt, revealAt, activeAt;
    /** Bots that do not report a drawn deck, like a client that hangs or was modified. */
    private static final Set<UUID> silent = new HashSet<>();
    private static RoundPhase seen = RoundPhase.LOBBY;

    public static void register() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.tick.ServerTickEvent.Pre e) -> {
            RoundPhase now = phase();
            if (now != seen) { if (now == RoundPhase.RESULTS) resultsAt = e.getServer().getTickCount(); if (now == RoundPhase.REVEAL) revealAt = e.getServer().getTickCount(); if (now == RoundPhase.ACTIVE) activeAt = e.getServer().getTickCount(); if (now == RoundPhase.LOBBY) lobbyAt = e.getServer().getTickCount(); seen = now; }
            // Bots never confirm chunk batches, and the entity tracker only pairs entities in confirmed chunks.
            // Nor do they send the position packets that make a real client's tracking follow it.
            for (Bot b : DevMod.BOTS) {
                b.player.connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(64));
                b.player.serverLevel().getChunkSource().move(b.player);
                if (now == RoundPhase.REVEAL && !silent.contains(b.id())) b.send(act(RoundNet.Op.READY, "", 0));
            }
        });
        DevMod.add("round/roster-sizes", t -> {
            List<Bot> all = new ArrayList<>();
            for (int n : new int[]{1, 2, 3, 6, 8, 11, 12}) {
                while (all.size() < n) all.add(t.bot("Crew" + all.size()));
                t.run(() -> { for (Bot b : all) b.clearInbox(); all.get(0).send(act(RoundNet.Op.OPEN, "", 0)); });
                RoundNet.Panel p = t.get(() -> all.get(0).last(RoundNet.Panel.class));
                List<String> keys = p.warnings().stream().map(RoundNet.Warning::key).toList();
                // A periodic refresh, which does not open anything, may already have followed the opening answer.
                t.check(t.get(() -> all.get(0).received(RoundNet.Panel.class).stream().anyMatch(RoundNet.Panel::open)) && p.roster().size() == n, "panel roster " + n);
                t.check(keys.contains("warning.dontmove.solo") == (n == 1) && keys.contains("warning.dontmove.three") == (n == 2) && keys.contains("warning.dontmove.low") == (n == 3), "warnings at " + n + ": " + keys);
                begin(t);
                t.check(aliens(t, all).size() == (n == 1 ? 0 : n == 12 ? 2 : 1), "aliens at " + n);
                t.check(t.get(() -> Services.round.participants().size()) == n && t.get(() -> Services.round.isTrial()) == (n == 1), "participants at " + n);
                t.check(t.get(() -> all.stream().map(b -> b.player.position()).distinct().count()) == n, "separated starts at " + n);
                t.check(t.get(() -> all.stream().allMatch(b -> b.received(RoundNet.OwnRole.class).size() == 1 && b.last(RoundNet.OwnRole.class).role() == part(b).role)), "each told their own role once");
                if (n == 1) {
                    t.ticks(5);
                    t.check(t.get(() -> phase() == RoundPhase.ACTIVE), "no empty-team victory in a trial");
                    t.run(() -> all.get(0).send(act(RoundNet.Op.EXIT_TRIAL, "", 0)));
                    t.check(ledger(t) == 0 && t.get(() -> cause(all.get(0))) == Victory.Cause.TRIAL_EXIT, "trial exit is unranked");
                } else t.run(() -> { for (Bot b : all) if (!part(b).isAlien()) kill(b, null); });
                backToLobby(t);
            }
            Component refusal = t.get(() -> t.server.getPlayerList().canPlayerLogin(new java.net.InetSocketAddress("127.0.0.1", 1), new GameProfile(UUID.randomUUID(), "Thirteen")));
            t.check(refusal != null, "13th login refused");
            t.check(t.get(() -> t.server.getPlayerList().canPlayerLogin(new java.net.InetSocketAddress("127.0.0.1", 1), all.get(3).player.getGameProfile())) == null, "a reconnecting member of a full crew is allowed");
            Bot extra = t.bot("Thirteen");
            t.check(!t.get(() -> extra.received(net.minecraft.network.protocol.common.ClientboundDisconnectPacket.class)).isEmpty(), "13th disconnected even past the login check");
            t.run(extra::disconnect);
        });

        DevMod.add("round/host-and-presets", t -> {
            List<Bot> c = crew(t, 3);
            Bot a = c.get(0), b = c.get(1);
            t.check(t.get(() -> a.id().equals(Services.round.host())), "first joiner hosts");
            t.run(() -> { b.send(act(RoundNet.Op.SET, "DURATION", 5)); b.send(act(RoundNet.Op.START, "", 0)); });
            t.check(t.get(() -> Services.round.settings().get(Setting.DURATION) == 10 && phase() == RoundPhase.LOBBY), "guest cannot change or start");
            t.run(() -> {
                a.send(act(RoundNet.Op.SET, "DURATION", 999)); a.send(act(RoundNet.Op.SET, "NOPE", 1)); a.send(act(RoundNet.Op.SET, "HAZARDS", Double.NaN));
                a.send(new RoundNet.Action(Services.round.roundId() + 1, RoundNet.Op.SET, "HAZARDS", 2));
            });
            t.check(t.get(() -> Services.round.settings().get(Setting.DURATION) == 30 && Services.round.settings().get(Setting.HAZARDS) == 1), "server clamps and rejects stale ids");
            t.run(() -> { a.send(act(RoundNet.Op.PRESET_SAVE, " Long one ", 0)); a.send(act(RoundNet.Op.SET, "DURATION", 3)); a.send(act(RoundNet.Op.SET, "ALIENS", 1)); a.send(act(RoundNet.Op.PRESET_SAVE, "Short", 0)); });
            t.run(() -> a.send(act(RoundNet.Op.TRANSFER, b.id().toString(), 0)));
            t.run(() -> a.send(act(RoundNet.Op.SET, "DURATION", 20)));
            t.check(t.get(() -> b.id().equals(Services.round.host()) && Services.round.settings().get(Setting.DURATION) == 3), "former host locked out");
            begin(t);
            t.run(() -> { b.send(act(RoundNet.Op.SET, "DURATION", 20)); b.send(act(RoundNet.Op.PRESET_LOAD, "Long one", 0)); });
            t.check(t.get(() -> Services.round.settings().get(Setting.DURATION) == 3), "frozen while live");
            t.run(b::disconnect);
            t.check(t.get(() -> a.id().equals(Services.round.host())), "handover to the longest connected");
            Path f = t.get(() -> t.server.getWorldPath(LevelResource.ROOT).resolve("data/dontmove/records.json"));
            t.run(() -> Services.round.participants().stream().filter(p -> !p.isAlien()).forEach(p -> { ServerPlayer sp = t.server.getPlayerList().getPlayer(p.uuid); if (sp != null) Services.round.onDeath(sp, Hit.of(1, DamageKind.DEV, null)); }));
            backToLobby(t);

            // A full stop and start of the round module, reading what is on disk.
            for (Bot x : c) t.run(x::disconnect);
            int id = t.get(() -> Services.round.roundId());
            t.run(() -> { engine("serverStopped"); engineStart(t.server); });
            t.check(t.get(() -> Services.round.roundId()) == id && java.nio.file.Files.exists(f), "round id survives a restart");
            Bot d = t.bot("Returner");
            t.run(() -> d.send(act(RoundNet.Op.PRESET_LOAD, "long one", 0)));
            t.check(t.get(() -> Services.round.settings().get(Setting.DURATION) == 30), "first preset reloads");
            t.run(() -> d.send(act(RoundNet.Op.PRESET_LOAD, "Short", 0)));
            t.check(t.get(() -> Services.round.settings().get(Setting.DURATION) == 3 && Services.round.settings().getInt(Setting.ALIENS) == 1), "second preset reloads");
            t.run(() -> { d.send(act(RoundNet.Op.PRESET_DELETE, "Short", 0)); d.send(act(RoundNet.Op.RESET, "", 0)); });
            t.check(t.get(() -> d.last(RoundNet.Panel.class)) == null || !t.get(() -> d.last(RoundNet.Panel.class).presets()).contains("Short"), "preset deleted");
        });

        DevMod.add("round/victories", t -> {
            List<Bot> c = crew(t, 4);
            Tasks tasks = new Tasks();
            ResourceLocation job = ResourceLocation.fromNamespaceAndPath("dontmove", "test");
            withTasks(tasks, () -> {
                int rounds0 = t.get(() -> RoundRecords.profile(c.get(0).id()) == null ? 0 : (int) RoundRecords.profile(c.get(0).id()).stat(Stat.ROUNDS));
                double wins0 = t.get(() -> total(c, Stat.WINS_ALIEN));
                record Case(String name, Victory.Cause expect, java.util.function.Consumer<List<Bot>> event) {}
                List<Case> cases = List.of(
                        new Case("citizens eliminated", Victory.Cause.CITIZENS_ELIMINATED, l -> l.stream().filter(b -> !part(b).isAlien()).forEach(b -> kill(b, null))),
                        new Case("everyone in one blast, alien first", Victory.Cause.CITIZENS_ELIMINATED, l -> { l.stream().filter(b -> part(b).isAlien()).forEach(b -> kill(b, null)); l.forEach(b -> kill(b, null)); }),
                        new Case("final objective", Victory.Cause.FINAL_OBJECTIVE, l -> { tasks.done = 1; Services.round.onObjectiveCommitted(job, List.of(l.get(0).id(), l.get(1).id())); }));
                // Killing every alien settles nothing: the jobs still have to be done.
                begin(t);
                t.run(() -> c.stream().filter(b -> part(b).isAlien()).forEach(b -> kill(b, null)));
                t.ticks(40);
                t.check(t.get(() -> phase() == RoundPhase.ACTIVE && c.stream().noneMatch(b -> !b.received(RoundNet.Results.class).isEmpty())), "play goes on without aliens");
                t.run(() -> { tasks.done = 1; Services.round.onObjectiveCommitted(job, List.of()); });
                t.check(t.get(() -> cause(c.get(0))) == Victory.Cause.FINAL_OBJECTIVE, "and the last job wins it");
                backToLobby(t);
                int done = 1;
                for (Case k : cases) {
                    tasks.done = 0;
                    t.run(() -> { for (Bot b : c) b.clearInbox(); });
                    begin(t);
                    int id = t.get(() -> Services.round.roundId());
                    t.run(() -> k.event.accept(c));
                    t.ticks(1);
                    t.check(t.get(() -> phase() == RoundPhase.RESULTS), k.name + ": ends within a tick");
                    t.check(t.get(() -> c.stream().allMatch(b -> b.received(RoundNet.Results.class).size() == 1 && cause(b) == k.expect)), k.name + ": one result, got " + t.get(() -> cause(c.get(0))));
                    t.check(ledger(t) == id, k.name + ": committed");
                    // Nothing may change after the result.
                    t.run(() -> { for (Bot b : c) kill(b, null); Services.round.onObjectiveCommitted(job, List.of()); Services.round.stat(c.get(0).id(), Stat.SHOTS, 5); });
                    t.check(t.get(() -> RoundRecords.last().players().stream().noneMatch(p -> p.stats().containsKey(Stat.SHOTS))) && t.get(() -> c.get(0).received(RoundNet.Results.class).size()) == 1, k.name + ": sealed");
                    backToLobby(t);
                    t.ticks(1);
                    done++;
                    int took = t.get(() -> lobbyAt - resultsAt);
                    t.check(took >= 300 && took <= 303, k.name + ": lobby after " + took + " ticks");
                }
                // Timeout, and a final objective on the very last tick.
                t.run(() -> c.get(0).send(act(RoundNet.Op.SET, "DURATION", 3)));
                for (boolean last : new boolean[]{false, true}) {
                    tasks.done = 0;
                    t.run(() -> { for (Bot b : c) b.clearInbox(); });
                    begin(t);
                    fast(t, 3700);
                    if (last) {
                        // Runs inside the final tick, before the round clock (which listens last).
                        boolean[] fired = {false};
                        java.util.function.Consumer<net.neoforged.neoforge.event.tick.ServerTickEvent.Post> hook = e -> {
                            if (!fired[0] && phase() == RoundPhase.ACTIVE && Services.round.activeTicks() == 3599) { fired[0] = true; tasks.done = 1; Services.round.onObjectiveCommitted(job, List.of()); }
                        };
                        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.tick.ServerTickEvent.Post.class, hook);
                        t.until(3800, "end", () -> phase() == RoundPhase.RESULTS);
                        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.unregister(hook);
                    } else t.until(3800, "timeout", () -> phase() == RoundPhase.RESULTS);
                    t.check(t.get(() -> cause(c.get(0))) == (last ? Victory.Cause.FINAL_OBJECTIVE : Victory.Cause.TIMEOUT), "boundary result " + cause(c.get(0)));
                    int ticks = t.get(() -> c.get(0).last(RoundNet.Results.class).ticks());
                    t.check(ticks == (last ? 3599 : 3600), "exact duration, was " + ticks);
                    backToLobby(t);
                    done++;
                }
                int total = done;
                t.check(t.get(() -> (int) RoundRecords.profile(c.get(0).id()).stat(Stat.ROUNDS)) == rounds0 + total, "one participation per round");
                t.check(t.get(() -> total(c, Stat.WINS_ALIEN)) == wins0 + 3, "alien wins counted once each");
                t.run(() -> c.get(0).send(act(RoundNet.Op.RESET, "", 0)));
            });
        });

        DevMod.add("round/disconnects", t -> {
            List<Bot> c = crew(t, 4);
            begin(t);
            Bot alien = aliens(t, c).get(0);
            t.run(alien::disconnect);
            t.ticks(2);
            Bot w = c.stream().filter(b -> b != alien).findFirst().orElseThrow();
            t.check(t.get(() -> phase() == RoundPhase.ACTIVE), "the crew plays on after the last alien left");
            t.check(t.get(() -> corpses(t).size()) == 1, "one corpse for the leaver, was " + t.get(() -> corpses(t).size()));
            t.run(() -> { for (Bot b : c) if (b != alien) kill(b, null); }); t.ticks(2);
            t.check(t.get(() -> w.last(RoundNet.Results.class).lines().size()) == 4, "the leaver still appears in the results");
            backToLobby(t);
            // Everyone leaves in the middle of a round: it still resolves and the empty server returns to the lobby.
            begin(t);
            for (Bot b : c) t.run(b::disconnect);
            t.ticks(2);
            t.check(t.get(() -> phase() == RoundPhase.RESULTS), "abandoned round resolved");
            backToLobby(t);
            // Leaving during the reveal is a death judged when play begins.
            List<Bot> d = List.of(t.bot("Dora"), t.bot("Dean"), t.bot("Dave"));
            t.run(() -> Services.round.start(t.server, null));
            t.until(50, "reveal", () -> phase() == RoundPhase.REVEAL);
            Bot gone = aliens(t, d).get(0);
            t.run(gone::disconnect);
            t.until(80, "play", () -> phase() == RoundPhase.ACTIVE); t.ticks(3);
            t.check(t.get(() -> phase() == RoundPhase.ACTIVE && !part(gone).alive), "somebody who left during the reveal is dead, the rest play");
            t.run(() -> { for (Bot b : d) if (b != gone) kill(b, null); });
            backToLobby(t);
        });

        DevMod.add("round/death-and-ghosts", t -> {
            List<Bot> c = crew(t, 7);
            int[] drops = {0};
            var items = Services.items;
            Services.items = new ItemService() { @Override public void dropAll(ServerPlayer p) { drops[0]++; } };
            try {
                begin(t);
                List<Bot> cit = citizens(t, c);
                Bot victim = cit.get(0), second = cit.get(1), living = cit.get(2), alien = aliens(t, c).get(0);
                t.ticks(10);
                t.run(() -> { for (Bot b : c) b.clearInbox(); victim.player.teleportTo(-20.5, 66, 0.5); });
                t.run(() -> { kill(victim, alien); kill(victim, alien); });
                t.run(() -> kill(victim, null));
                t.check(drops[0] == 1 && t.get(() -> corpses(t).size()) == 1, "one drop, one corpse");
                CorpseEntity body = t.get(() -> corpses(t).get(0));
                t.near(body.getY(), 64, 0.001, "corpse on the floor");
                t.check(body.owner().getId().equals(victim.id()) && !body.isPickable() && !body.isPushable() && !body.hurt(null, 5), "inert corpse with the owner's profile");
                t.check(t.get(() -> part(alien).stat(Stat.ELIMS_ALIEN)) == 1, "elimination credited once");
                t.check(t.get(() -> Services.round.isGhost(victim.id()) && !Services.round.isLiving(victim.player) && victim.player.getAbilities().mayfly && !victim.player.isSpectator()
                        && victim.player.isAlive() && victim.player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE), "ghost is a real flying player");
                int vid = victim.player.getId();
                t.check(t.get(() -> living.received(ClientboundRemoveEntitiesPacket.class).stream().anyMatch(p -> p.getEntityIds().contains(vid))), "living client told to remove the ghost");
                t.run(() -> { for (Bot b : c) b.clearInbox(); victim.walk = new net.minecraft.world.phys.Vec3(0.12, 0, 0.05); });
                t.ticks(30);
                t.check(t.get(() -> living.received(ClientboundMoveEntityPacket.class).stream().noneMatch(p -> p.getEntity(t.level()) == victim.player)
                        && living.received(ClientboundTeleportEntityPacket.class).stream().noneMatch(p -> p.getId() == vid)
                        && living.received(ClientboundAddEntityPacket.class).stream().noneMatch(p -> p.getId() == vid)
                        && living.received(RoundNet.Ghosts.class).isEmpty()), "nothing about the ghost reaches the living");
                t.check(t.get(() -> living.received(ClientboundSoundPacket.class).stream().noneMatch(s -> s.getSound().value().getLocation().getPath().startsWith("step") || s.getSound().value().getLocation().getPath().startsWith("player"))), "ghost steps are silent to the living");
                t.run(() -> { victim.walk = net.minecraft.world.phys.Vec3.ZERO; victim.player.teleportTo(living.player.getX() + 0.1, living.player.getY(), living.player.getZ()); });
                var before = t.get(() -> living.player.position());
                t.ticks(10);
                t.check(t.get(() -> living.player.position().distanceTo(before)) < 0.01 && !victim.player.isPushable() && !victim.player.isPickable(), "ghosts do not push");
                t.check(t.get(() -> !t.level().noCollision(victim.player, victim.player.getBoundingBox().move(0, -1, 0))), "ghosts still collide with the world");
                // The second ghost sees the first and the first sees the second.
                t.run(() -> { for (Bot b : c) b.clearInbox(); kill(second, alien); });
                t.check(t.get(() -> second.last(RoundNet.Ghosts.class).ghosts().size() == 2 && victim.last(RoundNet.Ghosts.class).ghosts().size() == 2), "ghosts learn about each other");
                t.check(t.get(() -> added(second, vid)) && !t.get(() -> added(living, vid)), "ghost entity sent to ghosts only");
                // Vanilla damage cannot reach a death screen.
                t.run(() -> { for (Bot b : c) b.clearInbox(); living.player.kill(); living.player.hurt(t.level().damageSources().fellOutOfWorld(), 1000); living.player.die(t.level().damageSources().generic()); });
                t.check(t.get(() -> living.player.isAlive() && Services.round.isLiving(living.player) && living.received(ClientboundPlayerCombatKillPacket.class).isEmpty()), "no vanilla death");
                t.run(() -> kill(alien, living));
                t.ticks(2);
                t.check(t.get(() -> phase() == RoundPhase.ACTIVE), "the last alien's death ends nothing");
                t.run(() -> { for (Bot b : cit) kill(b, null); });
                t.ticks(1);
                t.check(t.get(() -> phase() == RoundPhase.RESULTS && Services.round.fading() && Services.round.isGhost(victim.id())), "nothing moves while the screens fade");
                t.ticks(RoundEngine.CLOSE_TICKS + 2);
                t.check(t.get(() -> phase() == RoundPhase.RESULTS && !Services.round.isGhost(victim.id()) && !victim.player.getAbilities().mayfly), "reunited as ordinary players");
                t.ticks(2);
                t.check(t.get(() -> added(living, vid)), "former ghosts are visible again");
                backToLobby(t);
            } finally { Services.items = items; }
        });

        DevMod.add("round/corpse-poses", t -> {
            List<Bot> c = crew(t, 12);
            Set<CorpsePose> seen = EnumSet.noneOf(CorpsePose.class);
            for (int r = 0; r < 3; r++) {
                begin(t);
                t.run(() -> { for (Bot b : c) kill(b, null); });
                t.check(t.get(() -> corpses(t).size()) == 12, "twelve corpses");
                t.run(() -> corpses(t).forEach(x -> { seen.add(x.corpsePose()); if (Math.abs(x.getY() - 64) > 0.001) throw new AssertionError("floating corpse at " + x.position()); }));
                backToLobby(t);
            }
            t.check(seen.size() >= 8, "varied poses, saw " + seen.size());
        });

        DevMod.add("round/late-join", t -> {
            List<Bot> c = crew(t, 3);
            Map<UUID, Integer> streaks = t.get(() -> { Map<UUID, Integer> m = new HashMap<>(); for (Bot b : c) { var q = RoundRecords.profile(b.id()); m.put(b.id(), q == null ? 0 : q.streak); } return m; });
            begin(t);
            Bot late = t.bot("Late");
            RoundNet.State s = t.get(() -> late.last(RoundNet.State.class));
            t.check(s.phase() == RoundPhase.ACTIVE && !s.participant() && !s.ghost() && t.get(() -> late.last(RoundNet.OwnRole.class)) == null, "late arrival is told nothing but the phase");
            t.check(t.get(() -> Services.station.shuttleBounds().contains(late.player.position()) && !Services.round.isLiving(late.player)), "waits in the shuttle");
            t.run(() -> late.send(act(RoundNet.Op.OBSERVE, "", 0)));
            t.check(t.get(() -> Services.round.isGhost(late.id()) && late.player.getZ() > -60), "observes as a ghost");
            t.run(() -> late.send(act(RoundNet.Op.SHUTTLE, "", 0)));
            t.check(t.get(() -> !Services.round.isGhost(late.id()) && Services.station.shuttleBounds().contains(late.player.position())), "back to the shuttle");
            // Living players cannot use either request.
            Bot alien = aliens(t, c).get(0), cit = citizens(t, c).get(0);
            t.run(() -> { cit.send(act(RoundNet.Op.OBSERVE, "", 0)); cit.send(act(RoundNet.Op.EXIT_TRIAL, "", 0)); });
            t.check(t.get(() -> Services.round.isLiving(cit.player) && !Services.round.isGhost(cit.id())), "living players cannot leave their body");
            // Reconnecting never respawns.
            String name = t.get(() -> cit.player.getGameProfile().getName());
            t.run(cit::disconnect);
            Bot again = t.bot(name);
            t.ticks(2);
            t.check(t.get(() -> phase() == RoundPhase.ACTIVE && !Services.round.isLiving(again.player) && !part(again).alive && corpses(t).size() == 1), "no respawn by reconnecting");
            t.check(t.get(() -> again.last(RoundNet.OwnRole.class)) == null && !t.get(() -> again.last(RoundNet.State.class)).alive(), "reconnect stays dead");
            t.run(() -> { kill(alien, null); for (Bot b : c) kill(b, null); });
            backToLobby(t);
            t.check(t.get(() -> RoundRecords.profile(late.id())) == null, "observers earn nothing");
            t.check(t.get(() -> RoundRecords.profile(cit.id()).streak) == streaks.get(cit.id()) + 1, "weight kept across the reconnect");
        });

        DevMod.add("round/chat-and-rules", t -> {
            List<Bot> c = crew(t, 3);
            Bot a = c.get(0), b = c.get(1);
            t.run(() -> { t.server.getPlayerList().op(a.player.getGameProfile()); t.server.getPlayerList().op(b.player.getGameProfile()); for (Bot x : c) x.clearInbox(); });
            t.run(() -> command(t, a, "me waves"));
            t.check(!t.get(() -> chatLines(b)).isEmpty(), "lobby messages work");
            t.run(() -> command(t, a, "stalker become"));
            t.check(!t.get(() -> com.stalker.StalkerMod.isStalker(a.player)), "stalker command refused in the lobby");
            begin(t);
            t.run(() -> { for (Bot x : c) x.clearInbox(); });
            t.run(() -> {
                String who = b.player.getGameProfile().getName();
                for (String s : List.of("me x", "msg " + who + " x", "tell " + who + " x", "w " + who + " x", "minecraft:msg " + who + " x", "teammsg x", "tm x", "say x", "tellraw @a \"x\"", "title @a title \"x\"",
                        "execute run say x", "stalker list", "stalker become", "stalker:stalker become", "spawnragdoll", "gamemode spectator", "gamemode creative", "data get entity " + who, "tp 0 70 0", "give @s minecraft:stone", "advancement grant @a everything"))
                    command(t, a, s);
            });
            var chat = net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.ServerChatEvent(a.player, "hello", Component.literal("hello")));
            t.check(t.get(chat::isCanceled), "chat refused in play");
            t.check(t.get(() -> chatLines(b)).isEmpty() && t.get(() -> chatLines(c.get(2))).isEmpty(), "no bypass reached anyone: " + t.get(() -> chatLines(b)));
            t.check(t.get(() -> !com.stalker.StalkerMod.isStalker(a.player) && a.player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE && a.player.getInventory().isEmpty()), "no state changed");
            // Vanilla mechanics.
            t.run(() -> {
                a.player.setGameMode(GameType.CREATIVE);
                a.player.giveExperiencePoints(50);
                a.player.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK));
                a.player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.DROP_ITEM, net.minecraft.core.BlockPos.ZERO, net.minecraft.core.Direction.UP));
                a.player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, net.minecraft.core.BlockPos.ZERO, net.minecraft.core.Direction.UP));
            });
            t.check(t.get(() -> a.player.gameMode.getGameModeForPlayer() == GameType.ADVENTURE && a.player.totalExperience == 0 && a.player.getInventory().getItem(0).getCount() == 1 && a.player.getOffhandItem().isEmpty()), "adventure, no XP, no vanilla drop or offhand");
            t.check(t.get(() -> !a.player.gameMode.destroyBlock(new net.minecraft.core.BlockPos(0, 63, 0)) && !t.level().getBlockState(new net.minecraft.core.BlockPos(0, 63, 0)).isAir()), "no mining");
            t.run(() -> kill(a, null));
            t.run(() -> { for (Bot x : c) x.clearInbox(); command(t, a, "msg " + b.player.getGameProfile().getName() + " from beyond"); });
            t.check(t.get(() -> chatLines(b)).isEmpty(), "ghosts cannot whisper either");
            t.run(() -> { for (Bot x : c) kill(x, null); });
            backToLobby(t);
            t.run(() -> { t.server.getPlayerList().deop(a.player.getGameProfile()); t.server.getPlayerList().deop(b.player.getGameProfile()); });
            Bot joiner = t.bot("Joiner");
            t.check(t.get(() -> c.get(2).received(ClientboundSystemChatPacket.class)).stream().noneMatch(p -> p.content().getString().contains("Joiner")), "no join line");
        });

        DevMod.add("round/role-secrecy", t -> {
            List<Bot> c = crew(t, 12);
            t.run(() -> { for (Bot b : c) b.clearInbox(); });
            begin(t);
            Bot late = t.bot("Late");
            t.run(late::disconnect);
            t.ticks(20);
            List<Bot> al = aliens(t, c), ci = citizens(t, c);
            t.check(al.size() == 2, "two aliens among twelve");
            t.run(() -> {
                for (Bot b : c) {
                    // Every custom payload this client received from any module, as text and by type.
                    for (var p : b.received(net.minecraft.network.protocol.common.custom.CustomPacketPayload.class)) {
                        if (p instanceof RoundNet.OwnRole r) { if (r.role() != part(b).role) throw new AssertionError("wrong role sent"); }
                        else if (p instanceof RoundNet.Fellows f) { if (!part(b).isAlien() || f.aliens().contains(b.id()) || f.aliens().size() != 1) throw new AssertionError("fellow leak to " + part(b).name); }
                        else if (p.type().id().getNamespace().equals("dontmove") && (p.toString().contains("ALIEN") && !(p instanceof RoundNet.Panel) || p.toString().contains("CITIZEN"))) throw new AssertionError("role text in " + p);
                    }
                    if (b.received(RoundNet.OwnRole.class).size() != 1) throw new AssertionError("role count");
                }
                // Public payloads are the same for a citizen and an alien, tick for tick (host flag aside).
                Bot x = ci.stream().filter(b -> !b.id().equals(Services.round.host())).findFirst().orElseThrow(), y = al.stream().filter(b -> !b.id().equals(Services.round.host())).findFirst().orElseThrow();
                if (!x.received(RoundNet.State.class).equals(y.received(RoundNet.State.class))) throw new AssertionError("state differs by role");
            });
            // A dead alien stops being marked and stops seeing marks. Citizens notice nothing.
            t.run(() -> { for (Bot b : c) b.clearInbox(); kill(al.get(0), null); });
            t.check(t.get(() -> al.get(1).last(RoundNet.Fellows.class).aliens().isEmpty() && al.get(0).last(RoundNet.Fellows.class).aliens().isEmpty()), "cubes hidden after death");
            t.check(t.get(() -> ci.stream().allMatch(b -> b.received(RoundNet.Fellows.class).isEmpty() && b.received(RoundNet.OwnRole.class).isEmpty() && b.received(RoundNet.State.class).isEmpty())), "a death is not announced");
            t.run(() -> { kill(al.get(1), null); for (Bot b : ci) kill(b, null); });
            backToLobby(t);
        });

        DevMod.add("round/reveal-gate", t -> {
            List<Bot> c = crew(t, 4);
            // answerAt: tick of the reveal at which the slow client reports; -1 never, -2 it leaves instead.
            record Case(String name, int answerAt, int min, int max) {}
            for (Case k : List.of(new Case("everyone ready at once", 0, 60, 60), new Case("one slow client", 100, 104, 115), new Case("one client never answers", -1, 240, 240), new Case("the slow client leaves", -2, 85, 100))) {
                Bot slow = c.get(3);
                t.run(() -> { silent.clear(); if (k.answerAt != 0) silent.add(slow.id()); for (Bot b : c) b.clearInbox(); });
                t.check(t.get(() -> Services.round.start(t.server, null)) == null, "start");
                t.until(50, "reveal", () -> phase() == RoundPhase.REVEAL);
                t.ticks(2); // revealAt is noted at the start of the next tick
                if (k.answerAt == -1) t.run(() -> { slow.send(new RoundNet.Action(Services.round.roundId() - 1, RoundNet.Op.READY, "", 0)); });
                if (k.answerAt > 0) { t.until(200, "slow answer", () -> t.server.getTickCount() - revealAt >= k.answerAt); t.check(t.get(() -> phase() == RoundPhase.REVEAL), "still waiting"); t.run(() -> silent.clear()); }
                if (k.answerAt == -2) { t.until(200, "leaving", () -> t.server.getTickCount() - revealAt >= 84); t.run(slow::disconnect); }
                t.until(300, "active", () -> phase() == RoundPhase.ACTIVE || phase() == RoundPhase.RESULTS);
                t.ticks(1);
                int took = t.get(() -> activeAt - revealAt);
                t.check(took >= k.min && took <= k.max, k.name + ": reveal lasted " + took + " ticks");
                t.run(() -> {
                    List<RoundNet.State> first = null;
                    for (Bot b : c) if (b != slow && !b.id().equals(Services.round.host())) {
                        List<RoundNet.State> l = b.received(RoundNet.State.class);
                        if (first == null) first = l; else if (!first.equals(l)) throw new AssertionError(k.name + ": the wait looks different to two players");
                        if (l.stream().filter(s -> s.phase() == RoundPhase.REVEAL).count() != (k.answerAt == -1 ? 1 : 2)) throw new AssertionError(k.name + ": reveal states " + l);
                    }
                    silent.clear();
                    for (Bot b : c) if (part(b) != null) kill(b, null);
                });
                backToLobby(t);
            }
        });

        DevMod.add("round/preparation-failure", t -> {
            List<Bot> c = crew(t, 3);
            var items = Services.items; var lobby = Services.lobby;
            int[] opened = {0};
            int before = ledger(t), id = t.get(() -> Services.round.roundId());
            Services.lobby = new LobbyService() { @Override public void open(ServerLevel l) { opened[0]++; } };
            Services.items = new ItemService() { @Override public void spawnRound(ServerLevel l, long seed) { throw new IllegalStateException("fixture: item spawn failed"); } };
            try {
                t.check(t.get(() -> Services.round.start(t.server, null)) == null, "start accepted");
                t.check(t.get(() -> Services.round.start(t.server, null)) != null, "second start refused");
                t.until(30, "recovery", () -> phase() == RoundPhase.LOBBY);
                t.check(opened[0] == 1 && ledger(t) == before && t.get(() -> Services.round.participants().isEmpty() && Services.round.roundId() == id + 1), "clean lobby, nothing recorded, id burned");
                t.check(t.get(() -> c.stream().allMatch(b -> b.last(RoundNet.OwnRole.class) == null && b.last(RoundNet.State.class).phase() == RoundPhase.LOBBY)), "nobody learned a role");
            } finally { Services.items = items; Services.lobby = lobby; }
            begin(t);
            t.run(() -> { for (Bot b : c) kill(b, null); });
            backToLobby(t);
        });

        DevMod.add("round/interrupted-server", t -> {
            List<Bot> c = crew(t, 3);
            begin(t);
            int before = ledger(t), id = t.get(() -> Services.round.roundId());
            double rounds = t.get(() -> total(List.of(c.get(0)), Stat.ROUNDS));
            int[] resets = {0};
            var station = Services.station;
            t.run(() -> {
                engine("closing");
                for (Bot b : c) b.disconnect();
            });
            t.ticks(2);
            t.check(ledger(t) == before, "closing the server is not a victory");
            t.run(() -> {
                engine("serverStopped");
                Services.station = new StationService() {
                    @Override public boolean isStation(net.minecraft.world.level.Level l) { return station.isStation(l); }
                    @Override public List<Anchor> lobbyAnchors() { return station.lobbyAnchors(); }
                    @Override public void reset(ServerLevel l) { resets[0]++; }
                    @Override public void use(ServerLevel l, com.dontmove.core.Layout m) { resets[0]++; }
                };
                try { engineStart(t.server); } finally { Services.station = station; }
            });
            t.check(resets[0] == 1, "dirty station restored on start");
            Bot b = t.bot("Crew0");
            t.check(t.get(() -> phase() == RoundPhase.LOBBY && Services.round.roundId() == id && Services.round.participant(b.id()) == null && Services.station.shuttleBounds().contains(b.player.position())), "clean lobby after the restart");
            t.check(t.get(() -> total(List.of(b), Stat.ROUNDS)) == rounds && ledger(t) == before, "nothing recorded for the interrupted round");
        });

        DevMod.add("round/loop-20", t -> {
            List<Bot> c = crew(t, 8);
            Random rnd = new Random(5);
            int last = t.get(() -> Services.round.roundId()), entities = t.get(() -> count(t)), committed = 0;
            double sum = t.get(() -> total(c, Stat.ROUNDS)), wins = t.get(() -> total(c, Stat.WINS_CITIZEN) + total(c, Stat.WINS_ALIEN));
            int expectWins = 0;
            for (int i = 0; i < 20; i++) {
                begin(t);
                int id = t.get(() -> Services.round.roundId());
                t.check(id == last + 1, "round id increases by one");
                last = id;
                boolean citizensWin = rnd.nextBoolean();
                int aliens = aliens(t, c).size();
                t.run(() -> { if (citizensWin) DevRound.completeObjectives(List.of(citizens(c).id())); else for (Bot b : c) if (!part(b).isAlien()) kill(b, null); });
                t.ticks(1);
                expectWins += citizensWin ? 8 - aliens : aliens;
                int stale = id;
                backToLobby(t);
                t.run(() -> c.get(0).send(new RoundNet.Action(stale - 1, RoundNet.Op.START, "", 0)));
                t.check(t.get(() -> phase() == RoundPhase.LOBBY), "stale start refused");
                committed++;
            }
            int n = committed, w = expectWins;
            t.check(t.get(() -> total(c, Stat.ROUNDS)) == sum + n * 8, "no repeated participation");
            t.check(t.get(() -> total(c, Stat.WINS_CITIZEN) + total(c, Stat.WINS_ALIEN)) == wins + w, "no repeated wins");
            t.check(t.get(() -> count(t)) == entities, "entity count back to the baseline");
            t.run(() -> RoundModule.openLeaderboard(c.get(0).player));
            t.check(t.get(() -> c.get(0).last(RoundNet.Leaderboard.class).ranks().size()) >= 8, "leaderboard payload");
            t.check(t.get(() -> RoundRecords.top(Stat.ROUNDS, 3)).size() == 3, "top list");
        });
    }

    private static double total(List<Bot> c, Stat s) { return c.stream().mapToDouble(b -> RoundRecords.profile(b.id()) == null ? 0 : RoundRecords.profile(b.id()).stat(s)).sum(); }
    private static int count(TestCtx t) { int n = 0; for (var e : t.level().getAllEntities()) n++; return n; }
    private static void command(TestCtx t, Bot b, String s) { t.server.getCommands().performPrefixedCommand(b.player.createCommandSourceStack(), s); }

    /** Chat-like packets, without action bar notices. */
    private static List<String> chatLines(Bot b) {
        List<String> l = new ArrayList<>();
        for (var p : b.received(ClientboundSystemChatPacket.class)) if (!p.overlay()) l.add(p.content().getString());
        for (var p : b.received(ClientboundPlayerChatPacket.class)) l.add("player chat");
        for (var p : b.received(ClientboundDisguisedChatPacket.class)) l.add(p.message().getString());
        for (var p : b.received(ClientboundSetTitleTextPacket.class)) l.add("title");
        return l;
    }

    private static boolean added(Bot b, int id) {
        for (var p : b.received(ClientboundBundlePacket.class)) for (var q : p.subPackets()) if (q instanceof ClientboundAddEntityPacket a && a.getId() == id) return true;
        return b.received(ClientboundAddEntityPacket.class).stream().anyMatch(a -> a.getId() == id);
    }

    private static void engine(String method) {
        try { Method m = Services.round.getClass().getDeclaredMethod(method); m.setAccessible(true); m.invoke(Services.round); } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
    private static void engineStart(MinecraftServer s) {
        try { Method m = Services.round.getClass().getDeclaredMethod("serverStarted", MinecraftServer.class); m.setAccessible(true); m.invoke(Services.round, s); } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }
}
