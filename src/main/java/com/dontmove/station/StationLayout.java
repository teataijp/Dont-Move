package com.dontmove.station;

import com.dontmove.DontMove;
import com.dontmove.api.StationService;
import com.dontmove.core.Layout;
import com.dontmove.core.Room;
import com.dontmove.station.deck.Deck;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** The station service: fixed anchors, vents, the crane and the reset. */
final class StationLayout implements StationService {
    private static final long BUDGET = 6_000_000, MOVE_BUDGET = 25_000_000;
    private final ArrayDeque<Long> dirty = new ArrayDeque<>();
    private List<Anchor> spawns, weapons, props, tasks, lobby; private volatile List<Vent> vents; private boolean moving;
    /** The crane's load first, then the carriages of the map in play. */
    private final CraneLoad[] movers = new CraneLoad[1 + com.dontmove.station.deck.Tram.LINES];

    private synchronized void load() {
        if (vents != null) return; Deck d = Deck.get();
        spawns = anchors(d.spawns); weapons = anchors(d.weapons); props = anchors(d.props); tasks = anchors(d.tasks);
        List<Anchor> l = new ArrayList<>();
        for (int i = 0; i < 12; i++) { double a = Math.PI * i / 6; l.add(new Anchor("lobby" + i, Room.ATRIUM, new Vec3(Math.sin(a) * 5 + .5, StationTemplate.SHUTTLE_FLOOR + 1, StationTemplate.SHUTTLE_Z - Math.cos(a) * 5 + .5), i * 30 + 180)); }
        lobby = List.copyOf(l);
        vents = d.vents.stream().map(v -> new Vent(v.index(), v.room(), new BlockPos(v.x(), v.y(), v.z()), new Vec3(v.x() + .5, Deck.F, v.z() + .5))).toList();
    }
    private static List<Anchor> anchors(List<Deck.Mark> m) { return m.stream().map(a -> new Anchor(a.name(), a.room(), new Vec3(a.x(), a.y(), a.z()), a.yaw())).toList(); }

    @Override public boolean isStation(Level level) {
        if (level instanceof ServerLevel s) return s.getChunkSource().getGenerator() instanceof StationChunkGenerator;
        return level != null && level.dimensionTypeRegistration().is(DontMove.id("orbit"));
    }
    @Override public List<Anchor> spawnAnchors() { load(); return spawns; }
    @Override public List<Anchor> lobbyAnchors() { load(); return lobby; }
    @Override public List<Anchor> weaponAnchors() { load(); return weapons; }
    @Override public List<Anchor> propAnchors() { load(); return props; }
    @Override public List<Anchor> taskAnchors() { load(); return tasks; }
    @Override public List<Vent> vents() { load(); return vents; }

    void started(ServerLevel l) {
        if (!isStation(l)) return;
        for (long k : StationTemplate.get().area()) l.setChunkForced(ChunkPos.getX(k), ChunkPos.getZ(k), true);
        MachineClock.restart(l);
    }
    void stopped() { dirty.clear(); java.util.Arrays.fill(movers, null); moving = false; vents = null; Layout.use(Layout.WHEEL); }

    /** The station is taken down and put up again block by block outside the shuttle's windows, a few seconds of work spread over ticks. */
    @Override public void use(ServerLevel l, Layout map) {
        if (!isStation(l)) return;
        synchronized (this) { Layout.use(map); vents = null; }
        moving = true; reset(l);
    }
    @Override public boolean rebuilding() { return !dirty.isEmpty(); }

    void tick(ServerLevel l) {
        if (!dirty.isEmpty()) restore(l, com.dontmove.api.Services.round.phase() == com.dontmove.core.RoundPhase.ACTIVE ? Long.MAX_VALUE : moving ? MOVE_BUDGET : BUDGET); else moving = false;
        if (l.getGameTime() % 20 == 0) crane(l);
        Hazards.tick(l);
        for (CraneLoad crane : movers) if (crane != null) for (var p : l.players()) if (p.getY() > 69.9 && p.getY() < 70.6 && Math.abs(p.getX() - crane.getX()) < 2 && Math.abs(p.getZ() - crane.getZ()) < 2)
            ((com.dontmove.station.mixin.FloatingTicks) p.connection).dontmove$setAboveGroundTicks(0);
    }
    private void crane(ServerLevel l) {
        for (int i = 0; i < movers.length; i++) {
            CraneLoad m = movers[i]; if (i > 0 && !com.dontmove.station.deck.Tram.runs()) { if (m != null) m.discard(); movers[i] = null; continue; }
            if (m != null && !m.isRemoved() && m.level() == l) continue;
            long c = MachineClock.now(l); m = new CraneLoad(StationModule.CRANE.get(), l).line(i - 1); m.place(c);
            if (l.isLoaded(m.blockPosition()) && l.isPositionEntityTicking(m.blockPosition())) { movers[i] = m; l.addFreshEntity(m); }
        }
    }

    /** Queues every authored chunk for comparison and restarts the machines. Finishes within a few ticks, at the latest on the first active tick. */
    @Override public void reset(ServerLevel l) {
        if (!isStation(l)) return;
        dirty.clear(); dirty.addAll(StationTemplate.get().area());
        Hazards.clear(); MachineClock.restart(l);
        for (Entity e : l.getEntities(StationModule.CRANE.get(), e -> !java.util.Arrays.asList(movers).contains(e))) e.discard();
        restore(l, BUDGET);
    }

    private void restore(ServerLevel l, long budget) {
        long end = System.nanoTime() + Math.min(budget, Long.MAX_VALUE / 4); BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(); BlockState air = Blocks.AIR.defaultBlockState();
        do {
            Long k = dirty.poll(); if (k == null) return;
            BlockState[] want = StationTemplate.get().chunk(ChunkPos.getX(k), ChunkPos.getZ(k)); 
            LevelChunk c = l.getChunk(ChunkPos.getX(k), ChunkPos.getZ(k)); int bx = c.getPos().getMinBlockX(), bz = c.getPos().getMinBlockZ();
            for (int s = 0; s < c.getSectionsCount(); s++) {
                LevelChunkSection sec = c.getSection(s); int y0 = c.getSectionYFromSectionIndex(s) << 4; if (y0 < 0 || y0 + 16 > StationTemplate.HEIGHT) continue;
                boolean empty = sec.hasOnlyAir(); if (empty && want == null) continue;
                for (int y = 0; y < 16; y++) for (int i = 0; i < 256; i++) {
                    BlockState w = want == null ? null : want[(y0 + y) << 8 | i]; if (w == null) w = air;
                    if (empty ? w.isAir() : sec.getBlockState(i & 15, y, i >> 4) == w) continue;
                    l.setBlock(p.set(bx + (i & 15), y0 + y, bz + (i >> 4)), w, 18);
                }
            }
        } while (System.nanoTime() < end);
    }
}
