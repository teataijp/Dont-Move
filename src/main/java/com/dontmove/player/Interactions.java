package com.dontmove.player;

import com.dontmove.api.*;
import com.dontmove.core.Locomotion;
import com.dontmove.core.RoundPhase;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.*;
import javax.annotation.Nullable;

import java.util.UUID;

/** Server side of right click: the only path to Interactive.interact. */
public final class Interactions {
    public static final double REACH = 4.5;
    /** Allowance for movement between the client's click and its arrival. */
    private static final double SLACK = 0.75;
    private Interactions() {}

    /** A living player in play or anyone in the lobby, in human form and in control of their hands. */
    public static boolean handsFree(ServerPlayer p) {
        if (p.isRemoved() || p.isSpectator() || !Services.station.isStation(p.level())) return false;
        UUID id = p.getUUID();
        RoundPhase phase = Services.round.phase();
        // Late arrivals may keep playing with the shuttle's machines while a round runs without them.
        boolean waiting = Services.round.participant(id) == null && Services.station.shuttleBounds().contains(p.position());
        if (!waiting && (phase == RoundPhase.ACTIVE ? !Services.round.isLiving(p) : phase != RoundPhase.LOBBY)) return false;
        if (Services.round.isGhost(id) || Services.body.isRagdolled(id)) return false;
        AlienService a = Services.alien;
        if (a.isTransformed(id) || a.isCaptured(id) || a.isInVent(id)) return false;
        Participant r = Services.round.participant(id);
        return r == null || phase == RoundPhase.LOBBY || r.locomotion == Locomotion.NORMAL || r.locomotion == Locomotion.PAD;
    }

    /** The interactive behind a block position: the block itself or its block entity. */
    public static @Nullable Interactive at(BlockGetter level, BlockPos pos) {
        if (level.getBlockState(pos).getBlock() instanceof Interactive i) return i;
        BlockEntity be = level.getBlockEntity(pos);
        return be instanceof Interactive i ? i : null;
    }

    static boolean handle(ServerPlayer p, Payloads.Interact m) {
        PlayerData d = PlayerServer.data(p);
        if (!d.interacts.allow(p.server.getTickCount()) || m.roundId() != Services.round.roundId() || !handsFree(p)) return false;
        Vec3 at = m.at(), eye = p.getEyePosition();
        if (!Double.isFinite(at.x + at.y + at.z) || eye.distanceTo(at) > REACH + SLACK) return false;

        Interactive target; HitResult hit;
        if (m.entityId() >= 0) {
            Entity e = p.level().getEntity(m.entityId());
            if (e == null || e == p || e.isRemoved() || !(e instanceof Interactive i)) return false;
            AABB box = e.getBoundingBox();
            if (box.distanceToSqr(eye) > (REACH + SLACK) * (REACH + SLACK) || !box.inflate(SLACK).contains(at)) return false;
            // Loose items move: accept a clear line either to the clicked point or to where the item is now.
            if (!clear(p, eye, at, null) && !clear(p, eye, box.getCenter(), null)) return false;
            target = i; hit = new EntityHitResult(e, at);
        } else {
            BlockPos pos = m.pos();
            if (!p.level().isLoaded(pos) || !new AABB(pos).inflate(0.51).contains(at)) return false;
            target = at(p.level(), pos);
            if (target == null || !clear(p, eye, at, pos)) return false;
            hit = new BlockHitResult(at, m.face(), pos, false);
        }
        boolean did = target.interact(p, p.getMainHandItem(), hit);
        if (did) PlayerServer.pulse(p, Payloads.Act.REACH);
        return did;
    }

    /** True when nothing solid stands between the eye and the point, other than the target block itself. */
    private static boolean clear(ServerPlayer p, Vec3 eye, Vec3 at, @Nullable BlockPos target) {
        BlockHitResult h = p.level().clip(new ClipContext(eye, at, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        return h.getType() == HitResult.Type.MISS || h.getBlockPos().equals(target) || h.getLocation().distanceToSqr(at) < 0.01;
    }
}
