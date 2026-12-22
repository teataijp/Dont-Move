package com.dontmove.body.mixin.client;

import com.dontmove.body.client.BodyCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(Vec3 pos);
    @Shadow protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void dontmove$followBody(BlockGetter level, Entity entity, boolean third, boolean mirrored, float partial, CallbackInfo ci) {
        BodyCamera.View v = BodyCamera.frame((Camera) (Object) this, partial);
        if (v == null) return;
        setRotation(v.yaw(), v.pitch());
        setPosition(v.pos());
        detached = v.detached();
    }
}
