package com.dontmove.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Floor plan of Asterion Prime, the largest map: a palace of separate pavilions around a great hall. Four boulevards run from
 * the hall to the bridge, the reactor, the greenhouse and the turbine hall; glass bridges over open space tie the pavilions
 * together on the outside. Same conventions as {@link Plan}.
 */
public final class Grand {
    private Grand() {}
    public static final List<Plan.Zone> ZONES = new ArrayList<>();
    public static final List<Plan.Door> DOORS = new ArrayList<>();

    private static void zone(String name, Room room, int ceiling, double cx, double cz, double... o) { ZONES.add(new Plan.Zone(ZONES.size() + 1, name, room, ceiling, cx, cz, o)); }
    private static void rect(String name, int ceiling, double x0, double z0, double x1, double z1) { zone(name, Room.ATRIUM, ceiling, (x0 + x1) / 2, (z0 + z1) / 2, x0, z0, x1, z0, x1, z1, x0, z1); }
    private static void door(Room a, Room b, int x0, int z0, int x1, int z1, boolean alongX, int high) { DOORS.add(new Plan.Door(a, b, x0, z0, x1, z1, alongX, false, high)); }
    private static void upper(Room a, Room b, int x0, int z0, int x1, int z1, boolean alongX) { DOORS.add(new Plan.Door(a, b, x0, z0, x1, z1, alongX, true, 2)); }

    static {
        Room at = Room.ATRIUM, co = Room.COMMAND, cm = Room.COMMUNICATIONS, la = Room.LABORATORY, me = Room.MEDICAL, en = Room.ENGINEERING, re = Room.REACTOR, li = Room.LIFE_SUPPORT, wa = Room.WASTE, ca = Room.CARGO, cf = Room.CAFETERIA, hy = Room.HYDROPONICS, lo = Room.LOUNGE;
        // ---- rooms, in Room order
        zone("Great Hall", at, 36, 0, 18, -18, -14, 18, -14, 30, -2, 30, 38, 18, 50, -18, 50, -30, 38, -30, -2);
        zone("Command", co, 20, 0, -66, -16, -48, 16, -48, 22, -54, 22, -70, 8, -90, -8, -90, -22, -70, -22, -54);
        zone("Communications", cm, 18, 58, -54, 40, -70, 66, -70, 76, -60, 76, -38, 40, -38);
        zone("Laboratory", la, 16, 56, 92, 38, 76, 74, 76, 74, 98, 64, 108, 38, 108);
        zone("Medical", me, 14, 47, -11, 32, -30, 62, -30, 62, 7, 32, 7);
        zone("Engineering", en, 22, 84, 18, 64, -14, 92, -14, 106, 0, 106, 36, 92, 50, 64, 50);
        zone("Reactor", re, 34, 0, 104, -10, 82, 10, 82, 22, 94, 22, 114, 10, 126, -10, 126, -22, 114, -22, 94);
        zone("Life Support", li, 16, 47, 47, 32, 29, 62, 29, 62, 66, 32, 66);
        zone("Waste", wa, 18, -50, 97, -64, 82, -36, 82, -36, 112, -54, 112, -64, 102);
        zone("Cargo", ca, 20, -47, 50, -62, 29, -32, 29, -32, 70, -80, 70, -80, 52, -62, 52);
        zone("Cafeteria", cf, 14, -47, -11, -62, -30, -32, -30, -32, 7, -62, 7);
        zone("Hydroponics", hy, 26, -84, 18, -92, -14, -64, -14, -64, 50, -92, 50, -106, 36, -106, 0);
        zone("Lounge", lo, 16, -56, -57, -64, -74, -38, -74, -38, -40, -74, -40, -74, -64);
        // ---- boulevards
        rect("Fore Boulevard", 18, -9, -46, 9, -16); rect("Aft Boulevard", 18, -9, 52, 9, 80);
        rect("West Boulevard", 18, -62, 9, -32, 27); rect("East Boulevard", 18, 32, 9, 62, 27);
        // ---- bridges
        rect("Rose Bridge", 13, -30, -28, -11, -21); rect("Mercy Bridge", 13, 11, -28, 30, -21);
        rect("Captain's Bridge", 13, -36, -62, -24, -55); rect("Signal Bridge", 13, 24, -62, 38, -55);
        rect("Velvet Bridge", 13, -50, -38, -43, -32); rect("Echo Bridge", 13, 46, -36, 53, -32);
        rect("Garden Skyway", 13, -73, -38, -66, -16); rect("Turbine Skyway", 13, 68, -36, 75, -16);
        rect("Scrap Bridge", 13, -50, 72, -43, 80); rect("Ember Bridge", 13, -34, 98, -24, 105);
        rect("Helix Bridge", 13, 46, 68, 53, 74); rect("Core Bridge", 13, 24, 94, 36, 101);
        rect("Specimen Skyway", 13, 66, 52, 73, 74); rect("Freight Bridge", 13, -30, 56, -11, 63); rect("Water Bridge", 13, 11, 56, 30, 63);
        // ---- portals of the four axes, in line with the hall
        door(at, co, -6, -48, 6, -46, true, 10); door(at, at, -8, -16, 8, -14, true, 13);
        door(at, at, -8, 50, 8, 52, true, 13); door(at, re, -6, 80, 6, 82, true, 13);
        door(at, at, -32, 11, -30, 25, false, 12); door(at, hy, -64, 11, -62, 25, false, 12);
        door(at, at, 30, 11, 32, 25, false, 12); door(at, en, 62, 11, 64, 25, false, 12);
        // ---- rooms next to the hall and the boulevards
        door(cf, at, -32, 2, -30, 7, false, 4); door(at, me, 30, 2, 32, 7, false, 4);
        door(ca, at, -32, 29, -30, 34, false, 4); door(at, li, 30, 29, 32, 34, false, 4);
        door(cf, at, -43, 7, -37, 9, true, 5); door(me, at, 37, 7, 43, 9, true, 5);
        door(at, ca, -59, 27, -53, 29, true, 5); door(at, li, 53, 27, 59, 29, true, 5);
        door(li, en, 62, 34, 64, 39, false, 5); door(hy, ca, -72, 50, -67, 52, true, 5);
        // ---- bridge ends
        door(cf, at, -32, -27, -30, -22, false, 5); door(at, at, -11, -27, -9, -22, false, 5); door(at, at, 9, -27, 11, -22, false, 5); door(at, me, 30, -27, 32, -22, false, 5);
        door(lo, at, -38, -61, -36, -56, false, 5); door(at, co, -24, -61, -22, -56, false, 5); door(co, at, 22, -61, 24, -56, false, 5); door(at, cm, 38, -61, 40, -56, false, 5);
        door(lo, at, -49, -40, -44, -38, true, 5); door(at, cf, -49, -32, -44, -30, true, 5); door(cm, at, 47, -38, 52, -36, true, 5); door(at, me, 47, -32, 52, -30, true, 5);
        door(lo, at, -72, -40, -67, -38, true, 5); door(at, hy, -72, -16, -67, -14, true, 5); door(cm, at, 69, -38, 74, -36, true, 5); door(at, en, 69, -16, 74, -14, true, 5);
        door(ca, at, -49, 70, -44, 72, true, 5); door(at, wa, -49, 80, -44, 82, true, 5); door(wa, at, -36, 99, -34, 104, false, 5); door(at, re, -24, 99, -22, 104, false, 5);
        door(li, at, 47, 66, 52, 68, true, 5); door(at, la, 47, 74, 52, 76, true, 5); door(re, at, 22, 95, 24, 100, false, 5); door(at, la, 36, 95, 38, 100, false, 5);
        door(en, at, 67, 50, 72, 52, true, 5); door(at, la, 67, 74, 72, 76, true, 5);
        door(ca, at, -32, 57, -30, 62, false, 5); door(at, at, -11, 57, -9, 62, false, 5); door(at, at, 9, 57, 11, 62, false, 5); door(at, li, 30, 57, 32, 62, false, 5);
        // ---- openings on the walkway level
        upper(cf, at, -32, -2, -30, 1, false); upper(at, me, 30, -2, 32, 1, false);
        upper(ca, at, -32, 35, -30, 38, false); upper(at, li, 30, 35, 32, 38, false);
        upper(li, en, 62, 43, 64, 47, false); upper(hy, ca, -79, 50, -75, 52, true);
    }
}
