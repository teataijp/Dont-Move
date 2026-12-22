package com.dontmove.client.mixin;

import com.dontmove.client.render.Compat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Simple Voice Chat draws speaker icons over heads even when the name itself is suppressed. */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.RenderEvents", remap = false)
abstract class VoiceIconMixin {
    @Inject(method = "onRenderName", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void dontmove$noSpeakerLabel(CallbackInfo ci) { if (Compat.onStation()) ci.cancel(); }
}
