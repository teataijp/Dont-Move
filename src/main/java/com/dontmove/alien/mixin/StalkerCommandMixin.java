package com.dontmove.alien.mixin;

import com.dontmove.alien.AlienServer;
import com.dontmove.api.Services;
import com.stalker.StalkerCommand;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;

/** /stalker become and revert cannot bypass the round. Developer runs route them into the real form state. */
@Mixin(StalkerCommand.class)
public abstract class StalkerCommandMixin {
    @Inject(method = "set", at = @At("HEAD"), cancellable = true)
    private static void dontmove$noBypass(CommandSourceStack source, Collection<ServerPlayer> players, boolean stalker, CallbackInfoReturnable<Integer> cir) {
        if (!Services.station.isStation(source.getLevel())) return;
        int n = 0;
        if (Boolean.getBoolean("dontmove.dev")) for (ServerPlayer p : players) if (AlienServer.INSTANCE.dev(p, stalker)) n++;
        if (n == 0) source.sendFailure(Component.translatable("dontmove.alien.no_command"));
        cir.setReturnValue(n);
    }
}
