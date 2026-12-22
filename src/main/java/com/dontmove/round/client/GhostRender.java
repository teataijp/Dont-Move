package com.dontmove.round.client;

import com.dontmove.DontMove;
import com.dontmove.client.ClientState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;

/** Draws ghosts for other ghosts: their own skin, translucent, self-lit and tinted blue, inside a faint halo. */
final class GhostRender {
    private static final ResourceLocation WHITE = DontMove.id("textures/misc/white.png");
    private static boolean nested;
    private GhostRender() {}

    static void player(RenderPlayerEvent.Pre e) {
        if (nested || !(e.getEntity() instanceof AbstractClientPlayer p) || !ClientState.ghosts.contains(p.getUUID())) return;
        e.setCanceled(true);
        RenderType body = RenderType.entityTranslucentEmissive(p.getSkin().texture());
        float pulse = 0.5f + 0.5f * Mth.sin((p.tickCount + e.getPartialTick()) * 0.09f);
        PoseStack pose = e.getPoseStack();
        MultiBufferSource source = e.getMultiBufferSource();
        nested = true;
        try {
            draw(e, p, pose, new Tint(source, body, 0.55f, 0.8f, 1f, 0.38f));
            // Light added on top, so a ghost shines in front of bright floors as well as dark ones.
            draw(e, p, pose, new Tint(source, RenderType.eyes(p.getSkin().texture()), 0.22f, 0.45f, 0.75f, 1));
            pose.pushPose();
            pose.translate(0, -0.03, 0);
            pose.scale(1.09f, 1.04f, 1.09f);
            float k = 0.8f + 0.4f * pulse;
            draw(e, p, pose, new Tint(source, RenderType.eyes(WHITE), 0.05f * k, 0.17f * k, 0.34f * k, 1));
            pose.popPose();
        } finally { nested = false; }
    }

    private static void draw(RenderPlayerEvent.Pre e, AbstractClientPlayer p, PoseStack pose, MultiBufferSource source) {
        pose.pushPose();
        // PlayerRenderer.render posts this event again; nested lets it through unchanged.
        e.getRenderer().render(p, p.getViewYRot(e.getPartialTick()), e.getPartialTick(), pose, source, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** Keeps only surfaces drawn with this player's skin and recolours them. Capes and leftovers from other layers are dropped. */
    private record Tint(MultiBufferSource source, RenderType body, float r, float g, float b, float a) implements MultiBufferSource {
        @Override public VertexConsumer getBuffer(RenderType type) {
            return type.toString().contains("entity_translucent") ? new Tinted(source.getBuffer(body), r, g, b, a) : Nothing.INSTANCE;
        }
    }

    private record Tinted(VertexConsumer to, float r, float g, float b, float a) implements VertexConsumer {
        @Override public VertexConsumer addVertex(float x, float y, float z) { to.addVertex(x, y, z); return this; }
        @Override public VertexConsumer setColor(int cr, int cg, int cb, int ca) { to.setColor((int) (cr * r), (int) (cg * g), (int) (cb * b), (int) (ca * a)); return this; }
        @Override public VertexConsumer setUv(float u, float v) { to.setUv(u, v); return this; }
        @Override public VertexConsumer setUv1(int u, int v) { to.setUv1(u, v); return this; }
        @Override public VertexConsumer setUv2(int u, int v) { to.setUv2(u, v); return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { to.setNormal(x, y, z); return this; }
    }

    private enum Nothing implements VertexConsumer {
        INSTANCE;
        @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
        @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
        @Override public VertexConsumer setUv(float u, float v) { return this; }
        @Override public VertexConsumer setUv1(int u, int v) { return this; }
        @Override public VertexConsumer setUv2(int u, int v) { return this; }
        @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
    }
}
