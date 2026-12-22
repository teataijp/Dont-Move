package com.dontmove.item.client;

import com.dontmove.item.PropDef;
import com.dontmove.item.PropEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import org.joml.Quaternionf;

/** A loose object at world size in its true orientation. */
public final class PropRenderer extends EntityRenderer<PropEntity> {
    private final ItemRenderer items;
    private final Quaternionf q = new Quaternionf();

    public PropRenderer(EntityRendererProvider.Context c) { super(c); items = c.getItemRenderer(); shadowStrength = .7f; }

    @Override public void render(PropEntity e, float yaw, float pt, PoseStack ps, MultiBufferSource buf, int light) {
        PropDef d = e.def();
        if (d == null) return;
        ps.pushPose();
        ps.mulPose(q.set(e.rotO).slerp(e.rotN, pt));
        ps.translate(.5f - d.center[0] / 16, .5f - d.center[1] / 16, .5f - d.center[2] / 16);
        PartRenderer.holder = HandAnim.IDLE; PartRenderer.local = false;
        var model = items.getModel(e.stack(), e.level(), null, e.getId());
        items.render(e.stack(), ItemDisplayContext.NONE, false, ps, buf, light, OverlayTexture.NO_OVERLAY, model);
        ps.popPose();
        super.render(e, yaw, pt, ps, buf, light);
    }

    @Override protected float getShadowRadius(PropEntity e) { return (float) Math.min(.6, Math.max(e.getBoundingBox().getXsize(), e.getBoundingBox().getZsize()) * .5); }
    @Override protected boolean shouldShowName(PropEntity e) { return false; }
    @Override public ResourceLocation getTextureLocation(PropEntity e) { return TextureAtlas.LOCATION_BLOCKS; }
}
