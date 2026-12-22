package com.dontmove.round.mixin;

import com.dontmove.round.WorldRules;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.PlayerAdvancements;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerAdvancements.class)
public abstract class PlayerAdvancementsMixin {
    @Inject(method = "award", at = @At("HEAD"), cancellable = true)
    private void dontmove$none(AdvancementHolder advancement, String criterion, CallbackInfoReturnable<Boolean> cir) { if (WorldRules.active()) cir.setReturnValue(false); }
}
