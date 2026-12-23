package com.dontmove.station.client;

import com.dontmove.station.CraneLoad;
import com.dontmove.station.MachineClock;
import com.dontmove.station.deck.Crane;
import com.dontmove.station.deck.Meshes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

final class CraneRenderer extends EntityRenderer<CraneLoad> {
    CraneRenderer(EntityRendererProvider.Context c) { super(c); shadowRadius = 0; }
    @Override public void render(CraneLoad e, float yaw, float partial, PoseStack ps, MultiBufferSource buf, int light) {
        if (e.line() >= 0) { long c = MachineClock.now(e.level()); Meshes.tram(c + partial, com.dontmove.station.deck.Tram.moving(e.line(), c), com.dontmove.station.deck.Tram.closed(), new MeshSink(ps.last(), buf, light)); return; }
        Meshes.crane(MachineClock.now(e.level()) + partial, Crane.alongX(), new MeshSink(ps.last(), buf, light));
    }
    @Override public ResourceLocation getTextureLocation(CraneLoad e) { return TextureAtlas.LOCATION_BLOCKS; }
}
