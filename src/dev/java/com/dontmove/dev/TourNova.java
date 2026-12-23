package com.dontmove.dev;

import com.dontmove.api.Services;
import com.dontmove.core.*;
import net.minecraft.world.phys.Vec3;

import java.util.Set;

/** Asterion Nova in real clients: choosing it, the view from the shuttle, every room and boulevard, the live map. */
final class TourNova {
    private final Tour o; private final TestCtx t;
    TourNova(Tour o) { this.o = o; t = o.t; }

    void run() throws Exception {
        RealClient a = o.a, b = o.b;
        o.step("choose", () -> {
            java.util.UUID host = t.get(() -> Services.round.host()); RealClient h = b.player.getUUID().equals(host) ? b : a;
            h.op("key", "key.keyboard.c", "hold", 2); t.ticks(12); o.shot(h, "nova-default"); t.check(t.get(() -> Layout.now()) == Layout.NOVA, "a new world stands on Asterion Nova");
            h.op("cursor", .7, .65); t.ticks(2); h.op("mouse", 0, "down"); h.op("mouse", 0, "up"); t.ticks(6); t.check(t.get(() -> Layout.now()) == Layout.WHEEL, "a click on the second card chooses Asterion"); o.shot(h, "wheel-choice");
            t.until(600, "exchange", () -> !Services.station.rebuilding()); t.ticks(10);
            h.op("cursor", .7, .33); t.ticks(2); h.op("mouse", 0, "down"); h.op("mouse", 0, "up"); t.ticks(6); t.check(t.get(() -> Layout.now()) == Layout.NOVA, "a click on the first card goes back"); o.shot(h, "nova-choice"); h.op("key", "key.keyboard.escape", "hold", 2);
            t.until(600, "exchange", () -> !Services.station.rebuilding()); a.op("settle", 40000); b.op("settle", 40000);
        });
        o.step("outside", () -> {
            o.place(a.player, new Vec3(.5, 90, -105), new Vec3(0, 76, -20)); a.op("settle", 20000); o.shot(a, "nova-first-person");
            o.film(b, new Vec3(0, 91.6, -106), new Vec3(0, 74, 0), "nova-window"); o.film(b, new Vec3(50, 100, -95), new Vec3(0, 70, -10), "nova-bow"); o.film(b, new Vec3(-90, 100, 60), new Vec3(0, 66, 18), "nova-port"); o.film(b, new Vec3(75, 96, 85), new Vec3(0, 66, 30), "nova-stern");
            o.film(b, new Vec3(0, 95, -116), new Vec3(0, 92, -127), "nova-hologram");
        });
        o.step("round", () -> o.round(Set.of(b.player.getUUID()), "nova", false));
        o.step("vistas", () -> {
            b.op("fov", 85);
            o.film(b, new Vec3(-14, 65.62, 6), new Vec3(-14, 74, -20), "nova-hall-south"); o.film(b, new Vec3(3, 65.62, -9), new Vec3(-20, 72, -9), "nova-hall-east"); o.film(b, new Vec3(-31, 65.62, -9), new Vec3(0, 74, -5), "nova-hall-west"); o.film(b, new Vec3(-10, 65.62, 4), new Vec3(-18, 88, -14), "nova-hall-up");
            o.film(b, new Vec3(9, 65.62, -6), new Vec3(38, 67, -10), "nova-bend-west"); o.film(b, new Vec3(37, 65.62, 30), new Vec3(33, 68, -8), "nova-bend-south"); o.film(b, new Vec3(38, 65.62, -12), new Vec3(30, 68, 16), "nova-bend-corner");
        });
        o.step("rooms", () -> {
            int[] n = new int[40];
            for (Layout.Link l : Layout.NOVA.links) for (int s = -1; s <= 1; s += 2) {
                Plan.Zone q = s < 0 ? l.a() : l.b(); if (n[q.index] >= (q.index == 1 ? 3 : q.corridor() ? 1 : 2)) continue; n[q.index]++;
                Vec3 in = new Vec3(l.x() + s * 2.5 * l.tz(), 64 + l.y() + 1.62, l.z() + s * 2.5 * l.tx()), to = new Vec3(q.cx, 67 + (l.y() > 0 ? 1 : 0), q.cz);
                if (in.distanceTo(to) < 4) to = in.add(s * 8 * l.tz(), 0, s * 8 * l.tx());
                o.film(b, in, to, String.format("nova-%02d-%s-%d", q.index, q.name.toLowerCase().replace(' ', '-').replace("'", ""), n[q.index]));
            }
            b.op("fov", 70);
        });
        o.step("map", () -> {
            o.place(a.player, new Vec3(-2, 64, -2), new Vec3(-20, 66, -12)); a.op("settle", 15000);
            a.op("key", "key.keyboard.tab", "down"); t.ticks(14); o.shot(a, "nova-map"); a.op("key", "key.keyboard.tab", "up"); t.ticks(4);
        });
    }
}
