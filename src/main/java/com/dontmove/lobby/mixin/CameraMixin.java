package com.dontmove.lobby.mixin;

import com.dontmove.lobby.client.PoolView;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leans the first-person view down behind the cue ball while its owner plays pool. */
@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow protected abstract void setPosition(Vec3 pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void dontmove$cueView(BlockGetter level, Entity entity, boolean third, boolean mirrored, float partial, CallbackInfo ci) {
        PoolView.View v = PoolView.frame((Camera) (Object) this, entity, third, partial);
        if (v == null) return;
        setRotation(v.yaw(), v.pitch());
        setPosition(v.pos());
    }
}
