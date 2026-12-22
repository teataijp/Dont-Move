package com.dontmove.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** dontmove:orbit. No clouds, weather or fog, a custom sky and a flicker-free interior light curve. */
public final class OrbitEffects extends DimensionSpecialEffects {
    private boolean adapted;

    public OrbitEffects() { super(Float.NaN, false, SkyType.NONE, false, false); }

    @Override public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) { return color; }
    @Override public boolean isFoggyAt(int x, int z) { return false; }
    @Override public float[] getSunriseColor(float time, float partial) { return null; }

    @Override public boolean renderSky(ClientLevel level, int ticks, float partial, Matrix4f modelView, Camera camera, Matrix4f projection, boolean foggy, Runnable setupFog) {
        if (!adapted) { adapted = true; VisualConfig.get().adaptTo(com.mojang.blaze3d.platform.GlUtil.getRenderer()); }
        SkyRenderer.render(level, partial, modelView, camera, projection);
        return true;
    }
    @Override public boolean renderClouds(ClientLevel l, int t, float p, PoseStack ps, double x, double y, double z, Matrix4f mv, Matrix4f pr) { return true; }
    @Override public boolean renderSnowAndRain(ClientLevel l, int t, float p, LightTexture lt, double x, double y, double z) { return true; }
    @Override public boolean tickRain(ClientLevel l, int t, Camera c) { return true; }

    /** Indigo in unlit corners, warm ivory under lamps, no torch flicker. Never black, so faces and silhouettes stay readable. */
    @Override public void adjustLightmapColors(ClientLevel level, float partial, float skyDarken, float skyLight, float blockLight, int x, int y, Vector3f c) {
        float b = curve(x / 15f), s = curve(y / 15f) * .62f * (1 - b); // sky light, should the dimension carry any, is cool starlight
        c.set(.150f + (1.00f - .150f) * b + s * .92f, .158f + (.965f - .158f) * b + s * .97f, .245f + (.905f - .245f) * b + s);
    }

    /** Lamp falloff: softer than vanilla so large rooms do not pool into spots. */
    public static float curve(float l) { return l * (.50f + .50f * l * l); }
}
