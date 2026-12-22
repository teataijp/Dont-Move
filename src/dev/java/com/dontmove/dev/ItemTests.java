package com.dontmove.dev;

import com.dontmove.api.*;
import com.dontmove.core.*;
import com.dontmove.item.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEquipmentPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/** T09, T16, T18 plus spam, disconnect and load fixtures, on a private platform high above the deck with stand-in services. */
public final class ItemTests {
    static final int X = 0, Y = 160, Z = 0;

    static final class Round implements RoundService {
        RoundPhase phase = RoundPhase.ACTIVE; final Map<UUID, Participant> ps = new LinkedHashMap<>(); final List<UUID> deaths = new ArrayList<>(); final EnumMap<Stat, Double> stats = new EnumMap<>(Stat.class);
        public RoundPhase phase() { return phase; }
        public int roundId() { return 7; }
        public Participant participant(UUID id) { return ps.get(id); }
        public Collection<Participant> participants() { return ps.values(); }
        public boolean isLiving(ServerPlayer p) { Participant q = ps.get(p.getUUID()); return phase == RoundPhase.ACTIVE && q != null && q.alive; }
        public void onDeath(ServerPlayer p, Hit hit) { Participant q = ps.get(p.getUUID()); if (q == null || !q.alive) return; q.alive = false; deaths.add(p.getUUID()); Services.items.dropAll(p); }
        public void stat(UUID id, Stat s, double a) { stats.merge(s, a, Double::sum); }
    }
    static final class Health implements HealthService {
        final Round r; final List<Hit> hits = new ArrayList<>(); final List<UUID> who = new ArrayList<>(); float fed;
        Health(Round r) { this.r = r; }
        public boolean hurt(ServerPlayer v, Hit h) {
            Participant q = r.ps.get(v.getUUID()); if (r.phase != RoundPhase.ACTIVE || q == null || !q.alive) return false;
            hits.add(h); who.add(v.getUUID()); if (q.health.damage(q.form.creaturePool(), h.hp())) r.onDeath(v, h); return true;
        }
        public void feed(ServerPlayer p, float s, int t) { fed += s; }
    }
    static final class Body implements BodyService {
        record Fall(UUID id, RagdollCause cause, Vec3 v, int lock) {} final List<Fall> falls = new ArrayList<>(); final Set<UUID> refuse = new HashSet<>();
        public boolean ragdoll(ServerPlayer p, RagdollCause c, Vec3 v, int lock, UUID src) { if (refuse.contains(p.getUUID())) return false; falls.add(new Fall(p.getUUID(), c, v, lock)); return true; }
    }
    static final class Alien implements AlienService {
        final Round r; final Body b; final List<String> log = new ArrayList<>(); Alien(Round r, Body b) { this.r = r; this.b = b; }
        public boolean isTransformed(UUID id) { Participant p = r.ps.get(id); return p != null && p.form != Form.HUMAN; }
        public boolean isCreature(UUID id) { Participant p = r.ps.get(id); return p != null && p.form == Form.CREATURE; }
        public void forceRevert(ServerPlayer p) { log.add("revert"); r.ps.get(p.getUUID()).form = Form.HUMAN; }
        public void stagger(ServerPlayer p, float s) { log.add("stagger " + (s >= 1 ? "heavy" : "light")); }
        public void release(UUID id) { log.add("release"); }
    }

    /** Installs stand-ins, builds the platform and restores everything afterwards. */
    static final class Rig implements AutoCloseable {
        final TestCtx t; final Round round = new Round(); final Health health = new Health(round); final Body body = new Body(); final Alien alien = new Alien(round, body);
        final RoundService r0 = Services.round; final HealthService h0 = Services.health; final BodyService b0 = Services.body; final AlienService a0 = Services.alien; final NoiseService n0 = Services.noise;
        final List<NoiseKind> world = new ArrayList<>(), loud = new ArrayList<>();
        Rig(TestCtx t) {
            this.t = t;
            t.run(() -> {
                Services.round = round; Services.health = health; Services.body = body; Services.alien = alien;
                Services.noise = new NoiseService() { public void world(ServerLevel l, Vec3 p, NoiseKind k, float s) { world.add(k); } public void player(Entity e, NoiseKind k, float s) { loud.add(k); } };
                Services.items.clearAll(t.level());
                for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) for (int y = -1; y < 6; y++) {
                    boolean rim = Math.abs(x) == 24 || Math.abs(z) == 24;
                    t.level().setBlock(new BlockPos(X + x, Y + y, Z + z), y < 0 ? Blocks.IRON_BLOCK.defaultBlockState() : rim && z < 0 ? Blocks.OAK_PLANKS.defaultBlockState() : rim ? Blocks.IRON_BLOCK.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                }
            });
        }
        Bot join(String name, Role role, double x, double z) {
            Bot b = t.bot(name);
            t.run(() -> { round.ps.put(b.id(), new Participant(b.id(), name, role, new HealthPools(20, 40, 60))); b.player.teleportTo(X + x, Y, Z + z); b.player.setYRot(180); b.player.setXRot(0); });
            return b;
        }
        ItemStack give(Bot b, String id) { return t.get(() -> { b.player.getInventory().selected = 0; ItemStack s = Services.items.stack(id); b.player.getInventory().setItem(0, s); return s; }); }
        void act(Bot b, ItemNet.Req r) { b.send(new ItemNet.Action(7, r, b.player.getInventory().selected, b.player.getYRot(), b.player.getXRot())); }
        List<PropEntity> props() { List<PropEntity> l = new ArrayList<>(); for (Entity e : t.level().getAllEntities()) if (e instanceof PropEntity p && p.solid()) l.add(p); return l; }
        int copies(String id) {
            int n = 0; for (PropEntity e : props()) if (e.def().id.equals(id)) n++;
            for (ServerPlayer p : t.level().players()) for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (PropItem.def(p.getInventory().getItem(i)) == Props.get(id)) n++;
            return n;
        }
        void heal() { for (var e : round.ps.entrySet()) { Participant o = e.getValue(); Participant n = new Participant(o.uuid, o.name, o.role, new HealthPools(20, 40, 60)); n.form = o.form; e.setValue(n); } health.hits.clear(); health.who.clear(); body.falls.clear(); alien.log.clear(); round.deaths.clear(); }
        public void close() { t.run(() -> { Services.items.clearAll(t.level()); Services.round = r0; Services.health = h0; Services.body = b0; Services.alien = a0; Services.noise = n0; for (int x = -24; x <= 24; x++) for (int z = -24; z <= 24; z++) for (int y = -1; y < 6; y++) t.level().setBlock(new BlockPos(X + x, Y + y, Z + z), Blocks.AIR.defaultBlockState(), 2); }); }
    }

    static PropEntity spawn(Rig g, String id, double x, double y, double z, Vec3 v) { return (PropEntity) Services.items.spawn(g.t.level(), new Vec3(X + x, Y + y, Z + z), Services.items.stack(id), v, null); }

    public static void register() {
        DevMod.add("item/T09-ownership", t -> { try (Rig g = new Rig(t)) { ownership(t, g); } });
        DevMod.add("item/T09-privacy", t -> { try (Rig g = new Rig(t)) { privacy(t, g); } });
        DevMod.add("item/T16-guns", t -> { try (Rig g = new Rig(t)) { guns(t, g); } });
        DevMod.add("item/T16-taser", t -> { try (Rig g = new Rig(t)) { taser(t, g); } });
        DevMod.add("item/T16-spawn", t -> { try (Rig g = new Rig(t)) { spawnRound(t, g); } });
        DevMod.add("item/T16-melee", t -> { try (Rig g = new Rig(t)) { melee(t, g); } });
        DevMod.add("item/T18-props", t -> { try (Rig g = new Rig(t)) { families(t, g); } });
        DevMod.add("item/T18-knife", t -> { try (Rig g = new Rig(t)) { knife(t, g); } });
        DevMod.add("item/T18-impacts", t -> { try (Rig g = new Rig(t)) { impacts(t, g); } });
        DevMod.add("item/T18-heads", t -> { try (Rig g = new Rig(t)) { heads(t, g); } });
        DevMod.add("item/T18-uses", t -> { try (Rig g = new Rig(t)) { uses(t, g); } });
        DevMod.add("item/spam", t -> { try (Rig g = new Rig(t)) { spam(t, g); } });
        DevMod.add("item/load-300", t -> { try (Rig g = new Rig(t)) { load(t, g); } });
    }

    static void ownership(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 1, 0), b = g.join("Ben", Role.CITIZEN, -1, 0), c = g.join("Cy", Role.CITIZEN, 0, 1);
        PropEntity e = t.get(() -> spawn(g, "wrench", 0, .5, -1, Vec3.ZERO));
        t.ticks(30);
        t.check(t.get(() -> e.resting()), "wrench came to rest");
        t.run(() -> {
            t.check(e.prompt(a.player, ItemStack.EMPTY, null) != null, "prompt with an empty hand");
            t.check(e.prompt(a.player, Services.items.stack("mug"), null) == null, "no prompt with a full hand");
            int won = 0; for (Bot p : List.of(a, b, c)) if (e.interact(p.player, ItemStack.EMPTY, null)) won++;
            t.check(won == 1, "exactly one winner, got " + won); t.check(g.copies("wrench") == 1, "one wrench exists");
        });
        t.ticks(2);
        // full hand cannot take, second slot can
        PropEntity m = t.get(() -> spawn(g, "mug", 1, .4, -1, Vec3.ZERO));
        t.ticks(20);
        t.run(() -> {
            Bot o = a.player.getInventory().getItem(0).isEmpty() ? b.player.getInventory().getItem(0).isEmpty() ? c : b : a;
            t.check(!m.interact(o.player, o.player.getInventory().getSelected(), null), "full hand refused");
            o.player.getInventory().selected = 1; t.check(m.interact(o.player, ItemStack.EMPTY, null), "any item fits the second slot");
            t.check(PropItem.def(o.player.getInventory().getItem(1)).id.equals("mug"), "second slot holds the mug");
        });
        // wheel during a wind-up cancels the blow
        t.run(() -> { a.player.teleportTo(X, Y, Z + 8.0); b.player.teleportTo(X, Y, Z + 6.6); c.player.teleportTo(X + 9, Y, Z + 9); g.heal(); });
        g.give(a, "crowbar"); t.ticks(8);
        t.run(() -> { a.look(X, Y + 1, Z + 6.6); g.act(a, ItemNet.Req.DOWN); }); t.ticks(1);
        t.run(() -> a.player.getInventory().selected = 1); t.ticks(12);
        t.check(g.health.hits.isEmpty(), "swapped away mid-swing deals nothing");
        // aiming never drops, fires or interacts; stale round ids and wrong slots are ignored
        g.give(a, "desert_eagle"); t.ticks(7);
        t.run(() -> { int ammo = PropItem.secret(a.player.getInventory().getItem(0)).ammo(); g.act(a, ItemNet.Req.AIM_ON); g.act(a, ItemNet.Req.AIM_OFF);
            a.send(new ItemNet.Action(6, ItemNet.Req.DOWN, 0, 180, 0)); a.send(new ItemNet.Action(7, ItemNet.Req.DOWN, 1, 180, 0)); a.send(new ItemNet.Action(7, ItemNet.Req.DOWN, 0, Float.NaN, 0));
            t.check(PropItem.secret(a.player.getInventory().getItem(0)).ammo() == ammo, "no shot from invalid requests"); });
    }

    static void privacy(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 0, 0), b = g.join("Ben", Role.CITIZEN, 0, -4);
        t.ticks(5); t.run(b::clearInbox);
        t.run(() -> { a.player.getInventory().setItem(0, Services.items.stack("mug")); a.player.getInventory().setItem(1, Services.items.stack("desert_eagle")); a.player.getInventory().selected = 0; });
        t.ticks(10);
        t.run(() -> { for (var p : b.received(ClientboundSetEquipmentPacket.class)) for (var s : p.getSlots()) t.check(PropItem.def(s.getSecond()) == null || PropItem.def(s.getSecond()).id.equals("mug"), "hidden slot leaked " + s); });
        t.run(() -> { a.player.getInventory().selected = 1; }); t.ticks(8);
        t.run(() -> {
            int real = PropItem.secret(a.player.getInventory().getItem(1)).ammo(); t.check(real >= 1, "loaded");
            var am = a.last(ItemNet.Ammo.class); t.check(am != null && am.rounds() == real, "owner sees the rounds left");
            t.check(b.received(ItemNet.Ammo.class).stream().allMatch(x -> x.rounds() < 0), "nobody else gets an ammo readout");
            // what actually crosses the wire
            var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), t.level().registryAccess());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, a.player.getInventory().getItem(1)); ItemStack back = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
            t.check(PropItem.secret(back).equals(Secret.HIDDEN), "ammo stripped from every stack packet");
            g.act(a, ItemNet.Req.DOWN);
        });
        t.ticks(3);
        t.run(() -> t.check(b.received(ItemNet.Shot.class).size() == 1, "shot is public"));
        t.run(() -> { g.act(a, ItemNet.Req.DROP); t.check(!g.props().isEmpty(), "dropped"); }); t.ticks(3);
        t.run(() -> { int n = 0; // the loose gun's own entity data, as encoded for an observer
            for (var p : b.received(ClientboundSetEntityDataPacket.class)) for (var v : p.packedItems()) if (v.value() instanceof ItemStack s && PropItem.def(s) != null) {
                var buf = new net.minecraft.network.RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), t.level().registryAccess()); ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, s); n++;
                t.check(PropItem.secret(ItemStack.OPTIONAL_STREAM_CODEC.decode(buf)).equals(Secret.HIDDEN), "loose gun hides its rounds"); }
            t.check(n > 0, "observer received the loose gun"); });
    }

    static void guns(TestCtx t, Rig g) throws Exception {
        t.run(() -> { // distribution on real stacks
            for (Gun gun : Gun.values()) { int[] c = new int[9]; for (int i = 0; i < 10000; i++) c[PropItem.secret(Services.items.stack(gun.id)).ammo()]++;
                for (int n = 1; n <= 7; n++) t.near(c[n] / 100.0, gun.odds(n), 2.2, gun + " odds of " + n); t.check(c[0] == 0, "never empty"); }
        });
        Bot a = g.join("Ada", Role.CITIZEN, 0, 0), b = g.join("Ben", Role.CITIZEN, 0, -6), c = g.join("Cy", Role.CITIZEN, 6, 0);
        ItemStack gun = g.give(a, "desert_eagle"); t.ticks(8);
        t.run(() -> { gun.set(ItemModule.SECRET.get(), new Secret(PropItem.serial(gun), 4)); g.act(a, ItemNet.Req.AIM_ON); });
        // body, then head
        t.run(() -> { a.look(X, Y + .9, Z - 6); g.act(a, ItemNet.Req.DOWN); g.act(a, ItemNet.Req.DOWN); g.act(a, ItemNet.Req.DOWN); });
        t.run(() -> { t.check(g.health.hits.size() == 1, "cadence blocks a burst: " + g.health.hits.size()); t.near(g.health.hits.get(0).hp(), 11, .01, "body damage"); t.check(!g.health.hits.get(0).head(), "body region"); t.check(g.body.falls.isEmpty(), "pistol does not ragdoll"); });
        t.ticks(9); t.run(() -> g.act(a, ItemNet.Req.DOWN)); t.check(g.health.hits.size() == 1, "still cycling before 11 ticks"); t.ticks(3);
        t.run(() -> { a.look(X, Y + 1.62, Z - 6); g.act(a, ItemNet.Req.DOWN); });
        t.run(() -> { Hit h = g.health.hits.get(1); t.near(h.hp(), 22, .01, "head doubles"); t.check(h.head(), "head region"); t.check(g.round.deaths.equals(List.of(b.id())), "fatal"); t.check(g.body.falls.isEmpty(), "a fatal hit never ragdolls"); });
        t.ticks(12);
        // spend the rest, transfer, inspect, swap: never refills
        t.run(() -> { a.look(X, Y + 3, Z - 20); g.act(a, ItemNet.Req.DOWN); }); t.ticks(12); t.run(() -> g.act(a, ItemNet.Req.DOWN)); t.ticks(12);
        t.check(t.get(() -> PropItem.secret(a.player.getInventory().getItem(0)).ammo()) == 0, "empty");
        double shots = g.round.stats.get(Stat.SHOTS);
        t.run(() -> { g.act(a, ItemNet.Req.DOWN); g.act(a, ItemNet.Req.INSPECT); a.player.getInventory().selected = 1; }); t.ticks(8);
        t.run(() -> a.player.getInventory().selected = 0); t.ticks(8); t.run(() -> { g.act(a, ItemNet.Req.DOWN); t.check(g.round.stats.get(Stat.SHOTS) == shots, "empty gun only clicks"); g.act(a, ItemNet.Req.DROP); }); t.ticks(40);
        t.run(() -> { PropEntity e = g.props().get(0); t.check(e.interact(c.player, ItemStack.EMPTY, null), "transferred"); ItemStack s = c.player.getInventory().getSelected(); t.check(PropItem.secret(s).ammo() == 0 && PropItem.serial(s) == PropItem.serial(gun), "same empty gun after transfer"); });
        // shotgun: one aggregated hit, survivors ragdoll
        t.run(() -> { g.heal(); b.player.teleportTo(X, Y, Z - 9.0); c.player.teleportTo(X + 12, Y, Z + 12); }); ItemStack sg = g.give(a, "shotgun"); t.ticks(8);
        t.run(() -> { sg.set(ItemModule.SECRET.get(), new Secret(PropItem.serial(sg), 3)); a.look(X, Y + .7, Z - 9); g.act(a, ItemNet.Req.DOWN); });
        t.run(() -> { t.check(g.health.hits.size() == 1, "pellets aggregate into one hit: " + g.health.hits.size()); float hp = g.health.hits.get(0).hp(); t.log("shotgun at 9 blocks from the hip: " + hp); t.check(hp >= 2 && hp <= 48, "damage range");
            if (g.round.deaths.isEmpty()) t.check(g.body.falls.size() == 1 && g.body.falls.get(0).cause() == RagdollCause.IMPACT, "survivor ragdolls"); g.heal(); b.player.teleportTo(X, Y, Z - 2.0); });
        t.ticks(27); t.run(() -> { a.look(X, Y + .8, Z - 2); g.act(a, ItemNet.Req.AIM_ON); g.act(a, ItemNet.Req.DOWN); t.near(g.health.hits.get(0).hp(), 24, 6, "all twelve pellets at two blocks"); t.check(g.round.deaths.size() == 1 && g.body.falls.isEmpty(), "point blank kills outright"); });
        // creature: staggers, second pool, never ragdolls
        t.run(() -> { g.heal(); g.round.ps.get(b.id()).form = Form.CREATURE; b.player.teleportTo(X, Y, Z - 4.0); }); t.ticks(27);
        t.run(() -> { a.look(X, Y + .8, Z - 4); g.act(a, ItemNet.Req.DOWN); t.check(g.alien.log.contains("stagger heavy") && g.body.falls.isEmpty(), "creature staggers " + g.alien.log); });
        // walls stop bullets
        t.run(() -> { g.heal(); g.round.ps.get(b.id()).form = Form.HUMAN; b.player.teleportTo(X, Y, Z - 6.0); for (int x = -2; x < 3; x++) for (int y = 0; y < 3; y++) t.level().setBlock(new BlockPos(X + x, Y + y, Z - 3), Blocks.GLASS.defaultBlockState(), 2); });
        ItemStack de = g.give(a, "desert_eagle"); t.ticks(8); t.run(() -> { a.look(X, Y + .9, Z - 6); g.act(a, ItemNet.Req.DOWN); t.check(g.health.hits.isEmpty(), "first surface wins"); });
    }

    static void taser(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 0, 0), cit = g.join("Ben", Role.CITIZEN, 0, -5), ali = g.join("Cy", Role.ALIEN, 8, -5), w = g.join("Dee", Role.CITIZEN, 4, 4);
        List<List<String>> seen = new ArrayList<>();
        for (Bot v : List.of(cit, ali)) {
            ItemStack s = g.give(a, "taser"); double x = v == cit ? X : X + 8;
            t.run(() -> { g.heal(); a.player.teleportTo(x, Y, Z); }); t.ticks(42);
            t.run(() -> { s.set(ItemModule.SECRET.get(), new Secret(PropItem.serial(s), 1)); w.clearInbox(); a.look(x, Y + .9, Z - 5); g.act(a, ItemNet.Req.AIM_ON); g.act(a, ItemNet.Req.DOWN); });
            t.ticks(4);
            t.run(() -> {
                t.check(g.health.hits.isEmpty(), "taser deals no damage"); t.check(g.body.falls.size() == 1 && g.body.falls.get(0).cause() == RagdollCause.TASER && g.body.falls.get(0).lock() == 60, "60 tick lock");
                t.check(!g.alien.log.contains("revert"), "human form is never reverted");
                List<String> l = new ArrayList<>(); for (var p : w.received(ItemNet.Anim.class)) l.add(p.act().name()); for (var p : w.received(ItemNet.Shot.class)) l.add("shot" + Arrays.toString(p.kinds())); for (var p : w.received(ItemNet.Effect.class)) l.add(p.fx().name()); seen.add(l);
            });
        }
        t.check(seen.get(0).equals(seen.get(1)) && !seen.get(0).isEmpty(), "citizen and disguised alien look identical: " + seen);
        // transformed: revert at once, then the lock lands when the body module accepts the human
        t.run(() -> { g.heal(); g.round.ps.get(ali.id()).form = Form.CREATURE; g.body.refuse.add(ali.id()); }); ItemStack s = g.give(a, "taser"); t.ticks(42);
        t.run(() -> { a.look(X + 8, Y + .9, Z - 5); g.act(a, ItemNet.Req.DOWN); t.check(g.alien.log.contains("release") && g.alien.log.contains("revert"), "override " + g.alien.log); }); t.ticks(5);
        t.check(g.body.falls.isEmpty(), "waits for the human body"); t.run(() -> g.body.refuse.clear()); t.ticks(3);
        t.check(g.body.falls.size() == 1 && g.body.falls.get(0).lock() == 60, "locked ragdoll after the forced revert");
        // beyond the cutoff
        t.run(() -> { g.heal(); ali.player.teleportTo(X + 8, Y, Z - 20.0); }); ItemStack far = g.give(a, "taser"); t.ticks(42);
        t.run(() -> { a.look(X + 8, Y + .9, Z - 20); g.act(a, ItemNet.Req.DOWN); t.check(g.body.falls.isEmpty(), "18 block cutoff"); });
    }

    static void spawnRound(TestCtx t, Rig g) throws Exception {
        g.join("Ada", Role.CITIZEN, 0, 0); // keeps the deck's entity sections visible, as any player on it does
        t.until(400, "deck chunks active", () -> { for (int x = -60; x <= 60; x += 12) for (int z = -60; z <= 60; z += 12) if (!t.level().isPositionEntityTicking(new BlockPos(x, 64, z))) return false; return true; });
        t.run(() -> {
            for (long seed = 0; seed < 12; seed++) {
                Services.items.clearAll(t.level()); Services.items.spawnRound(t.level(), seed);
                Map<String, Integer> n = new TreeMap<>(); for (PropEntity e : g.props()) n.merge(e.def().id, 1, Integer::sum);
                int guns = 0; for (Gun q : Gun.values()) { int k = n.getOrDefault(q.id, 0); t.check(k <= 1, "at most one " + q); guns += k; }
                t.check(guns >= 1, "a firearm every round"); t.check(n.getOrDefault("knife", 0) == 1 && n.getOrDefault("crowbar", 0) == 1, "one knife and one crowbar " + n);
                if (seed == 0) { int have = 0, all = 0; for (PropDef d : Props.ALL.values()) if (d.spawn) { all++; if (n.containsKey(d.id)) have++; } t.log("round has " + g.props().size() + " items, " + have + " of " + all + " kinds"); t.check(have > all * .8, "roster variety " + have + "/" + all); }
                String key = g.props().stream().map(e -> e.def().id + BlockPos.containing(e.position())).sorted().toList().toString();
                Services.items.clearAll(t.level()); t.check(g.props().isEmpty(), "cleared"); Services.items.spawnRound(t.level(), seed);
                t.check(key.equals(g.props().stream().map(e -> e.def().id + BlockPos.containing(e.position())).sorted().toList().toString()), "deterministic for a seed");
            }
        });
    }

    static void melee(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 0, 0), b = g.join("Ben", Role.ALIEN, 0, -1.8);
        for (String[] w : new String[][]{{"knife", "7"}, {"crowbar", "5"}}) {
            g.give(a, w[0]); t.ticks(8);
            t.run(() -> { g.heal(); b.player.teleportTo(X, Y, Z - 1.8); a.look(X, Y + 1.62, Z - 1.8); g.act(a, ItemNet.Req.DOWN); t.check(g.health.hits.isEmpty(), "wind-up first"); }); t.ticks(7);
            t.run(() -> { t.check(g.health.hits.size() == 1, w[0] + " hit once: " + g.health.hits.size()); t.near(g.health.hits.get(0).hp(), Double.parseDouble(w[1]), .01, "no melee head multiplier"); }); t.ticks(16);
        }
        t.run(() -> { g.heal(); g.round.ps.get(b.id()).form = Form.CREATURE; g.act(a, ItemNet.Req.DOWN); }); t.ticks(8);
        t.check(g.alien.log.contains("stagger heavy"), "crowbar staggers the creature"); t.ticks(16);
        t.run(() -> { g.heal(); g.round.ps.get(b.id()).form = Form.HUMAN; b.player.teleportTo(X, Y, Z - 3.9); g.act(a, ItemNet.Req.DOWN); }); t.ticks(9); t.check(g.health.hits.isEmpty(), "out of reach");
        t.ticks(16); t.run(() -> { g.world.clear(); a.player.setXRot(80); g.act(a, ItemNet.Req.DOWN); }); t.ticks(8); t.check(g.world.contains(NoiseKind.METAL) && g.loud.isEmpty(), "metal distraction at the place, not on the player");
        // captured players have no free hands
        t.run(() -> { g.heal(); a.look(X, Y + 1, Z - 1.8); b.player.teleportTo(X, Y, Z - 1.8); g.round.ps.get(a.id()).locomotion = Locomotion.CAPTURED; g.act(a, ItemNet.Req.DOWN); }); t.ticks(9); t.check(g.health.hits.isEmpty(), "no weapon-assisted escape");
    }

    static void families(TestCtx t, Rig g) throws Exception {
        g.join("Ada", Role.CITIZEN, 20, 20);
        List<PropEntity> l = t.get(() -> { List<PropEntity> o = new ArrayList<>(); int i = 0; for (String id : Props.ALL.keySet()) { o.add(spawn(g, id, -18 + (i % 10) * 3.4, 1.6, -14 + (i / 10) * 3.4, Vec3.ZERO)); i++; } return o; });
        t.ticks(260);
        t.run(() -> {
            int awake = 0;
            for (PropEntity e : l) {
                String id = e.def() == null ? "?" : e.def().id;
                t.check(e.solid(), id + " survived a drop"); t.check(e.getY() > Y - .01 && e.getY() < Y + 1.2, id + " lies on the floor, y=" + (e.getY() - Y));
                t.near(e.getBoundingBox().minY, Y, .06, id + " touches the floor"); if (!e.resting()) awake++;
                t.check(!(e.stack().getItem() instanceof Equipable) && e.stack().getEquipmentSlot() == null, id + " is not wearable"); t.check(e.stack().getMaxStackSize() == 1, id + " does not stack");
            }
            t.check(awake <= 3, awake + " props still awake"); t.check(!Props.ALL.containsKey("flashlight"), "no flashlight");
            PropEntity cone = l.stream().filter(e -> e.def().id.equals("traffic_cone")).findFirst().orElseThrow(); t.check(cone.rotation().transform(new org.joml.Vector3d(0, 1, 0)).y > .98, "cone stands");
        });
        // breakables
        t.run(() -> { g.world.clear(); Services.items.clearAll(t.level()); for (String id : new String[]{"mug", "plate", "vial", "specimen_jar", "sample_rack", "microscope_slide"}) spawn(g, id, -4 + g.props().size() * 1.5, 1.5, 0, new Vec3(0, -1, 0)); }); t.ticks(10);
        t.check(t.get(() -> g.props().isEmpty()), "ceramic and glass shatter"); t.check(!g.world.isEmpty(), "breaking makes noise");
        // losing support wakes a sleeper
        t.run(() -> t.level().setBlock(new BlockPos(X, Y + 1, Z), Blocks.IRON_BLOCK.defaultBlockState(), 2)); PropEntity s = t.get(() -> spawn(g, "toolbox", .5, 2.4, .5, Vec3.ZERO)); t.ticks(60);
        t.check(t.get(() -> s.resting() && s.getY() > Y + 2), "rests on the block"); t.run(() -> t.level().setBlock(new BlockPos(X, Y + 1, Z), Blocks.AIR.defaultBlockState(), 2)); t.ticks(50); t.near(t.get(() -> s.getBoundingBox().minY), Y, .06, "falls when the support is gone");
    }

    static void knife(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 0, -14), b = g.join("Ben", Role.CITIZEN, 12, -14);
        t.run(() -> { for (float yaw = -170; yaw < 180; yaw += 35) for (float pitch = -80; pitch <= 80; pitch += 40) { // model forward follows the view
            var q = new org.joml.Quaterniond().rotationYXZ(Math.toRadians(180 - yaw), Math.toRadians(-pitch), 0).transform(new org.joml.Vector3d(0, 0, -1)); Vec3 v = Vec3.directionFromRotation(pitch, yaw); t.near(q.x * v.x + q.y * v.y + q.z * v.z, 1, 1e-4, "facing"); } });
        g.give(a, "knife"); t.ticks(8);
        t.run(() -> { a.look(X, Y + 2, Z - 24); g.act(a, ItemNet.Req.CHARGE_ON); }); t.ticks(22); t.run(() -> g.act(a, ItemNet.Req.THROW)); t.ticks(25);
        t.run(() -> { PropEntity e = g.props().get(0); t.check(e.lodged(), "blade-first into planks lodges, at " + e.position()); t.check(Math.abs(e.getZ() - (Z - 23)) < .5, "blade is in the wall"); t.check(e.getY() > Y + .5, "hangs"); a.player.teleportTo(X, Y, Z - 21); t.check(e.interact(a.player, ItemStack.EMPTY, null), "pulled out"); });
        // metal rejects it
        t.run(() -> { a.player.teleportTo(X, Y, Z + 14); a.look(X, Y + 2, Z + 24); }); t.ticks(8); t.run(() -> g.act(a, ItemNet.Req.CHARGE_ON)); t.ticks(22); t.run(() -> g.act(a, ItemNet.Req.THROW)); t.ticks(80);
        t.run(() -> { PropEntity e = g.props().get(0); t.check(!e.lodged() && e.getY() < Y + .5, "bounces off metal"); Services.items.clearAll(t.level()); });
        // point-first body and head, then handle-first
        double[][] shots = {{.9, 8}, {1.62, 16}};
        for (double[] s : shots) {
            t.run(() -> { g.heal(); a.player.teleportTo(X, Y, Z); b.player.teleportTo(X, Y, Z - 5.0); }); g.give(a, "knife"); t.ticks(8);
            t.run(() -> { a.look(X, Y + s[0], Z - 5); g.act(a, ItemNet.Req.CHARGE_ON); }); t.ticks(22); t.run(() -> g.act(a, ItemNet.Req.THROW)); t.ticks(20);
            t.run(() -> { t.check(g.health.hits.size() == 1, "one hit, got " + g.health.hits); t.near(g.health.hits.get(0).hp(), s[1], .01, "blade-first at height " + s[0]); t.check(g.health.hits.get(0).kind() == DamageKind.KNIFE_THROW, "kind"); Services.items.clearAll(t.level()); });
        }
        t.run(() -> { g.heal(); var e = Services.items.spawn(t.level(), new Vec3(X, Y + 1, Z - 2), Services.items.stack("knife"), new Vec3(0, .05, -1.2), null);
            ((PropEntity) e).rotation(); }); t.ticks(1);
        t.ticks(15); t.run(() -> { for (Hit h : g.health.hits) t.check(h.hp() == 8 || h.hp() < 3, "random orientation is either point or blunt: " + h.hp()); });
    }

    static void impacts(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 0, 0), b = g.join("Ben", Role.CITIZEN, 0, -4), c = g.join("Cy", Role.ALIEN, 10, -4);
        Map<String, Double> dealt = new LinkedHashMap<>();
        for (String id : new String[]{"mug", "wrench", "bowling_ball", "toolbox", "fuel_container", "plush_toy", "foam_dart"}) {
            t.run(() -> { g.heal(); Services.items.clearAll(t.level()); a.player.teleportTo(X, Y, Z); b.player.teleportTo(X, Y, Z - 3.0); b.player.getInventory().setItem(0, Services.items.stack("spoon")); }); g.give(a, id); t.ticks(8);
            t.run(() -> { a.look(X, Y + 1, Z - 3); g.act(a, ItemNet.Req.CHARGE_ON); }); t.ticks(22); t.run(() -> g.act(a, ItemNet.Req.THROW)); t.ticks(40);
            t.run(() -> { double sum = 0; for (Hit h : g.health.hits) sum += h.hp(); dealt.put(id, sum); t.check(g.health.hits.size() <= 1, id + " damaged once per contact: " + g.health.hits.size());
                if (id.equals("toolbox")) { t.check(g.body.falls.size() == 1, "heavy hit knocks down"); t.check(b.player.getInventory().getItem(0).isEmpty() && g.copies("spoon") == 1, "held item ejected once"); }
                if (id.equals("mug")) t.check(!b.player.getInventory().getItem(0).isEmpty(), "light hit keeps the item"); });
        }
        t.log("thrown damage " + dealt);
        t.check(dealt.get("mug") > 0 && dealt.get("mug") < 3, "light mug"); t.check(dealt.get("fuel_container") >= 20, "fuel container kills"); t.check(dealt.get("plush_toy") == 0 && dealt.get("foam_dart") == 0, "toys are harmless"); t.check(dealt.get("bowling_ball") > dealt.get("wrench"), "mass matters");
        t.run(() -> { g.heal(); Services.items.clearAll(t.level()); g.round.ps.get(c.id()).form = Form.CREATURE; spawn(g, "bowling_ball", 10, 1, 0, new Vec3(0, .06, -1)); }); t.ticks(12);
        t.check(g.alien.log.contains("stagger heavy") && g.body.falls.isEmpty(), "creature staggered by a heavy object " + g.alien.log);
        // practice in the shuttle: bodies react, nothing hurts
        t.run(() -> { g.heal(); g.round.phase = RoundPhase.LOBBY; Services.items.clearAll(t.level()); spawn(g, "toolbox", 0, 1, 0, new Vec3(0, .06, -.9)); b.player.teleportTo(X, Y, Z - 3.0); a.player.teleportTo(X + 5, Y, Z); }); t.ticks(12);
        t.check(g.health.hits.isEmpty() && g.body.falls.size() == 1, "lobby throws do no damage"); t.run(() -> g.round.phase = RoundPhase.ACTIVE);
        // ball knocks pins over
        PropEntity[] pins = t.get(() -> { Services.items.clearAll(t.level()); b.player.teleportTo(X + 15, Y, Z + 15); PropEntity[] p = new PropEntity[3]; for (int i = 0; i < 3; i++) p[i] = spawn(g, "bowling_pin", -.3 + i * .3, .5, -8, Vec3.ZERO); return p; }); t.ticks(60);
        t.run(() -> spawn(g, "bowling_ball", 0, .3, -3, new Vec3(0, 0, -.7))); t.ticks(60);
        t.run(() -> { for (PropEntity p : g.props()) t.log(p.def().id + " " + p.position() + " up " + p.rotation().transform(new org.joml.Vector3d(0, 1, 0)).y + " rest " + p.resting()); });
        t.check(t.get(() -> { int d = 0; for (PropEntity p : pins) if (Math.abs(p.rotation().transform(new org.joml.Vector3d(0, 1, 0)).y) < .7 || p.position().distanceTo(new Vec3(X, p.getY(), Z - 8)) > .8) d++; return d; }) >= 1, "pins go down");
        t.check(g.loud.stream().noneMatch(k -> k == NoiseKind.METAL || k == NoiseKind.DROP || k == NoiseKind.IMPACT), "impacts never name a player");
    }

    /** Something thrown at a head knocks its owner over about seven times in ten; the same throw at the body, or a head merely brushed, does not. */
    static void heads(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 0, 0), b = g.join("Ben", Role.CITIZEN, 0, -4), c = g.join("Cy", Role.ALIEN, 10, -4);
        int[] fell = new int[3], struck = new int[1];
        for (int kind = 0; kind < 3; kind++) for (int i = 0; i < (kind == 0 ? 160 : 25); i++) {
            int k = kind; String id = i % 2 == 0 ? "mug" : "plush_toy";
            t.run(() -> { g.heal(); Services.items.clearAll(t.level()); a.player.teleportTo(X + 6, Y, Z); b.player.teleportTo(X, Y, Z - 3.0);
                Services.items.spawn(t.level(), new Vec3(X, Y + (k == 1 ? .85 : 1.68), Z - (k == 2 ? 2.4 : 1.6)), Services.items.stack(id), new Vec3(0, .03, k == 2 ? -.12 : -.75), a.player); });
            t.ticks(4);
            fell[kind] += t.get(() -> g.body.falls.size());
            if (kind == 0 && t.get(() -> g.props().isEmpty() || g.props().get(0).position().z > Z - 3 + .1)) struck[0]++;
        }
        t.log("fell " + Arrays.toString(fell) + " of 160 at the head, 25 at the body, 25 brushed; bounced off " + struck[0]);
        t.check(struck[0] > 150, "the throws arrive at the head: " + struck[0]);
        t.check(fell[0] >= 95 && fell[0] <= 129, "about 70 % of head hits knock over: " + fell[0] + " of 160");
        t.check(fell[1] == 0 && fell[2] == 0, "body hits and slow bumps of light things do not");
        t.run(() -> { g.heal(); Services.items.clearAll(t.level()); g.round.ps.get(c.id()).form = Form.CREATURE; }); t.ticks(2);
        for (int i = 0; i < 15; i++) { t.run(() -> Services.items.spawn(t.level(), new Vec3(X + 10, Y + 2.5, Z - 2), Services.items.stack("mug"), new Vec3(0, .03, -.9), a.player)); t.ticks(4); }
        t.check(t.get(() -> g.body.falls.isEmpty()), "the creature stays on its feet");
    }

    static void uses(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 0, 0), b = g.join("Ben", Role.CITIZEN, 0, -3), c = g.join("Cy", Role.ALIEN, 6, -3);
        // food and the peel
        g.give(a, "banana"); t.ticks(8); t.run(() -> g.act(a, ItemNet.Req.DOWN)); t.ticks(30);
        t.check(g.health.fed > .3, "food restores stamina"); t.check(t.get(() -> PropItem.def(a.player.getInventory().getSelected()).id.equals("banana_peel")), "leaves a peel");
        t.run(() -> { a.look(X, Y, Z - 6); g.act(a, ItemNet.Req.DROP); g.heal(); a.player.teleportTo(X + 4, Y, Z + 4); }); t.ticks(50);
        Vec3 peel = t.get(() -> g.props().get(0).position()); t.run(() -> { b.player.teleportTo(peel.x, Y, peel.z - 1.5); b.walk = new Vec3(0, 0, .2); }); t.ticks(20); t.run(() -> b.walk = Vec3.ZERO);
        t.run(() -> t.log("peel " + g.props().get(0).position() + " rest " + g.props().get(0).resting() + " walker " + b.player.position() + b.player.onGround()));
        t.check(g.body.falls.size() == 1 && g.body.falls.get(0).cause() == RagdollCause.KNOCKDOWN, "slipped once " + g.body.falls);
        t.run(() -> { Services.items.clearAll(t.level()); g.heal(); a.player.teleportTo(X, Y, Z); b.player.teleportTo(X, Y, Z - 3.0); });
        // scanner: a disguised alien reads exactly like a citizen, privately
        List<String> scans = new ArrayList<>(); g.give(a, "health_scanner"); t.ticks(8);
        for (Bot v : List.of(b, c)) { t.run(() -> { g.round.ps.get(v.id()).health.damage(false, 5); a.player.teleportTo(v.player.getX(), Y, Z); a.clearInbox(); b.clearInbox(); a.look(v.player.getX(), Y + 1, Z - 3); g.act(a, ItemNet.Req.DOWN); }); t.ticks(26);
            t.run(() -> { var s = a.last(ItemNet.Scan.class); t.check(s != null && !s.self(), "scan result"); scans.add(s.toString()); t.check(b.received(ItemNet.Scan.class).isEmpty(), "scan is private"); }); }
        t.check(scans.get(0).equals(scans.get(1)), "scanner never separates roles " + scans);
        // every primary action runs without error and leaves one item at most
        t.run(() -> a.player.teleportTo(X, Y, Z + 5));
        for (PropDef d : Props.ALL.values()) { g.give(a, d.id); t.ticks(6); t.run(() -> g.act(a, ItemNet.Req.DOWN)); t.ticks(4); t.run(() -> { g.act(a, ItemNet.Req.UP); g.act(a, ItemNet.Req.INSPECT); t.check(g.copies(d.id) <= 1 + (d.id.equals("foam_dart") ? 6 : 0), d.id + " not copied"); }); }
        // extinguisher pushes, launcher darts are harmless, phone rings later
        t.run(() -> { Services.items.clearAll(t.level()); g.heal(); a.player.teleportTo(X, Y, Z); b.player.teleportTo(X, Y, Z - 2.0); }); g.give(a, "extinguisher"); t.ticks(8);
        t.run(() -> { a.look(X, Y + 1, Z - 2); b.player.setDeltaMovement(Vec3.ZERO); g.act(a, ItemNet.Req.DOWN); }); t.ticks(6); t.check(t.get(() -> b.player.getDeltaMovement().z < -.03), "spray pushes"); t.run(() -> g.act(a, ItemNet.Req.UP));
        t.check(t.get(() -> PropItem.state(a.player.getInventory().getSelected())) > 0, "charge used");
        g.give(a, "foam_launcher"); t.ticks(8); t.run(() -> g.act(a, ItemNet.Req.DOWN)); t.ticks(20); t.check(t.get(() -> g.copies("foam_dart")) == 1 && g.health.hits.isEmpty(), "one harmless dart");
        t.run(() -> { PropEntity e = g.props().get(0); t.check(e.interact(a.player, a.player.getInventory().getSelected(), null), "dart reloads the toy"); t.check(g.copies("foam_dart") == 0, "dart consumed"); });
        g.give(a, "desk_phone"); t.ticks(8); t.run(() -> { g.act(a, ItemNet.Req.DOWN); g.act(a, ItemNet.Req.DROP); g.world.clear(); }); t.ticks(60); t.run(() -> g.world.clear()); t.ticks(60); t.check(g.world.contains(NoiseKind.IMPACT), "phone rings where it lies");
        // shaken soda becomes a rocket on impact
        ItemStack can = g.give(a, "soda"); t.run(() -> PropItem.state(can, 4)); t.ticks(8); t.run(() -> { a.look(X, Y, Z - 4); g.act(a, ItemNet.Req.CHARGE_ON); }); t.ticks(20); t.run(() -> { a.clearInbox(); g.act(a, ItemNet.Req.THROW); }); t.ticks(30);
        t.check(t.get(() -> a.received(ItemNet.Effect.class).stream().filter(e -> e.fx() == ItemNet.Fx.FOAM_JET).count()) > 5, "burst can sprays");
    }

    static void spam(TestCtx t, Rig g) throws Exception {
        Bot a = g.join("Ada", Role.CITIZEN, 0, 0), b = g.join("Ben", Role.CITIZEN, .5, -.5), c = g.join("Cy", Role.CITIZEN, -.5, -.5);
        ItemStack s = g.give(a, "crowbar"); int serial = PropItem.serial(s); Random r = new Random(5);
        for (int i = 0; i < 120; i++) {
            t.run(() -> {
                for (Bot p : List.of(a, b, c)) {
                    for (int k = 0; k < 3; k++) g.act(p, ItemNet.Req.values()[r.nextInt(ItemNet.Req.values().length)]);
                    if (r.nextInt(4) == 0) p.player.getInventory().selected = r.nextInt(2);
                    for (PropEntity e : g.props()) if (r.nextBoolean()) e.interact(p.player, p.player.getInventory().getSelected(), null);
                    if (r.nextInt(12) == 0) Services.items.dropAll(p.player); if (r.nextInt(9) == 0) Services.items.ejectVisible(p.player, new Vec3(0, .2, 0));
                    if (r.nextInt(15) == 0) p.player.drop(false); // vanilla Q
                }
            });
            t.ticks(1);
            if (i % 10 == 0) t.check(t.get(() -> g.copies("crowbar")) == 1, "exactly one crowbar at step " + i);
        }
        t.ticks(3); t.run(() -> { t.check(g.copies("crowbar") == 1, "one crowbar after the storm"); for (PropEntity e : g.props()) t.check(PropItem.serial(e.stack()) == serial, "same identity"); });
        // disconnect with both slots full, twice cleaned up
        t.run(() -> { Services.items.clearAll(t.level()); b.player.getInventory().setItem(0, Services.items.stack("knife")); b.player.getInventory().setItem(1, Services.items.stack("mug")); b.disconnect(); Services.items.dropAll(b.player); });
        t.check(t.get(() -> g.copies("knife") == 1 && g.copies("mug") == 1), "disconnect drops both items once");
        t.run(() -> { a.player.getInventory().clearContent(); a.player.getInventory().setItem(0, Services.items.stack("rubber_duck")); a.player.getInventory().setItem(1, Services.items.stack("plate"));
            g.round.onDeath(a.player, null); g.round.onDeath(a.player, null); Services.items.dropAll(a.player); g.act(a, ItemNet.Req.DROP); t.check(g.copies("rubber_duck") == 1 && g.copies("plate") == 1, "death drops once"); t.check(a.player.getInventory().isEmpty(), "ghost holds nothing"); });
        Bot again = t.bot("Ben"); t.run(() -> t.check(again.player.getInventory().isEmpty(), "rejoining restores nothing"));
    }

    static void load(TestCtx t, Rig g) throws Exception {
        for (int i = 0; i < 6; i++) g.join("Bot" + i, Role.CITIZEN, 18 - i * 2, 20);
        t.ticks(20); double idle = mspt(t, 40);
        t.run(() -> { List<String> ids = new ArrayList<>(Props.ALL.keySet()); Random r = new Random(9); for (int i = 0; i < 300; i++) spawn(g, ids.get(i % ids.size()), r.nextDouble() * 40 - 20, 1 + r.nextDouble() * 4, r.nextDouble() * 34 - 20, new Vec3(r.nextGaussian() * .2, 0, r.nextGaussian() * .2)); });
        double burst = mspt(t, 40); t.ticks(240); double rest = mspt(t, 60);
        int awake = t.get(() -> { int n = 0; for (PropEntity e : g.props()) if (!e.resting()) n++; return n; });
        t.log(String.format("tick ms: idle %.2f, 300 falling %.2f, 300 resting %.2f, awake %d of %d", idle, burst, rest, awake, t.get(() -> g.props().size())));
        t.check(burst - idle < 25, "falling props fit the tick budget"); t.check(rest - idle < 3, "resting props are nearly free"); t.check(awake < 12, "props sleep");
    }

    /** Average server tick cost over n ticks in milliseconds. */
    static double mspt(TestCtx t, int n) throws InterruptedException { t.ticks(n); return t.get(() -> { long[] v = t.server.getTickTimesNanos(); long s = 0; int k = Math.min(n, 100), at = t.server.getTickCount(); for (int i = 1; i <= k; i++) s += v[Math.floorMod(at - i, 100)]; return s / (double) k / 1e6; }); }
}
