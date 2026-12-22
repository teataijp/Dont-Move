package com.dontmove.station;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Empty space plus the authored template. Its presence is what marks a level as the Don't Move preset. */
public final class StationChunkGenerator extends ChunkGenerator {
    public static final MapCodec<StationChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)).apply(i, StationChunkGenerator::new));

    public StationChunkGenerator(BiomeSource source) { super(source); }

    @Override protected MapCodec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public void applyCarvers(WorldGenRegion r, long seed, RandomState rs, BiomeManager bm, StructureManager sm, ChunkAccess c, GenerationStep.Carving step) {}
    @Override public void buildSurface(WorldGenRegion r, StructureManager sm, RandomState rs, ChunkAccess c) {}
    @Override public void spawnOriginalMobs(WorldGenRegion r) {}
    @Override public int getGenDepth() { return StationTemplate.HEIGHT; }
    @Override public int getSeaLevel() { return -64; }
    @Override public int getMinY() { return 0; }
    @Override public int getBaseHeight(int x, int z, Heightmap.Types t, LevelHeightAccessor l, RandomState r) { return StationTemplate.FLOOR + 1; }
    @Override public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor l, RandomState r) { return new NoiseColumn(0, new BlockState[0]); }
    @Override public void addDebugScreenInfo(List<String> out, RandomState r, BlockPos p) { out.add("Asterion"); }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender b, RandomState rs, StructureManager sm, ChunkAccess chunk) {
        BlockState[] data = StationTemplate.get().chunk(chunk.getPos().x, chunk.getPos().z);
        if (data != null) {
            BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
            int bx = chunk.getPos().getMinBlockX(), bz = chunk.getPos().getMinBlockZ();
            for (int i = 0; i < data.length; i++) {
                BlockState s = data[i];
                if (s == null || s.isAir()) continue;
                p.set(bx + (i & 15), i >> 8, bz + (i >> 4 & 15));
                chunk.setBlockState(p, s, false);
                if (s.hasBlockEntity()) {
                    CompoundTag t = new CompoundTag();
                    t.putInt("x", p.getX()); t.putInt("y", p.getY()); t.putInt("z", p.getZ()); t.putString("id", "DUMMY");
                    chunk.setBlockEntityNbt(t);
                }
            }
            Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        }
        return CompletableFuture.completedFuture(chunk);
    }
}
