package com.dontmove.alien.mixin;

import com.dontmove.api.Services;
import com.stalker.StalkerMod;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stalker's saved flag means nothing on the station: it survives death and relogging, and drives its long death animation. */
@Mixin(StalkerMod.class)
public abstract class StalkerModMixin {
    @Inject(method = "isStalker", at = @At("HEAD"), cancellable = true)
    private static void dontmove$formsRule(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (Services.station.isStation(player.level())) cir.setReturnValue(false);
    }
}
