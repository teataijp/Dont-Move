package com.dontmove.round.client;

import com.dontmove.client.ClientState;
import com.dontmove.round.RoundNet;
import com.dontmove.round.mixin.LevelRendererAccessor;
import com.dontmove.round.mixin.ViewAreaInvoker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Makes sure nobody is released into an Atrium without a floor. While people wait in the shuttle the deck around the
 * Atrium is meshed in the background (the renderer alone only meshes what is in view); during the reveal the surroundings
 * of the player's start are finished nearest first, and the server is told once they are drawn.
 */
final class Docking {
    /** Sections around the player that must be drawn. The layers run from under the floor to the Atrium ceiling. */
    private static final int RADIUS = 3, LAYER_LOW = 48, LAYERS = 3;
    /** Renderers replaced by other mods have no sections to ask; a renderer with nothing left to do for this long counts as done. */
    private static final int IDLE = 40;

    private static final List<BlockPos> NEAREST = new ArrayList<>();
    static {
        for (int x = -RADIUS; x <= RADIUS; x++) for (int z = -RADIUS; z <= RADIUS; z++) if (x * x + z * z <= RADIUS * RADIUS + 1)
            for (int y = 0; y < LAYERS; y++) NEAREST.add(new BlockPos(x * 16, LAYER_LOW + y * 16, z * 16));
        NEAREST.sort(Comparator.comparingInt(p -> p.getX() * p.getX() + p.getZ() * p.getZ() + (p.getY() - LAYER_LOW) * 8));
    }

    private static int percent = -1, idle, told = -1;
    private Docking() {}

    static void reset() { percent = -1; idle = 0; told = -1; }

    /** Own progress for the waiting text, or -1 when unknown. */
    static int percent() { return percent; }

    static void tick(Minecraft mc) {
        if (mc.player == null) return;
        switch (ClientState.phase) {
            case LOBBY, RESETTING -> { percent = -1; idle = 0; scan(mc, 0, 0, 1, false); }
            case PREPARING -> scan(mc, 0, 0, 6, true);
            case REVEAL -> {
                if (!RoundClientNet.participant || told == ClientState.roundId) return;
                boolean drawn = scan(mc, mc.player.getBlockX(), mc.player.getBlockZ(), 12, true);
                idle = here(mc) && mc.levelRenderer.hasRenderedAllSections() ? idle + 1 : 0;
                if (!drawn && idle < IDLE) return;
                percent = 100;
                told = ClientState.roundId;
                RoundClientNet.send(RoundNet.Op.READY);
            }
            default -> {}
        }
    }

    private static boolean here(Minecraft mc) {
        int r = Math.max(1, Math.min(RADIUS, mc.options.getEffectiveRenderDistance() - 1)), cx = mc.player.chunkPosition().x, cz = mc.player.chunkPosition().z;
        for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) if (!mc.level.getChunkSource().hasChunk(cx + x, cz + z)) return false;
        return true;
    }

    /** Starts up to budget missing meshes, nearest first. True when every section in reach is drawn. */
    private static boolean scan(Minecraft mc, int atX, int atZ, int budget, boolean refresh) {
        ViewArea area = ((LevelRendererAccessor) mc.levelRenderer).dontmove$viewArea();
        SectionRenderDispatcher dispatcher = mc.levelRenderer.getSectionRenderDispatcher();
        if (area == null || dispatcher == null) { percent = -1; return false; }
        int ox = atX & ~15, oz = atZ & ~15, done = 0;
        RenderRegionCache cache = null;
        for (BlockPos o : NEAREST) {
            BlockPos at = o.offset(ox, 0, oz);
            var s = ((ViewAreaInvoker) area).dontmove$sectionAt(at);
            // The grid wraps around, so outside the render distance it answers with some other section.
            if (s == null || !s.getOrigin().equals(at)) continue;
            boolean drawn = s.getCompiled() != SectionRenderDispatcher.CompiledSection.UNCOMPILED;
            if (drawn) done++;
            if (budget <= 0 || !s.isDirty() || drawn && !refresh) continue;
            if (!mc.level.getChunkSource().hasChunk(at.getX() >> 4, at.getZ() >> 4) || !mc.level.getLightEngine().lightOnInSection(SectionPos.of(at)) || !s.hasAllNeighbors()) continue;
            if (cache == null) cache = new RenderRegionCache();
            s.rebuildSectionAsync(dispatcher, cache);
            s.setNotDirty();
            budget--;
        }
        percent = done * 100 / NEAREST.size();
        return done == NEAREST.size();
    }
}
