package com.dontmove.dev;

import com.dontmove.lobby.*;
import com.google.gson.Gson;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Consumer;

/** Writes the live shuttle and everything its machines draw to JSON, for tools/preview. The drawing code is the client's own. */
final class LobbyDump {
    /** Client copies that already know an earlier state, so that what happened since shows up as news. */
    static final Map<BlockPos, MachineEntity> PRIMED = new HashMap<>();
    static MachineEntity copy(ServerLevel l, BlockPos p) {
        MachineEntity c = PRIMED.computeIfAbsent(p, k -> { MachineEntity n = new MachineEntity(k, l.getBlockState(k)); n.setLevel(l); return n; });
        c.accept(((net.minecraft.nbt.ByteArrayTag) ((MachineEntity) l.getBlockEntity(p)).getUpdateTag(l.registryAccess()).get("state")).getAsByteArray());
        return c;
    }

    static void write(ServerLevel l, Path out, List<LobbyBall> balls) throws Exception {
        Map<String, Object> o = new LinkedHashMap<>();
        int x0 = -26, y0 = 82, z0 = -153, nx = 53, ny = 34, nz = 57;
        List<Map<String, Object>> palette = new ArrayList<>(); Map<BlockState, Integer> ids = new HashMap<>(); int[] cells = new int[nx * ny * nz];
        for (int y = 0; y < ny; y++) for (int z = 0; z < nz; z++) for (int x = 0; x < nx; x++) {
            BlockPos p = new BlockPos(x0 + x, y0 + y, z0 + z); BlockState s = l.getBlockState(p);
            cells[(y * nz + z) * nx + x] = ids.computeIfAbsent(s, k -> {
                Map<String, String> props = new LinkedHashMap<>();
                k.getValues().forEach((a, b) -> props.put(a.getName(), b.toString().toLowerCase(Locale.ROOT)));
                palette.add(Map.of("id", BuiltInRegistries.BLOCK.getKey(k.getBlock()).toString(), "props", props, "light", k.getLightEmission(l, p), "solid", k.isSolidRender(l, p)));
                return palette.size() - 1;
            });
        }
        o.put("origin", new int[]{x0, y0, z0}); o.put("size", new int[]{nx, ny, nz}); o.put("palette", palette); o.put("cells", cells);
        List<Map<String, Object>> draws = new ArrayList<>();
        for (Shuttle.Spot s : Shuttle.spots()) {
            MachineEntity real = (MachineEntity) l.getBlockEntity(s.pos()), copy = copy(l, s.pos());
            for (int i = 0; i < (s.kind() == Machine.Kind.RANGE ? 2 : 12); i++) copy.machine().clientTick();
            copy.machine().draw(new Rec(s.pos(), s.kind().id(), draws), new View(real.machine().user() == null ? new UUID(0, 0) : real.machine().user(), 0, s.kind() == Machine.Kind.POOL && real.machine().user() != null ? l.getPlayerByUUID(real.machine().user()).getYRot() : 0, .5f, .55f, 0));
        }
        for (LobbyBall b : balls) draws.add(Map.of("t", "model", "kind", "ball", "id", b.kind.id(), "m", new Matrix4f().translate((float) b.getX(), (float) b.getY() + b.radius, (float) b.getZ()).scale(b.radius * 2).translate(-.5f, -.5f, -.5f).get(new float[16])));
        o.put("draws", draws); PRIMED.clear();
        Files.writeString(out, new Gson().toJson(o));
    }

    private record Rec(BlockPos pos, String kind, List<Map<String, Object>> out) implements Sink {
        private float[] abs(Matrix4f m) { return new Matrix4f().translate(pos.getX(), pos.getY(), pos.getZ()).mul(m).get(new float[16]); }
        @Override public void model(String id, Matrix4f m, boolean bright) { out.add(Map.of("t", "model", "kind", kind, "id", id, "m", abs(m), "bright", bright)); }
        @Override public void glow(Matrix4f m, float[] q, int c) { out.add(Map.of("t", "glow", "kind", kind, "m", abs(m), "q", q.clone(), "c", c)); }
        @Override public void label(String s, float x, float y, float z, float scale, int c) { out.add(Map.of("t", "label", "kind", kind, "s", s, "p", new float[]{pos.getX() + x, pos.getY() + y, pos.getZ() + z}, "scale", scale, "c", c)); }
        @Override public void figure(Figure f, Matrix4f m) { out.add(Map.of("t", "figure", "kind", kind, "m", abs(m), "pose", f.pose(), "crouch", f.crouch(), "yaw", f.bodyYaw(), "lying", f.lying(), "name", f.name())); }
        @Override public void panel(Matrix4f m, Consumer<Panel> draw) {
            List<Object[]> ops = new ArrayList<>();
            draw.accept(new Panel() {
                @Override public void rect(float x, float y, float w, float h, int c) { ops.add(new Object[]{"r", x, y, w, h, c}); }
                @Override public void text(String s, float x, float y, float scale, int c) { ops.add(new Object[]{"t", x, y, scale, c, s}); }
                @Override public float width(String s) { float w = 0; for (char ch : s.toCharArray()) w += "il.,'!|:".indexOf(ch) >= 0 ? 2.6f : ch == ' ' || ch == 'I' || ch == 't' ? 4 : 6; return w; }
            });
            out.add(Map.of("t", "panel", "kind", kind, "m", abs(m), "ops", ops));
        }
    }
}
