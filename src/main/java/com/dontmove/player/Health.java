package com.dontmove.player;

import com.dontmove.api.*;
import com.dontmove.core.RoundPhase;
import com.dontmove.core.Setting;
import com.dontmove.core.Stat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** Section 02 health. The pools themselves are core/HealthPools, created by the round module from the frozen settings. */
final class Health implements HealthService {
    @Override
    public boolean hurt(ServerPlayer victim, Hit hit) {
        RoundService round = Services.round;
        if (hit == null || round.phase() != RoundPhase.ACTIVE || !Services.station.isStation(victim.level()) || !round.isLiving(victim)) return false;
        Participant p = round.participant(victim.getUUID());
        if (p == null || !p.alive || p.health.dead() || !(hit.hp() >= 0) || Float.isInfinite(hit.hp())) return false;
        if (hit.hp() == 0) return true; // a taser dart connects without wounding: no delay restart, no reversion lock

        boolean creature = p.form.creaturePool();
        double before = p.health.hp(creature);
        boolean dead = p.health.damage(creature, hit.hp());
        double dealt = before - p.health.hp(creature);
        // Counters first: a killing blow can end the round inside onDeath, and it must be part of the committed totals.
        round.stat(p.uuid, Stat.DAMAGE_RECEIVED, dealt);
        if (hit.attacker() != null && !hit.attacker().equals(p.uuid)) round.stat(hit.attacker(), Stat.DAMAGE_DEALT, dealt);
        if (dead) {
            round.onDeath(victim, hit);
            PlayerServer.syncVitals(victim);
            return true;
        }
        if (p.isAlien()) p.damageLockUntil = Math.max(p.damageLockUntil, round.activeTicks() + round.settings().ticks(Setting.DAMAGE_LOCK));
        if (!creature) {
            Sfx.play(victim.level(), victim.position().add(0, 1.4, 0), "player.hurt", 0.8f, 0.94f + victim.getRandom().nextFloat() * 0.12f);
            Vec3 v = hit.impulse();
            if (v != null && v.lengthSqr() > 1e-5 && !Services.body.isRagdolled(p.uuid) && !Services.alien.isTransformed(p.uuid) && !Services.alien.isCaptured(p.uuid))
                Net.to(victim, new Payloads.Shove(v.lengthSqr() > 1 ? v.normalize() : v));
        }
        PlayerServer.syncVitals(victim);
        return true;
    }

    @Override
    public void feed(ServerPlayer p, float stamina, int suppressTicks) {
        PlayerServer.data(p).stamina.feed(stamina, suppressTicks);
        PlayerServer.publishStamina(p);
        PlayerServer.syncVitals(p);
    }

    /** One regeneration step for every living participant. */
    static void tickPools() {
        RoundService round = Services.round;
        if (round.phase() != RoundPhase.ACTIVE) return;
        for (Participant p : round.participants()) if (p.alive && p.connected) p.health.tick();
    }
}
