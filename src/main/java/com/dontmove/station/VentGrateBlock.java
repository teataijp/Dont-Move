package com.dontmove.station;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Centre of a 3x3 ceiling vent. Exactly thirteen exist. Setting OPEN on this block swings all nine louvres, and only then
 * do they stop blocking movement.
 */
public final class VentGrateBlock extends Block {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;

    VentGrateBlock(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(OPEN, false)); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(OPEN); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? Shapes.empty() : Shapes.block(); }
    @Override protected void onPlace(BlockState s, Level l, BlockPos p, BlockState old, boolean moved) {
        if (l.isClientSide || !old.is(this) || old.getValue(OPEN) == s.getValue(OPEN)) return;
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            BlockPos q = p.offset(x, 0, z); BlockState f = l.getBlockState(q);
            if (f.getBlock() instanceof Frame) l.setBlock(q, f.setValue(OPEN, s.getValue(OPEN)), 18);
        }
    }

    /** One of the eight surrounding louvres; follows the centre. */
    static final class Frame extends Block {
        static final IntegerProperty PART = IntegerProperty.create("part", 0, 7);
        Frame(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(OPEN, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(OPEN, PART); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return s.getValue(OPEN) ? Shapes.empty() : Shapes.block(); }
    }
}
