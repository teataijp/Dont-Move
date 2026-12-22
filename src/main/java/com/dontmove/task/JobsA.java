package com.dontmove.task;

import com.dontmove.task.logic.Puzzles;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.*;
import java.util.stream.IntStream;

/** Jobs 01 to 08. */
final class JobsA {
    private JobsA() {}

    static CompoundTag tag(String k, int[] v) { CompoundTag t = new CompoundTag(); t.putIntArray(k, v); return t; }

    /** 01: meter doses into the vessel, bottle, analyse, deliver. */
    static final class Chemistry extends Job {
        final int[] formula = Puzzles.formula(r, diff);
        final int[] vessel = new int[4];
        final Fix dispenser = add(Kind.DISPENSER, "dispenser"), analyzer = add(Kind.ANALYZER, "analyzer"), delivery = add(Kind.DELIVERY, "delivery"), terminal = add(Kind.CHEM_TERMINAL, "terminal");
        int scan; int[] inside; boolean matched;

        Chemistry(TaskManager m, Random r) { super(m, 1, r); dispenser.put("v", vessel); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            if (f == dispenser) {
                int total = IntStream.of(vessel).sum();
                if (part < 4) {
                    if (total >= Puzzles.VESSEL) return refuse(p, "vessel_full");
                    vessel[part]++;
                    f.put("v", vessel).put("last", part).put("n", f.get("n") + 1);
                    credit(p);
                    return move(p, f, "pour", 0.8f + total * 0.03f, PRESS);
                }
                if (part == 4) {
                    if (TaskItems.is(held, TaskItems.FLASK)) { take(p, held); return move(p, f, "flush", 1, PRESS); }
                    if (total == 0) return refuse(p, "vessel_empty");
                    Arrays.fill(vessel, 0);
                    f.put("v", vessel);
                    return move(p, f, "flush", 1, PRESS);
                }
                if (total == 0) return refuse(p, "vessel_empty");
                if (!give(p, f, TaskItems.of(TaskItems.FLASK, 0, tag("v", vessel)))) return false;
                Arrays.fill(vessel, 0);
                f.put("v", vessel);
                return good(p, f, "bottle", PLACE);
            }
            if (f == analyzer) {
                if (inside == null) {
                    if (!TaskItems.is(held, TaskItems.FLASK)) return refuse(p, "need_flask");
                    inside = TaskItems.data(held).getIntArray("v");
                    if (inside.length != 4) { inside = null; return false; }
                    take(p, held);
                    matched = Arrays.equals(inside, formula);
                    scan = 40;
                    f.put("in", 1).put("res", 0).put("v", inside);
                    return move(p, f, "scan", 1, PLACE);
                }
                if (scan > 0) return refuse(p, "scanning");
                if (!give(p, f, TaskItems.of(TaskItems.FLASK, matched ? 1 : 0, tag("v", inside)))) return false;
                inside = null;
                f.put("in", 0).put("res", 0);
                return move(p, f, "bottle", 1.1f, PLACE);
            }
            if (f == delivery) {
                if (!TaskItems.is(held, TaskItems.FLASK)) return refuse(p, "need_flask");
                if (TaskItems.variant(held) != 1 || !Arrays.equals(TaskItems.data(held).getIntArray("v"), formula)) return bad(p, f, "not_approved");
                take(p, held);
                f.put("in", 1);
                good(p, f, "tube", PLACE);
                complete();
                return true;
            }
            return false;
        }
        @Override public void tick() {
            if (scan > 0 && --scan == 0) {
                analyzer.put("res", matched ? 1 : 2);
                if (matched) sound(analyzer, "chime", 0.8f, 1); else flash(analyzer);
            }
        }
        @Override public CompoundTag clue(Fix f) { return f == terminal ? tag("v", formula) : null; }
        @Override public float progress() { return inside != null && matched && scan == 0 ? 0.75f : inside != null ? 0.5f : IntStream.of(vessel).sum() > 0 ? 0.25f : 0; }
    }

    /** 02: three marked cartridges, then three people holding three coupled valves. */
    static final class ReactorJob extends Job {
        static final int HOLD = 100;
        final Puzzles.Reactor puzzle = Puzzles.reactor(r, diff);
        final int[] notch = puzzle.start().clone(), filled = new int[3], cool = new int[3];
        final Fix[] valve = new Fix[3];
        final Fix rack, core;
        int hold, clock;

        ReactorJob(TaskManager m, Random r) {
            super(m, 2, r);
            core = add(Kind.CORE, "core");
            rack = add(Kind.CARTRIDGE_RACK, "rack");
            for (int i = 0; i < 3; i++) {
                valve[i] = add(Kind.VALVE, "valve" + (i + 1), i);
                new Seat(valve[i], 2.4);
                valve[i].put("band", (int) Math.round(puzzle.band(i) * 10)).put("tol", (int) Math.round(puzzle.tolerance() * 10)).put("a", notch[i]);
            }
            core.put("m", puzzle.sockets()).put("f", filled);
            gauges();
        }
        double value(int i) { return Puzzles.coupled(i, notch) + Puzzles.drift(i, clock); }
        boolean inBand(int i) { return Math.abs(value(i) - puzzle.band(i)) <= puzzle.tolerance(); }
        void gauges() { for (int i = 0; i < 3; i++) valve[i].put("g", (int) Math.round(value(i) * 10)); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            if (f == rack) {
                if (cool[part] > 0) return refuse(p, "wait");
                if (!give(p, f, TaskItems.of(TaskItems.CARTRIDGE, part))) return false;
                cool[part] = 40;
                return move(p, f, "grab", 0.9f, PLACE);
            }
            if (f == core) {
                if (filled[part] != 0) return refuse(p, "socket_done");
                if (!TaskItems.is(held, TaskItems.CARTRIDGE)) return refuse(p, "need_cartridge");
                if (TaskItems.variant(held) != puzzle.sockets()[part]) return bad(p, f, "wrong_mark");
                take(p, held);
                filled[part] = 1;
                f.put("f", filled);
                return good(p, f, "socket", PLACE);
            }
            Seat s = seats.get(f.index);
            if (!s.claim(p)) return false;
            if (part == 2) return move(p, f, "grip", 1, TURN);
            int to = notch[f.index] + (part == 0 ? -1 : 1);
            if (Math.abs(to) > Puzzles.NOTCH) return refuse(p, "stop");
            notch[f.index] = to;
            f.put("a", to);
            credit(p);
            gauges();
            return move(p, f, "valve", 0.9f + to * 0.03f, TURN);
        }
        @Override public void tick() {
            clock++;
            for (int i = 0; i < 3; i++) if (cool[i] > 0) cool[i]--;
            if (clock % 4 == 0) gauges();
            boolean sockets = filled[0] + filled[1] + filled[2] == 3;
            if (allSeated() && sockets && inBand(0) && inBand(1) && inBand(2)) {
                if (++hold % 20 == 0) sound(core, "hum_up", 0.8f, 0.8f + hold / 250f);
            } else if (hold > 0) { hold = 0; sound(core, "hum_down", 0.6f, 1); }
            core.put("hold", hold * 5 / HOLD);
            for (Fix v : valve) v.put("hold", hold * 5 / HOLD);
            if (hold >= HOLD) { for (Seat s : seats) contributors.add(s.who); complete(); }
        }
        @Override public float progress() { return (filled[0] + filled[1] + filled[2]) * 0.25f; }
    }

    /** 03: five cables of different lengths. Everything is judged together when the breaker is thrown. */
    static final class PowerJob extends Job {
        final Puzzles.Power puzzle = Puzzles.power(r);
        /** at[plug]: -1 resting, -2 in a hand, otherwise the socket. */
        final int[] at = {-1, -1, -1, -1, -1}, serial = new int[5], lost = new int[5];
        final UUID[] holder = new UUID[5];
        final Fix panel = add(Kind.POWER_PANEL, "panel"), terminal = add(Kind.POWER_TERMINAL, "terminal");
        int issued;

        PowerJob(TaskManager m, Random r) {
            super(m, 3, r);
            int[] mark = new int[5];
            for (int i = 0; i < 5; i++) mark[puzzle.target()[i]] = i;
            panel.put("mark", mark).put("at", at).put("reach", puzzle.reach()).put("who", new int[5]); terminal.put("at", at);
        }
        int plugIn(int socket) { for (int i = 0; i < 5; i++) if (at[i] == socket) return i; return -1; }
        void show() {
            int[] who = new int[5];
            for (int i = 0; i < 5; i++) { ServerPlayer h = at[i] == -2 ? player(holder[i]) : null; who[i] = h == null ? 0 : h.getId(); }
            panel.put("at", at).put("who", who); terminal.put("at", at);
        }
        boolean pull(ServerPlayer p, int plug) {
            CompoundTag t = new CompoundTag();
            t.putInt("n", issued + 1);
            if (!TaskItems.stow(p, TaskItems.of(TaskItems.PLUG, plug, t))) return refuse(p, "hands_full");
            serial[plug] = ++issued; at[plug] = -2; holder[plug] = p.getUUID(); lost[plug] = 0;
            show();
            return move(p, panel, "unplug", 1, PLACE);
        }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            if (f == terminal) {
                for (int a : at) if (a < 0) return refuse(p, "plugs_open");
                int wrong = 0;
                for (int i = 0; i < 5; i++) if (at[i] != puzzle.target()[i]) wrong++;
                terminal.put("throw", terminal.get("throw") + 1);
                if (wrong == 0) { good(p, f, "breaker", PRESS); complete(); return true; }
                for (int i = 0; i < 5; i++) if (at[i] != puzzle.target()[i]) at[i] = -1;
                show();
                sound(panel, "spark", 1, 1);
                flash(panel);
                return bad(p, f, "miswired");
            }
            boolean plug = TaskItems.is(held, TaskItems.PLUG);
            int v = plug ? TaskItems.variant(held) : -1;
            boolean live = v >= 0 && v < 5 && at[v] == -2 && TaskItems.data(held).getInt("n") == serial[v];
            if (part >= 5) {
                int i = part - 5;
                if (plug) {
                    if (live && v != i) return refuse(p, "wrong_rest");
                    take(p, held);
                    if (live) { at[v] = -1; show(); }
                    return move(p, f, "unplug", 0.8f, PLACE);
                }
                if (at[i] != -1) return refuse(p, "cable_out");
                return pull(p, i);
            }
            int there = plugIn(part);
            if (!plug) return there < 0 ? refuse(p, "need_plug") : pull(p, there);
            if (!live) { take(p, held); return refuse(p, "dead_plug"); }
            if (there >= 0) return refuse(p, "socket_done");
            if (!puzzle.reaches(v, part)) return refuse(p, "cable_short");
            take(p, held);
            at[v] = part;
            show();
            return good(p, f, "plug", PLACE);
        }
        /** Cable ends snap home when they are dropped, pocket-swapped away for good, or stretched too far. */
        @Override public void tick() {
            for (int i = 0; i < 5; i++) {
                if (at[i] != -2) continue;
                ServerPlayer h = player(holder[i]);
                ItemStack s = h == null ? ItemStack.EMPTY : find(h, i);
                // Handed over or picked up by somebody else: the cable simply follows its new holder.
                if (s.isEmpty()) for (ServerPlayer q : level.players()) if (q != h && !find(q, i).isEmpty()) { h = q; holder[i] = q.getUUID(); s = find(q, i); show(); break; }
                boolean far = h != null && h.position().distanceToSqr(panel.pos) > 4.5 * 4.5;
                if (!s.isEmpty() && !far && TaskManager.able(h)) { lost[i] = 0; continue; }
                if (!s.isEmpty() && far) { s.shrink(1); m.note(h, "cable_snapped", false); lost[i] = 20; }
                if (++lost[i] < 20) continue;
                if (!s.isEmpty()) s.shrink(1);
                else reel(i);
                at[i] = -1; holder[i] = null;
                show();
                sound(panel, "unplug", 0.6f, 0.7f);
            }
        }
        /** A live end that was dropped or thrown goes home with its cable instead of lying about as a dead copy. */
        void reel(int plug) {
            for (var e : level.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(panel.pos, panel.pos).inflate(120))) {
                ItemStack s = e.getPickResult();
                if (s != null && !(e instanceof ServerPlayer) && TaskItems.is(s, TaskItems.PLUG) && TaskItems.variant(s) == plug && TaskItems.data(s).getInt("n") == serial[plug]) e.discard();
            }
        }
        ItemStack find(ServerPlayer h, int plug) {
            for (int k = 0; k < 2; k++) {
                ItemStack s = h.getInventory().getItem(k);
                if (TaskItems.is(s, TaskItems.PLUG) && TaskItems.variant(s) == plug && TaskItems.data(s).getInt("n") == serial[plug]) return s;
            }
            return ItemStack.EMPTY;
        }
        @Override public CompoundTag clue(Fix f) {
            if (f != terminal) return null;
            CompoundTag t = tag("t", puzzle.target());
            t.putIntArray("r", puzzle.reach());
            return t;
        }
        @Override public float progress() { int n = 0; for (int a : at) if (a >= 0) n++; return n / 6f; }
    }

    /** 04: read the ticket, cook one filling, stack, serve. */
    static final class Kitchen extends Job {
        static final int COOK = 90;
        final int window = (int) (120 / Math.max(0.6, diff));
        final int[] recipe = Puzzles.recipe(r, diff);
        final int[][] pan = {{-1, 0}, {-1, 0}};
        final List<Integer> stack = new ArrayList<>();
        final Fix stove = add(Kind.STOVE, "stove"), prep = add(Kind.PREP, "prep"), serve = add(Kind.SERVE, "serve"), order = add(Kind.ORDER, "order");

        Kitchen(TaskManager m, Random r) { super(m, 4, r); show(); }
        void show() {
            for (int i = 0; i < 2; i++) stove.put("p" + i, pan[i][0]).put("c" + i, pan[i][0] < 0 ? 0 : Math.min(70, pan[i][1] / 5));
            stove.put("w", window);
            prep.put("s", stack.stream().mapToInt(Integer::intValue).toArray());
        }
        int state(int t) { return t < COOK ? 0 : t < COOK + window ? 1 : 2; }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            boolean food = TaskItems.is(held, TaskItems.FOOD);
            int v = TaskItems.variant(held);
            if (f == stove) {
                if (part == 2) {
                    if (!food && !TaskItems.is(held, TaskItems.MEAL)) return refuse(p, "nothing_to_bin");
                    take(p, held);
                    return move(p, f, "bin", 1, PLACE);
                }
                int[] c = pan[part];
                if (c[0] < 0) {
                    if (!food || v % 3 != 0) return refuse(p, "need_raw");
                    take(p, held);
                    c[0] = v / 3; c[1] = 0;
                    show();
                    return good(p, f, "sizzle", PLACE);
                }
                if (!give(p, f, TaskItems.of(TaskItems.FOOD, c[0] * 3 + state(c[1])))) return false;
                c[0] = -1; c[1] = 0;
                show();
                return move(p, f, "plate", 1, PLACE);
            }
            if (f == prep) {
                if (part == 4 || part == 5) return give(p, f, TaskItems.of(TaskItems.FOOD, (part - 4) * 3)) && move(p, f, "grab", 1, PLACE);
                if (part == 7) {
                    if (food || TaskItems.is(held, TaskItems.MEAL)) { take(p, held); return move(p, f, "bin", 1, PLACE); }
                    if (stack.isEmpty()) return refuse(p, "nothing_to_bin");
                    stack.clear(); show();
                    return move(p, f, "bin", 1, PLACE);
                }
                boolean closed = stack.size() > 1 && stack.get(stack.size() - 1) == 0;
                if (part == 6 && !food) {
                    if (!closed) return refuse(p, "not_closed");
                    if (!give(p, f, TaskItems.of(TaskItems.MEAL, 0, tag("v", stack.stream().mapToInt(Integer::intValue).toArray())))) return false;
                    stack.clear(); show();
                    return move(p, f, "plate", 1.1f, PLACE);
                }
                if (closed || stack.size() >= 8) return refuse(p, "stack_done");
                int layer = part;
                if (part == 6) {
                    if (v % 3 == 0) return refuse(p, "still_raw");
                    if (v % 3 == 2) return refuse(p, "burnt");
                    layer = 4 + v / 3;
                }
                if (stack.isEmpty() && layer != 0) return refuse(p, "bun_first");
                if (part == 6) take(p, held);
                stack.add(layer); show();
                credit(p);
                return move(p, f, "stack", 0.9f + stack.size() * 0.06f, PLACE);
            }
            if (f == serve) {
                if (!TaskItems.is(held, TaskItems.MEAL)) return refuse(p, "need_meal");
                int[] v2 = TaskItems.data(held).getIntArray("v");
                take(p, held);
                if (!Arrays.equals(v2, recipe)) return bad(p, f, "wrong_order");
                f.put("s", v2);
                good(p, f, "bell", PRESS);
                complete();
                return true;
            }
            return false;
        }
        @Override public void tick() {
            boolean any = false;
            for (int[] c : pan) if (c[0] >= 0) {
                c[1]++; any = true;
                if (c[1] == COOK) sound(stove, "ding", 0.8f, 1.2f);
                if (c[1] == COOK + window) sound(stove, "burn", 0.9f, 1);
                if (c[1] % 30 == 0 && c[1] < COOK + window) sound(stove, "sizzle", 0.3f, 1.1f);
            }
            if (any) show();
        }
        @Override public CompoundTag clue(Fix f) { return f == order ? tag("v", recipe) : null; }
        @Override public float progress() { return Math.min(0.75f, stack.size() / (float) recipe.length * 0.75f); }
    }

    /** 05: read the manifest, put the right crate on each pad. */
    static final class CargoJob extends Job {
        final Puzzles.Cargo puzzle = Puzzles.cargo(r);
        final int[] out = new int[6], on = {-1, -1, -1};
        final net.minecraft.world.phys.Vec3[] still = new net.minecraft.world.phys.Vec3[3];
        final Fix[] pad = new Fix[3];
        final Fix shelf, manifest;

        CargoJob(TaskManager m, Random r) {
            super(m, 5, r);
            manifest = add(Kind.MANIFEST, "manifest");
            for (int i = 0; i < 3; i++) pad[i] = add(Kind.CARGO_PAD, "pad" + (i + 1), i).put("p", -1);
            shelf = add(Kind.PARCELS, "parcels");
            for (int i = 0; i < 6; i++) { var q = puzzle.parcels()[i]; shelf.put("s" + i, q.serial()).put("v" + i, q.stripe() * 4 + q.hazard()); }
            shelf.put("out", 0);
        }
        void show() { int b = 0; for (int i = 0; i < 6; i++) if (out[i] > 0 || on[0] == i || on[1] == i || on[2] == i) b |= 1 << i; shelf.put("out", b); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            boolean crate = TaskItems.is(held, TaskItems.PARCEL);
            if (f == shelf) {
                if (crate) { out[TaskItems.data(held).getInt("i") % 6] = 0; take(p, held); show(); return move(p, f, "crate", 0.9f, PLACE); }
                if ((shelf.get("out") >> part & 1) != 0) return refuse(p, "wait");
                CompoundTag t = new CompoundTag();
                t.putInt("i", part); t.putString("s", puzzle.parcels()[part].serial());
                if (!give(p, f, TaskItems.of(TaskItems.PARCEL, shelf.get("v" + part), t))) return false;
                out[part] = 160; show();
                return move(p, f, "crate", 1, PLACE);
            }
            if (f.kind != Kind.CARGO_PAD) return false;
            if (on[f.index] >= 0) return refuse(p, "socket_done");
            if (!crate) return refuse(p, "need_parcel");
            int i = TaskItems.data(held).getInt("i");
            if (i != puzzle.pads()[f.index]) return bad(p, f, "wrong_parcel");
            take(p, held);
            credit(p);
            m.work(p, PLACE);
            lock(f, i);
            return true;
        }
        @Override public void tick() {
            boolean c = false;
            for (int i = 0; i < 6; i++) if (out[i] > 0 && --out[i] == 0) c = true;
            if (c) show();
            if (level.getGameTime() % 10 == 0) for (Fix f : pad) if (on[f.index] < 0) resting(f);
        }
        /** The right crate counts however it got there: also one that was dropped or thrown and has come to rest on its pad. */
        private void resting(Fix f) {
            net.minecraft.world.phys.Vec3 was = still[f.index], now = null;
            for (var e : level.getEntities((net.minecraft.world.entity.Entity) null, f.entity == null ? f.kind.bounds(f.yaw).move(f.pos) : f.entity.getBoundingBox())) {
                ItemStack s = e.getPickResult();
                if (s == null || e.isRemoved() || !TaskItems.is(s, TaskItems.PARCEL) || TaskItems.data(s).getInt("i") != puzzle.pads()[f.index]) continue;
                now = e.position();
                if (was == null || was.distanceToSqr(now) > 1e-4) continue;
                e.discard();
                still[f.index] = null;
                lock(f, puzzle.pads()[f.index]);
                return;
            }
            still[f.index] = now;
        }
        private void lock(Fix f, int i) {
            on[f.index] = i;
            f.put("p", shelf.get("v" + i)).put("s", puzzle.parcels()[i].serial());
            f.state.putInt("good", (int) level.getGameTime());
            f.put("n", f.get("n") + 1);
            sound(f, "crate_lock", 0.7f, 1);
            show();
            if (on[0] >= 0 && on[1] >= 0 && on[2] >= 0) complete();
        }
        @Override public CompoundTag clue(Fix f) {
            if (f != manifest) return null;
            CompoundTag t = new CompoundTag();
            for (int i = 0; i < 3; i++) { var c = puzzle.clues()[i]; t.putString("s" + i, c.serial()); t.putInt("v" + i, c.stripe() * 4 + c.hazard()); }
            return t;
        }
        @Override public float progress() { int n = 0; for (int i : on) if (i >= 0) n++; return n / 3f; }
    }

    /** 06: balance two pairs in the rotor, spin, then pick the slide that matches the picture. */
    static final class Biology extends Job {
        final Puzzles.Bio puzzle = Puzzles.bio(r);
        int[] slides = puzzle.slides();
        final int[] slot = new int[4], out = new int[6];
        final Fix rotor = add(Kind.CENTRIFUGE, "centrifuge"), scope = add(Kind.MICROSCOPE, "microscope"), rack = add(Kind.SAMPLES, "samples");
        int spin, view, jam; boolean separated, balanced;

        Biology(TaskManager m, Random r) { super(m, 6, r); rack.put("w", puzzle.weights()).put("out", 0); rotor.put("s", slot); }
        void show() { int b = 0; for (int i = 0; i < 6; i++) if (out[i] > 0) b |= 1 << i; rack.put("out", b); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            boolean tube = TaskItems.is(held, TaskItems.SAMPLE);
            if (f == rack) {
                if (tube) { take(p, held); return move(p, f, "glass", 0.9f, PLACE); }
                if (out[part] > 0) return refuse(p, "wait");
                if (!give(p, f, TaskItems.of(TaskItems.SAMPLE, puzzle.weights()[part] - 1))) return false;
                out[part] = 100; show();
                return move(p, f, "glass", 1, PLACE);
            }
            if (f == rotor) {
                if (separated) return refuse(p, "separated");
                if (spin > 0) return refuse(p, "spinning");
                if (part == 4) {
                    for (int w : slot) if (w == 0) return refuse(p, "rotor_empty");
                    balanced = Puzzles.balanced(slot);
                    spin = balanced ? 80 : 30;
                    f.put("spin", balanced ? 1 : 2);
                    credit(p);
                    return move(p, f, "centrifuge", balanced ? 1 : 0.7f, PRESS);
                }
                if (tube) {
                    if (slot[part] != 0) return refuse(p, "socket_done");
                    slot[part] = TaskItems.variant(held) + 1;
                    take(p, held);
                    f.put("s", slot);
                    return good(p, f, "glass", PLACE);
                }
                if (slot[part] == 0) return refuse(p, "need_sample");
                if (!give(p, f, TaskItems.of(TaskItems.SAMPLE, slot[part] - 1))) return false;
                slot[part] = 0;
                f.put("s", slot);
                return move(p, f, "glass", 0.9f, PLACE);
            }
            if (!separated) return refuse(p, "no_slides");
            if (jam > 0) return refuse(p, "wait");
            if (part < 2) { view = Math.floorMod(view + (part == 0 ? -1 : 1), 4); f.put("view", view); return move(p, f, "slide", 1, PEER); }
            if (slides[view] == puzzle.reference()) { good(p, f, "chime", PEER); complete(); return true; }
            // Reshuffle so the answer cannot be found by elimination alone.
            for (int i = 3; i > 0; i--) { int j = r.nextInt(i + 1), t = slides[i]; slides[i] = slides[j]; slides[j] = t; }
            jam = 30;
            return bad(p, f, "wrong_slide");
        }
        @Override public void tick() {
            boolean c = false;
            for (int i = 0; i < 6; i++) if (out[i] > 0 && --out[i] == 0) c = true;
            if (c) show();
            if (jam > 0) jam--;
            if (spin > 0 && --spin == 0) {
                rotor.put("spin", 0);
                if (balanced) { separated = true; rotor.put("sep", 1); scope.put("sep", 1).put("view", view); sound(rotor, "chime", 0.8f, 1); }
                else flash(rotor);
            }
        }
        @Override public CompoundTag clue(Fix f) {
            if (f != scope || !separated) return null;
            CompoundTag t = tag("s", slides);
            t.putInt("ref", puzzle.reference());
            return t;
        }
        @Override public float progress() { if (separated) return 0.75f; int n = 0; for (int w : slot) if (w > 0) n++; return n * 0.125f; }
    }

    /** 07: set three dials per tray from the species card, wait for growth, harvest and hand in. */
    static final class Greenhouse extends Job {
        static final int GROW = 90;
        final Puzzles.Garden puzzle = Puzzles.garden(r);
        final int[][] set = new int[3][];
        final int[] grown = new int[3], in = new int[3];
        final Fix[] tray = new Fix[3];
        final Fix cards, basket;

        Greenhouse(TaskManager m, Random r) {
            super(m, 7, r);
            cards = add(Kind.CARDS, "cards");
            for (int i = 0; i < 3; i++) { set[i] = puzzle.start()[i].clone(); grown[i] = 25; tray[i] = add(Kind.TRAY, "tray" + (i + 1), i).put("sp", puzzle.species()[i]).put("l", set[i]).put("g", 5); }
            basket = add(Kind.HARVEST, "harvest");
            basket.put("sp", puzzle.species()).put("in", in);
        }
        boolean happy(int i) { return Arrays.equals(set[i], puzzle.need()[i]); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            if (f == basket) {
                if (!TaskItems.is(held, TaskItems.CROP)) return refuse(p, "need_crop");
                for (int i = 0; i < 3; i++) if (puzzle.species()[i] == TaskItems.variant(held)) {
                    if (in[i] != 0) return refuse(p, "have_crop");
                    take(p, held);
                    in[i] = 1; f.put("in", in);
                    good(p, f, "leaves", PLACE);
                    if (in[0] + in[1] + in[2] == 3) complete();
                    return true;
                }
                return refuse(p, "need_crop");
            }
            if (f.kind != Kind.TRAY) return false;
            int i = f.index;
            if (part < 3) {
                set[i][part] = (set[i][part] + 1) % 4;
                f.put("l", set[i]);
                credit(p);
                return move(p, f, "knob", 0.9f + set[i][part] * 0.1f, PRESS);
            }
            if (grown[i] < GROW) return refuse(p, happy(i) ? "growing" : "not_ripe");
            if (!give(p, f, TaskItems.of(TaskItems.CROP, puzzle.species()[i]))) return false;
            grown[i] = 30;
            f.put("g", 6);
            return good(p, f, "leaves", PLACE);
        }
        @Override public void tick() {
            for (int i = 0; i < 3; i++) {
                int was = grown[i];
                grown[i] = happy(i) ? Math.min(GROW, was + 1) : Math.max(0, was - 1);
                tray[i].put("g", grown[i] * 18 / GROW).put("ok", happy(i) ? 1 : 0);
                if (was < GROW && grown[i] == GROW) sound(tray[i], "ripe", 0.8f, 1);
            }
        }
        @Override public CompoundTag clue(Fix f) {
            if (f != cards) return null;
            CompoundTag t = tag("sp", puzzle.species());
            for (int i = 0; i < 3; i++) t.putIntArray("n" + i, puzzle.need()[i]);
            return t;
        }
        @Override public float progress() { return (in[0] + in[1] + in[2]) / 3f; }
    }

    /** 08: match the wave, then key in the code the receiver prints. */
    static final class CommsJob extends Job {
        final Puzzles.Comms puzzle = Puzzles.comms(r);
        final int[] dial = puzzle.start().clone();
        final List<Integer> typed = new ArrayList<>();
        final Fix dials = add(Kind.DIALS, "dials"), receiver = add(Kind.RECEIVER, "receiver"), screen = add(Kind.WAVE_SCREEN, "screen");
        boolean locked;

        CommsJob(TaskManager m, Random r) { super(m, 8, r); dials.put("d", dial).put("c", new int[0]); screen.put("d", dial); }

        @Override public boolean use(ServerPlayer p, Fix f, int part, ItemStack held) {
            if (f != dials) return false;
            if (part < 6) {
                if (locked) return refuse(p, "wave_locked");
                int k = part / 2, to = dial[k] + (part % 2 == 0 ? -1 : 1);
                if (k == 1) to = Math.floorMod(to, Puzzles.DIAL[1]);
                if (to < 0 || to >= Puzzles.DIAL[k]) return refuse(p, "stop");
                dial[k] = to;
                dials.put("d", dial); screen.put("d", dial);
                credit(p);
                move(p, f, "dial", 0.8f + to * 0.06f, PRESS);
                if (Arrays.equals(dial, puzzle.target())) {
                    locked = true;
                    dials.put("lock", 1); screen.put("lock", 1); receiver.put("lock", 1);
                    good(p, screen, "chime", PRESS);
                }
                return true;
            }
            if (!locked) return refuse(p, "wave_first");
            typed.add(part - 6);
            int[] now = typed.stream().mapToInt(Integer::intValue).toArray();
            if (now.length < 4) { dials.put("c", now); return move(p, f, "key", 0.9f + (part - 6) * 0.06f, PRESS); }
            typed.clear();
            if (!Arrays.equals(now, puzzle.code())) { dials.put("c", new int[0]); return bad(p, f, "wrong_code"); }
            dials.put("c", now);
            good(p, f, "key", PRESS);
            complete();
            return true;
        }
        @Override public CompoundTag clue(Fix f) { return f == screen ? tag("t", puzzle.target()) : f == receiver && locked ? tag("c", puzzle.code()) : null; }
        @Override public float progress() { return locked ? 0.5f + typed.size() * 0.1f : 0; }
    }
}
