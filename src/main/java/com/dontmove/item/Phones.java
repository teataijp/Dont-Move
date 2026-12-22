package com.dontmove.item;

import com.dontmove.api.Services;
import com.dontmove.api.Sfx;
import com.dontmove.core.NoiseKind;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Desk phones set to ring as a delayed distraction. Keyed by item identity, so the timer follows the phone. */
final class Phones {
    private Phones() {}
    static final int DELAY = 100, LENGTH = 200, PERIOD = 40;
    private static final Map<Integer, Long> START = new HashMap<>();

    static void arm(ServerLevel l, int serial) { START.put(serial, l.getGameTime() + DELAY); }
    static boolean active(int serial) { return START.containsKey(serial); }
    static void stop(int serial) { START.remove(serial); }
    static void clear() { START.clear(); }

    static void tick(ServerLevel l, int serial, Vec3 at, @Nullable ServerPlayer holder) {
        Long s = START.get(serial); if (s == null) return;
        long t = l.getGameTime() - s;
        if (t >= LENGTH) { START.remove(serial); return; }
        if (t < 0 || t % PERIOD != 0) return;
        Sfx.play(l, at, "prop.phone_ring", 1.6f, 1);
        Services.noise.world(l, at, NoiseKind.IMPACT, 1.2f);
        var fx = new ItemNet.Effect(ItemNet.Fx.RING, holder != null ? holder.getId() : -1, 0, at, Vec3.ZERO);
        for (ServerPlayer p : l.players()) if (p.distanceToSqr(at) < 48 * 48) com.dontmove.api.Net.to(p, fx);
    }
}
