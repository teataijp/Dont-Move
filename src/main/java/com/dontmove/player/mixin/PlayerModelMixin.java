package com.dontmove.player.mixin;

import com.dontmove.client.Poses;
import com.dontmove.player.client.PlayerClient;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The one place where third-person poses are applied. */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
    @Shadow @Final public ModelPart leftSleeve, rightSleeve, leftPants, rightPants, jacket;
    @Unique private static final String SETUP = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V";

    /** First-person arms call this with every value exactly zero; they are posed by HandView instead. */
    @Unique private static boolean dontmove$posed(LivingEntity e, float limb, float age, float yaw, float pitch) {
        return e instanceof AbstractClientPlayer && !(limb == 0 && age == 0 && yaw == 0 && pitch == 0) && PlayerClient.onStation();
    }

    @Inject(method = SETUP, at = @At("HEAD"))
    private void dontmove$reset(LivingEntity e, float limb, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        // Vanilla never rewrites every field our layers touch, and one model instance draws every player.
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        if (!(e instanceof AbstractClientPlayer) || !PlayerClient.onStation()) return;
        m.head.resetPose(); m.body.resetPose(); m.rightArm.resetPose(); m.leftArm.resetPose(); m.rightLeg.resetPose(); m.leftLeg.resetPose();
    }

    @Inject(method = SETUP, at = @At("TAIL"))
    private void dontmove$layers(LivingEntity e, float limb, float amount, float age, float yaw, float pitch, CallbackInfo ci) {
        if (!dontmove$posed(e, limb, age, yaw, pitch)) return;
        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        float partial = Math.max(0, Math.min(1, age - e.tickCount));
        var layers = Poses.layers();
        for (int i = 0; i < layers.size(); i++) layers.get(i).apply((AbstractClientPlayer) e, m, partial);
        m.hat.copyFrom(m.head); jacket.copyFrom(m.body);
        rightSleeve.copyFrom(m.rightArm); leftSleeve.copyFrom(m.leftArm);
        rightPants.copyFrom(m.rightLeg); leftPants.copyFrom(m.leftLeg);
    }
}
