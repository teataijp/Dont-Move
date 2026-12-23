package com.dontmove.core;

import java.util.ArrayList;
import java.util.List;

/**
 * Floor plan of Asterion Nova, about the size of the first map: wedge rooms fanned around a round hall from the first map, straight
 * rooms along a bent passage from the second, bridges over open space from the third. One walkable level. Outlines are written by
 * tools/layout/mixplan.py. Doors through slanted walls are rectangles that reach into both rooms.
 */
public final class Nova {
    private Nova() {}
    public static final List<Plan.Zone> ZONES = new ArrayList<>();
    public static final List<Plan.Door> DOORS = new ArrayList<>();
    private static void zone(String name, Room room, int ceiling, double cx, double cz, double... o) { ZONES.add(new Plan.Zone(ZONES.size() + 1, name, room, ceiling, cx, cz, o)); }

    static {
        zone("Round Hall", Room.ATRIUM, 26, -14, -9, 6, -9, 5.9, -11, 5.6, -12.9, 5.1, -14.8, 4.5, -16.7, 3.6, -18.4, 2.6, -20.1, 1.5, -21.7, 0.1, -23.1, -1.3, -24.5, -2.9, -25.6, -4.6, -26.6, -6.3, -27.5, -8.2, -28.1, -10.1, -28.6, -12, -28.9, -14, -29, -16, -28.9, -17.9, -28.6, -19.8, -28.1, -21.7, -27.5, -23.4, -26.6, -25.1, -25.6, -26.7, -24.5, -28.1, -23.1, -29.5, -21.7, -30.6, -20.1, -31.6, -18.4, -32.5, -16.7, -33.1, -14.8, -33.6, -12.9, -33.9, -11, -34, -9, -33.9, -7, -33.6, -5.1, -33.1, -3.2, -32.5, -1.3, -31.6, 0.4, -30.6, 2.1, -29.5, 3.7, -28.1, 5.1, -26.7, 6.5, -25.1, 7.6, -23.4, 8.6, -21.7, 9.5, -19.8, 10.1, -17.9, 10.6, -16, 10.9, -14, 11, -12, 10.9, -10.1, 10.6, -8.2, 10.1, -6.3, 9.5, -4.6, 8.6, -2.9, 7.6, -1.3, 6.5, 0.1, 5.1, 1.5, 3.7, 2.6, 2.1, 3.6, 0.4, 4.5, -1.3, 5.1, -3.2, 5.6, -5.1, 5.9, -7);
        zone("Command", Room.COMMAND, 18, -11.6, -46.1, -17.8, -30.7, -15.2, -31, -13.8, -31, -11.8, -30.9, -10.5, -30.7, -8.5, -30.3, -7.2, -29.9, -5.6, -29.3, 4, -50, 4, -55.6, -0, -57, -4.5, -58.1, -7.5, -58.6, -12, -59, -16.6, -58.9, -19.7, -58.7, -24.2, -58, -27.7, -57.1, -19.5, -30.3);
        zone("Communications", Room.COMMUNICATIONS, 14, 22.6, -47.7, 12, -58, 28, -58, 34, -52, 34, -38, 12, -38);
        zone("Laboratory", Room.LABORATORY, 14, 53.6, 11.1, 42, 0, 66, 0, 66, 16, 59, 23, 42, 23);
        zone("Medical", Room.MEDICAL, 13, 20.5, -26.0, 32, -36, 32, -16, 9, -16, 9, -36);
        zone("Engineering", Room.ENGINEERING, 19, 53.6, -23.6, 42, -47, 56, -47, 66, -37, 66, -2, 42, -2);
        zone("Reactor", Room.REACTOR, 28, 36.0, 47.5, 29, 34, 43, 34, 50, 41, 50, 54, 43, 61, 29, 61, 22, 54, 22, 41);
        zone("Life Support", Room.LIFE_SUPPORT, 14, 18.5, 9.0, 28, -2, 28, 20, 9, 20, 9, -2);
        zone("Waste", Room.WASTE, 15, 2.5, 45.1, -9, 36, 13, 36, 13, 55, -2, 55, -9, 48);
        zone("Cargo", Room.CARGO, 17, -3.2, 24.4, -22, 34, 20, 34, 20, 22, 7, 22, 7, 13, -22, 13);
        zone("Cafeteria", Room.CAFETERIA, 13, -33.2, -35.4, -31.4, -22.4, -29.7, -24.4, -28.8, -25.3, -27.4, -26.4, -26.4, -27.1, -25.4, -27.8, -23.8, -28.7, -21.4, -29.7, -27.2, -48.9, -29.6, -48, -32.7, -46.6, -35.8, -44.9, -38.7, -43, -41.4, -40.8, -44, -38.4, -46.3, -35.9, -47.8, -33.9);
        zone("Hydroponics", Room.HYDROPONICS, 22, -51.5, -14.3, -35.5, -4.3, -35.8, -6, -36, -8.6, -36, -10.3, -35.6, -12.9, -35.3, -14.6, -34.5, -17.1, -33.8, -18.6, -32.6, -20.8, -57.2, -38, -58.8, -35.4, -59.8, -33.6, -60.7, -31.8, -62.4, -28.1, -63.1, -26.1, -64.3, -22.2, -64.8, -20.3, -65.5, -16.2, -65.9, -12.2, -66, -10.1, -65.9, -6.1, -65.8, -4, -65.2, 0, -64.8, 2, -64.3, 4, -63.5, 7, -35.1, -2.8);
        zone("Lounge", Room.LOUNGE, 13, -39.4, 13.5, -26.2, 9.3, -27.5, 8.4, -28.6, 7.4, -29.7, 6.4, -31.2, 4.7, -32.1, 3.5, -32.9, 2.2, -33.6, 0.9, -34.5, -0.9, -55.3, 6.3, -53.9, 9.5, -52.6, 12.2, -51.8, 13.5, -51, 14.8, -49.3, 17.2, -48.4, 18.4, -46.4, 20.7, -45.4, 21.8, -43.2, 23.9, -40.9, 25.8, -39.7, 26.7, -38.5, 27.6, -35.9, 29.2, -32.8, 30.8, -30, 24.5, -30, 12, -24.4, 12, -23.9, 10.7);
        zone("The Bend", Room.ATRIUM, 14, 35, -9, 8, -14, 40, -14, 40, 32, 30, 32, 30, -4, 8, -4);
        zone("Captain's Bridge", Room.ATRIUM, 12, 8.0, -50.5, 10, -54, 10, -47, 6, -47, 6, -54);
        zone("Signal Bridge", Room.ATRIUM, 12, 38.0, -42.5, 40, -46, 40, -39, 36, -39, 36, -46);
        zone("Ember Bridge", Room.ATRIUM, 12, 17.5, 45.5, 20, 42, 20, 49, 15, 49, 15, 42);
        zone("Freight Passage", Room.ATRIUM, 12, 25.0, 29.0, 28, 25, 28, 33, 22, 33, 22, 25);
        zone("Harbour Bridge", Room.ATRIUM, 12, -26.0, 20.5, -24, 17, -24, 24, -28, 24, -28, 17);
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.COMMAND, -14, -32, -8, -28, true, false, 6));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.CAFETERIA, -30, -29, -25, -20, true, false, 5));
        DOORS.add(new Plan.Door(Room.HYDROPONICS, Room.ATRIUM, -37, -12, -33, -6, false, false, 6));
        DOORS.add(new Plan.Door(Room.LOUNGE, Room.ATRIUM, -34, 2, -25, 7, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.ATRIUM, 4, -13, 8, -5, false, false, 11));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.CARGO, -17, 10, -11, 13, true, false, 5));
        DOORS.add(new Plan.Door(Room.HYDROPONICS, Room.LOUNGE, -48, -1, -43, 5, true, false, 5));
        DOORS.add(new Plan.Door(Room.CAFETERIA, Room.HYDROPONICS, -41, -30, -36, -22, true, false, 5));
        DOORS.add(new Plan.Door(Room.CAFETERIA, Room.COMMAND, -26, -41, -20, -36, false, false, 5));
        DOORS.add(new Plan.Door(Room.MEDICAL, Room.ATRIUM, 13, -16, 18, -14, true, false, 5));
        DOORS.add(new Plan.Door(Room.COMMUNICATIONS, Room.MEDICAL, 21, -38, 26, -36, true, false, 5));
        DOORS.add(new Plan.Door(Room.COMMUNICATIONS, Room.ATRIUM, 34, -45, 36, -40, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.ENGINEERING, 40, -45, 42, -40, false, false, 5));
        DOORS.add(new Plan.Door(Room.COMMAND, Room.ATRIUM, 4, -53, 6, -48, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.COMMUNICATIONS, 10, -53, 12, -48, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.ENGINEERING, 40, -12, 42, -6, false, false, 6));
        DOORS.add(new Plan.Door(Room.ENGINEERING, Room.LABORATORY, 46, -2, 51, 0, true, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.LABORATORY, 40, 12, 42, 17, false, false, 5));
        DOORS.add(new Plan.Door(Room.LIFE_SUPPORT, Room.ATRIUM, 28, 5, 30, 10, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.LIFE_SUPPORT, 13, -4, 18, -2, true, false, 5));
        DOORS.add(new Plan.Door(Room.LIFE_SUPPORT, Room.CARGO, 10, 20, 15, 22, true, false, 5));
        DOORS.add(new Plan.Door(Room.CARGO, Room.ATRIUM, 20, 26, 22, 31, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.ATRIUM, 28, 26, 30, 31, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.REACTOR, 32, 32, 38, 34, true, false, 6));
        DOORS.add(new Plan.Door(Room.WASTE, Room.ATRIUM, 13, 43, 15, 48, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.REACTOR, 20, 43, 22, 48, false, false, 5));
        DOORS.add(new Plan.Door(Room.CARGO, Room.WASTE, -5, 34, 0, 36, true, false, 5));
        DOORS.add(new Plan.Door(Room.LOUNGE, Room.ATRIUM, -30, 18, -28, 23, false, false, 5));
        DOORS.add(new Plan.Door(Room.ATRIUM, Room.CARGO, -24, 18, -22, 23, false, false, 5));
    }
}
