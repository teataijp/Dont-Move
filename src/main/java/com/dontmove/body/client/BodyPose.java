package com.dontmove.body.client;

import com.dontmove.client.Poses;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Getting up at the anchor, and the rigid tumble used when the articulated body is unavailable. */
final class BodyPose implements Poses.Layer {
    static final int RISE = 15;
    static final class Rise { int age; float headYaw; boolean faceUp; }
    static final Map<UUID, Rise> RISING = new HashMap<>();

    /** Whole-body transform around the pelvis. The pose stack is at the player's feet, world aligned. Returns true if pushed. */
    static boolean push(AbstractClientPlayer p, PoseStack stack, float partial) {
        Limp l = BodyClient.get(p.getUUID());
        float angle, headYaw, height;
        if (l != null) {
            if (l.hidden) return false;
            angle = Mth.lerp(partial, l.tiltO, l.tilt); headYaw = l.yaw; height = 0.3f;
        } else {
            Rise r = RISING.get(p.getUUID());
            if (r == null) return false;
            float e = ease(r, partial);
            angle = 88 * (1 - e); headYaw = r.headYaw; height = Mth.lerp(e, 0.22f, 0.9f);
        }
        float rad = headYaw * Mth.DEG_TO_RAD, dx = -Mth.sin(rad), dz = Mth.cos(rad);
        stack.pushPose();
        stack.translate(0, height, 0);
        stack.mulPose(new Quaternionf().rotationAxis(angle * Mth.DEG_TO_RAD, new Vector3f(dz, 0, -dx)));
        stack.translate(0, -0.9, 0);
        return true;
    }

    private static float ease(Rise r, float partial) { float t = Mth.clamp((r.age + partial) / RISE, 0, 1); return t * t * (3 - 2 * t); }

    @Override public int order() { return 250; }

    @Override public void apply(AbstractClientPlayer p, HumanoidModel<?> m, float partial) {
        Limp l = BodyClient.get(p.getUUID());
        if (l != null) {
            float t = p.tickCount + partial, loose = l.grounded ? 0.15f : 1, jolt = l.lock > 0 ? Mth.sin(t * 2.6f) * 0.25f : 0;
            m.rightArm.xRot = -0.4f + Mth.sin(t * 0.55f) * 0.7f * loose + jolt; m.rightArm.zRot = 0.9f;
            m.leftArm.xRot = -0.3f + Mth.cos(t * 0.5f) * 0.7f * loose - jolt; m.leftArm.zRot = -0.8f;
            m.rightLeg.xRot = Mth.cos(t * 0.45f) * 0.5f * loose + jolt; m.leftLeg.xRot = -Mth.sin(t * 0.5f) * 0.5f * loose - jolt;
            return;
        }
        Rise r = RISING.get(p.getUUID());
        if (r == null) return;
        float e = ease(r, partial), brace = 1 - e, bend = Mth.sin(e * Mth.PI), side = r.faceUp ? 1 : -1;
        m.rightArm.xRot = Mth.lerp(brace, m.rightArm.xRot, 1.1f * side); m.leftArm.xRot = Mth.lerp(brace, m.leftArm.xRot, 0.8f * side);
        m.rightArm.zRot += 0.35f * brace; m.leftArm.zRot -= 0.35f * brace;
        m.rightLeg.xRot = m.rightLeg.xRot * e - 1.1f * bend; m.leftLeg.xRot = m.leftLeg.xRot * e - 0.35f * bend;
        m.head.xRot = Mth.lerp(brace * 0.6f, m.head.xRot, -0.5f * side);
    }
}
