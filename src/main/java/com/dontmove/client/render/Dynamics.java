package com.dontmove.client.render;

import com.dontmove.alien.client.AlienViews;
import com.dontmove.alien.client.AlienVision;
import com.dontmove.client.ClientState;
import com.dontmove.item.PropEntity;
import com.dontmove.lobby.LobbyBall;
import com.dontmove.round.CorpseEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Everything that moves light around without touching the lightmap: soft shadows under people and loose objects, stretched
 * away from the brighter side of the room, and very short lights for shots, arcs and sparks. Both are evaluated per pixel in
 * compose.fsh, so they need the post chain; without it the game's own round shadows stay. Main thread only.
 */
public final class Dynamics {
    private Dynamics() {}
    static final int LIGHTS = 8, SHADOWS = 24;
    private static final double RANGE = 26;

    private record Light(double x, double y, double z, float r, float g, float b, float radius, long born, long life) {}
    private static final List<Light> lights = new ArrayList<>();

    /** Smoothed lean of one caster's shadow, blocks. */
    private static final class Caster { Entity entity; float x, z, xo, zo; int next, seen; }
    private static final Map<Integer, Caster> casters = new HashMap<>();
    private static List<Caster> chosen = List.of();
    private static int clock;

    // This frame's shadows: world position and strength, then half long axis x, z and half width.
    private static final double[] at = new double[SHADOWS * 3];
    private static final float[] shape = new float[SHADOWS * 4];
    private static int count;
    static final float[] shadowData = new float[SHADOWS * 8], lightData = new float[LIGHTS * 8];
    private static final Vector3f V = new Vector3f();

    /** True while the station's own shadows and lights are drawn. Callers then drop their stand-ins. */
    public static boolean active() { return PostFx.active(); }

    /** A light that fades out within the given time. Strength 1 is a pistol shot at arm's length; no effect without the post chain. */
    public static void light(Vec3 p, int rgb, float radius, float strength, float seconds) {
        if (!active()) return;
        if (lights.size() >= LIGHTS) lights.remove(0);
        lights.add(new Light(p.x, p.y, p.z, (rgb >> 16 & 255) / 255f * strength, (rgb >> 8 & 255) / 255f * strength, (rgb & 255) / 255f * strength, radius, System.nanoTime(), (long) (seconds * 1e9)));
    }

    static void clear() { lights.clear(); casters.clear(); chosen = List.of(); count = 0; }

    // ---- shadows

    /** Picks the nearest casters and follows the light around them. */
    static void tick(ClientLevel level, LocalPlayer me) {
        clock++;
        if (!active()) { if (!casters.isEmpty()) clear(); return; }
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        List<Caster> list = new ArrayList<>();
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof Player || e instanceof PropEntity || e instanceof CorpseEntity || e instanceof LobbyBall) || e.distanceToSqr(eye) > RANGE * RANGE) continue;
            Caster c = casters.computeIfAbsent(e.getId(), k -> new Caster());
            c.entity = e; c.seen = clock; c.xo = c.x; c.zo = c.z; list.add(c);
        }
        if (casters.size() > list.size()) casters.values().removeIf(c -> c.seen != clock);
        // People first: their feet matter most, loose objects fill what is left.
        list.sort(Comparator.comparingDouble(c -> c.entity.distanceToSqr(eye) + (c.entity instanceof Player ? 0 : 200)));
        int max = VisualConfig.get().preset.shadows;
        chosen = list.size() > max ? List.copyOf(list.subList(0, max)) : list;
        for (Caster c : chosen) lean(level, c);
    }

    /** Shadows fall away from the brighter side; under even ceiling light they stay round. */
    private static void lean(ClientLevel level, Caster c) {
        if (--c.next > 0) return;
        c.next = 3;
        BlockPos p = BlockPos.containing(c.entity.getX(), c.entity.getY() + .6, c.entity.getZ());
        int mid = level.getBrightness(LightLayer.BLOCK, p);
        float x = side(level, p, 3, 0, mid) - side(level, p, -3, 0, mid), z = side(level, p, 0, 3, mid) - side(level, p, 0, -3, mid);
        float len = Mth.sqrt(x * x + z * z), want = len < .5f ? 0 : -Math.min(1, len * .16f) / len;
        c.x += (x * want - c.x) * .3f; c.z += (z * want - c.z) * .3f;
    }
    private static int side(ClientLevel level, BlockPos p, int dx, int dz, int mid) {
        BlockPos q = p.offset(dx, 0, dz);
        return level.getBlockState(q).canOcclude() ? mid : level.getBrightness(LightLayer.BLOCK, q);
    }

    /** Once per frame, before the depth copy: where every chosen caster stands right now. */
    static void frame(float partial) {
        count = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !active()) return;
        boolean first = mc.options.getCameraType().isFirstPerson();
        for (Caster c : chosen) {
            Entity e = c.entity;
            // Whoever the viewer may not see leaves no trace on the floor either.
            if (e.isRemoved() || e.level() != mc.level || e.isInvisible() || e.isSpectator() || AlienVision.hides(e) || AlienVision.outlined(e)) continue;
            double x = Mth.lerp(partial, e.xOld, e.getX()), y = Mth.lerp(partial, e.yOld, e.getY()), z = Mth.lerp(partial, e.zOld, e.getZ());
            float wide, ax, az, strength = 1, lx = Mth.lerp(partial, c.xo, c.x), lz = Mth.lerp(partial, c.zo, c.z);
            if (e instanceof Player p) {
                if (ClientState.ghosts.contains(p.getUUID()) || p == mc.player && ClientState.ghost || ClientState.captures.containsKey(p.getUUID())) continue;
                if (AlienViews.clapper(p.getUUID())) {
                    var view = AlienViews.get(p.getUUID());
                    if (view != null && view.up().y < .9) continue; // on a wall or ceiling: far from any floor
                    float yaw = Mth.rotLerp(partial, p.yBodyRotO, p.yBodyRot) * Mth.DEG_TO_RAD;
                    wide = .85f; ax = -Mth.sin(yaw) * 1.35f; az = Mth.cos(yaw) * 1.35f; lx = lz = 0;
                } else if (ClientState.bodies.containsKey(p.getUUID())) { wide = .62f; ax = .62f; az = 0; y -= .1; }
                else { wide = .40f; ax = .40f; az = 0; if (p == mc.player && first) strength = .75f; }
            } else if (e instanceof CorpseEntity) { wide = .72f; ax = .72f; az = 0; lx *= .3f; lz *= .3f; }
            else {
                var box = e.getBoundingBox();
                wide = (float) Mth.clamp(Math.max(box.getXsize(), box.getZsize()) * .62, .09, .8); ax = wide; az = 0; strength = .85f;
                y += box.minY - e.getY();
                float k = Math.min(1, (float) box.getYsize()) * .6f; lx *= k; lz *= k;
            }
            float len = Mth.sqrt(lx * lx + lz * lz);
            if (len > .02f) { // from the feet outwards along the lean
                x += lx * .45; z += lz * .45;
                ax = lx / len * (wide + len * .5f); az = lz / len * (wide + len * .5f);
            }
            if (!add(x, y, z, ax, az, wide, strength)) break;
        }
    }

    /** Half long axis and half width in blocks. False when full. */
    static boolean add(double x, double y, double z, float ax, float az, float wide, float strength) {
        if (count >= SHADOWS) return false;
        at[count * 3] = x; at[count * 3 + 1] = y; at[count * 3 + 2] = z;
        shape[count * 4] = ax; shape[count * 4 + 1] = az; shape[count * 4 + 2] = wide; shape[count * 4 + 3] = strength;
        count++;
        return true;
    }

    // ---- upload

    /** Fills {@link #shadowData} in the shader's camera space. Returns how many are on screen. */
    static int shadows(ProjInfo proj, Vec3 cam) {
        int n = 0;
        for (int i = 0; i < count; i++) {
            float wide = shape[i * 4 + 2], ax = shape[i * 4], az = shape[i * 4 + 1];
            V.set((float) (at[i * 3] - cam.x), (float) (at[i * 3 + 1] - cam.y), (float) (at[i * 3 + 2] - cam.z));
            proj.rotation.transform(V).add(proj.offset);
            if (V.z > 3) continue; // behind the viewer
            int k = n++ * 8;
            shadowData[k] = V.x; shadowData[k + 1] = V.y; shadowData[k + 2] = V.z; shadowData[k + 3] = shape[i * 4 + 3];
            proj.rotation.transform(V.set(ax, 0, az));
            shadowData[k + 4] = V.x; shadowData[k + 5] = V.y; shadowData[k + 6] = V.z; shadowData[k + 7] = wide;
        }
        return n;
    }

    /** Fills {@link #lightData}: position and radius, then colour already faded. */
    static int lights(ProjInfo proj, Vec3 cam) {
        long now = System.nanoTime();
        lights.removeIf(l -> now - l.born >= l.life);
        int n = 0;
        for (Light l : lights) {
            float left = 1 - (now - l.born) / (float) l.life; left *= left;
            V.set((float) (l.x - cam.x), (float) (l.y - cam.y), (float) (l.z - cam.z));
            proj.rotation.transform(V).add(proj.offset);
            int k = n++ * 8;
            lightData[k] = V.x; lightData[k + 1] = V.y; lightData[k + 2] = V.z; lightData[k + 3] = l.radius;
            lightData[k + 4] = l.r * left; lightData[k + 5] = l.g * left; lightData[k + 6] = l.b * left;
        }
        return n;
    }
}
