package com.dontmove.player.client;

import com.dontmove.player.PoseMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** First-person hand poses. Vanilla draws hands after clearing depth, so nothing here can sink into a wall. */
final class HandView {
    private HandView() {}

    /** Runs before item renderers: transforms put on the pose stack carry whatever they draw. */
    static void render(RenderHandEvent e) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !PlayerClient.onStation()) return;
        if (e.getHand() == InteractionHand.OFF_HAND) { e.setCanceled(true); return; }
        BodyMotion b = BodyMotion.of(p);
        float pt = e.getPartialTick(), side = p.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        PoseStack ps = e.getPoseStack();

        float point = PoseMath.ease(b.point.at(pt));
        if (point > 0.01f && e.getItemStack().isEmpty()) {
            pointArm(p, ps, e, point, side, pt);
            e.setCanceled(true);
            return;
        }

        float up = PoseMath.ease(b.surrender.at(pt));
        if (up > 0.01f && e.getItemStack().isEmpty()) {
            float walk = Mth.sin((p.tickCount + pt) * 0.09f) * 0.012f;
            for (int s = -1; s <= 1; s += 2) {
                Vector3f shoulder = new Vector3f(0.62f * s, -1.02f - 0.85f * (1 - up) + walk * s, -0.78f);
                arm(p, ps, e, shoulder, new Vector3f(0.10f * s, 1, 0.10f).normalize(), 1.15f, s);
            }
            e.setCanceled(true);
            return;
        }

        // Tired hands sag and bob with the breath.
        float tired = b.tired.at(pt), age = p.tickCount + pt;
        if (tired > 0.01f) ps.translate(0, tired * (-0.03f + 0.014f * Mth.sin(age * 0.32f)), 0);

        float reach = b.reachAt(pt);
        if (reach != 0) { ps.translate(-0.16f * side * reach, 0.1f * reach, -0.3f * reach); }

        float w = PoseMath.ease(b.inspect.at(pt));
        if (w > 0.001f && !e.getItemStack().isEmpty()) {
            float t = age * 0.09f, px = 0.56f * side, py = -0.52f, pz = -0.72f;
            ps.translate(px - 0.36f * side * w, py + 0.27f * w, pz + 0.04f * w);
            ps.mulPose(Axis.YP.rotationDegrees(w * side * (28 + 46 * Mth.sin(t))));
            ps.mulPose(Axis.XP.rotationDegrees(w * (10 + 16 * Mth.sin(t * 0.73f + 1))));
            ps.mulPose(Axis.ZP.rotationDegrees(w * side * 9 * Mth.sin(t * 0.51f)));
            ps.translate(-px, -py, -pz);
        }
    }

    /** The whole arm reaches out towards the crosshair: its root stays below the frame while the hand ends up well into the picture. */
    private static void pointArm(LocalPlayer p, PoseStack ps, RenderHandEvent e, float w, float side, float pt) {
        double far = Math.max(2.4, LocomotionLayer.crosshair(p, pt).distanceTo(p.getEyePosition(pt)));
        Vector3f shoulder = new Vector3f(0.42f * side, -0.5f - 0.6f * (1 - w), -0.12f - 0.4f * w);
        // Camera space: the crosshair is straight down -Z, so this line passes through it exactly.
        arm(p, ps, e, shoulder, new Vector3f(0, 0, (float) -far).sub(shoulder).normalize(), 1 + 0.65f * w, side);
    }

    /** Draws a bare arm from a shoulder along a direction, in camera space. length stretches it along itself. */
    private static void arm(LocalPlayer p, PoseStack ps, RenderHandEvent e, Vector3f shoulder, Vector3f dir, float length, float side) {
        // As if raised from the player's own side: body upright and facing forward, arm hanging, then swung onto the line.
        float lean = 0.1f * side; // rest angle vanilla gives the arm when it draws a first-person hand
        Vector3f hang = new Vector3f(Mth.sin(lean), -Mth.cos(lean), 0);
        ps.pushPose();
        ps.translate(shoulder.x, shoulder.y, shoulder.z);
        ps.mulPose(new Quaternionf().rotationTo(hang, dir));
        ps.mulPose(Axis.ZP.rotationDegrees(180));
        ps.scale(1, length, 1);
        boolean slim = p.getSkin().model() == net.minecraft.client.resources.PlayerSkin.Model.SLIM;
        ps.translate((slim ? 5.5f : 6f) / 16 * side, (slim ? -2.5f : -2f) / 16, 0);
        var r = (PlayerRenderer) Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(p);
        if (side > 0) r.renderRightHand(ps, e.getMultiBufferSource(), e.getPackedLight(), p);
        else r.renderLeftHand(ps, e.getMultiBufferSource(), e.getPackedLight(), p);
        ps.popPose();
    }
}
