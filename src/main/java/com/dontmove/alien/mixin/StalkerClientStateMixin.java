package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AlienViews;
import com.stalker.network.ClientState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.UUID;

/** Stalker's camera, model and physics ask here who is a Clapper. On the station the public form answers. */
@Mixin(value = ClientState.class, remap = false)
public abstract class StalkerClientStateMixin {
    @Inject(method = "isStalker", at = @At("HEAD"), cancellable = true)
    private static void dontmove$form(UUID player, CallbackInfoReturnable<Boolean> cir) { if (AlienViews.rules(player)) cir.setReturnValue(AlienViews.clapper(player)); }

    @Inject(method = "morphProgress", at = @At("HEAD"), cancellable = true)
    private static void dontmove$progress(UUID player, CallbackInfoReturnable<Float> cir) { if (AlienViews.rules(player)) cir.setReturnValue(AlienViews.progress(player)); }
}
