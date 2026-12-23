package com.dontmove.dev;

import com.dontmove.DontMove;
import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.core.Role;
import com.dontmove.core.Room;
import com.dontmove.core.RoundPhase;
import com.dontmove.core.Stat;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.connection.ConnectionType;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.network.registration.PayloadRegistration;

import java.lang.reflect.RecordComponent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

/** End-to-end rounds over the integrated modules. Every fixture is a SKIP while the round module is an inert default. */
public final class ScenarioTests {
    private ScenarioTests() {}

    public static void register() {
        for (int n : new int[]{6, 8, 12}) DevMod.add("scenario/roster-" + n, t -> roster(t, n));
        DevMod.add("scenario/citizens-by-objectives", t -> {
            var bots = begin(t, 6, 1);
            t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
            finish(t, bots, Role.CITIZEN);
        });
        DevMod.add("scenario/citizens-by-kills", t -> {
            var bots = begin(t, 6, 1);
            t.run(() -> DevRound.killRole(t.server, Role.ALIEN, bots.get(1).id())); t.ticks(60);
            t.check(t.get(() -> Services.round.phase()) == RoundPhase.ACTIVE, "the round goes on without aliens");
            t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
            finish(t, bots, Role.CITIZEN);
        });
        DevMod.add("scenario/aliens-by-kills", t -> {
            var bots = begin(t, 6, 1);
            t.run(() -> DevRound.killRole(t.server, Role.CITIZEN, bots.get(0).id()));
            finish(t, bots, Role.ALIEN);
        });
        DevMod.add("scenario/aliens-by-timeout", ScenarioTests::timeout);
        DevMod.add("scenario/death", ScenarioTests::death);
        DevMod.add("scenario/stale-payloads", ScenarioTests::stalePayloads);
        DevMod.add("scenario/private-data", ScenarioTests::privateData);
        DevMod.add("scenario/disconnects", ScenarioTests::disconnects);
        DevMod.add("scenario/twenty-rounds", ScenarioTests::twentyRounds);
        // Two boots of one world: "restart/a" dies in the middle of a round, "restart/b" (KEEP=1) checks the clean lobby.
        DevMod.addManual("restart/a", ScenarioTests::interrupt);
        DevMod.addManual("restart/b", ScenarioTests::afterInterrupt);
    }

    // ---- shared steps

    /** Joins n bots, starts with the first `aliens` bots as aliens (0 = natural draw) and waits for control. */
    private static List<Bot> begin(TestCtx t, int n, int aliens) throws InterruptedException {
        t.get(() -> { DevRound.need(Services.round, "round"); DevRound.need(Services.health, "player"); return 0; });
        List<Bot> bots = new ArrayList<>(DevMod.BOTS);
        while (bots.size() < n) bots.add(t.bot("Bot" + bots.size()));
        t.until(600, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        t.ticks(10);
        startRound(t, bots, aliens);
        return bots;
    }

    private static void startRound(TestCtx t, List<Bot> bots, int aliens) throws InterruptedException {
        Set<UUID> ids = new HashSet<>();
        for (int i = 0; i < aliens; i++) ids.add(bots.get(i).id());
        String err = t.get(() -> DevRound.start(t.server, Services.round.host(), aliens == 0 ? null : ids));
        t.check(err == null, "round refused to start: " + err);
        t.until(600, "active phase", () -> Services.round.phase() == RoundPhase.ACTIVE);
        t.check(t.get(() -> Services.round.participants().size()) == bots.size(), "all " + bots.size() + " players are participants");
        if (aliens > 0) t.check(t.get(() -> DevCommands.living(Role.ALIEN).size()) == aliens, "forced roles hold in the active phase");
    }

    private static void finish(TestCtx t, List<Bot> bots, Role winner) throws InterruptedException {
        t.until(5, "results right after the deciding event", () -> Services.round.phase() == RoundPhase.RESULTS);
        checkWinner(t, bots, winner);
        backToLobby(t, bots);
    }

    private static void backToLobby(TestCtx t, List<Bot> bots) throws InterruptedException {
        t.until(360, "lobby about 200 ticks after the result", () -> Services.round.phase() == RoundPhase.LOBBY);
        t.ticks(10);
        t.run(() -> {
            var ship = Services.station.shuttleBounds().inflate(1);
            for (Bot b : bots) if (!b.player.hasDisconnected()) {
                t.check(ship.contains(b.player.position()), b.player.getScoreboardName() + " is back in the shuttle, at " + b.player.position());
                t.check(empty(b.player), b.player.getScoreboardName() + " carries nothing");
                t.check(!Services.round.isGhost(b.id()), "no ghosts in the lobby");
                t.check(!Services.body.isRagdolled(b.id()) && !Services.alien.isTransformed(b.id()) && !Services.alien.isCaptured(b.id()), "no leftover body, form or capture");
            }
            t.check(Services.round.participants().isEmpty(), "participants cleared");
        });
    }

    private static boolean empty(ServerPlayer p) { for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (!p.getInventory().getItem(i).isEmpty()) return false; return true; }

    /** Reads the winner from the per-player win counter, or from an enum with a public winner field in a received payload. */
    private static void checkWinner(TestCtx t, List<Bot> bots, Role want) {
        String seen = t.get(() -> {
            StringBuilder s = new StringBuilder();
            for (Participant p : Services.round.participants()) {
                if (p.stat(Stat.WINS_CITIZEN) > 0) return "CITIZEN";
                if (p.stat(Stat.WINS_ALIEN) > 0) return "ALIEN";
            }
            for (CustomPacketPayload p : bots.get(bots.size() - 1).received(CustomPacketPayload.class))
                walk(p, "", new IdentityHashMap<>(), (path, v) -> { // the latest result wins
                    if (v instanceof Enum<?> e) try { String w = String.valueOf(e.getDeclaringClass().getField("winner").get(e)); s.setLength(0); s.append(w); } catch (ReflectiveOperationException ignored) { }
                });
            return s.toString();
        });
        if (seen.isBlank()) t.log("winner is not machine-readable from here, only the phase was verified");
        else t.check(seen.toUpperCase().contains(want.name()), "winner is " + want + " but clients were told: " + seen);
    }

    private static Map<String, Integer> entities(TestCtx t) {
        return t.get(() -> {
            Map<String, Integer> m = new TreeMap<>();
            for (Entity e : t.level().getAllEntities()) if (!(e instanceof Player)) m.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
            return m;
        });
    }

    // ---- scenarios

    private static void roster(TestCtx t, int n) throws InterruptedException {
        var bots = begin(t, n, 0);
        t.run(() -> {
            int aliens = DevCommands.living(Role.ALIEN).size();
            t.check(aliens == Math.max(1, n / 6), n + " players give " + Math.max(1, n / 6) + " aliens, got " + aliens);
            for (int i = 0; i < n; i++) for (int j = 0; j < i; j++) t.check(bots.get(i).player.distanceTo(bots.get(j).player) > 1, "separate start anchors: " + bots.get(i).player.position() + " " + bots.get(j).player.position());
            for (Bot b : bots) {
                t.check(Room.at(b.player.getX(), b.player.getZ()) == Room.ATRIUM && b.player.getY() < 80, "starts in the Atrium, at " + b.player.position());
                t.check(Services.round.isLiving(b.player), "alive at tick zero");
            }
        });
        t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
        finish(t, bots, Role.CITIZEN);
    }

    private static void timeout(TestCtx t) throws InterruptedException {
        var bots = begin(t, 6, 1);
        int left = t.get(() -> Services.round.remainingTicks());
        t.check(left > 1000, "clock is running, " + left + " ticks left");
        t.run(() -> t.server.tickRateManager().requestGameToSprint(left + 40));
        t.until(left + 100, "timeout", () -> Services.round.phase() != RoundPhase.ACTIVE);
        t.run(() -> t.server.tickRateManager().stopSprinting());
        t.check(t.get(() -> Services.round.phase()) == RoundPhase.RESULTS, "results after the clock runs out");
        checkWinner(t, bots, Role.ALIEN);
        backToLobby(t, bots);
    }

    private static void death(TestCtx t) throws InterruptedException {
        var bots = begin(t, 6, 1);
        Bot v = bots.get(3);
        int[] before = {0};
        boolean gear = t.get(() -> {
            for (String id : new String[]{"wrench", "crowbar", "knife", "mug", "hammer"}) { ItemStack s = Services.items.stack(id); if (!s.isEmpty()) { DevRound.give(v.player, before[0]++, s); if (before[0] == 2) break; } }
            before[0] = looseItems(t); return !empty(v.player);
        });
        t.check(t.get(() -> DevRound.kill(v.player, bots.get(0).id())), "lethal hit landed");
        t.ticks(3);
        t.run(() -> {
            Participant p = Services.round.participant(v.id());
            t.check(p != null && !p.alive, "participant is dead");
            t.check(Services.round.isGhost(v.id()) && !Services.round.isLiving(v.player), "victim is a ghost");
            t.check(Services.round.phase() == RoundPhase.ACTIVE, "round continues");
            t.check(empty(v.player), "slots emptied at death");
            if (gear) t.log("loose items before " + before[0] + " after " + looseItems(t));
            t.check(!DevRound.kill(v.player, bots.get(0).id()), "a ghost cannot be killed again");
        });
        if (gear) t.check(t.get(() -> looseItems(t)) > before[0], "held items fell into the world");
        t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
        finish(t, bots, Role.CITIZEN);
    }

    private static int looseItems(TestCtx t) {
        int n = 0;
        for (Entity e : t.level().getAllEntities()) if (!(e instanceof Player) && BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().matches(".*(prop|item).*")) n++;
        return n;
    }

    private static void twentyRounds(TestCtx t) throws InterruptedException {
        List<Bot> bots = null;
        Map<String, Integer> base = null; long heap = 0; int lastId = -1;
        List<BlockPos> dug = List.of(new BlockPos(3, 63, 3), new BlockPos(-20, 63, 12), new BlockPos(10, 63, -40));
        Map<BlockPos, BlockState> original = t.get(() -> { Map<BlockPos, BlockState> m = new HashMap<>(); for (BlockPos p : dug) { t.level().getChunk(p); m.put(p, t.level().getBlockState(p)); } return m; });
        for (int i = 1; i <= 20; i++) {
            if (bots == null) bots = begin(t, 8, 1); else startRound(t, bots, 1);
            var list = bots;
            t.run(() -> t.server.tickRateManager().requestGameToSprint(100_000));
            int id = t.get(() -> Services.round.roundId());
            t.check(id > lastId, "round ids increase: " + lastId + " then " + id); lastId = id;
            t.run(() -> dug.forEach(p -> t.level().setBlock(p, Blocks.AIR.defaultBlockState(), 2)));
            t.ticks(20);
            Role loser = i % 2 == 0 ? Role.CITIZEN : Role.ALIEN;
            t.run(() -> { if (loser == Role.ALIEN) DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)); else DevRound.killRole(t.server, loser, null); });
            t.until(5, "results of round " + i, () -> Services.round.phase() == RoundPhase.RESULTS);
            backToLobby(t, list);
            t.run(() -> t.server.tickRateManager().stopSprinting());
            // The reset works in time slices, so it may still be busy when the lobby opens.
            t.until(100, "dug blocks restored within 5 s of the lobby, round " + i, () -> { for (BlockPos p : dug) if (t.level().getBlockState(p) != original.get(p)) return false; return true; });
            Map<String, Integer> now = entities(t);
            t.run(() -> list.forEach(Bot::clearInbox)); // recorded packets are ours, not the mod's
            if (i == 2) { base = now; heap = usedHeap(); }
            if (i > 2) t.check(now.equals(base), "same entities after round " + i + ": " + base + " vs " + now);
        }
        long after = usedHeap();
        t.log("entities " + base + ", heap after round 2 " + (heap >> 20) + " MB, after round 20 " + (after >> 20) + " MB");
        t.check(after - heap < 48L << 20, "heap growth over 18 rounds is " + ((after - heap) >> 20) + " MB");
    }

    private static long usedHeap() throws InterruptedException {
        for (int i = 0; i < 3; i++) { System.gc(); Thread.sleep(200); }
        Runtime r = Runtime.getRuntime(); return r.totalMemory() - r.freeMemory();
    }

    private static void disconnects(TestCtx t) throws InterruptedException {
        var bots = begin(t, 12, 2);
        for (int i = 11; i >= 8; i--) { Bot b = bots.get(i); t.run(b::disconnect); }
        t.ticks(5);
        t.check(t.get(() -> Services.round.phase()) == RoundPhase.ACTIVE, "round survives four leavers");
        for (int i = 8; i < 12; i++) { int k = i; t.run(() -> { Participant p = Services.round.participant(bots.get(k).id()); t.check(p == null || !p.alive, "a leaver counts as dead"); }); }
        Bot back = t.bot("Bot9"); t.ticks(5);
        t.check(!t.get(() -> Services.round.isLiving(back.player)), "no respawn through a reconnect");
        t.run(() -> { bots.get(0).disconnect(); bots.get(1).disconnect(); });
        t.ticks(5); t.check(t.get(() -> Services.round.phase()) == RoundPhase.ACTIVE, "the crew plays on when the last alien leaves");
        t.run(() -> DevRound.killRole(t.server, Role.CITIZEN, null)); t.until(5, "nobody left to finish the jobs", () -> Services.round.phase() == RoundPhase.RESULTS);
        t.until(360, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        // Join and leave in every phase, several rounds in a row, with a fixed seed.
        Random r = new Random(7);
        for (int round = 0; round < 4; round++) {
            while (DevMod.BOTS.size() < 8) t.bot("Storm" + round + "_" + DevMod.BOTS.size());
            t.until(400, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
            t.get(() -> DevRound.start(t.server, Services.round.host(), null));
            for (int k = 0; k < 24; k++) {
                if (r.nextBoolean() && DevMod.BOTS.size() > 1) { Bot b = DevMod.BOTS.get(r.nextInt(DevMod.BOTS.size())); t.run(b::disconnect); }
                else if (DevMod.BOTS.size() < 12) t.bot("S" + round + "_" + k);
                t.ticks(1 + r.nextInt(6));
            }
            t.until(200, "round under way or already over", () -> Services.round.phase() == RoundPhase.ACTIVE || Services.round.phase() == RoundPhase.RESULTS || Services.round.phase() == RoundPhase.LOBBY);
            t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
        }
        t.run(() -> { for (Bot b : List.copyOf(DevMod.BOTS)) b.disconnect(); });
        t.until(900, "an empty server returns to the lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        t.check(t.get(() -> Services.round.participants().isEmpty()), "no participants left behind");
    }

    // ---- hostile input

    /** All client-to-server payload types of the mod, decoded from filler bytes so any record shape works. */
    @SuppressWarnings("unchecked")
    private static List<CustomPacketPayload> samples(TestCtx t, int filler) {
        try {
            var f = NetworkRegistry.class.getDeclaredField("PAYLOAD_REGISTRATIONS"); f.setAccessible(true);
            var all = ((Map<ConnectionProtocol, Map<?, PayloadRegistration<?>>>) f.get(null)).get(ConnectionProtocol.PLAY);
            List<CustomPacketPayload> out = new ArrayList<>();
            for (PayloadRegistration<?> r : all.values()) {
                if (!r.id().getNamespace().equals("dontmove") || r.flow().equals(Optional.of(PacketFlow.CLIENTBOUND))) continue;
                byte[] bytes = new byte[4096]; java.util.Arrays.fill(bytes, (byte) filler);
                try { out.add((CustomPacketPayload) r.codec().decode(new RegistryFriendlyByteBuf(Unpooled.wrappedBuffer(bytes), t.server.registryAccess(), ConnectionType.NEOFORGE))); }
                catch (RuntimeException e) { t.log("no sample with filler " + filler + " for " + r.id() + ": " + e); }
            }
            return out;
        } catch (ReflectiveOperationException e) { throw new AssertionError(e); }
    }

    /** Rebuilds a record payload with another round id. Returns null when it carries none. */
    private static CustomPacketPayload withRound(CustomPacketPayload p, int id) {
        if (!p.getClass().isRecord()) return null;
        try {
            RecordComponent[] rc = p.getClass().getRecordComponents(); Object[] v = new Object[rc.length]; Class<?>[] ty = new Class<?>[rc.length]; boolean hit = false;
            for (int i = 0; i < rc.length; i++) {
                ty[i] = rc[i].getType(); rc[i].getAccessor().setAccessible(true); v[i] = rc[i].getAccessor().invoke(p);
                if (ty[i] == int.class && rc[i].getName().toLowerCase().contains("round")) { v[i] = id; hit = true; }
            }
            if (!hit) return null;
            var c = p.getClass().getDeclaredConstructor(ty); c.setAccessible(true);
            return (CustomPacketPayload) c.newInstance(v);
        } catch (ReflectiveOperationException e) { return null; }
    }

    private static String fingerprint() {
        StringBuilder s = new StringBuilder(Services.round.phase() + " " + Services.round.roundId() + " " + Services.tasks.completed());
        for (Participant p : Services.round.participants()) s.append('\n').append(p.name).append(' ').append(p.alive).append(' ').append(p.form).append(' ').append(p.locomotion).append(' ').append(p.health.hp(false)).append(' ').append(p.health.hp(true)).append(' ').append(p.victim).append(' ').append(p.capturedBy);
        for (Bot b : DevMod.BOTS) s.append('\n').append(b.player.getInventory().getItem(0)).append(b.player.getInventory().getItem(1)).append(b.player.getInventory().selected);
        return s.toString();
    }

    private static void stalePayloads(TestCtx t) throws InterruptedException {
        var bots = begin(t, 6, 1);
        t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
        finish(t, bots, Role.CITIZEN);
        startRound(t, bots, 1);
        t.ticks(20);
        int stale = t.get(() -> Services.round.roundId()) - 1, sent = 0;
        List<String> without = new ArrayList<>();
        String before = t.get(ScenarioTests::fingerprint);
        for (int filler : new int[]{0, 1}) for (CustomPacketPayload p : t.get(() -> samples(t, filler))) {
            CustomPacketPayload s = withRound(p, stale);
            if (s == null) { if (filler == 0) without.add(p.type().id().getPath()); continue; }
            for (Bot b : new Bot[]{bots.get(0), bots.get(2)}) t.run(() -> b.send(s));
            t.ticks(2); sent++;
            String now = t.get(ScenarioTests::fingerprint);
            t.check(now.equals(before), "stale " + p.type().id() + " changed the round:\n" + before + "\n->\n" + now);
        }
        t.log(sent + " stale payloads ignored; payloads without a round id: " + without);
        // Anything goes: garbage from living players, the lobby and ghosts must never throw or kick.
        for (int filler : new int[]{0, 1, 2, 3, 7, 63, 127}) for (CustomPacketPayload p : t.get(() -> samples(t, filler)))
            for (Bot b : bots) t.run(() -> { if (!b.player.hasDisconnected()) b.send(p); });
        t.ticks(20);
        for (Bot b : bots) t.check(!t.get(() -> b.player.hasDisconnected()), b.player.getScoreboardName() + " was not kicked by garbage input");
        if (sent == 0) throw new DevMod.Skip("no client payload with a round id is registered yet");
    }

    // ---- secrecy

    /** Encodes and decodes again: what remains is exactly what a modified client could read off the wire. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> T wire(TestCtx t, net.minecraft.network.codec.StreamCodec codec, T value) {
        var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), t.server.registryAccess(), ConnectionType.NEOFORGE);
        try { codec.encode(buf, value); return (T) codec.decode(buf); } finally { buf.release(); }
    }

    private interface Visit { void at(String path, Object value); }

    /** Visits every value inside a payload: records, collections, maps, optionals and arrays. */
    private static void walk(Object o, String path, IdentityHashMap<Object, Boolean> seen, Visit v) {
        if (o == null) return;
        if (o instanceof Collection<?> c) { v.at(path, c); int i = 0; for (Object x : c) walk(x, path + "[" + i++ + "]", seen, v); return; }
        if (o instanceof Map<?, ?> m) { v.at(path, m); for (var e : m.entrySet()) { walk(e.getKey(), path + ".key", seen, v); walk(e.getValue(), path + "[" + e.getKey() + "]", seen, v); } return; }
        if (o instanceof Optional<?> x) { x.ifPresent(y -> walk(y, path, seen, v)); return; }
        if (o instanceof Object[] a) { for (int i = 0; i < a.length; i++) walk(a[i], path + "[" + i + "]", seen, v); return; }
        v.at(path, o);
        if (!o.getClass().isRecord() || seen.put(o, true) != null) return;
        for (RecordComponent c : o.getClass().getRecordComponents())
            try { c.getAccessor().setAccessible(true); walk(c.getAccessor().invoke(o), path + "." + c.getName(), seen, v); } catch (ReflectiveOperationException ignored) { }
    }

    /** Reads everything one innocent citizen receives during play and looks for things only others may know. */
    private static void privateData(TestCtx t) throws InterruptedException {
        t.get(() -> { DevRound.need(Services.round, "round"); return 0; });
        List<Bot> join = new ArrayList<>();
        for (int i = 0; i < 7; i++) join.add(t.bot("Bot" + i));
        t.ticks(10); t.run(() -> join.forEach(Bot::clearInbox));
        var bots = begin(t, 7, 2);
        Bot alien = bots.get(0), armed = bots.get(3), spy = bots.get(4);
        String[] hidden = {""};
        t.run(() -> {
            List<ItemStack> st = new ArrayList<>();
            for (String id : new String[]{"desert_eagle", "pistol", "shotgun", "taser", "knife", "crowbar", "wrench"}) { ItemStack s = Services.items.stack(id); if (!s.isEmpty() && st.size() < 2) st.add(s); }
            if (st.size() == 2) {
                hidden[0] = BuiltInRegistries.ITEM.getKey(st.get(1).getItem()).toString();
                armed.player.getInventory().setItem(1, st.get(1)); DevRound.give(armed.player, 0, st.get(0));
            }
            DevRound.tp(armed.player, spy.player.getX() + 2, spy.player.getY(), spy.player.getZ(), 0, 0);
            DevRound.tp(alien.player, spy.player.getX() - 2, spy.player.getY(), spy.player.getZ(), 0, 0);
        });
        t.ticks(100);
        List<String> leaks = new ArrayList<>();
        Map<String, Integer> types = new TreeMap<>();
        t.run(() -> {
            t.check(Services.round.phase() == RoundPhase.ACTIVE, "still active");
            Set<UUID> aliens = new HashSet<>(DevCommands.living(Role.ALIEN));
            for (CustomPacketPayload p : spy.received(CustomPacketPayload.class)) {
                String id = p.type().id().toString();
                if (!id.startsWith("dontmove:")) continue;
                p = wire(t, NetworkRegistry.getCodec(p.type().id(), ConnectionProtocol.PLAY, PacketFlow.CLIENTBOUND), p);
                types.merge(id, 1, Integer::sum);
                if (!p.getClass().isRecord()) t.log("not a record, cannot inspect: " + id);
                walk(p, id, new IdentityHashMap<>(), (path, v) -> {
                    String leaf = path.substring(path.lastIndexOf('.') + 1).toLowerCase();
                    boolean blank = v instanceof Collection<?> c && c.isEmpty() || v instanceof Map<?, ?> m && m.isEmpty() || v instanceof Number n && n.intValue() <= 0 || "".equals(v);
                    if (v == Role.ALIEN || "ALIEN".equalsIgnoreCase(String.valueOf(v))) leaks.add(path + " = ALIEN");
                    else if (leaf.contains("alien") && !blank && v != Boolean.FALSE) leaks.add(path + " = " + v);
                    else if (leaf.matches(".*(ammo|rounds|shells).*") && v instanceof Number && !blank && empty(spy.player)) leaks.add(path + " = " + v + " (citizen holds no gun)");
                    else if (leaf.matches(".*(solution|answer|secret|sequence|clue|formula|code|manifest).*") && !blank) leaks.add(path + " = " + v + " (puzzle data without being at the station)");
                    else if (leaf.contains("role") && v instanceof Map<?, ?> m) leaks.add(path + " lists roles " + m);
                });
            }
            for (var e : spy.received(ClientboundSetEquipmentPacket.class)) if (e.getEntity() != spy.player.getId()) for (var s : wire(t, ClientboundSetEquipmentPacket.STREAM_CODEC, e).getSlots()) {
                ItemStack st = s.getSecond();
                if (!hidden[0].isEmpty() && e.getEntity() == armed.player.getId() && BuiltInRegistries.ITEM.getKey(st.getItem()).toString().equals(hidden[0])) leaks.add("equipment packet shows the hidden slot: " + st);
                if (!st.isEmpty() && st.getComponentsPatch().toString().matches("(?i).*ammo\\s*=\\s*[0-9].*")) leaks.add("equipment packet carries ammunition: " + st.getComponentsPatch());
            }
            for (var s : spy.received(ClientboundContainerSetSlotPacket.class)) if (!s.getItem().isEmpty() && empty(spy.player)) leaks.add("slot packet for someone else's item: " + s.getItem());
            for (UUID a : aliens) if (a.equals(spy.id())) throw new AssertionError("spy must be a citizen");
        });
        t.log("inspected " + types);
        if (hidden[0].isEmpty()) t.log("item module inert: hidden slot and ammunition not exercised");
        t.check(leaks.isEmpty(), leaks.size() + " leaks to a citizen: " + String.join("; ", new HashSet<>(leaks)));
        if (types.isEmpty()) throw new DevMod.Skip("the mod sent no payloads to inspect yet");
        t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
        finish(t, bots, Role.CITIZEN);
    }

    // ---- interrupted server

    private static Path marker(TestCtx t) { return t.server.getServerDirectory().resolve("dm-interrupted.marker"); }

    private static void interrupt(TestCtx t) throws Exception {
        begin(t, 6, 1);
        t.ticks(40);
        t.run(() -> t.server.saveEverything(false, true, true));
        Files.writeString(marker(t), "round " + t.get(() -> Services.round.roundId()));
        DontMove.LOG.info("[DMTEST] PASS restart/a (process killed during an active round, now run restart/b with KEEP=1)");
        DontMove.LOG.info("[DMTEST] SUITE PASS passed=1 skipped=0 failed=0 []");
        Thread.sleep(500);
        Runtime.getRuntime().halt(0);
    }

    private static void afterInterrupt(TestCtx t) throws Exception {
        if (!Files.exists(marker(t))) throw new DevMod.Skip("run restart/a first, then this one with KEEP=1");
        Files.delete(marker(t));
        t.check(t.get(() -> Services.round.phase()) == RoundPhase.LOBBY, "clean lobby after the interruption");
        t.check(t.get(() -> Services.round.participants().isEmpty()), "no participants restored");
        Bot b = t.bot("Bot2"); t.ticks(20);
        t.run(() -> {
            t.check(Services.station.shuttleBounds().inflate(1).contains(b.player.position()), "a returning player starts in the shuttle, at " + b.player.position());
            t.check(empty(b.player), "no match item survives");
            for (Entity e : t.level().getEntities((Entity) null, new net.minecraft.world.phys.AABB(-60, 60, -60, 60, 90, 60), e -> !(e instanceof Player)))
                t.check(!BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().matches(".*(corpse|body|prop).*"), "stale round entity: " + e);
        });
        t.run(b::disconnect); t.ticks(5);
        var bots = begin(t, 6, 1);
        t.run(() -> DevRound.completeObjectives(DevCommands.living(Role.CITIZEN)));
        finish(t, bots, Role.CITIZEN);
    }
}
