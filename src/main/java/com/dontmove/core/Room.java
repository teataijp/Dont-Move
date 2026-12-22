package com.dontmove.core;

/**
 * The 13 named spaces of Asterion. Pure data, no Minecraft types.
 * Departments are 30 degree wedges; index 0 is north (-Z) and they advance clockwise (east next).
 */
public enum Room {
    ATRIUM("Central Atrium", 0xEAF7FF, -1, 0.00f, 2.6f, 22),
    COMMAND("Command", 0xFFD36B, 0, 0.00f, 1.1f, 11),
    COMMUNICATIONS("Communications", 0x176BFF, 1, 0.00f, 0.6f, 9),
    LABORATORY("Laboratory", 0xA855F7, 2, 0.00f, 1.3f, 9),
    MEDICAL("Medical", 0x63FFD1, 3, 0.00f, 1.0f, 8),
    ENGINEERING("Engineering", 0xFF791F, 4, 0.40f, 1.8f, 11),
    REACTOR("Reactor", 0xFF294C, 5, 0.30f, 3.2f, 16),
    LIFE_SUPPORT("Life Support", 0x00C9BC, 6, 0.20f, 1.7f, 10),
    WASTE("Waste", 0xAEFF32, 7, 0.30f, 2.0f, 10),
    CARGO("Cargo", 0xFFD21C, 8, 0.20f, 2.8f, 14),
    CAFETERIA("Cafeteria", 0xFFAA62, 9, 0.10f, 1.2f, 9),
    HYDROPONICS("Hydroponics", 0x35E878, 10, 0.10f, 0.8f, 11),
    LOUNGE("Lounge", 0x6754FF, 11, 0.00f, 1.6f, 9);

    public static final double PLAZA_RADIUS = 20, PROMENADE_RADIUS = 30, OUTER_RADIUS = 55;

    public final String title;
    public final int color;
    /** Wedge index 0..11 clockwise from north, or -1 for the Atrium (which includes the promenade). */
    public final int wedge;
    /** Proposed ambient masking 0..1 near active loud machinery. */
    public final float masking;
    /** Reverb decay in seconds. */
    public final float reverb;
    public final int ceiling;

    Room(String title, int color, int wedge, float masking, float reverb, int ceiling) {
        this.title = title; this.color = color; this.wedge = wedge;
        this.masking = masking; this.reverb = reverb; this.ceiling = ceiling;
    }

    /** Compass bearing of the wedge centre in degrees, clockwise from north. */
    public double bearing() { return Math.max(0, wedge) * 30.0; }

    /** World X of a point at this room's centre bearing plus offset degrees. */
    public double x(double radius, double offsetDeg) { return Math.sin(Math.toRadians(bearing() + offsetDeg)) * radius; }

    /** World Z of a point at this room's centre bearing plus offset degrees. North is -Z. */
    public double z(double radius, double offsetDeg) { return -Math.cos(Math.toRadians(bearing() + offsetDeg)) * radius; }

    /** Room at a horizontal position, or null when outside the deck. */
    public static Room at(double x, double z) {
        double r = Math.sqrt(x * x + z * z);
        if (r > OUTER_RADIUS + 1) return null;
        if (r <= PROMENADE_RADIUS) return ATRIUM;
        double deg = Math.toDegrees(Math.atan2(x, -z));
        int w = Math.floorMod((int) Math.floor((deg + 15.0) / 30.0), 12);
        return values()[w + 1];
    }
}
