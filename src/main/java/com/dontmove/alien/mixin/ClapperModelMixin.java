package com.dontmove.alien.mixin;

import com.dontmove.alien.client.Rig;
import com.stalker.client.ClapperAnimatable;
import com.stalker.client.ClapperModel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.model.GeoModel;

/** After the clips, before the ropes, so tail, tongue and camera all see the final skeleton. */
@Mixin(value = ClapperModel.class, remap = false)
public abstract class ClapperModelMixin {
    @Inject(method = "setCustomAnimations(Lcom/stalker/client/ClapperAnimatable;JLsoftware/bernie/geckolib/animation/AnimationState;)V", at = @At("HEAD"))
    private void dontmove$rig(ClapperAnimatable a, long id, AnimationState<ClapperAnimatable> state, CallbackInfo ci) {
        Entity e = state.getData(DataTickets.ENTITY);
        if (e != null) Rig.apply((GeoModel<?>) (Object) this, e, state.getPartialTick());
    }
}
