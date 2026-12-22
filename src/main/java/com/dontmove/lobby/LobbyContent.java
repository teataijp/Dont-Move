package com.dontmove.lobby;

import com.dontmove.DontMove;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/** Every block, item and entity of the shuttle. */
public final class LobbyContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DontMove.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DontMove.MODID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES_B = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DontMove.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, DontMove.MODID);
    private static final DeferredRegister<DataComponentType<?>> COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, DontMove.MODID);

    // architecture
    public static final DeferredBlock<Block> IVORY = cube("ivory", 0), IVORY_RIB = cube("ivory_rib", 0), IVORY_BASE = cube("ivory_base", 0), IVORY_LIGHT = cube("ivory_light", 13), IVORY_SILL = cube("ivory_sill", 13),
            WALNUT = cube("walnut", 0), WALNUT_FRAME = cube("walnut_frame", 0), WALNUT_NEON = cube("walnut_neon", 12), PARQUET = cube("parquet", 0), STONE = cube("stone", 0), STONE_INLAY = cube("stone_inlay", 0), STONE_GLOW = cube("stone_glow", 13),
            CARPET = cube("carpet", 0), CARPET_TRIM = cube("carpet_trim", 0), CEILING = cube("ceiling", 0), LIGHT = cube("light", 15), LIGHT_CYAN = cube("light_cyan", 12),
            HULL = cube("hull", 0), HULL_DARK = cube("hull_dark", 0), HULL_STRIPE = cube("hull_stripe", 0), HULL_GRILLE = cube("hull_grille", 0), ENGINE = cube("engine", 15), HULL_LIGHT = cube("hull_light", 12),
            COURT = cube("court", 0), COURT_KEY = cube("court_key", 0), LANE = cube("lane_wood", 0), LANE_ARROW = cube("lane_arrow", 0), LANE_FOUL = cube("lane_foul", 0),
            FOAM = cube("foam", 0);
    public static final DeferredBlock<Block> GLASS = BLOCKS.register("shuttle_glass", () -> new Glass(props(0).noOcclusion().isViewBlocking((s, l, p) -> false)));
    public static final DeferredBlock<Block> FOLIAGE = BLOCKS.register("shuttle_foliage", () -> new Block(props(0).noOcclusion().sound(SoundType.GRASS)));
    public static final DeferredBlock<Block> BLOSSOM = BLOCKS.register("shuttle_blossom", () -> new Block(props(0).noOcclusion().sound(SoundType.GRASS)));
    public static final DeferredBlock<StairBlock> STAIRS = BLOCKS.register("shuttle_stairs", () -> new Steps(WALNUT.get().defaultBlockState(), props(0)));
    public static final DeferredBlock<IronBarsBlock> RAIL = BLOCKS.register("shuttle_rail", () -> new Rail(props(0).noOcclusion()));

    // furniture: collision boxes are given facing north
    public static final DeferredBlock<Block> SOFA = BLOCKS.register("shuttle_sofa", () -> new Sofa(props(0).noOcclusion().sound(SoundType.WOOL)));
    public static final DeferredBlock<Block> TABLE = shaped("table", 0, Block.box(0, 0, 0, 16, 7, 16)), LAMP_TABLE = shaped("lamp_table", 14, Shapes.or(Block.box(0, 0, 0, 16, 7, 16), Block.box(4, 7, 4, 12, 16, 12))),
            PLANTER = shaped("planter", 7, Block.box(0, 0, 0, 16, 16, 16)), PLANTER_TALL = shaped("planter_tall", 7, Block.box(0, 0, 0, 16, 16, 16)), BENCH = shaped("bench", 0, Block.box(0, 0, 0, 16, 8, 16)),
            SCONCE = shaped("sconce", 14, Block.box(5, 3, 10, 11, 14, 16)), PENDANT = shaped("pendant", 15, Block.box(3, 1, 3, 13, 12, 13)), STOOL = shaped("stool", 0, Block.box(3, 0, 3, 13, 11, 13)),
            PLINTH = shaped("plinth", 6, Shapes.block()), GUTTER = shaped("gutter", 0, Shapes.or(Block.box(0, 0, 0, 16, 8, 16), Block.box(0, 8, 0, 1, 15, 16), Block.box(15, 8, 0, 16, 15, 16))),
            PIT = shaped("pit", 0, Block.box(0, 0, 0, 16, 8, 16)), BALL_RACK = shaped("ball_rack", 0, Block.box(0, 0, 2, 16, 9, 16)), COUNTER = shaped("counter", 0, Block.box(0, 0, 4, 16, 16, 12)),
            CUE_RACK = shaped("cue_rack", 0, Block.box(0, 0, 13, 16, 16, 16)), POOL_END = shaped("pool_end", 0, Block.box(0, 0, 0, 16, 14, 16)), MIRROR_GLASS = shaped("mirror_glass", 0, Block.box(0, 0, 0, 16, 16, 1)),
            BANISTER = shaped("banister", 0, Block.box(7, 0, 0, 9, 16, 16)), FRAME = shaped("frame", 0, Block.box(0, 0, 12, 16, 16, 16));
    /** Invisible collision for the rest of a large machine. */
    public static final DeferredBlock<Block> PART = BLOCKS.register("shuttle_part", () -> new Part(props(0).noOcclusion()));

    public static final Map<Machine.Kind, DeferredBlock<MachineBlock>> MACHINES = new EnumMap<>(Machine.Kind.class);
    static { for (Machine.Kind k : Machine.Kind.values()) MACHINES.put(k, BLOCKS.register("shuttle_" + k.id(), () -> new MachineBlock(k, props(k.light).noOcclusion()))); }
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MachineEntity>> MACHINE = ENTITIES_B.register("shuttle_machine",
            () -> BlockEntityType.Builder.of(MachineEntity::new, MACHINES.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> CHARGES = COMPONENTS.register("practice_charges",
            () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final Map<LobbyItem.Kind, DeferredItem<LobbyItem>> GEAR = new EnumMap<>(LobbyItem.Kind.class);
    static { for (LobbyItem.Kind k : LobbyItem.Kind.values()) GEAR.put(k, ITEMS.register("lobby_" + k.id(), () -> new LobbyItem(k))); }

    /** noSave: shuttle stock is recreated after a restart and can never be duplicated by one. */
    public static final DeferredHolder<EntityType<?>, EntityType<LobbyBall>> BASKETBALL = ball(LobbyItem.Kind.BASKETBALL, .44f), BOWLING_BALL = ball(LobbyItem.Kind.BOWLING_BALL, .54f);

    static EntityType<LobbyBall> type(LobbyItem.Kind k) { return (k == LobbyItem.Kind.BASKETBALL ? BASKETBALL : BOWLING_BALL).get(); }

    private LobbyContent() {}

    static void init(IEventBus bus) { BLOCKS.register(bus); ITEMS.register(bus); ENTITIES_B.register(bus); ENTITIES.register(bus); COMPONENTS.register(bus); }

    private static DeferredHolder<EntityType<?>, EntityType<LobbyBall>> ball(LobbyItem.Kind k, float size) {
        return ENTITIES.register("lobby_" + k.id(), () -> EntityType.Builder.<LobbyBall>of((t, l) -> new LobbyBall(t, l, k), MobCategory.MISC).sized(size, size).noSave().fireImmune()
                .clientTrackingRange(8).updateInterval(1).setShouldReceiveVelocityUpdates(false).build("lobby_" + k.id()));
    }

    private static BlockBehaviour.Properties props(int light) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(-1, 3_600_000).noLootTable().pushReaction(PushReaction.BLOCK).sound(SoundType.STONE)
                .isValidSpawn((s, l, p, e) -> false).lightLevel(s -> light);
    }
    private static DeferredBlock<Block> cube(String n, int light) { return BLOCKS.register("shuttle_" + n, () -> new Block(props(light))); }
    private static DeferredBlock<Block> shaped(String n, int light, VoxelShape north) { return BLOCKS.register("shuttle_" + n, () -> new Shaped(props(light).noOcclusion(), s -> north)); }

    /** Turns a shape authored facing north. */
    static VoxelShape turn(VoxelShape s, Direction to) {
        for (int i = (to.get2DDataValue() + 2) & 3; i > 0; i--) {
            VoxelShape[] out = {Shapes.empty()};
            s.forAllBoxes((x0, y0, z0, x1, y1, z1) -> out[0] = Shapes.or(out[0], Shapes.box(1 - z1, y0, x0, 1 - z0, y1, x1)));
            s = out[0];
        }
        return s;
    }

    /** Horizontal facing plus a precomputed shape per state. */
    static class Shaped extends Block implements com.dontmove.api.Interactive {
        static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
        private final Map<BlockState, VoxelShape> shapes = new java.util.HashMap<>();
        Shaped(Properties p, Function<BlockState, VoxelShape> north) {
            super(p);
            registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
            for (BlockState s : stateDefinition.getPossibleStates()) shapes.put(s, turn(north.apply(s), s.getValue(FACING)));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
        /** Collision parts and ends of a large machine answer for their controller; plain furniture has none. */
        @Override public net.minecraft.network.chat.Component prompt(net.minecraft.world.entity.player.Player p, net.minecraft.world.item.ItemStack held, net.minecraft.world.phys.HitResult hit) {
            return MachineBlock.machine(p.level(), hit) instanceof Machine m ? m.prompt(p, held, hit) : null;
        }
        @Override public boolean interact(net.minecraft.server.level.ServerPlayer p, net.minecraft.world.item.ItemStack held, net.minecraft.world.phys.HitResult hit) {
            return Lobby.canPlay(p) && MachineBlock.machine(p.level(), hit) instanceof Machine m && m.interact(p, held, hit);
        }
        @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return shapes == null ? Shapes.block() : shapes.getOrDefault(s, Shapes.block()); }
    }

    /** Seat with a back and optional arms. */
    static final class Sofa extends Shaped {
        static final BooleanProperty LEFT = BooleanProperty.create("left"), RIGHT = BooleanProperty.create("right");
        Sofa(Properties p) {
            super(p, s -> {
                VoxelShape v = Shapes.or(Block.box(0, 0, 0, 16, 8, 16), Block.box(0, 8, 11, 16, 16, 16));
                if (s.getValue(LEFT)) v = Shapes.or(v, Block.box(13, 8, 0, 16, 12, 11));
                if (s.getValue(RIGHT)) v = Shapes.or(v, Block.box(0, 8, 0, 3, 12, 11));
                return v;
            });
            registerDefaultState(defaultBlockState().setValue(LEFT, false).setValue(RIGHT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(LEFT, RIGHT); }
    }

    static final class Glass extends TransparentBlock { Glass(Properties p) { super(p); } }
    static final class Steps extends StairBlock { Steps(BlockState s, Properties p) { super(s, p); } }
    static final class Rail extends IronBarsBlock { Rail(Properties p) { super(p); } }

    static final class Part extends Shaped {
        static final IntegerProperty SHAPE = IntegerProperty.create("shape", 0, 7);
        /** 0 full, 1 table height, 2 half, 3-6 thin plate against north/east/south/west, 7 post. */
        private static final VoxelShape[] S = {Shapes.block(), Block.box(0, 0, 0, 16, 14, 16), Block.box(0, 0, 0, 16, 8, 16), Block.box(0, 0, 0, 16, 16, 2), Block.box(14, 0, 0, 16, 16, 16),
                Block.box(0, 0, 14, 16, 16, 16), Block.box(0, 0, 0, 2, 16, 16), Block.box(4, 0, 4, 12, 16, 12)};
        Part(Properties p) { super(p, s -> S[s.getValue(SHAPE)]); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { super.createBlockStateDefinition(b); b.add(SHAPE); }
        @Override protected RenderShape getRenderShape(BlockState s) { return RenderShape.INVISIBLE; }
        @Override protected boolean propagatesSkylightDown(BlockState s, BlockGetter l, BlockPos p) { return true; }
    }
}
