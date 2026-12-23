package com.dontmove.dev;

import com.dontmove.api.Services;
import com.dontmove.core.*;
import com.dontmove.station.deck.Tram;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Asterion Prime in real clients: choosing it, the view from the shuttle, every room and boulevard, a carriage ride and the live map. */
final class TourPrime {
    private final Tour o; private final TestCtx t;
    TourPrime(Tour o) { this.o = o; t = o.t; }

    void run() throws Exception {
        RealClient a = o.a, b = o.b;
        o.step("choose", () -> {
            java.util.UUID host = t.get(() -> Services.round.host()); RealClient h = b.player.getUUID().equals(host) ? b : a;
            h.op("key", "key.keyboard.c", "hold", 2); t.ticks(12); h.op("cursor", .47, .65); t.ticks(2); h.op("mouse", 0, "down"); h.op("mouse", 0, "up"); t.ticks(6);
            t.check(t.get(() -> Layout.now()) == Layout.PRIME, "a click on the third card chooses Asterion Prime"); o.shot(h, "prime-choice"); h.op("key", "key.keyboard.escape", "hold", 2);
            t.until(600, "exchange", () -> !Services.station.rebuilding()); a.op("settle", 40000); b.op("settle", 40000);
        });
        o.step("outside", () -> {
            o.place(a.player, new Vec3(.5, 90, -105), new Vec3(0, 76, -20)); a.op("settle", 20000); o.shot(a, "prime-first-person");
            o.film(b, new Vec3(0, 91.6, -106), new Vec3(0, 74, 0), "prime-window"); o.film(b, new Vec3(70, 104, -110), new Vec3(0, 70, -10), "prime-bow"); o.film(b, new Vec3(-130, 116, 90), new Vec3(0, 66, 18), "prime-port"); o.film(b, new Vec3(80, 110, 140), new Vec3(0, 66, 30), "prime-stern");
            o.film(b, new Vec3(0, 95, -116), new Vec3(0, 92, -127), "prime-hologram");
        });
        o.step("round", () -> o.round(Set.of(b.player.getUUID()), "prime", false));
        o.step("vistas", () -> {
            b.op("fov", 85);
            o.film(b, new Vec3(.5, 65.62, -44), new Vec3(.5, 72, 40), "prime-axis-fore"); o.film(b, new Vec3(.5, 65.62, 78), new Vec3(.5, 72, 0), "prime-axis-aft"); o.film(b, new Vec3(-60, 65.62, 18), new Vec3(0, 72, 18), "prime-axis-west"); o.film(b, new Vec3(60, 65.62, 18), new Vec3(0, 72, 18), "prime-axis-east");
            o.film(b, new Vec3(-26.5, 71.62, -2), new Vec3(8, 74, 36), "prime-hall-balcony"); o.film(b, new Vec3(10, 65.62, 40), new Vec3(-6, 86, 4), "prime-hall-up");
        });
        o.step("ride", () -> {
            t.until(1800, "a carriage at the fore stop", () -> { long c = com.dontmove.station.MachineClock.now(t.level()); return !Tram.moving(0, c) && Tram.moving(0, c + 60) && Tram.z(0, c) < -40; });
            t.run(() -> { long c = com.dontmove.station.MachineClock.now(t.level()); a.player.connection.teleport(Tram.x(0, c), 70.02, Tram.z(0, c), 0, 6); }); t.ticks(10); o.track(b, a.player, 5, 2.4, 40);
            Vec3 from = t.get(() -> a.player.position()); var x = a.go("burst", "ride", "2,60,120,180,240,300,340"); t.ticks(200); o.shot(b, "ride-tp"); x.done();
            double off = t.get(() -> { long c = com.dontmove.station.MachineClock.now(t.level()); return Math.hypot(a.player.getX() - Tram.x(0, c), a.player.getZ() - Tram.z(0, c)); });
            t.log("ride moved " + t.get(() -> a.player.position().distanceTo(from)) + ", off centre " + off); t.check(off < 2 && t.get(() -> a.player.getY()) > 69.9, "still aboard after the ride: " + off);
        });
        o.step("rooms", () -> {
            int[] n = new int[40];
            for (Layout.Link l : Layout.PRIME.links) for (int s = -1; s <= 1; s += 2) {
                Plan.Zone q = s < 0 ? l.a() : l.b(); if (n[q.index] >= (q.index == 1 ? 3 : q.corridor() ? 1 : 2)) continue; n[q.index]++;
                Vec3 in = new Vec3(l.x() + s * 2.5 * l.tz(), 64 + l.y() + 1.62, l.z() + s * 2.5 * l.tx()), to = new Vec3(q.cx, 67 + (l.y() > 0 ? 1 : 0), q.cz);
                if (in.distanceTo(to) < 4) to = in.add(s * 8 * l.tz(), 0, s * 8 * l.tx());
                o.film(b, in, to, String.format("prime-%02d-%s-%d", q.index, q.name.toLowerCase().replace(' ', '-').replace("'", ""), n[q.index]));
            }
            b.op("fov", 70);
        });
        o.step("still-aboard", () -> {
            double off = t.get(() -> { long c = com.dontmove.station.MachineClock.now(t.level()); return Math.hypot(a.player.getX() - Tram.x(0, c), a.player.getZ() - Tram.z(0, c)); });
            t.log("after the long ride " + off + " at " + a.player.position()); t.check(off < 2.2 && t.get(() -> a.player.getY()) > 69.9, "fell off during the long ride: " + off);
        });
        o.step("map", () -> {
            o.place(a.player, new Vec3(-20, 64, 18), new Vec3(0, 66, 18)); a.op("settle", 15000);
            a.op("key", "key.keyboard.tab", "down"); t.ticks(14); o.shot(a, "prime-map"); a.op("key", "key.keyboard.tab", "up"); t.ticks(4);
        });
    }
}
