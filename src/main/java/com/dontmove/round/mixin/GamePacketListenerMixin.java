package com.dontmove.round.mixin;

import com.dontmove.round.WorldRules;
import net.minecraft.network.protocol.game.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla inventory, crafting and dropping are dead on the station, whatever a modified client sends. Injected after the
 * hop to the server thread, except for creative slots which adventure players may never use anyway.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class GamePacketListenerMixin {
    @Shadow public ServerPlayer player;
    private static final String HOP = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V";

    @Inject(method = "handleContainerClick", at = @At(value = "INVOKE", target = HOP, shift = At.Shift.AFTER), cancellable = true)
    private void dontmove$click(ServerboundContainerClickPacket packet, CallbackInfo ci) {
        if (WorldRules.frozenInventory(player)) { player.containerMenu.sendAllDataToRemote(); ci.cancel(); }
    }

    @Inject(method = "handlePlaceRecipe", at = @At(value = "INVOKE", target = HOP, shift = At.Shift.AFTER), cancellable = true)
    private void dontmove$recipe(ServerboundPlaceRecipePacket packet, CallbackInfo ci) { if (WorldRules.frozenInventory(player)) ci.cancel(); }

    @Inject(method = "handleSetCreativeModeSlot", at = @At(value = "INVOKE", target = HOP, shift = At.Shift.AFTER), cancellable = true)
    private void dontmove$creative(ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) { if (WorldRules.frozenInventory(player)) ci.cancel(); }

    /** The debug copy key would show operators another player's hidden slot and ammunition. */
    @Inject(method = "handleEntityTagQuery", at = @At(value = "INVOKE", target = HOP, shift = At.Shift.AFTER), cancellable = true)
    private void dontmove$inspect(net.minecraft.network.protocol.game.ServerboundEntityTagQueryPacket packet, CallbackInfo ci) { if (WorldRules.frozenInventory(player)) ci.cancel(); }

    @Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", target = HOP, shift = At.Shift.AFTER), cancellable = true)
    private void dontmove$action(ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        switch (packet.getAction()) {
            case DROP_ITEM, DROP_ALL_ITEMS, SWAP_ITEM_WITH_OFFHAND -> { if (WorldRules.frozenInventory(player)) { player.containerMenu.sendAllDataToRemote(); ci.cancel(); } }
            default -> {}
        }
    }
}
