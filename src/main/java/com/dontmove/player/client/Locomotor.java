package com.dontmove.player.client;

import com.dontmove.api.Sfx;
import com.dontmove.client.CameraFx;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext.Action;
import com.dontmove.core.Form;
import com.dontmove.player.*;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

/** The local human's legs: section 02 speeds with real acceleration, predicted stamina, body pushes and own footsteps. */
public final class Locomotor {
    static final Stamina STAMINA = new Stamina();
    private static final MoveMath MOVE = new MoveMath();
    private static final Gait GAIT = new Gait();
    /** Turns the MOVEMENT_SPEED attribute (0.1 at rest) into blocks per tick, so other modules' modifiers still compose. */
    private static final double PER_SPEED = MoveMath.WALK / 0.1;
    private static boolean moving;
    private static int bumpRest;
    private Locomotor() {}

    static void reset() { STAMINA.reset(); GAIT.reset(); moving = false; }
    static boolean moving() { return moving; }

    /** Upright, human, and nothing else is driving the body. */
    static boolean normal(LocalPlayer p) {
        UUID id = p.getUUID();
        return !p.isSpectator() && ClientState.form(id) == Form.HUMAN && !ClientState.bodies.containsKey(id) && !ClientState.captures.containsKey(id);
    }

    public static boolean maySprint() {
        LocalPlayer p = net.minecraft.client.Minecraft.getInstance().player;
        return p != null && !Controls.ROUTER.owned(Action.SPRINT) && (!normal(p) || STAMINA.canSprint() && !p.input.shiftKeyDown);
    }

    /** After the router has had its say on this tick's movement keys. */
    static void input(LocalPlayer p, Input in) {
        if (p == null) return;
        moving = in.leftImpulse != 0 || in.forwardImpulse != 0;
        // Vanilla keeps sprinting until forward is released; here letting go of the sprint key is enough to go quiet.
        if (p.isSprinting() && normal(p) && (!Keys.of(Action.SPRINT).isDown() || in.shiftKeyDown || !maySprint())) p.setSprinting(false);
    }

    /** Replaces vanilla ground and air movement. Returns false to leave it alone. */
    public static boolean travel(LocalPlayer p, Vec3 input) {
        if (!PlayerClient.onStation() || !normal(p) || p.getAbilities().flying || p.isPassenger() || p.isInWater() || p.isInLava()
                || p.onClimbable() || p.isFallFlying() || p.noPhysics) return false;
        BlockPos below = p.getBlockPosBelowThatAffectsMyMovement();
        BlockState floor = p.level().getBlockState(below);
        double grip = p.onGround() ? 1 - (floor.getFriction(p.level(), below, p) - 0.6) / 0.4 : 1;

        double len = Math.sqrt(input.x * input.x + input.z * input.z), wx = 0, wz = 0;
        if (len > 1e-4) {
            double speed = p.getSpeed() * PER_SPEED;
            if (p.isSprinting()) speed *= MoveMath.SPRINT / MoveMath.WALK / 1.3;
            if (p.isMovingSlowly()) speed *= MoveMath.CROUCH / MoveMath.WALK * p.getAttributeValue(Attributes.SNEAKING_SPEED) / 0.3;
            float yaw = p.getYRot() * Mth.DEG_TO_RAD;
            double s = Mth.sin(yaw), c = Mth.cos(yaw), ix = input.x / len * speed, iz = input.z / len * speed;
            wx = ix * c - iz * s; wz = iz * c + ix * s;
        }
        Vec3 v = p.getDeltaMovement();
        MOVE.accelerate(v.x, v.z, wx, wz, p.onGround(), grip, STAMINA.tired());
        push(p);
        p.setDeltaMovement(MOVE.x, v.y, MOVE.z);
        p.move(MoverType.SELF, p.getDeltaMovement());

        v = p.getDeltaMovement();
        double y = v.y;
        if (!p.level().hasChunkAt(below)) y = 0;
        else if (!p.isNoGravity()) y -= p.getGravity();
        p.setDeltaMovement(v.x, y * 0.98, v.z);
        p.calculateEntityAnimation(false);
        return true;
    }

    private static void push(LocalPlayer me) {
        if (ClientState.ghost) return;
        double hardest = 0;
        for (var o : me.level().players()) {
            if (o == me || Math.abs(o.getY() - me.getY()) > 1.6 || !solid((AbstractClientPlayer) o)) continue;
            double rx = me.getX() - o.getX(), rz = me.getZ() - o.getZ();
            if (Math.abs(rx) > 0.7 || Math.abs(rz) > 0.7) continue;
            // Exactly stacked: each side steps a different way.
            if (rx * rx + rz * rz < 1e-6) rx = me.getId() < o.getId() ? 0.01 : -0.01;
            hardest = Math.max(hardest, MOVE.push(MOVE.x, MOVE.z, o.getX() - o.xo, o.getZ() - o.zo, rx, rz));
        }
        if (bumpRest > 0) bumpRest--;
        if (hardest > 0.16 && bumpRest == 0) { bumpRest = 12; CameraFx.shake((float) Math.min(0.5, hardest)); }
    }

    static boolean solid(AbstractClientPlayer o) {
        UUID id = o.getUUID();
        return !o.isSpectator() && !ClientState.ghosts.contains(id) && !ClientState.bodies.containsKey(id) && !ClientState.captures.containsKey(id)
                && ClientState.form(id) == Form.HUMAN;
    }

    /** Vanilla adds a forward burst to sprint jumps. Take it back out: a jump keeps the momentum it had. */
    static void jumped(LocalPlayer p) {
        if (!p.isSprinting() || !normal(p)) return;
        float yaw = p.getYRot() * Mth.DEG_TO_RAD;
        p.setDeltaMovement(p.getDeltaMovement().add(Mth.sin(yaw) * 0.2, 0, -Mth.cos(yaw) * 0.2));
    }

    /** End of every client tick on the station. */
    static void tick(LocalPlayer p) {
        boolean normal = normal(p) && !ClientState.ghost && !p.getAbilities().flying;
        boolean sprinting = normal && moving && p.isSprinting() && !p.isCrouching();
        STAMINA.tick(sprinting);
        ClientState.stamina = STAMINA.value();
        if (!normal) { GAIT.reset(); return; }
        double moved = Math.hypot(p.getX() - p.xo, p.getZ() - p.zo);
        double drop = GAIT.land(p.getY(), p.onGround());
        if (drop > 0) {
            float hard = (float) Mth.clamp(drop / 1.25, 0.6, 1.8);
            Sfx.play(p.level(), p.position(), "player.land_" + Surface.under(p).name, Math.min(1, 0.4f * hard) * (p.isCrouching() ? 0.6f : 1), 1.05f - 0.1f * hard);
            CameraFx.landing = Math.max(CameraFx.landing, hard * 0.5f);
        }
        Gait.Pace pace = p.isCrouching() ? Gait.Pace.CROUCH : sprinting ? Gait.Pace.SPRINT : Gait.Pace.WALK;
        if (moved < 2 && GAIT.step(moved, moving && moved > 0.01, p.onGround(), pace))
            Sfx.play(p.level(), p.position(), "step." + Surface.under(p).name, Surface.volume(pace) * 0.8f, Surface.pitch(pace, p.getRandom()));
    }
}
