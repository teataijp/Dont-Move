package com.dontmove.client.render;

import com.dontmove.DontMove;
import com.dontmove.client.CameraFx;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.neoforged.fml.loading.FMLPaths;

import java.nio.file.Files;
import java.nio.file.Path;

/** Client-only visual preferences in config/dontmove-visuals.json. Never affects gameplay. */
public final class VisualConfig {
    public enum Preset {
        //          ao ssr shafts dof bloomLevels cube mapScale divisor shadows
        PERFORMANCE(0, 0, 0, 10, 5, 768, 1f, 2, 10),
        BALANCED(8, 16, 14, 14, 6, 1024, 1.5f, 2, 16),
        HIGH(12, 28, 24, 22, 6, 1536, 2f, 2, 24),
        CINEMATIC(18, 48, 40, 36, 7, 2048, 2f, 1, 24);
        public final int ao, ssr, shafts, dof, bloom, cube, divisor, shadows;
        public final float mapScale;
        Preset(int ao, int ssr, int shafts, int dof, int bloom, int cube, float mapScale, int divisor, int shadows) {
            this.ao = ao; this.ssr = ssr; this.shafts = shafts; this.dof = dof; this.bloom = bloom; this.cube = cube; this.mapScale = mapScale; this.divisor = divisor; this.shadows = shadows;
        }
    }

    public Preset preset = Preset.BALANCED;
    /** False until the player picks a preset; until then software renderers start on PERFORMANCE. */
    public boolean presetChosen;
    public boolean effects = true, aberration = true, flare = true, depthOfField = true;
    public float shake = 1, grain = 1, bloom = 1, brightness = 1;
    /** Volume of the score, the private body sounds and the station's own noises, on top of the game's sliders. Edited in the file. */
    public float atmosphere = 1;
    public boolean guideSeen;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static VisualConfig instance;

    public static VisualConfig get() {
        if (instance == null) {
            try { if (Files.exists(path())) instance = GSON.fromJson(Files.readString(path()), VisualConfig.class); }
            catch (Exception e) { DontMove.LOG.warn("Visual settings unreadable, using defaults: {}", e.toString()); }
            if (instance == null) instance = new VisualConfig();
            instance.sanitize();
            // Automated runs: -Ddontmove.visuals=off|performance|balanced|high|cinematic
            String forced = System.getProperty("dontmove.visuals", "").toUpperCase(java.util.Locale.ROOT);
            if (forced.equals("OFF")) instance.effects = false;
            for (Preset p : Preset.values()) if (p.name().equals(forced)) { instance.preset = p; instance.presetChosen = true; }
        }
        return instance;
    }

    private static Path path() { return FMLPaths.CONFIGDIR.get().resolve("dontmove-visuals.json"); }

    /** Called with the driver's name once a GL context is certain. */
    void adaptTo(String renderer) {
        String r = renderer == null ? "" : renderer.toLowerCase(java.util.Locale.ROOT);
        if (!presetChosen && (r.contains("llvmpipe") || r.contains("softpipe") || r.contains("swiftshader") || r.contains("gdi generic") || r.contains("basic render"))) preset = Preset.PERFORMANCE;
    }

    void sanitize() {
        if (preset == null) preset = Preset.BALANCED;
        shake = clamp(shake, 0, 1); grain = clamp(grain, 0, 1.5f); bloom = clamp(bloom, 0, 1.5f); brightness = clamp(brightness, .8f, 1.3f); atmosphere = clamp(atmosphere, 0, 1.5f);
        CameraFx.intensity = shake;
    }

    private static float clamp(float v, float lo, float hi) { return v >= lo && v <= hi ? v : v > hi ? hi : v < lo ? lo : 1; }

    public void save() {
        sanitize();
        try { Files.writeString(path(), GSON.toJson(this)); } catch (Exception e) { DontMove.LOG.warn("Visual settings not saved: {}", e.toString()); }
    }
}
