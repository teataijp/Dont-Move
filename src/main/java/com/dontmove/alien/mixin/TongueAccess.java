package com.dontmove.alien.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "com.stalker.client.TongueRenderer", remap = false)
public interface TongueAccess {
    @Invoker("render") static void render(Entity e, float partial, PoseStack pose, MultiBufferSource buffers, int light) { throw new AssertionError(); }
}
