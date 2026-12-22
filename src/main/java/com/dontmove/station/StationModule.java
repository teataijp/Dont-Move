package com.dontmove.station;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.dontmove.api.StationService;
import com.dontmove.core.Room;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/** Station blocks, template, chunk generator, hazards and vents. GRAYBOX: the station specialist replaces the parts below. */
public final class StationModule {
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS = DeferredRegister.create(Registries.CHUNK_GENERATOR, DontMove.MODID);
    static { GENERATORS.register("station", () -> StationChunkGenerator.CODEC); }

    private StationModule() {}

    public static void init(IEventBus modBus) {
        GENERATORS.register(modBus);
        StationTemplate.addPart(0, StationModule::graybox);
        Services.station = new Graybox();
    }

    private static void graybox(Canvas c) {
        var floor = Blocks.WHITE_CONCRETE.defaultBlockState(); var wall = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(); var lamp = Blocks.SEA_LANTERN.defaultBlockState();
        for (int x = -56; x <= 56; x++) for (int z = -56; z <= 56; z++) {
            double r = Math.hypot(x, z);
            if (r > 56) continue;
            c.set(x, StationTemplate.FLOOR, z, floor);
            c.set(x, StationTemplate.FLOOR + 12, z, x % 6 == 0 && z % 6 == 0 ? lamp : wall);
            if (r > 55) c.fill(x, 64, z, x, 74, z, wall);
        }
        int z0 = StationTemplate.SHUTTLE_Z, f = StationTemplate.SHUTTLE_FLOOR;
        c.shell(-19, f, z0 - 22, 19, f + 12, z0 + 22, wall);
        for (int x = -16; x <= 16; x += 8) for (int z = z0 - 18; z <= z0 + 18; z += 8) c.set(x, f, z, lamp);
    }

    private static final class Graybox implements StationService {
        private final List<Anchor> spawn = ring("spawn", 9, 0, 64), lobby = ring("lobby", 5, StationTemplate.SHUTTLE_Z, StationTemplate.SHUTTLE_FLOOR + 1);
        private static List<Anchor> ring(String n, double r, int cz, int y) {
            List<Anchor> out = new ArrayList<>();
            for (int i = 0; i < 12; i++) { double a = Math.PI * i / 6; out.add(new Anchor(n + i, Room.ATRIUM, new Vec3(Math.sin(a) * r + .5, y, cz - Math.cos(a) * r + .5), i * 30 + 180)); }
            return List.copyOf(out);
        }
        @Override public boolean isStation(Level level) {
            if (level instanceof net.minecraft.server.level.ServerLevel s) return s.getChunkSource().getGenerator() instanceof StationChunkGenerator;
            return level != null && level.dimensionTypeRegistration().is(DontMove.id("orbit"));
        }
        @Override public List<Anchor> spawnAnchors() { return spawn; }
        @Override public List<Anchor> lobbyAnchors() { return lobby; }
    }
}
