package com.dontmove.station;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Write-only drawing surface used by authored parts of the template. Coordinates are world blocks. */
public interface Canvas {
    void set(int x, int y, int z, BlockState state);
    BlockState get(int x, int y, int z);

    default void set(int x, int y, int z, Block b) { set(x, y, z, b.defaultBlockState()); }

    /** Inclusive box. */
    default void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
            for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
    }

    /** Hollow inclusive box. */
    default void shell(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = x0; x <= x1; x++) for (int y = y0; y <= y1; y++) for (int z = z0; z <= z1; z++)
            if (x == x0 || x == x1 || y == y0 || y == y1 || z == z0 || z == z1) set(x, y, z, s);
    }
}
