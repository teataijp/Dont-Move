package com.dontmove.client.render;

import java.util.Arrays;

/** Growable triangle list, 5 ints per vertex: position (3 floats), colour RGBA8, normal (3 signed bytes) + tag byte. No GL. */
public final class Mesh {
    public static final int STRIDE = 5;
    private int[] data = new int[STRIDE * 6 * 256];
    private int size;

    public int vertices() { return size / STRIDE; }
    public int[] trimmed() { return Arrays.copyOf(data, size); }

    private void vertex(float x, float y, float z, int rgba, int normal) {
        if (size + STRIDE > data.length) data = Arrays.copyOf(data, data.length * 2);
        data[size++] = Float.floatToRawIntBits(x); data[size++] = Float.floatToRawIntBits(y); data[size++] = Float.floatToRawIntBits(z);
        data[size++] = rgba; data[size++] = normal;
    }

    /** rgb 0xRRGGBB plus alpha 0..255 in the byte order GL reads on little endian. */
    public static int color(int rgb, int alpha) { return (rgb >> 16 & 255) | (rgb & 0xFF00) | (rgb & 255) << 16 | alpha << 24; }
    public static int normal(float x, float y, float z, int tag) { return (Math.round(x * 127) & 255) | (Math.round(y * 127) & 255) << 8 | (Math.round(z * 127) & 255) << 16 | tag << 24; }

    /** Corners counter-clockwise seen from the normal side. */
    public void quad(float ax, float ay, float az, float bx, float by, float bz, float cx, float cy, float cz, float dx, float dy, float dz, int rgba, int normal) {
        vertex(ax, ay, az, rgba, normal); vertex(bx, by, bz, rgba, normal); vertex(cx, cy, cz, rgba, normal);
        vertex(ax, ay, az, rgba, normal); vertex(cx, cy, cz, rgba, normal); vertex(dx, dy, dz, rgba, normal);
    }

    /** Axis aligned rectangle: axis 0 x, 1 y, 2 z; positive tells which way it faces; u and v are the next two axes in order. */
    public void face(int axis, boolean positive, float at, float u0, float v0, float u1, float v1, int rgba, int tag) {
        int n = normal(axis == 0 ? positive ? 1 : -1 : 0, axis == 1 ? positive ? 1 : -1 : 0, axis == 2 ? positive ? 1 : -1 : 0, tag);
        if (!positive) { float t = u0; u0 = u1; u1 = t; }
        switch (axis) { // (u,v) = (y,z), (z,x), (x,y): right handed for the positive side
            case 0 -> quad(at, u0, v0, at, u1, v0, at, u1, v1, at, u0, v1, rgba, n);
            case 1 -> quad(v0, at, u0, v0, at, u1, v1, at, u1, v1, at, u0, rgba, n);
            default -> quad(u0, v0, at, u1, v0, at, u1, v1, at, u0, v1, at, rgba, n);
        }
    }

    public void box(float x0, float y0, float z0, float x1, float y1, float z1, int rgba, int tag) {
        face(0, true, x1, y0, z0, y1, z1, rgba, tag); face(0, false, x0, y0, z0, y1, z1, rgba, tag);
        face(1, true, y1, z0, x0, z1, x1, rgba, tag); face(1, false, y0, z0, x0, z1, x1, rgba, tag);
        face(2, true, z1, x0, y0, x1, y1, rgba, tag); face(2, false, z0, x0, y0, x1, y1, rgba, tag);
    }
}
