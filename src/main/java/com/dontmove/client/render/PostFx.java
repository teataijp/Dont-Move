package com.dontmove.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Vector3f;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The station's post chain. World depth is copied when the level is finished, the chain runs once the first person hand is
 * drawn, and the result replaces the frame before any HUD exists. It only ever reads that finished frame, so anything the
 * game decided not to draw cannot reappear in a reflection. tools/client/harness.py runs the same passes offline.
 */
public final class PostFx {
    private PostFx() {}

    private static boolean failed, captured;
    private static int warmup;
    private static final ProjInfo PROJ = new ProjInfo();
    private static final Vector3f SUN = new Vector3f(), UP = new Vector3f();
    private static int shadows, lights;
    private static final Vector3f SUN_DIR = new Vector3f(-0.4414738f, 0.4694716f, -0.7646551f), UP_DIR = new Vector3f(0, 1, 0);

    // depth of field request, eased
    private static float focusDistance = 8, focusSharp = .3f, focusWanted, focusAmount;
    private static long focusUntil, lastFrame;
    private static boolean focusFresh; // asked for since the last processed frame, so slow frames never drop it

    /**
     * Requests depth of field for the next moment; call every frame while inspecting, aiming or reading close machinery.
     * sharp is the relative range around distance that stays in focus (0.1 shallow to 0.6 deep), strength 0..1.
     */
    public static void focus(float distance, float sharp, float strength) {
        float d = Math.max(.3f, distance);
        focusDistance = focusAmount < .05f ? d : focusDistance + (d - focusDistance) * .18f;
        focusSharp = sharp; focusWanted = Math.max(0, Math.min(1, strength)); focusUntil = System.nanoTime() + 120_000_000L; focusFresh = true;
    }
    static boolean focusRequested() { return focusFresh || System.nanoTime() < focusUntil; }

    static boolean active() {
        return !failed && VisualConfig.get().effects && Compat.onStation() && !Compat.shaderPack();
    }

    /** Level finished, hand not drawn yet: keep a copy of the world's depth. */
    static void captureDepth(RenderLevelStageEvent e) {
        captured = false;
        if (!active()) { if (pool != null && !Compat.onStation()) release(); return; }
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (main.width < 16 || main.height < 16 || main.getDepthTextureId() <= 0) return;
        try (Gl.State s = new Gl.State()) {
            if (warmup < 3) Gl.drain();
            Pool p = pool(main.width, main.height);
            PROJ.set(e.getProjectionMatrix(), e.getModelViewMatrix());
            Vec3 cam = e.getCamera().getPosition();
            shadows = Dynamics.shadows(PROJ, cam); lights = Dynamics.lights(PROJ, cam);
            p.linear.bind();
            p.program("depth.fsh").use().tex("uDepth", main.getDepthTextureId()).set("uProjZ", PROJ.p22, PROJ.p32);
            Gl.fullscreen();
            if (warmup < 3) Gl.check("depth copy");
            captured = true;
        } catch (Throwable t) { fail(t); }
    }

    /** Everything of the world, hand included, is in the main target; no HUD yet. */
    public static void afterWorld() {
        if (!captured) return;
        captured = false;
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        if (pool == null || pool.w != main.width || pool.h != main.height) return;
        try (Gl.State s = new Gl.State()) {
            if (warmup < 3) Gl.drain();
            run(pool, main);
            if (warmup < 3) { Gl.check("post chain"); warmup++; }
        } catch (Throwable t) { fail(t); }
    }

    private static void fail(Throwable t) {
        failed = true; captured = false;
        Gl.disabled("Post processing", t);
        try { release(); } catch (Throwable ignored) {}
    }

    /** Preset changed, or another try is wanted. */
    public static void reload() { failed = false; warmup = 0; captured = false; if (pool != null) release(); }
    /** World left: give the video memory back. */
    static void leave() { captured = false; Dynamics.clear(); if (pool != null) release(); }
    public static boolean unavailable() { return failed; }

    private static void run(Pool p, RenderTarget main) {
        VisualConfig cfg = VisualConfig.get();
        VisualConfig.Preset q = p.preset;
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 1 : Math.min(.25f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        focusAmount += ((focusRequested() && cfg.depthOfField ? focusWanted : 0) - focusAmount) * (1 - (float) Math.exp(-dt * 11));
        focusFresh = false;
        float time = (now / 1_000_000L % 3_600_000L) / 1000f;
        int color = main.getColorTextureId(), raw = main.getDepthTextureId(), lin = p.linear.tex, w = p.w, h = p.h;

        // The main target samples nearest; the chain wants smooth taps from it.
        GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, color);
        int minF = GL11C.glGetTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER), magF = GL11C.glGetTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER);
        filter(color, GL11C.GL_LINEAR, GL11C.GL_LINEAR);
        try {
            p.quarter.bind(); p.program("down.fsh").use().tex("uTex", color).set("uPx", 2f / w, 2f / h); Gl.fullscreen();
            p.soft.bind(); p.program("down.fsh").use().tex("uTex", p.quarter.tex).set("uPx", 8f / w, 8f / h); Gl.fullscreen();

            boolean ao = q.ao > 0;
            if (ao) {
                p.aoRaw.bind(); common(p.program("ao.fsh", "TAPS " + q.ao), p, time).tex("uLin", lin); Gl.fullscreen();
                p.ao.bind(); common(p.program("aoblur.fsh"), p, time).tex("uTex", p.aoRaw.tex).tex("uLin", lin).set("uStep", 1f / p.ao.w, 1f / p.ao.h); Gl.fullscreen();
            }

            PROJ.rotation.transform(UP_DIR, UP);
            p.ssrA.bind(); common(p.program("ssr.fsh", "STEPS " + q.ssr), p, time).tex("uLin", lin).tex("uColor", color).tex("uSoft", p.soft.tex).tex("uRawDepth", raw).set("uUp", UP.x, UP.y, UP.z); Gl.fullscreen();
            Gl.Program blur = p.program("ssrblur.fsh");
            p.ssrB.bind(); common(blur, p, time).tex("uTex", p.ssrA.tex).tex("uLin", lin).set("uStep", 1.5f / w, 0f); Gl.fullscreen();
            p.ssrA.bind(); common(blur, p, time).tex("uTex", p.ssrB.tex).tex("uLin", lin).set("uStep", 0f, 3f / h); Gl.fullscreen();

            Gl.Target[] down = p.down, up = p.up;
            down[0].bind(); common(p.program("bright.fsh"), p, time).tex("uColor", color).set("uPx", .5f / w, .5f / h); Gl.fullscreen();
            for (int i = 1; i < down.length; i++) { down[i].bind(); p.program("down.fsh").use().tex("uTex", down[i - 1].tex).set("uPx", 1f / down[i - 1].w, 1f / down[i - 1].h); Gl.fullscreen(); }
            Gl.Target prev = down[down.length - 1];
            for (int i = up.length - 1; i >= 0; i--) {
                up[i].bind(); p.program("up.fsh").use().tex("uTex", prev.tex).tex("uBase", down[i].tex).set("uPx", 1f / prev.w, 1f / prev.h).set("uMix", .62f); Gl.fullscreen();
                prev = up[i];
            }

            PROJ.screen(SUN_DIR, SUN);
            float sun = SUN.z <= .05f ? 0 : Math.max(0, Math.min(1, (1 - Math.max(Math.abs(SUN.x - .5f), Math.abs(SUN.y - .5f))) / .35f));
            boolean shafts = q.shafts > 0 && sun > 0;
            if (shafts) {
                p.shafts.bind(); common(p.program("shafts.fsh", "STEPS " + q.shafts), p, time).tex("uLin", lin).set("uSun", SUN.x, SUN.y, sun * .22f); Gl.fullscreen();
                for (int i = 0; i < 2; i++) { (i == 0 ? p.shaftsB : p.shafts).bind(); p.program("up.fsh").use().tex("uTex", (i == 0 ? p.shafts : p.shaftsB).tex).tex("uBase", p.soft.tex).set("uPx", (i * 3 + 2f) / p.shafts.w, (i * 3 + 2f) / p.shafts.h).set("uMix", 1f); Gl.fullscreen(); }
            }

            p.luma.bind(); common(p.program("luma.fsh"), p, time).tex("uSoft", p.soft.tex); Gl.fullscreen();
            Gl.Target adapt = p.adapt[p.adaptIndex ^= 1], before = p.adapt[p.adaptIndex ^ 1];
            adapt.bind(); p.program("adapt.fsh").use().tex("uNow", p.luma.tex).tex("uPrev", before.tex).set("uRate", p.fresh ? 1f : 1 - (float) Math.exp(-dt * 1.3f)); Gl.fullscreen();
            p.fresh = false;

            boolean dof = focusAmount > .02f;
            if (dof) { p.dof.bind(); common(p.program("dof.fsh", "TAPS " + q.dof), p, time).tex("uLin", lin).tex("uColor", color).tex("uRawDepth", raw).set("uFocus", focusDistance, focusSharp, focusAmount); Gl.fullscreen(); }

            p.graded.bind();
            Gl.Program compose = common(p.program("compose.fsh"), p, time);
            compose.set("uUp", UP.x, UP.y, UP.z).set("uShadowN", shadows).set("uLightN", lights);
            if (shadows > 0) compose.set("uShadow[0]", Dynamics.shadowData);
            if (lights > 0) compose.set("uLight[0]", Dynamics.lightData);
            compose.tex("uColor", color).tex("uLin", lin).tex("uAo", p.ao == null ? p.luma.tex : p.ao.tex).tex("uSsr", p.ssrA.tex).tex("uBloom", prev.tex)
                    .tex("uWide", up[up.length - 1].tex).tex("uShafts", p.shafts.tex).tex("uAdapt", adapt.tex).tex("uDof", p.dof.tex).tex("uRawDepth", raw)
                    .set("uBloomAmt", .6f * cfg.bloom).set("uBright", cfg.brightness).set("uFocus", focusDistance, focusSharp, focusAmount)
                    .set("uOn", ao ? 1f : 0f, 1f, shafts ? 1f : 0f, dof ? 1f : 0f);
            Gl.fullscreen();

            GL30C.glBindFramebuffer(GL30C.GL_FRAMEBUFFER, main.frameBufferId);
            GL11C.glViewport(0, 0, w, h);
            GL11C.glColorMask(true, true, true, false);
            common(p.program("final.fsh"), p, time).tex("uTex", p.graded.tex).tex("uLin", lin).set("uAmt", cfg.grain, cfg.aberration ? 1f : 0f, .34f, cfg.flare ? .8f : 0f).set("uSun", SUN.x, SUN.y, sun).set("uAa", 1f);
            Gl.fullscreen();
        } finally { filter(color, minF, magF); }
    }

    private static void filter(int tex, int min, int mag) {
        GL11C.glBindTexture(GL11C.GL_TEXTURE_2D, tex);
        GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MIN_FILTER, min); GL11C.glTexParameteri(GL11C.GL_TEXTURE_2D, GL11C.GL_TEXTURE_MAG_FILTER, mag);
    }

    private static Gl.Program common(Gl.Program g, Pool p, float time) {
        return g.use().set("uTan", PROJ.tanX, PROJ.tanY).set("uSize", (float) p.w, (float) p.h).set("uTime", time).set("uProjZ", PROJ.p22, PROJ.p32).set("uHand", 1f);
    }

    // ---- targets and programs for one size and preset

    private static Pool pool;

    private static Pool pool(int w, int h) {
        VisualConfig.Preset q = VisualConfig.get().preset;
        if (pool != null && (pool.w != w || pool.h != h || pool.preset != q)) {
            pool.freeTargets(); // programs survive a resize
            pool = new Pool(w, h, q, pool.programs);
        } else if (pool == null) pool = new Pool(w, h, q, new HashMap<>());
        return pool;
    }

    private static void release() {
        Pool p = pool; pool = null;
        if (p == null) return;
        p.freeTargets(); p.programs.values().forEach(Gl.Program::delete); lastFrame = 0;
    }

    private static final class Pool {
        final int w, h;
        final VisualConfig.Preset preset;
        final Map<String, Gl.Program> programs;
        final List<Gl.Target> all = new ArrayList<>();
        final Gl.Target linear, quarter, soft, aoRaw, ao, ssrA, ssrB, shafts, shaftsB, luma, dof, graded;
        final Gl.Target[] down, up, adapt = new Gl.Target[2];
        int adaptIndex;
        boolean fresh = true;

        Pool(int w, int h, VisualConfig.Preset q, Map<String, Gl.Program> programs) {
            this.w = w; this.h = h; preset = q; this.programs = programs;
            try {
                int f = GL30C.GL_RGBA16F, d = q.divisor;
                linear = target(w, h, GL30C.GL_R32F, false);
                quarter = target(w / 4, h / 4, GL11C.GL_RGBA8, true); soft = target(w / 16, h / 16, GL11C.GL_RGBA8, true);
                aoRaw = q.ao > 0 ? target(w / d, h / d, GL30C.GL_R8, true) : null; ao = q.ao > 0 ? target(w / d, h / d, GL30C.GL_R8, true) : null;
                ssrA = target(w / d, h / d, f, true); ssrB = target(w / d, h / d, f, true);
                shafts = target(w / 4, h / 4, GL30C.GL_R16F, true); shaftsB = target(w / 4, h / 4, GL30C.GL_R16F, true);
                luma = target(1, 1, GL30C.GL_R16F, false); adapt[0] = target(1, 1, GL30C.GL_R16F, false); adapt[1] = target(1, 1, GL30C.GL_R16F, false);
                dof = target(w / 2, h / 2, f, true); graded = target(w, h, GL11C.GL_RGBA8, true);
                int n = q.bloom;
                while (n > 3 && (h >> n) < 4) n--;
                down = new Gl.Target[n]; up = new Gl.Target[n - 1];
                for (int i = 0; i < n; i++) { down[i] = target(w >> i + 1, h >> i + 1, f, true); if (i < n - 1) up[i] = target(w >> i + 1, h >> i + 1, f, true); }
            } catch (RuntimeException e) { freeTargets(); throw e; }
        }

        private Gl.Target target(int w, int h, int format, boolean linear) { Gl.Target t = new Gl.Target(w, h, format, linear, false); all.add(t); return t; }
        Gl.Program program(String fragment, String... defines) {
            String key = defines.length == 0 ? fragment : fragment + defines[0];
            Gl.Program g = programs.get(key);
            if (g == null) programs.put(key, g = new Gl.Program("full.vsh", fragment, defines));
            return g;
        }
        void freeTargets() { all.forEach(Gl.Target::delete); all.clear(); }
    }
}
