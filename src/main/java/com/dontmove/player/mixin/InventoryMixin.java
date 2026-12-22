package com.dontmove.player.mixin;

import com.dontmove.api.Services;
import com.dontmove.player.Slots;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla Inventory.add only ever sees the two hand slots on the station, selected slot first, and never merges stacks. */
@Mixin(Inventory.class)
abstract class InventoryMixin {
    @Shadow @Final public Player player;

    @Inject(method = "getFreeSlot", at = @At("HEAD"), cancellable = true)
    private void dontmove$twoSlots(CallbackInfoReturnable<Integer> cir) {
        if (Services.station.isStation(player.level())) cir.setReturnValue(Slots.free((Inventory) (Object) this));
    }

    @Inject(method = "getSlotWithRemainingSpace", at = @At("HEAD"), cancellable = true)
    private void dontmove$noStacking(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (Services.station.isStation(player.level())) cir.setReturnValue(-1);
    }
}
