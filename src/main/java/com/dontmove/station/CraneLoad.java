package com.dontmove.station;

import com.dontmove.api.Services;
import com.dontmove.station.deck.Crane;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The container hanging from the cargo crane: a solid moving platform. Its position is a pure function of the machine clock. */
public final class CraneLoad extends Entity {
    public CraneLoad(EntityType<? extends CraneLoad> t, Level l) { super(t, l); noPhysics = true; blocksBuilding = true; }

    void place(long clock) { setPos(Crane.x(clock), Crane.BOTTOM, Crane.z(clock)); }

    @Override public void tick() {
        xo = getX(); yo = getY(); zo = getZ(); xOld = xo; yOld = yo; zOld = zo; Vec3 before = position(); AABB roof = getBoundingBox();
        place(MachineClock.now(level()));
        Vec3 d = position().subtract(before); if (d.lengthSqr() < 1e-8 || d.lengthSqr() > 1) return;
        AABB top = new AABB(roof.minX, roof.maxY - .1, roof.minZ, roof.maxX, roof.maxY + .35, roof.maxZ);
        for (Entity e : level().getEntities(this, top, e -> !e.isSpectator() && !e.isPassenger())) {
            if (e.getY() < roof.maxY - .05 || e instanceof CraneLoad || !carries(e)) continue;
            e.move(MoverType.SHULKER, new Vec3(d.x, 0, d.z));
        }
    }
    /** Real players are carried by their own client; the server carries everything else. */
    private boolean carries(Entity e) {
        if (level().isClientSide) return e instanceof net.minecraft.world.entity.player.Player p && p.isLocalPlayer();
        return !(e instanceof ServerPlayer p) || !Services.round.isGhost(p.getUUID()) && !net.neoforged.neoforge.network.registration.NetworkRegistry.hasChannel(p.connection, MachineClock.Epoch.TYPE.id());
    }

    @Override protected AABB makeBoundingBox() {
        double a = Crane.alongX() ? Crane.HALF_X : Crane.HALF_Z, b = Crane.alongX() ? Crane.HALF_Z : Crane.HALF_X;
        return new AABB(getX() - a, getY(), getZ() - b, getX() + a, getY() + Crane.HEIGHT, getZ() + b);
    }
    @Override public boolean canBeCollidedWith() { return true; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurt(DamageSource s, float amount) { return false; }
    @Override public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {}
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(1, 0, 1).expandTowards(0, 8, 0); }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
}
