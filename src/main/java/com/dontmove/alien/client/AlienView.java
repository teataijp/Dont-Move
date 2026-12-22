package com.dontmove.alien.client;

import com.dontmove.alien.AlienNet.Act;
import com.dontmove.alien.VentPath;
import com.dontmove.core.Form;
import com.dontmove.core.SurfaceBasis;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.joml.Vector3f;
import javax.annotation.Nullable;

import java.util.UUID;

/** What this client shows of one visible body: form, surface, vent travel and the current performance. */
public final class AlienView {
    /** World placement of the model: turn about the feet, scale, then shift. */
    public record Pose(Quaternionf turn, float scale, Vector3f shift) {}

    final UUID id;
    Form form = Form.HUMAN;
    int formTick, actTick = 1000, actSerial;
    @Nullable Act act;
    @Nullable SurfaceBasis surface;
    boolean vent, listening, forcedPose;
    @Nullable VentPath path;
    int pathTick;
    /** Ticks since the tail came through the grate, or -1. */
    int tail = -1, tailVent = -1;
    @Nullable UUID holding;
    /** Last position this client imposed, for interpolation. */
    @Nullable Vec3 placed;
    @Nullable Vec3 last;
    double speed, stride;
    boolean low;
    int lowChanged = 1000;

    private final Quaternionf body = new Quaternionf();
    private boolean posed, turned;
    private long nanos;

    AlienView(UUID id) { this.id = id; }

    public boolean creature() { return form.creaturePool(); }
    boolean transition() { return form == Form.MORPHING || form == Form.REVERTING; }
    float formTime(float partial) { return formTick + partial; }
    float actTime(float partial) { return actTick + partial; }
    boolean doing(Act a, int ticks) { return act == a && actTick < ticks; }
    int throwTick() { return doing(Act.THROW, 12) ? actTick : -1; }

    void perform(Act a) { act = a; actTick = 0; actSerial++; }

    static float bodyYaw(Player p, float partial) { return Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot); }

    /** Smoothed body rotation; seams are turned through, never snapped. */
    private Quaternionf body(Player p, float partial) {
        SurfaceBasis b = surface;
        Quaternionf target = b != null ? b.rotation() : SurfaceBasis.floor(bodyYaw(p, partial)).rotation();
        long now = System.nanoTime();
        double dt = Math.min(0.25, (now - nanos) / 1e9);
        nanos = now;
        if (!posed || b == null && !turned) { posed = true; return body.set(target); }
        turned = true;
        body.slerp(target, (float) (1 - Math.exp(-dt * 14)));
        if (b == null && Math.abs(body.dot(target)) > 0.9999f) { turned = false; body.set(target); }
        return body;
    }

    void startTurn() { turned = true; }

    /** spin adds the whole-body turn of a tail sweep, for everyone but the creature itself. */
    Pose pose(Player p, float partial, boolean spin) {
        Quaternionf b = new Quaternionf(body(p, partial));
        Vector3f up = b.transform(new Vector3f(0, 1, 0));
        Vector3f shift = new Vector3f(0, 0.6f, 0).fma(-0.6f, up);
        if (spin) b.rotateY((float) Math.toRadians(-sweepAngle(partial)));
        Quaternionf plain = SurfaceBasis.floor(bodyYaw(p, partial)).rotation();
        float scale = vent && path == null ? 0.8f : 1;
        if (transition()) scale *= Rig.growth(this, partial);
        return new Pose(b.mul(plain.conjugate()), scale, shift);
    }

    /** Degrees turned to the right during a sweep. */
    float sweepAngle(float partial) {
        if (act != Act.SWEEP) return 0;
        float k = Mth.clamp((actTime(partial) - 6.5f) / 8, 0, 1);
        return 360 * k * k * (3 - 2 * k) % 360;
    }

    public Vector3d up() { return surface != null ? new Vector3d(surface.up) : new Vector3d(0, 1, 0); }
}
