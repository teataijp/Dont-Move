package com.dontmove.station.client;

import com.dontmove.DontMove;
import com.dontmove.station.deck.Meshes;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Sends mesh quads to the matching render types: lit cutout, full bright, and additive hologram. */
final class MeshSink implements Meshes.Sink {
    /** One batch for all machinery and lettering: the textures are in the block atlas already, so only the sprite changes. */
    private static final RenderType LIT = RenderType.entityCutoutNoCull(TextureAtlas.LOCATION_BLOCKS);
    private static final Map<String, ResourceLocation> IDS = new HashMap<>();
    private final PoseStack.Pose pose; private final MultiBufferSource buf; private final int light;
    private VertexConsumer cur; private TextureAtlasSprite sprite; private String curTex; private boolean holo;

    MeshSink(PoseStack.Pose pose, MultiBufferSource buf, int light) { this.pose = pose; this.buf = buf; this.light = light; }

    /** Additive, two sided, no depth writes. */
    private static final class Holo extends RenderStateShard {
        private Holo() { super("", () -> {}, () -> {}); }
        static final RenderType TYPE = RenderType.create("dontmove_hologram", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 131072, false, false,
                RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false));
    }

    private void use(String tex, int mode) {
        boolean h = mode == Meshes.HOLO;
        if (cur == null || h != holo) { cur = buf.getBuffer(h ? Holo.TYPE : LIT); holo = h; }
        if (!h && !tex.equals(curTex)) { sprite = Minecraft.getInstance().getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS).getSprite(IDS.computeIfAbsent(tex, t -> DontMove.id("block/station/" + t))); curTex = tex; }
    }

    @Override public void quad(double px, double py, double pz, double ux, double uy, double uz, double vx, double vy, double vz, int argb, String tex, int mode) {
        use(tex == null ? "white" : tex, mode);
        float x = (float) px, y = (float) py, z = (float) pz, ax = (float) ux, ay = (float) uy, az = (float) uz, bx = (float) vx, by = (float) vy, bz = (float) vz;
        if (mode == Meshes.HOLO) {
            cur.addVertex(pose, x, y, z).setColor(argb); cur.addVertex(pose, x + bx, y + by, z + bz).setColor(argb);
            cur.addVertex(pose, x + ax + bx, y + ay + by, z + az + bz).setColor(argb); cur.addVertex(pose, x + ax, y + ay, z + az).setColor(argb); return;
        }
        float nx = 0, ny = 1, nz = 0; int l = LightTexture.FULL_BRIGHT;
        if (mode == Meshes.LIT) {
            nx = by * az - bz * ay; ny = bz * ax - bx * az; nz = bx * ay - by * ax; float m = (float) Math.sqrt(nx * nx + ny * ny + nz * nz); if (m > 1e-6f) { nx /= m; ny /= m; nz /= m; } else ny = 1; l = light;
        }
        float u0 = sprite.getU0(), u1 = sprite.getU1(), v0 = sprite.getV0(), v1 = sprite.getV1();
        v(x, y, z, u0, v0, argb, l, nx, ny, nz); v(x + bx, y + by, z + bz, u0, v1, argb, l, nx, ny, nz); v(x + ax + bx, y + ay + by, z + az + bz, u1, v1, argb, l, nx, ny, nz); v(x + ax, y + ay, z + az, u1, v0, argb, l, nx, ny, nz);
    }
    private void v(float x, float y, float z, float u, float w, int c, int l, float nx, float ny, float nz) {
        cur.addVertex(pose, x, y, z).setColor(c).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(pose, nx, ny, nz);
    }
}
