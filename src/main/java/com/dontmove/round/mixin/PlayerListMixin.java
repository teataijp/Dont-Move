package com.dontmove.round.mixin;

import com.dontmove.round.WorldRules;
import com.mojang.authlib.GameProfile;
import net.minecraft.network.chat.Component;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.net.SocketAddress;

@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Inject(method = "canPlayerLogin", at = @At("RETURN"), cancellable = true)
    private void dontmove$capacity(SocketAddress address, GameProfile profile, CallbackInfoReturnable<Component> cir) {
        if (cir.getReturnValue() == null && WorldRules.full((PlayerList) (Object) this, profile.getId())) cir.setReturnValue(WorldRules.FULL);
    }

    @Inject(method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"), cancellable = true)
    private void dontmove$noSpam(Component message, boolean overlay, CallbackInfo ci) {
        if (WorldRules.suppressBroadcast(((PlayerList) (Object) this).getServer(), message)) ci.cancel();
    }
}
