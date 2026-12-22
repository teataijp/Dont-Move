package com.dontmove.alien.mixin;

import com.dontmove.alien.client.ClapperRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.cache.object.BakedGeoModel;

@Mixin(targets = "com.stalker.client.BoneVisibility", remap = false)
public abstract class BoneVisibilityMixin {
    @Inject(method = "mainPass", at = @At("TAIL"))
    private static void dontmove$parts(BakedGeoModel model, CallbackInfo ci) { ClapperRender.filter(model, false); }

    @Inject(method = "headPass", at = @At("TAIL"))
    private static void dontmove$noHead(BakedGeoModel model, CallbackInfo ci) { ClapperRender.filter(model, true); }
}
