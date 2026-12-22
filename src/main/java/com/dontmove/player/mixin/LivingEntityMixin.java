package com.dontmove.player.mixin;

import com.dontmove.api.Services;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces vanilla's soft crowd nudge with MoveMath.push, and stops cramming checks. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    @Inject(method = "pushEntities", at = @At("HEAD"), cancellable = true)
    private void dontmove$ownPushes(CallbackInfo ci) {
        if ((Object) this instanceof Player p && Services.station.isStation(p.level())) ci.cancel();
    }
}
