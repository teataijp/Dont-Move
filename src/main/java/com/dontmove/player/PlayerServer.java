package com.dontmove.player;

import com.dontmove.api.*;
import com.dontmove.core.*;
import com.dontmove.player.Payloads.Act;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.entity.living.*;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.*;

/** Per-tick authority over stamina, footsteps, slots and vitals, and the switch-off for vanilla survival on the station. */
final class PlayerServer {
    private static final Map<UUID, PlayerData> DATA = new HashMap<>();
    private static final List<ServerPlayer> BODIES = new ArrayList<>();
    private PlayerServer() {}

    static PlayerData data(ServerPlayer p) { return DATA.computeIfAbsent(p.getUUID(), k -> new PlayerData()); }
    private static boolean on(net.minecraft.world.entity.Entity e) { return e instanceof net.minecraft.world.entity.player.Player && Services.station.isStation(e.level()); }

    static void listen(IEventBus bus) {
        bus.addListener((ServerTickEvent.Post e) -> tick(e.getServer()));
        bus.addListener((ServerStoppedEvent e) -> { DATA.clear(); BODIES.clear(); });
        bus.addListener((PlayerEvent.PlayerLoggedInEvent e) -> DATA.remove(e.getEntity().getUUID()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> DATA.remove(e.getEntity().getUUID()));
        bus.addListener((PlayerEvent.StartTracking e) -> {
            if (e.getTarget() instanceof ServerPlayer t && e.getEntity() instanceof ServerPlayer w && on(t)) {
                int f = data(t).shown;
                if (f != 0) Net.to(w, new Act(t.getId(), (byte) f));
            }
        });
        // Vanilla survival: nothing outside HealthService can wound, shove, poison or heal a player here.
        bus.addListener((LivingIncomingDamageEvent e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((LivingKnockBackEvent e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((LivingFallEvent e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((MobEffectEvent.Applicable e) -> { if (on(e.getEntity())) e.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY); });
        // Vanilla hands.
        bus.addListener((AttackEntityEvent e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((PlayerInteractEvent.RightClickBlock e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((PlayerInteractEvent.LeftClickBlock e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((PlayerInteractEvent.RightClickItem e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((PlayerInteractEvent.EntityInteract e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((PlayerInteractEvent.EntityInteractSpecific e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        bus.addListener((ItemEntityPickupEvent.Pre e) -> { if (on(e.getPlayer())) e.setCanPickup(TriState.FALSE); });
        bus.addListener((PlayerXpEvent.PickupXp e) -> { if (on(e.getEntity())) e.setCanceled(true); });
        // Typed words would carry between the living, ghosts and the shuttle.
        bus.addListener((ServerChatEvent e) -> { if (on(e.getPlayer()) && Services.round.phase() == RoundPhase.ACTIVE) e.setCanceled(true); });
    }

    private static void tick(MinecraftServer server) {
        Health.tickPools();
        BODIES.clear();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (on(p)) tick(p, server.getTickCount());
        bumps();
    }

    private static void tick(ServerPlayer p, int now) {
        PlayerData d = data(p);
        RoundService round = Services.round;
        UUID id = p.getUUID();
        vanilla(p);
        Slots.enforce(p);

        if (d.roundId != round.roundId()) { d.roundId = round.roundId(); d.stamina.reset(); d.gait.reset(); }
        boolean living = round.isLiving(p), lobby = round.phase() == RoundPhase.LOBBY;
        boolean body = !p.isSpectator() && !round.isGhost(id) && !Services.body.isRagdolled(id) && !Services.alien.isTransformed(id)
                && !Services.alien.isCaptured(id) && !Services.alien.isInVent(id) && !p.getAbilities().flying;
        if (body) BODIES.add(p);

        Vec3 pos = p.position(), last = d.last == null ? pos : d.last;
        d.last = pos;
        double moved = Math.hypot(pos.x - last.x, pos.z - last.z);
        if (moved > 2 || Math.abs(pos.y - last.y) > 5) { d.gait.reset(); moved = 0; }

        boolean walking = body && (d.intent & Act.MOVING) != 0;
        boolean sprinting = walking && p.isSprinting() && !p.isCrouching() && d.stamina.canSprint();
        d.stamina.tick(sprinting);
        if (p.isSprinting() && !d.stamina.canSprint()) p.setSprinting(false);
        publishStamina(p);

        if (body) {
            feet(p, d, moved, grounded(p, pos.y - last.y), walking, sprinting, living, lobby);
            if (living) round.stat(id, Stat.DISTANCE, moved);
            if (d.stamina.tired()) { if (--d.breathIn <= 0) { d.breathIn = 34; p.serverLevel().playSound(null, p, Sfx.event("player.breath_heavy"), SoundSource.PLAYERS, 0.35f, 0.95f + p.getRandom().nextFloat() * 0.1f); } }
            else d.breathIn = 8;
        } else d.gait.reset();

        int show = 0;
        if (body && d.stamina.tired()) show |= Act.TIRED;
        int hands = d.intent & (Act.POINT | Act.INSPECT);
        if (hands != 0) {
            boolean empty = p.getMainHandItem().isEmpty();
            if (!Interactions.handsFree(p)) d.intent &= ~(Act.POINT | Act.INSPECT);
            else show |= hands & (empty ? Act.POINT : Act.INSPECT);
        }
        boolean up = (d.intent & Act.SURRENDER) != 0;
        if (up && !Interactions.handsFree(p)) { d.intent &= ~Act.SURRENDER; up = false; }
        if (up) {
            // Raising the hands lets go of what they hold; picking something up later lowers them again.
            if (!p.getMainHandItem().isEmpty()) { if (d.surrendered) { d.intent &= ~Act.SURRENDER; up = false; } else letGo(p); }
            if (up) show = show & ~(Act.POINT | Act.INSPECT) | Act.SURRENDER;
        }
        d.surrendered = up;
        if (show != d.shown) { d.shown = show; Net.tracking(p, new Act(p.getId(), (byte) show)); }
        if (now % 5 == 0) syncVitals(p);
        if (pos.y < -30) rescue(p, lobby);
    }

    private static void letGo(ServerPlayer p) {
        Services.tasks.releaseAll(p.getUUID());
        if (Services.lobby.stow(p)) return;
        Vec3 look = Vec3.directionFromRotation(0, p.getYRot());
        Services.items.ejectVisible(p, look.scale(.09).add(0, .06, 0));
    }

    /** The flag flickers off for a tick when the server re-simulates a resting body, so a floor touching the soles counts too. */
    private static boolean grounded(ServerPlayer p, double dy) {
        return p.onGround() || Math.abs(dy) < 1e-3 && !p.level().noCollision(p, p.getBoundingBox().move(0, -0.06, 0));
    }

    private static void feet(ServerPlayer p, PlayerData d, double moved, boolean ground, boolean walking, boolean sprinting, boolean living, boolean lobby) {
        double drop = d.gait.land(p.getY(), ground);
        boolean crouch = p.isCrouching();
        if (drop > 0) {
            float hard = (float) Mth.clamp(drop / 1.25, 0.6, 1.8);
            Sfx.playExcept(p, p, "player.land_" + Surface.under(p).name, Math.min(1, 0.45f * hard) * (crouch ? 0.6f : 1), 1.05f - 0.1f * hard);
            if (living) Services.noise.player(p, NoiseKind.LAND, hard * (crouch ? 0.6f : 1));
        }
        Gait.Pace pace = crouch ? Gait.Pace.CROUCH : sprinting ? Gait.Pace.SPRINT : Gait.Pace.WALK;
        if (d.gait.step(moved, walking && (living || lobby) && moved > 0.01, ground, pace)) {
            Sfx.playExcept(p, p, "step." + Surface.under(p).name, Surface.volume(pace), Surface.pitch(pace, p.getRandom()));
            if (living) Services.noise.player(p, crouch ? NoiseKind.CROUCH : sprinting ? NoiseKind.SPRINT : NoiseKind.WALK, 1);
        }
    }

    /** Audible thump when two bodies run into each other. The push itself is solved on both clients. */
    private static void bumps() {
        for (int i = 0; i < BODIES.size(); i++) {
            ServerPlayer a = BODIES.get(i);
            boolean touching = false;
            for (int j = 0; j < BODIES.size(); j++) {
                ServerPlayer b = BODIES.get(j);
                if (a == b || a.level() != b.level() || Math.abs(a.getY() - b.getY()) > 1.5) continue;
                double dx = a.getX() - b.getX(), dz = a.getZ() - b.getZ();
                if (dx * dx + dz * dz > 0.49) continue;
                touching = true;
                if (!data(a).touching && !data(b).touching && i < j && (a.isSprinting() || b.isSprinting()))
                    Sfx.play(a.level(), a.position().add(-dx / 2, 1, -dz / 2), "player.bump", 0.6f, 0.95f + a.getRandom().nextFloat() * 0.1f);
            }
            data(a).touching = touching;
        }
    }

    private static void vanilla(ServerPlayer p) {
        if (p.isAlive() && p.getHealth() < p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        FoodData f = p.getFoodData();
        if (f.getFoodLevel() != 20) f.setFoodLevel(20);
        f.setSaturation(5); f.setExhaustion(0);
        p.setAirSupply(p.getMaxAirSupply());
        if (p.getRemainingFireTicks() > 0) p.clearFire();
        if (p.getTicksFrozen() > 0) p.setTicksFrozen(0);
        if (!p.getActiveEffects().isEmpty()) p.removeAllEffects();
    }

    /** Last resort for anyone who slipped out of the hull. */
    private static void rescue(ServerPlayer p, boolean lobby) {
        List<StationService.Anchor> to = Services.round.isLiving(p) ? Services.station.spawnAnchors() : Services.station.lobbyAnchors();
        if (to.isEmpty()) return;
        StationService.Anchor a = to.get(p.getRandom().nextInt(to.size()));
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
        p.teleportTo((ServerLevel) p.level(), a.pos().x, a.pos().y, a.pos().z, a.yaw(), 0);
        data(p).last = null;
        data(p).gait.reset();
    }

    static void publishStamina(ServerPlayer p) {
        Participant r = Services.round.participant(p.getUUID());
        if (r != null) r.stamina = data(p).stamina.value();
    }

    static void pulse(ServerPlayer p, int flag) { Net.tracking(p, new Act(p.getId(), (byte) (data(p).shown | flag))); }

    /** Sends the owner their numbers when something changed. The second pool exists only in an alien's own packet. */
    static void syncVitals(ServerPlayer p) {
        PlayerData d = data(p);
        Participant r = Services.round.participant(p.getUUID());
        float hp = 20, max = 20, other = -1, otherMax = -1; boolean creature = false;
        if (r != null) {
            creature = r.form.creaturePool();
            hp = (float) r.health.hp(creature); max = (float) r.health.max(creature);
            if (r.isAlien()) { other = (float) r.health.hp(!creature); otherMax = (float) r.health.max(!creature); }
        }
        Payloads.Vitals v = new Payloads.Vitals(hp, max, other, otherMax, creature, d.stamina.value(), d.stamina.suppressed());
        if (v.equals(d.sent)) return;
        d.sent = v;
        Net.to(p, v);
    }

    static void intent(ServerPlayer p, Payloads.Intent m) {
        PlayerData d = data(p);
        if (d.intents.allow(p.server.getTickCount())) d.intent = m.flags() & (Act.MOVING | Act.POINT | Act.INSPECT | Act.SURRENDER);
    }
}
