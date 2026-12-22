package com.dontmove.alien.mixin;

import com.dontmove.alien.AlienServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingPushMixin {
    @Inject(method = "isPushable", at = @At("HEAD"), cancellable = true)
    private void dontmove$heldBodies(CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer p && AlienServer.INSTANCE.unpushable(p.getUUID())) cir.setReturnValue(false);
    }
}
