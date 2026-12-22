package com.dontmove.item;

import com.dontmove.api.Hit;
import com.dontmove.api.Interactive;
import com.dontmove.api.Net;
import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import com.dontmove.core.DamageKind;
import com.dontmove.core.NoiseKind;
import com.dontmove.core.RagdollCause;
import com.dontmove.core.Setting;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The one physical form of every loose item. The entity position is the object's centre. The server owns the rigid body and
 * streams moving transforms; sleeping objects cost one support check now and then and no traffic.
 */
public final class PropEntity extends Entity implements Interactive, PropBody.Listener {
    private static final EntityDataAccessor<ItemStack> STACK = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.ITEM_STACK);
    private static final EntityDataAccessor<Quaternionf> ROT = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.QUATERNION);
    private static final EntityDataAccessor<Boolean> LODGED = SynchedEntityData.defineId(PropEntity.class, EntityDataSerializers.BOOLEAN);
    public static final TagKey<Block> EMBEDDABLE = TagKey.create(Registries.BLOCK, com.dontmove.DontMove.id("embeddable"));
    private static final Set<SoundType> SOFT = Set.of(SoundType.WOOD, SoundType.BAMBOO_WOOD, SoundType.NETHER_WOOD, SoundType.CHERRY_WOOD, SoundType.WOOL, SoundType.GRASS,
            SoundType.WET_GRASS, SoundType.GRAVEL, SoundType.MOSS, SoundType.ROOTED_DIRT, SoundType.MUD, SoundType.PACKED_MUD, SoundType.AZALEA_LEAVES, SoundType.CHERRY_LEAVES, SoundType.SAND, SoundType.SPONGE, SoundType.WART_BLOCK);

    /** Objects saved by an earlier server run or an earlier round never come back. */
    private static final long SESSION = new java.util.SplittableRandom().nextLong();
    static int epoch;
    private static final Map<Level, List<PropEntity>> MOVING = new WeakHashMap<>();
    private static double[] solids = new double[6 * 128];
    private static int solidCount;

    private PropDef def;
    private @Nullable PropBody body;
    private boolean asleep, stale, taken;
    /** Items cleared while their chunk was out of sight remove themselves as soon as they tick again. */
    private final int born = epoch;
    private @Nullable UUID thrower; private int throwerId = -1;
    private int grace, soundAt = -100, noiseAt = -100, restTicks, burst;
    private Int2IntOpenHashMap touches;
    private @Nullable Entity support; private Vec3 supportPos = Vec3.ZERO;
    private @Nullable BlockPos lodgedIn;
    private List<ServerPlayer> near = List.of();

    // client interpolation
    private final ArrayDeque<double[]> frames = new ArrayDeque<>(4);
    public final Quaternionf rotO = new Quaternionf(), rotN = new Quaternionf();
    private boolean placed;

    public PropEntity(EntityType<? extends PropEntity> t, Level l) { super(t, l); noPhysics = true; }

    static @Nullable PropEntity create(ServerLevel level, Vec3 pos, ItemStack stack, Quaterniond rot, Vec3 vel, Vec3 spin, @Nullable ServerPlayer thrower) {
        PropEntity e = new PropEntity(ItemModule.PROP.get(), level);
        e.init(stack.copyWithCount(1));
        e.body.q.set(rot).normalize(); e.body.vx = vel.x; e.body.vy = vel.y; e.body.vz = vel.z; e.body.wx = spin.x; e.body.wy = spin.y; e.body.wz = spin.z;
        e.body.righting = vel.lengthSqr() < .09;
        if (thrower != null) { e.thrower = thrower.getUUID(); e.throwerId = thrower.getId(); e.grace = 7; }
        e.syncRot(); e.setPos(pos);
        if (!level.addFreshEntity(e)) return null;
        if (!(stack.getItem() instanceof PropItem)) Items.thin(level);
        return e;
    }

    private void init(ItemStack s) { entityData.set(STACK, s); def = PropItem.body(s); if (def != null) body = new PropBody(def); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(STACK, ItemStack.EMPTY); b.define(ROT, new Quaternionf()); b.define(LODGED, false); }

    // ---- shared state

    public ItemStack stack() { return entityData.get(STACK); }
    public @Nullable PropDef def() { return def; }
    public boolean lodged() { return entityData.get(LODGED); }
    public boolean resting() { return asleep; }
    public boolean solid() { return !isRemoved() && !taken && def != null && (level().isClientSide || born == epoch); }
    public @Nullable UUID thrower() { return thrower; }
    public Vec3 motion() { return body == null ? Vec3.ZERO : new Vec3(body.vx, body.vy, body.vz); }
    public Quaterniond rotation() { return body == null ? new Quaterniond(rotN) : new Quaterniond(body.q); }
    void state(int v) { ItemStack s = stack().copy(); PropItem.state(s, v); entityData.set(STACK, s); }

    /** World direction of the pointed end, or null for blunt objects. */
    @Nullable Vec3 tip() {
        if (def.tip == null || body == null) return null;
        Vector3d t = body.q.transform(new Vector3d(def.tip[0], def.tip[1], def.tip[2])); return new Vec3(t.x, t.y, t.z);
    }

    @Override protected AABB makeBoundingBox() {
        if (def == null) return super.makeBoundingBox();
        double[] h = {def.h(0), def.h(1), def.h(2)};
        Quaterniond q = body != null ? body.q : new Quaterniond(rotN);
        double a = PropBody.extent(q, h, 0, def.cylAxis(), def.sphere()), b = PropBody.extent(q, h, 1, def.cylAxis(), def.sphere()), c = PropBody.extent(q, h, 2, def.cylAxis(), def.sphere());
        return new AABB(getX() - a, getY() - b, getZ() - c, getX() + a, getY() + b, getZ() + c);
    }

    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (!level().isClientSide) return;
        if (key.equals(STACK)) { def = PropItem.body(stack()); setBoundingBox(makeBoundingBox()); }
        if (key.equals(ROT)) {
            Quaternionf q = entityData.get(ROT);
            if (!placed) { rotO.set(q); rotN.set(q); placed = true; setBoundingBox(makeBoundingBox()); }
            else if (frames.isEmpty()) rotN.set(q);
        }
    }

    @Override public boolean isPickable() { return solid(); }
    @Override public float getPickRadius() { return def == null ? 0 : (float) Math.max(.04, .16 - Math.min(def.h(0), Math.min(def.h(1), def.h(2)))); }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean hurt(DamageSource s, float a) { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isIgnoringBlockTriggers() { return true; }
    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int steps) {} // transforms arrive through ItemNet.Motion
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 80 * 80; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(.3); }
    @Override public ItemStack getPickResult() { return stack().copy(); }
    @Override protected Component getTypeName() { return def == null ? super.getTypeName() : stack().getHoverName(); }

    // ---- pick up

    @Override public @Nullable Component prompt(Player p, ItemStack held, HitResult hit) {
        if (!solid()) return null;
        if (held.isEmpty()) return p.getInventory().selected > 1 ? null : Component.translatable(lodged() ? "dontmove.item.pull" : "dontmove.item.take", stack().getHoverName());
        PropDef h = PropItem.def(held);
        return h != null && h.use.equals("foam") && def.id.equals("foam_dart") && PropItem.state(held) > 0 ? Component.translatable("dontmove.item.load") : null;
    }

    @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) { return Hands.take(p, this); }

    /** Hands over the only copy, or EMPTY when somebody else already has it. */
    ItemStack claim() {
        if (!solid()) return ItemStack.EMPTY;
        taken = true;
        ItemStack s = stack().copy();
        discard();
        return s;
    }

    // ---- simulation

    @Override public void tick() {
        if (level().isClientSide) { clientTick(); return; }
        if (stale || born != epoch || def == null || body == null) { discard(); return; }
        ServerLevel l = (ServerLevel) level();
        if (grace > 0) grace--;
        if (!def.use.isEmpty() && special(l)) return;
        if (lodgedIn != null) {
            if ((tickCount + getId()) % 10 == 0 && l.getBlockState(lodgedIn).getCollisionShape(l, lodgedIn).isEmpty()) { lodgedIn = null; entityData.set(LODGED, false); wake(); }
            return;
        }
        if (asleep) { rest(l); return; }
        simulate(l);
    }

    private void rest(ServerLevel l) {
        restTicks++;
        if (def.id.equals("foam_dart") && restTicks > 1200) { discard(); return; }
        if (support != null) {
            if (support.isRemoved()) { support = null; wake(); return; }
            Vec3 d = support.position().subtract(supportPos);
            if (d.lengthSqr() > 1e-8) {
                supportPos = support.position();
                if (d.lengthSqr() > .16) { support = null; wake(); return; }
                body.x += d.x; body.y += d.y; body.z += d.z; setPos(body.x, body.y, body.z); moving(l);
            }
        }
        if ((tickCount + getId()) % 12 == 0) {
            AABB b = getBoundingBox();
            AABB under = new AABB(b.minX, b.minY - .07, b.minZ, b.maxX, b.minY + .01, b.maxZ);
            if (l.noBlockCollision(this, under) && l.getEntityCollisions(this, under).isEmpty()) wake();
        }
    }

    public void wake() { asleep = false; restTicks = 0; support = null; if (body != null) { body.still = 0; body.age = 0; } }

    /** Impulse in kg x blocks/tick at a world point. */
    void strike(Vec3 at, Vec3 impulse, boolean shatter) {
        if (!solid() || body == null) return;
        if (lodgedIn != null) { lodgedIn = null; entityData.set(LODGED, false); }
        double m = Math.max(.15, def.mass), k = Math.min(1, 1.6 / Math.max(1e-6, impulse.length() / m)) / m;
        body.x = getX(); body.y = getY(); body.z = getZ();
        body.push(at.x - getX(), at.y - getY(), at.z - getZ(), impulse.x * k, impulse.y * k, impulse.z * k);
        wake(); body.righting = false;
        if (shatter && def.breakSpeed > 0) shatter((ServerLevel) level());
        else if (shatter && def.use.equals("soda")) burst();
    }

    private void simulate(ServerLevel l) {
        body.x = getX(); body.y = getY(); body.z = getZ();
        double ox = body.x, oy = body.y, oz = body.z, sp = body.speed(), m = sp * 1.1 + body.reach() + .12;
        AABB area = new AABB(ox, oy, oz, ox, oy, oz).inflate(m).expandTowards(body.vx, body.vy - .1, body.vz);
        gather(l, area);
        near = sp > .1 ? touchable(l, area) : List.of();
        if (burst > 0 && --burst == 0) { body.thrust = 0; state(-1); }
        if (burst > 0) { body.thrust = .11; if (burst % 2 == 0) jet(l); if (burst % 15 == 0) Services.noise.world(l, position(), NoiseKind.IMPACT, .8f); }
        boolean done = body.tick(solids, solidCount, this);
        near = List.of();
        if (isRemoved()) return;
        if (!Double.isFinite(body.x + body.y + body.z + body.vx + body.vy + body.vz + body.q.x)) { body = new PropBody(def); body.x = ox; body.y = oy; body.z = oz; done = true; }
        setPos(body.x, body.y, body.z);
        if (body.y < 40 || body.y > 200) rescue(l);
        if (lodgedIn == null && body.speed() > .06) collideProps(l, ox, oy, oz);
        if (isRemoved()) return;
        if (done) {
            asleep = true; restTicks = 0; thrower = null; throwerId = -1; touches = null;
            AABB b = getBoundingBox(); support = null;
            for (Entity e : l.getEntities(this, b.move(0, -.08, 0), Entity::canBeCollidedWith)) { support = e; supportPos = e.position(); break; }
            syncRot();
        }
        moving(l);
    }

    private void rescue(ServerLevel l) {
        var a = Services.station.spawnAnchors();
        Vec3 p = l.players().isEmpty() || a.isEmpty() ? new Vec3(0.5, 66, 0.5) : a.get(Math.floorMod(getId(), a.size())).pos().add(0, 1, 0);
        if (Services.round.phase() == com.dontmove.core.RoundPhase.LOBBY && !Services.station.lobbyAnchors().isEmpty()) { var la = Services.station.lobbyAnchors(); p = la.get(Math.floorMod(getId(), la.size())).pos().add(0, 1, 0); }
        body.x = p.x; body.y = p.y; body.z = p.z; body.vx = body.vy = body.vz = 0; setPos(p);
    }

    private void syncRot() { Quaternionf q = new Quaternionf(body.q); entityData.set(ROT, q); }

    private void moving(ServerLevel l) { MOVING.computeIfAbsent(l, k -> new ArrayList<>()).add(this); }

    /** End of tick: one packet with every transform that changed. */
    static void flush(MinecraftServer server) {
        for (var en : MOVING.entrySet()) {
            List<PropEntity> v = en.getValue();
            if (v.isEmpty()) continue;
            if (en.getKey() instanceof ServerLevel l && !l.players().isEmpty()) {
                int n = 0; for (PropEntity e : v) if (!e.isRemoved()) n++;
                int[] ids = new int[n], rot = new int[n]; float[] pos = new float[n * 3]; int i = 0;
                for (PropEntity e : v) {
                    if (e.isRemoved()) continue;
                    ids[i] = e.getId(); pos[i * 3] = (float) e.getX(); pos[i * 3 + 1] = (float) e.getY(); pos[i * 3 + 2] = (float) e.getZ();
                    rot[i++] = ItemNet.Motion.pack(e.body.q.x, e.body.q.y, e.body.q.z, e.body.q.w);
                }
                if (n > 0) Net.level(l, new ItemNet.Motion(ids, pos, rot));
            }
            v.clear();
        }
    }
    static void forget() { MOVING.clear(); }

    private void gather(ServerLevel l, AABB area) {
        solidCount = 0;
        for (VoxelShape s : l.getBlockCollisions(this, area)) s.forAllBoxes(PropEntity::solid);
        for (VoxelShape s : l.getEntityCollisions(this, area)) s.forAllBoxes(PropEntity::solid);
    }
    private static void solid(double a, double b, double c, double d, double e, double f) {
        if (solidCount * 6 == solids.length) { if (solidCount >= 4096) return; solids = java.util.Arrays.copyOf(solids, solids.length * 2); }
        int o = solidCount++ * 6; solids[o] = a; solids[o + 1] = b; solids[o + 2] = c; solids[o + 3] = d; solids[o + 4] = e; solids[o + 5] = f;
    }

    private List<ServerPlayer> touchable(ServerLevel l, AABB area) {
        List<ServerPlayer> out = null;
        for (ServerPlayer p : l.players()) {
            if (grace > 0 && p.getId() == throwerId || !HitShapes.target(p)) continue;
            HitShapes.Shape s = HitShapes.shape(p);
            if (s.body().intersects(area) || s.head() != null && s.head().intersects(area)) { if (out == null) out = new ArrayList<>(2); out.add(p); }
        }
        return out == null ? List.of() : out;
    }

    // ---- contact callbacks from the solver

    @Override public boolean moved(double ox, double oy, double oz) {
        for (int i = 0; i < near.size(); i++) {
            ServerPlayer p = near.get(i);
            HitShapes.Shape s = HitShapes.shape(p);
            double r = Math.min(.3, (def.h(0) + def.h(1) + def.h(2)) / 3 * .8);
            Vec3 from = new Vec3(ox, oy, oz), to = new Vec3(body.x, body.y, body.z);
            double b = entry(s.body().inflate(r), from, to), h = s.head() == null ? 9 : entry(s.head().inflate(r * .8), from, to);
            if (b > 1 && h > 1) continue;
            boolean fresh = touch(p.getId());
            if (fresh) {
                Vec3 at = from.lerp(to, Math.min(b, h)); boolean head = s.head() != null && h < 1 && (h <= b || at.y >= s.head().minY - .02);
                hitPlayer(p, head, at, head ? s.head() : s.body());
            }
            if (isRemoved()) return false;
        }
        return true;
    }

    private static double entry(AABB a, Vec3 from, Vec3 to) {
        if (a.contains(from)) return 0;
        double len = to.distanceTo(from); if (len < 1e-6) return 9;
        return a.clip(from, to).map(v -> v.distanceTo(from) / len).orElse(9.0);
    }

    /** True once per contact episode: resting against or rolling along a body never repeats damage. */
    private boolean touch(int id) {
        if (touches == null) { touches = new Int2IntOpenHashMap(); touches.defaultReturnValue(-1000); }
        int last = touches.put(id, tickCount);
        return tickCount - last > 10;
    }

    private void hitPlayer(ServerPlayer p, boolean head, Vec3 at, AABB box) {
        Vec3 v = new Vec3(body.vx, body.vy, body.vz), rel = v.subtract(HitShapes.velocity(p));
        double speed = rel.length();
        if (speed < .14) return;
        ServerLevel l = (ServerLevel) level();
        Vec3 tip = tip();
        boolean point = tip != null && !def.id.equals("foam_dart") && speed > .45 && tip.dot(rel) / speed > .7;
        double hp; DamageKind kind = DamageKind.PROP_IMPACT;
        if (point && def.embed) { hp = 8; kind = DamageKind.KNIFE_THROW; }
        else hp = (Curves.impact(def.mass, def.hard, speed) + (point ? 1.5 * def.hard : 0)) * Services.round.settings().get(Setting.IMPACT_DAMAGE);
        if (point && head) hp *= 2;
        double momentum = def.mass * speed * Math.min(1, def.hard * 1.5);
        Vec3 push = rel.scale(Math.min(1, def.mass / 10));
        Sfx.play(l, at, HitShapes.creature(p) && !point ? "item.hit_creature" : momentum > Curves.KNOCKDOWN ? "item.hit_body_heavy" : point ? "weapon.knife_hit" : "item.hit_body", (float) Math.min(1, .25 + momentum * .3), .95f + random.nextFloat() * .1f);
        UUID by = thrower;
        Hands.strike(p, hp > 0 ? new Hit((float) hp, kind, by, push, point && head) : null, rel, momentum, by);
        // A thrown object to the face takes the legs away more often than not. Really heavy ones already did above.
        if (head && by != null && speed > .3 && !def.id.equals("foam_dart") && momentum < Curves.KNOCKDOWN && !HitShapes.creature(p) && random.nextFloat() < Curves.HEAD_KNOCKDOWN)
            Services.body.ragdoll(p, RagdollCause.KNOCKDOWN, rel.normalize().scale(Math.min(.45, .16 + momentum * .1)).add(0, .1, 0), 0, by);
        if (isRemoved()) return;
        // rebound off the body
        Vec3 c = box.getCenter(); double dx = (at.x - c.x) / Math.max(.05, box.getXsize()), dy = (at.y - c.y) / Math.max(.05, box.getYsize()), dz = (at.z - c.z) / Math.max(.05, box.getZsize());
        Vec3 n = Math.abs(dy) > Math.abs(dx) && Math.abs(dy) > Math.abs(dz) ? new Vec3(0, Math.signum(dy), 0) : Math.abs(dx) > Math.abs(dz) ? new Vec3(Math.signum(dx), 0, 0) : new Vec3(0, 0, Math.signum(dz));
        double vn = v.dot(n);
        if (vn < 0) { double k = (def.mass > 5 ? .8 : 1 + restitution()) * vn; body.vx = (body.vx - n.x * k) * .75; body.vy -= n.y * k; body.vz = (body.vz - n.z * k) * .75; body.wx += random.nextGaussian() * .12; body.wz += random.nextGaussian() * .12; }
        crash(l, speed, at, null);
    }

    private double restitution() { return Math.min(.6, def.restitution); }

    @Override public boolean impact(double speed, double nx, double ny, double nz, double px, double py, double pz) {
        if (speed < .07) return true;
        ServerLevel l = (ServerLevel) level();
        Vec3 at = new Vec3(px, py, pz), v = new Vec3(body.vx, body.vy, body.vz);
        BlockPos bp = BlockPos.containing(px - nx * .06, py - ny * .06, pz - nz * .06);
        BlockState st = l.getBlockState(bp);
        if (def.embed && speed > .4 && soft(l, st)) {
            Vec3 t = tip(); // point-first and reasonably square to the surface
            if (t != null && -(t.x * nx + t.y * ny + t.z * nz) > .6) { lodge(l, bp, t, nx, ny, nz); return false; }
        }
        crash(l, speed, at, st);
        return !isRemoved();
    }

    static boolean soft(ServerLevel l, BlockState st) { return !st.isAir() && (st.is(EMBEDDABLE) || SOFT.contains(st.getSoundType())); }

    private void lodge(ServerLevel l, BlockPos at, Vec3 tip, double nx, double ny, double nz) {
        // the solver stops the core at the surface; seat the blade tip a little inside it
        double face = nx != 0 ? (nx > 0 ? at.getX() + 1 : at.getX()) : ny != 0 ? (ny > 0 ? at.getY() + 1 : at.getY()) : nz > 0 ? at.getZ() + 1 : at.getZ();
        double c = nx != 0 ? body.x : ny != 0 ? body.y : body.z, s = nx + ny + nz, gap = (c - face) * s, along = -(tip.x * nx + tip.y * ny + tip.z * nz);
        double want = def.h(2) * .72 * along;
        body.x += nx * (want - gap); body.y += ny * (want - gap); body.z += nz * (want - gap);
        body.vx = body.vy = body.vz = body.wx = body.wy = body.wz = 0;
        lodgedIn = at.immutable(); entityData.set(LODGED, true); thrower = null; throwerId = -1; touches = null;
        syncRot();
        Sfx.play(l, position(), "weapon.knife_embed", 1, 1); Services.noise.world(l, position(), NoiseKind.DROP, .8f);
    }

    /** Sound, noise, breakage and special reactions to a collision. The thrower is never part of the noise event. */
    private void crash(ServerLevel l, double speed, Vec3 at, @Nullable BlockState st) {
        if (def.breakSpeed > 0 && speed > def.breakSpeed) { shatter(l); return; }
        if (tickCount - soundAt > 3) {
            soundAt = tickCount;
            float vol = (float) Math.min(1.2, (.12 + speed * .9) * (.5 + Math.min(1, def.mass * .4)));
            Sfx.play(l, at, "prop." + def.sound + "_hit", vol, 1.06f - (float) Math.min(.16, speed * .1) + random.nextFloat() * .1f);
        }
        if (speed > .15 && tickCount - noiseAt > 12) {
            noiseAt = tickCount;
            boolean ring = def.metal() && speed > .5;
            Services.noise.world(l, at, ring ? NoiseKind.METAL : NoiseKind.DROP, (float) (Math.min(1, .35 + speed) * (def.hard < .2 ? .5 : 1)));
        }
        if (speed > .3) switch (def.use) {
            case "duck" -> Sfx.play(l, at, "prop.duck", .7f, 1.1f);
            case "chicken" -> { Sfx.play(l, at, "prop.chicken", .8f, 1); Services.noise.world(l, at, NoiseKind.IMPACT, .7f); }
            case "soda" -> { if (PropItem.state(stack()) >= 3) burst(); }
            case "battery" -> Net.tracking(this, new ItemNet.Effect(ItemNet.Fx.ZAP, -1, def.index, at, Vec3.ZERO));
            case "papers" -> { if (random.nextInt(3) == 0) Net.tracking(this, new ItemNet.Effect(ItemNet.Fx.PAGES, -1, def.index, at, new Vec3(0, .15, 0))); }
            case "briefcase" -> { if (speed > .55 && PropItem.state(stack()) == 0) { state(1); Net.tracking(this, new ItemNet.Effect(ItemNet.Fx.PAGES, -1, def.index, at, new Vec3(0, .25, 0))); Sfx.play(l, at, "prop.briefcase", 1, .9f); } }
            case "rattle" -> Sfx.play(l, at, "prop.pills", .5f, 1);
            default -> {}
        }
    }

    private void burst() { if (burst > 0 || PropItem.state(stack()) < 0) return; burst = 46; state(-1); wake(); Sfx.play(level(), position(), "prop.soda_spray", 1, 1); }
    private void jet(ServerLevel l) {
        Vector3d up = body.q.transform(new Vector3d(0, 1, 0));
        Net.tracking(this, new ItemNet.Effect(ItemNet.Fx.FOAM_JET, -1, def.index, position().add(up.x * .15, up.y * .15, up.z * .15), new Vec3(up.x, up.y, up.z).scale(.35)));
    }

    private void shatter(ServerLevel l) {
        if (taken || isRemoved()) return;
        taken = true;
        boolean glass = def.sound.equals("glass");
        Net.tracking(this, new ItemNet.Effect(glass && def.use.equals("jar") ? ItemNet.Fx.SPLASH : ItemNet.Fx.SHATTER, -1, def.index, position(), motion().scale(.2)));
        Sfx.play(l, position(), glass ? "item.shatter_glass" : "item.shatter_ceramic", 1, .95f + random.nextFloat() * .12f);
        Services.noise.world(l, position(), NoiseKind.IMPACT, .9f);
        discard();
    }

    /** Swept against other loose objects, so a fast ball cannot step over a pin. */
    private void collideProps(ServerLevel l, double ox, double oy, double oz) {
        Vec3 from = new Vec3(ox, oy, oz), to = new Vec3(body.x, body.y, body.z);
        double ex = body.extent(0), ey = body.extent(1), ez = body.extent(2);
        AABB area = new AABB(from, to).inflate(ex + .02, ey + .02, ez + .02);
        for (PropEntity o : l.getEntitiesOfClass(PropEntity.class, area, e -> e != this && e.solid() && e.lodgedIn == null)) {
            PropBody q = o.body; if (q == null) continue;
            double k = entry(o.getBoundingBox().inflate(ex * .92, ey * .92, ez * .92), from, to);
            if (k > 1) continue;
            Vec3 p = from.lerp(to, k), c = o.position();
            double nx = c.x - p.x, ny = c.y - p.y, nz = c.z - p.z;
            if (def.round() && Math.abs(ny) < ey + o.body.extent(1) - .05) ny *= .25; // side contact pushes sideways whatever the heights
            double d = Math.sqrt(nx * nx + ny * ny + nz * nz);
            if (d < 1e-4) continue;
            nx /= d; ny /= d; nz /= d;
            if (Math.abs(ny) > .85 && !def.sphere()) continue; // piles rest on the furniture, not on each other
            double vn = (body.vx - (o.asleep ? 0 : q.vx)) * nx + (body.vy - (o.asleep ? 0 : q.vy)) * ny + (body.vz - (o.asleep ? 0 : q.vz)) * nz;
            if (vn < .05) continue;
            double e = def.sound.equals("pool") && o.def.sound.equals("pool") ? .92 : Math.min(.9, Math.max(def.restitution, o.def.restitution) * .8), j = (1 + e) * vn / (1 / def.mass + 1 / o.def.mass);
            Vec3 at = new Vec3((p.x + c.x) / 2, (p.y + c.y) / 2, (p.z + c.z) / 2);
            body.vx -= nx * j / def.mass; body.vy -= ny * j / def.mass; body.vz -= nz * j / def.mass;
            if (def.mass < o.def.mass * 1.5) { body.x = p.x; body.y = p.y; body.z = p.z; setPos(p); }
            o.strike(at, new Vec3(nx * j, ny * j, nz * j), false);
            if (o.isRemoved()) continue;
            o.crash(l, vn, at, null); crash(l, vn, at, null);
            if (isRemoved()) return;
        }
    }

    // ---- objects that do something on their own

    /** Returns true when the object handled its whole tick. */
    private boolean special(ServerLevel l) {
        switch (def.use) {
            case "peel" -> {
                if (tickCount % 2 == 0 && tickCount > soundAt + 25 && body.speed() < .08) for (ServerPlayer p : l.players()) {
                    if (p.distanceToSqr(this) > 4 || !HitShapes.target(p) || p.isCrouching() || p.getY() > getY() + .2 || Services.body.isRagdolled(p.getUUID())) continue;
                    Vec3 v = HitShapes.velocity(p); double s = v.horizontalDistance();
                    if (s < .12 || !p.getBoundingBox().inflate(0, .1, 0).intersects(getBoundingBox())) continue;
                    soundAt = tickCount;
                    if (HitShapes.creature(p)) Services.alien.stagger(p, .4f);
                    else if (!Services.body.ragdoll(p, RagdollCause.KNOCKDOWN, new Vec3(v.x * 1.7, .24, v.z * 1.7), 0, thrower)) continue;
                    Sfx.play(l, position(), "prop.slip", 1, 1); Services.noise.player(p, NoiseKind.LAND, .8f);
                    strike(position().add(0, .05, 0), new Vec3(-v.x * .12, .02, -v.z * .12), false);
                    break;
                }
            }
            case "phone" -> Phones.tick(l, PropItem.serial(stack()), position(), null);
            default -> {}
        }
        return false;
    }

    // ---- client

    public void frame(double x, double y, double z, Quaternionf q) {
        if (frames.size() > 4) frames.pollFirst();
        frames.add(new double[]{x, y, z, q.x, q.y, q.z, q.w});
    }

    private void clientTick() {
        xo = getX(); yo = getY(); zo = getZ(); rotO.set(rotN);
        double[] f = frames.poll(); if (frames.size() > 2) f = frames.poll();
        if (f != null) { rotN.set((float) f[3], (float) f[4], (float) f[5], (float) f[6]); setPos(f[0], f[1], f[2]); }
    }

    // ---- persistence: only survives a chunk unload inside the same round

    @Override protected void addAdditionalSaveData(CompoundTag t) {
        if (def == null || body == null || taken) return;
        t.putLong("Session", SESSION); t.putInt("Epoch", epoch);
        t.put("Item", stack().save(registryAccess()));
        t.putDouble("qx", body.q.x); t.putDouble("qy", body.q.y); t.putDouble("qz", body.q.z); t.putDouble("qw", body.q.w);
        t.putBoolean("Asleep", asleep); if (lodgedIn != null) t.putLong("Lodged", lodgedIn.asLong());
    }

    @Override protected void readAdditionalSaveData(CompoundTag t) {
        if (t.getLong("Session") != SESSION || t.getInt("Epoch") != epoch) { stale = true; return; }
        init(ItemStack.parseOptional(registryAccess(), t.getCompound("Item")));
        if (body == null) { stale = true; return; }
        body.q.set(t.getDouble("qx"), t.getDouble("qy"), t.getDouble("qz"), t.getDouble("qw"));
        asleep = t.getBoolean("Asleep"); if (t.contains("Lodged")) { lodgedIn = BlockPos.of(t.getLong("Lodged")); entityData.set(LODGED, true); }
        syncRot(); setBoundingBox(makeBoundingBox());
    }

    void sleepNow() { asleep = true; }
}
