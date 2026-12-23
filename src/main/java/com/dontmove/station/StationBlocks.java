package com.dontmove.station;

import com.dontmove.DontMove;
import com.dontmove.station.deck.Defs;
import com.dontmove.station.deck.Spec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

/** Registers one block per entry of the generated table, under dontmove:station/. None has an item, drops or can be broken. */
public final class StationBlocks {
    static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, DontMove.MODID);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DontMove.MODID);
    private static final Map<String, DeferredHolder<Block, Block>> ALL = new LinkedHashMap<>();
    static { for (Defs.Def d : Defs.ALL.values()) ALL.put(d.id, BLOCKS.register("station/" + d.id, () -> make(d))); }
    public static final Supplier<BlockEntityType<StationBlockEntity>> FIXTURE = ENTITIES.register("station_fixture",
            () -> BlockEntityType.Builder.of(StationBlockEntity::new, block("machine"), block("room_sign"), block("wall_clock")).build(null));

    private StationBlocks() {}
    public static Block block(String id) { DeferredHolder<Block, Block> h = ALL.get(id); if (h == null) throw new IllegalArgumentException("station block " + id); return h.get(); }

    /** Resolves an authored spec to a real state. */
    static BlockState state(Spec s) {
        BlockState b = s.def == null ? Blocks.LIGHT.defaultBlockState() : block(s.def.id).defaultBlockState();
        for (Map.Entry<String, String> e : s.props.entrySet()) {
            Property<?> p = b.getBlock().getStateDefinition().getProperty(e.getKey());
            if (p == null) throw new IllegalStateException(s + " has no property " + e.getKey());
            b = with(b, p, e.getValue());
        }
        return b;
    }
    private static <T extends Comparable<T>> BlockState with(BlockState b, Property<T> p, String v) { return b.setValue(p, p.getValue(v).orElseThrow(() -> new IllegalStateException(b + " " + p.getName() + "=" + v))); }

    private static Block make(Defs.Def d) {
        BlockBehaviour.Properties p = BlockBehaviour.Properties.of().strength(-1, 3600000).noLootTable().pushReaction(PushReaction.BLOCK).friction(d.friction).sound(switch (d.sound) {
            case "glass" -> SoundType.GLASS; case "wood" -> SoundType.WOOD; case "wool" -> SoundType.WOOL; case "stone" -> SoundType.POLISHED_DEEPSLATE; case "grass" -> SoundType.AZALEA_LEAVES;
            case "slime" -> SoundType.HONEY_BLOCK; case "copper" -> SoundType.COPPER; default -> SoundType.NETHERITE_BLOCK;
        }).isValidSpawn((s, l, x, t) -> false).noTerrainParticles();
        if (d.light > 0) p.lightLevel(s -> d.light);
        boolean open = d.shape != null && d.shape.length == 0;
        if (open || d.plant) p.noCollission();
        boolean full = d.solid || d.kind.equals("stairs") || d.kind.equals("slab") || d.kind.startsWith("vent");
        if (!full) p.noOcclusion().isSuffocating((s, l, x) -> false).isViewBlocking((s, l, x) -> false).isRedstoneConductor((s, l, x) -> false);
        return switch (d.kind) {
            case "cube" -> d.glass ? new TransparentBlock(p) {} : new Block(p);
            case "axis" -> new RotatedPillarBlock(p);
            case "stairs" -> new StairBlock(Blocks.STONE.defaultBlockState(), p) {};
            case "slab" -> new SlabBlock(p);
            case "facing" -> d.conveyor ? new Conveyor(p) : new Facing(p);
            case "neon" -> new Neon(p);
            case "pane" -> new Links(p, false) {};
            case "pipe" -> new Links(p, true) {
                @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(BlockStateProperties.UP, BlockStateProperties.DOWN); }
            };
            case "vent" -> new VentGrateBlock(p.noOcclusion().isSuffocating((s, l, x) -> false));
            case "vent_frame" -> new VentGrateBlock.Frame(p.noOcclusion().isSuffocating((s, l, x) -> false));
            case "machine" -> new Machine(p); case "sign" -> new Sign(p); case "clock" -> new Clock(p);
            default -> new Shaped(p);
        };
    }

    /** Collision comes from the block table for every state. */
    static class Shaped extends Block {
        private volatile Map<BlockState, VoxelShape> shapes;
        Shaped(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) {
            Map<BlockState, VoxelShape> m = shapes; if (m == null) shapes = m = build(); return m.getOrDefault(s, Shapes.block());
        }
        private Map<BlockState, VoxelShape> build() {
            Map<BlockState, VoxelShape> m = new IdentityHashMap<>(); String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath().substring(8);
            for (BlockState b : getStateDefinition().getPossibleStates()) {
                StringBuilder q = new StringBuilder(id); char sep = '[';
                for (Property<?> p : b.getProperties()) { q.append(sep).append(p.getName()).append('=').append(name(b, p)); sep = ','; }
                if (sep == ',') q.append(']');
                VoxelShape v = Shapes.empty(); for (double[] x : Defs.boxes(Spec.of(q.toString()))) v = Shapes.or(v, Block.box(x[0], x[1], x[2], x[3], x[4], x[5])); m.put(b, v.optimize());
            }
            return m;
        }
        private static <T extends Comparable<T>> String name(BlockState b, Property<T> p) { return p.getName(b.getValue(p)); }
    }
    static class Facing extends Shaped {
        static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        Facing(Properties p) { super(p); registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    }
    static final class Neon extends Facing {
        Neon(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING, BlockStateProperties.HALF); }
    }
    /** Belts carry whatever stands on them. Runs on both sides, so players move smoothly on their own client. */
    static final class Conveyor extends Facing {
        /** Blocks per tick once friction and push balance. */
        static final double SPEED = .12, PUSH = SPEED * .83;
        Conveyor(Properties p) { super(p); }
        @Override public void stepOn(Level l, BlockPos pos, BlockState s, Entity e) {
            if (e.isSpectator()) return; Vec3 v = e.getDeltaMovement(); Direction d = s.getValue(FACING); double along = v.x * d.getStepX() + v.z * d.getStepZ();
            if (along < SPEED * 1.05) e.setDeltaMovement(v.add(d.getStepX() * PUSH, 0, d.getStepZ() * PUSH));
        }
    }
    static class Links extends Shaped {
        Links(Properties p, boolean six) { super(p); BlockState s = defaultBlockState(); for (Property<?> q : s.getProperties()) if (q instanceof BooleanProperty b) s = s.setValue(b, false); registerDefaultState(s); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(BlockStateProperties.NORTH, BlockStateProperties.EAST, BlockStateProperties.SOUTH, BlockStateProperties.WEST); }
    }
    abstract static class Host extends Block implements EntityBlock {
        Host(Properties p) { super(p); }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos pos, CollisionContext c) { return Shapes.empty(); }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState s) { return new StationBlockEntity(pos, s); }
    }
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, 63), ROT = IntegerProperty.create("rot", 0, 23), ROOM = IntegerProperty.create("room", 0, 12);
    /** Free half width around a sign or clock in half blocks; the plate shrinks to it instead of running into a wall. */
    public static final IntegerProperty FIT = IntegerProperty.create("fit", 1, 7);
    static final class Machine extends Host {
        Machine(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(KIND, Facing.FACING); }
    }
    static final class Sign extends Host {
        Sign(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ROT, ROOM, FIT); }
    }
    static final class Clock extends Host {
        Clock(Properties p) { super(p); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ROT, FIT); }
    }
}
