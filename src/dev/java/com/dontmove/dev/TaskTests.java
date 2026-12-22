package com.dontmove.dev;

import com.dontmove.api.*;
import com.dontmove.core.*;
import com.dontmove.task.*;
import com.dontmove.task.logic.Puzzles;
import com.dontmove.task.logic.Roll;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.util.*;

/** Drives the real server interactions of all sixteen jobs with bots and a small fake round. */
public final class TaskTests {
    /** Just enough of a round: everyone listed is alive until told otherwise. */
    static final class FakeRound implements RoundService {
        final Map<UUID, Participant> people = new LinkedHashMap<>();
        final List<String> commits = new ArrayList<>();
        final Map<UUID, EnumMap<Stat, Double>> stats = new HashMap<>();
        Collection<UUID> lastWho = List.of();
        RoundSettings settings = RoundSettings.DEFAULT;
        RoundPhase phase = RoundPhase.ACTIVE;
        @Override public RoundPhase phase() { return phase; }
        @Override public int roundId() { return 77; }
        @Override public RoundSettings settings() { return settings; }
        @Override public Participant participant(UUID id) { return people.get(id); }
        @Override public Collection<Participant> participants() { return people.values(); }
        @Override public boolean isLiving(ServerPlayer p) { Participant q = people.get(p.getUUID()); return phase == RoundPhase.ACTIVE && q != null && q.alive; }
        @Override public void onObjectiveCommitted(ResourceLocation task, Collection<UUID> who) { commits.add(task.getPath()); lastWho = List.copyOf(who); }
        @Override public void stat(UUID id, Stat s, double v) { stats.computeIfAbsent(id, k -> new EnumMap<>(Stat.class)).merge(s, v, Double::sum); }
        double stat(Bot b, Stat s) { return stats.getOrDefault(b.id(), new EnumMap<>(Stat.class)).getOrDefault(s, 0.0); }
    }

    /** One staged round. */
    static final class Stage implements AutoCloseable {
        final TestCtx t; final FakeRound round = new FakeRound(); final RoundService old = Services.round; final BodyService oldBody = Services.body; final AlienService oldAlien = Services.alien;
        final TaskManager m = (TaskManager) Services.tasks;
        final List<Bot> bots = new ArrayList<>();
        final Set<UUID> ragdolled = new HashSet<>();

        Stage(TestCtx t, int people, long seed, double difficulty, Integer... jobs) throws Exception {
            this.t = t;
            for (int i = 0; i < people; i++) bots.add(t.bot("Tester" + i));
            t.ticks(3);
            t.run(() -> {
                Services.round = round;
                Services.body = new BodyService() { @Override public boolean isRagdolled(UUID id) { return ragdolled.contains(id); } };
                Services.alien = new AlienService() {};
                round.settings = round.settings.with(Setting.TASK_DIFFICULTY, difficulty);
                for (int i = 0; i < people; i++) {
                    Bot b = bots.get(i);
                    b.physics = false;
                    b.player.getInventory().clearContent();
                    round.people.put(b.id(), new Participant(b.id(), b.player.getGameProfile().getName(), i == 0 ? Role.ALIEN : Role.CITIZEN, new HealthPools(20, 40, 60)));
                    b.player.teleportTo(i * 2 - 6, 64, 0);
                }
                m.begin(t.level(), seed, List.of(jobs), Room.CAFETERIA);
                for (Bot b : bots) b.clearInbox();
            });
            t.ticks(2);
            // Everything here counts ticks, so run them as fast as the machine allows.
            t.run(() -> t.server.tickRateManager().requestGameToSprint(200000));
        }
        Job job(int n) { for (Job j : m.jobs()) if (j.number == n) return j; throw new AssertionError("job " + n); }
        Fix fix(int job, Kind k, int index) { for (Fix f : job(job).fixes) if (f.kind == k && f.index == index) return f; throw new AssertionError(k + " " + index); }
        Fix fix(int job, Kind k) { return fix(job, k, 0); }

        TaskFixture entity(Fix f) {
            for (var e : t.level().getEntitiesOfClass(TaskFixture.class, new net.minecraft.world.phys.AABB(f.pos, f.pos).inflate(3))) if (e.kind() == f.kind && e.index() == f.index && e.job() == f.job.number) return e;
            throw new AssertionError("no entity for " + f.kind);
        }
        void stand(Bot b, Fix f, int part) {
            Vec3 c = Kind.toLocal(f.centre(part).subtract(f.pos), f.yaw);
            boolean flat = !f.kind.solid || f.kind == Kind.CAL_PAD;
            Vec3 at = f.at(flat ? 0 : c.x * 16, 0, flat ? 16 : f.kind.d / 2 + 13);
            b.player.teleportTo(at.x, f.pos.y, at.z);
            Vec3 to = f.centre(part);
            b.look(to.x, to.y, to.z);
        }
        /** Walk up, look at the part and right click, exactly as the player module would deliver it. */
        boolean act(Bot b, Fix f, int part) {
            return t.get(() -> {
                stand(b, f, part);
                TaskFixture e = entity(f);
                var hit = new EntityHitResult(e, f.centre(part));
                int aimed = e.part(b.player, hit);
                if (aimed != part) throw new AssertionError(f.kind + " part " + part + " is hidden behind part " + aimed);
                return e.interact(b.player, b.player.getMainHandItem(), hit);
            });
        }
        void must(Bot b, Fix f, int part) { t.check(act(b, f, part), f.kind + " part " + part + " should respond; note " + lastNote(b)); }
        void mustNot(Bot b, Fix f, int part, String note) {
            t.run(b::clearInbox);
            t.check(!act(b, f, part), f.kind + " part " + part + " should refuse");
            if (note != null) t.check(note.equals(lastNote(b)), "expected note " + note + " got " + lastNote(b));
        }
        String lastNote(Bot b) { return t.get(() -> { var n = b.last(TaskNet.Note.class); return n == null ? "-" : n.key(); }); }
        ItemStack held(Bot b) { return t.get(() -> b.player.getMainHandItem().copy()); }
        void hold(Bot b, ItemStack s) { t.run(() -> b.player.getInventory().setItem(b.player.getInventory().selected, s)); }
        void empty(Bot b) { t.run(() -> { b.player.getInventory().setItem(0, ItemStack.EMPTY); b.player.getInventory().setItem(1, ItemStack.EMPTY); }); }
        int done() { return t.get(m::completed); }
        void idle(Bot b) { t.run(() -> b.player.teleportTo(0, 64, 0)); }
        void finished(int job) { t.check(t.get(() -> job(job).done()), "job " + job + " done"); t.check(round.commits.stream().filter(String.format("task/%02d", job)::equals).count() == 1, "exactly one commit, got " + round.commits); }
        void open(int job) { t.check(t.get(() -> !job(job).done()), "job " + job + " still open"); }
        @Override public void close() {
            t.run(() -> {
                t.server.tickRateManager().stopSprinting();
                m.clear(t.level());
                Services.round = old; Services.body = oldBody; Services.alien = oldAlien;
            });
            int left = t.get(() -> { int n = 0; for (var e : t.level().getAllEntities()) if (e instanceof TaskFixture && !e.isRemoved()) n++; return n; });
            t.check(left == 0, left + " fixtures left after clear");
        }
    }

    static Object field(Object o, String name) {
        for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException ignored) {} catch (IllegalAccessException e) { throw new AssertionError(e); }
        throw new AssertionError(name);
    }
    @SuppressWarnings("unchecked") static <T> T puzzle(Stage s, int job, String name) { return (T) s.t.get(() -> field(s.job(job), name)); }

    // ---- competent play of each job, using only its real controls

    static void solve(Stage s, int job) throws Exception {
        Bot a = s.bots.get(0), b = s.bots.size() > 1 ? s.bots.get(1) : a, c = s.bots.size() > 2 ? s.bots.get(2) : a;
        TestCtx t = s.t;
        for (Bot q : s.bots) s.empty(q);
        switch (job) {
            case 1 -> {
                int[] v = puzzle(s, 1, "formula");
                for (int i = 0; i < 4; i++) for (int n = 0; n < v[i]; n++) s.must(a, s.fix(1, Kind.DISPENSER), i);
                s.must(a, s.fix(1, Kind.DISPENSER), 5);
                s.must(a, s.fix(1, Kind.ANALYZER), 0);
                t.ticks(42);
                s.must(a, s.fix(1, Kind.ANALYZER), 0);
                s.must(a, s.fix(1, Kind.DELIVERY), 0);
            }
            case 2 -> {
                cartridges(s, a);
                hold2(s, a, b, c);
                t.until(140, "coolant hold", () -> s.job(2).done());
            }
            case 3 -> { wire(s, a, ((Puzzles.Power) puzzle(s, 3, "puzzle")).target()); s.must(a, s.fix(3, Kind.POWER_TERMINAL), 0); }
            case 4 -> { meal(s, a, puzzle(s, 4, "recipe")); s.must(a, s.fix(4, Kind.SERVE), 0); }
            case 5 -> {
                Puzzles.Cargo p = puzzle(s, 5, "puzzle");
                for (int i = 0; i < 3; i++) { s.must(a, s.fix(5, Kind.PARCELS), p.pads()[i]); s.must(a, s.fix(5, Kind.CARGO_PAD, i), 0); }
            }
            case 6 -> {
                balance(s, a, true);
                t.ticks(84);
                Puzzles.Bio p = puzzle(s, 6, "puzzle");
                pickSlide(s, a, p.reference(), true);
            }
            case 7 -> {
                Puzzles.Garden p = puzzle(s, 7, "puzzle");
                for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) for (int n = Math.floorMod(p.need()[i][k] - p.start()[i][k], 4); n > 0; n--) s.must(a, s.fix(7, Kind.TRAY, i), k);
                t.until(120, "growth", () -> s.fix(7, Kind.TRAY, 0).get("g") == 18 && s.fix(7, Kind.TRAY, 1).get("g") == 18 && s.fix(7, Kind.TRAY, 2).get("g") == 18);
                for (int i = 0; i < 3; i++) { s.must(a, s.fix(7, Kind.TRAY, i), 3); s.must(a, s.fix(7, Kind.HARVEST), 0); }
            }
            case 8 -> {
                Puzzles.Comms p = puzzle(s, 8, "puzzle");
                for (int k = 0; k < 3; k++) for (int n = Math.abs(p.target()[k] - p.start()[k]); n > 0; n--) s.must(a, s.fix(8, Kind.DIALS), k * 2 + (p.target()[k] > p.start()[k] ? 1 : 0));
                for (int k : p.code()) s.must(a, s.fix(8, Kind.DIALS), 6 + k);
            }
            case 9 -> {
                int[] items = puzzle(s, 9, "items");
                for (int i = 0; i < items.length; i++) { s.must(a, s.fix(9, Kind.INTAKE), 0); s.must(a, s.fix(9, Kind.BIN, TaskItems.variant(s.held(a)) / 3), 0); }
                s.must(a, s.fix(9, Kind.LEVER), 0);
                t.ticks(42);
            }
            case 10 -> {
                Puzzles.Orbits p = puzzle(s, 10, "puzzle");
                int[] at = p.start().clone();
                for (int i = 0; i < 3; i++) {
                    int dir = Math.floorMod(p.target()[i] - at[i], 360) <= 180 ? 1 : -1;
                    while (Puzzles.gap(at[i], p.target()[i]) > 4) { Puzzles.turn(at, i, dir); s.must(a, s.fix(10, Kind.RINGS), i * 2 + (dir > 0 ? 1 : 0)); }
                }
                t.ticks(18);
            }
            case 11 -> {
                int[] marks = puzzle(s, 11, "marks");
                for (int i = 0; i < 3; i++) {
                    s.must(a, s.fix(11, Kind.CELL_RACK), marks[i]);
                    s.must(a, s.fix(11, Kind.CHARGER, i % 2), 0);
                    int q = i % 2;
                    t.until(260, "charge", () -> s.fix(11, Kind.CHARGER, q).get("q") == 20);
                    s.must(a, s.fix(11, Kind.CHARGER, q), 0);
                    s.must(a, s.fix(11, Kind.CELL_SOCKET, i), 0);
                }
            }
            case 12 -> { pressures(s, b, c); s.must(a, s.fix(12, Kind.PRESS_READER), 0); t.until(120, "pressure hold", () -> s.job(12).done()); }
            case 13 -> { for (int v : (int[]) puzzle(s, 13, "plan")) { s.must(a, s.fix(13, Kind.BENCH), v); s.must(a, s.fix(13, Kind.BENCH), 8); } s.must(a, s.fix(13, Kind.BENCH), 10); }
            case 14 -> {
                s.must(a, s.fix(14, Kind.TOOL_STAND), 0);
                int n = ((int[]) puzzle(s, 14, "dirt")).length;
                for (int i = 0; i < n; i++) while (t.get(() -> s.job(14).fixes.size()) > 0 && s.fix(14, Kind.PATCH, i).get("d") > 0) { s.must(a, s.fix(14, Kind.PATCH, i), 0); t.ticks(6); }
            }
            case 15 -> {
                Puzzles.Aquarium p = puzzle(s, 15, "puzzle");
                s.must(a, s.fix(15, Kind.FILTER), 0); s.must(a, s.fix(15, Kind.FILTER), 2); s.must(a, s.fix(15, Kind.FILTER), 1); s.must(a, s.fix(15, Kind.FILTER), 0);
                int mid = (p.low() + p.high()) / 2;
                for (int n = Math.abs(mid - p.start()); n > 0; n--) s.must(a, s.fix(15, Kind.TEMPERATURE), mid > p.start() ? 1 : 0);
                for (int n = 0; n < p.portions(); n++) s.must(a, s.fix(15, Kind.FEEDER), p.feed());
                t.until(220, "tank settles", () -> s.job(15).done());
            }
            case 16 -> { mount(s, a, b); arrows(s, a, -1); }
            default -> throw new AssertionError();
        }
    }
    static void cartridges(Stage s, Bot a) throws Exception {
        int[] marks = ((Puzzles.Reactor) puzzle(s, 2, "puzzle")).sockets();
        for (int i = 0; i < 3; i++) if (s.fix(2, Kind.CORE).state.getIntArray("f")[i] == 0) { s.must(a, s.fix(2, Kind.CARTRIDGE_RACK), marks[i]); s.must(a, s.fix(2, Kind.CORE), i); }
    }
    static void hold2(Stage s, Bot... who) {
        Puzzles.Reactor p = puzzle(s, 2, "puzzle");
        for (int i = 0; i < 3 && i < who.length; i++) {
            Fix v = s.fix(2, Kind.VALVE, i);
            s.must(who[i], v, 2);
            for (int n = p.solution()[i] - v.get("a"); n != 0; n -= Integer.signum(n)) s.must(who[i], v, n > 0 ? 1 : 0);
        }
    }
    static void pressures(Stage s, Bot b, Bot c) {
        Puzzles.Pressure p = puzzle(s, 12, "puzzle");
        Bot[] who = {b, c};
        for (int i = 0; i < 2; i++) {
            Fix g = s.fix(12, Kind.PRESS_GAUGE, i);
            s.must(who[i], g, 2);
            for (int n = (p.target()[i] - g.get("s")) / 4; n != 0; n -= Integer.signum(n)) s.must(who[i], g, n > 0 ? 1 : 0);
        }
    }
    static void wire(Stage s, Bot a, int[] target) {
        Fix panel = s.fix(3, Kind.POWER_PANEL);
        for (int i = 0; i < 5; i++) if (panel.state.getIntArray("at")[i] == -1) { s.must(a, panel, 5 + i); s.must(a, panel, target[i]); }
    }
    static void meal(Stage s, Bot a, int[] recipe) throws Exception {
        Fix stove = s.fix(4, Kind.STOVE), prep = s.fix(4, Kind.PREP);
        int cooked = 0; for (int l : recipe) if (l >= 4) cooked = l;
        if (cooked > 0) { s.must(a, prep, cooked); s.must(a, stove, 0); s.t.ticks(95); s.must(a, stove, 0); }
        for (int l : recipe) s.must(a, prep, l >= 4 ? 6 : l);
        s.empty(a);
        s.must(a, prep, 6);
    }
    static void balance(Stage s, Bot a, boolean right) {
        int[] w = ((Puzzles.Bio) puzzle(s, 6, "puzzle")).weights();
        Map<Integer, List<Integer>> by = new TreeMap<>();
        for (int i = 0; i < 6; i++) by.computeIfAbsent(w[i], k -> new ArrayList<>()).add(i);
        List<Integer> pairs = new ArrayList<>(); for (var l : by.values()) if (l.size() == 2) pairs.addAll(l);
        int[] slot = right ? new int[]{0, 2, 1, 3} : new int[]{0, 1, 2, 3};
        for (int i = 0; i < 4; i++) { s.must(a, s.fix(6, Kind.SAMPLES), pairs.get(i)); s.must(a, s.fix(6, Kind.CENTRIFUGE), slot[i]); }
        s.must(a, s.fix(6, Kind.CENTRIFUGE), 4);
    }
    static void pickSlide(Stage s, Bot a, int reference, boolean right) {
        Fix scope = s.fix(6, Kind.MICROSCOPE);
        for (int n = 0; n < 5; n++) {
            int[] slides = puzzle(s, 6, "slides"); int view = puzzle(s, 6, "view");
            if (slides[view] == reference == right) { s.must(a, scope, 2); return; }
            s.must(a, scope, 1);
        }
        throw new AssertionError("slide not found");
    }
    /** Operator steps on, reader walks to the reader position. */
    static void mount(Stage s, Bot op, Bot reader) throws Exception {
        s.must(op, s.fix(16, Kind.CAL_PAD), 0);
        read(s, reader);
        s.t.ticks(4);
    }
    static void read(Stage s, Bot b) {
        s.t.run(() -> { Fix f = s.fix(16, Kind.CAL_READER); b.player.teleportTo(f.pos.x, f.pos.y, f.pos.z); Vec3 m = s.fix(16, Kind.CAL_MONITOR).at(0, 34, 6); b.look(m.x, m.y, m.z); });
    }
    static void key(Stage s, Bot b, int k) { s.t.run(() -> b.send(new TaskNet.PadKey(77, k))); }
    /** Enters the current sequence; at index wrongAt presses a wrong arrow instead and stops. */
    static void arrows(Stage s, Bot op, int wrongAt) throws Exception {
        int[] seq = puzzle(s, 16, "seq");
        s.t.check(seq != null, "a sequence is live");
        for (int i = 0; i < seq.length; i++) {
            if (i == wrongAt) { key(s, op, (seq[i] + 1) % 4); s.t.ticks(1); return; }
            key(s, op, seq[i]);
            s.t.ticks(1);
        }
    }

    public static void register() {
        for (int j = 1; j <= 16; j++) {
            int job = j;
            DevMod.add(String.format("task/%02d-correct", j), t -> {
                for (long seed : new long[]{11, 12}) for (double d : new double[]{1, 2, 0.5}) {
                    if (d != 1 && seed != 11) continue;
                    try (Stage s = new Stage(t, 3, seed, d, job)) {
                        solve(s, job);
                        s.finished(job);
                        t.check(s.done() == 1 && t.get(s.m::allComplete), "service counts it");
                        // Permanent: nothing reopens or recounts it.
                        for (Fix f : s.job(job).fixes) for (int p = 0; p < f.kind.parts.length; p++) if (f.kind != Kind.PATCH) { int q = p; t.run(() -> { s.stand(s.bots.get(1), f, q); var e = s.entity(f); if (e.interact(s.bots.get(1).player, s.bots.get(1).player.getMainHandItem(), new EntityHitResult(e))) throw new AssertionError("responds after completion"); }); }
                        t.run(() -> { for (Bot b : s.bots) s.m.releaseAll(b.id()); });
                        t.ticks(5);
                        s.finished(job);
                        t.check(s.round.stat(s.bots.get(0), Stat.OBJECTIVES) == 1, "alien contributor credited once");
                        t.check(s.round.stat(s.bots.get(0), Stat.ALIEN_WORK) == 1, "alien work recorded");
                        t.check(s.round.stat(s.bots.get(1), Stat.ALIEN_WORK) == 0, "citizens have no alien work");
                        t.check(s.round.lastWho.size() == (job == 2 || job == 12 ? 3 : job == 16 ? 2 : 1), "contributors " + s.round.lastWho.size());
                    }
                }
            });
        }
        DevMod.add("task/16-everything-at-once", TaskTests::allAtOnce);
        DevMod.add("task/wrong", TaskTests::wrong);
        DevMod.add("task/interrupted", TaskTests::interrupted);
        DevMod.add("task/replaced", TaskTests::replaced);
        DevMod.add("task/16-pair", TaskTests::pair);
        DevMod.add("task/three-person", TaskTests::three);
        DevMod.add("task/privacy", TaskTests::privacy);
        DevMod.add("task/validation", TaskTests::validation);
        DevMod.add("task/lifecycle", TaskTests::lifecycle);
        DevMod.add("task/roll-100-seeds", TaskTests::rolls);
        DevMod.add("task/loose-components", TaskTests::loose);
        DevMod.add("task/marks", TaskTests::marks);
        DevMod.add("task/on-the-deck", TaskTests::deck);
        DevMod.add("task/cleaning-everywhere", TaskTests::cleaning);
    }

    static void allAtOnce(TestCtx t) throws Exception {
        Integer[] all = new Integer[16]; for (int i = 0; i < 16; i++) all[i] = i + 1;
        try (Stage s = new Stage(t, 3, 99, 1, all)) {
            for (int j = 1; j <= 16; j++) { solve(s, j); s.finished(j); t.check(s.done() == j, "monotonic " + j); for (Bot b : s.bots) s.idle(b); t.ticks(2); }
            t.check(t.get(s.m::allComplete) && s.round.commits.size() == 16, "all sixteen");
        }
    }

    static void wrong(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 3, 5, 1, 1, 3, 4, 5, 6, 8, 9, 11, 13, 15, 2)) {
            Bot a = s.bots.get(0);
            // 01 wrong mix fails analysis, cannot be delivered, can be flushed
            int[] f = puzzle(s, 1, "formula");
            s.must(a, s.fix(1, Kind.DISPENSER), f[0] > 0 ? 1 : 0);
            s.must(a, s.fix(1, Kind.DISPENSER), 5); s.must(a, s.fix(1, Kind.ANALYZER), 0); t.ticks(42);
            t.check(s.fix(1, Kind.ANALYZER).get("res") == 2, "analyzer rejects");
            s.must(a, s.fix(1, Kind.ANALYZER), 0); s.must(a, s.fix(1, Kind.DELIVERY), 0); s.open(1);
            s.must(a, s.fix(1, Kind.DISPENSER), 4); t.check(s.held(a).isEmpty(), "flushed");
            // 02 wrong cartridge
            int[] marks = ((Puzzles.Reactor) puzzle(s, 2, "puzzle")).sockets();
            s.must(a, s.fix(2, Kind.CARTRIDGE_RACK), marks[0]); s.must(a, s.fix(2, Kind.CORE), 1);
            t.check(!s.held(a).isEmpty() && s.fix(2, Kind.CORE).state.getIntArray("f")[1] == 0, "wrong cartridge stays in hand"); s.empty(a);
            // 03 miswire releases only the wrong ones
            Puzzles.Power pw = puzzle(s, 3, "puzzle"); Fix panel = s.fix(3, Kind.POWER_PANEL);
            int[] bad = null;
            for (int i = 0; i < 5 && bad == null; i++) for (int j = i + 1; j < 5; j++) if (pw.reaches(i, pw.target()[j]) && pw.reaches(j, pw.target()[i])) { bad = pw.target().clone(); int q = bad[i]; bad[i] = bad[j]; bad[j] = q; break; }
            if (bad != null) {
                wire(s, a, bad); s.must(a, s.fix(3, Kind.POWER_TERMINAL), 0); s.open(3);
                int loose = 0; for (int x : panel.state.getIntArray("at")) if (x == -1) loose++;
                t.check(loose == 2, "two wrong cables released, got " + loose);
            }
            s.mustNot(a, s.fix(3, Kind.POWER_TERMINAL), 0, "plugs_open");
            wire(s, a, pw.target()); s.must(a, s.fix(3, Kind.POWER_TERMINAL), 0); s.finished(3);
            // 04 burnt filling refused, wrong order rejected
            s.must(a, s.fix(4, Kind.PREP), 4); s.must(a, s.fix(4, Kind.STOVE), 1); t.ticks(215); s.must(a, s.fix(4, Kind.STOVE), 1);
            s.must(a, s.fix(4, Kind.PREP), 0); s.mustNot(a, s.fix(4, Kind.PREP), 6, "burnt"); s.must(a, s.fix(4, Kind.STOVE), 2);
            s.must(a, s.fix(4, Kind.PREP), 0); s.must(a, s.fix(4, Kind.PREP), 6); s.must(a, s.fix(4, Kind.SERVE), 0); s.open(4);
            t.check(s.held(a).isEmpty(), "wrong meal is thrown out");
            solve(s, 4); s.finished(4);
            // 05 wrong crate
            Puzzles.Cargo cg = puzzle(s, 5, "puzzle");
            s.must(a, s.fix(5, Kind.PARCELS), cg.pads()[0]); s.must(a, s.fix(5, Kind.CARGO_PAD, 1), 0);
            t.check(s.fix(5, Kind.CARGO_PAD, 1).get("p") == -1 && !s.held(a).isEmpty(), "crate rejected");
            s.must(a, s.fix(5, Kind.CARGO_PAD, 0), 0); s.mustNot(a, s.fix(5, Kind.PARCELS), cg.pads()[0], "wait");
            // 06 unbalanced rotor stops, wrong slide reshuffles
            balance(s, a, false); t.ticks(34); t.check(s.fix(6, Kind.CENTRIFUGE).get("sep") == 0, "unbalanced");
            for (int i = 0; i < 4; i++) { s.must(a, s.fix(6, Kind.CENTRIFUGE), i); s.must(a, s.fix(6, Kind.SAMPLES), 0); }
            t.ticks(105); balance(s, a, true); t.ticks(84);
            int ref = ((Puzzles.Bio) puzzle(s, 6, "puzzle")).reference();
            pickSlide(s, a, ref, false); s.open(6); t.ticks(32); pickSlide(s, a, ref, true); s.finished(6);
            // 08 wrong code clears, wave stays locked
            Puzzles.Comms cm = puzzle(s, 8, "puzzle");
            s.mustNot(a, s.fix(8, Kind.DIALS), 6, "wave_first");
            for (int k = 0; k < 3; k++) for (int n = Math.abs(cm.target()[k] - cm.start()[k]); n > 0; n--) s.must(a, s.fix(8, Kind.DIALS), k * 2 + (cm.target()[k] > cm.start()[k] ? 1 : 0));
            for (int k = 0; k < 4; k++) s.must(a, s.fix(8, Kind.DIALS), 6 + (cm.code()[k] + 1) % 6);
            s.open(8); s.mustNot(a, s.fix(8, Kind.DIALS), 0, "wave_locked");
            for (int k : cm.code()) s.must(a, s.fix(8, Kind.DIALS), 6 + k); s.finished(8);
            // 09 wrong bin jams all bins until the lever
            s.must(a, s.fix(9, Kind.INTAKE), 0); int kind = TaskItems.variant(s.held(a)) / 3;
            s.must(a, s.fix(9, Kind.BIN, (kind + 1) % 3), 0);
            s.must(a, s.fix(9, Kind.INTAKE), 0); s.mustNot(a, s.fix(9, Kind.BIN, kind), 0, "jammed");
            s.must(a, s.fix(9, Kind.LEVER), 0); s.must(a, s.fix(9, Kind.BIN, TaskItems.variant(s.held(a)) / 3), 0);
            s.mustNot(a, s.fix(9, Kind.LEVER), 0, "not_sorted");
            // 11 low and mismatched cells
            int[] mk = puzzle(s, 11, "marks");
            s.must(a, s.fix(11, Kind.CELL_RACK), mk[0]); s.mustNot(a, s.fix(11, Kind.CELL_SOCKET, 0), 0, "cell_low"); s.must(a, s.fix(11, Kind.CELL_SOCKET, 1), 0);
            t.check(s.fix(11, Kind.CELL_SOCKET, 1).get("on") == 0, "wrong mark"); s.empty(a);
            // 13 wrong build is not locked, can be undone
            int[] plan = puzzle(s, 13, "plan"); Fix bench = s.fix(13, Kind.BENCH);
            for (int i = 0; i < 4; i++) { s.must(a, bench, i == 3 ? (plan[3] + 4) % 8 : plan[i]); s.must(a, bench, 8); }
            s.must(a, bench, 10); s.open(13); s.must(a, bench, 9); s.must(a, bench, 0); s.must(a, bench, plan[3]); s.must(a, bench, 8); s.must(a, bench, 10); s.finished(13);
            // 15 wrong food must be skimmed
            Puzzles.Aquarium aq = puzzle(s, 15, "puzzle");
            s.must(a, s.fix(15, Kind.FEEDER), (aq.feed() + 1) % 3); s.must(a, s.fix(15, Kind.FILTER), 0); s.must(a, s.fix(15, Kind.FILTER), 0);
            t.check(s.fix(15, Kind.FILTER).get("st") == 1, "clogged filter refused"); s.must(a, s.fix(15, Kind.FILTER), 2);
            s.must(a, s.fix(15, Kind.FEEDER), 3);
            t.check(s.fix(15, Kind.FEEDER).state.getIntArray("fed")[(aq.feed() + 1) % 3] == 0, "skimmed");
            t.check(s.round.commits.size() == 5, "only finished jobs were committed: " + s.round.commits);
        }
    }

    /** Dropping out half way keeps accepted steps and frees every reservation. */
    static void interrupted(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 4, 21, 1, 2, 3, 7, 12, 13)) {
            Bot a = s.bots.get(0), b = s.bots.get(1), c = s.bots.get(2), d = s.bots.get(3);
            cartridges(s, a);
            hold2(s, a, b, c);
            t.ticks(40);
            t.check(s.fix(2, Kind.VALVE, 1).get("occ") != 0 && s.fix(2, Kind.CORE).get("hold") > 0, "holding");
            t.run(() -> s.ragdolled.add(b.id())); t.ticks(2);
            t.check(s.fix(2, Kind.VALVE, 1).get("occ") == 0 && s.fix(2, Kind.CORE).get("hold") == 0, "ragdoll frees the valve and resets only the hold");
            t.check(Arrays.equals(s.fix(2, Kind.CORE).state.getIntArray("f"), new int[]{1, 1, 1}), "cartridges stay");
            t.ticks(110); s.open(2);
            s.must(d, s.fix(2, Kind.VALVE, 1), 2);
            t.until(140, "replacement operator finishes", () -> s.job(2).done()); s.finished(2);
            t.run(() -> s.ragdolled.clear());
            // 12: reader dies mid hold
            pressures(s, b, c); s.must(a, s.fix(12, Kind.PRESS_READER), 0); t.ticks(30);
            t.run(() -> { s.round.people.get(a.id()).alive = false; s.m.releaseAll(a.id()); });
            t.ticks(80); s.open(12); t.check(s.fix(12, Kind.PRESS_READER).get("occ") == 0, "seat free");
            s.must(d, s.fix(12, Kind.PRESS_READER), 0); t.until(120, "second reader", () -> s.job(12).done()); s.finished(12);
            // 03: a cable end carried away snaps home; plugged ones stay
            Puzzles.Power p = puzzle(s, 3, "puzzle"); Fix panel = s.fix(3, Kind.POWER_PANEL);
            s.must(b, panel, 5); s.must(b, panel, p.target()[0]); s.must(b, panel, 6);
            s.idle(b); t.ticks(30);
            t.check(s.held(b).isEmpty() && panel.state.getIntArray("at")[1] == -1 && panel.state.getIntArray("at")[0] == p.target()[0], "cable snapped home");
            s.must(b, panel, 6); s.empty(b); t.ticks(30); t.check(panel.state.getIntArray("at")[1] == -1, "lost plug returns");
            // 13: half a build survives, someone else finishes
            int[] plan = puzzle(s, 13, "plan"); Fix bench = s.fix(13, Kind.BENCH);
            s.must(b, bench, plan[0]); s.must(b, bench, 8); s.must(b, bench, plan[1]);
            t.run(b::disconnect); t.ticks(3);
            t.check(bench.state.getIntArray("s").length == 1, "fitted part stays");
            for (int i = 1; i < 4; i++) { s.must(c, bench, plan[i]); s.must(c, bench, 8); } s.must(c, bench, 10); s.finished(13);
            t.check(s.round.lastWho.size() == 2, "both builders credited");
            // 07: wrong conditions wilt but recover
            Puzzles.Garden g = puzzle(s, 7, "puzzle"); Fix tray = s.fix(7, Kind.TRAY, 0);
            t.ticks(60); int low = tray.get("g");
            for (int k = 0; k < 3; k++) for (int n = Math.floorMod(g.need()[0][k] - tray.state.getIntArray("l")[k], 4); n > 0; n--) s.must(c, tray, k);
            t.ticks(40); t.check(tray.get("g") > low, "recovers");
        }
    }

    /** Lost components can always be replaced and never count twice. */
    static void replaced(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 2, 31, 1, 1, 5, 9, 11, 2, 16)) {
            Bot a = s.bots.get(0), b = s.bots.get(1);
            int[] mk = puzzle(s, 11, "marks");
            s.must(a, s.fix(11, Kind.CELL_RACK), mk[0]); s.empty(a);
            s.mustNot(a, s.fix(11, Kind.CELL_RACK), mk[0], "wait"); t.ticks(42);
            s.must(a, s.fix(11, Kind.CELL_RACK), mk[0]); ItemStack cell = s.held(a);
            s.must(a, s.fix(11, Kind.CHARGER, 0), 0); t.until(200, "charge", () -> s.fix(11, Kind.CHARGER, 0).get("q") == 20); s.must(a, s.fix(11, Kind.CHARGER, 0), 0);
            ItemStack charged = s.held(a);
            s.must(a, s.fix(11, Kind.CELL_SOCKET, 0), 0);
            s.hold(a, charged); s.mustNot(a, s.fix(11, Kind.CELL_SOCKET, 0), 0, "socket_done");
            t.check(!cell.isEmpty(), "cell existed");
            // overheating is a setback, not a loss
            s.empty(a); t.ticks(40); s.must(a, s.fix(11, Kind.CELL_RACK), mk[1]); s.must(a, s.fix(11, Kind.CHARGER, 1), 0); t.ticks(100 + 245);
            t.check(s.fix(11, Kind.CHARGER, 1).get("q") < 20, "left too long, vents charge");
            // crate and refuse come back
            Puzzles.Cargo cg = puzzle(s, 5, "puzzle");
            s.must(a, s.fix(5, Kind.PARCELS), cg.pads()[2]); s.empty(a); t.ticks(162); s.must(a, s.fix(5, Kind.PARCELS), cg.pads()[2]);
            ItemStack copy = s.held(a); s.must(a, s.fix(5, Kind.CARGO_PAD, 2), 0); s.hold(a, copy); s.mustNot(a, s.fix(5, Kind.CARGO_PAD, 2), 0, "socket_done"); s.empty(a);
            int[] items = puzzle(s, 9, "items");
            for (int i = 0; i < items.length; i++) { s.must(a, s.fix(9, Kind.INTAKE), 0); s.empty(a); }
            s.mustNot(a, s.fix(9, Kind.INTAKE), 0, "belt_empty"); t.ticks(242);
            s.must(a, s.fix(9, Kind.INTAKE), 0); ItemStack junk = s.held(a); int bin = TaskItems.variant(junk) / 3;
            s.must(a, s.fix(9, Kind.BIN, bin), 0); s.hold(a, junk); s.mustNot(a, s.fix(9, Kind.BIN, bin), 0, "already_logged");
            // a forged approval of the wrong mix is refused
            CompoundTag v = new CompoundTag(); v.putIntArray("v", new int[]{5, 5, 5, 5});
            s.hold(a, TaskItems.of(TaskItems.FLASK, 1, v)); s.must(a, s.fix(1, Kind.DELIVERY), 0); s.open(1);
            // both pockets full: refused, nothing vanishes
            s.t.run(() -> { a.player.getInventory().setItem(0, TaskItems.of(TaskItems.SCRUBBER, 0)); a.player.getInventory().setItem(1, TaskItems.of(TaskItems.SCRUBBER, 0)); });
            s.act(a, s.fix(2, Kind.CARTRIDGE_RACK), 0);
            t.check(t.get(() -> TaskItems.is(a.player.getInventory().getItem(0), TaskItems.SCRUBBER) && TaskItems.is(a.player.getInventory().getItem(1), TaskItems.SCRUBBER)), "pockets untouched");
            t.check(s.round.commits.isEmpty(), "nothing finished by accident");
        }
    }

    /** 16: two distinct people, private list, fresh sequence on every change. */
    static void pair(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 3, 41, 1, 16)) {
            Bot a = s.bots.get(0), b = s.bots.get(1), c = s.bots.get(2);
            Fix pad = s.fix(16, Kind.CAL_PAD), mon = s.fix(16, Kind.CAL_MONITOR);
            // alone: no sequence ever exists, whichever side
            s.must(a, pad, 0); t.ticks(10);
            t.check(puzzle(s, 16, "seq") == null, "no sequence for a lone operator");
            for (int k = 0; k < 40; k++) { key(s, a, k % 4); t.ticks(1); }
            s.open(16);
            key(s, a, 4); t.ticks(2); t.check(pad.get("occ") == 0, "Space steps off"); t.check(s.round.people.get(a.id()).locomotion == Locomotion.NORMAL, "movement returned");
            read(s, a); t.ticks(6); t.check(puzzle(s, 16, "seq") == null && t.get(() -> a.received(TaskNet.Clue.class).isEmpty()), "a lone reader sees nothing");
            // pair, then swap within the attempt
            mount(s, b, a);
            int[] first = puzzle(s, 16, "seq");
            t.check(first.length == 8, "eight arrows");
            t.check(t.get(() -> { var q = a.last(TaskNet.Clue.class); return q != null && Arrays.equals(q.tag().getIntArray("s"), first); }), "reader has the list");
            t.check(t.get(() -> b.received(TaskNet.Clue.class).isEmpty() && c.received(TaskNet.Clue.class).isEmpty()), "operator and bystander do not");
            key(s, b, first[0]); key(s, b, first[1]); t.ticks(2);
            t.check(puzzle(s, 16, "at").equals(2), "two accepted");
            key(s, b, 4); t.ticks(1);
            t.run(() -> { a.clearInbox(); b.clearInbox(); });
            s.must(a, pad, 0); read(s, b); t.ticks(4);
            int[] second = puzzle(s, 16, "seq");
            t.check(second != null && !Arrays.equals(first, second) && puzzle(s, 16, "at").equals(0), "fresh sequence after swapping");
            t.check(t.get(() -> a.received(TaskNet.Clue.class).stream().allMatch(q -> q.tag().isEmpty())), "the former reader gets nothing on the pad");
            // a second reader cannot stand in for the first without a restart
            t.run(() -> b.player.teleportTo(0, 64, 0)); read(s, c); t.ticks(4);
            int[] third = puzzle(s, 16, "seq");
            t.check(!Arrays.equals(second, third), "new reader, new sequence");
            t.check(t.get(() -> b.last(TaskNet.Clue.class).tag().isEmpty()), "list withdrawn from whoever walked off");
            // wrong arrow
            t.run(() -> { a.clearInbox(); b.clearInbox(); });
            arrows(s, a, 3);
            t.check(t.get(() -> a.last(TaskNet.PadState.class).result() == 2), "operator told it was wrong");
            t.ticks(20); int[] fourth = puzzle(s, 16, "seq");
            t.check(!Arrays.equals(third, fourth) && puzzle(s, 16, "at").equals(0), "fresh sequence after a mistake");
            // interruption
            arrows(s, a, 2); t.ticks(20);
            t.run(() -> s.ragdolled.add(a.id())); t.ticks(2); t.check(pad.get("occ") == 0, "ragdoll releases the pad"); t.run(() -> s.ragdolled.clear());
            // camera stays free and shoves are absorbed
            s.must(a, pad, 0); t.ticks(4);
            t.run(() -> { a.player.setYRot(123); a.player.setPos(a.player.getX() + 0.5, a.player.getY(), a.player.getZ()); }); t.ticks(2);
            t.check(t.get(() -> Math.abs(a.player.getX() - pad.pos.x) < 0.05 && Math.abs(a.player.getYRot() - 123) < 1), "anchored with free camera");
            arrows(s, a, -1); s.finished(16);
            t.check(s.round.lastWho.size() == 2 && s.round.lastWho.contains(a.id()) && s.round.lastWho.contains(c.id()), "operator and reader credited");
            t.check(s.round.people.get(a.id()).locomotion == Locomotion.NORMAL && mon.get("done") == 1, "released");
            // Every payload anyone received that carries arrows went to someone standing at the reader position then.
            t.check(t.get(() -> a.received(TaskNet.Clue.class).stream().allMatch(q -> q.tag().isEmpty())), "operator inbox clean");
        }
    }

    static void three(TestCtx t) throws Exception {
        for (int job : new int[]{2, 12}) try (Stage s = new Stage(t, 2, 51, 0.5, job)) {
            Bot a = s.bots.get(0), b = s.bots.get(1);
            if (job == 2) {
                cartridges(s, a); hold2(s, a, b, a); t.ticks(130); s.open(2);
                for (int n = 0; n < 60; n++) { s.act(a, s.fix(2, Kind.VALVE, n % 2 * 2), 2); t.ticks(1); }
            } else {
                pressures(s, a, b); s.must(a, s.fix(12, Kind.PRESS_READER), 0); t.ticks(90); s.open(12);
                t.check(s.fix(12, Kind.PRESS_GAUGE, 0).get("occ") == 0, "one person cannot hold two seats");
                for (int n = 0; n < 60; n++) { s.act(a, n % 2 == 0 ? s.fix(12, Kind.PRESS_READER) : s.fix(12, Kind.PRESS_GAUGE, 0), n % 2 == 0 ? 0 : 2); t.ticks(1); }
            }
            s.open(job);
            t.check(s.round.commits.isEmpty(), "two people never finish job " + job);
        }
        // Three seats but one of them dead: still nothing.
        try (Stage s = new Stage(t, 3, 52, 1, 12)) {
            pressures(s, s.bots.get(1), s.bots.get(2)); s.must(s.bots.get(0), s.fix(12, Kind.PRESS_READER), 0);
            t.run(() -> s.round.people.get(s.bots.get(1).id()).alive = false);
            t.ticks(100); s.open(12);
        }
    }

    /** Solutions never leave the server except to whoever is standing at the right screen. */
    static void privacy(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 3, 61, 1, 1, 4, 5, 7, 8, 12, 13, 15)) {
            Bot a = s.bots.get(0), b = s.bots.get(1), c = s.bots.get(2);
            t.ticks(6);
            t.check(t.get(() -> a.received(TaskNet.Clue.class).isEmpty()), "nothing from the atrium");
            Object[][] screens = {{1, Kind.CHEM_TERMINAL}, {4, Kind.ORDER}, {5, Kind.MANIFEST}, {7, Kind.CARDS}, {8, Kind.WAVE_SCREEN}, {13, Kind.BLUEPRINT}, {15, Kind.AQUA_CARD}};
            for (Object[] q : screens) {
                Fix f = s.fix((Integer) q[0], (Kind) q[1]);
                t.run(() -> { Vec3 at = f.pos.add(f.front().scale(2)); a.clearInbox(); a.player.teleportTo(at.x, at.y, at.z); Vec3 back = f.pos.add(f.front().scale(-2)); b.player.teleportTo(back.x, back.y, back.z); b.clearInbox(); });
                t.ticks(4);
                int id = t.get(() -> s.entity(f).getId());
                t.check(t.get(() -> a.received(TaskNet.Clue.class).stream().anyMatch(x -> x.entity() == id && !x.tag().isEmpty())), f.kind + " readable in front");
                t.check(t.get(() -> b.received(TaskNet.Clue.class).stream().noneMatch(x -> x.entity() == id)), f.kind + " not readable from behind");
                s.idle(a); t.ticks(4);
                t.check(t.get(() -> a.last(TaskNet.Clue.class).tag().isEmpty()), f.kind + " withdrawn on leaving");
            }
            // The receiver prints nothing until the wave is locked, and the pressure panel needs contact.
            t.run(() -> { Fix f = s.fix(8, Kind.RECEIVER); Vec3 at = f.pos.add(f.front().scale(2)); a.clearInbox(); a.player.teleportTo(at.x, at.y, at.z); }); t.ticks(4);
            int rx = t.get(() -> s.entity(s.fix(8, Kind.RECEIVER)).getId());
            t.check(t.get(() -> a.received(TaskNet.Clue.class).stream().noneMatch(x -> x.entity() == rx)), "no early code");
            Fix panel = s.fix(12, Kind.PRESS_READER); int pid = t.get(() -> s.entity(panel).getId());
            t.run(() -> { s.stand(a, panel, 0); s.stand(b, panel, 0); a.clearInbox(); b.clearInbox(); }); t.ticks(4);
            t.check(t.get(() -> a.received(TaskNet.Clue.class).stream().noneMatch(x -> x.entity() == pid)), "no targets without contact");
            s.must(a, panel, 0); t.ticks(4);
            t.check(t.get(() -> a.last(TaskNet.Clue.class).entity() == pid && b.received(TaskNet.Clue.class).stream().noneMatch(x -> x.entity() == pid)), "only the reader sees targets");
            // Public entity state never contains a solution.
            Map<Integer, int[]> secret = Map.of(1, puzzle(s, 1, "formula"), 4, puzzle(s, 4, "recipe"), 8, ((Puzzles.Comms) puzzle(s, 8, "puzzle")).code(), 12, ((Puzzles.Pressure) puzzle(s, 12, "puzzle")).target(), 13, puzzle(s, 13, "plan"));
            t.run(() -> { for (var e : secret.entrySet()) for (Fix f : s.job(e.getKey()).fixes) for (String k : s.entity(f).state().getAllKeys()) if (Arrays.equals(s.entity(f).state().getIntArray(k), e.getValue())) throw new AssertionError("job " + e.getKey() + " leaks through " + f.kind + "." + k); });
            t.check(t.get(() -> c.received(TaskNet.Clue.class).isEmpty()), "bystander never got anything");
            // The public list stays coarse.
            t.run(() -> { var v = c.last(TaskNet.Views.class); if (v != null) for (var w : v.list()) if (w.job() == 12 && w.quarters() != 0) throw new AssertionError("12 leaks progress"); });
        }
    }

    /** Held-use payload and the ordinary click obey the same gates. */
    static void validation(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 2, 71, 1, 1, 10)) {
            Bot a = s.bots.get(0); Fix d = s.fix(1, Kind.DISPENSER);
            int id = t.get(() -> s.entity(d).getId());
            java.util.function.IntSupplier dose = () -> d.state.getIntArray("v")[0];
            t.run(() -> { s.stand(a, d, 0); a.send(new TaskNet.Use(77, id, 0)); }); t.ticks(2);
            t.check(dose.getAsInt() == 1, "payload works");
            t.run(() -> { for (int i = 0; i < 20; i++) a.send(new TaskNet.Use(77, id, 0)); }); t.ticks(2);
            t.check(dose.getAsInt() == 2, "rate limited, got " + dose.getAsInt());
            t.run(() -> a.send(new TaskNet.Use(76, id, 0))); t.ticks(3); t.check(dose.getAsInt() == 2, "stale round id");
            t.run(() -> { a.send(new TaskNet.Use(77, id, 99)); a.send(new TaskNet.Use(77, id, -1)); a.send(new TaskNet.Use(77, 123456, 0)); }); t.ticks(3); t.check(dose.getAsInt() == 2, "bad targets");
            t.run(() -> { a.player.setYRot(a.player.getYRot() + 180); a.player.setYHeadRot(a.player.getYRot()); a.send(new TaskNet.Use(77, id, 0)); }); t.ticks(3); t.check(dose.getAsInt() == 2, "must face it");
            t.run(() -> { Vec3 far = d.pos.add(d.front().scale(7)); a.player.teleportTo(far.x, far.y, far.z); Vec3 c = d.centre(0); a.look(c.x, c.y, c.z); a.send(new TaskNet.Use(77, id, 0)); }); t.ticks(3); t.check(dose.getAsInt() == 2, "out of reach");
            t.run(() -> { s.stand(a, d, 0); s.round.people.get(a.id()).alive = false; a.send(new TaskNet.Use(77, id, 0)); }); t.ticks(3); t.check(dose.getAsInt() == 2, "dead");
            t.run(() -> { s.round.people.get(a.id()).alive = true; s.round.phase = RoundPhase.RESULTS; a.send(new TaskNet.Use(77, id, 0)); }); t.ticks(3); t.check(dose.getAsInt() == 2, "round over");
            t.check(!s.act(a, d, 1), "click after round over");
            t.run(() -> s.round.phase = RoundPhase.ACTIVE);
            // a wall in between, on the block grid of whatever deck this is
            Vec3 stand = d.pos.add(d.front().scale(2.9)), wall = d.pos.add(d.front().scale(1.5));
            t.run(() -> {
                a.player.teleportTo(stand.x, d.pos.y, stand.z); Vec3 c = d.centre(0); a.look(c.x, c.y, c.z);
                for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) t.level().setBlockAndUpdate(net.minecraft.core.BlockPos.containing(wall.add(Kind.toWorld(new Vec3(x, y, 0), d.yaw))), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
                a.send(new TaskNet.Use(77, id, 0));
            }); t.ticks(3);
            int v = dose.getAsInt();
            t.run(() -> { for (int x = -1; x <= 1; x++) for (int y = 0; y < 3; y++) t.level().removeBlock(net.minecraft.core.BlockPos.containing(wall.add(Kind.toWorld(new Vec3(x, y, 0), d.yaw))), false); a.send(new TaskNet.Use(77, id, 0)); }); t.ticks(3);
            t.check(dose.getAsInt() == 3 || v != 2, "the same spot works without the wall");
            t.check(v == 2, "through a wall");
        }
    }

    static void lifecycle(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 2, 81, 1, 1)) {
            for (int n = 0; n < 20; n++) {
                int k = n;
                t.run(() -> s.m.beginRound(t.level(), 1000 + k, 1 + k % 16));
                t.ticks(2);
                int want = t.get(() -> s.m.jobs().stream().mapToInt(j -> j.fixes.size()).sum());
                int have = t.get(() -> { int c = 0; for (var e : t.level().getAllEntities()) if (e instanceof TaskFixture && !e.isRemoved()) c++; return c; });
                t.check(want == have, "round " + k + ": " + have + " fixtures for " + want);
                t.check(t.get(() -> s.bots.get(0).last(TaskNet.Views.class).list().stream().filter(q -> !q.extra()).count() == 1 + k % 16), "public list");
            }
            // A destroyed fixture is put back with its state.
            t.run(() -> s.m.begin(t.level(), 5, List.of(1), Room.WASTE)); t.ticks(2);
            Fix d = s.fix(1, Kind.DISPENSER);
            s.must(s.bots.get(0), d, 2);
            t.run(() -> s.entity(d).discard()); t.ticks(24);
            t.check(t.get(() -> s.entity(d).state().getIntArray("v")[2] == 1), "fixture restored");
            t.run(() -> s.m.clear(t.level())); t.ticks(2);
            t.check(t.get(() -> s.bots.get(0).last(TaskNet.Views.class).list().isEmpty() && s.m.total() == 0), "public list emptied");
            t.check(t.get(() -> !s.m.allComplete()), "an empty catalogue is not a win");
        }
    }

    static void rolls(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 1, 1, 1, 1)) {
            t.run(() -> {
                for (int count = 1; count <= 16; count++) for (long seed = 0; seed < 100; seed++) {
                    var r = Roll.roll(seed, count);
                    if (new HashSet<>(r.jobs()).size() != count || !(r.jobs().contains(2) || r.jobs().contains(12))) throw new AssertionError("roll " + seed + "/" + count);
                }
            });
            // Workstations of a full board never overlap.
            t.run(() -> s.m.beginRound(t.level(), 4, 16)); t.ticks(2);
            t.run(() -> {
                List<TaskFixture> all = new ArrayList<>();
                for (var e : t.level().getAllEntities()) if (e instanceof TaskFixture f && f.kind().solid) all.add(f);
                for (int i = 0; i < all.size(); i++) for (int j = 0; j < i; j++) if (all.get(i).getBoundingBox().deflate(0.05).intersects(all.get(j).getBoundingBox().deflate(0.05)))
                    throw new AssertionError(all.get(i).kind() + " overlaps " + all.get(j).kind() + " at " + all.get(i).position());
            });
        }
    }

    /** Thrown refuse, handed over and far-flung cable ends, and the left click with a component in the hand. */
    static void loose(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 2, 13, 1, 9, 3)) {
            Bot a = s.bots.get(0), b = s.bots.get(1);
            int[] items = puzzle(s, 9, "items");
            java.util.function.BiConsumer<Fix, ItemStack> toss = (f, st) -> t.run(() -> {
                Vec3 from = f.pos.add(f.front().scale(2.2)).add(0, 1.5, 0), to = f.pos.add(0, 1.3, 0);
                if (Services.items.spawn(t.level(), from, st, to.subtract(from).normalize().scale(0.45).add(0, 0.05, 0), a.player) == null) throw new AssertionError("refuse is not a loose item");
            });
            for (int i = 0; i < items.length; i++) {
                s.must(a, s.fix(9, Kind.INTAKE), 0);
                ItemStack junk = s.held(a); s.empty(a);
                int right = TaskItems.variant(junk) / 3, n = i;
                if (i == 0) {
                    toss.accept(s.fix(9, Kind.BIN, (right + 1) % 3), junk);
                    t.until(60, "wrong bin jams", () -> s.fix(9, Kind.LEVER).get("jam") == 1);
                    s.must(a, s.fix(9, Kind.LEVER), 0);
                    s.must(a, s.fix(9, Kind.INTAKE), 0);
                    junk = s.held(a); s.empty(a); right = TaskItems.variant(junk) / 3;
                }
                toss.accept(s.fix(9, Kind.BIN, right), junk);
                t.until(60, "thrown refuse " + i + " counts", () -> s.fix(9, Kind.LEVER).get("left") == items.length - n - 1);
            }
            s.must(b, s.fix(9, Kind.LEVER), 0); t.ticks(42); s.finished(9);
            t.check(s.round.lastWho.contains(a.id()), "the thrower is credited");

            Fix panel = s.fix(3, Kind.POWER_PANEL);
            Puzzles.Power pw = puzzle(s, 3, "puzzle");
            s.must(a, panel, 5);
            ItemStack plug = s.held(a);
            s.empty(a);
            t.run(() -> { s.stand(b, panel, 5); b.player.getInventory().setItem(0, plug); b.player.getInventory().selected = 0; });
            t.ticks(30);
            t.check(TaskItems.is(s.held(b), TaskItems.PLUG) && panel.state.getIntArray("at")[0] == -2, "the cable follows whoever took it over");
            s.must(b, panel, pw.target()[0]);
            s.must(b, panel, 6);
            ItemStack far = s.held(b); s.empty(b);
            t.run(() -> Services.items.spawn(t.level(), new Vec3(0.5, 66, 0.5), far, Vec3.ZERO, b.player));
            t.ticks(30);
            t.check(panel.state.getIntArray("at")[1] == -1, "plug is home");
            t.check(t.get(() -> { for (var e : t.level().getAllEntities()) if (!(e instanceof ServerPlayer) && !e.isRemoved() && e.getPickResult() != null && TaskItems.is(e.getPickResult(), TaskItems.PLUG)) return false; return true; }), "no dead plug anywhere");

            t.run(() -> { a.player.getInventory().selected = 0; a.player.getInventory().setItem(0, TaskItems.of(TaskItems.CARTRIDGE, 0)); a.player.teleportTo(0.5, 64, 12.5); b.player.teleportTo(2.5, 64, 12.5); });
            t.ticks(12);
            t.run(() -> { b.clearInbox(); a.send(new com.dontmove.item.ItemNet.Action(77, com.dontmove.item.ItemNet.Req.DOWN, 0, 0, 0)); });
            t.ticks(4);
            t.check(t.get(() -> b.received(com.dontmove.item.ItemNet.Anim.class).stream().anyMatch(q -> q.act() == com.dontmove.item.ItemNet.Act.SWING)), "left click swings the component");
            t.check(TaskItems.is(s.held(a), TaskItems.CARTRIDGE), "and keeps it");
        }
    }

    /** Job 12 is listed once but marked in both of its rooms, and says nothing more. */
    static void marks(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 1, 3, 1, 1)) {
            t.run(() -> { s.bots.get(0).clearInbox(); s.m.begin(t.level(), 3, List.of(12, 1), Room.WASTE); });
            t.ticks(2);
            List<TaskNet.View> v = t.get(() -> s.bots.get(0).last(TaskNet.Views.class).list());
            t.check(v.stream().filter(q -> !q.extra()).count() == 2, "two jobs");
            List<TaskNet.View> more = v.stream().filter(TaskNet.View::extra).toList();
            t.check(more.size() == 1 && more.get(0).job() == 12 && more.get(0).room() == Room.ENGINEERING.ordinal() && more.get(0).quarters() == 0 && !more.get(0).done(), "one quiet mark in Engineering: " + more);
        }
    }

    /** Every workstation of every job against the authored blocks, props and hazards. */
    static void deck(TestCtx t) throws Exception {
        Integer[] all = new Integer[16]; for (int i = 0; i < 16; i++) all[i] = i + 1;
        try (Stage s = new Stage(t, 1, 7, 2, all)) {
            Bot a = s.bots.get(0);
            List<String> bad = t.get(() -> {
                List<String> out = new ArrayList<>();
                var level = t.level();
                Set<String> authored = new HashSet<>(); for (var q : Services.station.taskAnchors()) authored.add(q.name());
                if (authored.size() < 60) throw new DevMod.Skip("graybox deck");
                List<Fix> fixes = new ArrayList<>(); for (Job j : s.m.jobs()) fixes.addAll(j.fixes);
                for (Fix f : fixes) {
                    String n = f.job.number + "/" + f.kind + f.index;
                    var box = s.entity(f).getBoundingBox();
                    if (!level.noBlockCollision(null, box.deflate(0.04))) for (var shape : level.getBlockCollisions(null, box.deflate(0.04))) { out.add(n + " " + f.pos + " cuts into " + shape.bounds() + " " + level.getBlockState(net.minecraft.core.BlockPos.containing(shape.bounds().getCenter()))); break; }
                    // feet on something at all four corners and the middle
                    for (double[] c : new double[][]{{0, 0}, {-.42, -.42}, {.42, -.42}, {-.42, .42}, {.42, .42}}) {
                        Vec3 q = f.at(c[0] * f.kind.w, 0, c[1] * f.kind.d);
                        if (level.noBlockCollision(null, new net.minecraft.world.phys.AABB(q.x - .02, q.y - .06, q.z - .02, q.x + .02, q.y - .01, q.z + .02))) { out.add(n + " floats at " + q); break; }
                    }
                    for (var list : List.of(Services.station.propAnchors(), Services.station.weaponAnchors())) for (var p : list) if (box.inflate(0.2).contains(p.pos().add(0, .15, 0))) out.add(n + " swallows prop spot " + p.name() + " " + p.pos());
                    for (Fix g : fixes) if (g != f && f.kind != Kind.PATCH && g.kind != Kind.PATCH && box.deflate(.03).intersects(s.entity(g).getBoundingBox().deflate(.03))) out.add(n + " overlaps " + g.job.number + "/" + g.kind);
                    // a person can stand in front, look at every control and use it from there
                    double back = f.kind == Kind.CAL_PAD ? 0 : f.kind.solid ? f.kind.d / 32 + 0.75 : 1.3;
                    Vec3 at = f.pos.add(f.front().scale(back));
                    if (f.kind == Kind.CAL_READER) at = f.pos;
                    a.player.teleportTo(at.x, at.y + (f.kind == Kind.CAL_PAD ? 3 / 16.0 : 0), at.z);
                    var body = a.player.getBoundingBox().inflate(0.1, 0, 0.1).move(0, 0.01, 0);
                    if (!level.noBlockCollision(null, body)) out.add(n + " has no standing room");
                    for (Fix g : fixes) if (g != f && g.kind.solid && body.intersects(s.entity(g).getBoundingBox())) out.add(n + " user stands inside " + g.job.number + "/" + g.kind);
                    for (int p = 0; p < f.kind.parts.length; p++) {
                        Vec3 to = f.centre(p); a.look(to.x, to.y, to.z);
                        int hit = s.entity(f).part(a.player, null);
                        if (hit != p && f.kind != Kind.CAL_PAD) out.add(n + " part " + p + " hidden by " + hit);
                        if (a.player.getEyePosition().distanceTo(to) > 3.6) out.add(n + " part " + p + " out of reach");
                    }
                    if (f.kind.read > 0 || f.kind == Kind.CAL_MONITOR) {
                        Vec3 from = f.kind == Kind.CAL_MONITOR ? s.fix(16, Kind.CAL_READER).pos : f.pos.add(f.front().scale(2));
                        a.player.teleportTo(from.x, from.y, from.z);
                        if (!s.m.canView(a.player, f.job.screen(f), f.front())) out.add(n + " screen not visible from its reading spot");
                    }
                }
                // 16: nobody on or near the pad can see the display
                Fix pad = s.fix(16, Kind.CAL_PAD), mon = s.fix(16, Kind.CAL_MONITOR);
                for (double x = -1.4; x <= 1.4; x += .35) for (double z = -1.4; z <= 1.4; z += .35) for (double y : new double[]{0, .19, 1.4}) for (double sx = -28; sx <= 28; sx += 7) for (double sy = 20; sy <= 48; sy += 7) {
                    Vec3 eye = pad.pos.add(x, y + 1.62, z);
                    if (level.clip(new net.minecraft.world.level.ClipContext(eye, mon.at(sx, sy, 4), net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, a.player)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) { out.add("pad sees the display from " + eye); x = z = sx = 99; break; }
                }
                Vec3 r = s.fix(12, Kind.PRESS_READER).pos;
                t.log("12: reader to gauges " + (int) r.distanceTo(s.fix(12, Kind.PRESS_GAUGE, 0).pos) + " and " + (int) r.distanceTo(s.fix(12, Kind.PRESS_GAUGE, 1).pos) + " blocks; 02: valves " + (int) s.fix(2, Kind.VALVE, 0).pos.distanceTo(s.fix(2, Kind.VALVE, 2).pos) + " apart; 16: pad to reader " + (int) pad.pos.distanceTo(s.fix(16, Kind.CAL_READER).pos));
                return out;
            });
            for (String b : bad) t.log(b);
            t.check(bad.isEmpty(), bad.size() + " placement problems");
        }
    }

    static void cleaning(TestCtx t) throws Exception {
        try (Stage s = new Stage(t, 1, 1, 1, 1)) {
            for (Room room : Room.values()) if (room != Room.ATRIUM) for (long seed = 0; seed < 4; seed++) {
                long sd = seed;
                t.run(() -> {
                    s.round.settings = RoundSettings.DEFAULT.with(Setting.TASK_DIFFICULTY, 2);
                    s.m.begin(t.level(), sd, List.of(14), room);
                    var f = s.job(14).fixes;
                    if (f.size() != 10) throw new AssertionError("patches " + f.size());
                    for (Fix q : f) if (q.kind == Kind.PATCH && (Room.at(q.pos.x, q.pos.z) != room || q.pos.distanceTo(f.get(0).pos) > 9)) throw new AssertionError(room + " patch outside " + q.pos);
                    for (Fix q : f) if (q.kind == Kind.PATCH && !t.level().noBlockCollision(null, new net.minecraft.world.phys.AABB(q.pos.x - .7, q.pos.y + .05, q.pos.z - .7, q.pos.x + .7, q.pos.y + 1.8, q.pos.z + .7))) throw new AssertionError(room + " patch without room " + q.pos);
                });
            }
        }
    }
}
