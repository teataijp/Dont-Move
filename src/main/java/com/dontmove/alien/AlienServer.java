package com.dontmove.alien;

import com.dontmove.DontMove;
import com.dontmove.alien.AlienNet.*;
import com.dontmove.alien.Creature.Hold;
import com.dontmove.api.*;
import com.dontmove.api.StationService.Vent;
import com.dontmove.core.*;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3d;
import javax.annotation.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Server authority for the creature: forms, attacks, captures, surfaces and vents. */
public final class AlienServer implements AlienService {
    public static final AlienServer INSTANCE = new AlienServer();
    private static final ResourceLocation SPEED = DontMove.id("alien_speed"), JUMP = DontMove.id("alien_jump"), STEP = DontMove.id("alien_step"), SNEAK = DontMove.id("alien_crawl");
    private static final int LISTEN_TICKS = 100, TAIL_TICKS = 20, STAGGER_TICKS = 20, MISS_TICKS = 16;
    private static final double CLAW_REACH = 2.6, GRAB_REACH = 3.3, STAB_REACH = 5, SWEEP_REACH = 4.2, LEAP = 1.25, THROW_SPEED = 1.3;

    private final Map<UUID, Creature> creatures = new ConcurrentHashMap<>();
    private final Map<UUID, Hold> holds = new ConcurrentHashMap<>();
    private int round = -1;

    private AlienServer() {}

    // ---------------------------------------------------------------- queries

    @Override public boolean isCreature(UUID id) { Creature c = creatures.get(id); return c != null && c.form == Form.CREATURE; }
    @Override public boolean isTransformed(UUID id) { Creature c = creatures.get(id); return c != null && c.form != Form.HUMAN; }
    @Override public boolean isCaptured(UUID id) { return holds.containsKey(id); }
    @Override public boolean isInVent(UUID id) { Creature c = creatures.get(id); return c != null && (c.inVent || c.path != null); }
    AlienBody.Mode mode(UUID id) { Creature c = creatures.get(id); return c == null ? AlienBody.Mode.NONE : c.mode(); }

    /** Movement packets from this player may only turn the head. */
    public boolean ownsPosition(UUID id) { Creature c = creatures.get(id); return holds.containsKey(id) || c != null && c.locked(); }
    /** Bodies in someone's grip, on a surface or in a duct are not shoved around by other entities. */
    public boolean unpushable(UUID id) { Creature c = creatures.get(id); return holds.containsKey(id) || c != null && (c.locked() || c.inVent); }

    /** Ticks of enhanced listening left; used by fixtures and diagnostics. */
    public int listening(UUID id) { Creature c = creatures.get(id); return c == null ? 0 : c.listen; }

    /** Ticks this captive has been held, or -1. */
    public int strained(UUID id) { Hold h = holds.get(id); return h == null ? -1 : h.struggle.elapsed(); }

    private static int now() { return Services.round.activeTicks(); }
    private static RoundSettings cfg() { return Services.round.settings(); }
    private static Participant part(UUID id) { return Services.round.participant(id); }

    // ---------------------------------------------------------------- tick

    void tick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        ServerLevel level = server.overworld();
        if (level == null || !Services.station.isStation(level)) return;
        if (Services.round.fading()) return;
        if (Services.round.phase() != RoundPhase.ACTIVE) { if (!creatures.isEmpty() || !holds.isEmpty()) clearAll(); return; }
        if (round != Services.round.roundId()) { clearAll(); round = Services.round.roundId(); }
        for (Participant part : Services.round.participants()) if (part.isAlien() && part.alive) {
            ServerPlayer p = server.getPlayerList().getPlayer(part.uuid);
            if (p != null) creatures.computeIfAbsent(part.uuid, Creature::new).p = p;
        }
        // releases come before anything the carrier does in the same tick
        for (Hold h : List.copyOf(holds.values())) carry(h);
        for (Creature c : List.copyOf(creatures.values())) {
            ServerPlayer p = c.p;
            if (server.getPlayerList().getPlayer(c.id) != p || !Services.round.isLiving(p)) { drop(c); continue; }
            tick(c, p);
        }
    }

    private void tick(Creature c, ServerPlayer p) {
        Participant part = part(c.id);
        int now = now();
        if (c.form != Form.HUMAN) part.add(Stat.ALIEN_TICKS, 1);
        if (c.inVent) part.add(Stat.VENT_TICKS, 1);
        int since = part.health.ticksSinceDamage();
        if (since <= 1 && c.form.creaturePool()) {
            int until = now - since + cfg().ticks(Setting.DAMAGE_LOCK);
            if (until > part.damageLockUntil + 1) { act(c, Act.HURT); sfx(p, "hurt", 1); c.timersIn = 0; }
            part.damageLockUntil = Math.max(part.damageLockUntil, until);
        }
        if (c.transition()) transition(c, p, part, now);
        if (c.listen > 0 && --c.listen == 0) act(c, Act.LISTEN_END);
        if (c.stagger > 0) c.stagger--;
        if (c.recover > 0) c.recover--;
        // a grab begun on the rim stays ready into the fall
        if (c.dropGrab > 0 && !(c.path != null && c.path.kind() == VentPath.Kind.DROP && c.pathTick < c.path.climb() + 4)) c.dropGrab--;
        if (c.correction > 0) c.correction--;
        c.stepBudget = Math.min(8, c.stepBudget + 1);
        c.driftBudget = Math.min(0.4, c.driftBudget + 0.04);
        if (c.attack != null) attack(c, p, part, now);
        if (c.tail > 0) tail(c, p);
        if (c.path != null) path(c, p);
        if (c.surface != null && !carriedOff(c, p)) hang(c, p);
        if (c.inVent && c.path == null && fellOut(p)) leaveDuct(c, p);
        pose(c, p);
        speed(c, p);
        if (--c.timersIn <= 0) timers(c, false);
        if (c.form == Form.CREATURE && p.tickCount % 97 == Math.floorMod(c.id.hashCode(), 97)) sfx(p, p.getRandom().nextInt(3) == 0 ? "skull_click" : "breath", 0.7f);
    }

    /** Someone else teleported this body since it was last placed: they win and the wall is history. */
    private boolean carriedOff(Creature c, ServerPlayer p) {
        if (c.surface == null || p.position().distanceToSqr(c.surface.feet()) < 2.25) return false;
        c.surface = null;
        Participant part = part(c.id);
        if (part != null && part.locomotion == Locomotion.SURFACE) part.locomotion = Locomotion.NORMAL;
        p.refreshDimensions();
        motion(c, true);
        return true;
    }

    /** Contact normal while attached, else null. For fixtures and diagnostics. */
    public @Nullable Vec3 attachedTo(UUID id) { Creature c = creatures.get(id); return c == null || c.surface == null ? null : new Vec3(c.surface.basis.up.x, c.surface.basis.up.y, c.surface.basis.up.z); }

    private void hang(Creature c, ServerPlayer p) {
        Vec3 f = c.surface.feet();
        p.setPos(f);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    private static boolean fellOut(ServerPlayer p) {
        double low = Double.MAX_VALUE;
        for (Vent v : Services.station.vents()) low = Math.min(low, v.grate().getY());
        return p.getY() < low - 0.5;
    }

    // ---------------------------------------------------------------- forms

    private void morphKey(Creature c, ServerPlayer p) {
        Participant part = part(c.id);
        int now = now();
        if (c.path != null || c.tail > 0 || Services.body.isRagdolled(c.id) || part.locomotion == Locomotion.PAD) { timers(c, true); return; }
        if (c.form == Form.HUMAN) {
            if (!MorphRules.canMorph(now, part.nextMorph, cfg().ticks(Setting.INITIAL_LOCK)) || !fits(c, p)) { timers(c, true); return; }
            Services.items.dropAll(p);
            Services.tasks.releaseAll(c.id);
            form(c, Form.MORPHING);
            sfx(p, "morph_start", 1);
        } else if (c.form == Form.CREATURE) {
            if (!c.idle() || c.hold != null || !MorphRules.canRevert(now, part.minStayUntil, part.attackLockUntil, part.damageLockUntil)) { timers(c, true); return; }
            if (c.surface != null) detach(c, p, true);
            form(c, Form.REVERTING);
            sfx(p, "revert", 1);
        }
    }

    /** Room for at least the crouched creature here, or within a short nudge. */
    private boolean fits(Creature c, ServerPlayer p) { return settle(p, c.inVent ? AlienBody.Mode.VENT : AlienBody.Mode.STAND) != null; }

    private static @Nullable Vec3 settle(ServerPlayer p, AlienBody.Mode m) {
        double w = m.low.width(), h = m.low.height();
        Vec3 at = p.position();
        for (double r : new double[]{0, .2, .35, .5, .7}) for (int i = 0; i < (r == 0 ? 1 : 8); i++) {
            Vec3 q = at.add(Math.cos(i * Math.PI / 4) * r, 0.001, Math.sin(i * Math.PI / 4) * r), d = q.subtract(at);
            // never through a pane or partition
            if (r > 0 && net.minecraft.world.entity.Entity.collideBoundingBox(p, new Vec3(d.x, 0, d.z), Vents.box(at.add(0, .1, 0), .5, .5), p.level(), List.of()).horizontalDistance() < r - 0.01) continue;
            if (p.level().noCollision(p, Vents.box(q, w - 2e-3, h - 2e-3))) return q;
        }
        return null;
    }

    private void transition(Creature c, ServerPlayer p, Participant part, int now) {
        int t = ++c.formTicks;
        if (c.form == Form.MORPHING) switch (t) { case 7 -> sfx(p, "morph_spine", 1); case 13 -> sfx(p, "morph_claws", 1); case 19 -> sfx(p, "morph_skull", 1); case 25 -> sfx(p, "morph_tail", 1); default -> {} }
        if (t < MorphRules.TRANSITION) return;
        if (c.form == Form.MORPHING) {
            Vec3 at = settle(p, c.inVent ? AlienBody.Mode.VENT : AlienBody.Mode.STAND);
            if (at != null && at.distanceToSqr(p.position()) > 0.01) sync(p, at);
            form(c, Form.CREATURE);
            part.minStayUntil = now + cfg().ticks(Setting.MIN_CREATURE);
        } else {
            form(c, Form.HUMAN);
            part.nextMorph = now + cfg().ticks(Setting.MORPH_COOLDOWN);
        }
        timers(c, false);
    }

    private void form(Creature c, Form f) {
        c.form = f;
        c.formTicks = 0;
        Participant part = part(c.id);
        if (part != null) part.form = f;
        pose(c, c.p);
        c.p.refreshDimensions();
        Net.level(c.p.serverLevel(), new FormMsg(c.id, (byte) f.ordinal(), (byte) 0));
        c.timersIn = 0;
    }

    @Override public void forceRevert(ServerPlayer alien) {
        Creature c = creatures.get(alien.getUUID());
        if (c == null || c.form == Form.HUMAN) return;
        interrupt(c);
        if (c.hold != null) free(c.hold, null);
        if (c.surface != null) detach(c, alien, true);
        boolean duct = c.inVent || c.path != null || c.tail > 0;
        form(c, Form.HUMAN);
        Participant part = part(c.id);
        if (part != null) part.nextMorph = now() + cfg().ticks(Setting.MORPH_COOLDOWN);
        if (duct) evacuate(c, alien);
        c.stagger = c.recover = 0;
        speed(c, alien);
        sfx(alien, "revert_forced", 1);
        timers(c, false);
    }

    @Override public void stagger(ServerPlayer alien, float severity) {
        Creature c = creatures.get(alien.getUUID());
        if (c == null || !c.form.creaturePool()) return;
        if (severity < 1) { act(c, Act.HURT); return; }
        if (c.hold != null) free(c.hold, null);
        interrupt(c);
        if (c.surface != null) detach(c, alien, true);
        c.stagger = Math.round(STAGGER_TICKS * Math.min(2, severity));
        act(c, Act.STAGGER);
        sfx(alien, "stagger", 1);
        speed(c, alien);
    }

    private void interrupt(Creature c) {
        if (c.listen > 0) { c.listen = 0; Services.noise.setListening(c.id, 0); act(c, Act.LISTEN_END); }
        if (c.attack != null) { c.attack = null; act(c, Act.CANCEL); }
        c.dropGrab = 0;
    }

    // ---------------------------------------------------------------- requests

    void ask(ServerPlayer p, AskMsg m) {
        if (m.round() != Services.round.roundId() || !Services.round.isLiving(p) || !Services.station.isStation(p.level())) return;
        Participant part = part(p.getUUID());
        if (part == null || !part.isAlien() || holds.containsKey(p.getUUID()) || m.ask() < 0 || m.ask() >= Ask.values().length) return;
        Creature c = creatures.computeIfAbsent(p.getUUID(), Creature::new);
        c.p = p;
        if (Float.isFinite(m.yaw()) && Float.isFinite(m.pitch())) { p.setYRot(Mth.wrapDegrees(m.yaw())); p.setXRot(Mth.clamp(m.pitch(), -90, 90)); p.setYHeadRot(p.getYRot()); }
        switch (Ask.values()[m.ask()]) {
            case MORPH -> morphKey(c, p);
            case VENT -> ventKey(c, p);
            case CLAW -> { if (c.hold != null) start(c, p, Attack.THROW); else start(c, p, Attack.CLAW); }
            case LUNGE -> start(c, p, Attack.LUNGE);
            case STAB -> start(c, p, Attack.STAB);
            case SWEEP -> start(c, p, Attack.SWEEP);
            case GRAB -> { if (c.path != null && c.path.kind() == VentPath.Kind.DROP) dropGrab(c, p); else start(c, p, Attack.GRAB); }
            case LISTEN -> listen(c, p);
            case SURFACE -> surfaceKey(c, p);
        }
    }

    private int cooldown(double ticks) { return (int) Math.round(ticks * cfg().get(Setting.ABILITY_COOLDOWN)); }

    private static int slot(Attack a) {
        return switch (a) { case LUNGE -> Creature.LUNGE; case GRAB -> Creature.GRAB; case STAB -> Creature.STAB; case SWEEP -> Creature.SWEEP; default -> Creature.CLAW; };
    }

    private void start(Creature c, ServerPlayer p, Attack a) {
        int now = now(), slot = slot(a);
        boolean carrying = c.hold != null;
        if (!c.idle() || carrying != (a == Attack.THROW) || c.inVent && a != Attack.CLAW || a != Attack.THROW && now < c.ready[slot]) { if (slot != Creature.CLAW) timers(c, true); return; }
        c.attack = a;
        c.attackTick = 0;
        c.struck.clear();
        if (a != Attack.THROW) c.ready[slot] = now + (a == Attack.CLAW ? a.cooldown : cooldown(a.cooldown));
        Participant part = part(c.id);
        part.attackLockUntil = now + cfg().ticks(Setting.ATTACK_LOCK);
        if (a == Attack.CLAW) c.leftClaw = !c.leftClaw;
        act(c, switch (a) { case CLAW -> c.leftClaw ? Act.CLAW_LEFT : Act.CLAW_RIGHT; case LUNGE -> Act.LUNGE; case GRAB -> Act.GRAB; case STAB -> Act.STAB; case SWEEP -> Act.SWEEP; case THROW -> Act.THROW; });
        sfx(p, switch (a) { case CLAW -> "claw_swing"; case LUNGE -> "lunge_charge"; case GRAB -> "grab_reach"; case STAB -> "stab"; case SWEEP -> "sweep"; case THROW -> "throw"; }, 1);
        timers(c, false);
    }

    private void listen(Creature c, ServerPlayer p) {
        int now = now();
        if (!c.idle() || c.hold != null || c.surface == null && !p.onGround() && p.level().noCollision(p, p.getBoundingBox().move(0, -0.1, 0)) || now < c.ready[Creature.LISTEN]) { timers(c, true); return; }
        c.listen = LISTEN_TICKS;
        c.ready[Creature.LISTEN] = now + LISTEN_TICKS + cooldown(cfg().ticks(Setting.LISTEN_COOLDOWN));
        Services.noise.setListening(c.id, LISTEN_TICKS);
        act(c, Act.LISTEN);
        sfx(p, "listen", 0.8f);
        timers(c, false);
    }

    // ---------------------------------------------------------------- attacks

    private void attack(Creature c, ServerPlayer p, Participant part, int now) {
        Attack a = c.attack;
        int t = ++c.attackTick;
        boolean window = t >= a.from && t <= a.to;
        switch (a) {
            case CLAW -> { if (window) sweepHits(c, p, a, CLAW_REACH, 0.35, 0.12); }
            case LUNGE -> {
                if (t == a.from - 1) leap(c, p);
                if (window && c.struck.isEmpty()) sweepHits(c, p, a, 1.5, 0.2, 0.45);
                if (t == a.to + 1 && c.struck.isEmpty()) { c.recover = MISS_TICKS; act(c, Act.RECOVER); sfx(p, "lunge_miss", 1); }
            }
            case GRAB -> { if (window && c.hold == null) { ServerPlayer v = best(c, p, GRAB_REACH, 0.5); if (v != null) { capture(c, p, v); return; } } }
            case STAB -> { if (window && c.struck.isEmpty()) stab(c, p, a); }
            case SWEEP -> { if (window) tailSweep(c, p, a, t); }
            case THROW -> { if (t == a.from) hurl(c, p); }
        }
        if (t >= a.ticks) c.attack = null;
    }

    private void leap(Creature c, ServerPlayer p) {
        Vec3 v = p.getLookAngle().scale(LEAP);
        if (c.surface != null) detach(c, p, true);
        else if (v.y < 0.2) v = new Vec3(v.x, Math.max(v.y, p.onGround() ? 0.2 : v.y), v.z);
        p.setDeltaMovement(v);
        p.hurtMarked = true;
        sfx(p, "lunge_leap", 1);
    }

    static Vec3 middle(ServerPlayer p) { return p.getBoundingBox().getCenter(); }

    private boolean sees(ServerPlayer p, Vec3 from, Vec3 to) {
        return p.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    private static Vec3 nearest(AABB b, Vec3 q) { return new Vec3(Mth.clamp(q.x, b.minX, b.maxX), Mth.clamp(q.y, b.minY, b.maxY), Mth.clamp(q.z, b.minZ, b.maxZ)); }

    private boolean reachable(ServerPlayer p, ServerPlayer v, double reach, double cone) {
        if (v == p || !Services.round.isLiving(v)) return false;
        Vec3 o = middle(p), t = nearest(v.getBoundingBox(), o), d = t.subtract(o);
        if (d.lengthSqr() > (reach + p.getBbWidth() / 2) * (reach + p.getBbWidth() / 2)) return false;
        Vec3 dir = middle(v).subtract(o);
        Vec3 look = p.getLookAngle();
        // aiming level with the horizon still covers someone standing at the creature's feet
        double flat = Math.hypot(dir.x, dir.z), lf = Math.hypot(look.x, look.z);
        double cos = dir.lengthSqr() < 0.3 ? 1 : Math.max(dir.normalize().dot(look), flat < 0.2 || lf < 0.2 ? -1 : (dir.x * look.x + dir.z * look.z) / (flat * lf) - Math.abs(Math.asin(Mth.clamp(dir.normalize().y - look.y, -1, 1))) * 0.35);
        return cos >= cone && (sees(p, o, middle(v)) || sees(p, o, v.getEyePosition()));
    }

    private void sweepHits(Creature c, ServerPlayer p, Attack a, double reach, double cone, double push) {
        for (ServerPlayer v : p.serverLevel().players()) {
            if (c.struck.contains(v.getUUID()) || !reachable(p, v, reach, cone)) continue;
            c.struck.add(v.getUUID());
            Vec3 d = middle(v).subtract(middle(p)).normalize();
            hit(c, p, v, a, new Vec3(d.x * push, 0.06, d.z * push), a == Attack.CLAW ? "claw_hit" : "lunge_hit");
            if (a == Attack.LUNGE) { p.setDeltaMovement(p.getDeltaMovement().scale(0.2)); p.hurtMarked = true; return; }
        }
    }

    private boolean hit(Creature c, ServerPlayer p, ServerPlayer v, Attack a, Vec3 impulse, String sound) {
        boolean ok = Services.health.hurt(v, new Hit((float) (a.hp * cfg().get(Setting.ALIEN_DAMAGE)), a.kind, c.id, impulse, false));
        sfx(v, sound, 1);
        return ok;
    }

    private @Nullable ServerPlayer best(Creature c, ServerPlayer p, double reach, double cone) {
        ServerPlayer best = null;
        for (ServerPlayer v : p.serverLevel().players())
            if (reachable(p, v, reach, cone) && grabbable(v) && (best == null || v.distanceToSqr(p) < best.distanceToSqr(p))) best = v;
        return best;
    }

    /** One free person in human form. Being an alien in disguise protects nobody. */
    private boolean grabbable(ServerPlayer v) {
        Creature o = creatures.get(v.getUUID());
        return Services.round.isLiving(v) && !holds.containsKey(v.getUUID()) && (o == null || o.form == Form.HUMAN && o.path == null && !o.inVent);
    }

    private void stab(Creature c, ServerPlayer p, Attack a) {
        Vec3 o = p.getEyePosition(), look = p.getLookAngle(), end = o.add(look.scale(STAB_REACH));
        HitResult wall = p.level().clip(new ClipContext(o, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double max = wall.getType() == HitResult.Type.MISS ? STAB_REACH : wall.getLocation().distanceTo(o);
        ServerPlayer best = null;
        double bd = max;
        for (ServerPlayer v : p.serverLevel().players()) {
            if (v == p || !Services.round.isLiving(v)) continue;
            AABB b = v.getBoundingBox().inflate(0.35);
            double d = b.contains(o) ? 0 : b.clip(o, end).map(h -> h.distanceTo(o)).orElse(99.0);
            if (d <= bd) { bd = d; best = v; }
        }
        if (best == null) return;
        c.struck.add(best.getUUID());
        hit(c, p, best, a, look.scale(0.25), "stab_hit");
    }

    /** The tail travels a full turn during the window, starting behind the creature. */
    private void tailSweep(Creature c, ServerPlayer p, Attack a, int t) {
        double span = 360.0 / (a.to - a.from + 1), end = (t - a.from + 1) * span;
        for (ServerPlayer v : p.serverLevel().players()) {
            if (v == p || c.struck.contains(v.getUUID()) || !Services.round.isLiving(v)) continue;
            Vec3 o = middle(p), d = middle(v).subtract(o);
            double flat = Math.hypot(d.x, d.z);
            if (flat - v.getBbWidth() / 2 > SWEEP_REACH || v.getY() > p.getY() + 1.7 || v.getBoundingBox().maxY < p.getY() - 0.4) continue;
            double at = Mth.positiveModulo(Math.toDegrees(Math.atan2(-d.x, d.z)) - p.getYRot() - 180, 360);
            if (at >= end || !sees(p, o, middle(v))) continue;
            c.struck.add(v.getUUID());
            Vec3 out = flat < 0.05 ? Vec3.ZERO : new Vec3(d.x / flat, 0, d.z / flat), push = new Vec3(out.x * 0.75, 0.38, out.z * 0.75);
            hit(c, p, v, a, push, "sweep_hit");
            if (Services.round.isLiving(v) && !isTransformed(v.getUUID()) && !holds.containsKey(v.getUUID())) Services.body.ragdoll(v, RagdollCause.KNOCKDOWN, push, 10, c.id);
        }
    }

    // ---------------------------------------------------------------- captures

    private void capture(Creature c, ServerPlayer p, ServerPlayer v) {
        UUID id = v.getUUID();
        if (Services.body.isRagdolled(id)) Services.body.clear(id);
        Services.tasks.releaseAll(id);
        if (c.surface != null) detach(c, p, true);
        c.attack = null;
        c.dropGrab = 0;
        Hold h = c.hold = new Hold(c, v);
        holds.put(id, h);
        Participant a = part(c.id), b = part(id);
        a.victim = id; a.locomotion = Locomotion.CARRYING; a.add(Stat.GRABS, 1);
        b.capturedBy = c.id; b.locomotion = Locomotion.CAPTURED;
        v.setShiftKeyDown(false);
        v.setSprinting(false);
        Net.level(p.serverLevel(), new CaptureMsg(id, c.id));
        sfx(v, "grab_catch", 1);
        bind(h);
        timers(c, false);
    }

    private void bind(Hold h) {
        Creature c = h.by;
        ServerPlayer v = h.victim;
        Vec3 at = Grip.feet(c.p, c.p.position(), c.p.getYHeadRot(), c.attack == Attack.THROW ? c.attackTick : -1);
        v.setPos(at);
        v.setDeltaMovement(Vec3.ZERO);
        v.resetFallDistance();
        v.serverLevel().getChunkSource().move(v);
    }

    private void carry(Hold h) {
        ServerPlayer v = h.victim;
        if (h.by.hold != h || h.by.form != Form.CREATURE || !Services.round.isLiving(v) || !Services.round.isLiving(h.by.p) || v.hasDisconnected() || h.by.p.hasDisconnected()) { free(h, null); return; }
        if (h.struggle.tick()) {
            free(h, null);
            h.by.attack = null;
            h.by.stagger = 12;
            act(h.by, Act.STAGGER);
            sfx(v, "escape", 1);
            return;
        }
        bind(h);
        MeterMsg m = new MeterMsg((short) h.struggle.progress(), (byte) h.struggle.last());
        Net.to(v, m);
        Net.to(h.by.p, m);
    }

    void strain(ServerPlayer p, StrainMsg m) {
        Hold h = holds.get(p.getUUID());
        if (h == null || m.round() != Services.round.roundId() || !Services.round.isLiving(p)) return;
        if (h.struggle.edge(m.side())) sfx(p, "struggle", 0.6f);
    }

    private void hurl(Creature c, ServerPlayer p) {
        Hold h = c.hold;
        if (h == null) { c.attack = null; return; }
        Vec3 v = p.getLookAngle().scale(THROW_SPEED * cfg().get(Setting.THROW_FORCE)).add(0, 0.12, 0);
        free(h, v);
        Participant part = part(c.id);
        if (part != null) part.add(Stat.THROWS, 1);
    }

    /** The only way a pair ends. Idempotent, clears both sides, then hands the victim back or into flight. */
    private void free(Hold h, @Nullable Vec3 thrown) {
        ServerPlayer v = h.victim;
        if (!holds.remove(v.getUUID(), h)) return;
        if (h.by.hold == h) h.by.hold = null;
        Participant a = part(h.by.id), b = part(v.getUUID());
        if (a != null) { a.victim = null; if (a.locomotion == Locomotion.CARRYING) a.locomotion = Locomotion.NORMAL; }
        if (b != null) { b.capturedBy = null; if (b.locomotion == Locomotion.CAPTURED) b.locomotion = Locomotion.NORMAL; }
        Net.level(v.serverLevel(), new CaptureMsg(v.getUUID(), AlienNet.NOBODY));
        h.by.timersIn = 0;
        if (v.hasDisconnected() || !Services.round.isLiving(v)) return;
        Vec3 at = v.position();
        if (!v.level().noCollision(v, Vents.box(at, 0.598, 1.798))) at = h.by.p.position();
        sync(v, at);
        if (thrown != null && !Services.body.ragdoll(v, RagdollCause.THROWN, thrown, 0, h.by.id)) { v.setDeltaMovement(thrown); v.hurtMarked = true; }
    }

    @Override public void release(UUID either) {
        Hold h = holds.get(either);
        if (h != null) free(h, null);
        Creature c = creatures.get(either);
        if (c == null) return;
        if (c.hold != null) free(c.hold, null);
        Participant part = part(either);
        if (part != null && part.alive && !part.health.dead()) return;
        // called at the moment of death: the body must not be left inside a duct or stuck to a ceiling
        if (c.surface != null) detach(c, c.p, true);
        if (c.inVent || c.path != null || c.tail > 0) evacuate(c, c.p);
    }

    // ---------------------------------------------------------------- surfaces

    private void surfaceKey(Creature c, ServerPlayer p) {
        if (c.surface != null) { if (c.idle()) detach(c, p, false); return; }
        if (!c.idle() || c.hold != null || c.inVent) return;
        SurfaceMover s = SurfaceMover.attach(p);
        if (s == null) return;
        c.surface = s;
        c.stepBudget = 2;
        part(c.id).locomotion = Locomotion.SURFACE;
        p.setSprinting(false);
        p.refreshDimensions();
        hang(c, p);
        motion(c, true);
        sfx(p, "attach", 1);
    }

    /** Leaves the surface. The owner is resynchronised because their packets were not steering the position. */
    private void detach(Creature c, ServerPlayer p, boolean forced) {
        SurfaceMover s = c.surface;
        if (s == null) return;
        c.surface = null;
        Participant part = part(c.id);
        if (part != null && part.locomotion == Locomotion.SURFACE) part.locomotion = Locomotion.NORMAL;
        p.refreshDimensions();
        motion(c, true, s.feet());
        sync(p, s.feet());
        Vector3d n = s.basis.up;
        p.setDeltaMovement(forced ? Vec3.ZERO : new Vec3(n.x * 0.22, n.y * 0.12, n.z * 0.22));
        p.hurtMarked = true;
        p.resetFallDistance();
    }

    void step(ServerPlayer p, StepMsg m) {
        Creature c = creatures.get(p.getUUID());
        if (c == null || c.surface == null || m.round() != Services.round.roundId() || !Services.round.isLiving(p) || carriedOff(c, p)) return;
        SurfaceMover s = c.surface;
        Vector3d h = new Vector3d(m.hx(), m.hy(), m.hz());
        if (!h.isFinite() || !Float.isFinite(m.f()) || !Float.isFinite(m.s()) || !Double.isFinite(m.claim().lengthSqr()) || c.stepBudget < 1) return;
        c.stepBudget--;
        s.basis.setHeading(h);
        boolean still = c.listen > 0 || c.stagger > 0 || c.recover > 0 || c.transition();
        double speed = (m.run() ? SurfaceMover.RUN : SurfaceMover.WALK) * (c.attack != null ? c.attack.slow : 1);
        SurfaceMover.Result r = s.step(p, still ? 0 : Mth.clamp(m.f(), -1, 1), still ? 0 : Mth.clamp(m.s(), -1, 1), speed);
        if (r != SurfaceMover.Result.OK) {
            // both sides reach this from the same inputs, so the owner is already walking normally
            c.surface = null;
            Participant part = part(c.id);
            if (part != null && part.locomotion == Locomotion.SURFACE) part.locomotion = Locomotion.NORMAL;
            p.setPos(s.feet());
            p.refreshDimensions();
            p.resetFallDistance();
            motion(c, false, s.feet());
            if (m.claim().distanceTo(s.feet()) > 0.5) sync(p, s.feet());
            return;
        }
        double drift = m.claim().distanceTo(s.feet());
        if (drift > 1e-4) {
            Vec3 d = m.claim().subtract(s.feet());
            if (drift <= c.driftBudget && SurfaceMover.free(p, m.claim()) && net.minecraft.world.entity.Entity.collideBoundingBox(p, d, Vents.box(s.feet(), 1.198, 1.198), p.level(), List.of()).distanceToSqr(d) < 1e-6) {
                c.driftBudget -= drift;
                s.c.add(d.x, d.y, d.z);
            } else if (drift > 0.3 && c.correction == 0) { c.correction = 5; hang(c, p); motion(c, true); return; }
        }
        hang(c, p);
        p.serverLevel().getChunkSource().move(p);
        motion(c, false);
    }

    private void motion(Creature c, boolean snap) { motion(c, snap, c.surface != null ? c.surface.feet() : c.p.position()); }

    private void motion(Creature c, boolean snap, Vec3 at) {
        MotionMsg m = motionOf(c, snap, at);
        Net.level(c.p.serverLevel(), m);
    }

    private static MotionMsg motionOf(Creature c, boolean snap, Vec3 at) {
        SurfaceBasis b = c.surface != null ? c.surface.basis : SurfaceBasis.floor(c.p.getYRot());
        return MotionMsg.of(c.id, c.surface != null ? 1 : c.inVent ? 2 : 0, at, b.up, b.fwd, snap);
    }

    // ---------------------------------------------------------------- vents

    private void ventKey(Creature c, ServerPlayer p) {
        Participant part = part(c.id);
        if (c.hold != null || c.path != null || c.tail > 0 || c.transition() || c.form == Form.CREATURE && !c.idle() || Services.body.isRagdolled(c.id) || part.locomotion == Locomotion.PAD) { timers(c, true); return; }
        boolean creature = c.form == Form.CREATURE;
        if (!c.inVent) {
            Vent v = Vents.above(p);
            Vec3 to = v == null ? null : Vents.duct(p, v);
            if (to == null || busy(c, v.index())) { timers(c, true); return; }
            if (c.surface != null) detach(c, p, true);
            Services.tasks.releaseAll(c.id);
            part.locomotion = Locomotion.VENT;
            travel(c, p, VentPath.enter(v.index(), v.grate(), p.position(), to, Vents.heading(p, v), creature));
            sfx(p, "vent_enter", 1);
            return;
        }
        Vent v = Vents.below(p);
        if (v == null || busy(c, v.index())) { timers(c, true); return; }
        if (creature) {
            if (dropTo(p, v) == null) { timers(c, true); return; }
            c.tail = TAIL_TICKS;
            c.tailVent = v.index();
            Vents.louvres(p.level(), v, true);
            c.exitYaw = Vents.heading(p, v);
            Net.level(p.serverLevel(), new PathMsg(c.id, VentPath.tail(v.index(), v.grate(), p.position(), c.exitYaw, TAIL_TICKS)));
            act(c, Act.TAIL_OUT);
            Sfx.play(p.level(), v.grate().getBottomCenter().add(0, -.2, 0), "alien.tail_drop", 1, 1);
        } else {
            Vec3 to = Vents.landing(p, v, 0.6, 1.8);
            if (to == null) to = v.exit();
            travel(c, p, VentPath.leave(v.index(), v.grate(), p.position(), to, Vents.heading(p, v), false));
            sfx(p, "vent_exit", 1);
        }
    }

    private static @Nullable Vec3 dropTo(ServerPlayer p, Vent v) {
        Vec3 to = Vents.landing(p, v, 1.2, 2.9);
        return to != null ? to : Vents.landing(p, v, 1.2, 1.25);
    }

    /** One body at a time per grate; the ducts themselves are shared. */
    private boolean busy(Creature me, int vent) {
        for (Creature o : creatures.values()) if (o != me && (o.path != null && o.path.vent() == vent || o.tail > 0 && o.tailVent == vent)) return true;
        return false;
    }

    private void travel(Creature c, ServerPlayer p, VentPath path) {
        c.path = path;
        c.pathTick = 0;
        Vents.louvres(p.level(), Vents.byIndex(path.vent()), true);
        pose(c, p);
        p.refreshDimensions();
        Net.level(p.serverLevel(), new PathMsg(c.id, path));
    }

    private void tail(Creature c, ServerPlayer p) {
        p.setDeltaMovement(Vec3.ZERO);
        if (--c.tail > 0) return;
        Vent v = Vents.byIndex(c.tailVent);
        c.tailVent = -1;
        Vec3 to = v == null ? null : dropTo(p, v);
        if (to == null) { Vents.louvres(p.level(), v, false); act(c, Act.CANCEL); motion(c, true); return; }
        travel(c, p, VentPath.leave(v.index(), v.grate(), p.position(), to, c.exitYaw, true));
        sfx(p, "vent_exit", 1);
    }

    private void path(Creature c, ServerPlayer p) {
        VentPath path = c.path;
        AABB was = p.getBoundingBox();
        Vec3 at = path.at(++c.pathTick);
        p.refreshDimensions();
        p.setPos(at);
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        p.serverLevel().getChunkSource().move(p);
        if (path.kind() == VentPath.Kind.DROP && c.dropGrab > 0 && c.hold == null) {
            // the claws must really pass the victim: the swept body plus a hand's width, no aim assistance
            AABB swept = (c.pathTick == 1 ? p.getBoundingBox() : was.minmax(p.getBoundingBox())).inflate(0.35, 0, 0.35);
            for (ServerPlayer v : p.serverLevel().players()) if (v != p && grabbable(v) && swept.intersects(v.getBoundingBox()) && sees(p, middle(p), middle(v))) { capture(c, p, v); break; }
        }
        if (c.pathTick < path.ticks()) return;
        c.path = null;
        Vents.louvres(p.level(), Vents.byIndex(path.vent()), false);
        c.inVent = path.kind() == VentPath.Kind.ENTER;
        Participant part = part(c.id);
        if (part != null && part.locomotion != Locomotion.CARRYING) part.locomotion = c.inVent ? Locomotion.VENT : Locomotion.NORMAL;
        pose(c, p);
        p.refreshDimensions();
        motion(c, true);
        sync(p, at);
        if (path.kind() == VentPath.Kind.DROP) { act(c, Act.LAND); sfx(p, "land", 1); c.recover = c.hold == null ? 6 : 0; }
        timers(c, false);
    }

    private void dropGrab(Creature c, ServerPlayer p) {
        int now = now();
        if (c.hold != null || c.dropGrab > 0 || now < c.ready[Creature.GRAB]) { timers(c, true); return; }
        c.ready[Creature.GRAB] = now + cooldown(Attack.GRAB.cooldown);
        c.dropGrab = 10;
        part(c.id).attackLockUntil = now + cfg().ticks(Setting.ATTACK_LOCK);
        act(c, Act.GRAB);
        sfx(p, "grab_reach", 1);
        timers(c, false);
    }

    private void leaveDuct(Creature c, ServerPlayer p) {
        c.inVent = false;
        Participant part = part(c.id);
        if (part != null && part.locomotion == Locomotion.VENT) part.locomotion = Locomotion.NORMAL;
        pose(c, p);
        p.refreshDimensions();
        motion(c, false);
    }

    private static void shut(Creature c, ServerPlayer p) {
        if (c.path != null) Vents.louvres(p.level(), Vents.byIndex(c.path.vent()), false);
        if (c.tail > 0) Vents.louvres(p.level(), Vents.byIndex(c.tailVent), false);
    }

    /** Puts an involuntary human beneath the nearest opening. */
    private void evacuate(Creature c, ServerPlayer p) {
        Vent v = c.path != null ? Vents.byIndex(c.path.vent()) : Vents.nearest(p);
        shut(c, p);
        c.path = null;
        c.tail = 0;
        c.tailVent = -1;
        act(c, Act.CANCEL);
        leaveDuct(c, p);
        if (v != null && !p.hasDisconnected()) sync(p, v.exit());
        else if (v != null) p.setPos(v.exit());
    }

    // ---------------------------------------------------------------- upkeep

    /** Human aliens lie flat in ducts and are upright on the way through a grate, whatever the space around them. Only a pose this module forced is ever cleared. */
    private void pose(Creature c, ServerPlayer p) {
        Pose want = c.form.creaturePool() ? null : c.path != null ? Pose.STANDING : c.inVent ? Pose.SWIMMING : null;
        if (want != c.forcedPose) { c.forcedPose = want; p.setForcedPose(want); if (want != null) p.setPose(want); }
    }

    private void speed(Creature c, ServerPlayer p) {
        double v = c.listen > 0 || c.path != null || c.tail > 0 ? -1 : c.transition() ? -0.92 : c.stagger > 0 || c.recover > 0 ? -0.75
                : c.attack != null && c.form == Form.CREATURE ? c.attack.slow * 1.3 - 1 : c.hold != null ? -0.1 : c.form == Form.CREATURE ? 0.3 : 0;
        if (v == c.speedMod) return;
        c.speedMod = v;
        boolean beast = c.form.creaturePool();
        modify(p, Attributes.MOVEMENT_SPEED, SPEED, v, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(p, Attributes.JUMP_STRENGTH, JUMP, v < -0.5 || c.inVent ? -1 : beast ? 0.2 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        modify(p, Attributes.STEP_HEIGHT, STEP, beast ? 0.5 : 0, AttributeModifier.Operation.ADD_VALUE);
        modify(p, Attributes.SNEAKING_SPEED, SNEAK, beast || c.inVent ? 0.35 : 0, AttributeModifier.Operation.ADD_VALUE);
    }

    private static void modify(ServerPlayer p, Holder<Attribute> a, ResourceLocation id, double v, AttributeModifier.Operation op) {
        AttributeInstance i = p.getAttribute(a);
        if (i == null) return;
        if (v == 0) i.removeModifier(id); else i.addOrUpdateTransientModifier(new AttributeModifier(id, v, op));
    }

    private void timers(Creature c, boolean denied) {
        c.timersIn = 20;
        Participant part = part(c.id);
        if (part == null) return;
        int now = now();
        int[] left = new int[6];
        for (int i = 0; i < 5; i++) left[i] = Math.max(0, c.ready[i] - now);
        left[5] = Math.max(0, (c.form == Form.HUMAN ? MorphRules.morphAt(part.nextMorph, cfg().ticks(Setting.INITIAL_LOCK))
                : MorphRules.revertAt(part.minStayUntil, part.attackLockUntil, part.damageLockUntil)) - now);
        Net.to(c.p, new TimersMsg(left, denied));
    }

    /** Moves the client as well, without touching where it looks. */
    private static void sync(ServerPlayer p, Vec3 at) { p.connection.teleport(at.x, at.y, at.z, p.getYRot(), p.getXRot(), EnumSet.of(RelativeMovement.X_ROT, RelativeMovement.Y_ROT)); }

    private static void act(Creature c, Act a) { Net.level(c.p.serverLevel(), new ActMsg(c.id, (byte) a.ordinal())); }
    private static void sfx(ServerPlayer p, String name, float volume) { Sfx.play(p.level(), p.position().add(0, 1, 0), "alien." + name, volume, 0.94f + p.getRandom().nextFloat() * 0.12f); }

    /** Forgets a creature that died, left or whose round ended, leaving a plain human behind. */
    private void drop(Creature c) {
        ServerPlayer p = c.p;
        if (c.hold != null) free(c.hold, null);
        if (c.listen > 0) Services.noise.setListening(c.id, 0);
        c.listen = 0;
        c.attack = null;
        c.stagger = c.recover = 0;
        // someone who already died has been handed to the round module; only the state is cleared, never their position
        boolean here = Services.round.phase() != RoundPhase.ACTIVE || Services.round.isLiving(p);
        if (c.surface != null) { if (here) detach(c, p, true); else { c.surface = null; motion(c, false); } }
        if (c.inVent || c.path != null || c.tail > 0) { if (here) evacuate(c, p); else { shut(c, p); c.path = null; c.tail = 0; act(c, Act.CANCEL); leaveDuct(c, p); } }
        if (c.form != Form.HUMAN) form(c, Form.HUMAN);
        creatures.remove(c.id, c);
        pose(c, p);
        speed(c, p);
        p.refreshDimensions();
    }

    @Override public void clearAll() {
        for (Hold h : List.copyOf(holds.values())) free(h, null);
        for (Creature c : List.copyOf(creatures.values())) drop(c);
    }

    void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Hold h = holds.get(p.getUUID());
        if (h != null) free(h, null);
        Creature c = creatures.get(p.getUUID());
        if (c != null) drop(c);
    }

    /** The next world of this session may well reuse the same round id. */
    void stopped(net.neoforged.neoforge.event.server.ServerStoppedEvent e) { holds.clear(); creatures.clear(); round = -1; }
    void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !Services.station.isStation(p.level())) return;
        for (Creature c : creatures.values()) {
            if (c.form != Form.HUMAN) Net.to(p, new FormMsg(c.id, (byte) c.form.ordinal(), (byte) c.formTicks));
            if (c.surface != null) Net.to(p, motionOf(c, false, c.p.position()));
        }
        for (Hold h : holds.values()) Net.to(p, new CaptureMsg(h.victim.getUUID(), h.by.id));
    }

    /** Developer command: skips the timers, keeps every other rule. */
    public boolean dev(ServerPlayer p, boolean on) {
        Participant part = part(p.getUUID());
        Creature c = creatures.get(p.getUUID());
        if (part == null || c == null || !Services.round.isLiving(p) || on != (c.form == Form.HUMAN)) return false;
        if (on) { form(c, Form.MORPHING); Services.items.dropAll(p); Services.tasks.releaseAll(c.id); } else if (c.idle() && c.hold == null) form(c, Form.REVERTING);
        return true;
    }
}
