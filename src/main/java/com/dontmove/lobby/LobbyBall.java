package com.dontmove.lobby;

import com.dontmove.api.Interactive;
import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import com.dontmove.lobby.sim.HoopSim;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/** A basketball or bowling ball. The server sweeps it through the world; clients interpolate and work out the spin. */
public final class LobbyBall extends Entity implements Interactive {
    public final LobbyItem.Kind kind;
    public final float radius;
    private final boolean heavy;
    private Vec3 vel = Vec3.ZERO;
    private boolean resting, grounded;
    private int idle, age, away;
    /** Ticks spent stopped on the lane or in its pit. */
    int lane;
    private @Nullable UUID thrower;
    private Vec3 thrownFrom = Vec3.ZERO;
    private final HoopSim.Pass pass = new HoopSim.Pass();
    // client interpolation
    private double tx, ty, tz;
    private int steps;
    public final Quaternionf spin = new Quaternionf(), spinO = new Quaternionf();

    public LobbyBall(EntityType<?> t, Level l, LobbyItem.Kind k) {
        super(t, l);
        kind = k; heavy = k == LobbyItem.Kind.BOWLING_BALL; radius = getBbWidth() / 2;
    }

    public Vec3 centre() { return position().add(0, radius, 0); }
    public Vec3 velocity() { return vel; }
    public void velocity(Vec3 v) { vel = clean(v); resting = false; idle = 0; }
    public double mass() { return heavy ? 7 : .6; }
    public @Nullable UUID thrower() { return thrower; }
    public Vec3 thrownFrom() { return thrownFrom; }
    public boolean resting() { return resting; }

    /** NaN and absurd speeds never enter the simulation. */
    private static Vec3 clean(Vec3 v) {
        double l = v.length();
        return !Double.isFinite(l) ? Vec3.ZERO : l > 2.5 ? v.scale(2.5 / l) : v;
    }

    public void rest(Vec3 home) { setPos(home); setOldPosAndRot(); vel = Vec3.ZERO; resting = true; idle = away = lane = 0; thrower = null; }
    /** Back to a free cradle, or gone so that the next restock replaces it. */
    public void sendHome() {
        if (level() instanceof ServerLevel l) for (Vec3 h : Shuttle.homes(kind)) if (Lobby.cradleFree(l, h)) { rest(h); return; }
        discard();
    }

    /** Throws a carried ball from the player's hands. charge 0 just sets it down. */
    static LobbyBall launch(ServerLevel level, ServerPlayer p, Lobby.Body body, LobbyItem.Kind k, float charge) {
        LobbyBall b = new LobbyBall(LobbyContent.type(k), level, k);
        Vec3 look = p.getLookAngle(), flat = new Vec3(look.x, 0, look.z).normalize(), dir = b.heavy ? flat.add(0, Math.max(0, look.y) * .5, 0) : lofted(p);
        Vec3 eye = p.getEyePosition(), hand = b.heavy ? p.position().add(0, .45, 0) : eye.subtract(0, .1, 0);
        // The hand position itself is swept from the body, so a ball can never start on the far side of a wall.
        AABB box = AABB.ofSize(hand, b.radius * 2, b.radius * 2, b.radius * 2);
        if (!level.noCollision(b, box)) box = AABB.ofSize(p.position().add(0, .9, 0), b.radius * 2, b.radius * 2, b.radius * 2);
        Vec3 out = Entity.collideBoundingBox(b, (b.heavy ? flat : look).scale(.6), box, level, List.of());
        box = box.move(out);
        b.setPos(box.getCenter().x, box.minY, box.getCenter().z);
        b.setOldPosAndRot();
        double speed = charge <= 0 ? .06 : b.heavy ? .22 + .55 * charge : .2 + .85 * charge;
        b.velocity(dir.scale(speed * Services.round.settings().get(com.dontmove.core.Setting.THROW_FORCE)).add(body.vel.x * .6, 0, body.vel.z * .6));
        b.thrower = p.getUUID(); b.thrownFrom = p.position();
        level.addFreshEntity(b);
        Sfx.play(level, b.position(), b.heavy ? "lobby.bowl_release" : "lobby.ball_throw", .7f, 1);
        return b;
    }

    /** Basketballs leave above the line of sight, so a shooter looks at the hoop and not at the ceiling. The lift fades toward straight up and straight down. */
    private static Vec3 lofted(ServerPlayer p) {
        float up = -p.getXRot(), lift = up >= 0 ? 34 * (1 - up / 90) : Math.max(0, 34 * (1 + up / 30));
        return Vec3.directionFromRotation(-(up + lift), p.getYRot());
    }

    @Override public void tick() {
        setOldPosAndRot();
        if (level().isClientSide) { clientTick(); return; }
        ServerLevel l = (ServerLevel) level();
        age++;
        if (!Lobby.isOpen() || !Services.station.isStation(l)) { discard(); return; }
        if (!Shuttle.INTERIOR.contains(centre())) { sendHome(); return; }
        for (Lobby.Body b : Lobby.bodies()) touch(b);
        if (resting) return;
        simulate(l);
        idle = vel.lengthSqr() < 1e-5 ? idle + 1 : 0;
        // Forgotten balls go back to the rack once nobody is near them.
        boolean near = false;
        for (Lobby.Body b : Lobby.bodies()) near |= b.pos.distanceToSqr(position()) < 9;
        away = near ? 0 : away + 1;
        if (away > 400 || idle > 200 && !near) sendHome();
    }

    private void simulate(ServerLevel l) {
        vel = clean(vel.subtract(0, heavy ? .06 : .045, 0).scale(.992));
        int n = Math.max(1, (int) Math.ceil(vel.length() / (radius * .5)));
        double e = heavy ? .18 : .76, loud = 0;
        grounded = false;
        Hoop hoop = heavy ? null : Shuttle.machine(l, Hoop.class);
        BowlingLane lane = Shuttle.machine(l, BowlingLane.class);
        StrengthBag bag = Shuttle.machine(l, StrengthBag.class);
        for (int i = 0; i < n && !isRemoved(); i++) {
            if (bag != null && getBoundingBox().expandTowards(vel.scale(1.0 / n)).intersects(bag.box()) && bag.centre().subtract(centre()).dot(new Vec3(vel.x, 0, vel.z)) > 0) { bag.struck(name(), mass() / 7, vel); vel = new Vec3(vel.x * -.4, vel.y, vel.z * -.4); }
            Vec3 d = vel.scale(1.0 / n), from = centre(), got = Entity.collideBoundingBox(this, d, getBoundingBox(), l, List.of());
            setPos(getX() + got.x, getY() + got.y, getZ() + got.z);
            double vx = vel.x, vy = vel.y, vz = vel.z;
            if (Math.abs(got.x - d.x) > 1e-7) { loud = Math.max(loud, Math.abs(vx)); vx *= -e; }
            if (Math.abs(got.z - d.z) > 1e-7) { loud = Math.max(loud, Math.abs(vz)); vz *= -e; }
            if (Math.abs(got.y - d.y) > 1e-7) {
                if (vy < 0) grounded = true;
                loud = Math.max(loud, Math.abs(vy) - .06);
                vy = Math.abs(vy) < .075 ? 0 : -vy * e;
            }
            vel = new Vec3(vx, vy, vz);
            if (hoop != null && centre().distanceToSqr(Shuttle.RIM) < 9) {
                double[] p = {centre().x - Shuttle.RIM.x, centre().y - Shuttle.RIM.y, centre().z - Shuttle.RIM.z}, v = {vel.x, vel.y, vel.z};
                double hit = HoopSim.rim(p, v, radius);
                if (hit > 0) {
                    Vec3 push = Shuttle.RIM.add(p[0], p[1], p[2]).subtract(centre()), ok = Entity.collideBoundingBox(this, push, getBoundingBox(), l, List.of());
                    setPos(getX() + ok.x, getY() + ok.y, getZ() + ok.z); vel = new Vec3(v[0], v[1], v[2]);
                    if (hit > .06) Sfx.play(l, Shuttle.RIM, "lobby.rim", (float) Math.min(1, hit * 2), 1);
                }
                Vec3 a = from.subtract(Shuttle.RIM), b = centre().subtract(Shuttle.RIM);
                if (HoopSim.sense(pass, a.x, a.y, a.z, b.x, b.y, b.z)) { hoop.score(this); vel = new Vec3(vel.x * .3, vel.y * .6, vel.z * .3); }
            }
            if (lane != null && Shuttle.PINS.contains(centre())) {
                Vec3 c = from, m = centre().subtract(from);
                double[] dv = lane.strike(this, c, m, vel);
                vel = clean(vel.add(dv[0], 0, dv[1]));
            }
        }
        if (grounded) {
            double h = Math.hypot(vel.x, vel.z), drop = heavy ? .0012 : .004, k = h < 1e-6 ? 0 : Math.max(0, h - drop) / h;
            vel = new Vec3(vel.x * k, vel.y, vel.z * k);
        }
        for (LobbyBall o : l.getEntitiesOfClass(LobbyBall.class, getBoundingBox().inflate(.3), b -> b != this)) {
            Vec3 d = o.centre().subtract(centre()); double len = d.length(), min = radius + o.radius;
            if (len >= min || len < 1e-6) continue;
            Vec3 nrm = d.scale(1 / len); double rel = vel.subtract(o.vel).dot(nrm);
            if (rel <= .01) continue;
            double j = 1.5 * rel / (1 / mass() + 1 / o.mass());
            o.velocity(o.vel.add(nrm.scale(j / o.mass()))); vel = clean(vel.subtract(nrm.scale(j / mass())));
        }
        if (loud > .05 && age > 1) Sfx.play(l, position(), heavy ? "lobby.bowl_thud" : "lobby.ball_bounce", (float) Math.min(1, loud * 1.8), 1);
    }

    private int bonk;
    /** People shove balls about; a fast bowling ball takes their legs away. */
    private void touch(Lobby.Body b) {
        if (!b.inside || b.player.isSpectator() || Services.round.isGhost(b.player.getUUID()) || age < 6 && b.player.getUUID().equals(thrower)) return;
        if (!b.box().inflate(.02).intersects(getBoundingBox()) || resting && b.vel.lengthSqr() < 1e-4) return;
        Vec3 c = b.box().getCenter(), away = new Vec3(getX() - c.x, 0, getZ() - c.z);
        if (away.lengthSqr() < 1e-6) away = new Vec3(1, 0, 0);
        away = away.normalize();
        double rel = b.vel.subtract(vel).dot(away);
        if (rel < .02) return;
        if (heavy && vel.horizontalDistance() > .45) Lobby.tumble(b, new Vec3(vel.x * .5, .28, vel.z * .5), thrower);
        else if (thrower != null && !b.player.getUUID().equals(thrower) && vel.length() > .3 && centre().y > b.box().minY + b.box().getYsize() * .78 && age > bonk) {
            bonk = age + 10;
            if (random.nextFloat() < com.dontmove.item.Curves.HEAD_KNOCKDOWN) Lobby.tumble(b, new Vec3(vel.x * .5, .16, vel.z * .5), thrower);
        }
        velocity(vel.add(away.scale(rel * (heavy ? 1 : 1.55))).add(0, heavy ? 0 : Math.min(.25, rel * .5), 0));
        if (thrower == null || rel > .1) { thrower = b.player.getUUID(); thrownFrom = b.pos; }
        if (rel > .08) Sfx.play(level(), position(), heavy ? "lobby.bowl_thud" : "lobby.ball_bounce", (float) Math.min(.8, rel * 1.6), 1.1f);
    }

    private String name() { return thrower != null && level().getPlayerByUUID(thrower) instanceof Player p ? p.getScoreboardName() : "Someone"; }

    // ------------------------------------------------------------------ client

    private void clientTick() {
        if (steps > 0) { setPos(getX() + (tx - getX()) / steps, getY() + (ty - getY()) / steps, getZ() + (tz - getZ()) / steps); steps--; }
        spinO.set(spin);
        roll(spin, getX() - xo, getZ() - zo, radius);
    }
    /** Rolls an orientation by a horizontal movement. */
    static void roll(Quaternionf q, double dx, double dz, double r) {
        double d = Math.hypot(dx, dz);
        if (d > 1e-5) q.premul(new Quaternionf().rotationAxis((float) (d / r), (float) (dz / d), 0, (float) (-dx / d))).normalize();
    }
    @Override public void lerpTo(double x, double y, double z, float yr, float xr, int s) {
        if (distanceToSqr(x, y, z) > 16) { setPos(x, y, z); setOldPosAndRot(); steps = 0; return; }
        tx = x; ty = y; tz = z; steps = 2;
    }
    @Override public double lerpTargetX() { return steps > 0 ? tx : getX(); }
    @Override public double lerpTargetY() { return steps > 0 ? ty : getY(); }
    @Override public double lerpTargetZ() { return steps > 0 ? tz : getZ(); }

    // ------------------------------------------------------------------ interaction

    @Override public Component prompt(Player player, ItemStack held, HitResult hit) { return held.isEmpty() ? Machine.text(heavy ? "take_bowling" : "take_basketball") : null; }
    @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) {
        if (!held.isEmpty() || isRemoved() || !Lobby.canPlay(p) || !Lobby.gearAllowed(p) || p.getInventory().selected > 1 || !p.getInventory().getSelected().isEmpty()) return false;
        discard();
        p.getInventory().setItem(p.getInventory().selected, LobbyItem.stack(kind));
        Sfx.play(level(), position(), "lobby.pickup", .6f, 1);
        return true;
    }
    @Override public boolean isPickable() { return true; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean hurt(DamageSource s, float a) { return false; }
    @Override protected MovementEmission getMovementEmission() { return MovementEmission.NONE; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder b) {}
    @Override protected void readAdditionalSaveData(CompoundTag t) {}
    @Override protected void addAdditionalSaveData(CompoundTag t) {}
}
