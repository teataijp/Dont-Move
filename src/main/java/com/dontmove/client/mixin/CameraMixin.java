package com.dontmove.client.mixin;

import com.dontmove.client.render.CameraEvents;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Late, tiny downward offset for landings. Does nothing while another module drives the camera. */
@Mixin(value = Camera.class, priority = 1500)
abstract class CameraMixin {
    @Shadow private Vec3 position;
    @Shadow protected abstract void setPosition(Vec3 pos);

    @Inject(method = "setup", at = @At("TAIL"), require = 0)
    private void dontmove$landing(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partial, CallbackInfo ci) {
        float drop = detached ? 0 : CameraEvents.drop();
        if (drop > 0) setPosition(new Vec3(position.x, position.y - drop, position.z));
    }
}
