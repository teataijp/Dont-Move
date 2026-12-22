package com.dontmove.task;

import com.dontmove.api.Interactive;
import com.dontmove.api.Services;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;

/**
 * One physical workstation. It only shows public state; the owning Job on the server decides everything. Never saved, so a
 * crashed round cannot leave machinery behind.
 */
public final class TaskFixture extends Entity implements Interactive {
    private static final EntityDataAccessor<CompoundTag> INFO = SynchedEntityData.defineId(TaskFixture.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> STATE = SynchedEntityData.defineId(TaskFixture.class, EntityDataSerializers.COMPOUND_TAG);

    /** Set by the server when it spawns this entity. */
    Fix fix;

    public TaskFixture(EntityType<?> type, Level level) { super(type, level); noPhysics = true; }

    static TaskFixture create(Level level, Fix f, int color) {
        TaskFixture e = new TaskFixture(TaskModule.FIXTURE.get(), level);
        e.fix = f;
        CompoundTag i = new CompoundTag();
        i.putByte("k", (byte) f.kind.ordinal()); i.putByte("i", (byte) f.index); i.putByte("t", (byte) f.job.number);
        i.putFloat("y", f.yaw); i.putInt("c", color);
        e.entityData.set(INFO, i);
        e.entityData.set(STATE, f.state.copy());
        e.setYRot(f.yaw);
        e.setPos(f.pos);
        return e;
    }

    public Kind kind() { return Kind.ALL[Math.floorMod(entityData.get(INFO).getByte("k"), Kind.ALL.length)]; }
    public int index() { return entityData.get(INFO).getByte("i"); }
    public int job() { return entityData.get(INFO).getByte("t"); }
    public float yaw() { return entityData.get(INFO).getFloat("y"); }
    public int color() { return entityData.get(INFO).getInt("c"); }
    public CompoundTag state() { return entityData.get(STATE); }
    void state(CompoundTag s) { entityData.set(STATE, s); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(INFO, new CompoundTag()); b.define(STATE, new CompoundTag()); }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> a) { super.onSyncedDataUpdated(a); if (INFO.equals(a)) setBoundingBox(makeBoundingBox()); }
    @Override protected AABB makeBoundingBox() { return kind().bounds(yaw()).move(position()); }
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
    @Override public boolean shouldBeSaved() { return false; }
    @Override public void tick() {}
    @Override public boolean isPickable() { return !isRemoved(); }
    @Override public boolean canBeCollidedWith() { return kind().solid; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean hurt(DamageSource s, float f) { return false; }
    @Override public boolean ignoreExplosion(net.minecraft.world.level.Explosion e) { return true; }
    @Override public PushReaction getPistonPushReaction() { return PushReaction.IGNORE; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(1.5); }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 72 * 72; }

    /** The control under the player's crosshair, or -1. */
    public int part(Player p, HitResult hit) {
        AABB[] parts = kind().parts;
        if (parts.length == 0) return -1;
        Vec3 eye = Kind.toLocal(p.getEyePosition().subtract(position()), yaw()), look = Kind.toLocal(p.getViewVector(1), yaw());
        Vec3 end = eye.add(look.scale(6));
        int best = -1; double near = Double.MAX_VALUE;
        for (int i = 0; i < parts.length; i++) {
            if (parts[i].contains(eye)) return i;
            var h = parts[i].clip(eye, end);
            if (h.isPresent() && h.get().distanceToSqr(eye) < near) { near = h.get().distanceToSqr(eye); best = i; }
        }
        if (best >= 0 || hit == null) return best;
        Vec3 at = Kind.toLocal(hit.getLocation().subtract(position()), yaw());
        near = 0.1 * 0.1;
        for (int i = 0; i < parts.length; i++) { double q = parts[i].distanceToSqr(at); if (q < near) { near = q; best = i; } }
        return best;
    }

    @Override public Component prompt(Player player, ItemStack held, HitResult hit) {
        int part = part(player, hit);
        return part < 0 ? null : Prompts.of(this, part, held, player);
    }

    @Override public boolean promptBelow() { return true; }

    @Override public boolean interact(ServerPlayer player, ItemStack held, HitResult hit) {
        return Services.tasks instanceof TaskManager m && m.use(player, this, part(player, hit));
    }
}
