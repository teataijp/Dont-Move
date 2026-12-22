package com.dontmove.task.logic;

import com.dontmove.core.Room;

import java.util.*;

/** Which jobs a round gets. Pure: no Minecraft types. */
public final class Roll {
    public static final int COUNT = 16;
    public static final String[] TITLES = {"", "Chemical Synthesis", "Reactor Cooling", "Power Distribution", "Food Preparation", "Cargo Management",
            "Biological Analysis", "Greenhouse Maintenance", "Communications Repair", "Waste Processing", "Navigation Calibration", "Battery Charging",
            "Pressure Regulation", "Object Assembly", "Station Cleaning", "Aquarium Maintenance", "Directional Calibration"};
    /** Rooms each job occupies. Job 14 picks its own department. */
    private static final Room[][] ROOMS = {{}, {Room.LABORATORY}, {Room.REACTOR}, {Room.ENGINEERING}, {Room.CAFETERIA}, {Room.CARGO}, {Room.MEDICAL},
            {Room.HYDROPONICS}, {Room.COMMUNICATIONS}, {Room.WASTE}, {Room.COMMAND}, {Room.LIFE_SUPPORT}, {Room.LIFE_SUPPORT, Room.ENGINEERING},
            {Room.ENGINEERING}, {}, {Room.LOUNGE}, {Room.COMMUNICATIONS}};

    public record Result(List<Integer> jobs, Room cleaning) {}

    private Roll() {}

    public static Room room(int job) { return ROOMS[job].length == 0 ? Room.ATRIUM : ROOMS[job][0]; }
    public static boolean threePerson(int job) { return job == 2 || job == 12; }

    /** One uniform reserved three-person job, then the rest without replacement, preferring rooms nobody uses yet. */
    public static Result roll(long seed, int count) {
        Random r = new Random(seed ^ 0x5DEECE66DL * 31);
        count = Math.max(1, Math.min(COUNT, count));
        List<Integer> out = new ArrayList<>(), pool = new ArrayList<>();
        EnumSet<Room> used = EnumSet.noneOf(Room.class);
        int reserved = r.nextBoolean() ? 2 : 12;
        out.add(reserved);
        Collections.addAll(used, ROOMS[reserved]);
        for (int i = 1; i <= COUNT; i++) if (i != reserved) pool.add(i);
        while (out.size() < count) {
            List<Integer> fresh = new ArrayList<>();
            for (int j : pool) if (Collections.disjoint(Arrays.asList(ROOMS[j]), used)) fresh.add(j);
            List<Integer> from = fresh.isEmpty() ? pool : fresh;
            Integer pick = from.get(r.nextInt(from.size()));
            pool.remove(pick);
            out.add(pick);
            Collections.addAll(used, ROOMS[pick]);
        }
        List<Room> free = new ArrayList<>(EnumSet.complementOf(used));
        free.remove(Room.ATRIUM);
        if (free.isEmpty()) { free.addAll(List.of(Room.values())); free.remove(Room.ATRIUM); }
        Room cleaning = free.get(r.nextInt(free.size()));
        Collections.shuffle(out, r);
        return new Result(List.copyOf(out), cleaning);
    }
}
