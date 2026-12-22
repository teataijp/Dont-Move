package com.dontmove.lobby;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Control block of a machine. Its model is the fixed body; moving parts come from the block entity renderer. */
public final class MachineBlock extends LobbyContent.Shaped implements EntityBlock {
    final Machine.Kind kind;

    MachineBlock(Machine.Kind k, Properties p) { super(p, s -> shape(k)); kind = k; }

    /** Livery of cabinets and vending machines. */
    static final net.minecraft.world.level.block.state.properties.IntegerProperty SKIN = net.minecraft.world.level.block.state.properties.IntegerProperty.create("skin", 0, 2);
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(SKIN); }

    private static VoxelShape shape(Machine.Kind k) {
        return switch (k) {
            case HOOP, MIC -> Block.box(0, 0, 14, 16, 16, 16);
            case BOARD -> Block.box(0, 0, 13, 16, 16, 16);
            case POOL -> Block.box(0, 0, 0, 16, 14, 16);
            case BAG -> Block.box(5, 0, 5, 11, 16, 11);
            case BOOTH -> Block.box(4, 0, 4, 12, 16, 12);
            case TERMINAL -> Shapes.or(Block.box(3, 0, 5, 13, 16, 13));
            case MIRROR -> Block.box(0, 0, 0, 16, 16, 1);
            case HOLO, LANE, RANGE, ARCADE, RACK, VENDING -> Shapes.block();
        };
    }

    @Override protected MapCodec<? extends Block> codec() { return simpleCodec(p -> new MachineBlock(kind, p)); }
    @Override public BlockEntity newBlockEntity(BlockPos p, BlockState s) { return new MachineEntity(p, s); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level l, BlockState s, BlockEntityType<T> t) {
        return t != LobbyContent.MACHINE.get() ? null : l.isClientSide ? (lv, p, st, b) -> ((MachineEntity) b).machine().clientTick() : (lv, p, st, b) -> ((MachineEntity) b).serverTick();
    }

    /** The machine a block hit belongs to, following collision parts back to their controller. */
    static Machine machine(BlockGetter level, HitResult hit) { return hit instanceof BlockHitResult b ? at(level, b.getBlockPos()) : null; }
    public static Machine at(BlockGetter level, BlockPos p) {
        Shuttle.Spot s = Shuttle.spot(p);
        return level.getBlockEntity(s == null ? p : s.pos()) instanceof MachineEntity e ? e.machine() : null;
    }
}
