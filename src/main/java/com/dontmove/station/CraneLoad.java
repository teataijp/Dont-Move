package com.dontmove.station;

import com.dontmove.station.deck.Crane;
import com.dontmove.station.deck.Tram;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The container hanging from the cargo crane, or a carriage of the promenade line: a solid moving platform. Its position is a pure function of the machine clock. */
public final class CraneLoad extends Entity {
    public CraneLoad(EntityType<? extends CraneLoad> t, Level l) { super(t, l); noPhysics = true; blocksBuilding = true; }

    /** -1 is the crane's load, otherwise the carriage's line. */
    private static final EntityDataAccessor<Integer> LINE = SynchedEntityData.defineId(CraneLoad.class, EntityDataSerializers.INT);
    public int line() { return entityData.get(LINE); }
    CraneLoad line(int l) { entityData.set(LINE, l); return this; }

    void place(long clock) { int l = line(); if (l < 0) setPos(Crane.x(clock), Crane.BOTTOM, Crane.z(clock)); else setPos(Tram.x(l, clock), Tram.BOTTOM, Tram.z(l, clock)); }

    @Override public void tick() {
        xo = getX(); yo = getY(); zo = getZ(); xOld = xo; yOld = yo; zOld = zo; Vec3 before = position(); AABB roof = getBoundingBox();
        place(MachineClock.now(level()));
        Vec3 d = position().subtract(before); if (d.lengthSqr() < 1e-8 || d.lengthSqr() > 36) return; // a late client catches up in one go, a restarted clock does not count as a ride
        AABB top = new AABB(roof.minX, roof.maxY - .1, roof.minZ, roof.maxX, roof.maxY + .35, roof.maxZ);
        for (Entity e : level().getEntities(this, top, e -> !e.isSpectator() && !e.isPassenger())) {
            if (e.getY() < roof.maxY - .05 || e instanceof CraneLoad || !carries(e)) continue;
            e.move(MoverType.SHULKER, new Vec3(d.x, 0, d.z));
        }
        // whoever stands on the beam in front of a carriage is pushed along with it
        if (line() >= 0) for (Entity e : level().getEntities(this, getBoundingBox().deflate(.02), e -> !e.isSpectator() && !e.isPassenger() && !(e instanceof CraneLoad) && carries(e))) e.move(MoverType.SHULKER, new Vec3(d.x * 1.2, 0, d.z * 1.2));
    }
    /** Real players are carried by their own client; the server carries everything else. */
    private boolean carries(Entity e) {
        return level().isClientSide ? e instanceof net.minecraft.world.entity.player.Player p && p.isLocalPlayer() : !(e instanceof ServerPlayer);
    }

    @Override protected AABB makeBoundingBox() {
        if (entityData != null && line() >= 0) return new AABB(getX() - Tram.HALF, getY(), getZ() - Tram.HALF, getX() + Tram.HALF, getY() + Tram.height(), getZ() + Tram.HALF);
        double a = Crane.alongX() ? Crane.HALF_X : Crane.HALF_Z, b = Crane.alongX() ? Crane.HALF_Z : Crane.HALF_X;
        return new AABB(getX() - a, getY(), getZ() - b, getX() + a, getY() + Crane.HEIGHT, getZ() + b);
    }
    @Override public boolean canBeCollidedWith() { return true; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurt(DamageSource s, float amount) { return false; }
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 160 * 160; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(1, 0, 1).expandTowards(0, 8, 0); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) { b.define(LINE, -1); }
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
}
