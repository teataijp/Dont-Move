package com.dontmove.round.mixin;

import com.dontmove.round.RoundModule;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Closing the host's world kicks the guests before the stopping event. That must not look like everyone dying. */
@Mixin(IntegratedServer.class)
public abstract class IntegratedServerMixin {
    @Inject(method = "halt", at = @At("HEAD"))
    private void dontmove$closing(boolean wait, CallbackInfo ci) { RoundModule.closing(); }
}
