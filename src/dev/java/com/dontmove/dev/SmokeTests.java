package com.dontmove.dev;

public final class SmokeTests {
    public static void register() {
        DevMod.add("smoke/bots", t -> {
            Bot a = t.bot("Ada"), b = t.bot("Ben");
            t.ticks(20);
            t.check(t.get(() -> t.level().players().size()) == 2, "two bots joined");
            t.run(() -> a.player.teleportTo(0.5, 70, 0.5));
            t.ticks(5);
            t.run(b::disconnect);
            t.ticks(2);
            t.check(t.get(() -> t.level().players().size()) == 1, "one bot left");
            t.check(t.get(() -> com.dontmove.api.Services.station.isStation(t.level())), "station preset active");
            t.check(t.get(() -> !t.level().getBlockState(new net.minecraft.core.BlockPos(0, 63, 0)).isAir()), "deck generated");
        });
    }
}
