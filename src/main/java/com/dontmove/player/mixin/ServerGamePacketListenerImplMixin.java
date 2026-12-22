package com.dontmove.player.mixin;

import com.dontmove.api.Services;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Refuses vanilla inventory and world packets on the station, whatever the client sends. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
    @Shadow public ServerPlayer player;
    @Shadow private boolean clientIsFloating;

    /** Handlers run first on the network thread, which only reschedules them. Decide on the server thread. */
    @Unique private void dontmove$refuse(CallbackInfo ci) {
        if (player.server.isSameThread() && Services.station.isStation(player.level())) ci.cancel();
    }

    /** Conveyors, vents, ceilings and bodies in flight are not cheating. */
    @Inject(method = "tick", at = @At("HEAD"))
    private void dontmove$noFloatingKick(CallbackInfo ci) { if (Services.station.isStation(player.level())) clientIsFloating = false; }

    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
    private void dontmove$noDropSwapOrDig(ServerboundPlayerActionPacket m, CallbackInfo ci) { dontmove$refuse(ci); }
    @Inject(method = "handleUseItemOn", at = @At("HEAD"), cancellable = true)
    private void dontmove$noUseOn(ServerboundUseItemOnPacket m, CallbackInfo ci) { dontmove$refuse(ci); }
    @Inject(method = "handleUseItem", at = @At("HEAD"), cancellable = true)
    private void dontmove$noUse(ServerboundUseItemPacket m, CallbackInfo ci) { dontmove$refuse(ci); }
    @Inject(method = "handleInteract", at = @At("HEAD"), cancellable = true)
    private void dontmove$noAttack(ServerboundInteractPacket m, CallbackInfo ci) { dontmove$refuse(ci); }
    @Inject(method = "handlePickItem", at = @At("HEAD"), cancellable = true)
    private void dontmove$noPick(ServerboundPickItemPacket m, CallbackInfo ci) { dontmove$refuse(ci); }
    @Inject(method = "handleContainerClick", at = @At("HEAD"), cancellable = true)
    private void dontmove$noClicks(ServerboundContainerClickPacket m, CallbackInfo ci) { dontmove$refuse(ci); }
    @Inject(method = "handlePlaceRecipe", at = @At("HEAD"), cancellable = true)
    private void dontmove$noRecipes(ServerboundPlaceRecipePacket m, CallbackInfo ci) { dontmove$refuse(ci); }
    @Inject(method = "handleSetCreativeModeSlot", at = @At("HEAD"), cancellable = true)
    private void dontmove$noCreative(ServerboundSetCreativeModeSlotPacket m, CallbackInfo ci) { dontmove$refuse(ci); }

    @Inject(method = "handleSetCarriedItem", at = @At("HEAD"), cancellable = true)
    private void dontmove$twoSlots(ServerboundSetCarriedItemPacket m, CallbackInfo ci) {
        if (m.getSlot() >= 0 && m.getSlot() <= 1) return;
        dontmove$refuse(ci);
        if (ci.isCancelled()) player.connection.send(new ClientboundSetCarriedItemPacket(player.getInventory().selected));
    }
}
