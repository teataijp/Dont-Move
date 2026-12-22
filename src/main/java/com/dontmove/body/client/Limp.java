package com.dontmove.body.client;

import com.dontmove.body.BodyNet;
import com.dontmove.core.RagdollCause;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.UUID;

/** Client copy of one living body: the server's pelvis path, replayed one accepted frame per tick. */
final class Limp {
    private static final int COAST = 4;
    final UUID id;
    final int serial;
    int entity;
    RagdollCause cause;
    Vec3 pos, prev, vel;
    float yaw;
    boolean grounded, asleep, physics, hidden, queued;
    int lock, age, acked = -1, asked = -100, calm;
    private int lastSequence, dry;
    private final ArrayDeque<BodyNet.Frame> frames = new ArrayDeque<>();
    /** Built-in tumble, used only without the articulated body. Degrees away from upright. */
    float tilt, tiltO;

    Limp(BodyNet.Start s) { id = s.player(); serial = s.serial(); pos = prev = s.pos(); launch(s); }

    void launch(BodyNet.Start s) {
        entity = s.entity(); yaw = s.yaw(); vel = s.vel(); lock = s.lock();
        cause = RagdollCause.values()[Mth.clamp(s.cause(), 0, RagdollCause.values().length - 1)];
        grounded = asleep = false;
    }

    void accept(BodyNet.Frame f) {
        if (f.serial() != serial || f.sequence() <= lastSequence) return;
        lastSequence = f.sequence();
        frames.add(f);
    }

    void tick() {
        age++;
        if (lock > 0) lock--;
        prev = pos; tiltO = tilt;
        while (frames.size() > 3) frames.poll();
        if (frames.size() == 3 && age % 4 == 0) frames.poll(); // drift back to one tick of delay
        BodyNet.Frame f = frames.poll();
        if (f != null) {
            dry = 0;
            pos = f.pos(); vel = f.vel(); yaw = f.yaw();
            grounded = (f.flags() & BodyNet.GROUNDED) != 0; asleep = (f.flags() & BodyNet.ASLEEP) != 0;
        } else if (!asleep && dry++ < COAST && age > 2) {
            pos = pos.add(grounded ? vel.multiply(1, 0, 1) : vel);
        }
        calm = grounded && pos.distanceToSqr(prev) < 0.06 * 0.06 ? calm + 1 : 0;
        if (!grounded) tilt += Math.max(6, vel.length() * 40);
        else { float flat = Math.round((tilt - 90) / 180f) * 180 + 90; tilt += (flat - tilt) * 0.35f; }
    }

    Vec3 at(float partial) { return prev.lerp(pos, partial); }
}
