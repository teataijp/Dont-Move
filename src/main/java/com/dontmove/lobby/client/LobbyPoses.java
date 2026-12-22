package com.dontmove.lobby.client;

import com.dontmove.api.Services;
import com.dontmove.client.Poses;
import com.dontmove.lobby.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;

/** Limbs for carrying balls, aiming practice guns, playing machines and posing for photos. */
final class LobbyPoses implements Poses.Layer {
    @Override public int order() { return 110; }

    @Override public void apply(AbstractClientPlayer p, HumanoidModel<?> m, float pt) {
        if (!Shuttle.INTERIOR.contains(p.position()) || !Services.station.isStation(p.level())) return;
        Machine at = playing(p);
        if (at instanceof Arcade) { float j = (float) Math.sin((p.tickCount + pt) * .9f) * .08f; arm(m.rightArm, -1.05f + j, -.18f, 0); arm(m.leftArm, -1.05f - j, .18f, 0); m.head.xRot = .35f; return; }
        if (at instanceof PoolTable) { arm(m.rightArm, -.35f, -.3f, .35f); arm(m.leftArm, -1.35f, .25f, 0); m.head.xRot = .3f; return; }
        if (p.getMainHandItem().getItem() instanceof LobbyItem i) {
            float c = p instanceof LocalPlayer ? Controls.charge() : 0;
            switch (i.kind) {
                case BASKETBALL -> { float x = -1.0f - 1.6f * c; arm(m.rightArm, x, -.32f, 0); arm(m.leftArm, x, .32f, 0); }
                case BOWLING_BALL -> { arm(m.rightArm, -.25f + 1.1f * c, 0, .05f); arm(m.leftArm, -.4f, .1f, -.25f); }
                case PRACTICE_GUN -> { arm(m.rightArm, -1.5708f + m.head.xRot, m.head.yRot - .05f, 0); arm(m.leftArm, -1.5f + m.head.xRot, m.head.yRot + .55f, 0); }
                default -> arm(m.rightArm, -.95f, -.2f, 0);
            }
            return;
        }
        if (p.position().distanceToSqr(-15.5, 96, -128.5) < 16 && Controls.find(StrengthBag.class) instanceof StrengthBag bag && bag.winding(p.getUUID())) { arm(m.rightArm, .75f, .25f, .3f); arm(m.leftArm, -1.25f, .35f, 0); return; }
        if (Shuttle.STAGE.contains(p.position()) && Controls.booth() instanceof PhotoBooth b) arms(m, Figure.arms(b.pose(p.getUUID())));
    }

    private static Machine playing(AbstractClientPlayer p) {
        for (Shuttle.Spot s : Shuttle.spots()) if (s.kind() == Machine.Kind.ARCADE || s.kind() == Machine.Kind.POOL)
            if (p.level().getBlockEntity(s.pos()) instanceof MachineEntity e && e.machine().uses(p)) return e.machine();
        return null;
    }
    static void arms(HumanoidModel<?> m, float[] a) { if (a != null) { arm(m.rightArm, a[0], 0, a[1]); arm(m.leftArm, a[2], 0, a[3]); } }
    private static void arm(ModelPart a, float x, float y, float z) { a.xRot = x; a.yRot = y; a.zRot = z; }
}
