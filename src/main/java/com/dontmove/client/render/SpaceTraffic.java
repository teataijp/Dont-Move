package com.dontmove.client.render;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Ships, satellites, a relay and drifting debris around Asterion. Positions are a pure function of world time, so everyone sees the same sky. */
public final class SpaceTraffic {
    private SpaceTraffic() {}
    public static final int FREIGHTER = 0, COURIER = 1, SATELLITE = 2, RELAY = 3, ROCK = 4, PANEL = 5, MODELS = 6;

    public static final class Body {
        public final int model;
        final float scale, seed, speed;
        final Vector3f a, b, axis;
        final boolean lane;
        public final Vector3f pos = new Vector3f();
        public final Quaternionf rot = new Quaternionf();
        public float fade = 1;
        /** Squared distance to the camera, for sorting. */
        public float order;

        private Body(int model, float scale, float seed, float speed, Vector3f a, Vector3f b, Vector3f axis, boolean lane) {
            this.model = model; this.scale = scale; this.seed = seed; this.speed = speed; this.a = a; this.b = b; this.axis = axis; this.lane = lane;
        }

        public void update(double seconds) {
            if (lane) { // straight run from a to b, fading in and out at the ends, then again after a pause
                double len = a.distance(b), period = len / speed * 1.25, t = Math.floorMod((long) ((seconds + seed) * 1000), (long) (period * 1000)) / 1000.0;
                float f = (float) (t * speed / len);
                a.lerp(b, Math.min(f, 1), pos);
                fade = f >= 1 ? 0 : Math.min(1, Math.min(f, 1 - f) * 14);
                Vector3f d = new Vector3f(b).sub(a).normalize();
                rot.identity().rotateY((float) Math.atan2(d.x, d.z)).rotateX(-(float) Math.asin(d.y)).rotateZ((float) Math.sin(seconds * .13 + seed) * .06f);
            } else { // slow orbit about the station: a = radius, height, phase
                double w = a.z + seconds * speed;
                pos.set((float) Math.cos(w) * a.x, a.y + (float) Math.sin(seconds * .021 + seed) * 5, (float) Math.sin(w) * a.x);
                rot.identity().rotateAxis((float) ((seconds * b.x + seed) % (Math.PI * 2)), axis);
            }
        }

        public Matrix4f matrix(Matrix4f out, double cx, double cy, double cz) {
            return out.translate((float) (pos.x - cx), (float) (pos.y - cy), (float) (pos.z - cz)).rotate(rot).scale(scale);
        }
    }

    public static List<Body> create() {
        List<Body> out = new ArrayList<>();
        Vector3f up = new Vector3f(0, 1, 0);
        // Behind Asterion as seen from the shuttle, so the lounge window always has something slow to look at.
        out.add(lane(FREIGHTER, 1.5f, 0, 7, -820, 190, 560, 900, 90, 700));
        out.add(lane(FREIGHTER, 1.1f, 160, 9, 700, 250, -520, -760, 170, -640));
        out.add(lane(COURIER, 1.7f, 20, 26, 760, 120, 380, -640, 210, 520));
        out.add(lane(COURIER, 1.4f, 5, 31, -520, 40, 420, 620, 260, 300));
        out.add(lane(COURIER, 1.6f, 48, 24, -420, 190, -620, -360, 60, 660));
        out.add(lane(COURIER, 1.5f, 77, 22, 420, 60, 640, 380, 210, -680));
        out.add(new Body(SATELLITE, 1.6f, 1, .0042f, new Vector3f(270, 175, 1.9f), new Vector3f(.05f, 0, 0), up, false));
        out.add(new Body(SATELLITE, 1.3f, 4, -.0034f, new Vector3f(320, 20, 4.4f), new Vector3f(.04f, 0, 0), new Vector3f(.2f, 1, .1f).normalize(), false));
        out.add(new Body(SATELLITE, 1.1f, 9, .0029f, new Vector3f(360, 240, 3.3f), new Vector3f(.06f, 0, 0), new Vector3f(.5f, 1, 0).normalize(), false));
        out.add(new Body(RELAY, 2.2f, 2, 0, new Vector3f(470, 210, 2.35f), new Vector3f(.02f, 0, 0), up, false));
        Random r = new Random(1337);
        for (int i = 0; i < 34; i++) {
            Vector3f axis = new Vector3f(r.nextFloat() - .5f, r.nextFloat() - .5f, r.nextFloat() - .5f).normalize();
            out.add(new Body(i % 4 == 3 ? PANEL : ROCK, .8f + r.nextFloat() * r.nextFloat() * 4.5f, r.nextFloat() * 6, .0011f + r.nextFloat() * .0016f,
                    new Vector3f(255 + r.nextFloat() * 240, -40 + r.nextFloat() * 260, r.nextFloat() * 6.283f), new Vector3f(.03f + r.nextFloat() * .16f, 0, 0), axis, false));
        }
        return out;
    }

    private static Body lane(int model, float scale, float seed, float speed, float x0, float y0, float z0, float x1, float y1, float z1) {
        return new Body(model, scale, seed, speed, new Vector3f(x0, y0, z0), new Vector3f(x1, y1, z1), null, true);
    }

    private static final int HULL = 0xD9D5CF, DARK = 0x3A3F4C, GLASS = 0x5FE8F0, WARM = 0xFFD9A0, RED = 0xFF4048, GREEN = 0x40FF8A;
    private static int lit(int rgb) { return Mesh.color(rgb, 0); }
    private static int glow(int rgb, float e) { return Mesh.color(rgb, Math.round(e * 127)); }
    private static int blink(int rgb) { return Mesh.color(rgb, 255); }

    /** Low poly models, +Z forward, roughly one block per unit. */
    public static Mesh model(int id) {
        Mesh m = new Mesh();
        switch (id) {
            case FREIGHTER -> {
                m.box(-1.5f, -1.5f, -30, 1.5f, 1.5f, 26, lit(DARK), 0);
                int[] cargo = {0xC9803C, 0x4F6FA8, 0xD9D5CF, 0x8A5AA8, 0x3F9088, 0xB8B2A6};
                for (int i = 0; i < 6; i++) for (int s = -1; s <= 1; s += 2) {
                    float z = -20 + i * 7.2f;
                    m.box(s < 0 ? -6 : 1.7f, -3.4f, z, s < 0 ? -1.7f : 6, 3.4f, z + 6.4f, lit(cargo[(i * 2 + (s + 1) / 2) % 6]), 0);
                }
                m.box(-4, -3, 26, 4, 4, 34, lit(HULL), 0); m.box(-3, 1.6f, 33.6f, 3, 2.8f, 34.2f, glow(WARM, 1), 0); m.box(-2, 4, 27, 2, 6, 31, lit(HULL), 0);
                m.box(-5, -4, -38, 5, 4, -30, lit(0x8F94A0), 0);
                for (int s = -1; s <= 1; s += 2) m.box(s * 2.6f - 1.7f, -1.7f, -38.4f, s * 2.6f + 1.7f, 1.7f, -37.9f, glow(0x8FC8FF, 1), 0);
                m.box(-6.4f, -.4f, 20, -6, .4f, 20.8f, blink(RED), 0); m.box(6, -.4f, 20, 6.4f, .4f, 20.8f, blink(GREEN), 0); m.box(-.4f, 6, 28, .4f, 6.8f, 28.8f, blink(0xFFFFFF), 0);
            }
            case COURIER -> {
                m.box(-1.4f, -1, -4, 1.4f, 1.2f, 4, lit(HULL), 0); m.box(-1, -.7f, 4, 1, .8f, 6, lit(HULL), 0); m.box(-1.05f, .2f, 3.2f, 1.05f, 1.3f, 5, glow(GLASS, .55f), 0);
                m.box(-5, -.25f, -3.6f, 5, .15f, -.6f, lit(0xAFA9B8), 0); m.box(-.25f, 1.2f, -4, .25f, 3, -2, lit(0xAFA9B8), 0);
                m.box(-1, -.6f, -4.6f, 1, .7f, -3.95f, glow(0x7FE4FF, 1), 0);
                m.box(-5.2f, -.2f, -2.4f, -5, .1f, -1.8f, blink(RED), 0); m.box(5, -.2f, -2.4f, 5.2f, .1f, -1.8f, blink(GREEN), 0);
            }
            case SATELLITE -> {
                m.box(-1.3f, -1.6f, -1.3f, 1.3f, 1.6f, 1.3f, lit(0xD8B66A), 0); m.box(-9.5f, -.1f, -.1f, 9.5f, .1f, .1f, lit(DARK), 0);
                for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) { float x = s * (3.3f + i * 2.5f); m.box(x - 1.1f, -.06f, -1.8f, x + 1.1f, .06f, 1.8f, lit(0x2F4F9C), 0); }
                m.box(-1.6f, 1.8f, -1.6f, 1.6f, 2, 1.6f, lit(HULL), 0); m.box(-.12f, 2, -.12f, .12f, 3.8f, .12f, lit(HULL), 0); m.box(-.25f, 3.8f, -.25f, .25f, 4.2f, .25f, blink(RED), 0);
            }
            case RELAY -> {
                for (int i = 0; i < 16; i++) { // octagonal-ish ring of boxes
                    double a = Math.PI * i / 8; float x = (float) Math.cos(a) * 17, z = (float) Math.sin(a) * 17;
                    m.box(x - 3, -1.4f, z - 3, x + 3, 1.4f, z + 3, lit(i % 2 == 0 ? HULL : 0x9DA1AC), 0);
                    m.box(x - 1.4f, 1.4f, z - 1.4f, x + 1.4f, 1.7f, z + 1.4f, glow(i % 4 == 0 ? WARM : GLASS, .9f), 0);
                }
                m.box(-17, -.5f, -.5f, 17, .5f, .5f, lit(DARK), 0); m.box(-.5f, -.5f, -17, .5f, .5f, 17, lit(DARK), 0);
                m.box(-3, -9, -3, 3, 9, 3, lit(HULL), 0); m.box(-3.1f, 2, -3.1f, 3.1f, 3, 3.1f, glow(WARM, .9f), 0); m.box(-3.1f, -4, -3.1f, 3.1f, -3.4f, 3.1f, glow(GLASS, .9f), 0);
                m.box(-.3f, 9, -.3f, .3f, 18, .3f, lit(DARK), 0); m.box(-.6f, 18, -.6f, .6f, 19.2f, .6f, blink(RED), 0);
            }
            case ROCK -> { m.box(-1, -.7f, -.8f, .9f, .8f, .9f, lit(0x6E6672), 0); m.box(-.4f, -1.1f, -.5f, 1.3f, .5f, .5f, lit(0x7D7480), 0); m.box(-1.3f, -.2f, -.3f, .2f, .6f, 1.2f, lit(0x5D5764), 0); }
            default -> { m.box(-1.6f, -.08f, -1, 1.5f, .08f, 1.1f, lit(0xA9A6AE), 0); m.box(-1.2f, .08f, -.7f, .1f, .2f, .5f, lit(0x4A5468), 0); m.box(.6f, -.5f, .2f, .9f, .1f, .5f, lit(DARK), 0); }
        }
        return m;
    }
}
