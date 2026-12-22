package com.dontmove.player.mixin;

import com.dontmove.player.client.Controls;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow private void openChatScreen(String text) {}

    /** Inventory, hotbar, drop, swap, pick, attack and use all start here. */
    @Inject(method = "handleKeybinds", at = @At("HEAD"), cancellable = true)
    private void dontmove$ownKeys(CallbackInfo ci) { if (Controls.replaceVanillaKeys((Minecraft) (Object) this, this::openChatScreen)) ci.cancel(); }
}
