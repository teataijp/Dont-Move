package com.dontmove.lobby.client;

import com.dontmove.DontMove;
import com.dontmove.lobby.LobbyBall;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.joml.Quaternionf;

final class BallRenderer extends EntityRenderer<LobbyBall> {
    BallRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = .22f; }
    @Override public ResourceLocation getTextureLocation(LobbyBall b) { return DontMove.id("textures/block/lobby/" + b.kind.id() + ".png"); }
    @Override public void render(LobbyBall b, float yaw, float pt, PoseStack pose, MultiBufferSource buf, int light) {
        pose.pushPose();
        pose.translate(0, b.radius, 0);
        pose.mulPose(b.spinO.slerp(b.spin, pt, new Quaternionf()));
        pose.scale(b.radius * 2, b.radius * 2, b.radius * 2);
        pose.translate(-.5f, -.5f, -.5f);
        MachineRenderer.model(pose, buf, b.kind.id(), light);
        pose.popPose();
        super.render(b, yaw, pt, pose, buf, light);
    }
}
