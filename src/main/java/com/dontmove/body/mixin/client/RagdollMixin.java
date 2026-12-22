package com.dontmove.body.mixin.client;

import com.dontmove.body.client.Ragdolls;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.raiiiden.ragdollified.client.ClientRagdoll", remap = false)
abstract class RagdollMixin {
    @Shadow(remap = false) public abstract int getOriginalEntityId();

    /** Living bodies follow the server's idea of rest, not the local one: a frozen body could not be carried on. */
    @Inject(method = "updateSettledState", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void dontmove$stayAwake(CallbackInfo ci) { if (Ragdolls.driven(getOriginalEntityId())) ci.cancel(); }

    /** No snapshot, no drawing: a limp human outside a creature's perception must not give itself away. */
    @Inject(method = "getSnapshot", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void dontmove$unseen(CallbackInfoReturnable<Object> cir) { if (Ragdolls.unseen(getOriginalEntityId())) cir.setReturnValue(null); }
}
