package com.dontmove.core;

/**
 * The 13 named spaces of Asterion. Pure data, no Minecraft types.
 * Their footprints depend on the map and are in {@link Layout}. The order runs clockwise from the bow.
 */
public enum Room {
    ATRIUM("Central Atrium", 0xEAF7FF, 0.00f, 2.6f),
    COMMAND("Command", 0xFFD36B, 0.00f, 1.1f),
    COMMUNICATIONS("Communications", 0x176BFF, 0.00f, 0.6f),
    LABORATORY("Laboratory", 0xA855F7, 0.00f, 1.3f),
    MEDICAL("Medical", 0x63FFD1, 0.00f, 1.0f),
    ENGINEERING("Engineering", 0xFF791F, 0.40f, 1.8f),
    REACTOR("Reactor", 0xFF294C, 0.30f, 3.2f),
    LIFE_SUPPORT("Life Support", 0x00C9BC, 0.20f, 1.7f),
    WASTE("Waste", 0xAEFF32, 0.30f, 2.0f),
    CARGO("Cargo", 0xFFD21C, 0.20f, 2.8f),
    CAFETERIA("Cafeteria", 0xFFAA62, 0.10f, 1.2f),
    HYDROPONICS("Hydroponics", 0x35E878, 0.10f, 0.8f),
    LOUNGE("Lounge", 0x6754FF, 0.00f, 1.6f);

    public final String title;
    public final int color;
    /** Proposed ambient masking 0..1 near active loud machinery. */
    public final float masking;
    /** Reverb decay in seconds. */
    public final float reverb;

    Room(String title, int color, float masking, float reverb) {
        this.title = title; this.color = color;
        this.masking = masking; this.reverb = reverb;
    }

    /** Middle of the room on the map in play. */
    public double cx() { return Layout.now().of(this).cx; }
    public double cz() { return Layout.now().of(this).cz; }

    /** Height of the main ceiling above the floor. */
    public int ceiling() { return Layout.now().of(this).ceiling; }

    /** Room at a horizontal position, walls included, or null outside the hull. Corridors belong to the Atrium. */
    public static Room at(double x, double z) { return Layout.now().room(x, z); }
}
