package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AnimDirector;
import com.stalker.client.ClapperAnimatable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;

@Mixin(value = ClapperAnimatable.class, remap = false)
public abstract class ClapperAnimatableMixin {
    @Inject(method = "move", at = @At("HEAD"), cancellable = true)
    private void dontmove$move(AnimationState<ClapperAnimatable> s, CallbackInfoReturnable<PlayState> cir) { dontmove$use(AnimDirector.move(s), cir); }
    @Inject(method = "idleVariant", at = @At("HEAD"), cancellable = true)
    private void dontmove$fidget(AnimationState<ClapperAnimatable> s, CallbackInfoReturnable<PlayState> cir) { dontmove$use(AnimDirector.fidget(s), cir); }
    @Inject(method = "action", at = @At("HEAD"), cancellable = true)
    private void dontmove$action(AnimationState<ClapperAnimatable> s, CallbackInfoReturnable<PlayState> cir) { dontmove$use(AnimDirector.action(s), cir); }
    @Inject(method = "react", at = @At("HEAD"), cancellable = true)
    private void dontmove$react(AnimationState<ClapperAnimatable> s, CallbackInfoReturnable<PlayState> cir) { dontmove$use(AnimDirector.react(s), cir); }

    private static void dontmove$use(PlayState p, CallbackInfoReturnable<PlayState> cir) { if (p != null) cir.setReturnValue(p); }
}
