package com.dontmove.task;

import com.dontmove.DontMove;
import com.dontmove.api.*;
import com.dontmove.core.NoiseKind;
import com.dontmove.core.Room;
import com.dontmove.core.RoundPhase;
import com.dontmove.task.logic.Roll;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** Server owner of the round's jobs: fixtures, validation, private displays and the one-way commit. */
public final class TaskManager implements TaskService {
    private static final TicketType<ChunkPos> TICKET = TicketType.create("dontmove_task", Comparator.comparingLong(ChunkPos::toLong));
    private static final double REACH = 4.5;

    private ServerLevel level;
    private List<Job> jobs = List.of();
    private final List<Vec3> placed = new ArrayList<>();
    private int completed, clock;
    private List<TaskNet.View> lastViews = List.of();
    private final Set<ChunkPos> tickets = new HashSet<>();
    /** What each person is currently reading: player, then entity id. */
    private final Map<UUID, Map<Integer, CompoundTag>> reading = new HashMap<>();
    private final Map<UUID, Integer> lastUse = new HashMap<>(), lastWork = new HashMap<>(), lastNoise = new HashMap<>();
    private final Map<UUID, int[]> padRate = new HashMap<>();

    ServerLevel level() { return level; }
    public List<Job> jobs() { return jobs; }
    @Override public int completed() { return completed; }
    @Override public int total() { return jobs.size(); }

    @Override public void beginRound(ServerLevel level, long seed, int count) {
        Roll.Result roll = Roll.roll(seed, count);
        begin(level, seed, roll.jobs(), roll.cleaning());
    }

    /** Also used by fixtures to stage particular jobs. */
    public void begin(ServerLevel level, long seed, List<Integer> numbers, Room cleaning) {
        clear(level);
        this.level = level;
        List<Job> list = new ArrayList<>();
        placed.clear();
        // Cleaning goes last: it has to find floor that nothing else uses.
        List<Integer> order = new ArrayList<>(numbers);
        order.sort(Comparator.comparing(n -> n == 14));
        for (int n : order) {
            Job j = Jobs.create(this, n, new Random(seed * 0x9E3779B97F4A7C15L + n * 7919L), cleaning);
            for (Fix f : j.fixes) placed.add(f.pos);
            list.add(j);
        }
        list.sort(Comparator.comparingInt(j -> numbers.indexOf(j.number)));
        jobs = List.copyOf(list);
        for (Job j : jobs) for (Fix f : j.fixes) {
            ChunkPos c = new ChunkPos(net.minecraft.core.BlockPos.containing(f.pos));
            if (tickets.add(c)) { level.getChunkSource().addRegionTicket(TICKET, c, 2, c); level.getChunk(c.x, c.z); }
            spawn(f);
        }
        publish();
    }

    private void spawn(Fix f) {
        f.entity = TaskFixture.create(level, f, f.job.room.color);
        level.addFreshEntity(f.entity);
    }

    @Override public void clear(ServerLevel lvl) {
        for (Job j : jobs) {
            for (Job.Seat s : j.seats) s.who = null;
            j.discard();
            for (Fix f : j.fixes) if (f.entity != null) { f.entity.discard(); f.entity = null; }
        }
        ServerLevel l = level != null ? level : lvl;
        if (l != null) {
            for (ChunkPos c : tickets) l.getChunkSource().removeRegionTicket(TICKET, c, 2, c);
            for (var e : reading.entrySet()) {
                ServerPlayer p = l.getServer().getPlayerList().getPlayer(e.getKey());
                if (p != null) for (int id : e.getValue().keySet()) Net.to(p, new TaskNet.Clue(id, new CompoundTag()));
            }
        }
        boolean had = !jobs.isEmpty();
        jobs = List.of(); completed = 0;
        tickets.clear(); reading.clear(); lastUse.clear(); lastWork.clear(); lastNoise.clear(); padRate.clear();
        if (l != null && had) publish();
    }

    void forget() { jobs = List.of(); level = null; completed = 0; lastViews = List.of(); tickets.clear(); reading.clear(); lastUse.clear(); lastWork.clear(); lastNoise.clear(); padRate.clear(); }

    @Override public void releaseAll(UUID id) { for (Job j : jobs) j.release(id); }

    /** Alive in an active round, in human form and in control of their own body. */
    public static boolean able(ServerPlayer p) {
        UUID id = p.getUUID();
        return Services.round.isLiving(p) && !Services.alien.isTransformed(id) && !Services.alien.isCaptured(id) && !Services.alien.isInVent(id) && !Services.body.isRagdolled(id);
    }

    void tick() {
        if (jobs.isEmpty() || Services.round.phase() != RoundPhase.ACTIVE) return;
        clock++;
        for (Job j : jobs) {
            if (!j.done()) j.tick();
            if (jobs.isEmpty() || Services.round.phase() != RoundPhase.ACTIVE) return;
        }
        for (Job j : jobs) for (Fix f : j.fixes) {
            if (clock % 20 == 0 && (f.entity == null || f.entity.isRemoved())) spawn(f);
            f.sync();
        }
        if (clock % 2 == 0) clues();
        if (clock % 5 == 0) publish();
    }

    // ---- interaction

    boolean use(ServerPlayer p, TaskFixture e, int part) {
        Fix f = e.fix;
        if (f == null || f.entity != e || part < 0 || part >= f.kind.parts.length || p.level() != level || f.job.done()) return false;
        if (Services.round.phase() != RoundPhase.ACTIVE || !able(p) || !reaches(p, f, part)) return false;
        boolean did = f.job.use(p, f, part, p.getMainHandItem());
        for (Fix g : f.job.fixes) g.sync();
        return did;
    }

    private boolean reaches(ServerPlayer p, Fix f, int part) {
        Vec3 eye = p.getEyePosition();
        if (f.kind.parts[part].distanceToSqr(Kind.toLocal(eye.subtract(f.pos), f.yaw)) > REACH * REACH) return false;
        return sees(p, eye, f.centre(part), 0.35);
    }

    private boolean sees(ServerPlayer p, Vec3 eye, Vec3 to, double slack) {
        var hit = level.clip(new ClipContext(eye, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        return hit.getType() == HitResult.Type.MISS || hit.getLocation().distanceToSqr(to) <= slack * slack;
    }

    void onUse(ServerPlayer p, TaskNet.Use u) {
        if (level == null || u.round() != Services.round.roundId() || !(level.getEntity(u.entity()) instanceof TaskFixture e) || e.fix == null) return;
        if (u.part() < 0 || u.part() >= e.kind().parts.length || clock - lastUse.getOrDefault(p.getUUID(), -9) < 2) return;
        Vec3 to = e.fix.centre(u.part()).subtract(p.getEyePosition());
        if (to.lengthSqr() > 0.2 && to.normalize().dot(p.getViewVector(1)) < 0.6) return;
        lastUse.put(p.getUUID(), clock);
        use(p, e, u.part());
    }

    void onPad(ServerPlayer p, TaskNet.PadKey k) {
        if (level == null || k.round() != Services.round.roundId() || k.key() < 0 || k.key() > 4 || Services.round.phase() != RoundPhase.ACTIVE) return;
        int[] rate = padRate.computeIfAbsent(p.getUUID(), x -> new int[2]);
        if (rate[0] != clock) { rate[0] = clock; rate[1] = 0; }
        if (++rate[1] > 4) return;
        for (Job j : jobs) if (j instanceof PadJob pad && !j.done()) pad.key(p, k.key());
    }

    /** Implemented by the calibration job. */
    public interface PadJob { void key(ServerPlayer p, int key); }

    void note(ServerPlayer p, String key, boolean good) { Net.to(p, new TaskNet.Note(key, good)); }

    /** Pose for bystanders and a small working noise. Both are throttled. */
    void work(ServerPlayer p, int style) {
        if (clock - lastWork.getOrDefault(p.getUUID(), -99) >= 4) { lastWork.put(p.getUUID(), clock); Net.tracking(p, new TaskNet.Work(p.getId(), style)); }
        if (clock - lastNoise.getOrDefault(p.getUUID(), -99) >= 10) { lastNoise.put(p.getUUID(), clock); Services.noise.player(p, NoiseKind.TASK, 1); }
    }

    // ---- private displays

    private void clues() {
        for (ServerPlayer p : level.players()) {
            Map<Integer, CompoundTag> had = reading.get(p.getUUID());
            boolean able = able(p);
            if (!able && had == null) continue;
            for (Job j : jobs) for (Fix f : j.fixes) {
                if (f.kind.read <= 0 && f.kind != Kind.CAL_MONITOR || f.entity == null) continue;
                int id = f.entity.getId();
                CompoundTag now = able && !j.done() && entitled(p, j, f) ? j.clue(f) : null;
                CompoundTag before = had == null ? null : had.get(id);
                if (now == null ? before == null : now.equals(before)) continue;
                if (now == null) { had.remove(id); Net.to(p, new TaskNet.Clue(id, new CompoundTag())); continue; }
                if (had == null) reading.put(p.getUUID(), had = new HashMap<>());
                had.put(id, now);
                Net.to(p, new TaskNet.Clue(id, now));
            }
        }
    }

    private boolean entitled(ServerPlayer p, Job j, Fix f) {
        if (f.kind != Kind.CAL_MONITOR) {
            double dx = p.getX() - f.pos.x, dz = p.getZ() - f.pos.z;
            if (dx * dx + dz * dz > f.kind.read * f.kind.read || Math.abs(p.getY() - f.pos.y) > 3) return false;
        }
        if (!j.reads(p, f)) return false;
        Vec3 screen = j.screen(f), eye = p.getEyePosition();
        return eye.subtract(screen).dot(f.front()) > 0 && sees(p, eye, screen, 0.4);
    }

    /** Whether this person may look at a screen from where they stand. */
    public boolean canView(ServerPlayer p, Vec3 screen, Vec3 front) {
        Vec3 eye = p.getEyePosition();
        return eye.subtract(screen).dot(front) > 0 && sees(p, eye, screen, 0.4);
    }

    // ---- completion and the public list

    void committed(Job j, List<UUID> who) {
        completed++;
        publish();
        Services.round.onObjectiveCommitted(DontMove.id(String.format("task/%02d", j.number)), who);
    }

    private List<TaskNet.View> views() {
        List<TaskNet.View> out = new ArrayList<>(jobs.size());
        for (Job j : jobs) {
            Vec3 v = j.marker();
            int q = j.done() ? 4 : Math.max(0, Math.min(3, (int) (j.progress() * 4)));
            out.add(new TaskNet.View(j.number, false, j.room.ordinal(), j.done(), q, v.x, v.y, v.z));
            for (Fix f : j.marks()) {
                Room r = Room.at(f.pos.x, f.pos.z);
                if (r != null && r != j.room) out.add(new TaskNet.View(j.number, true, r.ordinal(), j.done(), 0, f.pos.x, f.pos.y, f.pos.z));
            }
        }
        return out;
    }

    private void publish() {
        List<TaskNet.View> v = views();
        if (v.equals(lastViews)) return;
        lastViews = v;
        if (level != null) Net.level(level, new TaskNet.Views(v));
    }

    void greet(ServerPlayer p) { if (!lastViews.isEmpty()) Net.to(p, new TaskNet.Views(lastViews)); }

    // ---- placement

    /** Workstations already placed this round, for jobs that look for free floor. */
    List<Vec3> occupied() { return placed; }
    boolean clear(AABB box) { return level.noCollision(null, box); }
    boolean floor(AABB box) {
        for (int i = 0; i < 4; i++) {
            double x = i % 2 == 0 ? box.minX : box.maxX, z = i < 2 ? box.minZ : box.maxZ;
            if (level.noCollision(null, new AABB(x - 0.05, box.minY, z - 0.05, x + 0.05, box.maxY, z + 0.05))) return false;
        }
        return true;
    }
    boolean open(Vec3 a, Vec3 b) { return level.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.MISS; }

    StationService.Anchor anchor(int job, String name, Room room) {
        String full = String.format("task/%02d/%s", job, name);
        for (StationService.Anchor a : Services.station.taskAnchors()) if (a.name().equals(full)) return a;
        return Fallback.anchor(full, room);
    }
}
