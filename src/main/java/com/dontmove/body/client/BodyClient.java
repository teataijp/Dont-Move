package com.dontmove.body.client;

import com.dontmove.DontMove;
import com.dontmove.body.BodyGate;
import com.dontmove.body.BodyNet;
import com.dontmove.client.CameraFx;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.client.Poses;
import com.dontmove.client.ui.Ui;
import com.dontmove.core.Form;
import com.dontmove.core.RagdollCause;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Client side of this module: replays the accepted path, dresses it with the articulated body, and stands players up. */
public final class BodyClient {
    private static final Map<UUID, Limp> LIMP = new HashMap<>();
    /** Real models stay hidden a moment after recovery so the player never flashes at a stale interpolated position. */
    private static final Map<Integer, Integer> UNHIDE = new HashMap<>();
    private static final Set<UUID> PUSHED = new HashSet<>();

    /**
     * A creature sees humans only up close. Beyond that the articulated body is not drawn and the ordinary player model
     * stands in for it, so whoever renders noise silhouettes treats limp and walking humans alike.
     */
    private static boolean articulated(AbstractClientPlayer p) {
        LocalPlayer me = Minecraft.getInstance().player;
        return me == null || p == me || ClientState.form(me.getUUID()) != Form.CREATURE || ClientState.fellowAliens.contains(p.getUUID()) || p.distanceToSqr(me) <= 9;
    }

    private BodyClient() {}

    public static void init(IEventBus modBus) {
        Inputs.register(new BodyInput.Down());
        Inputs.register(new BodyInput.Collapse());
        Poses.register(new BodyPose());
        modBus.addListener((RegisterGuiLayersEvent e) -> e.registerAboveAll(DontMove.id("body_prompt"), (g, d) -> hud(g)));
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ClientTickEvent.Post e) -> tick());
        bus.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> clear());
        bus.addListener(EventPriority.LOWEST, (MovementInputUpdateEvent e) -> { if (e.getEntity() instanceof LocalPlayer && local() != null) freeze(e.getInput()); });
        bus.addListener((RenderHandEvent e) -> { if (local() != null) e.setCanceled(true); });
        bus.addListener(EventPriority.LOWEST, (RenderPlayerEvent.Pre e) -> {
            if (e.getEntity() instanceof AbstractClientPlayer p && BodyPose.push(p, e.getPoseStack(), e.getPartialTick())) PUSHED.add(p.getUUID());
        });
        bus.addListener(EventPriority.HIGHEST, (RenderPlayerEvent.Post e) -> { if (PUSHED.remove(e.getEntity().getUUID())) e.getPoseStack().popPose(); });
        bus.addListener((RenderLevelStageEvent e) -> { if (e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES && !LIMP.isEmpty()) heldItems(e); });
    }

    static Limp get(UUID id) { return LIMP.get(id); }
    static Limp local() { LocalPlayer me = Minecraft.getInstance().player; return me == null || LIMP.isEmpty() ? null : LIMP.get(me.getUUID()); }

    /** Drawn by our own transform: limp without an articulated body, or getting up. */
    public static boolean posed(LivingEntity e) {
        return (!LIMP.isEmpty() || !BodyPose.RISING.isEmpty()) && e instanceof AbstractClientPlayer && (LIMP.containsKey(e.getUUID()) || BodyPose.RISING.containsKey(e.getUUID()));
    }

    private static void freeze(net.minecraft.client.player.Input i) {
        i.up = i.down = i.left = i.right = i.jumping = i.shiftKeyDown = false;
        i.forwardImpulse = i.leftImpulse = 0;
    }

    // ------------------------------------------------------------------ payloads

    public static void onStart(BodyNet.Start s) {
        Limp l = LIMP.get(s.player());
        if (l != null && l.serial > s.serial()) return;
        if (l == null || l.serial != s.serial()) {
            if (l != null) drop(l);
            l = new Limp(s);
            LIMP.put(l.id, l);
            BodyGate.CLIENT.add(l.id);
            BodyPose.RISING.remove(l.id);
            ClientState.bodies.put(l.id, l.serial);
            if (player(l) instanceof AbstractClientPlayer p) p.setForcedPose(Pose.SWIMMING);
        } else l.launch(s);
        if (l.physics && l.cause == RagdollCause.TASER) Ragdolls.spasm(l.entity, l.lock);
    }

    public static void onFrame(BodyNet.Frame f) { Limp l = LIMP.get(f.player()); if (l != null) l.accept(f); }

    public static void onAck(BodyNet.Ack a) { Limp l = local(); if (l != null && l.serial == a.serial()) l.acked = a.reason(); }

    public static void onEnd(BodyNet.End e) {
        Limp l = LIMP.get(e.player());
        if (l == null || l.serial != e.serial()) return;
        AbstractClientPlayer p = player(l);
        Vec3[] torso = l.physics && e.recovered() ? Ragdolls.torsoAxes(l.entity) : null;
        LIMP.remove(l.id);
        drop(l);
        if (p == null) return;
        p.setForcedPose(null);
        Vec3 f = e.feet();
        p.setDeltaMovement(Vec3.ZERO);
        p.lerpTo(f.x, f.y, f.z, p.getYRot(), p.getXRot(), 1);
        p.setPos(f.x, f.y, f.z);
        p.xo = p.xOld = f.x; p.yo = p.yOld = f.y; p.zo = p.zOld = f.z;
        if (!e.recovered()) return;
        p.setPose(Pose.values()[Math.floorMod(e.pose(), Pose.values().length)]);
        BodyPose.Rise r = new BodyPose.Rise();
        r.headYaw = e.yaw(); // fell forwards, head along the last travel direction
        if (torso != null && torso[0].horizontalDistanceSqr() > 0.05) {
            r.headYaw = (float) Math.toDegrees(Math.atan2(-torso[0].x, torso[0].z));
            r.faceUp = torso[1].y > 0;
        }
        BodyPose.RISING.put(p.getUUID(), r);
        p.yBodyRot = p.yBodyRotO = r.faceUp ? r.headYaw + 180 : r.headYaw;
    }

    private static void drop(Limp l) {
        BodyGate.CLIENT.remove(l.id);
        ClientState.bodies.remove(l.id, l.serial);
        if (Ragdolls.usable() || l.physics) Ragdolls.remove(l.entity);
        if (l.hidden) UNHIDE.put(l.entity, 1);
    }

    private static void clear() {
        for (Limp l : LIMP.values()) { Ragdolls.remove(l.entity); if (l.hidden) Ragdolls.hide(l.entity, false); }
        UNHIDE.keySet().forEach(id -> Ragdolls.hide(id, false));
        LIMP.clear(); UNHIDE.clear(); PUSHED.clear(); BodyPose.RISING.clear(); BodyGate.CLIENT.clear(); BodyCamera.reset();
    }

    private static AbstractClientPlayer player(Limp l) {
        var level = Minecraft.getInstance().level;
        return level != null && level.getPlayerByUUID(l.id) instanceof AbstractClientPlayer p ? p : null;
    }

    // ------------------------------------------------------------------ tick

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { if (!LIMP.isEmpty()) clear(); return; }
        if (mc.isPaused()) return;
        if (!UNHIDE.isEmpty()) UNHIDE.entrySet().removeIf(e -> {
            if (e.getValue() > 0) { e.setValue(e.getValue() - 1); return false; }
            boolean again = LIMP.values().stream().anyMatch(l -> l.entity == e.getKey() && l.hidden);
            if (!again) Ragdolls.hide(e.getKey(), false);
            return true;
        });
        BodyPose.RISING.values().removeIf(r -> ++r.age > BodyPose.RISE);
        for (Limp l : LIMP.values()) tick(mc, l);
    }

    private static void tick(Minecraft mc, Limp l) {
        Vec3 before = l.vel;
        l.tick();
        AbstractClientPlayer p = player(l);
        if (p == null) { l.physics = false; return; }
        if (l.entity != p.getId()) { Ragdolls.remove(l.entity); l.entity = p.getId(); l.physics = false; }
        p.setForcedPose(Pose.SWIMMING);
        if (p == mc.player) {
            p.setPos(l.pos.x, l.pos.y - 0.3, l.pos.z);
            p.setDeltaMovement(Vec3.ZERO);
            double jolt = before.distanceTo(l.vel);
            if (jolt > 0.3) CameraFx.shake((float) Math.min(1, jolt * 0.8));
        }
        boolean body = Ragdolls.exists(l.entity);
        if (Ragdolls.usable()) {
            if (!body && !l.physics) { if (l.age - l.asked > 10 && Ragdolls.spawn(p, l)) l.asked = l.age; } // it is built on the physics thread, a tick or two later
            else if (body && !l.physics) { l.physics = true; if (l.cause == RagdollCause.TASER) Ragdolls.spasm(l.entity, l.lock); }
            else if (!body) { l.physics = false; l.asked = -100; } // removed by somebody else: make a new one
            boolean seen = articulated(p);
            Ragdolls.steer(l, seen && !(p == mc.player && BodyCamera.inside()));
            body &= seen;
        }
        if (body != l.hidden) { Ragdolls.hide(l.entity, body); l.hidden = body; }
    }

    // ------------------------------------------------------------------ drawing

    /** The articulated body has empty hands, but both items are kept, so the selected one is drawn in the limp hand. */
    private static void heldItems(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        Vec3 eye = e.getCamera().getPosition();
        for (Limp l : LIMP.values()) {
            AbstractClientPlayer p = l.hidden ? player(l) : null;
            if (p == null || p == mc.player && BodyCamera.inside()) continue;
            ItemStack stack = p.getMainHandItem();
            boolean left = p.getMainArm() == HumanoidArm.LEFT;
            Ragdolls.Hand h = stack.isEmpty() ? null : Ragdolls.hand(l.entity, left);
            if (h == null) continue;
            PoseStack s = e.getPoseStack();
            s.pushPose();
            s.translate(h.centre().x - eye.x, h.centre().y - eye.y, h.centre().z - eye.z);
            s.mulPose(h.rotation());
            s.scale(-1, -1, 1);
            s.translate(0, -0.25, 0); // from the middle of the arm to its shoulder pivot
            s.mulPose(Axis.XP.rotationDegrees(-90));
            s.mulPose(Axis.YP.rotationDegrees(180));
            s.translate((left ? -1 : 1) / 16f, 0.125f, -0.625f);
            mc.getItemRenderer().renderStatic(p, stack, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, left, s, buffers,
                    p.level(), LevelRenderer.getLightColor(p.level(), BlockPos.containing(h.centre())), OverlayTexture.NO_OVERLAY, p.getId());
            s.popPose();
        }
        buffers.endBatch();
    }

    private static void hud(GuiGraphics g) {
        Limp l = local();
        Minecraft mc = Minecraft.getInstance();
        if (l == null || mc.options.hideGui || mc.screen != null) return;
        int x = g.guiWidth() / 2, y = g.guiHeight() - 48;
        if (l.lock > 0) {
            Ui.centered(g, Component.translatable("hud.dontmove.body.stunned").getString(), x, y, Ui.AMBER);
            Ui.bar(g, x - 30, y + 12, 60, 3, l.lock / 60f, Ui.AMBER);
        } else if (l.queued) {
            boolean blocked = l.acked == BodyNet.ACK_BLOCKED;
            Ui.centered(g, Component.translatable(blocked ? "hud.dontmove.body.blocked" : "hud.dontmove.body.queued").getString(), x, y, Ui.DIM);
        } else if (l.grounded && l.age > 12) {
            Ui.prompt(g, Inputs.keyName.apply(InputContext.Action.JUMP), Component.translatable("hud.dontmove.body.get_up"), x, y);
        }
    }
}
