package com.dontmove.station;

import com.dontmove.api.Hit;
import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import com.dontmove.core.DamageKind;
import com.dontmove.core.RagdollCause;
import com.dontmove.core.RoundPhase;
import com.dontmove.core.Setting;
import com.dontmove.station.deck.Crane;
import com.dontmove.station.deck.Tram;
import com.dontmove.station.deck.Deck;
import com.dontmove.station.deck.Hazard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server side of the machine hazards. Harmless outside the active phase; a handful of box tests per player per tick. */
public final class Hazards {
    /** Per player and hazard: tick until which it may not hit again, and how long the player has been inside. */
    private static final class Contact { long until; int inside; long last = -2; }
    private static final Map<UUID, Contact[]> CONTACTS = new HashMap<>();
    /** Nanoseconds spent in the last tick, for the performance fixture. */
    public static volatile long lastNanos;
    private Hazards() {}

    static void clear() { CONTACTS.clear(); }

    static void tick(ServerLevel level) {
        long t0 = System.nanoTime(), clock = MachineClock.now(level); Deck deck = Deck.get(); boolean live = Services.round.phase() == RoundPhase.ACTIVE;
        var players = level.players(); if (players.isEmpty()) { lastNanos = System.nanoTime() - t0; return; }
        float severity = (float) Services.round.settings().get(Setting.HAZARDS);
        for (int i = 0; i < deck.hazards.size(); i++) {
            Hazard h = deck.hazards.get(i);
            sound(level, h, clock);
            if (!live || severity <= 0 || !h.active(clock)) continue;
            for (ServerPlayer p : players) if (h.near(p.getX(), p.getY(), p.getZ(), 2.5) && Services.round.isLiving(p)) touch(h, i, p, clock, severity);
            if (h.dx != 0 || h.dz != 0) if (clock % 2 == 0 && push(h.kind)) for (Entity e : level.getEntities((Entity) null, box(h), e -> !(e instanceof ServerPlayer) && !(e instanceof CraneLoad) && e.isPushedByFluid())) e.push(h.dx * .5, h.dy * .4, h.dz * .5);
        }
        int c = (int) Math.floorMod(clock, (long) Crane.PERIOD);
        if ((c == 100 || c == 340) && heard(level, Crane.x(clock), Crane.z(clock))) Sfx.play(level, new Vec3(Crane.x(clock), 76, Crane.z(clock)), "station.crane_move", 1.2f, 1);
        if (Tram.runs()) for (int i = 0; i < Tram.LINES; i++) if (Tram.leaves(i, clock) && heard(level, Tram.x(i, clock), Tram.z(i, clock))) Sfx.play(level, new Vec3(Tram.x(i, clock), 69, Tram.z(i, clock)), "station.crane_move", .7f, 1.35f);
        lastNanos = System.nanoTime() - t0;
    }

    public static boolean push(Hazard.Kind k) { return k == Hazard.Kind.FAN || k == Hazard.Kind.STEAM || k == Hazard.Kind.WATER; }
    static AABB box(Hazard h) { return new AABB(h.x0, h.y0, h.z0, h.x1, h.y1, h.z1); }

    /** Exact contact test between a hazard and a body. */
    public static boolean hits(Hazard h, AABB b, long clock) {
        if (!b.intersects(h.x0, h.y0, h.z0, h.x1, h.y1, h.z1)) return false;
        if (h.kind != Hazard.Kind.VANES) return h.kind != Hazard.Kind.CRUSHER || h.plate(clock) > .45;
        double x = (b.minX + b.maxX) / 2 - h.cx(), z = (b.minZ + b.maxZ) / 2 - h.cz(), r = Math.hypot(x, z), reach = (h.x1 - h.x0) / 2, a = Hazard.vaneAngle(clock);
        if (r < 1.5 || r > reach + .3) return false;
        // perpendicular distance from the arm line, which the mesh lays along (cos a, sin a)
        return Math.abs(x * Math.sin(a) - z * Math.cos(a)) < .5;
    }

    private static void touch(Hazard h, int i, ServerPlayer p, long clock, float severity) {
        if (!hits(h, p.getBoundingBox(), clock)) return;
        Contact[] all = CONTACTS.computeIfAbsent(p.getUUID(), k -> new Contact[Deck.get().hazards.size()]); Contact c = all[i]; if (c == null) c = all[i] = new Contact();
        c.inside = c.last == clock - 1 ? c.inside + 1 : 1; c.last = clock;
        if (clock < c.until) return;
        Vec3 dir = new Vec3(h.dx, h.dy, h.dz); int cooldown, lock = 0; DamageKind kind; boolean knock = true; float dmg = h.damage * severity;
        switch (h.kind) {
            case FAN -> { if (c.inside < 16) return; kind = DamageKind.HAZARD; dir = dir.scale(3).add(0, .1, 0); cooldown = 60; }
            case STEAM -> { if (c.inside < 5) return; kind = DamageKind.STEAM; dir = dir.scale(1.6); cooldown = 50; }
            case WATER -> { if (c.inside < 9) return; kind = DamageKind.HAZARD; dir = dir.scale(1.6); cooldown = 50; }
            case ARC -> { kind = DamageKind.ELECTRIC; cooldown = 40; lock = 24; }
            case HEAT -> { kind = DamageKind.HEAT; cooldown = 14; knock = false; }
            case CRUSHER -> { kind = DamageKind.CRUSHER; cooldown = 60; lock = 20; }
            case INCINERATOR -> { kind = DamageKind.INCINERATOR; cooldown = 12; }
            case VANES -> { kind = DamageKind.COLLISION; Vec3 o = new Vec3(p.getX() - h.cx(), 0, p.getZ() - h.cz()).normalize(); dir = o.scale(.45).add(-o.z * .3, .3, o.x * .3); cooldown = 36; }
            default -> { kind = DamageKind.COLLISION; cooldown = 24; }
        }
        c.until = clock + cooldown; c.inside = 0;
        if (dmg > 0) Services.health.hurt(p, new Hit(dmg, kind, null, dir, false));
        if (!knock || !Services.round.isLiving(p)) return;
        if (Services.alien.isTransformed(p.getUUID())) { if (h.kind != Hazard.Kind.FAN) Services.alien.stagger(p, .6f); return; }
        Vec3 v = dir.scale(Math.min(1.4, Math.sqrt(severity)));
        if (Services.body.isRagdolled(p.getUUID())) Services.body.impulse(p.getUUID(), v); else Services.body.ragdoll(p, RagdollCause.HAZARD, v, lock, null);
    }

    private static boolean heard(ServerLevel l, double x, double z) { for (ServerPlayer p : l.players()) if (Math.hypot(p.getX() - x, p.getZ() - z) < 40 && p.getY() < 88) return true; return false; }
    private static void sound(ServerLevel l, Hazard h, long clock) {
        int t = h.at(clock); boolean warn = h.warn > 0 && t == h.period - h.on - h.warn, on = h.on < h.period ? t == h.period - h.on : t % 60 == 0;
        if (!warn && !on || !heard(l, h.cx(), h.cz())) return;
        String n = switch (h.kind) { case FAN -> "fan"; case STEAM -> "steam"; case WATER -> "water_jet"; case ARC -> "arc"; case HEAT -> "sizzle"; case CRUSHER -> "crusher"; case INCINERATOR -> "incinerator"; case VANES -> "vanes"; case BLADES -> "turbine"; };
        Sfx.play(l, new Vec3(h.cx(), h.cy(), h.cz()), warn ? (h.kind == Hazard.Kind.CRUSHER || h.kind == Hazard.Kind.INCINERATOR ? "station.klaxon" : "station.valve_hiss") : "station." + n, h.on < h.period ? 1 : .6f, 1);
    }
}
