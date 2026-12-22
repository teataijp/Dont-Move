package com.dontmove.alien.client;

import com.dontmove.alien.VentPath;
import com.dontmove.client.ClientState;
import com.dontmove.client.Poses;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import com.dontmove.core.Form;

/** Human body poses owned by this module: the hunch before the change, climbing through a grate, and hanging in a grip. */
final class AlienPoses {
    private AlienPoses() {}

    static void init() {
        Poses.register(new Poses.Layer() {
            @Override public int order() { return 250; }
            @Override public void apply(AbstractClientPlayer p, HumanoidModel<?> m, float partial) { change(p, m, partial); }
        });
        Poses.register(new Poses.Layer() {
            @Override public int order() { return 300; }
            @Override public void apply(AbstractClientPlayer p, HumanoidModel<?> m, float partial) { if (ClientState.captures.containsKey(p.getUUID())) captive(p, m, partial); }
        });
    }

    private static void change(AbstractClientPlayer p, HumanoidModel<?> m, float partial) {
        AlienView v = AlienViews.get(p.getUUID());
        if (v == null) return;
        float t = p.tickCount + partial;
        if (v.path != null && v.form == Form.HUMAN) {
            double at = v.passed(partial); boolean grip = v.path.gripping(at), up = v.path.kind() == VentPath.Kind.ENTER;
            float swing = Mth.sin((float) at * 0.7f) * 0.55f, heave = grip ? Mth.sin((float) at * 0.45f) * 0.12f : 0;
            m.rightArm.xRot = grip ? -2.95f + heave : up ? -2.9f : -2.2f; m.leftArm.xRot = grip ? -2.95f - heave : up ? -2.9f : -2.2f;
            m.rightArm.yRot = m.leftArm.yRot = 0;
            m.rightArm.zRot = grip ? 0.1f : 0.35f; m.leftArm.zRot = -m.rightArm.zRot;
            m.rightLeg.xRot = grip ? swing : up ? 0.5f : 0.25f; m.leftLeg.xRot = grip ? -swing : up ? 0.15f : -0.2f;
            sync(m);
            return;
        }
        if (!v.transition()) return;
        float k = Rig.hunch(v, partial);
        if (k <= 0) return;
        // fold forward over planted feet while the shoulders jerk
        float jerk = Mth.sin(t * 2.7f) * 0.06f * k;
        m.body.xRot = 0.85f * k; m.body.zRot = jerk;
        m.body.y += 4.6f * k;
        m.head.y += 6.2f * k; m.head.z -= 1.5f * k;
        m.head.xRot = Mth.lerp(k, m.head.xRot, 0.55f); m.head.zRot = jerk * 2;
        for (ModelPart arm : new ModelPart[]{m.rightArm, m.leftArm}) { arm.y += 5.6f * k; arm.xRot = Mth.lerp(k, arm.xRot, -0.25f + jerk * 3); arm.yRot *= 1 - k; }
        m.rightArm.zRot = Mth.lerp(k, m.rightArm.zRot, 0.5f); m.leftArm.zRot = Mth.lerp(k, m.leftArm.zRot, -0.5f);
        for (ModelPart leg : new ModelPart[]{m.rightLeg, m.leftLeg}) { leg.z += 5.5f * k; leg.xRot *= 1 - k; }
        m.rightLeg.zRot = 0.12f * k; m.leftLeg.zRot = -0.12f * k;
        sync(m);
    }

    /** Both hands on the claw at the chest, legs kicking. The head stays free: captives keep their look. */
    private static void captive(AbstractClientPlayer p, HumanoidModel<?> m, float partial) {
        float t = p.tickCount + partial, kick = Mth.sin(t * 0.75f), pull = Mth.sin(t * 1.3f) * 0.12f;
        m.body.xRot = 0.08f; m.body.yRot = 0; m.body.zRot = 0;
        m.rightArm.xRot = -1.15f + pull; m.leftArm.xRot = -1.15f - pull;
        m.rightArm.yRot = -0.55f; m.leftArm.yRot = 0.55f;
        m.rightArm.zRot = 0.1f; m.leftArm.zRot = -0.1f;
        m.rightLeg.xRot = -0.15f + kick * 0.6f; m.leftLeg.xRot = -0.15f - kick * 0.6f;
        m.rightLeg.zRot = 0.06f; m.leftLeg.zRot = -0.06f;
        m.rightLeg.yRot = m.leftLeg.yRot = 0;
        sync(m);
    }

    private static void sync(HumanoidModel<?> m) {
        m.hat.copyFrom(m.head);
        if (m instanceof PlayerModel<?> q) {
            q.jacket.copyFrom(m.body); q.rightSleeve.copyFrom(m.rightArm); q.leftSleeve.copyFrom(m.leftArm); q.rightPants.copyFrom(m.rightLeg); q.leftPants.copyFrom(m.leftLeg);
        }
    }
}
