package com.dontmove.player.mixin;

import com.dontmove.player.client.PlayerClient;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    /** The hotbar layer itself must keep firing: Simple Voice Chat draws its microphone icon after it. */
    @Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
    private void dontmove$noHotbar(GuiGraphics g, DeltaTracker d, CallbackInfo ci) { if (PlayerClient.onStation()) ci.cancel(); }
}
