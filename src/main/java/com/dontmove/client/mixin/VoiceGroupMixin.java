package com.dontmove.client.mixin;

import com.dontmove.client.render.Compat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The voice chat HUD lists the heads of talking group members; on the station nobody's identity is overlaid. */
@Pseudo
@Mixin(targets = "de.maxhenkel.voicechat.voice.client.GroupChatManager", remap = false)
abstract class VoiceGroupMixin {
    @Inject(method = "renderIcons", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void dontmove$noSpeakerHeads(CallbackInfo ci) { if (Compat.onStation()) ci.cancel(); }
}
