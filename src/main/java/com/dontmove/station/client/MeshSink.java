package com.dontmove.station.client;

import com.dontmove.DontMove;
import com.dontmove.station.deck.Meshes;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/** Sends mesh quads to the matching render types: lit cutout, full bright, and additive hologram. */
final class MeshSink implements Meshes.Sink {
    private static final Map<String, RenderType> LIT = new HashMap<>();
    private final PoseStack.Pose pose; private final MultiBufferSource buf; private final int light;
    private VertexConsumer cur; private String curTex; private int curMode = -1;

    MeshSink(PoseStack.Pose pose, MultiBufferSource buf, int light) { this.pose = pose; this.buf = buf; this.light = light; }

    /** Additive, two sided, no depth writes. */
    private static final class Holo extends RenderStateShard {
        private Holo() { super("", () -> {}, () -> {}); }
        static final RenderType TYPE = RenderType.create("dontmove_hologram", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 131072, false, false,
                RenderType.CompositeState.builder().setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).setDepthTestState(LEQUAL_DEPTH_TEST).createCompositeState(false));
    }

    private void use(String tex, int mode) {
        if (cur != null && mode == curMode && tex.equals(curTex)) return;
        cur = buf.getBuffer(mode == Meshes.HOLO ? Holo.TYPE : LIT.computeIfAbsent(tex, t -> RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(DontMove.MODID, "textures/block/station/" + t + ".png"))));
        curTex = tex; curMode = mode;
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
        v(x, y, z, 0, 0, argb, l, nx, ny, nz); v(x + bx, y + by, z + bz, 0, 1, argb, l, nx, ny, nz); v(x + ax + bx, y + ay + by, z + az + bz, 1, 1, argb, l, nx, ny, nz); v(x + ax, y + ay, z + az, 1, 0, argb, l, nx, ny, nz);
    }
    private void v(float x, float y, float z, float u, float w, int c, int l, float nx, float ny, float nz) {
        cur.addVertex(pose, x, y, z).setColor(c).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(l).setNormal(pose, nx, ny, nz);
    }
}
