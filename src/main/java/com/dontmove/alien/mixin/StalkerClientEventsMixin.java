package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AlienViews;
import com.stalker.client.ClientEvents;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientEvents.class, remap = false)
public abstract class StalkerClientEventsMixin {
    @Inject(method = "onRenderPlayer", at = @At("HEAD"), cancellable = true)
    private static void dontmove$ownDrawing(RenderPlayerEvent.Pre event, CallbackInfo ci) { if (AlienViews.rules(event.getEntity().getUUID())) ci.cancel(); }

    @Inject(method = "onMovementInput", at = @At("HEAD"), cancellable = true)
    private static void dontmove$ownLock(MovementInputUpdateEvent event, CallbackInfo ci) { if (AlienViews.onStation()) ci.cancel(); }
}
