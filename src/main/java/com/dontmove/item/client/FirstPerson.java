package com.dontmove.item.client;

import com.dontmove.client.ClientState;
import com.dontmove.item.Gun;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Floating first-person hands holding the real model. Camera space: x right, y up, -z ahead, blocks. */
final class FirstPerson {
    private FirstPerson() {}
    private static final float DEG = Mth.DEG_TO_RAD;
    private static final Vector3f LEFT_ARM = new Vector3f(-.42f, -.55f, .62f);
    private static float wall, wallO; private static int wallTick;

    static void render(RenderHandEvent e) {
        Minecraft mc = Minecraft.getInstance(); LocalPlayer p = mc.player;
        if (e.isCanceled() || p == null || !ItemClient.station()) return;
        ItemStack held = p.getMainHandItem(); PropDef d = PropItem.def(held);
        HandAnim.State s = HandAnim.of(p.getId());
        float pt = e.getPartialTick(), t = HandAnim.now(pt);
        if (e.getHand() == InteractionHand.OFF_HAND) { if (d != null) e.setCanceled(true); return; }
        boolean follow = s.thrownDef != null && t - s.thrown < 7 && (d == null || d == s.thrownDef && s.equip < s.thrown); // the server may take a moment to empty the slot
        if (d == null && !follow) return;
        e.setCanceled(true);
        if (ClientState.bodies.containsKey(p.getUUID()) || p.isInvisible()) return;
        boolean lefty = p.getMainArm() == HumanoidArm.LEFT;
        PoseStack ps = e.getPoseStack(); MultiBufferSource buf = e.getMultiBufferSource(); int light = e.getPackedLight();
        if (follow) { // the empty hand finishes the throw
            float k = (t - s.thrown) / 7, o = 1 - k;
            Vector3f at = new Vector3f(.30f - .1f * o, -.40f + .28f * o - .4f * k, -.62f - .24f * o);
            if (lefty) at.x = -at.x;
            arm(p, ps, buf, light, at, new Vector3f(lefty ? -.30f : .30f, -.55f, .75f), .0f, lefty);
            return;
        }

        Vector3f pos = new Vector3f(d.fpPos), rot = new Vector3f(d.fpRot);
        Gun gun = HandAnim.gun(held);
        float aim = s.aim(pt), charge = s.charge(pt), swing = HandAnim.swing(t, s, d);

        // idle breathing and settle
        pos.y += Mth.sin(t * .05f) * .004f * (1 - aim);
        // raise from below when it comes to hand
        float up = 1 - HandAnim.smooth((t - s.equip) / 6); pos.y -= up * .55f; rot.x -= up * 35;

        // look at it from both sides
        float in = t - s.inspect; boolean busy = in >= 0 && in < 56;
        if (busy) {
            float w = HandAnim.smooth(Math.min(in / 9, (56 - in) / 9));
            pos.lerp(new Vector3f(d.twoHanded() && !d.gun() ? .12f : .14f, -.20f, Math.min(-.62f, pos.z)), w * .85f);
            rot.y += w * (Mth.sin(in * .13f) * 62); rot.x += w * (Mth.sin(in * .085f + .6f) * 22); rot.z += w * Mth.cos(in * .1f) * 9;
        }
        if (aim > 0 && d.sight != null) {
            float z = d.style.equals("rifle") ? -.40f : -.58f;
            pos.lerp(new Vector3f(-(d.sight[0] - d.grip[0]) / 16, -(d.sight[1] - d.grip[1]) / 16 - .004f, z), aim); rot.mul(1 - aim);
        }
        if (gun != null) {
            float str = gun == Gun.SHOTGUN ? 1.25f : gun == Gun.DESERT_EAGLE ? 1f : .3f, k = HandAnim.kick(t, s.fire, 9);
            pos.z += .15f * k * str; pos.y += .035f * k * str; rot.x += 13 * k * str * (1 - .45f * aim); rot.z += 2.5f * k * str;
            float pump = gun == Gun.SHOTGUN ? PartRenderer.pump(s, t) : 0; rot.x += pump * 4; rot.z -= pump * 5; pos.z += pump * .03f;
            float dry = HandAnim.kick(t, s.empty, 4); rot.x -= dry * 1.2f;
        }
        if (charge > 0) { pos.add(.05f * charge, .10f * charge, .20f * charge); rot.x += charge * (d.tip != null ? 6 : 26); float tr = charge > .95f ? Mth.sin(t * 2.4f) * .0025f : 0; pos.y += tr; }
        if (swing != 0) swing(d, swing, pos, rot);
        float jolt = HandAnim.kick(t, s.hit, 5); pos.z += jolt * .06f;
        float use = HandAnim.kick(t, s.use, 7);
        if (use > 0) switch (d.use) {
            case "soda", "rattle" -> { pos.y += Mth.sin((t - s.use) * 2.6f) * .06f * use; rot.z += Mth.sin((t - s.use) * 2.6f) * 14 * use; }
            case "dribble" -> pos.y -= Mth.sin(Mth.clamp((t - s.use) / 7, 0, 1) * Mth.PI) * .3f;
            case "papers" -> { pos.z -= .12f * use; rot.x -= 24 * use; }
            case "scanner", "syringe" -> pos.add(-.05f * use, .03f * use, -.08f * use);
            case "cone", "horn", "airhorn" -> pos.add(-.10f * use, .08f * use, .04f * use);
            default -> { pos.z -= .05f * use; pos.y -= .015f * use; }
        }
        float eat = t - s.eat;
        if (eat >= 0 && eat < 28) {
            float w = HandAnim.smooth(Math.min(eat / 5, (28 - eat) / 4)), chew = Mth.sin(eat * .95f) * .025f;
            pos.lerp(new Vector3f(.07f, -.20f + chew, -.40f), w * .85f); rot.x += w * (d.use.equals("soda") ? 62 : 16); rot.y += w * 14;
        }
        float spray = s.spray(pt); if (spray > 0) { pos.x += Mth.sin(t * 3.1f) * .006f * spray; pos.y += Mth.sin(t * 4.3f) * .005f * spray; pos.z += .03f * spray; }

        float back = retreat(mc, p, d, pt); // long objects tip up in front of a wall instead of poking into it
        if (back > 0) { pos.z += back * .34f; pos.y -= back * .06f; rot.x += back * (d.gun() || d.half[2] > 7 ? 42 : 14); }

        // Left-handed: the same motion through a mirror. Wide objects carried by both sides already look the same.
        boolean mirror = lefty && (d.left == null || Math.abs(d.left[0] - d.grip[0]) < 2);
        if (mirror) { pos.x = -pos.x; rot.y = -rot.y; rot.z = -rot.z; }
        Quaternionf q = new Quaternionf().rotationXYZ(rot.x * DEG, rot.y * DEG, rot.z * DEG);
        ps.pushPose();
        ps.translate(pos.x, pos.y, pos.z); ps.mulPose(q);
        if (d.use.equals("duck") || d.use.equals("plush") || d.use.equals("chicken") || d.use.equals("squeeze")) { float k = HandAnim.kick(t, Math.max(s.use, d.use.equals("chicken") ? s.swing : -999), 7); ps.scale(1 + k * .14f, 1 - k * .28f, 1 + k * .14f); }
        ps.translate(.5f - d.grip[0] / 16, .5f - d.grip[1] / 16, .5f - d.grip[2] / 16);
        PartRenderer.holder = s; PartRenderer.local = true;
        var ir = mc.getItemRenderer();
        ir.render(held, ItemDisplayContext.NONE, false, ps, buf, light, OverlayTexture.NO_OVERLAY, ir.getModel(held, p.level(), p, 0));
        PartRenderer.holder = HandAnim.IDLE; PartRenderer.local = false;
        if (gun != null && gun != Gun.TASER && t - s.fire >= 0 && t - s.fire < 1.7f && d.muzzle != null) {
            ps.translate(-.5f + d.muzzle[0] / 16, -.5f + d.muzzle[1] / 16, -.5f + d.muzzle[2] / 16 - .05f);
            ItemFx.flashQuad(ps, buf, gun == Gun.SHOTGUN ? .55f : .42f, 1 - (t - s.fire) / 1.9f, s.fire * 71);
        }
        ps.popPose();

        Vector3f dir = new Vector3f(d.armDir);
        if (mirror) dir.x = -dir.x;
        arm(p, ps, buf, light, pos, dir, d.handIn, mirror);
        if (d.left != null) {
            Vector3f l = new Vector3f(d.left[0] - d.grip[0], d.left[1] - d.grip[1], d.left[2] - d.grip[2] + (gun == Gun.SHOTGUN ? PartRenderer.pump(s, t) * 3.2f : 0)).div(16);
            q.transform(l).add(pos);
            Vector3f other = new Vector3f(LEFT_ARM); if (mirror) other.x = -other.x;
            arm(p, ps, buf, light, l, other, d.handIn, !mirror);
        }
    }

    private static void swing(PropDef d, float w, Vector3f pos, Vector3f rot) {
        float back = Math.max(0, -w), hit = Math.max(0, w);
        if (d.tip != null || d.style.equals("stab") && !d.id.equals("pan")) { // thrust
            pos.add(-.12f * hit + .04f * back, .10f * hit, .14f * back - .34f * hit); rot.x -= 14 * hit; rot.y += 10 * hit;
        } else if (d.style.equals("tool") || d.id.equals("pan") || d.style.equals("mop")) { // overhead arc
            pos.add(-.20f * hit + .06f * back, .16f * back + .06f * hit, .10f * back - .22f * hit); rot.x += 42 * back - 62 * hit; rot.z += 24 * hit - 10 * back;
        } else { // shove or bash
            pos.add(-.10f * hit, .06f * back + .05f * hit, .16f * back - .30f * hit); rot.x += 16 * back - 26 * hit; rot.y += 12 * hit;
        }
    }

    private static float retreat(Minecraft mc, LocalPlayer p, PropDef d, float pt) {
        if (wallTick != HandAnim.clock()) {
            wallTick = HandAnim.clock(); wallO = wall;
            double len = Math.min(1.7, .62 + (d.grip[2] - (d.center[2] - d.half[2])) / 16.0);
            Vec3 eye = p.getEyePosition(pt), end = eye.add(p.getViewVector(pt).scale(len));
            var hit = p.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            float want = hit.getType() == HitResult.Type.MISS ? 0 : (float) Mth.clamp((len - hit.getLocation().distanceTo(eye)) / len * 1.5, 0, 1);
            wall = Mth.lerp(.4f, wall, want);
        }
        return Mth.lerp(pt, wallO, wall);
    }

    /** Draws one sleeve with its fist at a point, reaching back toward dir. */
    static void arm(AbstractClientPlayer p, PoseStack ps, MultiBufferSource buf, int light, Vector3f at, Vector3f dir, float in, boolean left) {
        if (!(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(p) instanceof PlayerRenderer r)) return;
        PlayerModel<AbstractClientPlayer> m = r.getModel();
        dir.normalize();
        ps.pushPose();
        ps.translate(at.x - dir.x * in, at.y - dir.y * in, at.z - dir.z * in);
        ps.mulPose(new Quaternionf().rotationTo(0, 1, 0, dir.x, dir.y, dir.z));
        ps.scale(.68f, .68f, .68f);
        ps.mulPose(Axis.XP.rotationDegrees(180));
        // Slim arms are three pixels wide and hang half a pixel lower.
        boolean slim = p.getSkin().model() == PlayerSkin.Model.SLIM; float across = slim ? 5.5f / 16 : 6f / 16;
        ps.translate(left ? -across : across, slim ? -12.5f / 16 : -12f / 16, 0);
        ModelPart arm = left ? m.leftArm : m.rightArm, sleeve = left ? m.leftSleeve : m.rightSleeve;
        arm.resetPose(); sleeve.copyFrom(arm); arm.visible = true; sleeve.visible = p.isModelPartShown(left ? PlayerModelPart.LEFT_SLEEVE : PlayerModelPart.RIGHT_SLEEVE);
        var skin = p.getSkin().texture();
        arm.render(ps, buf.getBuffer(RenderType.entitySolid(skin)), light, OverlayTexture.NO_OVERLAY);
        sleeve.render(ps, buf.getBuffer(RenderType.entityTranslucent(skin)), light, OverlayTexture.NO_OVERLAY);
        ps.popPose();
    }
}
