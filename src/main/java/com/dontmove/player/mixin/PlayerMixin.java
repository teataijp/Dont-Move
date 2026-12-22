package com.dontmove.player.mixin;

import com.dontmove.api.Services;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Footsteps come from Gait and Surface instead. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Inject(method = "playStepSound", at = @At("HEAD"), cancellable = true)
    private void dontmove$ownFootsteps(BlockPos pos, BlockState state, CallbackInfo ci) {
        if (Services.station.isStation(((Player) (Object) this).level())) ci.cancel();
    }
}
