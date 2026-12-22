package com.dontmove.task;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Every workstation type: size, solidity, who may read it and the clickable parts. Geometry is in sixteenths of a block in the
 * fixture's own frame: origin on the floor at the centre, +x to the right of someone facing it, +z toward that person.
 */
public enum Kind {
    // 01
    DISPENSER(32, 35, 16, 0, p(-14, 23, 4, -8, 30, 10), p(-7, 23, 4, -1, 30, 10), p(1, 23, 4, 7, 30, 10), p(8, 23, 4, 14, 30, 10),
            p(9, 7, 4, 15, 15, 10), p(-7, 5, -5, 7, 20, 9)),
    ANALYZER(24, 28, 18, 0, p(-10, 8, -8, 10, 25, 10)), DELIVERY(16, 36, 16, 0, p(-8, 6, -8, 8, 28, 9)), CHEM_TERMINAL(28, 32, 14, 4.5),
    // 02
    VALVE(24, 36, 16, 0, p(-11, 7, 2, -3, 20, 10), p(3, 7, 2, 11, 20, 10), p(-3, 7, 2, 3, 20, 10)),
    CARTRIDGE_RACK(30, 24, 14, 0, p(-13, 6, -5, -5, 22, 8), p(-4, 6, -5, 4, 22, 8), p(5, 6, -5, 13, 22, 8)),
    CORE(32, 38, 24, 0, p(-14, 8, 4, -5, 24, 13), p(-4.5, 8, 4, 4.5, 24, 13), p(5, 8, 4, 14, 24, 13)),
    // 03
    POWER_PANEL(32, 36, 14, 0, p(-15, 21, 1, -9, 33, 5), p(-9, 21, 1, -3, 33, 5), p(-3, 21, 1, 3, 33, 5), p(3, 21, 1, 9, 33, 5), p(9, 21, 1, 15, 33, 5),
            p(-15, 3, 1, -9, 16, 5), p(-9, 3, 1, -3, 16, 5), p(-3, 3, 1, 3, 16, 5), p(3, 3, 1, 9, 16, 5), p(9, 3, 1, 15, 16, 5)),
    POWER_TERMINAL(32, 32, 14, 4.5, p(-14, 0, -7, 18, 32, 9)),
    // 04
    STOVE(30, 28, 20, 0, p(-14, 13, -9, -1, 24, 8), p(1, 13, -9, 14, 24, 8), p(-13, 2, 6, 13, 12, 12)),
    PREP(32, 24, 22, 0, p(-16, 13, -11, -10.7, 21, -1), p(-10.7, 13, -11, -5.3, 21, -1), p(-5.3, 13, -11, 0, 21, -1), p(0, 13, -11, 5.3, 21, -1),
            p(5.3, 13, -11, 10.7, 21, -1), p(10.7, 13, -11, 16, 21, -1), p(-9, 13, -1, 8, 17.5, 11), p(9, 9, -1, 16, 16, 12)),
    SERVE(28, 30, 18, 0, p(-13, 11, -8, 13, 27, 10)), ORDER(28, 32, 14, 6),
    // 05
    MANIFEST(28, 32, 14, 4.5), CARGO_PAD(28, 14, 28, false, 0, p(-14, 0, -14, 14, 14, 14)),
    PARCELS(32, 38, 14, 0, p(-17, 4, -7, -6, 17, 8), p(-5.5, 4, -7, 5.5, 17, 8), p(6, 4, -7, 17, 17, 8),
            p(-17, 20, -7, -6, 33, 8), p(-5.5, 20, -7, 5.5, 33, 8), p(6, 20, -7, 17, 33, 8)),
    // 06, slots run back, right, front, left
    CENTRIFUGE(26, 22, 26, 0, p(-3, 12, -9, 3, 16.5, -3), p(3, 12, -3, 9, 16.5, 3), p(-3, 12, 3, 3, 16.5, 9), p(-9, 12, -3, -3, 16.5, 3), p(-6, 4, 9, 6, 11.5, 14)),
    MICROSCOPE(32, 33, 18, 4.0, p(-16, 10, 3, -7, 16, 11), p(7, 10, 3, 16, 16, 11), p(-6, 10, 3, 6, 16, 11)),
    SAMPLES(32, 24, 12, 0, p(-15, 9, -2, -10, 22, 3), p(-10, 9, -2, -5, 22, 3), p(-5, 9, -2, 0, 22, 3), p(0, 9, -2, 5, 22, 3), p(5, 9, -2, 10, 22, 3), p(10, 9, -2, 15, 22, 3)),
    // 07
    TRAY(30, 36, 24, 0, p(-14, 2, 7, -5, 11, 14), p(-4.5, 2, 7, 4.5, 11, 14), p(5, 2, 7, 14, 11, 14), p(-13, 12, -9, 13, 31, 9)),
    CARDS(28, 32, 14, 4.5), HARVEST(26, 24, 20, 0, p(-12, 4, -9, 12, 22, 10)),
    // 08
    DIALS(32, 30, 14, 0, p(-16, 17, 2, -11, 27, 5), p(-11, 17, 2, -6, 27, 5), p(-5, 17, 2, 0, 27, 5), p(0, 17, 2, 5, 27, 5), p(6, 17, 2, 11, 27, 5), p(11, 17, 2, 16, 27, 5),
            p(-15, 9, 2, -10, 16, 5), p(-10, 9, 2, -5, 16, 5), p(-5, 9, 2, 0, 16, 5), p(0, 9, 2, 5, 16, 5), p(5, 9, 2, 10, 16, 5), p(10, 9, 2, 15, 16, 5)),
    RECEIVER(28, 36, 16, 4.5), WAVE_SCREEN(32, 34, 10, 9),
    // 09
    BIN(22, 30, 20, 0, p(-10, 4, -9, 10, 29, 11)), LEVER(20, 32, 16, 0, p(-10, 2, -8, 10, 31, 10)), INTAKE(32, 24, 20, 0, p(-16, 8, -9, 16, 23, 11)),
    // 10
    RINGS(32, 44, 26, 0, p(-14, 5, 10, -9.5, 13, 14), p(-9.5, 5, 10, -5, 13, 14), p(-4.5, 5, 10, 0, 13, 14), p(0, 5, 10, 4.5, 13, 14), p(5, 5, 10, 9.5, 13, 14), p(9.5, 5, 10, 14, 13, 14)),
    // 11
    CHARGER(20, 32, 16, 0, p(-9, 5, -7, 9, 30, 10)), CELL_RACK(30, 24, 14, 0, p(-13, 6, -5, -5, 22, 8), p(-4, 6, -5, 4, 22, 8), p(5, 6, -5, 13, 22, 8)),
    CELL_SOCKET(18, 28, 14, 0, p(-8, 4, -6, 8, 27, 9)),
    // 12
    PRESS_READER(28, 32, 14, 3.5, p(-14, 0, -7, 14, 32, 9)), PRESS_GAUGE(26, 38, 16, 0, p(-11, 3, 2, -3, 17, 11), p(3, 3, 2, 11, 17, 11), p(-3, 3, 2, 3, 17, 11)),
    // 13, bins: casing, gear, spring, board, second models above
    BENCH(32, 32, 22, 0, p(-16, 16, -11, -8, 22.5, -2), p(-8, 16, -11, 0, 22.5, -2), p(0, 16, -11, 8, 22.5, -2), p(8, 16, -11, 16, 22.5, -2),
            p(-16, 22.5, -11, -8, 30, -2), p(-8, 22.5, -11, 0, 30, -2), p(0, 22.5, -11, 8, 30, -2), p(8, 22.5, -11, 16, 30, -2),
            p(-7, 12, -2, 7, 19, 11), p(-17, 11, 1, -8, 17, 12), p(8, 11, 1, 17, 17, 12)),
    BLUEPRINT(32, 34, 10, 7),
    // 14
    TOOL_STAND(16, 28, 14, 0, p(-8, 0, -7, 8, 28, 8)), PATCH(22, 4, 22, false, 0, p(-11, 0, -11, 11, 5, 11)),
    // 15
    FILTER(32, 30, 18, 0, p(-6, 5, -7, 6, 26, 10), p(7, 5, -7, 16, 26, 10), p(-16, 5, -7, -7, 26, 10)),
    TEMPERATURE(22, 36, 14, 0, p(-10, 3, 2, -1, 13, 10), p(1, 3, 2, 10, 13, 10)),
    FEEDER(32, 38, 20, 0, p(-15, 23, -6, -5.5, 37, 10), p(-5, 23, -6, 5, 37, 10), p(5.5, 23, -6, 15, 37, 10), p(-16, 1, 5, 16, 7, 12)),
    AQUA_CARD(28, 32, 14, 4.5),
    // 16
    CAL_PAD(48, 3, 48, 0, p(-24, 0, -24, 24, 5, 24)), CAL_MONITOR(77, 52, 22, 0), CAL_READER(24, 1, 24, false, 0);

    /** Overall size in sixteenths. */
    public final double w, h, d;
    public final boolean solid;
    /** How close, in blocks, someone must be to read this station's private display. Zero: it has none. */
    public final double read;
    public final AABB[] parts;

    Kind(double w, double h, double d, double read, AABB... parts) { this(w, h, d, true, read, parts); }
    Kind(double w, double h, double d, boolean solid, double read, AABB... parts) {
        this.w = w; this.h = h; this.d = d; this.solid = solid; this.read = read; this.parts = parts;
    }

    private static AABB p(double x0, double y0, double z0, double x1, double y1, double z1) {
        return new AABB(x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16);
    }

    static final Kind[] ALL = values();

    /** Controls that repeat while the use key is held. */
    public boolean repeats(int part) {
        return switch (this) {
            case DISPENSER -> part < 4;
            case VALVE, PRESS_GAUGE, TEMPERATURE -> part < 2;
            case DIALS -> part < 6;
            case RINGS, PATCH -> true;
            default -> false;
        };
    }

    /** Axis-aligned bounds of the turned footprint, relative to the fixture position. */
    AABB bounds(float yaw) {
        // A low step people walk onto: keep it inside the drawn pad instead of around its turned corners.
        if (this == CAL_PAD) return new AABB(-1.375, 0, -1.375, 1.375, h / 16, 1.375);
        double a = Math.toRadians(yaw), c = Math.abs(Math.cos(a)), s = Math.abs(Math.sin(a));
        double hx = (w * c + d * s) / 32, hz = (w * s + d * c) / 32;
        return new AABB(-hx, 0, -hz, hx, h / 16, hz);
    }

    public static Vec3 front(float yaw) { double a = Math.toRadians(yaw); return new Vec3(-Math.sin(a), 0, Math.cos(a)); }
    /** World offset to fixture frame. */
    public static Vec3 toLocal(Vec3 v, float yaw) {
        double a = Math.toRadians(yaw), c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x * c + v.z * s, v.y, -v.x * s + v.z * c);
    }
    public static Vec3 toWorld(Vec3 v, float yaw) {
        double a = Math.toRadians(yaw), c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x * c - v.z * s, v.y, v.x * s + v.z * c);
    }
}
