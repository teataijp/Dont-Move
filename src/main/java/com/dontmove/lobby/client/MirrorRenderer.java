package com.dontmove.lobby.client;

import com.dontmove.client.ClientState;
import com.dontmove.lobby.Shuttle;
import com.dontmove.api.Services;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Behind the mirror glass is a real recess that copies the nook in front of it. People standing in the nook are drawn a
 * second time, flipped through the glass plane, so the recess reads as their reflection at the cost of a few player models.
 */
final class MirrorRenderer {
    private MirrorRenderer() {}

    static void render(RenderLevelStageEvent e) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        Vec3 cam = e.getCamera().getPosition();
        double plane = Shuttle.MIRROR_X;
        if (level == null || cam.x < plane || cam.distanceToSqr(plane, 91.5, -113.5) > 24 * 24 || !Services.station.isStation(level)) return;
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false);
        EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        boolean any = false;
        for (AbstractClientPlayer p : level.players()) {
            if (!Shuttle.MIRROR_ZONE.contains(p.position()) || p.isInvisible() || p.isSpectator() || ClientState.ghosts.contains(p.getUUID()) || ClientState.bodies.containsKey(p.getUUID())) continue;
            double x = Mth.lerp(pt, p.xo, p.getX()), y = Mth.lerp(pt, p.yo, p.getY()), z = Mth.lerp(pt, p.zo, p.getZ());
            PoseStack pose = new PoseStack();
            pose.translate(2 * plane - cam.x, -cam.y, -cam.z);
            pose.scale(-1, 1, 1);
            if (!any) d.setRenderShadow(false);
            any = true;
            d.render(p, x, y, z, Mth.rotLerp(pt, p.yRotO, p.getYRot()), pt, pose, buf, LevelRenderer.getLightColor(level, BlockPos.containing(x, y + 1, z)));
        }
        if (any) { buf.endBatch(); d.setRenderShadow(true); }
    }
}
