package com.dontmove.station;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Anchor for client-side machinery, signs and clocks. Holds no data: everything comes from the block state and shared clock. */
public final class StationBlockEntity extends BlockEntity {
    public StationBlockEntity(BlockPos pos, BlockState state) { super(StationBlocks.FIXTURE.get(), pos, state); }
}
