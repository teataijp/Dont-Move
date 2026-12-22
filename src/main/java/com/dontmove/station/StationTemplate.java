package com.dontmove.station;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The immutable authored station, drawn once in memory from registered parts. World generation copies it into chunks and
 * the round reset compares the live world against it, so both always agree.
 */
public final class StationTemplate implements Canvas {
    public static final int HEIGHT = 256;
    /** Block Y of the main deck floor surface. Players stand at FLOOR + 1 = 64. */
    public static final int FLOOR = 63;
    /** Shuttle floor surface block Y; players stand at 90. Shuttle centre is x=0, z=-125. */
    public static final int SHUTTLE_FLOOR = 89, SHUTTLE_Z = -125;

    private record Part(int order, Consumer<Canvas> draw) {}
    private static final List<Part> PARTS = new ArrayList<>();
    private static volatile StationTemplate instance;

    /** Lower orders are drawn first; later parts overwrite. Station shell 0, rooms 100, tasks 200, shuttle 300, lobby 400. */
    public static void addPart(int order, Consumer<Canvas> draw) { PARTS.add(new Part(order, draw)); }

    public static StationTemplate get() {
        StationTemplate t = instance;
        if (t == null) synchronized (StationTemplate.class) {
            t = instance;
            if (t == null) {
                t = new StationTemplate();
                List<Part> sorted = new ArrayList<>(PARTS);
                sorted.sort(java.util.Comparator.comparingInt(Part::order));
                for (Part p : sorted) p.draw.accept(t);
                instance = t;
            }
        }
        return t;
    }

    private final Long2ObjectOpenHashMap<BlockState[]> chunks = new Long2ObjectOpenHashMap<>();
    private StationTemplate() {}

    private static int idx(int x, int y, int z) { return y << 8 | (z & 15) << 4 | (x & 15); }

    @Override public void set(int x, int y, int z, BlockState s) {
        if (y < 0 || y >= HEIGHT) return;
        chunks.computeIfAbsent(ChunkPos.asLong(x >> 4, z >> 4), k -> new BlockState[HEIGHT * 256])[idx(x, y, z)] = s;
    }

    @Override public BlockState get(int x, int y, int z) {
        BlockState[] c = y < 0 || y >= HEIGHT ? null : chunks.get(ChunkPos.asLong(x >> 4, z >> 4));
        BlockState s = c == null ? null : c[idx(x, y, z)];
        return s == null ? Blocks.AIR.defaultBlockState() : s;
    }

    public BlockState get(BlockPos p) { return get(p.getX(), p.getY(), p.getZ()); }

    /** Raw column data for a chunk (index y&lt;&lt;8 | z&lt;&lt;4 | x, null = air), or null for empty space. */
    public BlockState[] chunk(int cx, int cz) { return chunks.get(ChunkPos.asLong(cx, cz)); }
    public Iterable<Long> chunkKeys() { return chunks.keySet(); }
}
