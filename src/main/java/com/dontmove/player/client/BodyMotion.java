package com.dontmove.player.client;

import com.dontmove.client.ClientState;
import com.dontmove.player.Payloads.Act;
import com.dontmove.player.PoseMath;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Smoothed per-player animation state, derived from public motion plus the synced body-language flags. */
final class BodyMotion {
    private static final Map<UUID, BodyMotion> ALL = new HashMap<>();

    static BodyMotion of(Player p) { return ALL.computeIfAbsent(p.getUUID(), k -> new BodyMotion()); }
    static void clear() { ALL.clear(); }

    /** A value stepped each tick and read between ticks. */
    static final class Smooth {
        private float now, old;
        void toward(float target, float rate) { old = now; now += (target - now) * rate; if (Math.abs(target - now) < 1e-4f) now = target; }
        void set(float v) { old = now; now = v; }
        float at(float partial) { return old + (now - old) * partial; }
    }

    private int flags;
    private double vx, vz;
    private float landVel, landPos, fall;
    private boolean grounded = true;
    private ItemStack held = ItemStack.EMPTY;
    int reach, swap;
    final Smooth leanF = new Smooth(), leanS = new Smooth(), run = new Smooth(), air = new Smooth(), rise = new Smooth(), land = new Smooth(),
            tired = new Smooth(), point = new Smooth(), inspect = new Smooth(), shove = new Smooth(), surrender = new Smooth();

    void flags(int f) { flags = f; if ((f & Act.REACH) != 0) reach = 10; }
    void startReach() { reach = 10; }

    static void tickAll(Iterable<AbstractClientPlayer> players, UUID self) {
        for (AbstractClientPlayer p : players) of(p).tick(p, p.getUUID().equals(self));
        if (ALL.size() > 40) { var keep = new java.util.HashSet<UUID>(); players.forEach(p -> keep.add(p.getUUID())); ALL.keySet().retainAll(keep); }
    }

    private void tick(AbstractClientPlayer p, boolean self) {
        double nx = p.getX() - p.xo, nz = p.getZ() - p.zo;
        if (nx * nx + nz * nz > 4) { nx = nz = 0; }
        float yaw = p.yBodyRot * Mth.DEG_TO_RAD, s = Mth.sin(yaw), c = Mth.cos(yaw);
        double ax = nx - vx, az = nz - vz;
        vx = nx; vz = nz;
        float forward = (float) (-nx * s + nz * c), speed = (float) Math.sqrt(nx * nx + nz * nz);
        float accF = (float) (-ax * s + az * c), accS = (float) (ax * c + az * s);
        float sprint = Mth.clamp((speed - 0.23f) / 0.11f, 0, 1) * Math.signum(forward);
        // Lean into speed and into its change; braking tips the torso back.
        leanF.toward(Mth.clamp(accF * 3.4f + sprint * 0.2f + forward * 0.16f, -0.26f, 0.42f), 0.34f);
        leanS.toward(Mth.clamp(accS * 3f, -0.22f, 0.22f), 0.3f);
        run.toward(Math.abs(sprint), 0.3f);

        boolean ground = p.onGround();
        float vy = (float) (p.getY() - p.yo);
        if (!ground) fall = Math.min(fall, vy);
        else if (!grounded && fall < -0.2f) landVel += Mth.clamp(-fall, 0.25f, 1f) * 1.4f;
        if (ground) fall = 0;
        grounded = ground;
        // Damped spring: the knees give, overshoot slightly and settle.
        landVel += -landPos * 0.42f; landVel *= 0.62f; landPos = Mth.clamp(landPos + landVel, -0.15f, 1);
        land.set(landPos);
        air.toward(ground || p.onClimbable() ? 0 : 1, ground ? 0.55f : 0.4f);
        rise.toward(Mth.clamp(vy * 2.4f, -1, 1), 0.4f);

        Hands h = Hands.INSTANCE;
        boolean pointing = self ? h.pointing() : (flags & Act.POINT) != 0, inspecting = self ? h.inspecting() : (flags & Act.INSPECT) != 0;
        tired.toward((self ? Locomotor.STAMINA.tired() : (flags & Act.TIRED) != 0) ? 1 : 0, 0.08f);
        point.toward(pointing ? 1 : 0, pointing ? 0.38f : 0.28f);
        inspect.toward(inspecting ? 1 : 0, 0.24f);
        surrender.toward((self ? h.surrendering() : (flags & Act.SURRENDER) != 0) ? 1 : 0, 0.3f);
        shove.toward(touching(p, forward) ? 1 : 0, 0.35f);

        ItemStack now = p.getMainHandItem();
        if (!ItemStack.isSameItem(now, held)) { if (!(now.isEmpty() && held.isEmpty())) swap = 8; held = now.copy(); }
        if (reach > 0) reach--;
        if (swap > 0) swap--;
    }

    private static boolean touching(AbstractClientPlayer p, float forward) {
        if (forward < 0.06f || !Locomotor.solid(p)) return false;
        float yaw = p.yBodyRot * Mth.DEG_TO_RAD;
        for (Player o : p.level().players()) {
            if (o == p || Math.abs(o.getY() - p.getY()) > 1.2 || !Locomotor.solid((AbstractClientPlayer) o)) continue;
            double dx = o.getX() - p.getX(), dz = o.getZ() - p.getZ(), d2 = dx * dx + dz * dz;
            if (d2 < 0.72 && d2 > 1e-6 && (-dx * Mth.sin(yaw) + dz * Mth.cos(yaw)) / Math.sqrt(d2) > 0.5) return true;
        }
        return false;
    }

    float reachAt(float partial) { return reach == 0 ? 0 : PoseMath.reach((10 - reach + partial) / 10f); }
    float swapAt(float partial) { return swap == 0 ? 0 : PoseMath.reach((8 - swap + partial) / 8f); }
    static boolean posable(Player p) { return ClientState.form(p.getUUID()) == com.dontmove.core.Form.HUMAN && !ClientState.bodies.containsKey(p.getUUID()); }
}
