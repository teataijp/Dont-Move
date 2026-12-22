package com.dontmove.dev;

import com.dontmove.api.*;
import com.dontmove.core.*;
import com.dontmove.player.Payloads;
import com.dontmove.player.Payloads.Act;
import com.dontmove.player.Slots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.*;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;

import java.util.*;

/** Player module fixtures. Rounds are faked so these run without the round module. */
public final class PlayerTests {
    static final class FakeRound implements RoundService {
        final Map<UUID, Participant> people = new LinkedHashMap<>();
        final Map<UUID, EnumMap<Stat, Double>> stats = new HashMap<>();
        final List<String> deaths = new ArrayList<>();
        RoundPhase phase = RoundPhase.ACTIVE; int id = 41, ticks = 500;
        Participant add(Bot b, Role r) { var p = new Participant(b.id(), "x", r, new HealthPools(20, 40, 60)); people.put(b.id(), p); return p; }
        @Override public RoundPhase phase() { return phase; }
        @Override public int roundId() { return id; }
        @Override public int activeTicks() { return ticks; }
        @Override public Participant participant(UUID u) { return people.get(u); }
        @Override public Collection<Participant> participants() { return people.values(); }
        @Override public boolean isLiving(ServerPlayer p) { var r = people.get(p.getUUID()); return phase == RoundPhase.ACTIVE && r != null && r.alive; }
        @Override public boolean isGhost(UUID u) { var r = people.get(u); return r != null && !r.alive; }
        @Override public void onDeath(ServerPlayer p, Hit h) { var r = people.get(p.getUUID()); if (!r.alive) return; r.alive = false; deaths.add(p.getUUID() + ":" + r.form + ":" + r.stat(Stat.ROUNDS)); }
        @Override public void stat(UUID u, Stat s, double v) { if (u != null) stats.computeIfAbsent(u, k -> new EnumMap<>(Stat.class)).merge(s, v, Double::sum); }
        double stat(Bot b, Stat s) { return stats.getOrDefault(b.id(), new EnumMap<>(Stat.class)).getOrDefault(s, 0.0); }
    }

    static final class Noise implements NoiseService {
        final List<NoiseKind> kinds = new ArrayList<>();
        @Override public void player(Entity e, NoiseKind k, float r) { kinds.add(k); }
    }

    /** A half-block sized interactive entity. */
    static final class Probe extends Entity implements Interactive {
        int used;
        Probe(ServerLevel l, Vec3 at) { super(EntityType.INTERACTION, l); setPos(at); }
        @Override protected AABB makeBoundingBox() { return AABB.ofSize(position().add(0, 0.25, 0), 0.5, 0.5, 0.5); }
        @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
        @Override protected void readAdditionalSaveData(CompoundTag t) {}
        @Override protected void addAdditionalSaveData(CompoundTag t) {}
        @Override public Component prompt(Player p, ItemStack h, HitResult r) { return Component.literal("Probe"); }
        @Override public boolean interact(ServerPlayer p, ItemStack h, HitResult r) { used++; return true; }
    }
    static final class ProbeChest extends ChestBlockEntity implements Interactive {
        int used;
        ProbeChest(BlockPos p, BlockState s) { super(p, s); }
        @Override public Component prompt(Player p, ItemStack h, HitResult r) { return Component.literal("Probe"); }
        @Override public boolean interact(ServerPlayer p, ItemStack h, HitResult r) { used++; return true; }
    }

    private static void fixture(String name, DevMod.Test t) {
        DevMod.add("player/" + name, c -> {
            var round = Services.round; var noise = Services.noise; var body = Services.body; var alien = Services.alien; var items = Services.items;
            try { t.run(c); }
            finally { c.run(() -> { Services.round = round; Services.noise = noise; Services.body = body; Services.alien = alien; Services.items = items; }); }
        });
    }

    /** Player data persists between fixtures, so start each bot clean and near the centre where they see each other. */
    private static Bot bot(TestCtx t, String name) {
        Bot b = t.bot(name);
        t.run(() -> { b.player.getInventory().clearContent(); b.player.getInventory().selected = 0; b.player.teleportTo(0.5 + DevMod.BOTS.size() * 2, 64, 6.5); });
        return b;
    }

    /** Bots never acknowledge chunk batches, and entities are only tracked in chunks that were sent. Acknowledge for them. */
    private static void see(TestCtx t) throws InterruptedException {
        for (int i = 0; i < 20; i++) { t.run(() -> { for (Bot b : DevMod.BOTS) b.player.connection.handleChunkBatchReceived(new ServerboundChunkBatchReceivedPacket(64)); }); t.ticks(1); }
        // Visibility is only re-evaluated when somebody changes section.
        for (int dz : new int[]{-20, 20}) { t.run(() -> { for (Bot b : DevMod.BOTS) b.player.teleportTo(b.player.getX(), b.player.getY(), b.player.getZ() + dz); }); t.ticks(3); }
    }

    private static List<ClientboundSetEquipmentPacket> equipment(Bot b) {
        var out = new ArrayList<>(b.received(ClientboundSetEquipmentPacket.class));
        for (var m : b.received(ClientboundBundlePacket.class)) for (var x : m.subPackets()) if (x instanceof ClientboundSetEquipmentPacket e) out.add(e);
        return out;
    }

    private static FakeRound round(TestCtx t) { FakeRound r = new FakeRound(); t.run(() -> Services.round = r); return r; }
    private static void place(TestCtx t, Bot b, double x, double y, double z) { t.run(() -> { b.player.teleportTo(x, y, z); b.player.setDeltaMovement(Vec3.ZERO); }); }

    public static void register() {
        fixture("health-pools", t -> {
            Bot a = bot(t, "Ada"), b = bot(t, "Ben");
            FakeRound r = round(t);
            Participant alien = r.add(a, Role.ALIEN), citizen = r.add(b, Role.CITIZEN);
            int[] hitAt = {0};
            t.ticks(2);
            t.run(() -> {
                t.check(Services.health.hurt(a.player, Hit.of(12, DamageKind.KNIFE, b.id())), "hit lands");
                alien.form = Form.CREATURE;
                t.check(alien.health.hp(true) == 40, "transforming never heals or carries damage");
                Services.health.hurt(a.player, Hit.of(16, DamageKind.SHOTGUN, b.id()));
                hitAt[0] = t.server.getTickCount();
                t.near(alien.health.hp(false), 8, 0, "human pool"); t.near(alien.health.hp(true), 24, 0, "creature pool");
                t.check(alien.damageLockUntil == 500 + 200, "reversion locked for ten seconds on the active clock: " + alien.damageLockUntil);
                t.near(r.stat(b, Stat.DAMAGE_DEALT), 28, 1e-9, "dealt"); t.near(r.stat(a, Stat.DAMAGE_RECEIVED), 28, 1e-9, "received");
            });
            // Sampled against the server's own tick counter, because this thread may miss ticks while the server catches up.
            int samples = 0, elapsed = 0;
            while (elapsed < 110) {
                double[] v = t.get(() -> new double[]{t.server.getTickCount() - hitAt[0], alien.health.hp(false), alien.health.hp(true)});
                elapsed = (int) v[0]; int healed = Math.max(0, elapsed - 60);
                t.near(v[1], 8 + 0.1 * healed, 1e-6, "human pool " + elapsed + " ticks after the hit");
                t.near(v[2], 24 + 0.2 * healed, 1e-6, "creature pool " + elapsed + " ticks after the hit");
                samples++; t.ticks(1);
            }
            t.check(samples > 40, "sampled the whole recovery: " + samples);
            t.run(() -> {
                Services.health.hurt(b.player, Hit.of(5, DamageKind.PISTOL, b.id()));
                t.near(r.stat(b, Stat.DAMAGE_DEALT), 28, 1e-9, "hurting yourself earns nothing"); t.check(citizen.damageLockUntil == 0, "citizens carry no lock");
                Services.health.hurt(b.player, Hit.of(500, DamageKind.CLAW, a.id()));
                t.near(r.stat(a, Stat.DAMAGE_DEALT), 15, 1e-9, "overkill is not counted");
                t.check(r.deaths.size() == 1, "one death");
                t.check(!Services.health.hurt(b.player, Hit.of(5, DamageKind.CLAW, a.id())) && r.deaths.size() == 1, "ghosts cannot be hurt or killed twice");
                t.check(!Services.health.hurt(a.player, new Hit(Float.NaN, DamageKind.DEV, null, Vec3.ZERO, false)), "NaN refused");
                int lock = alien.damageLockUntil; r.ticks = 900;
                t.check(Services.health.hurt(a.player, Hit.of(0, DamageKind.TASER, b.id())) && alien.damageLockUntil == lock, "a taser dart wounds nobody");
                r.phase = RoundPhase.LOBBY;
                t.check(!Services.health.hurt(a.player, Hit.of(5, DamageKind.FALL, null)), "no damage in the lobby");
            });
            t.ticks(80);
            t.check(t.get(() -> citizen.health.hp(false)) == 0, "zero never regenerates");
        });

        fixture("vitals-private", t -> {
            Bot a = bot(t, "Ada"), b = bot(t, "Ben");
            FakeRound r = round(t); r.add(a, Role.ALIEN); r.add(b, Role.CITIZEN);
            t.ticks(7);
            t.run(() -> { a.clearInbox(); b.clearInbox(); Services.health.hurt(a.player, Hit.of(3, DamageKind.KNIFE, null)); });
            var mine = t.get(() -> a.last(Payloads.Vitals.class));
            t.check(mine != null && mine.health() == 17 && mine.other() == 40 && mine.otherMax() == 40, "alien sees both own pools at once: " + mine);
            t.ticks(6);
            t.check(t.get(() -> b.received(Payloads.Vitals.class)).stream().noneMatch(v -> v.health() != 20 || v.other() != -1), "citizen learns nothing about pools");
        });

        fixture("vanilla-off", t -> {
            Bot a = bot(t, "Ada"), b = bot(t, "Ben");
            FakeRound r = round(t); Participant p = r.add(a, Role.CITIZEN); r.add(b, Role.CITIZEN);
            place(t, a, 0.5, 64, 0.5); place(t, b, 1.3, 64, 0.5); t.ticks(3);
            t.run(() -> {
                var s = t.level().damageSources();
                for (var d : List.of(s.fall(), s.lava(), s.drown(), s.fellOutOfWorld(), s.genericKill(), s.playerAttack(b.player), s.starve())) t.check(!a.player.hurt(d, 1000), "vanilla damage refused: " + d.getMsgId());
                b.player.attack(a.player);
                a.player.knockback(1, 1, 0);
                t.check(a.player.getHealth() == a.player.getMaxHealth() && a.player.getDeltaMovement().horizontalDistance() < 1e-6, "no damage, no knockback");
                a.player.causeFallDamage(80, 1, s.fall());
                t.check(!a.player.addEffect(new MobEffectInstance(MobEffects.POISON, 200)), "effects refused");
                a.player.getFoodData().setFoodLevel(3); a.player.setHealth(4); a.player.igniteForSeconds(10);
                a.player.connection.handleInteract(ServerboundInteractPacket.createAttackPacket(b.player, false));
                t.check(p.health.hp(false) == 20, "pools untouched");
            });
            t.ticks(2);
            t.check(t.get(() -> a.player.getHealth() == a.player.getMaxHealth() && a.player.getFoodData().getFoodLevel() == 20 && !a.player.isOnFire() && a.player.isAlive()), "vanilla vitals held full");
            t.run(() -> {
                t.level().setBlockAndUpdate(new BlockPos(2, 64, 2), Blocks.CHEST.defaultBlockState());
                a.player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, new BlockPos(2, 64, 2), Direction.UP, 1));
                a.player.connection.handleUseItemOn(new ServerboundUseItemOnPacket(InteractionHand.MAIN_HAND, new BlockHitResult(new Vec3(2.5, 64.5, 2.5), Direction.UP, new BlockPos(2, 64, 2), false), 2));
                t.check(a.player.containerMenu == a.player.inventoryMenu, "vanilla containers stay shut");
                t.level().removeBlock(new BlockPos(2, 64, 2), false);
            });
            place(t, a, 0.5, 64, 0.5);
            t.run(() -> { a.physics = false; a.player.teleportTo(200, -40, 200); }); t.ticks(2);
            t.check(t.get(() -> a.player.getY() > 60), "falling out of the hull returns to an anchor");
        });

        fixture("slots", t -> {
            Bot a = bot(t, "Ada"), b = bot(t, "Ben");
            see(t);
            t.run(() -> {
                var inv = a.player.getInventory();
                inv.selected = 1;
                ItemStack first = new ItemStack(Items.IRON_SWORD), second = new ItemStack(Items.CLOCK);
                t.check(Slots.free(inv) == 1 && inv.add(first) && inv.getItem(1).is(Items.IRON_SWORD), "pickup prefers the selected hand");
                t.check(inv.add(second) && inv.getItem(0).is(Items.CLOCK), "then the other hand");
                ItemStack third = new ItemStack(Items.COMPASS);
                t.check(!inv.add(third) && third.getCount() == 1, "full hands refuse");
            });
            t.ticks(3);
            t.check(t.get(() -> b.received(ClientboundBundlePacket.class)).stream().anyMatch(m -> { for (var x : m.subPackets()) if (x instanceof ClientboundAddEntityPacket e && e.getId() == a.player.getId()) return true; return false; }), "Ben really sees Ada");
            t.run(b::clearInbox);
            // Swap the hidden slot: nobody else may hear of it.
            t.run(() -> a.player.getInventory().setItem(0, new ItemStack(Items.DIAMOND)));
            t.ticks(5);
            t.check(t.get(() -> equipment(b)).isEmpty(), "hidden slot never leaves the server");
            t.run(() -> a.player.connection.handleSetCarriedItem(new ServerboundSetCarriedItemPacket(0)));
            t.ticks(3);
            t.check(t.get(() -> equipment(b)).stream().anyMatch(e -> e.getSlots().stream().anyMatch(s -> s.getSecond().is(Items.DIAMOND))), "selected item is public");
            t.run(() -> {
                a.player.connection.handleSetCarriedItem(new ServerboundSetCarriedItemPacket(5));
                t.check(a.player.getInventory().selected == 0, "third slot refused");
                a.player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, Direction.UP));
                a.player.connection.handlePlayerAction(new ServerboundPlayerActionPacket(ServerboundPlayerActionPacket.Action.DROP_ITEM, BlockPos.ZERO, Direction.UP));
                t.check(a.player.getMainHandItem().is(Items.DIAMOND) && a.player.getOffhandItem().isEmpty(), "no offhand swap, no vanilla drop");
            });
            // Anything forced elsewhere comes back to a hand, or goes to the world exactly once.
            List<ItemStack> world = new ArrayList<>();
            t.run(() -> {
                Services.items = new ItemService() { @Override public Entity spawn(ServerLevel l, Vec3 p, ItemStack s, Vec3 v, ServerPlayer th) { world.add(s); return a.player; } };
                var inv = a.player.getInventory();
                inv.setItem(0, ItemStack.EMPTY); inv.setItem(20, new ItemStack(Items.BOOK)); inv.setItem(40, new ItemStack(Items.SHIELD)); inv.selected = 7;
            });
            t.ticks(2);
            t.run(() -> {
                var inv = a.player.getInventory(); int elsewhere = 0;
                for (int i = 2; i < inv.getContainerSize(); i++) if (!inv.getItem(i).isEmpty()) elsewhere++;
                t.check(elsewhere == 0 && inv.selected == 0, "only two slots exist");
                t.check(inv.getItem(0).is(Items.BOOK) && inv.getItem(1).is(Items.IRON_SWORD), "stray item moved to the free hand");
                t.check(world.size() == 1 && world.get(0).is(Items.SHIELD), "overflow entered the world once");
            });
        });

        fixture("interact", t -> {
            Bot a = bot(t, "Ada");
            FakeRound r = round(t); Participant p = r.add(a, Role.CITIZEN);
            place(t, a, 0.5, 64, 0.5);
            t.run(() -> a.physics = false);
            t.ticks(30);
            Probe near = t.get(() -> { Probe e = new Probe(t.level(), new Vec3(0.5, 65, 3.5)); t.level().addFreshEntity(e); return e; });
            Probe far = t.get(() -> { Probe e = new Probe(t.level(), new Vec3(0.5, 65, 9.5)); t.level().addFreshEntity(e); return e; });
            BlockPos box = new BlockPos(3, 65, 0);
            ProbeChest chest = t.get(() -> { t.level().setBlockAndUpdate(box, Blocks.CHEST.defaultBlockState()); ProbeChest c = new ProbeChest(box, t.level().getBlockState(box)); t.level().setBlockEntity(c); return c; });
            Runnable click = () -> a.send(new Payloads.Interact(r.id, near.getId(), BlockPos.ZERO, Direction.UP, near.getBoundingBox().getCenter()));
            Payloads.Interact onChest = new Payloads.Interact(41, -1, box, Direction.WEST, new Vec3(3.07, 65.5, 0.5));
            t.run(click); t.check(near.used == 1, "entity in reach");
            t.run(() -> a.send(onChest)); t.check(chest.used == 1, "block in reach");
            t.ticks(30);
            t.run(() -> {
                a.send(new Payloads.Interact(r.id, far.getId(), BlockPos.ZERO, Direction.UP, far.getBoundingBox().getCenter()));
                a.send(new Payloads.Interact(r.id, far.getId(), BlockPos.ZERO, Direction.UP, near.getBoundingBox().getCenter()));
                a.send(new Payloads.Interact(r.id, a.player.getId(), BlockPos.ZERO, Direction.UP, a.player.position()));
                a.send(new Payloads.Interact(r.id, -1, box, Direction.UP, new Vec3(Double.NaN, 0, 0)));
            });
            t.check(far.used == 0 && chest.used == 1, "too far, lying about the point, self and NaN are refused");
            t.ticks(30);
            t.run(() -> { r.id = 42; a.send(new Payloads.Interact(41, near.getId(), BlockPos.ZERO, Direction.UP, near.getBoundingBox().getCenter())); r.id = 41; });
            t.check(near.used == 1, "stale round id refused");
            t.run(() -> { p.alive = false; click.run(); p.alive = true; r.phase = RoundPhase.RESULTS; click.run(); r.phase = RoundPhase.ACTIVE; }); t.check(near.used == 1, "ghosts and results refused");
            t.ticks(30);
            t.run(() -> {
                Services.body = new BodyService() { @Override public boolean isRagdolled(UUID u) { return true; } }; click.run(); Services.body = new BodyService() {};
                Services.alien = new AlienService() { @Override public boolean isCaptured(UUID u) { return true; } }; click.run();
                Services.alien = new AlienService() { @Override public boolean isTransformed(UUID u) { return true; } }; click.run(); Services.alien = new AlienService() {};
            });
            t.check(near.used == 1, "ragdolled, captured and creature hands refused");
            t.ticks(30);
            t.run(() -> {
                for (int y = 64; y < 68; y++) for (int x = -1; x < 3; x++) { t.level().setBlockAndUpdate(new BlockPos(x, y, 2), Blocks.STONE.defaultBlockState()); t.level().setBlockAndUpdate(new BlockPos(2, y, x), Blocks.STONE.defaultBlockState()); }
                click.run(); a.send(onChest);
            });
            t.check(near.used == 1 && chest.used == 1, "walls block entities and blocks");
            t.run(() -> { for (int y = 64; y < 68; y++) for (int x = -1; x < 3; x++) { t.level().removeBlock(new BlockPos(x, y, 2), false); t.level().removeBlock(new BlockPos(2, y, x), false); } });
            t.ticks(30);
            t.run(() -> { for (int i = 0; i < 100; i++) click.run(); });
            t.check(near.used == 6, "a hundred clicks in one tick give five uses: " + near.used);
            t.ticks(30);
            t.run(() -> { r.phase = RoundPhase.LOBBY; r.people.clear(); click.run(); });
            t.check(near.used == 7, "lobby allows everyone");
            t.run(() -> { near.discard(); far.discard(); t.level().removeBlock(box, false); });
        });

        fixture("steps-and-stamina", t -> {
            Bot a = bot(t, "Ada");
            FakeRound r = round(t); Participant p = r.add(a, Role.CITIZEN);
            Noise n = new Noise(); t.run(() -> Services.noise = n);
            place(t, a, -20.5, 64, 0.5); t.ticks(10);
            t.run(n.kinds::clear); t.ticks(20); t.check(t.get(n.kinds::isEmpty), "standing still is silent");
            t.run(() -> a.walk = new Vec3(4.3 / 20, 0, 0)); t.ticks(40);
            t.run(() -> { t.check(n.kinds.size() >= 3 && n.kinds.stream().allMatch(k -> k == NoiseKind.WALK), "walking noise " + n.kinds); n.kinds.clear(); a.player.setSprinting(true); a.walk = new Vec3(7 / 20.0, 0, 0); });
            t.ticks(40);
            t.run(() -> { t.check(n.kinds.size() >= 4 && n.kinds.stream().allMatch(k -> k == NoiseKind.SPRINT), "sprint noise " + n.kinds); t.near(p.stamina, 1 - 40 / 240f, 0.02, "stamina drains over 12 s"); });
            t.run(() -> { a.player.setSprinting(false); a.player.setShiftKeyDown(true); a.player.setPose(net.minecraft.world.entity.Pose.CROUCHING); a.walk = new Vec3(0.1, 0, 0); n.kinds.clear(); });
            t.ticks(30);
            t.run(() -> { t.check(!n.kinds.isEmpty() && n.kinds.stream().allMatch(k -> k == NoiseKind.CROUCH), "crouch noise " + n.kinds); a.player.setShiftKeyDown(false); a.walk = Vec3.ZERO; });
            t.ticks(10); place(t, a, -20.5, 65.3, 0.5); t.run(n.kinds::clear); t.ticks(15);
            t.check(t.get(() -> n.kinds.equals(List.of(NoiseKind.LAND))), "one landing: " + n.kinds);
            // Carried without input, ragdolled, dead: silent.
            t.run(() -> { a.send(new Payloads.Intent((byte) 0)); a.walk = new Vec3(0.2, 0, 0); n.kinds.clear(); }); t.ticks(20);
            t.check(t.get(n.kinds::isEmpty), "a conveyor ride is silent");
            t.run(() -> { a.send(new Payloads.Intent((byte) Act.MOVING)); Services.body = new BodyService() { @Override public boolean isRagdolled(UUID u) { return true; } }; }); t.ticks(20);
            t.check(t.get(n.kinds::isEmpty), "ragdolls take no steps");
            t.run(() -> { Services.body = new BodyService() {}; p.alive = false; }); t.ticks(20);
            t.check(t.get(n.kinds::isEmpty), "ghosts take no steps");
            // Exhaustion is enforced by the server and food lifts it.
            t.run(() -> { p.alive = true; r.id++; }); place(t, a, -20.5, 64, 0.5); t.ticks(2);
            for (int leg = 0; leg < 3; leg++) { int d = leg % 2 == 0 ? 1 : -1; t.run(() -> { a.player.setSprinting(true); a.walk = new Vec3(0.35 * d, 0, 0); }); t.ticks(85); }
            t.check(t.get(() -> p.stamina < 0.01f && !a.player.isSprinting()), "server ends the sprint at zero: " + p.stamina);
            t.run(() -> { Services.health.feed(a.player, 0.5f, 100); t.near(p.stamina, 0.5, 0.02, "food"); a.player.setSprinting(true); }); t.ticks(3);
            t.check(t.get(a.player::isSprinting), "and running works again");
        });

        fixture("pointing", t -> {
            Bot a = bot(t, "Ada"), b = bot(t, "Ben");
            t.ticks(5);
            t.run(() -> { b.clearInbox(); a.send(new Payloads.Intent((byte) (Act.MOVING | Act.POINT))); }); t.ticks(3);
            t.check(t.get(() -> { var m = b.last(Act.class); return m != null && m.entityId() == a.player.getId() && m.flags() == Act.POINT; }), "everyone sees the arm go up");
            Bot late = bot(t, "Cy"); see(t);
            t.check(t.get(() -> late.received(Act.class)).stream().anyMatch(m -> m.entityId() == a.player.getId() && m.flags() == Act.POINT), "also those who arrive later");
            t.run(() -> a.player.getInventory().setItem(0, new ItemStack(Items.CLOCK))); t.ticks(3);
            t.check(t.get(() -> b.last(Act.class).flags() == 0), "an occupied hand cannot point");
            t.run(() -> a.send(new Payloads.Intent((byte) Act.INSPECT))); t.ticks(3);
            t.check(t.get(() -> b.last(Act.class).flags() == Act.INSPECT), "inspection is visible");
            t.run(() -> Services.body = new BodyService() { @Override public boolean isRagdolled(UUID u) { return true; } }); t.ticks(3);
            t.check(t.get(() -> b.last(Act.class).flags() == 0), "losing control lowers the hand");
        });

        fixture("surrender", t -> {
            Bot a = bot(t, "Ada"), b = bot(t, "Ben"); t.ticks(5);
            t.run(() -> { a.player.getInventory().setItem(0, Services.items.stack("wrench")); a.player.getInventory().setItem(1, Services.items.stack("mug")); b.clearInbox(); }); t.ticks(2);
            int before = t.get(() -> t.level().getEntitiesOfClass(com.dontmove.item.PropEntity.class, a.player.getBoundingBox().inflate(4)).size());
            t.run(() -> a.send(new Payloads.Intent((byte) (Act.MOVING | Act.SURRENDER)))); t.ticks(4);
            t.check(t.get(() -> a.player.getMainHandItem().isEmpty() && !a.player.getInventory().getItem(1).isEmpty()), "the held item is let go, the other slot is kept");
            t.check(t.get(() -> t.level().getEntitiesOfClass(com.dontmove.item.PropEntity.class, a.player.getBoundingBox().inflate(4)).size()) == before + 1, "it lies on the floor exactly once");
            t.check(t.get(() -> { var m = b.last(Act.class); return m != null && m.entityId() == a.player.getId() && m.flags() == Act.SURRENDER; }), "everyone sees the hands go up");
            t.run(() -> a.player.getInventory().selected = 1); t.ticks(3);
            t.check(t.get(() -> !a.player.getInventory().getItem(1).isEmpty() && b.last(Act.class).flags() == 0), "reaching for the other item lowers the hands and drops nothing");
            t.run(() -> a.player.getInventory().selected = 0); t.run(() -> a.send(new Payloads.Intent((byte) Act.SURRENDER))); t.ticks(3);
            t.check(t.get(() -> b.last(Act.class).flags() == Act.SURRENDER), "empty hands go up as well");
            t.run(() -> a.send(new Payloads.Intent((byte) 0))); t.ticks(3);
            t.check(t.get(() -> b.last(Act.class).flags() == 0), "and come down again");
        });
    }
}
