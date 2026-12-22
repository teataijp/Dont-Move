package com.dontmove.round.client;

import com.dontmove.round.CorpseEntity;
import com.dontmove.round.CorpsePose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** The dead player's own skin with every outer layer, in one fixed arrangement resting on the floor. */
final class CorpseRenderer extends EntityRenderer<CorpseEntity> {
    private final PlayerModel<AbstractClientPlayer> wide, slim;

    CorpseRenderer(EntityRendererProvider.Context c) {
        super(c);
        wide = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false);
        slim = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        shadowRadius = 0;
    }

    private static PlayerSkin skin(CorpseEntity e) { return Minecraft.getInstance().getSkinManager().getInsecureSkin(e.owner()); }

    @Override public void render(CorpseEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        PlayerSkin skin = skin(e);
        boolean thin = skin.model() == PlayerSkin.Model.SLIM;
        PlayerModel<AbstractClientPlayer> m = thin ? slim : wide;
        CorpsePose p = e.corpsePose();
        m.young = false; m.crouching = false; m.riding = false;
        m.setAllVisible(true);
        ModelPart[] parts = {m.head, m.rightArm, m.leftArm, m.rightLeg, m.leftLeg};
        for (int i = 0; i < parts.length; i++) { parts[i].resetPose(); parts[i].setRotation(p.limbs[i][0], p.limbs[i][1], p.limbs[i][2]); }
        m.body.resetPose();
        m.hat.copyFrom(m.head); m.jacket.copyFrom(m.body);
        m.rightSleeve.copyFrom(m.rightArm); m.leftSleeve.copyFrom(m.leftArm);
        m.rightPants.copyFrom(m.rightLeg); m.leftPants.copyFrom(m.leftLeg);
        pose.pushPose();
        // The outer skin layer stands about 1/64 block proud of the body.
        pose.translate(0, p.lift(thin) + 0.016f, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-e.getYRot()));
        pose.mulPose(p.base());
        m.renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(skin.texture())), light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
    }

    @Override protected boolean shouldShowName(CorpseEntity e) { return false; }
    @Override public ResourceLocation getTextureLocation(CorpseEntity e) { return skin(e).texture(); }
}
