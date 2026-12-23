package com.dontmove.dev;

import com.dontmove.api.*;
import com.dontmove.core.Layout;
import com.dontmove.core.RagdollCause;
import com.dontmove.core.RoundPhase;
import com.dontmove.station.*;
import com.dontmove.station.deck.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** T19 in the real world plus vents, reset, hazards, crane and cost. */
public final class StationTests {
    private static final Set<String> HITS = new LinkedHashSet<>(), THROWN = new LinkedHashSet<>();
    private static volatile RoundPhase phase = RoundPhase.ACTIVE;

    public static void register() {
        both("deck", StationTests::deck); both("vents", StationTests::vents); both("reset", StationTests::reset); both("hazards", StationTests::hazards); both("moving", StationTests::moving);
        DevMod.add("station/choice", StationTests::choice);
        DevMod.add("station/cost", StationTests::cost);
    }

    private static void both(String n, DevMod.Test b) { DevMod.add("station/" + n, b); DevMod.add("ship/" + n, onShip(b)); DevMod.add("prime/" + n, onPrime(b)); DevMod.add("nova/" + n, on(Layout.NOVA, b)); }
    /** Runs a fixture on Asterion II and puts the first map back afterwards. */
    static DevMod.Test onShip(DevMod.Test b) { return on(Layout.SHIP, b); }
    static DevMod.Test onPrime(DevMod.Test b) { return on(Layout.PRIME, b); }
    private static DevMod.Test on(Layout map, DevMod.Test b) { return t -> { use(t, map); try { b.run(t); } finally { use(t, Layout.WHEEL); } }; }
    static int use(TestCtx t, Layout map) throws InterruptedException {
        loaded(t); if (t.get(() -> Layout.now() == map)) return 0;
        t.run(() -> Services.station.use(t.level(), map)); int n = 0; while (t.get(() -> Services.station.rebuilding()) && n < 1200) { t.ticks(1); n++; }
        t.check(n < 1200, "the other map never finished"); return n;
    }

    /** The host picks the other map in the lobby: the whole station is exchanged, clients are told, and a round played there starts on finished ground. */
    private static void choice(TestCtx t) throws Exception {
        loaded(t); Bot host = t.bot("Host"), guest = t.bot("Guest"), third = t.bot("Third"); t.ticks(5);
        t.check(t.get(() -> Layout.now() == Layout.WHEEL && differences(t.level()) == 0), "the first map stands by default");
        t.run(() -> { guest.clearInbox(); guest.send(new com.dontmove.round.RoundNet.Action(Services.round.roundId(), com.dontmove.round.RoundNet.Op.SET, "MAP", 1)); }); t.ticks(3);
        t.check(t.get(() -> Layout.now() == Layout.WHEEL), "guests cannot change the map");
        long t0 = System.nanoTime(); t.run(() -> host.send(new com.dontmove.round.RoundNet.Action(Services.round.roundId(), com.dontmove.round.RoundNet.Op.SET, "MAP", 1)));
        t.check(t.get(() -> Layout.now() == Layout.SHIP && Services.station.rebuilding()), "the host's choice starts the exchange");
        t.check(t.get(() -> guest.received(com.dontmove.station.MachineClock.Epoch.class).stream().anyMatch(e -> e.map() == 1)), "everyone is told which map stands");
        // starting right away has to wait for the last block
        t.check(t.get(() -> Services.round.start(t.server, host.id())) == null, "start");
        t.until(1200, "reveal", () -> Services.round.phase() == RoundPhase.REVEAL); t.log("exchange took " + (System.nanoTime() - t0) / 1_000_000 + " ms");
        int left = t.get(() -> differences(t.level())), old = t.get(() -> leftovers(t.level())); t.log(left + " blocks differ, " + old + " left over"); t.check(left < 40 && old == 0, "the ship is complete and nothing of the wheel is left: " + left + ", " + old);
        t.until(400, "active", () -> Services.round.phase() == RoundPhase.ACTIVE); t.ticks(20);
        for (Bot b : List.of(host, guest, third)) t.check(t.get(() -> b.player.getY() == 64 && Layout.SHIP.zone(b.player.getX(), b.player.getZ()) != null), "standing aboard the ship at " + b.player.position());
        t.run(() -> { for (Bot b : List.of(host, guest, third)) Services.round.onDeath(b.player, Hit.of(1, com.dontmove.core.DamageKind.DEV, null)); });
        t.until(500, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY); t.ticks(5);
        t.run(() -> host.send(new com.dontmove.round.RoundNet.Action(Services.round.roundId(), com.dontmove.round.RoundNet.Op.RESET, "", 0))); t.ticks(2);
        t.check(t.get(() -> Layout.now() == Layout.SHIP), "default values do not swap the map");
        t.run(() -> host.send(new com.dontmove.round.RoundNet.Action(Services.round.roundId(), com.dontmove.round.RoundNet.Op.SET, "MAP", 0)));
        t.until(1200, "wheel again", () -> !Services.station.rebuilding()); t.run(() -> host.send(new com.dontmove.round.RoundNet.Action(Services.round.roundId(), com.dontmove.round.RoundNet.Op.SET, "MAP", 3)));
        t.until(1200, "the fourth map", () -> !Services.station.rebuilding()); t.check(t.get(() -> Layout.now() == Layout.NOVA && differences(t.level()) == 0 && leftovers(t.level()) == 0), "the fourth map stands complete");
        t.run(() -> host.send(new com.dontmove.round.RoundNet.Action(Services.round.roundId(), com.dontmove.round.RoundNet.Op.SET, "MAP", 2)));
        long t1 = System.nanoTime(); t.until(1200, "the third map", () -> !Services.station.rebuilding()); t.log("third map took " + (System.nanoTime() - t1) / 1_000_000 + " ms");
        t.check(t.get(() -> Layout.now() == Layout.PRIME && differences(t.level()) == 0 && leftovers(t.level()) == 0), "the third map stands complete");
        t.run(() -> host.send(new com.dontmove.round.RoundNet.Action(Services.round.roundId(), com.dontmove.round.RoundNet.Op.SET, "MAP", 0)));
        t.until(1200, "wheel once more", () -> !Services.station.rebuilding());
        t.check(t.get(() -> Layout.now() == Layout.WHEEL && differences(t.level()) == 0 && leftovers(t.level()) == 0), "and back without a trace");
    }
    /** Blocks in deck chunks the current map does not use at all. */
    private static int leftovers(ServerLevel l) {
        int n = 0; for (long k : StationTemplate.get().area()) { if (StationTemplate.get().chunk(ChunkPos.getX(k), ChunkPos.getZ(k)) != null) continue; for (var s : l.getChunk(ChunkPos.getX(k), ChunkPos.getZ(k)).getSections()) if (!s.hasOnlyAir()) n++; }
        return n;
    }

    private static void loaded(TestCtx t) throws InterruptedException {
        t.until(900, "deck chunks", () -> { int r = Layout.now().index > 1 ? 8 : 5; for (int x = -r; x < r; x++) for (int z = -r; z < r; z++) if (!t.level().hasChunk(x, z)) return false; return true; });
        t.ticks(40);
    }
    private static int block(ServerLevel l, int x, int y, int z) { return l.getBrightness(LightLayer.BLOCK, new BlockPos(x, y, z)); }

    private static void deck(TestCtx t) throws Exception {
        loaded(t);
        Audit a = t.get(() -> {
            ServerLevel l = t.level(); Map<BlockState, double[][]> memo = new IdentityHashMap<>(); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            return new Audit(Deck.get(), (x, y, z) -> memo.computeIfAbsent(l.getBlockState(p.set(x, y, z)), s -> s.getCollisionShape(l, p).toAabbs().stream().map(b -> new double[]{b.minX * 16, b.minY * 16, b.minZ * 16, b.maxX * 16, b.maxY * 16, b.maxZ * 16}).toArray(double[][]::new)), (x, y, z) -> block(l, x, y, z)).run();
        });
        a.info.forEach(t::log); a.bad.stream().limit(30).forEach(s -> t.log("VIOLATION " + s)); t.check(a.bad.isEmpty(), a.bad.size() + " layout violations in the live world");
        t.check(t.get(() -> Services.station.vents().size()) == Deck.get().vents.size() && Services.station.spawnAnchors().size() >= 12 && Services.station.weaponAnchors().size() >= 40 && Services.station.propAnchors().size() >= 150, "service data");
    }

    private static void vents(TestCtx t) throws Exception {
        loaded(t);
        t.run(() -> {
            ServerLevel l = t.level(); int n = 0; for (BlockPos p : BlockPos.betweenClosed(-112, 60, -96, 112, 90, 132)) if (l.getBlockState(p).getBlock() instanceof VentGrateBlock) n++;
            t.check(n == Deck.get().vents.size(), "vent grates in the world: " + n);
            for (StationService.Vent v : Services.station.vents()) {
                BlockState s = l.getBlockState(v.grate()); t.check(s.getBlock() instanceof VentGrateBlock, "grate at " + v); l.setBlock(v.grate(), s.setValue(VentGrateBlock.OPEN, true), 3);
                AABB shaft = new AABB(v.grate()).inflate(.95, 0, .95); t.check(l.noCollision(shaft), "open vent still blocks " + v.room());
                l.setBlock(v.grate(), s, 3); t.check(!l.noCollision(new AABB(v.grate().east()).deflate(.1)), "closed vent lets through " + v.room());
            }
        });
    }

    private static int differences(ServerLevel l) {
        int n = 0; for (long k : StationTemplate.get().chunkKeys()) { BlockState[] w = StationTemplate.get().chunk(ChunkPos.getX(k), ChunkPos.getZ(k)); var c = l.getChunk(ChunkPos.getX(k), ChunkPos.getZ(k)); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            for (int i = 0; i < w.length; i++) { BlockState s = w[i] == null ? Blocks.AIR.defaultBlockState() : w[i]; if (c.getBlockState(p.set(c.getPos().getMinBlockX() + (i & 15), i >> 8, c.getPos().getMinBlockZ() + (i >> 4 & 15))) != s) n++; } }
        return n;
    }
    private static void reset(TestCtx t) throws Exception {
        loaded(t); int before = t.get(() -> differences(t.level())); t.check(before == 0, "fresh world differs from the template in " + before + " blocks");
        t.run(() -> {
            Random r = new Random(4); ServerLevel l = t.level();
            for (int i = 0; i < 3000; i++) l.setBlock(new BlockPos(r.nextInt(108) - 54, 60 + r.nextInt(26), r.nextInt(108) - 54), i % 3 == 0 ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
            t.check(differences(l) > 1000, "vandalism applied");
        });
        long[] worst = {0}; t.run(() -> { long a = System.nanoTime(); Services.station.reset(t.level()); worst[0] = System.nanoTime() - a; });
        int ticks = 0; while (t.get(() -> differences(t.level())) > 0 && ticks < 200) { t.ticks(1); ticks++; }
        t.log("first slice " + worst[0] / 1000 + " us, complete after " + ticks + " ticks"); t.check(ticks < 200, "restored");
        t.run(() -> { long a = System.nanoTime(); Services.station.reset(t.level()); t.log("clean pass slice " + (System.nanoTime() - a) / 1000 + " us"); });
        t.until(60, "crane present once", () -> t.level().getEntities(StationModule.CRANE.get(), e -> true).size() == 1 + com.dontmove.station.deck.Tram.lines());
        t.check(t.get(() -> { StationTemplate w = StationTemplate.get(); for (long k : w.chunkKeys()) { BlockState[] c = w.chunk(ChunkPos.getX(k), ChunkPos.getZ(k)); int bx = ChunkPos.getX(k) << 4, bz = ChunkPos.getZ(k) << 4; for (int i = 0; i < c.length; i++) if (c[i] != null && c[i].hasBlockEntity() && t.level().getBlockEntity(new BlockPos(bx + (i & 15), i >> 8, bz + (i >> 4 & 15))) == null) return false; } return true; }), "machine hosts restored");
    }

    /** Swaps in a round that is always live and records hazard effects. Returns the undo. */
    private static Runnable live() {
        RoundService r = Services.round; HealthService h = Services.health; BodyService b = Services.body; HITS.clear(); THROWN.clear(); phase = RoundPhase.ACTIVE;
        Services.round = new RoundService() { @Override public RoundPhase phase() { return phase; } @Override public boolean isLiving(ServerPlayer p) { return true; } };
        Services.health = new HealthService() { @Override public boolean hurt(ServerPlayer v, Hit hit) { HITS.add(v.getScoreboardName() + ":" + hit.kind()); return true; } };
        Services.body = new BodyService() { @Override public boolean ragdoll(ServerPlayer p, RagdollCause c, Vec3 v, int lock, UUID s) { THROWN.add(p.getScoreboardName()); return true; } };
        return () -> { Services.round = r; Services.health = h; Services.body = b; };
    }

    private static void hazards(TestCtx t) throws Exception {
        loaded(t); Runnable undo = live();
        try {
            List<Bot> bots = new ArrayList<>(); List<Hazard> hs = Deck.get().hazards; t.log(hs.size() + " hazards");
            for (int i = 0; i < hs.size(); i++) bots.add(t.bot("H" + i));
            phase = RoundPhase.LOBBY;
            Runnable place = () -> { for (int i = 0; i < hs.size(); i++) { Hazard h = hs.get(i); bots.get(i).physics = false; double x = h.cx() + (h.kind == Hazard.Kind.VANES ? 3.2 : 0); bots.get(i).player.teleportTo(x, h.kind == Hazard.Kind.CRUSHER ? h.y0 + .05 : h.y0 + .02, h.cz()); } };
            for (int i = 0; i < 21; i++) { t.run(place); t.ticks(10); }
            t.check(HITS.isEmpty() && THROWN.isEmpty(), "hazards act in the lobby " + HITS + THROWN);
            phase = RoundPhase.ACTIVE; for (int i = 0; i < 260; i++) { t.run(place); t.ticks(1); }
            for (int i = 0; i < hs.size(); i++) { int k = i; boolean hit = HITS.stream().anyMatch(s -> s.startsWith("H" + k + ":")), flung = THROWN.contains("H" + k); t.log(hs.get(i).name + " hurt=" + hit + " ragdoll=" + flung); t.check(hs.get(i).damage == 0 || hit, hs.get(i).name + " never hurt"); t.check(hs.get(i).kind == Hazard.Kind.HEAT || flung, hs.get(i).name + " never threw"); }
        } finally { undo.run(); }
    }

    /** Three free belt cells in a row, so there is a distance to be carried. */
    private static boolean run(ServerLevel l, BlockPos p) {
        var f = l.getBlockState(p).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING);
        for (int i = 0; i < 3; i++) { BlockPos q = p.relative(f, i); if (!l.getBlockState(q).is(StationBlocks.block("conveyor")) || !l.getBlockState(q.above()).getCollisionShape(l, q.above()).isEmpty()) return false; }
        return true;
    }
    private static void moving(TestCtx t) throws Exception {
        loaded(t); Bot belt = t.bot("Belt");
        BlockPos b = t.get(() -> { BlockPos last = null; for (BlockPos p : BlockPos.betweenClosed(-112, 64, -96, 112, 64, 132)) if (t.level().getBlockState(p).is(StationBlocks.block("conveyor")) && run(t.level(), p) && (last == null || p.getX() > last.getX())) last = p.immutable(); return last; });
        t.run(() -> belt.player.teleportTo(b.getX() + .5, 64.9, b.getZ() + .5)); t.ticks(4); Vec3 a = t.get(() -> belt.player.position());
        // the same move-then-friction step a real client runs for its own player
        t.run(() -> { belt.physics = false; var p = belt.player; p.setDeltaMovement(Vec3.ZERO); for (int i = 0; i < 20; i++) { Vec3 v = p.getDeltaMovement(); p.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(v.x, -.08, v.z)); p.setDeltaMovement(p.getDeltaMovement().multiply(.546, 0, .546)); } });
        double moved = t.get(() -> belt.player.position().distanceTo(a)); t.log("belt carried " + moved); t.check(moved > 1.5, "conveyor does not carry");
        for (int line = -1; line < com.dontmove.station.deck.Tram.lines(); line++) ride(t, line);
    }
    /** The crane's load (-1) and the carriages carry whoever stands on them through a whole trip. */
    private static void ride(TestCtx t, int line) throws Exception {
        t.until(200, "crane", () -> t.level().getEntities(StationModule.CRANE.get(), e -> e.line() == line).size() == 1); var crane = t.get(() -> t.level().getEntities(StationModule.CRANE.get(), e -> e.line() == line).get(0));
        if (line >= 0 && com.dontmove.station.deck.Tram.closed()) { // scenery: it moves, and its roof leaves no room to stand under the ducts
            Vec3 a = t.get(crane::position); double most = 0; for (int i = 0; i < 95; i++) { t.ticks(10); most = Math.max(most, t.get(() -> crane.position().distanceTo(a))); }
            t.log("closed carriage travelled " + most); t.check(most > 20 && t.get(() -> crane.getBoundingBox().getYsize()) > 3.9, "closed carriage"); return;
        }
        // players are carried by their own client with this same code; a stand-in body exercises it on the server
        var rider = t.get(() -> { var a2 = new net.minecraft.world.entity.decoration.ArmorStand(t.level(), crane.getX(), 70.05, crane.getZ()); t.level().addFreshEntity(a2); return a2; }); t.ticks(3); Vec3 from = t.get(crane::position); double far = 0;
        for (int i = 0; i < (line < 0 ? 26 : 95); i++) { t.ticks(10); far = Math.max(far, t.get(() -> crane.position().distanceTo(from))); double off = t.get(() -> Math.hypot(rider.getX() - crane.getX(), rider.getZ() - crane.getZ())); t.check(off < .3 && t.get(() -> rider.getY()) > 69.9, "rider fell off by " + off); }
        t.run(rider::discard); t.log("line " + line + " travelled " + far); t.check(far > (line < 0 ? 6 : 50), "crane did not move");
    }

    private static void cost(TestCtx t) throws Exception {
        loaded(t); Runnable undo = live();
        try {
            for (int i = 0; i < 12; i++) { Bot b = t.bot("C" + i); Hazard h = Deck.get().hazards.get(i % Deck.get().hazards.size()); t.run(() -> { b.physics = false; b.player.teleportTo(h.cx() + 1, 64, h.cz() + 1); }); }
            t.ticks(100); long sum = 0, max = 0; for (int i = 0; i < 200; i++) { t.ticks(1); long n = Hazards.lastNanos; sum += n; max = Math.max(max, n); }
            t.log("hazard tick mean " + sum / 200_000 + " us, max " + max / 1000 + " us with 12 players"); t.check(sum / 200 < 500_000, "hazards too slow");
        } finally { undo.run(); }
    }
}
