package com.dontmove.alien.mixin;

import com.dontmove.api.Services;
import com.stalker.network.StalkerNetwork;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forms on the station are sent by AlienServer only. */
@Mixin(StalkerNetwork.class)
public abstract class StalkerNetworkMixin {
    @Inject(method = "broadcastState(Lnet/minecraft/server/level/ServerPlayer;Z)V", at = @At("HEAD"), cancellable = true)
    private static void dontmove$noBroadcast(ServerPlayer player, boolean morph, CallbackInfo ci) {
        if (Services.station.isStation(player.level())) ci.cancel();
    }

    @Inject(method = "sendAllStatesTo", at = @At("HEAD"), cancellable = true)
    private static void dontmove$noStates(ServerPlayer receiver, CallbackInfo ci) {
        if (Services.station.isStation(receiver.level())) ci.cancel();
    }
}
