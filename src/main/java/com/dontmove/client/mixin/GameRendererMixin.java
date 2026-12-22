package com.dontmove.client.mixin;

import com.dontmove.client.render.CameraEvents;
import com.dontmove.client.render.PostFx;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    /** World and hand are complete, the HUD has not started. */
    @Inject(method = "renderLevel", at = @At("RETURN"), require = 0)
    private void dontmove$post(DeltaTracker delta, CallbackInfo ci) { PostFx.afterWorld(); }

    @Unique private boolean dontmove$hand;
    @Inject(method = "renderItemInHand", at = @At("HEAD"), require = 0)
    private void dontmove$handStart(Camera camera, float partial, Matrix4f projection, CallbackInfo ci) { dontmove$hand = true; }
    @Inject(method = "renderItemInHand", at = @At("RETURN"), require = 0)
    private void dontmove$handEnd(Camera camera, float partial, Matrix4f projection, CallbackInfo ci) { dontmove$hand = false; }

    /**
     * The walk cycle moves only the hand here. Bobbing the world would rock the station outside the shuttle's windows
     * against the planet behind it, which is infinitely far away and has to stand still.
     */
    @Inject(method = "bobView", at = @At("HEAD"), cancellable = true, require = 0)
    private void dontmove$steadyWorld(PoseStack pose, float partial, CallbackInfo ci) { if (!dontmove$hand && CameraEvents.steadyWorld()) ci.cancel(); }

    /** Local 6 is the interpolated bob amplitude. */
    @ModifyVariable(method = "bobView", at = @At("STORE"), index = 6, require = 0)
    private float dontmove$restrainBob(float bob) { return bob * CameraEvents.bob(); }
}
