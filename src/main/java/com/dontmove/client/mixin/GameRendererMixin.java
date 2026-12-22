package com.dontmove.client.mixin;

import com.dontmove.client.render.CameraEvents;
import com.dontmove.client.render.PostFx;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    /** World and hand are complete, the HUD has not started. */
    @Inject(method = "renderLevel", at = @At("RETURN"), require = 0)
    private void dontmove$post(DeltaTracker delta, CallbackInfo ci) { PostFx.afterWorld(); }

    /** Local 6 is the interpolated bob amplitude. */
    @ModifyVariable(method = "bobView", at = @At("STORE"), index = 6, require = 0)
    private float dontmove$restrainBob(float bob) { return bob * CameraEvents.bob(); }
}
