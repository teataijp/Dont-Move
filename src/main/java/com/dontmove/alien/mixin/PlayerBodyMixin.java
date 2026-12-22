package com.dontmove.alien.mixin;

import com.dontmove.alien.AlienBody;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerBodyMixin {
    @Inject(method = "getDefaultDimensions", at = @At("HEAD"), cancellable = true)
    private void dontmove$creatureSize(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        EntityDimensions d = AlienBody.dimensions((Player) (Object) this, pose);
        if (d != null) cir.setReturnValue(d);
    }
}
