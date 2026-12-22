package com.dontmove.round;

import com.mojang.authlib.GameProfile;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

import java.util.UUID;

/** A fixed human corpse. It never moves, collides, reacts or changes until the round resets it. */
public final class CorpseEntity extends Entity implements IEntityWithComplexSpawn {
    private GameProfile owner = new GameProfile(new UUID(0, 0), "");
    private CorpsePose pose = CorpsePose.STARFISH;

    public CorpseEntity(EntityType<? extends CorpseEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    /** Drops straight to the ground below the death position and turns the body to the direction with the most room and support. */
    static CorpseEntity place(Level level, Vec3 at, float yaw, GameProfile owner, RandomSource random) {
        AABB torso = new AABB(at.x - 0.24, at.y + 0.25, at.z - 0.24, at.x + 0.24, at.y + 0.6, at.z + 0.24);
        double drop = Shapes.collide(Direction.Axis.Y, torso, level.getBlockCollisions(null, torso.expandTowards(0, -48, 0)), -48);
        double y = drop <= -47.9 ? at.y : torso.minY + drop;
        CorpsePose pose = CorpsePose.values()[random.nextInt(CorpsePose.values().length)];
        float best = yaw; int bestCost = Integer.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            float turn = yaw + (i % 2 == 0 ? i / 2 : -(i + 1) / 2) * 22.5f;
            double dx = -Mth.sin(turn * Mth.DEG_TO_RAD), dz = Mth.cos(turn * Mth.DEG_TO_RAD);
            int cost = 0;
            for (double d : new double[]{-0.85, -0.5, 0.5, 0.85}) {
                AABB limb = new AABB(at.x + dx * d - 0.2, y + 0.06, at.z + dz * d - 0.2, at.x + dx * d + 0.2, y + 0.4, at.z + dz * d + 0.2);
                if (!level.noBlockCollision(null, limb)) cost += 4;
                else if (level.noBlockCollision(null, limb.move(0, -0.16, 0))) cost += 1;
            }
            if (cost < bestCost) { bestCost = cost; best = turn; }
        }
        CorpseEntity c = new CorpseEntity(RoundModule.CORPSE.get(), level);
        c.owner = owner; c.pose = pose;
        c.moveTo(at.x, y, at.z, best, 0);
        return c;
    }

    public GameProfile owner() { return owner; }
    public CorpsePose corpsePose() { return pose; }

    @Override public void writeSpawnData(RegistryFriendlyByteBuf b) { ByteBufCodecs.GAME_PROFILE.encode(b, owner); b.writeEnum(pose); b.writeFloat(getYRot()); }
    @Override public void readSpawnData(RegistryFriendlyByteBuf b) { owner = ByteBufCodecs.GAME_PROFILE.decode(b); pose = b.readEnum(CorpsePose.class); setYRot(b.readFloat()); yRotO = getYRot(); }

    @Override public void tick() {}
    @Override public void move(MoverType type, Vec3 v) {}
    @Override public void push(double x, double y, double z) {}
    @Override public void push(Entity e) {}
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean canBeHitByProjectile() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isInvulnerable() { return true; }
    @Override public boolean hurt(DamageSource s, float amount) { return false; }
    @Override public void kill() {}
    @Override public boolean isIgnoringBlockTriggers() { return true; }
    @Override public PushReaction getPistonPushReaction() { return PushReaction.IGNORE; }
    @Override public boolean shouldRenderAtSqrDistance(double d) { return d < 128 * 128; }
    @Override public boolean shouldShowName() { return false; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
}
