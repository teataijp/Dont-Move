package com.dontmove.round.mixin;

import com.dontmove.round.Ghosts;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {
    @Inject(method = "playSound", at = @At("HEAD"), cancellable = true)
    private void dontmove$ghostSilence(SoundEvent sound, float volume, float pitch, CallbackInfo ci) {
        if (Ghosts.is((Player) (Object) this)) ci.cancel();
    }
}
