package com.dontmove.player.client;

import com.dontmove.client.Poses;
import com.dontmove.player.PoseMath;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.*;

/** Full-body locomotion and hand poses over vanilla's walk cycle. Limbs stay rigid; joints only move with the torso that carries them. */
final class LocomotionLayer implements Poses.Layer {
    private static final double POINT_RANGE = 64;

    @Override public int order() { return 0; }

    @Override public void apply(AbstractClientPlayer p, HumanoidModel<?> m, float pt) {
        if (!BodyMotion.posable(p) || p.isPassenger() || p.isSleeping() || p.isVisuallySwimming()) return;
        BodyMotion b = BodyMotion.of(p);
        float age = p.tickCount + pt, tired = b.tired.at(pt), run = b.run.at(pt), air = b.air.at(pt), rise = b.rise.at(pt), land = b.land.at(pt);

        // Arms pump harder and wider at a run, and hang when spent.
        float swing = 1 + run * 0.35f;
        m.rightArm.xRot *= swing; m.leftArm.xRot *= swing;
        m.rightArm.zRot += run * 0.1f; m.leftArm.zRot -= run * 0.1f;
        m.rightArm.yRot -= run * 0.12f; m.leftArm.yRot += run * 0.12f;
        m.rightArm.xRot -= tired * (1 - run) * 0.18f; m.leftArm.xRot -= tired * (1 - run) * 0.18f;

        // Airborne: tucked on the way up, reaching for the floor on the way down.
        if (air > 0.001f) {
            float up = Math.max(0, rise), down = Math.max(0, -rise);
            m.rightLeg.xRot = Mth.lerp(air, m.rightLeg.xRot, -0.62f * up - 0.18f); m.leftLeg.xRot = Mth.lerp(air, m.leftLeg.xRot, 0.34f * up + 0.24f);
            m.rightLeg.z -= air * up * 1.2f;
            m.rightArm.zRot += air * (0.2f + 0.75f * down); m.leftArm.zRot -= air * (0.2f + 0.75f * down);
            m.rightArm.xRot -= air * up * 0.5f; m.leftArm.xRot -= air * up * 0.3f;
        }

        // Landing: hips drop, legs split, torso folds, then all of it springs back.
        float squat = Math.max(0, land);
        if (land != 0) {
            float d = land * 2.6f;
            for (ModelPart part : new ModelPart[]{m.head, m.body, m.rightArm, m.leftArm}) part.y += d;
            m.rightLeg.xRot -= squat * 0.5f; m.leftLeg.xRot += squat * 0.5f;
            m.rightLeg.y += squat * 0.6f; m.leftLeg.y += squat * 0.6f;
            m.rightArm.zRot += squat * 0.35f; m.leftArm.zRot -= squat * 0.35f;
        }

        // Breathing lifts the shoulders; exhaustion makes it deep and quick.
        float breath = Mth.sin(age * Mth.lerp(tired, 0.075f, 0.32f)) * Mth.lerp(tired, 0.12f, 0.55f);
        m.rightArm.y += breath; m.leftArm.y += breath;

        float yawTwist = m.head.yRot * 0.12f * (1 - run);
        tilt(m, b.leanF.at(pt) + tired * 0.17f + squat * 0.28f, b.leanS.at(pt), yawTwist);
        m.head.xRot += tired * 0.12f;

        float shove = b.shove.at(pt);
        if (shove > 0.001f) {
            raise(m.rightArm, shove, -1.32f, -0.22f, 0); raise(m.leftArm, shove, -1.32f, 0.22f, 0);
        }

        boolean right = p.getMainArm() == HumanoidArm.RIGHT;
        ModelPart main = right ? m.rightArm : m.leftArm, off = right ? m.leftArm : m.rightArm;
        float side = right ? 1 : -1;

        float inspect = PoseMath.ease(b.inspect.at(pt));
        if (inspect > 0.001f) {
            float turn = Mth.sin(age * 0.11f);
            raise(main, inspect, -1.28f + 0.06f * turn, -0.42f * side, 0.22f * turn * side);
            raise(off, inspect * 0.85f, -1.02f, 0.62f * side, 0);
            m.head.xRot = Mth.lerp(inspect * 0.6f, m.head.xRot, 0.42f);
        }

        float swap = b.swapAt(pt);
        if (swap != 0) { main.xRot += swap * 0.85f; main.zRot += swap * 0.22f * side; main.yRot += swap * 0.3f * side; }

        float reach = b.reachAt(pt);
        if (reach != 0) raise(main, reach, -1.42f + m.head.xRot * 0.7f, m.head.yRot * 0.8f - 0.12f * side, 0);

        float point = PoseMath.ease(b.point.at(pt));
        if (point > 0.001f) point(p, m, main, point, pt);

        float up = PoseMath.ease(b.surrender.at(pt));
        if (up > 0.001f) { // hands up in a wide V beside the head, swaying a little with the breath
            float sway = 0.03f * Mth.sin(age * 0.09f);
            raise(m.rightArm, up, -2.92f + sway, 0, -0.38f - sway); raise(m.leftArm, up, -2.92f - sway, 0, 0.38f - sway);
        }
    }

    /** Rotates everything above the hips as one rigid group. The head keeps its own aim. */
    private static void tilt(HumanoidModel<?> m, float pitch, float roll, float twist) {
        float hipY = m.rightLeg.y, hipZ = m.rightLeg.z;
        carry(m.head, hipY, hipZ, pitch, roll); carry(m.body, hipY, hipZ, pitch, roll);
        carry(m.rightArm, hipY, hipZ, pitch, roll); carry(m.leftArm, hipY, hipZ, pitch, roll);
        m.body.xRot += pitch; m.body.zRot += roll; m.body.yRot += twist;
        m.rightArm.xRot += pitch * 0.4f; m.leftArm.xRot += pitch * 0.4f;
        m.rightArm.zRot += roll; m.leftArm.zRot += roll;
        m.rightArm.z += twist * 5; m.leftArm.z -= twist * 5;
    }

    private static void carry(ModelPart part, float hipY, float hipZ, float pitch, float roll) {
        float y = part.y - hipY, z = part.z - hipZ, x = part.x;
        float y1 = y * Mth.cos(pitch) - z * Mth.sin(pitch), z1 = y * Mth.sin(pitch) + z * Mth.cos(pitch);
        part.x = x * Mth.cos(roll) - y1 * Mth.sin(roll);
        part.y = hipY + x * Mth.sin(roll) + y1 * Mth.cos(roll);
        part.z = hipZ + z1;
    }

    private static void raise(ModelPart arm, float w, float x, float y, float z) {
        arm.xRot = Mth.lerp(w, arm.xRot, x); arm.yRot = Mth.lerp(w, arm.yRot, y); arm.zRot = Mth.lerp(w, arm.zRot, z);
    }

    /** Aims the arm from its real shoulder at the very point under that player's crosshair. */
    private static void point(AbstractClientPlayer p, HumanoidModel<?> m, ModelPart arm, float w, float pt) {
        Vec3 t = crosshair(p, pt);
        double dx = t.x - Mth.lerp(pt, p.xo, p.getX()), dy = t.y - Mth.lerp(pt, p.yo, p.getY()), dz = t.z - Mth.lerp(pt, p.zo, p.getZ());
        double scale = 0.9375 * p.getScale();
        double[] a = PoseMath.toModel(dx, dy + (p.isCrouching() ? 0.125 * p.getScale() : 0), dz, Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot), scale);
        double ax = a[0] - arm.x / 16, ay = a[1] - arm.y / 16, az = a[2] - arm.z / 16;
        raise(arm, w, PoseMath.aimPitch(ax, ay, az), PoseMath.aimYaw(ax, ay, az), 0);
    }

    static Vec3 crosshair(Player p, float pt) {
        Vec3 eye = p.getEyePosition(pt), end = eye.add(p.getViewVector(pt).scale(POINT_RANGE));
        BlockHitResult h = p.level().clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
        if (h.getType() != HitResult.Type.MISS) end = h.getLocation();
        EntityHitResult e = ProjectileUtil.getEntityHitResult(p.level(), p, eye, end, new AABB(eye, end).inflate(1), x -> !x.isSpectator() && x.isPickable());
        return e == null ? end : e.getLocation();
    }
}
