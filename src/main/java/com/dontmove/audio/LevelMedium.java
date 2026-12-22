package com.dontmove.audio;

import com.dontmove.audio.acoustic.Medium;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.IdentityHashMap;
import java.util.Map;

/** Reads sound-blocking materials from a live level, on that level's own thread. Unloaded chunks count as open. */
public final class LevelMedium implements Medium {
    private final Level level;
    private final Map<BlockState, Integer> kinds = new IdentityHashMap<>();
    private LevelChunk chunk;
    private int cx = Integer.MIN_VALUE, cz;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

    public LevelMedium(Level level) { this.level = level; }

    /** Forget the cached chunk. Call once per batch of queries, since chunks can unload in between. */
    public void refresh() { chunk = null; cx = Integer.MIN_VALUE; }

    public boolean loaded(int x, int z) { return level.getChunkSource().getChunkNow(x >> 4, z >> 4) != null; }

    @Override public int at(int x, int y, int z) {
        if (x >> 4 != cx || z >> 4 != cz) { cx = x >> 4; cz = z >> 4; chunk = level.getChunkSource().getChunkNow(cx, cz); }
        if (chunk == null) return OPEN;
        BlockState s = chunk.getBlockState(pos.set(x, y, z));
        if (s.isAir()) return OPEN;
        Integer k = kinds.get(s);
        if (k == null) kinds.put(s, k = classify(s));
        return k;
    }

    /** Only things that close off a whole cell or stand as a full partition block sound. Furniture does not. */
    private static int classify(BlockState s) {
        try {
            VoxelShape shape = s.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
            if (shape.isEmpty()) return OPEN;
            AABB b = shape.bounds();
            if (b.getYsize() < 0.95 || Math.max(b.getXsize(), b.getZsize()) < 0.95) return OPEN;
            boolean full = b.getXsize() > 0.95 && b.getZsize() > 0.95;
            SoundType t = s.getSoundType();
            if (t == SoundType.GLASS) return GLASS;
            if (t == SoundType.WOOL || t == SoundType.GRASS || t == SoundType.AZALEA_LEAVES || t == SoundType.CHERRY_LEAVES) return SOFT;
            if (!full) return PANEL;
            return s.canOcclude() ? WALL : t == SoundType.METAL ? PANEL : GLASS;
        } catch (RuntimeException e) { return OPEN; }
    }
}
