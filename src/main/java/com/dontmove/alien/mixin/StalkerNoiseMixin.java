package com.dontmove.alien.mixin;

import com.dontmove.api.Services;
import com.stalker.NoiseHandler;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Both the vibration listener and the voice plugin end here. The station has its own acoustic model. */
@Mixin(NoiseHandler.class)
public abstract class StalkerNoiseMixin {
    @Inject(method = "makeNoise", at = @At("HEAD"), cancellable = true)
    private static void dontmove$ownAcoustics(ServerPlayer player, CallbackInfo ci) {
        if (Services.station.isStation(player.level())) ci.cancel();
    }
}
