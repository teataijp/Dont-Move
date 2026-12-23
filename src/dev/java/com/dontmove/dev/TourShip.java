package com.dontmove.dev;

import com.dontmove.api.Services;
import com.dontmove.core.*;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/** Asterion II in real clients: choosing it in the lobby, every room from its doors, the walkways and tunnel, the map, body language and the way a round ends. */
final class TourShip {
    private final Tour o; private final TestCtx t;
    TourShip(Tour o) { this.o = o; t = o.t; }

    void run() throws Exception {
        RealClient a = o.a, b = o.b;
        o.step("steady-window", () -> {
            o.place(a.player, new Vec3(-5, 90, -105.5), new Vec3(0, 74, -40)); a.op("settle", 20000); o.pace(5);
            var x = a.go("burst", "window-walk", "2,5,8,11,14,17,20,23"); a.op("key", "key.keyboard.d", "hold", 26); t.log("walk " + x.done()); o.pace(20);
        });
        o.step("choose", () -> {
            java.util.UUID host = t.get(() -> Services.round.host()); RealClient h = b.player.getUUID().equals(host) ? b : a, g = h == a ? b : a;
            h.op("key", "key.keyboard.c", "hold", 2); t.ticks(12); o.shot(h, "map-choice");
            var x = g.go("burst", "exchange", "1,6,12,20,40,70");
            h.op("cursor", .79, .33); t.ticks(2); h.op("mouse", 0, "down"); h.op("mouse", 0, "up"); t.ticks(6);
            t.check(t.get(() -> Layout.now()) == Layout.SHIP, "a click on the second card chooses the ship");
            o.shot(h, "map-choice-ship"); x.done(); h.op("key", "key.keyboard.escape", "hold", 2);
            t.until(600, "exchange", () -> !Services.station.rebuilding()); a.op("settle", 40000); b.op("settle", 40000);
        });
        o.step("outside", () -> {
            o.place(a.player, new Vec3(.5, 90, -105), new Vec3(0, 72, -20)); a.op("settle", 20000); o.shot(a, "ship-first-person");
            o.film(b, new Vec3(0, 91.6, -106), new Vec3(0, 72, 0), "ship-window"); o.film(b, new Vec3(46, 88, -92), new Vec3(0, 68, -10), "ship-bow"); o.film(b, new Vec3(-98, 94, 60), new Vec3(0, 66, 0), "ship-port"); o.film(b, new Vec3(66, 86, 96), new Vec3(0, 66, 10), "ship-stern");
            o.film(b, new Vec3(0, 95, -116), new Vec3(0, 92, -127), "ship-hologram");
        });
        o.step("round", () -> o.round(Set.of(b.player.getUUID()), "ship", false));
        o.step("rooms", () -> {
            b.op("fov", 90); int[] n = new int[40];
            for (Layout.Link l : Layout.SHIP.links) for (int s = -1; s <= 1; s += 2) {
                Plan.Zone q = s < 0 ? l.a() : l.b(); if (n[q.index] >= (q.index == 1 ? 6 : q.corridor() ? 1 : 3)) continue; n[q.index]++;
                Vec3 in = new Vec3(l.x() + s * 2.5 * l.tz(), 64 + l.y() + 1.62, l.z() + s * 2.5 * l.tx()), to = new Vec3(q.cx, 65.2 + (l.y() > 0 ? 1 : 0), q.cz);
                if (in.distanceTo(to) < 4) to = in.add(s * 8 * l.tz(), 0, s * 8 * l.tx());
                o.film(b, in, to, String.format("ship-%02d-%s-%d", q.index, q.name.toLowerCase().replace(' ', '-'), n[q.index]));
            }
            o.film(b, new Vec3(-40, 59.6, 33), new Vec3(-26, 59.4, 33.5), "ship-tunnel-a"); o.film(b, new Vec3(-10, 59.6, 47), new Vec3(12, 59.4, 47), "ship-tunnel-b");
            o.film(b, new Vec3(0, 78, 24), new Vec3(0, 68, -4), "ship-atrium-high"); b.op("fov", 70);
        });
        o.step("map", () -> {
            o.place(a.player, new Vec3(-39.5, 64, -8), new Vec3(-39.5, 65, 0)); a.op("settle", 15000);
            a.op("key", "key.keyboard.tab", "down"); t.ticks(14); o.shot(a, "ship-map"); a.op("key", "key.keyboard.tab", "up"); t.ticks(4);
        });
        Vec3 spot = new Vec3(-25.5, 64, -23.5), ahead = new Vec3(-10, 65.6, -23.5);
        o.step("point", () -> {
            o.place(a.player, spot, ahead); a.op("settle", 12000); o.track(b, a.player, 3, 1.6, 40); t.ticks(4);
            a.op("mouse", 1, "down"); t.ticks(12); o.both("point-fp", "point-tp"); a.op("mouse", 1, "up"); t.ticks(8);
        });
        o.step("surrender", () -> {
            t.run(() -> DevRound.give(a.player, a.player.getInventory().selected & 1, Services.items.stack("wrench"))); t.ticks(8); o.both("surrender-before-fp", "surrender-before-tp");
            a.op("key", "key.keyboard.h", "hold", 2); t.ticks(16); o.both("surrender-fp", "surrender-tp");
            t.check(t.get(() -> a.player.getMainHandItem().isEmpty()), "the wrench is on the floor");
            o.track(b, a.player, 3, 1.6, 0); t.ticks(4); o.shot(b, "surrender-front");
            a.op("key", "key.keyboard.w", "hold", 10); o.shot(a, "surrender-walk"); a.op("key", "key.keyboard.h", "hold", 2); t.ticks(12); o.both("surrender-after-fp", "surrender-after-tp");
        });
        o.step("aliens-gone", () -> {
            t.run(() -> DevRound.killRole(t.server, Role.ALIEN, a.player.getUUID())); t.ticks(40);
            t.check(t.get(() -> Services.round.phase()) == RoundPhase.ACTIVE, "the round goes on");
        });
        o.step("verdict", () -> {
            o.place(a.player, new Vec3(.5, 64, 22), new Vec3(0, 67, 0)); a.op("settle", 12000);
            var x = a.go("burst", "verdict", "2,8,14,20,30,42,60,92,100,108,120,150,230"); t.run(() -> DevRound.completeObjectives(List.of(a.player.getUUID()))); t.log("verdict " + x.done());
            t.until(400, "lobby", () -> Services.round.phase() == RoundPhase.LOBBY);
        });
    }
}
