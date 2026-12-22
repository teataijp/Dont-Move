package com.dontmove.task.client;

import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.task.TaskFixture;
import com.dontmove.task.TaskItems;
import com.dontmove.task.TaskNet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/** Control modes of this module. */
final class TaskInputs {
    private TaskInputs() {}
    static int lastKey = -1;

    /** Calibration pad: fresh presses become arrows whatever way the operator faces. Holding a key does nothing more. */
    static final class Pad implements InputContext {
        @Override public int priority() { return 700; }
        @Override public boolean active() { return TaskClientState.pad && ClientState.living(); }
        @Override public boolean press(Action a) {
            int k = switch (a) { case FORWARD -> 0; case LEFT -> 1; case BACK -> 2; case RIGHT -> 3; case JUMP -> 4; default -> -1; };
            if (k < 0) return a == Action.ATTACK || a == Action.USE || a == Action.THROW || a == Action.SPRINT;
            if (k < 4) lastKey = k;
            PacketDistributor.sendToServer(new TaskNet.PadKey(ClientState.roundId, k));
            return true;
        }
        @Override public boolean blocksMovement() { return true; }
    }

    /** Valves, dials, taps and scrubbing repeat while the use key stays down. Everything else is an ordinary click. */
    static final class Hold implements InputContext {
        private TaskFixture target; private int part;
        @Override public int priority() { return 310; }
        @Override public boolean active() { return ClientState.living() && find(); }
        @Override public boolean press(Action a) {
            if (a != Action.USE || !find()) return false;
            send();
            return true;
        }
        @Override public void hold(Action a, int ticks) { if (a == Action.USE && ticks > 5 && ticks % 3 == 0 && ClientState.living() && find()) send(); }
        private void send() { PacketDistributor.sendToServer(new TaskNet.Use(ClientState.roundId, target.getId(), part)); }

        private boolean find() {
            Minecraft mc = Minecraft.getInstance();
            LocalPlayer p = mc.player;
            target = null;
            if (p == null || mc.level == null || mc.screen != null) return false;
            ItemStack held = p.getMainHandItem();
            if (!held.isEmpty() && !TaskItems.isTask(held)) return false;
            Vec3 eye = p.getEyePosition(), end = eye.add(p.getViewVector(1).scale(4.4));
            double near = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p)) instanceof HitResult h && h.getType() != HitResult.Type.MISS ? h.getLocation().distanceTo(eye) + 0.3 : 4.4;
            for (TaskFixture f : mc.level.getEntitiesOfClass(TaskFixture.class, p.getBoundingBox().inflate(5))) {
                var box = f.getBoundingBox();
                double d = box.contains(eye) ? 0 : box.clip(eye, end).map(eye::distanceTo).orElse(99.0);
                if (d < near) { near = d; target = f; }
            }
            if (target == null) return false;
            part = target.part(p, null);
            return part >= 0 && target.kind().repeats(part) && target.prompt(p, held, null) != null;
        }
    }
}
