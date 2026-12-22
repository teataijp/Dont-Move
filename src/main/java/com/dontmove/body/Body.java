package com.dontmove.body;

import com.dontmove.core.RagdollCause;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The one living body record of a player in a round. pos is the pelvis: the centre of a 0.6 cube equal to the hidden player's box. */
final class Body {
    static final double HALF = 0.3;

    final ServerPlayer player;
    final UUID id;
    final int serial, roundId;
    RagdollCause cause;
    UUID source;

    Vec3 pos, vel;
    float yaw;
    boolean grounded, asleep, trapped;
    int age, still, contactTick = -100, sequence;

    /** Recovery is refused before this age. */
    int lockUntil;
    boolean queued, landed;
    int retryAt, blockedTicks;

    // current launch
    Vec3 release;
    double travelled, peakY;
    boolean thrown, struck, ejected, hurtBefore;
    int hurtTick = -100;
    double hurtTravel;
    int chain;
    final Map<UUID, Integer> pairs = new HashMap<>();

    /** Where the hidden player was left last tick, to notice deliberate teleports. */
    Vec3 placed;
    int pendingTicks;
    int fxTick = -100;

    Body(ServerPlayer player, int serial, int roundId, Vec3 pos) {
        this.player = player; this.id = player.getUUID(); this.serial = serial; this.roundId = roundId; this.pos = pos;
        this.yaw = player.yBodyRot;
    }

    void launch(RagdollCause cause, Vec3 velocity, UUID source, int chain) {
        this.cause = cause; this.vel = velocity; this.source = source; this.chain = chain;
        release = pos; travelled = 0; peakY = pos.y;
        thrown = cause == RagdollCause.THROWN;
        struck = hurtBefore = false; hurtTick = -100; hurtTravel = 0;
        grounded = asleep = landed = false; still = 0;
    }

    boolean voluntary() { return cause == RagdollCause.VOLUNTARY; }
    boolean stunned() { return age < lockUntil; }
    Vec3 feet() { return new Vec3(pos.x, pos.y - HALF, pos.z); }
    static AABB box(Vec3 c) { return new AABB(c.x - HALF, c.y - HALF, c.z - HALF, c.x + HALF, c.y + HALF, c.z + HALF); }
    AABB box() { return box(pos); }

    /** Supported and slow enough to be sampled for recovery. */
    boolean calm() { return grounded && vel.horizontalDistanceSqr() < 0.12 * 0.12 && Math.abs(vel.y) < 0.1; }
}
