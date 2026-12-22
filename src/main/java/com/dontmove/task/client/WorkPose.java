package com.dontmove.task.client;

import com.dontmove.client.Poses;
import com.dontmove.task.Job;
import com.dontmove.task.Kind;
import com.dontmove.task.TaskFixture;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Map;

/** What other people see while someone works: reaching, wheel turning, scrubbing, peering, and the pad stance. */
final class WorkPose implements Poses.Layer {
    /** People at a station right now, by entity id. */
    private static final Map<Integer, Integer> SEATED = new HashMap<>();

    static void scan(ClientLevel level) {
        SEATED.clear();
        for (Entity e : level.entitiesForRendering()) if (e instanceof TaskFixture f) {
            int who = f.state().getInt("occ");
            if (who == 0) continue;
            Kind k = f.kind();
            if (k == Kind.VALVE || k == Kind.PRESS_GAUGE) SEATED.put(who, Job.TURN);
            else if (k == Kind.CAL_PAD) SEATED.put(who, Job.PAD);
            else if (k == Kind.PRESS_READER) SEATED.put(who, Job.PRESS);
        }
    }

    @Override public int order() { return 200; }
    @Override public void apply(AbstractClientPlayer p, HumanoidModel<?> m, float partial) {
        int[] w = TaskClientState.WORK.get(p.getId());
        Integer seat = SEATED.get(p.getId());
        if (w == null && seat == null) return;
        int style = w != null ? w[0] : seat;
        // Acting eases out over the last ticks; a held station keeps a calm version of the pose.
        float act = w == null ? 0 : Mth.clamp((w[1] - partial) / 6f, 0, 1), k = seat != null ? Math.max(0.85f, act) : act, t = p.tickCount + partial;
        switch (style) {
            case Job.TURN -> {
                float s = Mth.sin(t * 0.55f) * 0.35f * act;
                arm(m.rightArm, k, -1.25f + s, -0.18f, 0); arm(m.leftArm, k, -1.25f - s, 0.18f, 0);
                m.body.xRot += 0.08f * k;
            }
            case Job.SCRUB -> {
                float s = Mth.sin(t * 0.9f);
                arm(m.rightArm, k, -0.75f + 0.15f * s, 0.45f * s, 0.05f); arm(m.leftArm, k, -0.7f + 0.15f * s, 0.35f + 0.35f * s, 0);
                m.body.xRot += 0.3f * k; m.head.xRot += 0.2f * k;
            }
            case Job.PAD -> {
                arm(m.rightArm, k, -0.25f - 0.35f * act, 0, 0.42f); arm(m.leftArm, k, -0.25f - 0.35f * act, 0, -0.42f);
                m.rightLeg.zRot = Mth.lerp(k, m.rightLeg.zRot, 0.14f); m.leftLeg.zRot = Mth.lerp(k, m.leftLeg.zRot, -0.14f);
                m.rightLeg.xRot *= 1 - k; m.leftLeg.xRot *= 1 - k;
            }
            case Job.PEER -> { m.body.xRot += 0.35f * k; m.head.xRot += 0.25f * k; arm(m.rightArm, k, -1.0f, -0.35f, 0); arm(m.leftArm, k, -1.0f, 0.35f, 0); }
            case Job.PLACE -> { float s = Mth.sin(act * Mth.PI); arm(m.rightArm, k, -1.1f - 0.45f * s, -0.12f, 0); arm(m.leftArm, k * 0.6f, -0.8f, 0.25f, 0); }
            default -> arm(m.rightArm, k, -1.45f + 0.15f * Mth.sin(act * Mth.PI), -0.05f, 0);
        }
        // Sleeves and jacket follow; vanilla copies them before layers run.
        if (m instanceof net.minecraft.client.model.PlayerModel<?> q) {
            q.rightSleeve.copyFrom(m.rightArm); q.leftSleeve.copyFrom(m.leftArm); q.jacket.copyFrom(m.body);
            q.rightPants.copyFrom(m.rightLeg); q.leftPants.copyFrom(m.leftLeg);
        }
        m.hat.copyFrom(m.head);
    }
    private static void arm(ModelPart a, float k, float x, float y, float z) {
        a.xRot = Mth.lerp(k, a.xRot, x); a.yRot = Mth.lerp(k, a.yRot, y); a.zRot = Mth.lerp(k, a.zRot, z);
    }
}
