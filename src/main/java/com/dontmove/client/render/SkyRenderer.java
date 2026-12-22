package com.dontmove.client.render;

import com.dontmove.station.StationTemplate;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL13C;
import org.lwjgl.opengl.GL30C;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Space around the station: a backdrop baked once into a cube map, live stars, moving traffic and far chunks of the station itself. */
final class SkyRenderer {
    private SkyRenderer() {}

    private static boolean failed, trafficFailed, hullFailed;
    private static int warmup;
    private static Gl.Program sky, bake, mesh;
    private static int cube, cubeFbo, cubeSize, facesDone;
    private static long readySince;
    private static final Gl.Vbo[] MODELS = new Gl.Vbo[SpaceTraffic.MODELS];
    private static List<SpaceTraffic.Body> bodies;
    private static CompletableFuture<Impostor.Hull> hullJob;
    private static Gl.Vbo hull;
    private static com.dontmove.core.Layout hullMap;
    private static List<Impostor.Range> ranges = List.of();
    private static final Matrix4f FAR = new Matrix4f(), M = new Matrix4f(), INV = new Matrix4f(), CLEAN = new Matrix4f(), HULL = new Matrix4f();
    private static final Matrix3f R = new Matrix3f();

    static void render(ClientLevel level, float partial, Matrix4f modelView, Camera camera, Matrix4f projection) {
        if (failed || Compat.shaderPack()) return;
        draw(level, clock((level.getGameTime() % 1_728_000L + (double) partial) / 20), modelView, camera.getPosition().x, camera.getPosition().y, camera.getPosition().z, projection, Minecraft.getInstance().options.getEffectiveRenderDistance());
    }

    private static double shown = Double.NaN; private static long shownAt;
    /** The server corrects the game time once a second, sometimes by a whole tick; ships must not jump with it. */
    private static double clock(double real) {
        long now = System.nanoTime(); double dt = Math.min(.25, (now - shownAt) / 1e9); shownAt = now;
        double next = shown + (Minecraft.getInstance().isPaused() ? 0 : dt), off = real - next;
        return shown = !(Math.abs(off) < 1) ? real : next + off * Math.min(1, dt * .8);
    }

    /**
     * The projection without view bobbing or hurt tilt. Space is infinitely far away, so the walk cycle must not move it; only
     * window frames sway in front of it. Bobbing is a rotation and a shift, so the focal lengths are the lengths of the first two rows.
     */
    static Matrix4f steady(Matrix4f p, Matrix4f out) {
        float fx = (float) Math.sqrt(p.m00() * p.m00() + p.m10() * p.m10() + p.m20() * p.m20()), fy = (float) Math.sqrt(p.m01() * p.m01() + p.m11() * p.m11() + p.m21() * p.m21());
        return out.zero().m00(fx).m11(fy).m22(-1.0001f).m23(-1).m32(-.1f);
    }

    /** level null draws the whole distant station (offline preview). */
    static void draw(ClientLevel level, double seconds, Matrix4f modelView, double cx, double cy, double cz, Matrix4f projection, int viewDistance) {
        try (Gl.State s = new Gl.State()) {
            if (warmup < 3) Gl.drain();
            if (sky == null) sky = new Gl.Program("sky.vsh", "sky.fsh", "BAKED");
            bakeStep();
            GL30C.glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, s.drawFbo());
            GL11C.glViewport(0, 0, s.viewW(), s.viewH());
            GL11C.glEnable(0x884F); // seamless cube filtering
            steady(projection, CLEAN);
            // Written out instead of inverting the product: with a near plane of 5 cm the inverse loses enough float precision to shake the planet.
            INV.set(modelView).setTranslation(0, 0, 0).transpose().scale(1 / CLEAN.m00(), 1 / CLEAN.m11(), -1);
            float pix = 2f / CLEAN.m11() / Math.max(1, s.viewH());
            float ready = facesDone < 6 ? 0 : Math.min(1, (System.nanoTime() - readySince) / 6e8f);
            sky.use().set("uInv", INV).set("uTime", (float) (seconds % 3600)).set("uPix", pix).set("uReady", ready);
            // The cube sampler has its own unit so the 2D binding saved for unit 0 stays independent.
            sky.tex("uCube", GL13C.GL_TEXTURE_CUBE_MAP, cube);
            Gl.fullscreen();
            GL11C.glBindTexture(GL13C.GL_TEXTURE_CUBE_MAP, 0);
            objects(level, seconds, modelView, cx, cy, cz, projection, viewDistance);
            if (warmup < 3) { Gl.check("sky"); warmup++; }
        } catch (Throwable t) { failed = true; Gl.disabled("Custom sky", t); }
    }

    /** One face per frame keeps the first moments aboard the shuttle smooth. */
    private static void bakeStep() {
        int want = Math.min(VisualConfig.get().preset.cube, GL11C.glGetInteger(GL13C.GL_MAX_CUBE_MAP_TEXTURE_SIZE));
        if (cube == 0 || cubeSize != want) {
            if (cube != 0) GL11C.glDeleteTextures(cube);
            if (cubeFbo == 0) cubeFbo = GL30C.glGenFramebuffers();
            cube = GL11C.glGenTextures(); cubeSize = want; facesDone = 0;
            GL13C.glActiveTexture(GL13C.GL_TEXTURE0); GL11C.glBindTexture(GL13C.GL_TEXTURE_CUBE_MAP, cube);
            for (int i = 0; i < 6; i++) GL11C.glTexImage2D(GL13C.GL_TEXTURE_CUBE_MAP_POSITIVE_X + i, 0, GL11C.GL_RGBA8, want, want, 0, GL11C.GL_RGBA, GL11C.GL_UNSIGNED_BYTE, 0L);
            int[] p = {GL11C.GL_TEXTURE_MIN_FILTER, GL11C.GL_LINEAR, GL11C.GL_TEXTURE_MAG_FILTER, GL11C.GL_LINEAR, GL11C.GL_TEXTURE_WRAP_S, 0x812F, GL11C.GL_TEXTURE_WRAP_T, 0x812F, 0x8072, 0x812F, 0x813D, 0};
            for (int i = 0; i < p.length; i += 2) GL11C.glTexParameteri(GL13C.GL_TEXTURE_CUBE_MAP, p[i], p[i + 1]);
            GL11C.glBindTexture(GL13C.GL_TEXTURE_CUBE_MAP, 0);
        }
        if (facesDone >= 6) return;
        if (bake == null) bake = new Gl.Program("full.vsh", "skybake.fsh");
        GL30C.glBindFramebuffer(GL30C.GL_FRAMEBUFFER, cubeFbo);
        GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL13C.GL_TEXTURE_CUBE_MAP_POSITIVE_X + facesDone, cube, 0);
        if (GL30C.glCheckFramebufferStatus(GL30C.GL_FRAMEBUFFER) != GL30C.GL_FRAMEBUFFER_COMPLETE) throw new IllegalStateException("cube framebuffer incomplete");
        GL11C.glViewport(0, 0, cubeSize, cubeSize);
        bake.use().set("uFace", facesDone).set("uRes", (float) cubeSize);
        Gl.fullscreen();
        GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL13C.GL_TEXTURE_CUBE_MAP_POSITIVE_X + facesDone, 0, 0);
        if (++facesDone == 6) { readySince = System.nanoTime(); bake.delete(); bake = null; }
    }

    private static void objects(ClientLevel level, double seconds, Matrix4f modelView, double cx, double cy, double cz, Matrix4f projection, int viewDistance) {
        if (trafficFailed) return;
        try {
            if (mesh == null) mesh = new Gl.Program("mesh.vsh", "mesh.fsh");
            if (bodies == null) { bodies = SpaceTraffic.create(); for (int i = 0; i < MODELS.length; i++) MODELS[i] = new Gl.Vbo(SpaceTraffic.model(i)); }
            farProjection(CLEAN, 1, 8000, FAR).mul(modelView);
            farProjection(projection, 1, 8000, HULL).mul(modelView); // continues real chunks, so it sways with them
            GL11C.glEnable(GL11C.GL_DEPTH_TEST); GL11C.glDepthFunc(GL11C.GL_LEQUAL); GL11C.glDepthMask(true);
            GL11C.glEnable(GL11C.GL_CULL_FACE); GL11C.glCullFace(GL11C.GL_BACK);
            mesh.use().set("uSunlit", 1f).set("uFill", .018f, .018f, .032f);
            boolean blending = false;
            for (SpaceTraffic.Body b : bodies) {
                b.update(seconds);
                if (b.fade <= 0) continue;
                if (b.fade < 1 != blending) {
                    blending = !blending;
                    if (blending) { GL11C.glEnable(GL11C.GL_BLEND); GL11C.glBlendFunc(GL11C.GL_SRC_ALPHA, GL11C.GL_ONE_MINUS_SRC_ALPHA); } else GL11C.glDisable(GL11C.GL_BLEND);
                }
                double phase = (seconds + b.seed) % 1.6;
                mesh.set("uMvp", b.matrix(M.set(FAR), cx, cy, cz)).set("uRot", R.rotation(b.rot)).set("uBlink", phase < .14 ? 1f : .06f).set("uFade", b.fade);
                MODELS[b.model].draw();
            }
            GL11C.glDisable(GL11C.GL_BLEND);
            if (!hullFailed) farStation(level, cx, cy, cz, viewDistance);
            // Only the picture stays: world geometry must always win against the sky.
            GL11C.glClear(GL11C.GL_DEPTH_BUFFER_BIT);
        } catch (Throwable t) {
            trafficFailed = true; Gl.disabled("Space traffic", t);
            GL11C.glDepthMask(true); GL11C.glClear(GL11C.GL_DEPTH_BUFFER_BIT);
        }
    }

    /** Draws the coarse hull for template chunks the client does not have or does not render. */
    private static void farStation(ClientLevel level, double cx, double cy, double cz, int far) {
        var map = com.dontmove.core.Layout.now();
        if (map != hullMap) { hullMap = map; hullJob = null; if (hull != null) hull.delete(); hull = null; ranges = List.of(); }
        if (hull == null) {
            if (hullJob == null) hullJob = CompletableFuture.supplyAsync(() -> Impostor.build(StationTemplate.get(map)), Util.backgroundExecutor());
            if (!hullJob.isDone()) return;
            try { Impostor.Hull h = hullJob.join(); hull = new Gl.Vbo(h.mesh()); ranges = h.ranges(); hullJob = CompletableFuture.completedFuture(null); }
            catch (Throwable t) { hullFailed = true; Gl.disabled("Distant station", t); return; }
        }
        int px = (int) Math.floor(cx) >> 4, pz = (int) Math.floor(cz) >> 4;
        boolean ready = false; int first = -1, count = 0;
        for (Impostor.Range r : ranges) {
            boolean real = level != null && Math.abs(r.cx() - px) <= far && Math.abs(r.cz() - pz) <= far && level.getChunkSource().hasChunk(r.cx(), r.cz());
            if (!real && !ready) {
                ready = true;
                mesh.set("uMvp", M.set(HULL).translate((float) -cx, (float) -cy, (float) -cz)).set("uRot", R.identity()).set("uBlink", 1f).set("uFade", 1f).set("uSunlit", .22f).set("uFill", .045f, .048f, .085f);
            }
            if (!real && first + count == r.first() && first >= 0) count += r.count();
            else {
                if (first >= 0) hull.draw(first, count);
                first = real ? -1 : r.first(); count = real ? 0 : r.count();
            }
        }
        if (first >= 0) hull.draw(first, count);
    }

    /** Same view as the given projection with its clip planes replaced. Works with view bob multiplied in. */
    static Matrix4f farProjection(Matrix4f m, float n, float f, Matrix4f out) {
        float a = (f + n) / (f - n), b = -2 * f * n / (f - n);
        return out.set(m).m02(a * m.m03()).m12(a * m.m13()).m22(a * m.m23()).m32(a * m.m33() + b);
    }

    static void reload() { failed = trafficFailed = false; warmup = 0; }
}
