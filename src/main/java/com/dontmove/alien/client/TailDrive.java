package com.dontmove.alien.client;

import com.dontmove.alien.AlienNet.Act;
import com.dontmove.alien.VentPath;
import com.dontmove.api.Sfx;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import javax.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Muscle for Stalker's rope tail. The rope stays free (gravity, collisions) except during a stab or sweep, when its points
 * follow an authored curve and are handed back to the physics afterwards. Also turns real tip contacts into scraping sounds.
 */
public final class TailDrive {
    public static final int POINTS = 31;
    private static @Nullable Entity current;
    private record Scrape(Vec3 at, double run, long next) {}
    private static final Map<Integer, Scrape> SCRAPES = new HashMap<>();

    private TailDrive() {}

    public static void begin(Entity e) { current = e; }
    static void clear() { SCRAPES.clear(); current = null; }

    /** Moves the points and returns true when the tail is under muscle control this frame. */
    public static boolean drive(double[][] p, double[][] prev, double[][] target) {
        if (!AlienViews.station || !(current instanceof Player who)) return false;
        AlienView v = AlienViews.get(who.getUUID());
        if (v != null && v.passage() != null && feed(v, p, prev, target)) return true;
        if (v == null || v.act != Act.STAB && v.act != Act.SWEEP) return false;
        float t = v.actTime(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false));
        boolean stab = v.act == Act.STAB;
        float w = stab ? Math.min(Mth.clamp(t / 4, 0, 1), Mth.clamp((18 - t) / 5, 0, 1)) : Math.min(Mth.clamp(t / 6, 0, 1), Mth.clamp((20 - t) / 4, 0, 1));
        if (w <= 0) return false;
        Vector3d up = v.up(), aim = vec(who.getViewVector(1)), fwd = v.surface != null ? new Vector3d(v.surface.fwd) : vec(Vec3.directionFromRotation(0, who.yBodyRot));
        Vector3d root = new Vector3d(target[1][0], target[1][1], target[1][2]);
        Vector3d a, b, c;
        if (stab) {
            // coil over the back, then drive the blade along the aim and pull it home
            Vector3d eye = vec(who.getEyePosition(1));
            Vector3d coil = new Vector3d(root).fma(3.1, up).fma(-0.5, fwd), hit = new Vector3d(eye).fma(5, aim).fma(-0.25, up);
            float k = Mth.clamp((t - 7.5f) / 2.5f, 0, 1) - Mth.clamp((t - 12) / 5, 0, 1);
            k = k * k * (3 - 2 * k);
            c = coil.lerp(hit, k);
            a = new Vector3d(root).fma(-1.5 + 0.9 * k, fwd).fma(1.4, up);
            b = new Vector3d(root).fma(2.9 - 0.7 * k, up).fma(-1.2 + 2.6 * k, fwd);
        } else {
            double r = -Math.toRadians(v.sweepAngle(Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false)));
            Vector3d back = new Vector3d(fwd).negate().rotateAxis(r, up.x, up.y, up.z), trail = new Vector3d(fwd).negate().rotateAxis(r + 0.5, up.x, up.y, up.z);
            a = new Vector3d(root).fma(1.6, back);
            b = new Vector3d(root).fma(3.4, back).fma(-0.35, up);
            c = new Vector3d(root).fma(3.6, back).fma(2.4, trail).fma(-0.45, up);
        }
        for (int i = 2; i < POINTS; i++) {
            double u = (i - 1) / (double) (POINTS - 2), n = 1 - u;
            double x = n * n * n * root.x + 3 * n * n * u * a.x + 3 * n * u * u * b.x + u * u * u * c.x;
            double y = n * n * n * root.y + 3 * n * n * u * a.y + 3 * n * u * u * b.y + u * u * u * c.y;
            double z = n * n * n * root.z + 3 * n * n * u * a.z + 3 * n * u * u * b.z + u * u * u * c.z;
            p[i][0] += (x - p[i][0]) * w; p[i][1] += (y - p[i][1]) * w; p[i][2] += (z - p[i][2]) * w;
            System.arraycopy(p[i], 0, prev[i], 0, 3);
        }
        for (int i = 0; i < 2; i++) { System.arraycopy(target[i], 0, p[i], 0, 3); System.arraycopy(target[i], 0, prev[i], 0, 3); }
        return true;
    }

    /** The tail is paid out through the opening, tip first; what is still inside lies in folds on the duct floor. Once the body follows, gravity takes over. */
    private static boolean feed(AlienView v, double[][] p, double[][] prev, double[][] target) {
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        double t = v.passed(partial);
        VentPath way = v.passage();
        double w = way.kind() == VentPath.Kind.TAIL ? Mth.clamp(t / 2, 0, 1) : way.kind() == VentPath.Kind.DROP ? Mth.clamp((8 - t) / 6, 0, 1) : 0;
        if (w <= 0) return false;
        double[] run = new double[POINTS];
        for (int i = 2; i < POINTS; i++) run[i] = run[i - 1] + Math.sqrt(sq(target[i][0] - target[i - 1][0]) + sq(target[i][1] - target[i - 1][1]) + sq(target[i][2] - target[i - 1][2]));
        double total = run[POINTS - 1], out = way.kind() == VentPath.Kind.TAIL ? Mth.clamp(t / 9, 0, 1) : 1;
        out = 1 - (1 - out) * (1 - out);
        Vec3 d = Vec3.directionFromRotation(0, way.yaw()), side = Vec3.directionFromRotation(0, way.yaw() + 90);
        Vector3d root = new Vector3d(target[1][0], target[1][1], target[1][2]), edge = vec(way.rim().add(d.scale(-.95)).add(0, .1, 0));
        double straight = root.distance(edge), below = Mth.clamp(total - straight, 0, 4.2) * out, inside = Math.max(straight, total - below);
        double fold = Math.sqrt(Math.max(0, inside * inside - straight * straight)) / 8, sway = Math.sin(t * .35) * .16;
        for (int i = 2; i < POINTS; i++) {
            double x, y, z;
            if (run[i] < inside) {
                double u = run[i] / inside, s = Math.sin(u * 4 * Math.PI) * fold;
                x = Mth.lerp(u, root.x, edge.x) + side.x * s; y = Mth.lerp(Math.min(1, u * 1.6), root.y, edge.y); z = Mth.lerp(u, root.z, edge.z) + side.z * s;
            } else {
                double down = run[i] - inside, s = sway * down * down / 6;
                x = edge.x + side.x * s; y = edge.y - down; z = edge.z + side.z * s;
            }
            p[i][0] += (x - p[i][0]) * w; p[i][1] += (y - p[i][1]) * w; p[i][2] += (z - p[i][2]) * w;
            System.arraycopy(p[i], 0, prev[i], 0, 3);
        }
        for (int i = 0; i < 2; i++) { System.arraycopy(target[i], 0, p[i], 0, 3); System.arraycopy(target[i], 0, prev[i], 0, 3); }
        return true;
    }
    private static double sq(double x) { return x * x; }

    /** After the physics step: the blade dragging over something solid is heard exactly where it touches. */
    public static void contact(double[] tip, boolean grounded) {
        if (!AlienViews.station || current == null || !AlienViews.clapper(current.getUUID())) return; // menu stand-ins have no place in the world
        Vec3 at = new Vec3(tip[0], tip[1], tip[2]);
        Scrape s = SCRAPES.get(current.getId());
        long now = current.level().getGameTime();
        double moved = s == null ? 0 : s.at.distanceTo(at);
        if (moved > 2) moved = 0;
        double run = grounded ? (s == null ? 0 : s.run) + moved : 0;
        long next = s == null ? now : s.next;
        if (run > 0.9 && now >= next) {
            Sfx.play(current.level(), at, "alien.tail_scrape", 0.45f, 0.9f + current.level().random.nextFloat() * 0.2f);
            run = 0;
            next = now + 9 + current.level().random.nextInt(8);
        }
        SCRAPES.put(current.getId(), new Scrape(at, run, Math.min(next, now + 20)));
    }

    private static Vector3d vec(Vec3 v) { return new Vector3d(v.x, v.y, v.z); }
}
