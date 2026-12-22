package com.dontmove.player.mixin;

import com.dontmove.player.client.Keys;
import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Station keys replace the vanilla ones they overlap, so the controls screen should not flag them as clashes. */
@Mixin(KeyMapping.class)
abstract class KeyMappingMixin {
    @Inject(method = "same", at = @At("HEAD"), cancellable = true)
    private void dontmove$separate(KeyMapping other, CallbackInfoReturnable<Boolean> cir) {
        if (Keys.isOurs((KeyMapping) (Object) this) != Keys.isOurs(other)) cir.setReturnValue(false);
    }
}
