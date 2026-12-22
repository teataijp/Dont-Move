package com.dontmove.round.client;

import com.dontmove.client.ClientState;
import com.dontmove.core.Role;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.UUID;

/** A small glowing red cube above each living fellow alien. The list is empty on every other client. */
final class AlienMarkers {
    private AlienMarkers() {}

    static void render(RenderLevelStageEvent e) {
        if (ClientState.role != Role.ALIEN || !ClientState.living() || ClientState.fellowAliens.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 cam = e.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        PoseStack pose = new PoseStack();
        for (UUID id : ClientState.fellowAliens) {
            Player p = mc.level.getPlayerByUUID(id);
            if (p == null || p == mc.player || ClientState.ghosts.contains(id)) continue;
            Vec3 at = p.getPosition(pt);
            float time = p.tickCount + pt;
            pose.pushPose();
            pose.translate(at.x - cam.x, at.y - cam.y + p.getBbHeight() + 0.42 + Mth.sin(time * 0.08f) * 0.04, at.z - cam.z);
            pose.mulPose(Axis.YP.rotationDegrees(time * 2.4f));
            pose.mulPose(Axis.XP.rotationDegrees(35.26f));
            pose.mulPose(Axis.ZP.rotationDegrees(45));
            Matrix4f m = pose.last().pose();
            cube(buffers.getBuffer(RenderType.debugQuads()), m, 0.055f, 255, 52, 66, 255);
            float pulse = 0.5f + 0.5f * Mth.sin(time * 0.15f);
            cube(buffers.getBuffer(RenderType.lightning()), m, 0.085f, 255, 20, 40, 110);
            cube(buffers.getBuffer(RenderType.lightning()), m, 0.12f + 0.02f * pulse, 255, 10, 30, 45);
            pose.popPose();
        }
        buffers.endBatch(RenderType.debugQuads());
        buffers.endBatch(RenderType.lightning());
    }

    private static final int[][] FACES = {{0, 1, 3, 2}, {4, 6, 7, 5}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 2, 6, 4}, {1, 5, 7, 3}};

    private static void cube(VertexConsumer v, Matrix4f m, float s, int r, int g, int b, int a) {
        for (int[] f : FACES) for (int c : f)
            v.addVertex(m, (c & 1) == 0 ? -s : s, (c & 2) == 0 ? -s : s, (c & 4) == 0 ? -s : s).setColor(r, g, b, a);
    }
}
