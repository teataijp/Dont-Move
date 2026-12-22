package com.dontmove.audio.mixin;

import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.client.sounds.Weighted;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Our sounds never play the same take twice in a row. */
@Mixin(WeighedSoundEvents.class)
abstract class WeighedSoundEventsMixin {
    @Shadow @Final private List<Weighted<Sound>> list;
    @Unique private int dontmove$last = -1;

    @Inject(method = "getSound(Lnet/minecraft/util/RandomSource;)Lnet/minecraft/client/resources/sounds/Sound;", at = @At("RETURN"), cancellable = true)
    private void dontmove$noRepeat(RandomSource random, CallbackInfoReturnable<Sound> cir) {
        int n = list.size();
        if (n < 2 || !cir.getReturnValue().getLocation().getNamespace().equals("dontmove")) return;
        int i = random.nextInt(n - (dontmove$last < 0 ? 0 : 1));
        if (dontmove$last >= 0 && i >= dontmove$last) i++;
        dontmove$last = i;
        cir.setReturnValue(list.get(i).getSound(random));
    }
}
