package com.dontmove.lobby;

import com.dontmove.api.StationService.Anchor;
import com.dontmove.core.Room;
import com.dontmove.lobby.Machine.Kind;
import com.dontmove.station.Canvas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.dontmove.lobby.LobbyContent.*;
import static net.minecraft.core.Direction.*;

/**
 * The passenger shuttle Meridian: where everything is, and how it is drawn into the station template.
 * Ground floor y 89 (feet 90): lounge and window south, hologram hall centre, court north, bowling west, range east.
 * Gallery floor y 95 (feet 96) runs round three sides: pool and strength tester west, arcade and photobooth east.
 */
public final class Shuttle {
    /** A placed machine. parts maps extra block positions to a collision shape index. */
    public record Spot(Kind kind, BlockPos pos, Direction facing, int variant, Map<BlockPos, Integer> parts) {}

    public static final AABB BOUNDS = new AABB(-22, 84, -150, 23, 113, -99);
    /** Everything a person or ball can legitimately be inside of. */
    public static final AABB INTERIOR = new AABB(-18.2, 89, -146.2, 19.2, 102.1, -102.8);
    /** Rim centre of the hoop. */
    public static final Vec3 RIM = new Vec3(.5, 93.15, -140.2);
    /** Head pin spot, and the volume in which balls and bodies meet the pins. */
    public static final Vec3 HEAD_PIN = new Vec3(-14.5, 90, -138.5);
    public static final AABB PINS = new AABB(-17, 89, -143, -12, 92, -136.8), LANE_AREA = new AABB(-17, 89, -143, -12, 92, -122);
    /** Shooters stand south of this line and fire north. */
    public static final Vec3 RANGE_ORIGIN = new Vec3(15.5, 90, -122);
    public static final AABB STAGE = new AABB(15, 95.9, -133, 18, 99, -126);
    public static final AABB MIC_BOOTH = new AABB(14, 90, -116, 19, 94, -112);
    /** Mirror plane, facing +X, and the nook it reflects. */
    public static final double MIRROR_X = -14;
    public static final AABB MIRROR_ZONE = new AABB(-14, 89.9, -116, -11, 93, -111);
    private static final int FLOOR = 89, UP = 95, TOP = 102;

    private static final List<Spot> SPOTS = new ArrayList<>();
    private static final Map<BlockPos, Spot> BY_POS = new HashMap<>();
    static {
        add(Kind.HOLO, 0, 90, -125, SOUTH, 0);
        add(Kind.HOOP, 0, 93, -141, SOUTH, 0, -1, 93, -141, 3, 1, 93, -141, 3, -1, 94, -141, 3, 0, 94, -141, 3, 1, 94, -141, 3);
        add(Kind.LANE, -15, 93, -137, SOUTH, 0);
        int[] table = new int[14 * 4]; int n = 0;
        for (int x = -16; x <= -14; x++) for (int z = -141; z <= -137; z++) if (x != -15 || z != -139) { table[n++] = x; table[n++] = 96; table[n++] = z; table[n++] = 1; }
        add(Kind.POOL, -15, 96, -139, NORTH, 0, table);
        add(Kind.BAG, -17, 96, -129, EAST, 0, -17, 97, -129, 7, -17, 98, -129, 7, -16, 97, -129, 7);
        for (int i = 0; i < 4; i++) add(Kind.ARCADE, 18, 96, -143 + i * 2, WEST, new int[]{0, 1, 2, 1}[i], 18, 97, -143 + i * 2, 0);
        add(Kind.BOOTH, 12, 96, -130, EAST, 0, 12, 97, -130, 7);
        add(Kind.RANGE, 15, 94, -122, SOUTH, 0);
        add(Kind.RACK, 17, 90, -119, WEST, 0, 17, 91, -119, 0);
        for (int i = 0; i < 3; i++) add(Kind.VENDING, -18, 90, -111 + i, EAST, i, -18, 91, -111 + i, 0);
        add(Kind.MIRROR, -15, 91, -114, EAST, 0);
        add(Kind.MIC, 18, 91, -115, WEST, 0);
        add(Kind.BOARD, 18, 92, -111, WEST, 0);
        add(Kind.TERMINAL, 15, 90, -108, WEST, 0);
    }
    private static void add(Kind k, int x, int y, int z, Direction f, int variant, int... parts) {
        Map<BlockPos, Integer> m = new LinkedHashMap<>();
        for (int i = 0; i < parts.length; i += 4) m.put(new BlockPos(parts[i], parts[i + 1], parts[i + 2]), parts[i + 3]);
        Spot s = new Spot(k, new BlockPos(x, y, z), f, variant, m);
        SPOTS.add(s); BY_POS.put(s.pos, s);
        for (BlockPos p : m.keySet()) BY_POS.put(p, s);
    }

    public static final List<Anchor> ANCHORS;
    static {
        List<Anchor> l = new ArrayList<>();
        for (int i = 0; i < 12; i++) { double a = Math.PI * (i + .5) / 6; l.add(new Anchor("shuttle/hall" + i, Room.ATRIUM, new Vec3(.5 + Math.sin(a) * 5, 90, -124.5 - Math.cos(a) * 5), (i * 30 + 15) % 360)); }
        for (int i = 0; i < 4; i++) l.add(new Anchor("shuttle/lounge" + i, Room.ATRIUM, new Vec3(-4.5 + i * 3 + (i > 1 ? 1 : 0), 90, -115.5), 0));
        ANCHORS = List.copyOf(l);
    }

    private Shuttle() {}

    public static List<Spot> spots() { return SPOTS; }
    static @Nullable Spot spot(BlockPos p) { return BY_POS.get(p); }

    /** Machines whose chunks are loaded. */
    public static List<Machine> machines(ServerLevel l) {
        List<Machine> out = new ArrayList<>();
        for (Spot s : SPOTS) if (l.isLoaded(s.pos) && l.getBlockEntity(s.pos) instanceof MachineEntity e) out.add(e.machine());
        return out;
    }
    public static @Nullable <T extends Machine> T machine(ServerLevel l, Class<T> type) {
        for (Spot s : SPOTS) if (s.kind == FIXED.get(type)) return l.isLoaded(s.pos) && l.getBlockEntity(s.pos) instanceof MachineEntity e && type.isInstance(e.machine()) ? type.cast(e.machine()) : null;
        return null;
    }
    private static final Map<Class<?>, Kind> FIXED = Map.of(Hoop.class, Kind.HOOP, BowlingLane.class, Kind.LANE, PracticeRange.class, Kind.RANGE, StrengthBag.class, Kind.BAG, PhotoBooth.class, Kind.BOOTH, PoolTable.class, Kind.POOL, Amenities.Board.class, Kind.BOARD);

    /** Cradles, as the bottom centre of a resting ball. */
    public static List<Vec3> homes(LobbyItem.Kind k) { return k == LobbyItem.Kind.BASKETBALL ? COURT_RACK : LANE_RACK; }
    private static final List<Vec3> COURT_RACK = List.of(new Vec3(-4.5, 90.5625, -140.5875), new Vec3(-3.5, 90.5625, -140.5875), new Vec3(-2.5, 90.5625, -140.5875)),
            LANE_RACK = List.of(new Vec3(-17.5875, 90.5625, -120.5), new Vec3(-17.5875, 90.5625, -119.5), new Vec3(-17.5875, 90.5625, -118.5));

    /** Fell out of or off the shuttle rather than being somewhere on the station. */
    static boolean overboard(Vec3 p) { return Math.abs(p.x) < 60 && p.z < (com.dontmove.core.Layout.now() == com.dontmove.core.Layout.PRIME ? -96 : -62); }

    // ------------------------------------------------------------------ drawing

    private static int inset(int x) { x = Math.abs(x); return x <= 10 ? 0 : x <= 13 ? 1 : x <= 15 ? 2 : x == 16 ? 3 : x == 17 ? 4 : 5; }
    static boolean inside(int x, int y, int z) {
        return y > FLOOR && y < TOP && Math.abs(x) <= (y == TOP - 1 ? 17 : 18) && z >= (Math.abs(x) == 18 ? -145 : -146) && z <= -104 - inset(x);
    }
    private static boolean touches(int x, int y, int z, java.util.function.Predicate<int[]> t) {
        for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) if (t.test(new int[]{x + dx, y + dy, z + dz})) return true;
        return false;
    }

    static void draw(Canvas c) {
        c.fill(-22, 84, -150, 22, 112, -100, Blocks.AIR.defaultBlockState());
        hull(c);
        floors(c);
        structure(c);
        activities(c);
        furnish(c);
        for (Spot s : SPOTS) {
            c.set(s.pos.getX(), s.pos.getY(), s.pos.getZ(), face(MACHINES.get(s.kind).get(), s.facing).setValue(MachineBlock.SKIN, s.variant));
            s.parts.forEach((p, shape) -> { if (!c.get(p.getX(), p.getY(), p.getZ()).is(POOL_END.get())) c.set(p.getX(), p.getY(), p.getZ(), PART.get().defaultBlockState().setValue(Part.SHAPE, shape)); });
        }
        rails(c);
    }

    private static BlockState face(Block b, Direction d) { return b.defaultBlockState().setValue(Shaped.FACING, d); }

    private static void hull(Canvas c) {
        for (int x = -20; x <= 20; x++) for (int y = 87; y <= 104; y++) for (int z = -149; z <= -101; z++) {
            if (inside(x, y, z)) continue;
            if (touches(x, y, z, p -> inside(p[0], p[1], p[2]))) c.set(x, y, z, lining(x, y, z));
        }
        for (int x = -21; x <= 21; x++) for (int y = 86; y <= 105; y++) for (int z = -149; z <= -100; z++) {
            if (inside(x, y, z) || touches(x, y, z, p -> inside(p[0], p[1], p[2]))) continue;
            int fx = x, fy = y, fz = z;
            if (!touches(x, y, z, p -> Math.abs(p[0] - fx) + Math.abs(p[1] - fy) + Math.abs(p[2] - fz) < 2 && touches(p[0], p[1], p[2], q -> inside(q[0], q[1], q[2])))) continue;
            if (Math.abs(x) == 20 && c.get(x - Integer.signum(x), y, z).is(GLASS.get()) || z == -148 && c.get(x, y, z + 1).is(GLASS.get())
                    || z >= -108 && y > FLOOR + 1 && y < TOP - 1 && z > -104 - inset(x)) continue;
            c.set(x, y, z, y == 90 ? HULL_STRIPE.get() : y == 89 && Math.floorMod(x + z, 4) != 0 ? HULL_LIGHT.get() : y <= 88 ? HULL_DARK.get() : z % 9 == 0 && y == 96 && Math.abs(x) == 20 ? HULL_LIGHT.get() : Math.abs(x) == 20 && y > 91 && y < 95 && z < -118 ? (y == 93 ? HULL_LIGHT : HULL_DARK).get() : HULL.get());
        }
        // keel, with landing lights
        for (int x = -13; x <= 13; x++) for (int z = -146; z <= -108; z++) {
            int edge = Math.min(13 - Math.abs(x), Math.min(z + 146, -108 - z));
            c.set(x, 86, z, HULL_DARK.get());
            if (edge >= 2) c.set(x, 85, z, Math.abs(x) == 7 && z % 6 == 0 ? HULL_LIGHT.get() : HULL_DARK.get());
            if (edge >= 5) c.set(x, 84, z, Math.abs(x) <= 1 ? HULL_GRILLE.get() : HULL_DARK.get());
        }
        // brow over the great window and chin below it, following its curve
        for (int x = -16; x <= 16; x++) for (int k = 0; k < 3; k++) {
            int z = -101 - inset(x) + k, a = Math.abs(x);
            if (z > -100 || a > 16 - k * 2) continue;
            c.set(x, 103, z, k == 2 ? HULL_STRIPE.get() : HULL.get()); if (k < 2) c.set(x, 104, z - 1, HULL.get());
            c.set(x, 88, z, k == 2 ? HULL_STRIPE.get() : HULL.get()); if (k < 2) c.set(x, 87, z, k == 1 ? HULL_LIGHT.get() : HULL_DARK.get()); if (k < 1) c.set(x, 86, z, HULL_DARK.get());
        }
        for (int s = -1; s <= 1; s += 2) for (int z = -145; z <= -110; z++) if (Math.floorMod(z, 4) != 0) c.set(s * 17, 104, z, HULL_LIGHT.get());
        // twin engine nacelles
        for (int side = -1; side <= 1; side += 2) for (int z = -149; z <= -128; z++) for (int u = -2; u <= 2; u++) for (int v = -3; v <= 3; v++) {
            if (Math.abs(u) + Math.abs(v) > 4 || z > -131 && Math.abs(u) + Math.abs(v) > 3 - (z + 130)) continue;
            int x = side * (20 + u), y = 91 + v;
            if (Math.abs(x) < 20 || Math.abs(x) > 22) continue;
            boolean core = Math.abs(u) + Math.abs(v) <= 2;
            c.set(x, y, z, z == -149 ? (core ? ENGINE.get() : HULL_DARK.get()) : z == -128 ? HULL_GRILLE.get() : z == -147 || z == -132 ? HULL_STRIPE.get() : v == 0 && Math.abs(x) == 22 && z % 4 != 0 ? HULL_LIGHT.get() : HULL.get());
        }
        for (int x = -12; x <= 12; x++) for (int y = 91; y <= 93; y++) c.set(x, y, -149, Math.abs(x) % 6 == 0 || y != 92 ? HULL_DARK.get() : ENGINE.get());
        // roof spine and swept tail fins
        for (int z = -146; z <= -112; z++) for (int x = -3; x <= 3; x++) { c.set(x, 104, z, Math.abs(x) == 3 ? HULL_STRIPE.get() : HULL.get()); if (Math.abs(x) <= 1 && z < -116) c.set(x, 105, z, z % 5 == 0 ? HULL_LIGHT.get() : HULL_DARK.get()); }
        for (int side = -1; side <= 1; side += 2) for (int h = 0; h < 8; h++) for (int z = -148 + h / 3; z <= -138 - h; z++) {
            c.set(side * (13 + h / 2), 104 + h, z, z == -138 - h ? HULL_STRIPE.get() : h == 7 ? HULL_LIGHT.get() : HULL.get());
            if (h == 0) c.set(side * 14, 104, z, HULL.get());
        }
    }

    private static Block lining(int x, int y, int z) {
        int a = Math.abs(x);
        if (y == FLOOR) return PARQUET.get();
        if (y >= TOP || y == TOP - 1 && a >= 18) return y == TOP && (a == 5 || a == 6 || a == 14 || a == 15) && Math.floorMod(z, 7) > 1 ? LIGHT.get() : z % 7 == 0 ? IVORY_RIB.get() : CEILING.get();
        boolean south = z > -104 - inset(x);
        if (south) return y == 90 ? IVORY_SILL.get() : y == 101 || a == 6 || a == 14 || a >= 18 ? y > 91 && y < 100 && a == 14 ? IVORY_LIGHT.get() : IVORY.get() : GLASS.get();
        if (z <= -147) return y > 96 && y < 101 && a <= 15 && a % 5 != 0 ? GLASS.get() : a % 5 == 0 && y > 96 ? IVORY_RIB.get() : IVORY.get();
        if (y == 90 || y == 96) return IVORY_BASE.get();
        if (y > 96 && y < 101) {
            boolean solid = z < -117 && (x > 0 ? z > -146 && z < -118 : z < -136 || z > -132 && z < -125);
            if (!solid) return Math.floorMod(z, 6) == 0 ? IVORY_RIB.get() : GLASS.get();
        }
        if (y > 96 && x > 0 && z > -147 && z < -133) return y == 99 ? WALNUT_NEON.get() : WALNUT_FRAME.get();
        if (y > 96 && x < 0 && (z < -135 || z > -133 && z < -124)) return y == 97 ? WALNUT_FRAME.get() : WALNUT.get();
        if (y > 96 && x > 0 && z < -118) return WALNUT.get();
        return Math.floorMod(z, 6) == 0 && y < 95 && z > -118 ? IVORY_LIGHT.get() : IVORY.get();
    }

    private static void floors(Canvas c) {
        for (int x = -10; x <= 10; x++) for (int z = -131; z <= -116; z++) {
            double r = Math.hypot(x, z + 125);
            c.set(x, FLOOR, z, r >= 6.6 && r < 7.6 ? STONE_GLOW.get() : r >= 3.5 && r < 4.4 || r >= 8.6 && r < 9.4 ? STONE_INLAY.get() : STONE.get());
        }
        for (int x = -7; x <= 7; x++) for (int z = -114; z <= -106; z++) c.set(x, FLOOR, z, Math.abs(x) == 7 || z == -114 || z == -106 ? CARPET_TRIM.get() : CARPET.get());
        for (int x = -10; x <= 10; x++) for (int z = -141; z <= -132; z++)
            c.set(x, FLOOR, z, Math.abs(x) == 10 || z == -132 ? (Math.abs(x) == 10 && z % 3 == 0 || z == -132 && Math.abs(x) % 5 == 0 ? STONE_GLOW : STONE_INLAY).get() : Math.abs(x) <= 2 && z <= -136 ? COURT_KEY.get() : COURT.get());
        // lane, gutters and pit
        for (int z = -141; z <= -122; z++) for (int x = -17; x <= -13; x++)
            c.set(x, FLOOR, z, z == -122 ? LANE_FOUL.get().defaultBlockState() : x == -17 || x == -13 ? face(GUTTER.get(), NORTH) : (z == -128 && x == -15 || z == -127 && x != -15 ? LANE_ARROW.get() : LANE.get()).defaultBlockState());
        for (int x = -17; x <= -13; x++) for (int z = -143; z <= -142; z++) c.set(x, FLOOR, z, face(PIT.get(), NORTH));
        for (int x = 12; x <= 17; x++) for (int z = -143; z <= -121; z++) c.set(x, FLOOR, z, z >= -122 ? STONE_INLAY.get() : FOAM.get());
        for (int z = -142; z <= -124; z++) { if (z % 3 == 0) for (int x = 13; x <= 17; x++) c.set(x, FLOOR, z, STONE_GLOW.get()); }
        // gallery
        for (int x = -18; x <= 18; x++) for (int z = -146; z <= -118; z++) {
            int a = Math.abs(x);
            if (!(a >= 11 || z <= -142 || a >= 7 && z >= -121)) continue;
            boolean edge = a == 11 && z > -142 && z < -121 || z == -142 && a < 11 || a == 7 && z >= -121 || z == -118 || z == -121 && a < 11;
            c.set(x, UP, z, edge ? IVORY_SILL.get() : PARQUET.get());
        }
        for (int z = -132; z <= -127; z++) for (int x = 15; x <= 18; x++) c.set(x, UP, z, CARPET.get());
        for (int z = -132; z <= -126; z++) for (int x = -17; x <= -13; x++) c.set(x, UP, z, CARPET.get());
    }

    private static void structure(Canvas c) {
        BlockState walnut = WALNUT.get().defaultBlockState();
        // service core behind the court, lane machinery and range backstop
        c.fill(-11, 90, -146, 11, 94, -142, walnut);
        c.fill(-18, 90, -146, -12, 94, -144, walnut); c.fill(12, 90, -146, 18, 94, -144, FOAM.get().defaultBlockState());
        for (int x = -11; x <= 11; x++) for (int y = 90; y <= 94; y++)
            c.set(x, y, -142, y == 90 ? IVORY_BASE.get() : Math.abs(x) == 8 || Math.abs(x) == 2 ? IVORY_LIGHT.get() : y == 94 ? IVORY.get() : WALNUT_FRAME.get());
        c.fill(-18, 90, -143, -18, 94, -122, walnut); c.fill(18, 90, -143, 18, 94, -121, FOAM.get().defaultBlockState());
        for (int z = -143; z <= -122; z++) for (int s = -1; s <= 1; s += 2) {
            c.set(12 * s, 90, z, WALNUT_FRAME.get()); c.fill(12 * s, 91, z, 12 * s, 93, z, GLASS.get().defaultBlockState()); c.set(12 * s, 94, z, IVORY.get());
            if (Math.floorMod(z, 6) == 4) c.fill(11 * s, 90, z, 11 * s, 94, z, IVORY_RIB.get().defaultBlockState());
        }
        for (int z = -142; z <= -124; z += 3) { c.fill(18, 91, z, 18, 93, z, IVORY_LIGHT.get().defaultBlockState()); c.fill(-18, 91, z, -18, 93, z, IVORY_LIGHT.get().defaultBlockState()); }
        for (int s = -1; s <= 1; s += 2) {
            c.fill(7 * s, 90, -121, 7 * s, 94, -121, IVORY_RIB.get().defaultBlockState());
            c.set(7 * s, 92, -121, IVORY_LIGHT.get());
            for (int x = 12; x <= 18; x++) for (int y = 90; y <= UP; y++) c.set(x * s, y, -117, y == UP ? IVORY_RIB.get() : y == 90 ? IVORY_BASE.get() : WALNUT_FRAME.get());
            // stairs with ivory stringers
            for (int k = 0; k < 6; k++) {
                int y = 90 + k, z = -112 - k;
                for (int x = 8; x <= 10; x++) { c.set(x * s, y, z, STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, NORTH)); if (k > 0) c.fill(x * s, 90, z, x * s, y - 1, z, walnut); }
                for (int x = 7; x <= 11; x += 4) { c.fill(x * s, 90, z, x * s, y, z, (k == 3 ? IVORY_LIGHT : IVORY).get().defaultBlockState()); c.set(x * s, y, z, IVORY.get()); c.set(x * s, y + 1, z, face(BANISTER.get(), NORTH)); }
            }
        }
        // light bars over the court
        for (int s = -1; s <= 1; s += 2) for (int z = -140; z <= -133; z++) { c.set(5 * s, 99, z, LIGHT.get()); c.set(5 * s, 100, z, IVORY_RIB.get()); if (z % 4 == 0) c.set(5 * s, 101, z, IVORY.get()); }
        // chandelier
        for (int x = -7; x <= 7; x++) for (int z = -132; z <= -118; z++) {
            double r = Math.hypot(x, z + 125);
            if (r >= 4.6 && r < 6.4) { c.set(x, 99, z, LIGHT.get()); c.set(x, 100, z, IVORY_RIB.get()); if (x == 0 || z == -125) c.set(x, 101, z, IVORY.get()); }
        }
    }

    private static void activities(Canvas c) {
        for (int x = -5; x <= -3; x++) c.set(x, 90, -141, face(BALL_RACK.get(), SOUTH));
        for (int z = -121; z <= -119; z++) c.set(-18, 90, z, face(BALL_RACK.get(), EAST));
        for (int x = -17; x <= -13; x++) for (int y = 92; y <= 94; y++) c.set(x, y, -137, y == 92 ? IVORY_RIB.get() : WALNUT_FRAME.get());
        for (int x = 13; x <= 17; x++) { c.set(x, 90, -122, face(COUNTER.get(), SOUTH)); c.set(x, 94, -122, IVORY_RIB.get()); }
        for (int x = -16; x <= -14; x++) { c.set(x, 96, -141, face(x == -15 ? POOL_END.get() : PART.get(), NORTH)); c.set(x, 96, -137, face(x == -15 ? POOL_END.get() : PART.get(), SOUTH)); }
        c.set(-18, 97, -142, face(CUE_RACK.get(), EAST));
        for (int z = -112; z <= -109; z++) for (int y = 91; y <= 93; y++) c.set(18, y, z, face(FRAME.get(), WEST));
        // mirror: the recess behind the glass repeats the nook in front of it
        c.fill(-18, 90, -116, -15, 94, -112, walnutFrame()); c.fill(-17, 90, -116, -15, 92, -113, Blocks.AIR.defaultBlockState());
        for (int z = -116; z <= -112; z += 4) c.fill(-15, 90, z, -15, 93, z, IVORY.get().defaultBlockState());
        for (int z = -115; z <= -113; z++) { for (int y = 90; y <= 92; y++) c.set(-15, y, z, face(MIRROR_GLASS.get(), EAST)); c.set(-15, 93, z, LIGHT.get()); c.set(-16, 93, z, LIGHT.get()); }
        for (int z = -116; z <= -112; z++) { c.fill(-18, 90, z, -18, 92, z, IVORY.get().defaultBlockState()); for (int x = -18; x <= -12; x++) c.set(x, FLOOR, z, PARQUET.get()); }
        // microphone booth
        for (int x = 14; x <= 18; x++) { for (int y = 90; y <= 93; y++) c.set(x, y, -112, x == 14 ? IVORY.get() : GLASS.get()); for (int z = -116; z <= -112; z++) c.set(x, 94, z, x == 16 && z != -112 ? LIGHT.get() : IVORY.get()); for (int z = -116; z <= -113; z++) c.set(x, FLOOR, z, CARPET.get()); }
        c.fill(14, 90, -116, 14, 93, -116, IVORY.get().defaultBlockState()); c.set(14, 93, -115, IVORY.get()); c.set(14, 93, -114, IVORY.get()); c.set(14, 93, -113, IVORY.get()); c.fill(14, 90, -113, 14, 92, -113, GLASS.get().defaultBlockState());
        for (int y = 90; y <= 93; y++) for (int z = -116; z <= -113; z++) if (y != 91 || z != -115) c.set(19, y, z, FOAM.get());
    }
    private static BlockState walnutFrame() { return WALNUT_FRAME.get().defaultBlockState(); }

    private static void furnish(Canvas c) {
        // hologram plinth
        for (int x = -2; x <= 2; x++) for (int z = -127; z <= -123; z++) if (Math.abs(x) + Math.abs(z + 125) < 4) c.set(x, 90, z, face((Math.max(Math.abs(x), Math.abs(z + 125)) == 2 ? BENCH : PLINTH).get(), Math.abs(x) == 2 ? (x < 0 ? WEST : EAST) : z < -125 ? NORTH : SOUTH));
        // lounge
        sofa(c, -5, 90, -113, 3, SOUTH); sofa(c, 3, 90, -113, 3, SOUTH);
        sofa(c, -7, 90, -110, 3, EAST); sofa(c, 7, 90, -110, 3, WEST);
        c.set(-4, 90, -110, face(LAMP_TABLE.get(), NORTH)); c.set(-3, 90, -110, face(TABLE.get(), NORTH)); c.set(4, 90, -110, face(LAMP_TABLE.get(), NORTH)); c.set(3, 90, -110, face(TABLE.get(), NORTH));
        for (int x : new int[]{-9, -8, 8, 9}) c.set(x, 90, -104, face(BENCH.get(), SOUTH));
        for (int x : new int[]{-2, -1, 0, 1, 2}) c.set(x, 90, -105, face(BENCH.get(), SOUTH));
        tree(c, -10, 90, -106, false); tree(c, 10, 90, -106, true);
        for (int s = -1; s <= 1; s += 2) {
            for (int z : new int[]{-137, -131}) { c.set(11 * s, 90, z, face(PLANTER.get(), NORTH)); c.set(11 * s, 94, z - 1, FOLIAGE.get()); c.set(11 * s, 94, z, (z == -131 ? BLOSSOM : FOLIAGE).get()); }
            sofa(c, 11 * s, 90, -126, 3, s < 0 ? EAST : WEST);
            for (int z : new int[]{-140, -134, -128}) { int y = 92; c.set(10 * s, y, z, face(SCONCE.get(), s < 0 ? EAST : WEST)); }
            for (int z : new int[]{-140, -132, -125}) c.set(s < 0 ? -15 : 13, 94, z, face(PENDANT.get(), NORTH));
            c.set(15 * s, 94, -119, face(PENDANT.get(), NORTH));
            c.set(9 * s, 94, -119, face(PENDANT.get(), NORTH));
        }
        c.set(17, 94, -136, face(PENDANT.get(), NORTH)); c.set(17, 94, -128, face(PENDANT.get(), NORTH));
        // galleries
        for (int z : new int[]{-139, -133, -128, -122}) for (int s = -1; s <= 1; s += 2) c.set(s * 14, 101, z, face(PENDANT.get(), NORTH));
        for (int x : new int[]{-8, 0, 8}) c.set(x, 101, -145, face(PENDANT.get(), NORTH));
        sofa(c, -18, 96, -124, 3, EAST); c.set(-16, 96, -123, face(TABLE.get(), NORTH));
        sofa(c, -9, 96, -146, 4, SOUTH); sofa(c, 6, 96, -146, 4, SOUTH);
        c.set(-7, 96, -144, face(TABLE.get(), NORTH)); c.set(7, 96, -144, face(LAMP_TABLE.get(), NORTH));
        for (int x : new int[]{-3, 3}) c.set(x, 96, -145, face(STOOL.get(), NORTH));
        for (int x : new int[]{-1, 0, 1}) c.set(x, 96, -146, face(COUNTER.get(), SOUTH));
        c.set(-12, 96, -145, face(PLANTER.get(), NORTH)); c.set(12, 96, -145, face(PLANTER.get(), NORTH)); c.set(-18, 96, -132, face(PLANTER.get(), NORTH)); c.set(18, 96, -119, face(PLANTER.get(), NORTH)); c.set(-18, 96, -119, face(PLANTER.get(), NORTH));
        for (int z : new int[]{-142, -140, -138}) c.set(16, 96, z, Blocks.AIR.defaultBlockState());
        // greenery spilling over the landing
        for (int s = -1; s <= 1; s += 2) { c.set(13 * s, 94, -116, Blocks.AIR.defaultBlockState()); c.set(17 * s, 96, -117, FOLIAGE.get()); c.set(16 * s, 96, -117, BLOSSOM.get()); c.set(15 * s, 96, -117, FOLIAGE.get()); }
    }

    /** A seat row starting at its lowest x or z. */
    private static void sofa(Canvas c, int x, int y, int z, int n, Direction look) {
        boolean alongX = look.getAxis() == Axis.Z, leftHigh = look == NORTH || look == EAST;
        for (int i = 0; i < n; i++) {
            boolean lo = i == 0, hi = i == n - 1;
            c.set(alongX ? x + i : x, y, alongX ? z : z + i, face(SOFA.get(), look).setValue(Sofa.LEFT, leftHigh ? hi : lo).setValue(Sofa.RIGHT, leftHigh ? lo : hi));
        }
    }

    private static void tree(Canvas c, int x, int y, int z, boolean bloom) {
        c.set(x, y, z, face(PLANTER_TALL.get(), NORTH));
        c.set(x, y + 1, z, PART.get().defaultBlockState().setValue(Part.SHAPE, 7));
        c.set(x, y + 2, z, FOLIAGE.get());
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 0; dy < 3; dy++) {
            double r = Math.sqrt(dx * dx + dz * dz + (dy - .8) * (dy - .8) * 1.6);
            if (r > 2.05 || !inside(x + dx, y + 3 + dy, z + dz)) continue;
            c.set(x + dx, y + 3 + dy, z + dz, (bloom && (dx * 3 + dz * 5 + dy * 7 & 3) == 0 ? BLOSSOM : FOLIAGE).get());
        }
    }

    private static void rails(Canvas c) {
        BlockState r = RAIL.get().defaultBlockState();
        List<int[]> at = new ArrayList<>();
        for (int s = -1; s <= 1; s += 2) {
            for (int z = -141; z <= -122; z++) at.add(new int[]{11 * s, 96, z});
            for (int x = 7; x <= 10; x++) at.add(new int[]{x * s, 96, -121});
            for (int z = -120; z <= -118; z++) at.add(new int[]{7 * s, 96, z});
            for (int x = 11; x <= 18; x++) at.add(new int[]{x * s, 96, -118});
        }
        for (int x = -11; x <= 11; x++) at.add(new int[]{x, 96, -142});
        for (int[] p : at) c.set(p[0], p[1], p[2], r);
        for (int x = -22; x <= 22; x++) for (int z = -147; z <= -103; z++) for (int y = 90; y <= 97; y++) {
            if (!c.get(x, y, z).is(RAIL.get())) continue;
            BlockState s = r;
            for (Direction d : Plane.HORIZONTAL) {
                BlockState o = c.get(x + d.getStepX(), y, z + d.getStepZ()), below = c.get(x + d.getStepX(), y - 1, z + d.getStepZ()), above = c.get(x + d.getStepX(), y + 1, z + d.getStepZ());
                boolean stair = d.getAxis() == Axis.Z && (below.is(RAIL.get()) || above.is(RAIL.get()));
                boolean solid = o.is(IVORY.get()) || o.is(IVORY_BASE.get()) || o.is(IVORY_RIB.get());
                s = s.setValue(d == NORTH ? CrossCollisionBlock.NORTH : d == SOUTH ? CrossCollisionBlock.SOUTH : d == EAST ? CrossCollisionBlock.EAST : CrossCollisionBlock.WEST, o.is(RAIL.get()) || stair || solid);
            }
            c.set(x, y, z, s);
        }
    }
}
