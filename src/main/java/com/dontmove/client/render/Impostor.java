package com.dontmove.client.render;

import com.dontmove.station.StationTemplate;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Coarse exterior of the authored station and shuttle, one mesh range per chunk, drawn only where the real chunk is not
 * available. Cells are 2 blocks; only faces reachable from open space exist.
 */
public final class Impostor {
    private Impostor() {}
    private static final int CELL = 2;

    public record Range(int cx, int cz, int first, int count) {}
    public record Hull(Mesh mesh, List<Range> ranges) {}

    public static Hull build(StationTemplate t) {
        int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE, y0 = 255, y1 = 0;
        for (long k : t.chunkKeys()) {
            int cx = ChunkPos.getX(k), cz = ChunkPos.getZ(k);
            x0 = Math.min(x0, cx); x1 = Math.max(x1, cx); z0 = Math.min(z0, cz); z1 = Math.max(z1, cz);
            BlockState[] d = t.chunk(cx, cz);
            for (int i = 0; i < d.length; i++) if (d[i] != null && !d[i].isAir()) { y0 = Math.min(y0, i >> 8); y1 = Math.max(y1, i >> 8); }
        }
        if (x0 > x1 || y0 > y1) return new Hull(new Mesh(), List.of());
        y0 &= ~1;
        int nx = (x1 - x0 + 1) * 16 / CELL, nz = (z1 - z0 + 1) * 16 / CELL, ny = (y1 - y0) / CELL + 1, wx = nx + 2, wy = ny + 2, wz = nz + 2;
        int[] cell = new int[wx * wy * wz]; // one cell of margin all around; 0 = empty
        int[] red = new int[cell.length], green = new int[cell.length], blue = new int[cell.length]; short[] glow = new short[cell.length]; byte[] count = new byte[cell.length];
        java.util.Map<BlockState, Integer> known = new java.util.IdentityHashMap<>();
        for (long k : t.chunkKeys()) {
            int cx = ChunkPos.getX(k), cz = ChunkPos.getZ(k);
            BlockState[] d = t.chunk(cx, cz);
            for (int i = 0; i < d.length; i++) {
                BlockState s = d[i];
                if (s == null || s.isAir() || s.getRenderShape() == net.minecraft.world.level.block.RenderShape.INVISIBLE) continue;
                int at = ((cx - x0) * 16 + (i & 15)) / CELL + 1 + wx * (((i >> 8) - y0) / CELL + 1 + wy * (((cz - z0) * 16 + (i >> 4 & 15)) / CELL + 1));
                int c = known.computeIfAbsent(s, Impostor::shade);
                red[at] += c >> 16 & 255; green[at] += c >> 8 & 255; blue[at] += c & 255; glow[at] += (short) (c >>> 24); count[at]++;
            }
        }
        // the mean of a cell's blocks, in coarse steps so equal neighbours still merge
        for (int i = 0; i < cell.length; i++) if (count[i] > 0) { int n = count[i]; cell[i] = Mesh.color(step(red[i] / n) << 16 | step(green[i] / n) << 8 | step(blue[i] / n), Math.max(1, step(glow[i] / n))); }
        boolean[] open = flood(cell, wx, wy, wz);
        Mesh m = new Mesh(); List<Range> ranges = new ArrayList<>();
        for (int cz = z0; cz <= z1; cz++) for (int cx = x0; cx <= x1; cx++) {
            int first = m.vertices(), bx = (cx - x0) * 16 / CELL + 1, bz = (cz - z0) * 16 / CELL + 1, n = 16 / CELL;
            for (int y = 1; y <= ny; y++) for (int a = 0; a < 6; a++) {
                int axis = a >> 1, dir = (a & 1) * 2 - 1;
                int step = dir * (axis == 0 ? 1 : axis == 1 ? wx : wx * wy);
                // Walk rows along x (for y and z faces) or z (for x faces) and merge equal neighbours.
                for (int row = 0; row < n; row++) for (int i = 0; i < n; ) {
                    int c = visible(cell, open, axis, bx, bz, y, row, i, wx, wy, step);
                    int j = i + 1;
                    while (j < n && c != 0 && visible(cell, open, axis, bx, bz, y, row, j, wx, wy, step) == c) j++;
                    if (c != 0) emit(m, axis, dir > 0, c, cx * 16, cz * 16, y0 + (y - 1) * CELL, row, i, j);
                    i = j;
                }
            }
            if (m.vertices() > first) ranges.add(new Range(cx, cz, first, m.vertices() - first));
        }
        return new Hull(m, ranges);
    }

    private static int visible(int[] cell, boolean[] open, int axis, int bx, int bz, int y, int row, int i, int wx, int wy, int step) {
        int x = bx + (axis == 0 ? row : i), z = bz + (axis == 0 ? i : row), at = x + wx * (y + wy * z);
        return cell[at] != 0 && open[at + step] ? cell[at] : 0;
    }

    private static void emit(Mesh m, int axis, boolean pos, int c, int ox, int oz, int oy, int row, int i, int j) {
        float s = CELL, y = oy;
        switch (axis) {
            case 0 -> m.face(0, pos, ox + (row + (pos ? 1 : 0)) * s, y, oz + i * s, y + s, oz + j * s, c, 0);
            case 1 -> m.face(1, pos, y + (pos ? s : 0), oz + row * s, ox + i * s, oz + (row + 1) * s, ox + j * s, c, 0);
            default -> m.face(2, pos, oz + (row + (pos ? 1 : 0)) * s, ox + i * s, y, ox + j * s, y + s, c, 0);
        }
    }

    private static boolean[] flood(int[] cell, int wx, int wy, int wz) {
        boolean[] open = new boolean[cell.length];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        open[0] = true; q.add(0);
        while (!q.isEmpty()) {
            int at = q.poll(), x = at % wx, y = at / wx % wy, z = at / wx / wy;
            if (x > 0) visit(cell, open, q, at - 1); if (x < wx - 1) visit(cell, open, q, at + 1);
            if (y > 0) visit(cell, open, q, at - wx); if (y < wy - 1) visit(cell, open, q, at + wx);
            if (z > 0) visit(cell, open, q, at - wx * wy); if (z < wz - 1) visit(cell, open, q, at + wx * wy);
        }
        return open;
    }
    private static void visit(int[] cell, boolean[] open, ArrayDeque<Integer> q, int at) { if (cell[at] == 0 && !open[at]) { open[at] = true; q.add(at); } }

    private static int step(int v) { return Math.min(255, (v + 8) / 16 * 16); }

    /** Colour as 0xERRGGBB, E being emission. Never 0. */
    private static int shade(BlockState s) {
        int rgb = 0, light = 0;
        try { light = s.getLightEmission(); rgb = texture(s); } catch (RuntimeException | LinkageError ignored) {}
        if (rgb == 0) try { rgb = s.getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col; } catch (RuntimeException ignored) {}
        if (rgb == 0) rgb = 0xB8B4B0;
        if (light >= 8) return rgb | 110 << 24;
        if (!s.canOcclude()) return s.getBlock().getDescriptionId().contains("glass") ? 0xE8C48C | 58 << 24 : rgb | 8 << 24; // windows glow with the interior behind them
        return rgb | 1 << 24;
    }
    /** Mean colour of the block's particle texture, which is its main one. */
    private static int texture(BlockState s) {
        var t = net.minecraft.client.Minecraft.getInstance().getBlockRenderer().getBlockModelShaper().getParticleIcon(s);
        int w = t.contents().width(), h = t.contents().height(), n = 0; long r = 0, g = 0, b = 0;
        for (int y = 0; y < h; y += 1 + h / 24) for (int x = 0; x < w; x += 1 + w / 24) { int c = t.getPixelRGBA(0, x, y); if ((c >>> 24) < 128) continue; r += c & 255; g += c >> 8 & 255; b += c >> 16 & 255; n++; }
        return n == 0 ? 0 : (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
    }
}
