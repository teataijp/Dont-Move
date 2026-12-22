package com.dontmove.item;

import com.dontmove.api.Hit;
import com.dontmove.api.Net;
import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import com.dontmove.core.DamageKind;
import com.dontmove.core.Form;
import com.dontmove.core.Locomotion;
import com.dontmove.core.NoiseKind;
import com.dontmove.core.RagdollCause;
import com.dontmove.core.RoundPhase;
import com.dontmove.core.Setting;
import com.dontmove.core.Stat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;
import org.joml.Vector3d;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Server authority over what each player does with the item in their hand: attacks, uses, aiming, dropping and throwing. */
final class Hands {
    private Hands() {}

    private static final class Hold {
        int serial = -1, equip, charge = -1, eat = -1, swing = -1, scan = -1, budget, ammoSent = -2, spray;
        boolean spraying, aiming;
        /** Earliest next action per item instance, so swapping never shortens a cadence. */
        final Map<Integer, Integer> ready = new HashMap<>();
        float yaw, pitch;
    }
    /** Tasered creatures revert first; the lock starts on the first tick their human body accepts it. */
    private record Shock(ServerPlayer target, Vec3 push, @Nullable UUID by, int until) {}

    private static final Map<UUID, Hold> HOLDS = new HashMap<>();
    private static final Map<UUID, Shock> SHOCKS = new LinkedHashMap<>();
    private static int now;

    static void reset() { HOLDS.clear(); SHOCKS.clear(); Phones.clear(); }
    static void forget(UUID id) { HOLDS.remove(id); SHOCKS.remove(id); }
    private static Hold hold(ServerPlayer p) { return HOLDS.computeIfAbsent(p.getUUID(), k -> new Hold()); }

    /** The gate for every request: right phase, alive, human, upright, free hands. */
    static boolean free(ServerPlayer p) {
        if (!Services.station.isStation(p.level()) || p.isSpectator() || !p.isAlive() || p.getInventory().selected > 1) return false;
        RoundPhase ph = Services.round.phase();
        if (ph == RoundPhase.ACTIVE) {
            Participant q = Services.round.participant(p.getUUID());
            if (!Services.round.isLiving(p) || q != null && (q.locomotion != Locomotion.NORMAL || q.form != Form.HUMAN)) return false;
        } else if (ph != RoundPhase.LOBBY) return false;
        UUID id = p.getUUID();
        return !Services.body.isRagdolled(id) && !Services.alien.isTransformed(id) && !Services.alien.isCaptured(id) && !Services.alien.isInVent(id);
    }

    static void receive(ServerPlayer p, ItemNet.Action a) {
        Hold h = hold(p);
        if (++h.budget > 16 || a.round() != Services.round.roundId() || a.slot() != p.getInventory().selected || !Float.isFinite(a.yaw()) || !Float.isFinite(a.pitch())) return;
        if (!free(p)) { h.charge = -1; h.spraying = false; return; }
        // the click's own view direction: movement packets of the same frame may arrive a moment later
        h.yaw = a.yaw(); h.pitch = Math.max(-90, Math.min(90, a.pitch()));
        ItemStack s = p.getInventory().getSelected(); PropDef d = PropItem.body(s);
        if (d == null || PropItem.def(s) == null && a.req() != ItemNet.Req.DOWN && a.req().ordinal() < ItemNet.Req.CHARGE_ON.ordinal()) return;
        sync(p, h, s);
        switch (a.req()) {
            case DOWN -> primary(p, h, s, d);
            case UP -> { if (h.spraying) stopSpray(p, h, d); if (h.eat >= 0) { h.eat = -1; anim(p, ItemNet.Act.EAT_STOP, d); } }
            case AIM_ON -> { if (d.gun() && !h.aiming) { h.aiming = true; anim(p, ItemNet.Act.AIM_ON, d); Sfx.playExcept(p, p, "weapon.aim", .4f, 1); } }
            case AIM_OFF -> { if (h.aiming) { h.aiming = false; anim(p, ItemNet.Act.AIM_OFF, d); } }
            case CHARGE_ON -> { if (h.charge < 0) { h.charge = now; } }
            case CHARGE_OFF -> cancelCharge(p, h, d);
            case DROP -> { h.charge = -1; release(p, h, d, 0); }
            case THROW -> { int t = h.charge < 0 ? 0 : now - h.charge; h.charge = -1; release(p, h, d, Curves.power(t + 1)); }
            case INSPECT -> { if (h.swing < 0 && h.eat < 0) anim(p, ItemNet.Act.INSPECT, d); }
        }
    }

    private static void cancelCharge(ServerPlayer p, Hold h, PropDef d) { if (h.charge >= 0) { h.charge = -1; anim(p, ItemNet.Act.CHARGE_OFF, d); } }

    private static void anim(ServerPlayer p, ItemNet.Act act, PropDef d) { Net.tracking(p, new ItemNet.Anim(p.getId(), act, d.index)); }

    /** Notices a changed selection and cancels everything the previous item was doing. */
    private static void sync(ServerPlayer p, Hold h, ItemStack s) {
        int serial = PropItem.def(s) == null ? -1 : PropItem.serial(s);
        if (serial == h.serial) return;
        if (h.spraying) stopSpray(p, h, Props.get("extinguisher"));
        h.serial = serial; h.equip = now + 5; h.charge = -1; h.eat = -1; h.swing = -1; h.scan = -1; h.aiming = false;
        if (h.ready.size() > 24) h.ready.values().removeIf(t -> t < now);
    }

    static void tick(MinecraftServer server) {
        now++;
        for (ServerLevel l : server.getAllLevels()) {
            if (!Services.station.isStation(l) || l.players().isEmpty()) continue;
            HitShapes.record(l.players());
            for (ServerPlayer p : java.util.List.copyOf(l.players())) tick(l, p);
        }
        for (Iterator<Shock> i = SHOCKS.values().iterator(); i.hasNext(); ) {
            Shock s = i.next();
            if (s.target.hasDisconnected() || !HitShapes.target(s.target) || now > s.until || Services.body.ragdoll(s.target, RagdollCause.TASER, s.push, 60, s.by)) i.remove();
        }
    }

    private static void tick(ServerLevel l, ServerPlayer p) {
        Hold h = hold(p);
        h.budget = 0;
        Inventory inv = p.getInventory();
        ItemStack s = inv.selected <= 1 ? inv.getSelected() : ItemStack.EMPTY; PropDef d = PropItem.def(s);
        sync(p, h, s);
        int ammo = d != null && d.gun() ? PropItem.secret(s).ammo() : -1;
        if (ammo != h.ammoSent) { h.ammoSent = ammo; Net.to(p, new ItemNet.Ammo(ammo)); }
        kick(l, p);
        for (int i = 0; i < 2; i++) { ItemStack o = inv.getItem(i); PropDef od = PropItem.def(o); if (od != null && od.use.equals("phone") && Phones.active(PropItem.serial(o))) { if (i == inv.selected) Phones.tick(l, PropItem.serial(o), hand(p, p.getYRot(), p.getXRot()), p); else Phones.stop(PropItem.serial(o)); } }
        if (d == null) { // job components swing like any harmless prop
            PropDef c = PropItem.body(s);
            if (h.swing >= 0 && now >= h.swing) { h.swing = -1; if (c != null && free(p)) land(l, p, c); }
            return;
        }
        if (!free(p)) { if (h.spraying) stopSpray(p, h, d); h.charge = h.eat = h.swing = h.scan = -1; h.aiming = false; return; }
        if (h.charge >= 0 && now - h.charge == Curves.CHARGE_MIN) anim(p, ItemNet.Act.CHARGE_ON, d);
        if (h.swing >= 0 && now >= h.swing) { h.swing = -1; land(l, p, d); }
        if (h.eat >= 0 && now >= h.eat) { h.eat = -1; eaten(l, p, h, s, d); }
        if (h.scan >= 0 && now >= h.scan) { h.scan = -1; scan(l, p); }
        if (h.spraying) spray(l, p, h, s, d);
    }

    /** Walking feet nudge light and round objects along. */
    private static void kick(ServerLevel l, ServerPlayer p) {
        Vec3 v = HitShapes.velocity(p); double sp = v.horizontalDistance();
        if (sp < .09 || p.isCrouching() || !HitShapes.target(p) || Services.body.isRagdolled(p.getUUID())) return;
        AABB feet = p.getBoundingBox(); feet = new AABB(feet.minX, feet.minY, feet.minZ, feet.maxX, feet.minY + .6, feet.maxZ).inflate(.06, 0, .06);
        for (PropEntity e : l.getEntitiesOfClass(PropEntity.class, feet, PropEntity::solid)) {
            PropDef d = e.def(); if (d.mass > 7 && !d.round() || d.use.equals("peel") || e.lodged() || e.motion().horizontalDistance() > sp) continue;
            if ((e.getX() - p.getX()) * v.x + (e.getZ() - p.getZ()) * v.z < 0) continue;
            double k = Math.min(1, 2.5 / d.mass) * (d.round() ? 1.15 : .75);
            e.strike(e.position().add(0, d.round() ? .05 : -.02, 0), new Vec3(v.x * k, d.round() ? 0 : .02, v.z * k).scale(d.mass), false);
        }
    }

    static Vec3 look(float yaw, float pitch) { return Vec3.directionFromRotation(pitch, yaw); }

    static Vec3 hand(ServerPlayer p, float yaw, float pitch) {
        Vec3 r = Vec3.directionFromRotation(0, yaw + 90);
        return p.getEyePosition().add(r.scale(.3)).add(0, -.25, 0).add(look(yaw, pitch).scale(.45));
    }

    // ---- primary action

    private static void primary(ServerPlayer p, Hold h, ItemStack s, PropDef d) {
        if (now < h.equip || now < h.ready.getOrDefault(h.serial, 0) || h.eat >= 0) return;
        cancelCharge(p, h, d);
        ServerLevel l = p.serverLevel();
        int st = PropItem.state(s), wait = d.cooldown; Vec3 at = hand(p, h.yaw, h.pitch), look = look(h.yaw, h.pitch);
        switch (d.use) {
            case "gun" -> wait = fire(l, p, h, s, ((PropItem) s.getItem()).gun);
            case "eat", "banana" -> { h.eat = now + 26; anim(p, ItemNet.Act.EAT, d); sound(p, d.use.equals("banana") ? "prop.peel" : "prop.eat", .8f); wait = 30; }
            case "soda" -> {
                if (st < 0) { h.eat = now + 18; anim(p, ItemNet.Act.EAT, d); sound(p, "prop.drink", .8f); wait = 22; }
                else if (st >= 5) { open(l, p, s, d, at, look); wait = 12; }
                else { PropItem.state(s, st + 1); anim(p, ItemNet.Act.USE, d); sound(p, "prop.soda_shake", .7f); wait = 5; }
            }
            case "squeeze" -> { if (st >= 12) { anim(p, ItemNet.Act.EMPTY, d); sound(p, "prop.squirt", .3f); } else { PropItem.state(s, st + 1); use(p, d, "prop.squirt", .8f); squirt(l, p, at, look, d); } wait = 9; }
            case "peel" -> { release(p, h, d, .55); return; }
            case "extinguisher" -> { if (st >= 120) { anim(p, ItemNet.Act.EMPTY, d); sound(p, "prop.extinguisher_empty", .8f); wait = 12; } else { h.spraying = true; h.spray = 0; anim(p, ItemNet.Act.SPRAY_ON, d); wait = 4; } }
            case "scanner" -> { use(p, d, "prop.scan", .7f); h.scan = now + 10; wait = 24; }
            case "stapler" -> { use(p, d, "prop.stapler", .9f); noise(p, .5f); wait = 7; }
            case "click" -> { use(p, d, "prop.click", .8f); wait = 3; }
            case "type" -> { use(p, d, "prop.typing", .8f); wait = 5; }
            case "calculator" -> { use(p, d, "prop.calc_key", .6f); wait = 4; }
            case "syringe" -> { use(p, d, "prop.syringe", .6f); wait = 10; }
            case "monitor" -> { use(p, d, "prop.monitor_beep", .8f); wait = 12; }
            case "rattle" -> { use(p, d, "prop.pills", .9f); noise(p, .5f); wait = 7; }
            case "jar" -> { use(p, d, "prop.jar_tap", .8f); if (l.random.nextInt(3) == 0) sound(p, "prop.jar_creature", .7f); wait = 9; }
            case "plush" -> { use(p, d, "prop.plush", .8f); wait = 9; }
            case "dribble" -> { use(p, d, "prop.dribble", 1); Services.noise.world(l, p.position(), NoiseKind.DROP, .8f); wait = 11; }
            case "duck" -> { use(p, d, "prop.duck", 1); noise(p, .8f); wait = 7; }
            case "horn" -> { use(p, d, "prop.bulb_horn", 1.2f); Services.noise.world(l, at, NoiseKind.IMPACT, 1); wait = 12; }
            case "airhorn" -> { use(p, d, "prop.air_horn", 2f); Services.noise.world(l, at, NoiseKind.METAL, 1.6f); wait = 30; }
            case "cone" -> { use(p, d, "prop.cone_toot", 1); noise(p, 1); wait = 14; }
            case "papers" -> {
                use(p, d, "prop.papers", 1); Net.tracking(p, new ItemNet.Effect(ItemNet.Fx.PAGES, p.getId(), d.index, at, look.scale(.35).add(0, .12, 0)));
                if (st >= 5) p.getInventory().removeItemNoUpdate(p.getInventory().selected); else PropItem.state(s, st + 1); wait = 9;
            }
            case "briefcase" -> { PropItem.state(s, st == 0 ? 1 : 0); use(p, d, "prop.briefcase", .9f); wait = 10; }
            case "phone" -> {
                int id = PropItem.serial(s);
                if (Phones.active(id)) { Phones.stop(id); use(p, d, "prop.phone_pick", .9f); } else { Phones.arm(l, id); use(p, d, "prop.phone_dial", .8f); } wait = 14;
            }
            case "foam" -> {
                if (st >= 6) { anim(p, ItemNet.Act.EMPTY, d); sound(p, "weapon.empty_click", .5f); wait = 6; }
                else { PropItem.state(s, st + 1); anim(p, ItemNet.Act.FIRE, d); sound(p, "prop.foam_fire", .9f); dart(l, p, h, look); wait = 8; }
            }
            default -> {
                anim(p, ItemNet.Act.SWING, d); h.swing = now + d.windup;
                Sfx.playExcept(p, p, d.id.equals("knife") ? "weapon.knife_swing" : d.mass > 1.1 ? "item.swing_heavy" : "item.swing_light", .7f, 1);
                if (d.use.equals("chicken")) { Sfx.play(l, at, "prop.chicken", .9f, .95f + l.random.nextFloat() * .15f); noise(p, .9f); }
                if (d.use.equals("mop")) sound(p, "prop.mop", .8f);
            }
        }
        h.ready.put(h.serial, now + wait);
    }

    /** The acting client already played its own prediction for these. */
    private static void sound(ServerPlayer p, String name, float vol) { Sfx.playExcept(null, p, name, vol, .97f + p.getRandom().nextFloat() * .06f); }
    private static void use(ServerPlayer p, PropDef d, String snd, float vol) { anim(p, ItemNet.Act.USE, d); sound(p, snd, vol); }
    /** A small gadget noise located at the gadget, not a body noise. */
    private static void noise(ServerPlayer p, float scale) { Services.noise.world(p.serverLevel(), p.position().add(0, 1, 0), NoiseKind.DROP, scale); }

    // ---- firearms

    private static int fire(ServerLevel l, ServerPlayer p, Hold h, ItemStack s, Gun g) {
        PropDef d = PropItem.def(s); Secret sec = PropItem.secret(s);
        if (sec.ammo() <= 0) { anim(p, ItemNet.Act.EMPTY, d); Sfx.playExcept(p, p, "weapon.empty_click", .7f, 1); return 6; }
        s.set(ItemModule.SECRET.get(), new Secret(sec.serial(), sec.ammo() - 1));
        Services.round.stat(p.getUUID(), Stat.SHOTS, 1);
        anim(p, ItemNet.Act.FIRE, d);
        Sfx.playExcept(p, p, g == Gun.SHOTGUN ? "weapon.shotgun_fire" : g == Gun.TASER ? "weapon.taser_fire" : "weapon.pistol_fire", g == Gun.TASER ? 1.2f : 4, .98f + l.random.nextFloat() * .04f);
        Services.noise.player(p, g == Gun.SHOTGUN ? NoiseKind.SHOTGUN : g == Gun.TASER ? NoiseKind.TASER : NoiseKind.PISTOL, 1);

        Vec3 eye = p.getEyePosition(), look = look(h.yaw, h.pitch);
        double spread = Math.toRadians(h.aiming ? g.aimSpread : g.hipSpread);
        int rewind = HitShapes.rewind(p);
        float[] ends = new float[g.pellets * 3]; byte[] kinds = new byte[g.pellets];
        Map<ServerPlayer, double[]> hits = new LinkedHashMap<>(); // hp, head pellets, pellets
        for (int i = 0; i < g.pellets; i++) {
            HitShapes.Trace t = HitShapes.trace(l, p, eye, cone(look, spread, l.random), g.cutoff, 0, rewind);
            ends[i * 3] = (float) t.end().x; ends[i * 3 + 1] = (float) t.end().y; ends[i * 3 + 2] = (float) t.end().z; kinds[i] = (byte) t.kind();
            if (t.player() != null) {
                if (g == Gun.TASER && t.dist() > g.effective && HitShapes.trace(l, p, eye, look, g.cutoff, -.1, rewind).player() != t.player()) { kinds[i] = 6; continue; } // barbs spread past effective range
                double[] v = hits.computeIfAbsent(t.player(), k -> new double[3]);
                v[0] += g.hp * g.falloff(t.dist()) * (t.head() && g != Gun.TASER ? 2 : 1); if (t.head()) v[1]++; v[2]++;
            } else if (t.prop() != null && t.prop().solid()) t.prop().strike(t.end(), look.scale(g == Gun.TASER ? .05 : g == Gun.SHOTGUN ? .32 : 1.4), g != Gun.TASER);
        }
        Net.tracking(p, new ItemNet.Shot(p.getId(), g.ordinal(), ends, kinds));
        for (var e : hits.entrySet()) { // every pellet is summed before anyone reacts
            ServerPlayer v = e.getKey(); double[] r = e.getValue();
            Services.round.stat(p.getUUID(), Stat.HITS, 1);
            Vec3 flat = new Vec3(look.x, Math.max(-.2, look.y), look.z);
            if (g == Gun.TASER) { taser(v, flat, p.getUUID()); continue; }
            double n = r[2] / g.pellets;
            Vec3 push = flat.scale(g == Gun.SHOTGUN ? .2 + .5 * n : .25);
            boolean alive = hurt(v, new Hit((float) r[0], g == Gun.SHOTGUN ? DamageKind.SHOTGUN : DamageKind.PISTOL, p.getUUID(), push, r[1] * 2 >= r[2]));
            if (!alive) continue;
            if (HitShapes.creature(v)) rescue(p.getUUID(), v, () -> Services.alien.stagger(v, g == Gun.SHOTGUN ? 1.5f : .6f));
            else if (g == Gun.SHOTGUN) Services.body.ragdoll(v, RagdollCause.IMPACT, push.add(0, .16, 0), 0, p.getUUID());
        }
        return g.cadence;
    }

    /** Credits whoever made a creature let go of somebody else. */
    private static void rescue(@Nullable UUID by, ServerPlayer creature, Runnable blow) {
        Participant q = Services.round.participant(creature.getUUID());
        UUID held = q == null ? null : q.victim;
        blow.run();
        if (by != null && held != null && q.victim == null && !by.equals(held) && !by.equals(creature.getUUID())) Services.round.stat(by, Stat.RESCUES, 1);
    }

    private static void taser(ServerPlayer v, Vec3 dir, UUID by) {
        rescue(by, v, () -> Services.alien.release(v.getUUID()));
        if (Services.alien.isTransformed(v.getUUID())) Services.alien.forceRevert(v);
        Vec3 push = dir.scale(.12);
        if (!Services.body.ragdoll(v, RagdollCause.TASER, push, 60, by)) SHOCKS.put(v.getUUID(), new Shock(v, push, by, now + 60));
    }

    private static Vec3 cone(Vec3 dir, double half, RandomSource r) {
        if (half <= 0) return dir;
        Vec3 u = (Math.abs(dir.y) < .95 ? new Vec3(0, 1, 0) : new Vec3(1, 0, 0)).cross(dir).normalize(), w = dir.cross(u);
        double a = r.nextDouble() * Math.PI * 2, t = Math.tan(half) * Math.sqrt(r.nextDouble());
        return dir.add(u.scale(Math.cos(a) * t)).add(w.scale(Math.sin(a) * t)).normalize();
    }

    /** Applies damage and reports whether the victim is still standing afterwards. */
    private static boolean hurt(ServerPlayer v, Hit hit) {
        Services.health.hurt(v, hit);
        if (Services.round.phase() != RoundPhase.ACTIVE) return true;
        Participant q = Services.round.participant(v.getUUID());
        return Services.round.isLiving(v) && (q == null || q.alive && !q.health.dead());
    }

    /** A flying object or a heavy tool struck somebody. Damage first, then the reaction of a survivor. */
    static void strike(ServerPlayer v, @Nullable Hit hit, Vec3 dir, double momentum, @Nullable UUID by) {
        if (hit != null && !hurt(v, hit)) return;
        if (HitShapes.creature(v)) { double sev = Curves.creatureSeverity(momentum); if (sev > .35) rescue(by, v, () -> Services.alien.stagger(v, (float) sev)); }
        else if (momentum >= Curves.KNOCKDOWN) {
            Vec3 d = dir.normalize().scale(Math.min(.75, momentum * .07));
            Services.items.ejectVisible(v, d.scale(.5).add(0, .15, 0));
            Services.body.ragdoll(v, RagdollCause.IMPACT, d.add(0, .12, 0), 0, by);
        } else if (momentum >= Curves.DISARM) Services.items.ejectVisible(v, dir.normalize().scale(.2).add(0, .15, 0));
    }

    // ---- melee

    private static void land(ServerLevel l, ServerPlayer p, PropDef d) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        int rw = HitShapes.rewind(p);
        HitShapes.Trace t = HitShapes.trace(l, p, eye, look, d.reach, 0, rw);
        if (t.player() == null) { HitShapes.Trace wide = HitShapes.trace(l, p, eye, look, d.reach, .2, rw); if (wide.player() != null || t.prop() == null && wide.prop() != null) t = wide; }
        if (d.use.equals("mop")) Net.tracking(p, new ItemNet.Effect(ItemNet.Fx.WIPE, p.getId(), d.index, t.end(), look));
        if (t.kind() == 6) return;
        anim(p, ItemNet.Act.HIT, d);
        boolean crow = d.id.equals("crowbar"), knife = d.id.equals("knife");
        if (d.use.equals("battery")) { Net.tracking(p, new ItemNet.Effect(ItemNet.Fx.ZAP, p.getId(), d.index, t.end(), Vec3.ZERO)); Sfx.play(l, t.end(), "prop.battery_zap", .9f, 1); }
        if (t.player() != null) {
            Sfx.play(l, t.end(), crow ? "weapon.crowbar_hit" : knife ? "weapon.knife_hit" : d.use.equals("slap") ? "prop.glove_slap" : d.hard < .2 ? "prop." + d.sound + "_hit" : HitShapes.creature(t.player()) ? "item.hit_creature" : d.mass > 4 ? "item.hit_body_heavy" : "item.hit_body", .9f, .96f + l.random.nextFloat() * .08f);
            Vec3 push = look.scale(Math.min(.5, .1 + d.mass * .05));
            Hit hit = d.melee <= 0 ? null : new Hit(d.melee, crow ? DamageKind.CROWBAR : knife ? DamageKind.KNIFE : DamageKind.PROP_MELEE, p.getUUID(), push, false);
            if (hit != null && !hurt(t.player(), hit)) return;
            if (HitShapes.creature(t.player())) { float sev = crow || d.mass >= 5 ? 1 : (float) Math.min(.8, d.mass * .25); if (sev > .35f) { ServerPlayer c = t.player(); rescue(p.getUUID(), c, () -> Services.alien.stagger(c, sev)); } }
            else if (d.mass >= 6) Services.items.ejectVisible(t.player(), look.scale(.2).add(0, .15, 0));
        } else if (t.prop() != null) {
            t.prop().strike(t.end(), look.scale(Math.min(2.4, .25 + d.mass * .7)).add(0, .06, 0), d.mass > .9);
            Sfx.play(l, t.end(), "prop." + d.sound + "_hit", .7f, 1.05f);
        } else {
            boolean metal = d.metal() && d.mass > .5;
            Sfx.play(l, t.end(), crow ? "weapon.crowbar_clang" : "prop." + d.sound + "_hit", crow ? 1.3f : .7f, .95f + l.random.nextFloat() * .1f);
            Services.noise.world(l, t.end(), metal ? NoiseKind.METAL : NoiseKind.DROP, crow ? 1 : metal ? .7f : .5f);
        }
    }

    // ---- other uses

    private static void eaten(ServerLevel l, ServerPlayer p, Hold h, ItemStack s, PropDef d) {
        Inventory inv = p.getInventory();
        Services.health.feed(p, d.feed, 200);
        Net.tracking(p, new ItemNet.Effect(ItemNet.Fx.CRUMBS, p.getId(), d.index, p.getEyePosition().add(0, -.15, 0), p.getLookAngle().scale(.1)));
        ItemStack left = d.use.equals("banana") ? Services.items.stack("banana_peel") : d.use.equals("soda") ? Services.items.stack("crushed_can") : ItemStack.EMPTY;
        inv.setItem(inv.selected, left);
        sound(p, "prop.swallow", .7f);
        sync(p, h, left);
    }

    /** A shaken can opened in the hand: foam everywhere and a shove for anyone in front. */
    private static void open(ServerLevel l, ServerPlayer p, ItemStack s, PropDef d, Vec3 at, Vec3 look) {
        PropItem.state(s, -1);
        use(p, d, "prop.soda_spray", 1); sound(p, "prop.soda_open", .9f);
        Net.tracking(p, new ItemNet.Effect(ItemNet.Fx.FOAM_JET, p.getId(), d.index, at, look.scale(.8)));
        Services.noise.world(l, at, NoiseKind.IMPACT, .7f);
        blow(l, p, at, look, 3.5, .28);
        shove(p, look.scale(-.12));
    }

    private static void squirt(ServerLevel l, ServerPlayer p, Vec3 at, Vec3 look, PropDef d) {
        HitShapes.Trace t = HitShapes.trace(l, p, p.getEyePosition(), look, 5, 0, 0);
        Net.tracking(p, new ItemNet.Effect(ItemNet.Fx.SQUIRT, p.getId(), t.kind(), at, t.end().subtract(at)));
    }

    private static void spray(ServerLevel l, ServerPlayer p, Hold h, ItemStack s, PropDef d) {
        int st = PropItem.state(s);
        if (st >= 120) { stopSpray(p, h, d); sound(p, "prop.extinguisher_empty", .9f); return; }
        h.spray++;
        if (h.spray % 4 == 0) PropItem.state(s, Math.min(120, st + 4)); // about six seconds of foam in total
        Vec3 look = p.getLookAngle(), at = hand(p, p.getYRot(), p.getXRot());
        if (h.spray % 2 == 1) Net.tracking(p, new ItemNet.Effect(ItemNet.Fx.EXTINGUISH, p.getId(), d.index, at, look));
        if (h.spray % 9 == 1) { sound(p, "prop.extinguisher", 1); Services.noise.world(l, at, NoiseKind.DROP, 1.2f); }
        if (h.spray % 2 == 0) { blow(l, p, at, look, 5.5, .085); if (!p.onGround()) shove(p, look.scale(-.05)); else shove(p, new Vec3(-look.x * .03, 0, -look.z * .03)); }
    }

    private static void stopSpray(ServerPlayer p, Hold h, PropDef d) { h.spraying = false; h.ready.put(h.serial, now + 4); anim(p, ItemNet.Act.SPRAY_OFF, d); }

    /** A cone of pressure: pushes players, bodies and loose objects that are not behind a wall. */
    private static void blow(ServerLevel l, ServerPlayer p, Vec3 at, Vec3 look, double range, double force) {
        for (ServerPlayer o : l.players()) {
            if (o == p || !HitShapes.target(o)) continue;
            Vec3 c = HitShapes.shape(o).body().getCenter(), to = c.subtract(at); double dist = to.length();
            if (dist > range || dist > .8 && to.dot(look) / dist < .8 || !clear(l, p, at, c)) continue;
            Vec3 push = look.scale(force * (1 - .6 * dist / range)).add(0, force * .1, 0);
            if (Services.body.isRagdolled(o.getUUID())) Services.body.impulse(o.getUUID(), push); else shove(o, push);
        }
        for (PropEntity e : l.getEntitiesOfClass(PropEntity.class, new AABB(at, at.add(look.scale(range))).inflate(1), PropEntity::solid)) {
            Vec3 to = e.position().subtract(at); double dist = to.length();
            if (dist > range || dist > .6 && to.dot(look) / dist < .85 || e.def().mass > 8 || !clear(l, p, at, e.position())) continue;
            e.strike(e.position().add(0, .02, 0), look.scale(force * Math.min(e.def().mass, 1.6)).add(0, force * .25 * Math.min(1, e.def().mass), 0), false);
        }
    }

    private static boolean clear(ServerLevel l, ServerPlayer p, Vec3 a, Vec3 b) {
        return l.clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS;
    }

    private static void shove(ServerPlayer p, Vec3 v) { p.push(v.x, v.y, v.z); p.hurtMarked = true; }

    /** Reads the body in the beam. Only current-form health leaves this method: a disguised alien reads exactly like a citizen. */
    private static void scan(ServerLevel l, ServerPlayer p) {
        HitShapes.Trace t = HitShapes.trace(l, p, p.getEyePosition(), p.getLookAngle(), 6, .12, 0);
        ServerPlayer v = t.player(); boolean self = v == null;
        if (self) v = p;
        Participant q = Services.round.participant(v.getUUID());
        boolean c = q != null && q.form.creaturePool();
        double max = q != null ? q.health.max(c) : Services.round.settings().get(Setting.HUMAN_HEALTH), hp = q != null ? q.health.hp(c) : max;
        Net.to(p, new ItemNet.Scan((float) hp, (float) max, self));
    }

    private static void dart(ServerLevel l, ServerPlayer p, Hold h, Vec3 look) {
        Vec3 at = muzzle(l, p, h.yaw, h.pitch, .1), aim = aim(l, p, look, at);
        PropEntity.create(l, at, Services.items.stack("foam_dart"), facing(h.yaw, h.pitch), aim.scale(1.7), Vec3.ZERO, p);
    }

    // ---- moving items between hand and world

    /** Orientation of a model whose forward (-Z) looks along the view. */
    static Quaterniond facing(float yaw, float pitch) { return new Quaterniond().rotationYXZ(Math.toRadians(180 - yaw), Math.toRadians(-pitch), 0); }

    private static Quaterniond held(PropDef d, float yaw, float pitch) {
        return facing(yaw, pitch).mul(new Quaterniond().rotationXYZ(Math.toRadians(d.fpRot[0]), Math.toRadians(d.fpRot[1]), Math.toRadians(d.fpRot[2])));
    }

    /** A free point near the hand, never on the far side of a wall. */
    private static Vec3 muzzle(ServerLevel l, ServerPlayer p, float yaw, float pitch, double r) {
        Vec3 eye = p.getEyePosition(), want = hand(p, yaw, pitch), d = want.subtract(eye);
        var hit = l.clip(new ClipContext(eye, want.add(d.normalize().scale(r)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.MISS) return want;
        double k = Math.max(0, hit.getLocation().distanceTo(eye) - r - .05);
        return eye.add(d.normalize().scale(k));
    }

    /** Parallax-free: the object leaves the hand toward the point under the crosshair. */
    private static Vec3 aim(ServerLevel l, ServerPlayer p, Vec3 look, Vec3 from) {
        Vec3 eye = p.getEyePosition();
        var hit = l.clip(new ClipContext(eye, eye.add(look.scale(24)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Vec3 to = hit.getLocation().subtract(from);
        return hit.getLocation().distanceTo(eye) < 2 ? look : to.normalize();
    }

    /** power 0 drops. The selected stack leaves the slot before the entity exists, so spamming can never copy it. */
    private static void release(ServerPlayer p, Hold h, PropDef d, double power) {
        Inventory inv = p.getInventory();
        ItemStack s = inv.removeItemNoUpdate(inv.selected);
        if (s.isEmpty()) return;
        ServerLevel l = p.serverLevel();
        Vec3 look = look(h.yaw, h.pitch), own = HitShapes.velocity(p); own = new Vec3(own.x, Math.max(0, own.y), own.z);
        double r = Math.min(.3, Math.min(d.h(0), Math.min(d.h(1), d.h(2))));
        Vec3 at = muzzle(l, p, h.yaw, h.pitch, r), vel, spin; Quaterniond q;
        RandomSource rnd = l.random;
        if (power <= 0) {
            q = d.upright ? facing(h.yaw, 0) : held(d, h.yaw, h.pitch);
            vel = Vec3.directionFromRotation(0, h.yaw).scale(.09).add(own.scale(.8)).add(0, .03, 0); spin = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).scale(d.upright ? .01 : .05);
        } else {
            Vec3 aim = aim(l, p, look, at);
            vel = aim.scale(d.throwSpeed * power * Services.round.settings().get(Setting.THROW_FORCE)).add(own.scale(.7)).add(0, .06, 0);
            q = held(d, h.yaw, h.pitch);
            Vec3 right = Vec3.directionFromRotation(0, h.yaw + 90);
            if (d.tip != null) { // pointed things leave the hand point-first, then very slowly tumble
                Vec3 v = vel.normalize(); Vector3d t = q.transform(new Vector3d(d.tip[0], d.tip[1], d.tip[2]));
                q.premul(new Quaterniond().rotationTo(t.x, t.y, t.z, v.x, v.y, v.z)); spin = right.scale(-.035 / Math.max(.3, power));
            } else spin = d.sphere() ? right.scale(.25 * power) : right.scale(-(d.style.equals("tool") ? .5 : .16) * power / Math.max(.8, Math.sqrt(d.mass))).add(rnd.nextGaussian() * .04, rnd.nextGaussian() * .04, rnd.nextGaussian() * .04);
        }
        PropEntity e = PropEntity.create(l, at, s, q, vel, spin, p);
        if (e == null) { inv.setItem(inv.selected, s); return; }
        anim(p, power <= 0 ? ItemNet.Act.DROP : ItemNet.Act.THROW, d);
        Sfx.play(l, at, power <= 0 ? "item.drop" : d.mass > 4 ? "item.throw_heavy" : "item.throw", .6f, 1);
        if (power > 0) Services.round.stat(p.getUUID(), Stat.THROWS, 1);
        sync(p, h, ItemStack.EMPTY);
    }

    /** Right click on a loose object. Only the first request can win; the slot and the object change hands in one step. */
    static boolean take(ServerPlayer p, PropEntity e) {
        if (!free(p) || !e.solid() || p.level() != e.level()) return false;
        Inventory inv = p.getInventory(); ItemStack held = inv.getSelected();
        PropDef hd = PropItem.def(held);
        if (hd != null && hd.use.equals("foam") && e.def().id.equals("foam_dart") && PropItem.state(held) > 0) {
            if (e.claim().isEmpty()) return false;
            PropItem.state(held, PropItem.state(held) - 1); use(p, hd, "prop.foam_load", .7f); return true;
        }
        if (!held.isEmpty()) return false;
        boolean lodged = e.lodged();
        ItemStack s = e.claim();
        if (s.isEmpty()) return false;
        inv.setItem(inv.selected, s);
        sync(p, hold(p), s);
        anim(p, ItemNet.Act.PICKUP, PropItem.body(s));
        Sfx.playExcept(null, p, lodged ? "weapon.knife_pull" : "item.pickup", .7f, 1);
        return true;
    }
}
