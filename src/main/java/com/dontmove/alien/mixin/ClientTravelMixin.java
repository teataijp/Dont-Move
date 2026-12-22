package com.dontmove.alien.mixin;

import com.dontmove.alien.client.AlienInput;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class ClientTravelMixin {
    @Inject(method = "travel", at = @At("HEAD"), cancellable = true)
    private void dontmove$surface(Vec3 input, CallbackInfo ci) {
        Player self = (Player) (Object) this;
        if (self.level().isClientSide && AlienInput.travel(self)) ci.cancel();
    }
}
