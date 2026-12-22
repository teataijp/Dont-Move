package com.dontmove.alien.client;

import com.dontmove.alien.Vents;
import com.dontmove.alien.mixin.TongueAccess;
import com.dontmove.api.StationService.Vent;
import com.dontmove.client.ClientState;
import com.dontmove.core.Form;
import com.dontmove.core.SurfaceBasis;
import com.mojang.blaze3d.vertex.PoseStack;
import com.stalker.client.ClapperPlayerRenderer;
import com.stalker.client.StalkerClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import javax.annotation.Nullable;

import java.util.List;

/** Draws Stalker's Clapper where and how the station needs it: on any surface, half transformed, as a hanging tail, or as first-person claws. */
public final class ClapperRender {
    enum Pass { FULL, ARMS, TAIL }
    static Pass pass = Pass.FULL;
    private static boolean drawing;
    private static @Nullable AlienView.Pose frame;

    private ClapperRender() {}

    /** Placement for Stalker's physics and camera maths. Null keeps its upright default. */
    public static @Nullable AlienView.Pose frame(net.minecraft.world.entity.Entity e, float partial) {
        if (!AlienViews.station || !(e instanceof Player p)) return null;
        AlienView v = AlienViews.get(p.getUUID());
        if (v == null || v.form == Form.HUMAN) return null;
        return drawing && frame != null ? frame : v.pose(p, partial, false);
    }

    /** The hanging tail is posed by its clip; its ropes belong to the body still inside the duct. */
    public static boolean skipPhysics() { return drawing && pass == Pass.TAIL && hanging; }
    private static boolean hanging;

    /** Bone filter for the special passes. */
    public static void filter(BakedGeoModel model, boolean head) {
        if (drawing && pass != Pass.FULL) hide(model.topLevelBones(), head);
    }

    private static void hide(List<GeoBone> bones, boolean head) {
        for (GeoBone b : bones) {
            String n = b.getName();
            boolean show = !head && (pass == Pass.TAIL ? n.startsWith("tail_") : n.startsWith("upper_arm") || n.startsWith("elbow") || n.startsWith("forearm") || n.startsWith("wrist")
                    || n.startsWith("hand") || n.startsWith("thumb") || n.startsWith("index") || n.startsWith("middle") || n.startsWith("ring") || n.startsWith("little"));
            b.setHidden(!show);
            b.setChildrenHidden(false);
            hide(b.getChildBones(), head);
        }
    }

    static void player(RenderPlayerEvent.Pre e) {
        if (!AlienViews.station || !(e.getEntity() instanceof AbstractClientPlayer p)) return;
        AlienView v = AlienViews.get(p.getUUID());
        if (v == null || v.form == Form.HUMAN) { AlienVision.silhouette(e, p); return; }
        float partial = e.getPartialTick();
        PoseStack ps = e.getPoseStack();
        ps.pushPose();
        if (p.isCrouching()) ps.translate(0, 2.0 * p.getScale() / 16.0, 0);
        if (v.tail >= 0) hangingTail(v, p, partial, ps, e.getMultiBufferSource());
        else if (v.form != Form.MORPHING || v.formTick >= 7) draw(v, p, partial, ps, e.getMultiBufferSource(), e.getPackedLight(), Pass.FULL);
        ps.popPose();
        if (!v.transition() || !Rig.showsHuman(v)) e.setCanceled(true);
    }

    private static void draw(AlienView v, AbstractClientPlayer p, float partial, PoseStack ps, MultiBufferSource buffers, int light, Pass what) {
        ClapperPlayerRenderer r = StalkerClient.renderer();
        if (r == null) return;
        frame = v.pose(p, partial, what == Pass.FULL);
        pass = what;
        drawing = true;
        ps.pushPose();
        try {
            ps.translate(frame.shift().x, frame.shift().y, frame.shift().z);
            ps.mulPose(frame.turn());
            ps.scale(frame.scale(), frame.scale(), frame.scale());
            ps.translate(0, -0.02, 0);
            r.render(p, p.getYRot(), partial, ps, buffers, light);
        } finally { ps.popPose(); drawing = false; pass = Pass.FULL; frame = null; }
        // rope points are already in world space
        if (what == Pass.FULL && !v.transition()) TongueAccess.render(p, partial, ps, buffers, light);
    }

    /** The tail slides out of the grate and hangs into the room while the body is still in the duct. */
    private static void hangingTail(AlienView v, AbstractClientPlayer p, float partial, PoseStack ps, MultiBufferSource buffers) {
        ClapperPlayerRenderer r = StalkerClient.renderer();
        Vent vent = Vents.byIndex(v.tailVent);
        if (r == null || vent == null) return;
        float out = Mth.clamp((v.tail + partial) / 7, 0, 1);
        out = 1 - (1 - out) * (1 - out);
        BlockPos g = vent.grate();
        Vec3 at = new Vec3(Mth.lerp(partial, p.xo, p.getX()), Mth.lerp(partial, p.yo, p.getY()), Mth.lerp(partial, p.zo, p.getZ()));
        float s = 0.62f;
        Quaternionf down = SurfaceBasis.rotation(new Vector3d(0, 1, 0), new Vector3d(0, 0, 1));
        down.rotateX(Mth.sin((v.tail + partial) * 0.35f) * 0.08f);
        // pelvis in blocks: 0.92 up, 0.45 behind
        Vector3f pelvis = down.transform(new Vector3f(0, 0.92f, 0.45f)).mul(s);
        double x = g.getX() + .5 - at.x - pelvis.x, y = g.getY() + 0.5 + (1 - out) * 4.2 - at.y - pelvis.y, z = g.getZ() + .5 - at.z - pelvis.z;
        ps.pushPose();
        pass = Pass.TAIL;
        drawing = hanging = true;
        try {
            ps.translate(x, y, z);
            ps.mulPose(down.mul(SurfaceBasis.floor(AlienView.bodyYaw(p, partial)).rotation().conjugate()));
            ps.scale(s, s, s);
            r.render(p, p.getYRot(), partial, ps, buffers, LevelRenderer.getLightColor(p.level(), g.below()));
        } finally { ps.popPose(); drawing = hanging = false; pass = Pass.FULL; }
    }

    /** First person: the creature's own claws, or its tail while striking with it. */
    static void level(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) AlienVision.ripples(e);
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || !AlienViews.station || mc.player == null || e.getCamera().isDetached() || e.getCamera().getEntity() != mc.player) return;
        AlienView v = AlienViews.me();
        if (v == null || v.form == Form.HUMAN || v.form == Form.MORPHING && v.formTick < 11 || v.form == Form.REVERTING && v.formTick > 16 || v.tail >= 0 || mc.options.hideGui) return;
        AbstractClientPlayer p = mc.player;
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        PoseStack ps = new PoseStack();
        ps.translate(Mth.lerp(partial, p.xo, p.getX()) - cam.x, Mth.lerp(partial, p.yo, p.getY()) - cam.y, Mth.lerp(partial, p.zo, p.getZ()) - cam.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        boolean tail = v.doing(com.dontmove.alien.AlienNet.Act.STAB, 18) || v.doing(com.dontmove.alien.AlienNet.Act.SWEEP, 20);
        int light = LevelRenderer.getLightColor(p.level(), BlockPos.containing(p.getEyePosition(partial)));
        draw(v, p, partial, ps, buffers, light, tail ? Pass.TAIL : Pass.ARMS);
        buffers.endBatch();
    }

    static void hand(RenderHandEvent e) {
        AlienView v = AlienViews.me();
        if (v != null && (v.form == Form.CREATURE || v.form == Form.REVERTING && v.formTick < 20 || v.form == Form.MORPHING && v.formTick > 9)) e.setCanceled(true);
        else if (Minecraft.getInstance().player != null && ClientState.captures.containsKey(Minecraft.getInstance().player.getUUID())) e.setCanceled(true);
    }

    /** Keeps the head-height camera out of walls and ceilings: the head may lean through, the view never does. */
    public static Vec3 clipCamera(net.minecraft.world.entity.Entity e, float partial, Vec3 eyes) {
        if (!AlienViews.station) return eyes;
        double h = e.getBbHeight();
        Vec3 heart = new Vec3(Mth.lerp(partial, e.xo, e.getX()), Mth.lerp(partial, e.yo, e.getY()) + (h > 2 ? 1.6 : h / 2), Mth.lerp(partial, e.zo, e.getZ()));
        Vec3 d = eyes.subtract(heart);
        double len = d.length();
        if (len < 0.05) return eyes;
        Vec3 dir = d.scale(1 / len);
        HitResult hit = e.level().clip(new ClipContext(heart, heart.add(dir.scale(len + 0.25)), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, e));
        return hit.getType() == HitResult.Type.MISS ? eyes : heart.add(dir.scale(Math.max(0, hit.getLocation().distanceTo(heart) - 0.25)));
    }
}
