package com.dontmove.alien.client;

import com.dontmove.alien.AlienNet.*;
import com.dontmove.alien.SurfaceMover;
import com.dontmove.alien.VentPath;
import com.dontmove.alien.Vents;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.core.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import javax.annotation.Nullable;

/** Controls, predicted surface walking and the free-rolling camera of the local alien, plus the captive's struggle. */
public final class AlienInput {
    private static final Quaternionf IDENTITY = new Quaternionf();
    static @Nullable SurfaceMover mover;
    private static float pitch;
    /** View tilt away from the surface still to be eased in, and how much of it was applied. The mouse always wins. */
    private static float tiltLeft, tilted;
    /** Leftover camera rotation from the last seam, eased to nothing. */
    private static final Quaternionf lag = new Quaternionf();
    private static boolean lagging, scaling;
    private static long nanos;

    private AlienInput() {}

    static void init() {
        Inputs.register(new Captive());
        Inputs.register(new Duct());
        Inputs.register(new Beast());
        Inputs.register(new Disguised());
    }

    static @Nullable LocalPlayer me() { return Minecraft.getInstance().player; }

    static void ask(Ask a) {
        LocalPlayer p = me();
        if (p != null) PacketDistributor.sendToServer(new AskMsg(ClientState.roundId, a, p.getYRot(), p.getXRot()));
    }

    // ---------------------------------------------------------------- control modes

    /** Only A and D do anything while held. */
    private static final class Captive implements InputContext {
        @Override public int priority() { return 800; }
        @Override public boolean active() { LocalPlayer p = me(); return p != null && ClientState.captures.containsKey(p.getUUID()); }
        @Override public boolean blocksMovement() { return true; }
        @Override public boolean press(Action a) {
            if (a == Action.LEFT || a == Action.RIGHT) PacketDistributor.sendToServer(new StrainMsg(ClientState.roundId, (byte) (a == Action.LEFT ? -1 : 1)));
            return a != Action.MAP && a != Action.HOST;
        }
    }

    private static final class Duct implements InputContext {
        @Override public int priority() { return 600; }
        @Override public boolean active() { return ClientState.role == Role.ALIEN && ClientState.living(); }
        private static boolean travelling() { AlienView v = AlienViews.me(); return v != null && (v.path != null || v.tail >= 0); }
        @Override public boolean blocksMovement() { return travelling(); }
        @Override public boolean press(Action a) {
            LocalPlayer p = me();
            AlienView v = AlienViews.me();
            if (p == null) return false;
            if (travelling()) {
                if (a == Action.USE && v.path != null && v.path.kind() == VentPath.Kind.DROP) ask(Ask.GRAB);
                return a != Action.MAP && a != Action.HOST;
            }
            if (a != Action.VENT) return false;
            if (v != null && v.vent ? Vents.below(p) == null : Vents.above(p) == null) return false;
            ask(Ask.VENT);
            return true;
        }
    }

    private static final class Beast implements InputContext {
        private static final int HOLD_ATTACK = 4, HOLD_TAIL = 6;
        private boolean lunged, swept;
        private long clawAt;
        @Override public int priority() { return 500; }
        @Override public boolean active() { AlienView v = AlienViews.me(); return v != null && v.form != Form.HUMAN && ClientState.living(); }

        private void claw() {
            long now = me() == null ? 0 : me().level().getGameTime();
            if (now >= clawAt || now < clawAt - 40) { clawAt = now + 17; ask(Ask.CLAW); }
        }

        @Override public boolean press(Action a) {
            LocalPlayer p = me();
            AlienView v = AlienViews.me();
            if (p == null || v == null) return false;
            switch (a) {
                case MAP, HOST, FORWARD, BACK, LEFT, RIGHT, SPRINT, CROUCH, VENT -> { return false; }
                case MORPH -> ask(Ask.MORPH);
                case ATTACK -> { lunged = false; if (v.holding != null) { lunged = true; ask(Ask.CLAW); } }
                case USE -> { if (v.holding == null) ask(Ask.GRAB); }
                case TAIL -> swept = false;
                case LISTEN -> ask(Ask.LISTEN);
                case JUMP -> {
                    if (mover != null) { ask(Ask.SURFACE); return true; }
                    if (v.form != Form.CREATURE || v.holding != null || v.vent || SurfaceMover.attach(p) == null) return v.transition() || v.vent;
                    ask(Ask.SURFACE);
                }
                default -> {}
            }
            return true;
        }

        @Override public void hold(Action a, int ticks) {
            if (a == Action.ATTACK && !lunged && ticks >= HOLD_ATTACK) {
                // a held button pounces when it can and otherwise keeps clawing
                if (AlienViews.timers[0] == 0) { lunged = true; ask(Ask.LUNGE); } else claw();
            }
            if (a == Action.TAIL && !swept && ticks >= HOLD_TAIL) { swept = true; ask(Ask.SWEEP); }
        }

        @Override public void release(Action a, int ticks) {
            if (a == Action.ATTACK && !lunged && ticks < HOLD_ATTACK) claw();
            if (a == Action.TAIL && !swept) ask(Ask.STAB);
            swept |= a == Action.TAIL;
        }
    }

    /** An alien in human form has every human control; only the morph key is taken. Citizens never get this context. */
    private static final class Disguised implements InputContext {
        @Override public int priority() { return 450; }
        @Override public boolean active() { return ClientState.role == Role.ALIEN && ClientState.living(); }
        @Override public boolean press(Action a) {
            if (a != Action.MORPH) return false;
            ask(Ask.MORPH);
            return true;
        }
    }

    // ---------------------------------------------------------------- movement

    static void movement(MovementInputUpdateEvent e) {
        if (!AlienViews.station || e.getEntity() != me()) return;
        Input in = e.getInput();
        AlienView v = AlienViews.me();
        if (ClientState.captures.containsKey(e.getEntity().getUUID()) || v != null && (v.path != null || v.tail >= 0 || v.listening)) { scale(in, 0); return; }
        if (v == null) return;
        if (v.transition()) { scale(in, 0.12f); return; }
        if (v.holding != null) { in.jumping = false; in.shiftKeyDown = false; }
        if (mover != null) { in.jumping = false; in.shiftKeyDown = false; }
    }

    private static void scale(Input in, float k) {
        in.forwardImpulse *= k; in.leftImpulse *= k;
        in.jumping = in.shiftKeyDown = false;
        if (k == 0) in.up = in.down = in.left = in.right = false;
        LocalPlayer p = me();
        if (p != null) p.setSprinting(false);
    }

    /** Replaces vanilla travel while attached. Returns true when it did. */
    public static boolean travel(net.minecraft.world.entity.player.Player who) {
        LocalPlayer p = me();
        SurfaceMover m = mover;
        if (who != p || p == null) return false;
        AlienView v = AlienViews.me();
        if (ClientState.captures.containsKey(p.getUUID()) || v != null && (v.path != null || v.tail >= 0)) { p.setDeltaMovement(Vec3.ZERO); return true; }
        if (m == null || v == null) return false;
        boolean still = v.listening || v.doing(Act.STAGGER, 20) || v.doing(Act.RECOVER, 16) || v.transition();
        float f = still ? 0 : Math.signum(p.input.forwardImpulse), s = still ? 0 : -Math.signum(p.input.leftImpulse);
        boolean run = Minecraft.getInstance().options.keySprint.isDown();
        // the server replays exactly these single-precision values
        float hx = (float) m.basis.fwd.x, hy = (float) m.basis.fwd.y, hz = (float) m.basis.fwd.z;
        double speed = (run ? SurfaceMover.RUN : SurfaceMover.WALK) * attackSlow(v);
        Vector3d old = new Vector3d(m.basis.up);
        SurfaceMover.Result[] r = new SurfaceMover.Result[1];
        turned(() -> { m.basis.setHeading(new Vector3d(hx, hy, hz)); r[0] = m.step(p, f, s, speed); if (r[0] != SurfaceMover.Result.OK) land(r[0] == SurfaceMover.Result.LANDED); });
        p.setPos(m.feet());
        p.setDeltaMovement(Vec3.ZERO);
        p.setOnGround(true);
        p.resetFallDistance();
        PacketDistributor.sendToServer(new StepMsg(ClientState.roundId, hx, hy, hz, f, s, run, m.feet()));
        if (r[0] != SurfaceMover.Result.OK) p.refreshDimensions();
        else {
            if (m.basis.up.dot(old) < 0.5) tilt();
            face(p);
        }
        return true;
    }

    private static double attackSlow(AlienView v) {
        for (com.dontmove.alien.Attack a : com.dontmove.alien.Attack.values()) if (v.act != null && v.act.name().startsWith(a.name()) && v.actTick < a.ticks) return a.slow;
        return 1;
    }

    static void attach(Vec3 feet, SurfaceBasis b) {
        LocalPlayer p = me();
        AlienView v = AlienViews.me();
        if (p == null || v == null) return;
        boolean fresh = mover == null;
        turned(() -> { if (fresh) pitch = p.getXRot(); mover = new SurfaceMover(feet, b); });
        if (fresh) tilted = 0;
        tilt();
        v.surface = b;
        v.startTurn();
        p.setPos(feet);
        p.setDeltaMovement(Vec3.ZERO);
        face(p);
    }

    /** Back to ordinary movement. Walking onto a floor carries the heading over the seam; jumping off keeps the world look direction. */
    private static void land(boolean walked) {
        LocalPlayer p = me();
        SurfaceMover m = mover;
        if (m == null || p == null) return;
        mover = null;
        tiltLeft = 0;
        if (walked) {
            p.setYRot(p.getYRot() + (float) Mth.wrapDegrees(SurfaceBasis.yaw(m.basis.fwd) - p.getYRot()));
            p.setXRot(Mth.clamp(pitch - tilted, -90, 90));
            p.yRotO = p.getYRot(); p.xRotO = p.getXRot();
        }
        AlienView v = AlienViews.me();
        if (v != null) { v.surface = null; v.startTurn(); }
    }

    static void leave() { if (mover != null) { turned(() -> land(false)); if (me() != null) me().refreshDimensions(); } }
    /** Hard reset without easing. */
    static void drop() { leave(); lagging = false; lag.identity(); }

    /** Crawling with the nose on the plating shows nothing but plating: lift the view towards the open room, most of all under a ceiling. */
    private static void tilt() {
        float want = mover.basis.up.y < -0.5 ? -26 : -14;
        tiltLeft = pitch + tiltLeft > want ? want - pitch : 0;
    }

    private static void easeTilt(double dt) {
        if (mover == null || Math.abs(tiltLeft) < 0.05f) return;
        float d = tiltLeft * (float) (1 - Math.exp(-dt * 6));
        tiltLeft -= d; tilted += d;
        pitch = Mth.clamp(pitch + d, -90, 90);
        face(me());
    }

    /** Keeps vanilla yaw and pitch equal to the real look direction, so aiming and other modules need no special case. */
    private static void face(LocalPlayer p) {
        Vector3d l = mover.basis.look(pitch);
        p.setYRot(p.getYRot() + (float) Mth.wrapDegrees(SurfaceBasis.yaw(l) - p.getYRot()));
        p.setXRot((float) SurfaceBasis.pitch(l));
        p.yRotO = p.getYRot(); p.xRotO = p.getXRot();
    }

    // ---------------------------------------------------------------- camera

    /** Mouse input. Returns true when it was handled here. */
    public static boolean turn(net.minecraft.world.entity.Entity who, double dYaw, double dPitch) {
        LocalPlayer p = me();
        if (who != p || p == null || scaling || !AlienViews.station) return false;
        AlienView v = AlienViews.me();
        if (v == null) return false;
        if (v.transition()) {
            scaling = true;
            try { p.turn(dYaw * 0.12, dPitch * 0.12); } finally { scaling = false; }
            return true;
        }
        if (mover == null) return false;
        mover.basis.turn(dYaw * 0.15);
        if (Math.abs(dPitch) > 0.5) { tiltLeft = 0; if (Math.abs(dPitch) > 8) tilted = 0; }
        pitch = Mth.clamp(pitch + (float) dPitch * 0.15f, -90, 90);
        face(p);
        return true;
    }

    private static Quaternionf target() {
        LocalPlayer p = me();
        return mover != null ? mover.basis.view(pitch) : SurfaceBasis.floor(p.getYRot()).view(p.getXRot());
    }

    /** Runs a change of basis and moves the jump it causes into the eased leftover. */
    private static void turned(Runnable change) {
        if (me() == null) { change.run(); return; }
        Quaternionf before = new Quaternionf(lag).mul(target());
        change.run();
        lag.set(before.mul(target().conjugate())).normalize();
        lagging = Math.abs(lag.w) < 0.99999f;
    }

    static void camera(ViewportEvent.ComputeCameraAngles e) {
        long now = System.nanoTime();
        double dt = Math.min(0.25, (now - nanos) / 1e9);
        nanos = now;
        if (mover == null && !lagging || e.getCamera().isDetached() || e.getCamera().getEntity() != me()) return;
        easeTilt(dt);
        if (lagging) {
            lag.slerp(IDENTITY, (float) (1 - Math.exp(-dt * 9)));
            if (Math.abs(lag.w) > 0.99999f) { lagging = false; lag.identity(); }
        }
        Quaternionf t = mover != null ? target() : SurfaceBasis.floor(e.getYaw()).view(e.getPitch());
        float[] a = SurfaceBasis.cameraAngles(new Quaternionf(lag).mul(t));
        e.setYaw(a[0]); e.setPitch(a[1]); e.setRoll(e.getRoll() + a[2]);
    }
}
