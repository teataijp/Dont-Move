package com.dontmove.client.ui;

import com.dontmove.client.render.Gl;
import com.dontmove.client.render.VisualConfig;
import com.dontmove.station.StationTemplate;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL14C;
import org.lwjgl.opengl.GL30C;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/** Draws the hologram into its own target and lays it over the frame. */
final class MapRenderer {
    private MapRenderer() {}
    private static boolean failed;
    private static CompletableFuture<MapMesh.Result> job;
    private static Gl.Vbo mesh;
    private static com.dontmove.core.Layout shown;
    private static int faint;
    private static Gl.Target target;
    private static Gl.Program surface, copy;

    /** Extracts the deck off-thread; safe to call every tick. */
    static void prepare() {
        var l = com.dontmove.core.Layout.now();
        if (l != shown) { shown = l; job = null; if (mesh != null) mesh.delete(); mesh = null; } // another map
        if (job == null && !failed) job = CompletableFuture.supplyAsync(() -> extract(l), Util.backgroundExecutor());
    }

    static MapMesh.Result extract(com.dontmove.core.Layout l) {
        StationTemplate t = StationTemplate.get(l);
        Map<BlockState, Boolean> solid = new IdentityHashMap<>();
        return MapMesh.build(l, (x, y, z) -> {
            BlockState s = t.get(x, y, z);
            return !s.isAir() && solid.computeIfAbsent(s, k -> { try { return !k.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty(); } catch (RuntimeException e) { return true; } });
        });
    }

    /** Area in physical pixels with a top left origin. Returns false while the model is not available. */
    static boolean draw(int px, int py, int pw, int ph, int windowH, Matrix4f view, float turn, float seconds) {
        if (failed || pw < 8 || ph < 8) return false;
        prepare();
        if (mesh == null && !job.isDone()) return false;
        try (Gl.State s = new Gl.State()) {
            if (mesh == null) { MapMesh.Result r = job.join(); mesh = new Gl.Vbo(r.mesh()); faint = r.faint(); job = CompletableFuture.completedFuture(null); }
            if (surface == null) { surface = new Gl.Program("map.vsh", "map.fsh"); copy = new Gl.Program("full.vsh", "mapcomp.fsh"); }
            float k = Math.min(VisualConfig.get().preset.mapScale, 4096f / Math.max(pw, ph));
            int tw = Math.max(1, Math.round(pw * k)), th = Math.max(1, Math.round(ph * k));
            if (target == null || target.w != tw || target.h != th) { if (target != null) target.delete(); target = null; target = new Gl.Target(tw, th, GL11C.GL_RGBA8, true, true); }
            target.bind();
            GL11C.glDepthMask(true); GL11C.glClearColor(0, 0, 0, 0); GL11C.glClear(GL11C.GL_COLOR_BUFFER_BIT | GL11C.GL_DEPTH_BUFFER_BIT);
            GL11C.glEnable(GL11C.GL_DEPTH_TEST); GL11C.glDepthFunc(GL11C.GL_LESS);
            surface.use().set("uMvp", view).set("uRot", new Matrix3f().rotationY((float) Math.toRadians(turn))).set("uTime", seconds).set("uOpen", 1f);
            mesh.draw(0, faint);
            GL11C.glDepthMask(false); GL11C.glEnable(GL11C.GL_BLEND);
            GL14C.glBlendFuncSeparate(GL11C.GL_ONE, GL11C.GL_ONE_MINUS_SRC_ALPHA, GL11C.GL_ONE, GL11C.GL_ONE_MINUS_SRC_ALPHA);
            mesh.draw(faint, mesh.vertices - faint);
            GL11C.glDisable(GL11C.GL_DEPTH_TEST);
            GL30C.glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, s.drawFbo());
            GL11C.glViewport(px, windowH - py - ph, pw, ph);
            GL11C.glColorMask(true, true, true, false);
            GL11C.glEnable(GL11C.GL_BLEND); copy.use().tex("uTex", target.tex);
            Gl.fullscreen();
            return true;
        } catch (Throwable t) {
            failed = true;
            com.dontmove.DontMove.LOG.warn("Station hologram disabled on this machine, using the flat map: {}", String.valueOf(t));
            return false;
        }
    }
    static boolean flat() { return failed; }
}
