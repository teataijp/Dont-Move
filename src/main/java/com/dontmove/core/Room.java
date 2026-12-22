package com.dontmove.core;

/**
 * The 13 named spaces of Asterion. Pure data, no Minecraft types.
 * Their footprints are in {@link Plan}. The order follows the hull clockwise from the bow.
 */
public enum Room {
    ATRIUM("Central Atrium", 0xEAF7FF, 0.00f, 2.6f, 22),
    COMMAND("Command", 0xFFD36B, 0.00f, 1.1f, 13),
    COMMUNICATIONS("Communications", 0x176BFF, 0.00f, 0.6f, 11),
    LABORATORY("Laboratory", 0xA855F7, 0.00f, 1.3f, 11),
    MEDICAL("Medical", 0x63FFD1, 0.00f, 1.0f, 10),
    ENGINEERING("Engineering", 0xFF791F, 0.40f, 1.8f, 13),
    REACTOR("Reactor", 0xFF294C, 0.30f, 3.2f, 18),
    LIFE_SUPPORT("Life Support", 0x00C9BC, 0.20f, 1.7f, 11),
    WASTE("Waste", 0xAEFF32, 0.30f, 2.0f, 12),
    CARGO("Cargo", 0xFFD21C, 0.20f, 2.8f, 15),
    CAFETERIA("Cafeteria", 0xFFAA62, 0.10f, 1.2f, 12),
    HYDROPONICS("Hydroponics", 0x35E878, 0.10f, 0.8f, 14),
    LOUNGE("Lounge", 0x6754FF, 0.00f, 1.6f, 10);

    public final String title;
    public final int color;
    /** Proposed ambient masking 0..1 near active loud machinery. */
    public final float masking;
    /** Reverb decay in seconds. */
    public final float reverb;
    public final int ceiling;

    Room(String title, int color, float masking, float reverb, int ceiling) {
        this.title = title; this.color = color; 
        this.masking = masking; this.reverb = reverb; this.ceiling = ceiling;
    }

    /** Middle of the room on the floor plan. */
    public double cx() { return Plan.centreX(this); }
    public double cz() { return Plan.centreZ(this); }

    /** Room at a horizontal position, walls included, or null outside the hull. Corridors belong to the Atrium. */
    public static Room at(double x, double z) { return Plan.room(x, z); }
}
