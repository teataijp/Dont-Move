package com.dontmove.alien.client;

import com.dontmove.api.NoiseService;
import com.dontmove.api.Services;
import com.dontmove.client.ClientState;
import com.dontmove.core.Form;
import com.dontmove.core.NoiseKind;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.util.*;
import java.util.function.Function;

/**
 * What a transformed alien sees. The room is untouched; other living people exist only within three blocks, or in their own
 * skin, through walls, while a server-authorised pulse lasts. Called by the audio module.
 */
public final class AlienVision {
    public static final double CLOSE = 3;
    private static final int COLOR = 0x8FE9F2, MAX_PULSE = 60, RIPPLE = 18;
    /** Entity id to the tick at which the pulse ends. */
    private static final Map<Integer, Integer> PULSES = new HashMap<>();
    private record Ripple(Vec3 at, int start, int ticks, float size) {}
    private static final List<Ripple> RIPPLES = new ArrayList<>();
    private static int clock;
    /** 0..1, how strongly something was just heard. Drives the edge glow of the HUD. */
    static float heard;
    private static boolean nested;

    private AlienVision() {}

    /** A living player was heard. Repeats extend the reveal, never beyond three seconds from now. Zero or less ends it at once (death). */
    public static void pulse(int entityId, int ticks) {
        if (ticks <= 0) { PULSES.remove(entityId); return; }
        PULSES.merge(entityId, clock + Math.min(ticks, MAX_PULSE), Math::max);
        heard = 1;
    }

    /** Something made a noise at a place. Shows the place only. */
    public static void disturbance(Vec3 pos, int ticks) {
        if (RIPPLES.size() > 24) RIPPLES.remove(0);
        RIPPLES.add(new Ripple(pos, clock, Mth.clamp(ticks, 8, 40), 2.2f));
        heard = Math.max(heard, 0.5f);
    }

    static void clear() { PULSES.clear(); RIPPLES.clear(); heard = 0; }

    /** This client currently perceives the world as the creature. */
    public static boolean active() {
        LocalPlayer me = Minecraft.getInstance().player;
        return AlienViews.station && me != null && ClientState.living() && ClientState.form(me.getUUID()).creaturePool();
    }

    /** The dead are never part of a living creature's world, neither as bodies nor as pulses. */
    private static boolean ghost(Entity e) { return e instanceof Player p && p != Minecraft.getInstance().player && ClientState.ghosts.contains(p.getUUID()); }

    private static boolean human(Entity e) {
        LocalPlayer me = Minecraft.getInstance().player;
        return e instanceof Player p && p != me && ClientState.form(p.getUUID()) == Form.HUMAN && !ClientState.ghosts.contains(p.getUUID());
    }

    private static boolean close(Entity e) { return e.distanceToSqr(Minecraft.getInstance().player) <= CLOSE * CLOSE; }
    private static boolean pulsing(Entity e) { return PULSES.getOrDefault(e.getId(), -1) > clock; }

    /** True when nothing of this entity may be drawn: body, gear, shadow, name, particles. Bodies drawn elsewhere must ask too. */
    public static boolean hides(Entity e) { return active() && (ghost(e) || human(e) && !close(e) && !pulsing(e)); }
    /** Shown, with an outline, only because it was heard. */
    public static boolean outlined(Entity e) { return active() && human(e) && !close(e) && pulsing(e); }
    public static int outlineColor() { return COLOR; }

    static void tick(Minecraft mc) {
        clock++;
        heard = Math.max(0, heard - 0.06f);
        PULSES.values().removeIf(t -> t <= clock);
        RIPPLES.removeIf(r -> clock - r.start > r.ticks);
        if (!active()) { if (!PULSES.isEmpty()) PULSES.clear(); return; }
        if (ClientState.listenTicks > 0 && ClientState.listenTicks % 20 == 0) RIPPLES.add(new Ripple(mc.player.position().add(0, 0.05, 0), clock, 18, 9));
        if (Services.noise.getClass().getEnclosingClass() == Services.class) fallback(mc);
    }

    /** Only when no acoustic module is installed at all: visible motion is judged by speed, without any wall model. */
    private static void fallback(Minecraft mc) {
        for (AbstractClientPlayer p : mc.level.players()) {
            if (!human(p) || p.tickCount % 5 != 0) continue;
            double v = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20;
            if (v < 0.6) continue;
            NoiseKind k = p.isCrouching() ? NoiseKind.CROUCH : v > 5.4 ? NoiseKind.SPRINT : NoiseKind.WALK;
            if (p.distanceTo(mc.player) <= k.radius * (ClientState.listenTicks > 0 ? 2 : 1)) pulse(p.getId(), k.ticks);
        }
    }

    // ---------------------------------------------------------------- drawing

    /** Redraws a heard person in their own skin, fully lit and in front of any wall, until the pulse fades. No gear, no name. */
    static void reveal(RenderPlayerEvent.Pre e, AbstractClientPlayer p) {
        if (nested || !outlined(p)) return;
        e.setCanceled(true);
        ResourceLocation texture = p.getSkin().texture();
        RenderType body = RenderType.entityTranslucent(texture), heard = Heard.OF.apply(texture);
        float left = Mth.clamp((PULSES.getOrDefault(p.getId(), clock) - clock - e.getPartialTick()) / 6f, 0, 1);
        MultiBufferSource inner = e.getMultiBufferSource();
        MultiBufferSource only = t -> t == body ? new Faded(inner.getBuffer(heard), left) : VOID;
        nested = true;
        try { e.getRenderer().render(p, p.getYRot(), e.getPartialTick(), e.getPoseStack(), only, LightTexture.FULL_BRIGHT); } finally { nested = false; }
    }

    /** The ordinary translucent entity look, squeezed into the nearest slice of the depth buffer: it beats every wall and still sorts within itself. */
    private static final class Heard extends RenderType {
        private static final LayeringStateShard FRONT = new LayeringStateShard("dontmove_front", () -> GL11.glDepthRange(0, 0.05), () -> GL11.glDepthRange(0, 1));
        static final Function<ResourceLocation, RenderType> OF = Util.memoize(skin -> create("dontmove_heard", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, true, true, CompositeState.builder()
                .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER).setTextureState(new TextureStateShard(skin, false, false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                .setCullState(NO_CULL).setLightmapState(LIGHTMAP).setOverlayState(OVERLAY).setLayeringState(FRONT).createCompositeState(true)));
        private Heard() { super("dontmove_heard", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 0, false, false, () -> {}, () -> {}); }
    }

    private record Faded(VertexConsumer to, float alpha) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { to.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { to.setColor(r, g, b, (int) (a * alpha)); return this; }
        @Override public VertexConsumer setUv(float u, float v) { to.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { to.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { to.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { to.setNormal(x, y, z); return this; }
    }

    private static final VertexConsumer VOID = new VertexConsumer() {
        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    };

    /** Expanding rings at disturbances, faintly visible through walls like everything else the creature hears. */
    static void ripples(RenderLevelStageEvent e) {
        if (RIPPLES.isEmpty() || !active()) return;
        Vec3 cam = e.getCamera().getPosition();
        float partial = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Matrix4f m = e.getPoseStack().last().pose();
        for (Ripple r : RIPPLES) {
            float k = Mth.clamp((clock - r.start + partial) / r.ticks, 0, 1), radius = r.size * (1 - (1 - k) * (1 - k)), width = 0.05f + radius * 0.05f;
            int a = (int) (170 * (1 - k) * (r.size > 5 ? 0.35f : 1));
            float x = (float) (r.at.x - cam.x), y = (float) (r.at.y - cam.y) + 0.06f, z = (float) (r.at.z - cam.z);
            int n = 40;
            for (int i = 0; i < n; i++) {
                float a0 = Mth.TWO_PI * i / n, a1 = Mth.TWO_PI * (i + 1) / n;
                float c0 = Mth.cos(a0), s0 = Mth.sin(a0), c1 = Mth.cos(a1), s1 = Mth.sin(a1);
                b.addVertex(m, x + c0 * (radius - width), y, z + s0 * (radius - width)).setColor(143, 233, 242, 0);
                b.addVertex(m, x + c0 * radius, y, z + s0 * radius).setColor(143, 233, 242, a);
                b.addVertex(m, x + c1 * radius, y, z + s1 * radius).setColor(143, 233, 242, a);
                b.addVertex(m, x + c1 * (radius - width), y, z + s1 * (radius - width)).setColor(143, 233, 242, 0);
            }
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}
