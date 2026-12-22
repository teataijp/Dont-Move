package com.dontmove.lobby.client;

import com.dontmove.api.Services;
import com.dontmove.client.CameraFx;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.core.RoundPhase;
import com.dontmove.lobby.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.network.PacketDistributor;

/** Local control modes: seated at a machine, holding shuttle gear, squaring up to the bag, posing for a photo. */
final class Controls {
    static BlockPos engaged;
    /** Ticks the current wind-up has been held, or -1. */
    private static int held = -1;
    private static boolean drop;
    private static float full = 20;

    private Controls() {}

    static void register() { Inputs.register(new AtMachine()); Inputs.register(new Gear()); Inputs.register(new Bag()); Inputs.register(new Stage()); }

    private static LocalPlayer me() { return Minecraft.getInstance().player; }
    private static boolean aboard() {
        LocalPlayer p = me();
        return p != null && !p.isSpectator() && !ClientState.ghost && !ClientState.living() && Services.station.isStation(p.level()) && Shuttle.INTERIOR.contains(p.position()) && !ClientState.bodies.containsKey(p.getUUID());
    }
    static float charge() {
        if (held < 0) return 0;
        float t = held + Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        return t > full && atBag() ? Math.max(.55f, 1 - (t - full) / 30) : Math.min(1, t / full); // a punch held too long loses its power
    }

    /** The machine this player is seated at, if the server still agrees. */
    static Machine machine() {
        LocalPlayer p = me();
        if (engaged == null || p == null) return null;
        if (p.level().getBlockEntity(engaged) instanceof MachineEntity e && e.machine().uses(p)) return e.machine();
        engaged = null; held = -1;
        return null;
    }
    static LobbyItem.Kind gear() { return aboard() && me().getMainHandItem().getItem() instanceof LobbyItem i ? i.kind : null; }
    static boolean onStage() { return aboard() && Shuttle.STAGE.contains(me().position()) && me().getMainHandItem().isEmpty(); }
    static PhotoBooth booth() { return find(PhotoBooth.class); }
    static <T extends Machine> T find(Class<T> type) {
        if (me() != null) for (Shuttle.Spot s : Shuttle.spots()) if (me().level().getBlockEntity(s.pos()) instanceof MachineEntity e && type.isInstance(e.machine())) return type.cast(e.machine());
        return null;
    }
    private static StrengthBag bag() {
        return aboard() && me().getMainHandItem().isEmpty() && Minecraft.getInstance().hitResult instanceof BlockHitResult h && me().distanceToSqr(h.getLocation()) < 12
                && MachineBlock.at(me().level(), h.getBlockPos()) instanceof StrengthBag b ? b : null;
    }
    static boolean bagReady() { StrengthBag b = bag(); return b != null && b.armed(); }
    static boolean atBag() { return bag() != null; }
    private static void act(Machine m, int code, int arg) { PacketDistributor.sendToServer(new LobbyNet.Act(m.pos(), code, arg)); }
    private static void wind(float ticks) { held = 0; full = ticks; }

    private static final class AtMachine implements InputContext {
        @Override public int priority() { return 700; }
        @Override public boolean active() { return machine() != null; }
        @Override public boolean blocksMovement() { return true; }
        @Override public boolean press(Action a) {
            Machine m = machine();
            if (m == null || a == Action.MAP || a == Action.HOST || a == Action.RAGDOLL) return false;
            if (a == Action.JUMP) { act(m, Machine.LEAVE, 0); engaged = null; held = -1; return true; }
            if (m instanceof Arcade) { int d = switch (a) { case FORWARD -> 0; case RIGHT -> 1; case BACK -> 2; case LEFT -> 3; default -> -1; }; if (d >= 0) act(m, Machine.KEY + d, 0); }
            if (m instanceof PoolTable t && a == Action.ATTACK && !t.rolling()) wind(30);
            return true;
        }
        @Override public void hold(Action a, int ticks) {
            if (a == Action.ATTACK && held >= 0) held = ticks;
            if ((a == Action.LEFT || a == Action.RIGHT) && machine() instanceof PoolTable) me().setYRot(me().getYRot() + (a == Action.LEFT ? -1 : 1) * Math.min(.9f, .05f + ticks * .02f)); // fine aim
        }
        @Override public void release(Action a, int ticks) {
            if (a != Action.ATTACK || held < 0) return;
            if (machine() instanceof PoolTable t && !t.rolling()) act(t, Machine.SHOOT, Math.max(4, Math.min(100, Math.round(ticks / full * 100))));
            held = -1;
        }
    }

    private static final class Gear implements InputContext {
        @Override public int priority() { return 310; }
        @Override public boolean active() { return gear() != null && ClientState.phase == RoundPhase.LOBBY; }
        @Override public boolean press(Action a) {
            LobbyItem.Kind k = gear();
            if (k == null || a != Action.ATTACK && a != Action.THROW) return false;
            drop = a == Action.THROW;
            if (k.ball()) { wind(20); return true; }
            if (k == LobbyItem.Kind.PRACTICE_GUN && !drop && LobbyItem.charges(me().getMainHandItem()) > 0) CameraFx.kick(-1.4f, (me().getRandom().nextFloat() - .5f) * .6f);
            PacketDistributor.sendToServer(new LobbyNet.Gear(drop, 0));
            return true;
        }
        @Override public void hold(Action a, int ticks) { if (held >= 0) held = ticks; }
        @Override public void release(Action a, int ticks) {
            if (held < 0) return;
            held = -1;
            LobbyItem.Kind k = gear();
            if (k != null && k.ball()) PacketDistributor.sendToServer(new LobbyNet.Gear(drop, Math.min(20, ticks)));
        }
    }

    private static final class Bag implements InputContext {
        private StrengthBag target;
        @Override public int priority() { return 290; }
        @Override public boolean active() { return atBag(); }
        @Override public boolean press(Action a) {
            if (a != Action.ATTACK || (target = bag()) == null) return false;
            if (!target.armed()) { target = null; return true; }
            act(target, Machine.WINDUP, 0); wind(20);
            return true;
        }
        @Override public void hold(Action a, int ticks) { if (held >= 0) held = ticks; }
        @Override public void release(Action a, int ticks) { held = -1; if (target != null) act(target, Machine.PUNCH, 0); target = null; }
    }

    private static final class Stage implements InputContext {
        @Override public int priority() { return 280; }
        @Override public boolean active() { return onStage(); }
        @Override public boolean press(Action a) {
            PhotoBooth b = a == Action.ATTACK ? booth() : null;
            if (b == null) return false;
            act(b, Machine.POSE, 0);
            return true;
        }
    }
}
