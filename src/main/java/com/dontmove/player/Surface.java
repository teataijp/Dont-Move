package com.dontmove.player;

import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/** What a floor sounds like underfoot. Blocks opt in through their vanilla SoundType. */
public enum Surface {
    TILE("tile"), METAL("metal"), GRATE("grate"), GLASS("glass"), WOOD("wood"), CARPET("carpet"), SOFT("soft");
    public final String name;
    Surface(String name) { this.name = name; }

    private static final Map<SoundType, Surface> MAP = Map.ofEntries(
            Map.entry(SoundType.METAL, METAL), Map.entry(SoundType.NETHERITE_BLOCK, METAL), Map.entry(SoundType.COPPER, METAL), Map.entry(SoundType.ANVIL, METAL),
            Map.entry(SoundType.HEAVY_CORE, METAL), Map.entry(SoundType.CHAIN, GRATE), Map.entry(SoundType.COPPER_GRATE, GRATE), Map.entry(SoundType.LADDER, GRATE),
            Map.entry(SoundType.LANTERN, GRATE), Map.entry(SoundType.GLASS, GLASS), Map.entry(SoundType.AMETHYST, GLASS), Map.entry(SoundType.WOOD, WOOD),
            Map.entry(SoundType.CHERRY_WOOD, WOOD), Map.entry(SoundType.BAMBOO_WOOD, WOOD), Map.entry(SoundType.NETHER_WOOD, WOOD), Map.entry(SoundType.WOOL, CARPET),
            Map.entry(SoundType.MOSS_CARPET, CARPET), Map.entry(SoundType.GRASS, SOFT), Map.entry(SoundType.GRAVEL, SOFT), Map.entry(SoundType.SAND, SOFT),
            Map.entry(SoundType.MOSS, SOFT), Map.entry(SoundType.ROOTED_DIRT, SOFT), Map.entry(SoundType.SLIME_BLOCK, SOFT));

    public static Surface under(Player p) {
        var pos = p.getOnPos();
        BlockState s = p.level().getBlockState(pos);
        if (s.isAir()) return TILE;
        return MAP.getOrDefault(s.getSoundType(p.level(), pos, p), TILE);
    }

    public static float volume(Gait.Pace pace) { return switch (pace) { case CROUCH -> 0.1f; case WALK -> 0.32f; case SPRINT -> 0.6f; }; }
    public static float pitch(Gait.Pace pace, RandomSource r) { return (pace == Gait.Pace.SPRINT ? 1.04f : pace == Gait.Pace.CROUCH ? 0.9f : 0.98f) + (r.nextFloat() - 0.5f) * 0.1f; }
}
