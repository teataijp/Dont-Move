package com.dontmove.task;

import com.dontmove.api.Net;
import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.core.Locomotion;
import com.dontmove.core.Room;
import com.dontmove.task.logic.Puzzles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

import static com.dontmove.task.JobsA.tag;

/** Jobs 09 to 16. */
final class JobsB {
    private JobsB() {}

    /** 09: sort what the belt brings, then cycle disposal. The lever also clears a jam. */
    static final class WasteJob extends Job {
        final int[] items = Puzzles.waste(r, diff), away = new int[items.length], sorted = new int[items.length];
        final UUID[] taker = new UUID[items.length];
        final Fix[] bin = new Fix[3];
        final Fix intake = add(Kind.INTAKE, "intake"), lever;
        int cycle, jam = -1;

        WasteJob(TaskManager m, Random r) {
            super(m, 9, r);
            for (int i = 0; i < 3; i++) bin[i] = add(Kind.BIN, "bin" + (i + 1), i);
            lever = add(Kind.LEVER, "lever");
            show();
        }
        int next() { for (int i = 0; i < items.length; i++) if (sorted[i] == 0 && away[i] == 0) return i; return -1; }
        int count() { return Arrays.stream(sorted).sum(); }
        void show() {
            int n = next();
            intake.put("k", n < 0 ? -1 : items[n]).put("left", items.length - count());
            lever.put("full", count() == items.length ? 1 : 0).put("jam", jam >= 0 ? 1 : 0).put("left", items.length - count());
            for (Fix b : bin) b.put("jam", jam == b.index ? 2 : jam >= 0 ? 1 : 0);
        }
        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            boolean junk = TaskItems.is(held, TaskItems.REFUSE);
            if (f == intake) {
                int n = next();
                if (n < 0) return refuse(p, count() == items.length ? "pull_lever" : "belt_empty");
                CompoundTag t = new CompoundTag(); t.putInt("i", n);
                if (!give(p, f, TaskItems.of(TaskItems.REFUSE, items[n], t))) return false;
                away[n] = 240; taker[n] = p.getUUID(); show();
                return move(p, f, "belt", 1, PLACE);
            }
            if (f == lever) {
                if (cycle > 0) return refuse(p, "wait");
                lever.put("pull", lever.get("pull") + 1);
                if (jam >= 0) { jam = -1; show(); return good(p, f, "lever", TURN); }
                if (count() < items.length) return refuse(p, "not_sorted");
                cycle = 40; lever.put("run", 1);
                return good(p, f, "crush", TURN);
            }
            if (f.kind != Kind.BIN) return false;
            if (jam >= 0) return refuse(p, "jammed");
            if (!junk) return refuse(p, "need_refuse");
            int i = TaskItems.data(held).getInt("i"), kind = TaskItems.variant(held);
            take(p, held);
            if (i < 0 || i >= items.length || sorted[i] != 0) return refuse(p, "already_logged");
            if (kind / 3 != f.index) { jam = f.index; away[i] = 0; show(); return bad(p, f, "wrong_bin"); }
            sorted[i] = 1; show();
            f.put("got", f.get("got") + 1);
            return good(p, f, "bin", PLACE);
        }
        @Override public void tick() {
            boolean c = false;
            for (int i = 0; i < away.length; i++) if (away[i] > 0 && --away[i] == 0) c = true;
            if (c) show();
            if (jam < 0 && count() < items.length) for (Fix b : bin) if (jam < 0) thrown(b);
            if (cycle > 0 && --cycle == 0) complete();
        }
        /** Refuse that hits the upper half of a bin goes in, right bin or wrong, exactly as if it had been handed over. */
        private void thrown(Fix b) {
            AABB box = b.kind.bounds(b.yaw).move(b.pos).inflate(0.15);
            for (var e : level.getEntities((net.minecraft.world.entity.Entity) null, box)) {
                if (e instanceof ServerPlayer || e.isRemoved() || e.getY() < b.pos.y + 0.6) continue;
                ItemStack s = e.getPickResult();
                if (s == null || !TaskItems.is(s, TaskItems.REFUSE)) continue;
                int i = TaskItems.data(s).getInt("i");
                if (i < 0 || i >= items.length) continue;
                e.discard();
                if (sorted[i] != 0) continue;
                if (TaskItems.variant(s) / 3 != b.index) { jam = b.index; away[i] = 0; show(); flash(b); return; }
                sorted[i] = 1;
                if (taker[i] != null) contributors.add(taker[i]);
                b.state.putInt("good", (int) level.getGameTime());
                b.put("got", b.get("got") + 1).put("n", b.get("n") + 1);
                sound(b, "bin", 0.7f, 1);
                show();
            }
        }
        @Override public float progress() { return count() / (items.length + 1f); }
    }

    /** 10: line the three orbit rings up with their reference markers. */
    static final class Orbits extends Job {
        final Puzzles.Orbits puzzle = Puzzles.orbits(r, diff);
        final int[] angle = puzzle.start().clone();
        final Fix rings = add(Kind.RINGS, "rings");
        int hold;
        Orbits(TaskManager m, Random r) { super(m, 10, r); rings.put("a", angle).put("t", puzzle.target()); }
        int aligned() { int n = 0; for (int i = 0; i < 3; i++) if (Puzzles.gap(angle[i], puzzle.target()[i]) <= 4) n++; return n; }
        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            int before = aligned();
            Puzzles.turn(angle, part / 2, part % 2 == 0 ? -1 : 1);
            f.put("a", angle);
            credit(p);
            if (aligned() > before) sound(f, "tick_in", 0.8f, 1 + aligned() * 0.12f);
            return move(p, f, "ring", 0.8f + part / 2 * 0.15f, PRESS);
        }
        @Override public void tick() { if (aligned() == 3) { if (++hold >= 15) complete(); } else hold = 0; }
        @Override public float progress() { return aligned() * 0.25f; }
    }

    /** 11: charge marked cells and carry each to its socket before it is left on the charger too long. */
    static final class Batteries extends Job {
        final int[] marks = shuffle3(), on = new int[3], cool = new int[3];
        final Fix[] charger = new Fix[2], socket = new Fix[3];
        final Fix rack;
        final int[][] dock = new int[2][];
        final int[] full = new int[2];
        final Set<Integer> used = new HashSet<>();
        final double rate = 1000 / (100 * Math.max(0.6, diff));
        final double[] charge = new double[2];
        int issued;

        Batteries(TaskManager m, Random r) {
            super(m, 11, r);
            rack = add(Kind.CELL_RACK, "rack");
            for (int i = 0; i < 2; i++) charger[i] = add(Kind.CHARGER, "charger" + (i + 1), i).put("m", -1).put("q", 0);
            for (int i = 0; i < 3; i++) socket[i] = add(Kind.CELL_SOCKET, "socket" + (i + 1), i).put("m", marks[i]);
        }
        private int[] shuffle3() { List<Integer> l = new ArrayList<>(List.of(0, 1, 2)); Collections.shuffle(l, r); return l.stream().mapToInt(Integer::intValue).toArray(); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            boolean cell = TaskItems.is(held, TaskItems.CELL);
            CompoundTag d = cell ? TaskItems.data(held) : null;
            int mark = TaskItems.variant(held) / 2;
            if (f == rack) {
                if (cell && d.getInt("q") < 1000) { take(p, held); return move(p, f, "cell", 0.8f, PLACE); }
                if (cool[part] > 0) return refuse(p, "wait");
                if (!give(p, f, cellOf(part, ++issued, 0))) return false;
                cool[part] = 40;
                return move(p, f, "cell", 1, PLACE);
            }
            if (f.kind == Kind.CHARGER) {
                int i = f.index;
                if (dock[i] == null) {
                    if (!cell) return refuse(p, "need_cell");
                    if (d.getInt("q") >= 1000) return refuse(p, "cell_full");
                    dock[i] = new int[]{mark, d.getInt("u")};
                    charge[i] = d.getInt("q"); full[i] = 0;
                    take(p, held);
                    f.put("m", mark).put("q", (int) (charge[i] / 50));
                    return good(p, f, "cell", PLACE);
                }
                if (!give(p, f, cellOf(dock[i][0], dock[i][1], (int) charge[i]))) return false;
                dock[i] = null;
                f.put("m", -1).put("q", 0);
                return move(p, f, "cell", 1.2f, PLACE);
            }
            if (f.kind != Kind.CELL_SOCKET) return false;
            int i = f.index;
            if (on[i] != 0) return refuse(p, "socket_done");
            if (!cell) return refuse(p, "need_cell");
            if (mark != marks[i]) return bad(p, f, "wrong_mark");
            if (d.getInt("q") < 1000) return refuse(p, "cell_low");
            if (!used.add(d.getInt("u"))) return refuse(p, "already_logged");
            take(p, held);
            on[i] = 1;
            f.put("on", 1);
            good(p, f, "power_on", PLACE);
            if (on[0] + on[1] + on[2] == 3) complete();
            return true;
        }
        static ItemStack cellOf(int mark, int uid, int q) {
            CompoundTag t = new CompoundTag(); t.putInt("u", uid); t.putInt("q", q);
            return TaskItems.of(TaskItems.CELL, mark * 2 + (q >= 1000 ? 1 : 0), t);
        }
        @Override public void tick() {
            for (int i = 0; i < 3; i++) if (cool[i] > 0) cool[i]--;
            for (int i = 0; i < 2; i++) {
                if (dock[i] == null) continue;
                if (charge[i] < 1000) {
                    charge[i] = Math.min(1000, charge[i] + rate);
                    if (charge[i] >= 1000) { full[i] = 0; sound(charger[i], "charged", 0.9f, 1); }
                } else if (++full[i] >= 240) { full[i] = 0; charge[i] = 600; sound(charger[i], "vent", 0.9f, 1); }
                charger[i].put("q", (int) (charge[i] / 50)).put("hot", charge[i] >= 1000 && full[i] > 140 ? 1 : 0);
            }
        }
        @Override public float progress() { return (on[0] + on[1] + on[2]) / 3f; }
    }

    /** 12: one person reads both targets, two others hold a different pressure each. */
    static final class PressureJob extends Job {
        static final int HOLD = 60;
        final Puzzles.Pressure puzzle = Puzzles.pressure(r);
        final int[] set = puzzle.start().clone();
        final double[] now = {set[0], set[1]};
        final double tol = Math.max(1.5, Math.min(3.5, 2.5 / diff));
        final Fix reader = add(Kind.PRESS_READER, "reader");
        final Fix[] gauge = {add(Kind.PRESS_GAUGE, "gauge1", 0), add(Kind.PRESS_GAUGE, "gauge2", 1)};
        final Seat eyes = new Seat(reader, 2.0);
        final Seat[] hands = {new Seat(gauge[0], 2.4), new Seat(gauge[1], 2.4)};
        int hold;

        PressureJob(TaskManager m, Random r) { super(m, 12, r); show(); }
        void show() { for (int i = 0; i < 2; i++) gauge[i].put("g", (int) Math.round(now[i] * 10)).put("s", set[i]); }
        boolean steady(int i) { return Math.abs(now[i] - puzzle.target()[i]) <= tol; }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            if (f == reader) return eyes.claim(p) && move(p, f, "contact", 1, PRESS);
            Seat s = hands[f.index];
            if (!s.claim(p)) return false;
            if (part == 2) return move(p, f, "grip", 1, TURN);
            int to = set[f.index] + (part == 0 ? -4 : 4);
            if (to < 0 || to > 100) return refuse(p, "stop");
            set[f.index] = to;
            credit(p);
            show();
            return move(p, f, "valve", 0.8f + to * 0.004f, TURN);
        }
        @Override public void tick() {
            for (int i = 0; i < 2; i++) now[i] += Math.max(-1.2, Math.min(1.2, set[i] - now[i]));
            show();
            if (allSeated() && steady(0) && steady(1)) {
                if (++hold % 20 == 0) sound(reader, "hum_up", 0.7f, 0.9f + hold / 200f);
            } else if (hold > 0) { hold = 0; sound(reader, "hum_down", 0.6f, 1); }
            reader.put("hold", hold * 6 / HOLD);
            // Remote operators see the count running, never how near they are to a target.
            for (Fix g : gauge) g.put("hold", hold * 6 / HOLD);
            if (hold >= HOLD) { for (Seat s : seats) contributors.add(s.who); complete(); }
        }
        @Override public CompoundTag clue(Fix f) {
            if (f != reader) return null;
            CompoundTag t = tag("t", puzzle.target());
            t.putIntArray("g", new int[]{(int) Math.round(now[0]), (int) Math.round(now[1])});
            t.putInt("occ", (hands[0].who != null ? 1 : 0) | (hands[1].who != null ? 2 : 0));
            t.putInt("ok", (steady(0) ? 1 : 0) | (steady(1) ? 2 : 0));
            return t;
        }
        /** Only the person in contact with the panel, never an operator. */
        @Override public boolean reads(ServerPlayer p, Fix f) { return p.getUUID().equals(eyes.who); }
        /** The job spans two rooms, so both get a mark. */
        @Override public List<Fix> marks() { return List.of(gauge); }
        /** The presence of people is visible anyway; closeness to a target is not revealed. */
        @Override public float progress() { return 0; }
    }

    /** 13: build what the exploded blueprint shows, then drive the fastener. */
    static final class Assembly extends Job {
        final int[] plan = Puzzles.blueprint(r);
        final List<Integer> built = new ArrayList<>();
        final Fix bench = add(Kind.BENCH, "bench"), print = add(Kind.BLUEPRINT, "blueprint");
        Assembly(TaskManager m, Random r) { super(m, 13, r); show(); }
        void show() { bench.put("s", built.stream().mapToInt(Integer::intValue).toArray()); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            if (f != bench) return false;
            boolean piece = TaskItems.is(held, TaskItems.PART);
            if (part < 8) {
                if (piece) { take(p, held); return move(p, f, "metal", 0.8f, PLACE); }
                return give(p, f, TaskItems.of(TaskItems.PART, part)) && move(p, f, "metal", 1, PLACE);
            }
            if (part == 8) {
                if (!piece) return refuse(p, "need_part");
                if (built.size() >= 4) return refuse(p, "bench_full");
                int v = TaskItems.variant(held);
                for (int b : built) if (b % 4 == v % 4) return refuse(p, "have_part");
                take(p, held);
                built.add(v); show();
                return good(p, f, "assemble", PLACE);
            }
            if (part == 9) {
                if (built.isEmpty()) return refuse(p, "nothing_built");
                int v = built.get(built.size() - 1);
                if (!give(p, f, TaskItems.of(TaskItems.PART, v))) return false;
                built.remove(built.size() - 1); show();
                return move(p, f, "metal", 0.7f, PLACE);
            }
            if (built.size() < 4) return refuse(p, "parts_missing");
            f.put("drive", f.get("drive") + 1);
            for (int i = 0; i < 4; i++) if (built.get(i) != plan[i]) return bad(p, f, "misaligned");
            good(p, f, "ratchet", TURN);
            complete();
            return true;
        }
        @Override public CompoundTag clue(Fix f) { return f == print ? tag("v", plan) : null; }
        @Override public float progress() { return built.size() / 5f; }
    }

    /** 14: scrub every glowing patch in one department. */
    static final class Cleaning extends Job {
        static final int DIRT = 6;
        final Fix stand;
        final int[] dirt, next;
        int cool;

        Cleaning(TaskManager m, Random r, Room where) {
            super(m, 14, r);
            room = where;
            stand = add(Kind.TOOL_STAND, where.name().toLowerCase(Locale.ROOT));
            int n = Puzzles.patches(diff);
            dirt = new int[n]; next = new int[n];
            List<Vec3> at = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                Vec3 q = spot(at, i, n);
                at.add(q);
                dirt[i] = DIRT;
                Fix f = new Fix(this, Kind.PATCH, i, q, side(q));
                f.put("k", i < 3 ? i : r.nextInt(3)).put("d", DIRT);
                fixes.add(f);
            }
        }
        /** Turned so that somebody can stand in front of it. */
        private int side(Vec3 q) {
            int from = r.nextInt(360);
            for (int k = 0; k < 24; k++) {
                double a = Math.toRadians(from + k * 15), x = q.x - Math.sin(a) * 1.3, z = q.z + Math.cos(a) * 1.3;
                if (Math.hypot(x - stand.pos.x, z - stand.pos.z) > 1.2 && m.clear(new AABB(x - 0.45, q.y + 0.05, z - 0.45, x + 0.45, q.y + 1.9, z + 0.45))) return (from + k * 15) % 360;
            }
            return from;
        }
        /** Open floor in the same room, in plain view of the stand and clear of machinery and other patches. */
        private Vec3 spot(List<Vec3> others, int i, int n) {
            for (int t = 0; t < 240; t++) {
                double a = r.nextDouble() * Math.PI * 2, d = 1.8 + r.nextDouble() * (t < 120 ? 4.5 : 7);
                Vec3 q = stand.pos.add(Math.cos(a) * d, 0, Math.sin(a) * d);
                boolean free = Room.at(q.x, q.z) == room;
                for (Vec3 o : others) free &= o.distanceToSqr(q) > 1.7 * 1.7;
                for (Vec3 o : m.occupied()) free &= Math.hypot(o.x - q.x, o.z - q.z) > 2.2;
                for (var o : Services.station.taskAnchors()) free &= o.room() != room || Math.hypot(o.pos().x - q.x, o.pos().z - q.z) > 1.6;
                if (!free) continue;
                AABB body = new AABB(q.x - 0.72, q.y + 0.05, q.z - 0.72, q.x + 0.72, q.y + 1.9, q.z + 0.72), under = new AABB(q.x - 0.72, q.y - 0.3, q.z - 0.72, q.x + 0.72, q.y - 0.05, q.z + 0.72);
                if (!m.clear(body) || !m.floor(under) || !m.open(stand.pos.add(0, 1.2, 0), q.add(0, 0.6, 0))) continue;
                return q;
            }
            // Never unsolvable: a tidy arc right in front of the stand.
            double a = Math.toRadians(stand.yaw + (n == 1 ? 0 : -70 + 140.0 * i / (n - 1)));
            return stand.pos.add(-Math.sin(a) * 2, 0, Math.cos(a) * 2);
        }
        int left() { int n = 0; for (int d : dirt) if (d > 0) n++; return n; }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            boolean tool = TaskItems.is(held, TaskItems.SCRUBBER);
            if (f == stand) {
                if (tool) { take(p, held); return move(p, f, "grab", 0.8f, PLACE); }
                if (cool > 0) return refuse(p, "wait");
                if (!give(p, f, TaskItems.of(TaskItems.SCRUBBER, 0))) return false;
                cool = 40;
                return move(p, f, "grab", 1, PLACE);
            }
            int i = f.index;
            if (dirt[i] <= 0) return false;
            if (!tool) return refuse(p, "need_scrubber");
            if (next[i] > 0) return false;
            next[i] = 5;
            f.put("d", --dirt[i]);
            credit(p);
            move(p, f, "scrub", 0.9f + (DIRT - dirt[i]) * 0.04f, SCRUB);
            if (dirt[i] == 0) { good(p, f, "sparkle", SCRUB); if (left() == 0) complete(); }
            return true;
        }
        @Override public void tick() { if (cool > 0) cool--; for (int i = 0; i < next.length; i++) if (next[i] > 0) next[i]--; }
        @Override public float progress() { return 1 - left() / (float) dirt.length; }
    }

    /** 15: fresh filter, right temperature, right food in the right amount. */
    static final class Aquarium extends Job {
        final Puzzles.Aquarium puzzle = Puzzles.aquarium(r, diff);
        final Fix filter = add(Kind.FILTER, "filter"), heater = add(Kind.TEMPERATURE, "temperature"), feeder = add(Kind.FEEDER, "feeder"), card = add(Kind.AQUA_CARD, "card");
        /** 0 clogged, 1 empty, 2 fresh */
        int state, set = puzzle.start(), settle;
        double temp = set;
        final int[] fed = new int[3];

        Aquarium(TaskManager m, Random r) { super(m, 15, r); feeder.put("sp", puzzle.species()).put("fed", fed); filter.put("st", 0); show(); }
        void show() { heater.put("t", (int) Math.round(temp * 10)).put("s", set); }
        boolean warm() { return temp >= puzzle.low() - 0.05 && temp <= puzzle.high() + 0.05; }
        boolean satisfied() { for (int i = 0; i < 3; i++) if (fed[i] != (i == puzzle.feed() ? puzzle.portions() : 0)) return false; return true; }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            boolean cart = TaskItems.is(held, TaskItems.FILTER);
            if (f == filter) {
                if (part == 0) {
                    if (state == 0) {
                        if (!give(p, f, TaskItems.of(TaskItems.FILTER, 1))) return false;
                        state = 1; f.put("st", 1);
                        return good(p, f, "filter_out", PLACE);
                    }
                    if (state == 2) return refuse(p, "socket_done");
                    if (!cart) return refuse(p, "need_filter");
                    if (TaskItems.variant(held) != 0) return bad(p, f, "clogged");
                    take(p, held);
                    state = 2; f.put("st", 2);
                    return good(p, f, "filter_in", PLACE);
                }
                if (part == 1) return give(p, f, TaskItems.of(TaskItems.FILTER, 0)) && move(p, f, "grab", 1, PLACE);
                if (!cart) return refuse(p, "nothing_to_bin");
                take(p, held);
                return move(p, f, "bin", 1, PLACE);
            }
            if (f == heater) {
                int to = set + (part == 0 ? -1 : 1);
                if (to < 10 || to > 36) return refuse(p, "stop");
                set = to; show();
                credit(p);
                return move(p, f, "dial", 0.6f + to * 0.02f, PRESS);
            }
            if (f != feeder) return false;
            if (part == 3) {
                if (fed[0] + fed[1] + fed[2] == 0) return refuse(p, "nothing_to_skim");
                Arrays.fill(fed, 0); f.put("fed", fed);
                return move(p, f, "flush", 1.2f, PRESS);
            }
            if (fed[0] + fed[1] + fed[2] >= 6) return refuse(p, "skim_first");
            fed[part]++; f.put("fed", fed);
            f.put("n", f.get("n") + 1).put("last", part);
            settle = 30;
            credit(p);
            return move(p, f, "feed", 0.9f + part * 0.12f, PRESS);
        }
        @Override public void tick() {
            if (Math.abs(set - temp) > 0.01) { temp += Math.max(-0.15, Math.min(0.15, set - temp)); show(); }
            if (settle > 0) { settle--; return; }
            if (state == 2 && warm() && satisfied()) complete();
        }
        @Override public CompoundTag clue(Fix f) { return f == card ? tag("v", new int[]{puzzle.species(), puzzle.low(), puzzle.high(), puzzle.feed(), puzzle.portions()}) : null; }
        @Override public float progress() { return state == 2 ? 0.5f : state == 1 ? 0.25f : 0; }
    }

    /**
     * 16: the reader calls arrows, the operator on the pad enters them. An attempt belongs to one pair of people. When either
     * changes, leaves or is interrupted the sequence is thrown away, so nothing read earlier is ever useful on the pad.
     */
    static final class Calibration extends Job implements TaskManager.PadJob {
        final Fix pad = add(Kind.CAL_PAD, "pad"), monitor = add(Kind.CAL_MONITOR, "monitor"), spot = add(Kind.CAL_READER, "reader");
        UUID operator, reader;
        int[] seq; int at, pause; boolean spoiled;

        Calibration(TaskManager m, Random r) { super(m, 16, r); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            if (f != pad) return false;
            if (p.getUUID().equals(operator)) return false;
            if (operator != null) return refuse(p, "occupied");
            Participant q = Services.round.participant(p.getUUID());
            if (q != null && q.locomotion != Locomotion.NORMAL) return false;
            operator = p.getUUID();
            if (p.getUUID().equals(reader)) reader = null;
            restart();
            if (q != null) q.locomotion = Locomotion.PAD;
            pad.put("occ", p.getId());
            p.stopRiding();
            p.setDeltaMovement(Vec3.ZERO);
            anchor(p);
            tell(p, 0);
            return move(p, f, "pad_on", 1, PAD);
        }
        /** Rotation is sent as a relative change of zero, so the operator's camera never jumps. */
        private void anchor(ServerPlayer p) {
            p.connection.teleport(pad.pos.x, pad.pos.y + 3 / 16.0, pad.pos.z, p.getYRot(), p.getXRot(), RelativeMovement.ROTATION);
        }
        private void restart() { seq = null; at = 0; spoiled = false; pause = 0; }
        private void tell(ServerPlayer p, int result) { if (p != null) Net.to(p, new TaskNet.PadState(operator != null, reader != null, result)); }

        private void leavePad() {
            if (operator == null) return;
            ServerPlayer p = player(operator);
            Participant q = Services.round.participant(operator);
            if (q != null && q.locomotion == Locomotion.PAD) q.locomotion = Locomotion.NORMAL;
            operator = null;
            restart();
            pad.put("occ", 0);
            if (p != null) Net.to(p, new TaskNet.PadState(false, false, 0));
        }
        @Override public void release(UUID id) {
            if (id.equals(operator)) leavePad();
            if (id.equals(reader)) { reader = null; restart(); spot.put("occ", 0); tell(player(operator), 0); }
        }
        @Override public void discard() { leavePad(); }

        private boolean legitimate(ServerPlayer p) {
            if (p == null || p.level() != level || p.getUUID().equals(operator) || !TaskManager.able(p)) return false;
            double dx = p.getX() - spot.pos.x, dz = p.getZ() - spot.pos.z;
            return dx * dx + dz * dz <= 1.5 * 1.5 && Math.abs(p.getY() - spot.pos.y) < 2 && m.canView(p, screen(monitor), monitor.front());
        }

        @Override public void tick() {
            ServerPlayer op = player(operator);
            if (operator != null) {
                double dx = op == null ? 9 : op.getX() - pad.pos.x, dz = op == null ? 9 : op.getZ() - pad.pos.z, off = dx * dx + dz * dz;
                if (op == null || !TaskManager.able(op) || off > 1.4 * 1.4 || Math.abs(op.getY() - pad.pos.y) > 1.5) leavePad();
                else if (off > 0.1 * 0.1) anchor(op);
            }
            if (!legitimate(player(reader))) {
                UUID was = reader; ServerPlayer next = null;
                double best = 99;
                for (ServerPlayer p : level.players()) if (legitimate(p) && p.position().distanceToSqr(spot.pos) < best) { best = p.position().distanceToSqr(spot.pos); next = p; }
                reader = next == null ? null : next.getUUID();
                if (!Objects.equals(was, reader)) { restart(); spot.put("occ", next == null ? 0 : next.getId()); tell(player(operator), 0); if (next != null) sound(spot, "contact", 0.5f, 1.2f); }
            }
            if (pause > 0) { if (--pause == 0) restart(); return; }
            if (seq == null && operator != null && reader != null) {
                seq = Puzzles.sequence(r, Puzzles.arrows(diff)); at = 0; spoiled = false;
                sound(monitor, "sequence", 0.6f, 1);
            }
            monitor.put("live", seq != null ? 1 : 0);
        }
        @Override public void key(ServerPlayer p, int key) {
            if (!p.getUUID().equals(operator)) return;
            if (key == 4) { leavePad(); sound(pad, "pad_off", 0.6f, 1); return; }
            if (!TaskManager.able(p)) return;
            pad.put("k", key).put("n", pad.get("n") + 1);
            if (seq == null || pause > 0 || !legitimate(player(reader))) { move(p, pad, "pad_key", 0.7f, PAD); return; }
            if (seq[at] != key) {
                spoiled = true; pause = 16;
                flash(pad);
                m.work(p, PAD);
                tell(p, 2);
                return;
            }
            at++;
            move(p, pad, "pad_key", 1 + at * 0.05f, PAD);
            tell(p, 1);
            if (at < seq.length) return;
            contributors.clear();
            contributors.add(operator); contributors.add(reader);
            leavePad();
            complete();
        }
        @Override public Vec3 screen(Fix f) { return f.at(0, 34, 6); }
        /** The arrow list exists for exactly one person: whoever stands at the reader position in this attempt. */
        @Override public boolean reads(ServerPlayer p, Fix f) { return f == monitor && seq != null && p.getUUID().equals(reader) && !p.getUUID().equals(operator) && legitimate(p); }
        @Override public CompoundTag clue(Fix f) {
            if (f != monitor || seq == null) return null;
            CompoundTag t = tag("s", seq);
            t.putInt("i", at); t.putInt("x", spoiled ? 1 : 0);
            return t;
        }
        /** Never moves until done: the public list must not leak how an attempt is going. */
        @Override public float progress() { return 0; }
    }
}
