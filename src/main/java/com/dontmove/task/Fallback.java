package com.dontmove.task;

import com.dontmove.api.StationService.Anchor;
import com.dontmove.core.Room;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** Sane places for workstations when the station does not author an anchor, laid out on arcs that face the deck centre. */
final class Fallback {
    private record Spot(Room room, double radius, double degrees, boolean away) {}
    private static final Map<String, Spot> SPOTS = new HashMap<>();
    private Fallback() {}

    private static void put(int job, Room room, Object... v) {
        for (int i = 0; i < v.length; i += 3)
            SPOTS.put(String.format("task/%02d/%s", job, v[i]), new Spot(room, ((Number) v[i + 1]).doubleValue(), ((Number) v[i + 2]).doubleValue(), false));
    }
    static {
        put(1, Room.LABORATORY, "dispenser", 47, -5, "analyzer", 47, 0, "delivery", 47, 5, "terminal", 40, 0);
        put(2, Room.REACTOR, "valve1", 46, -6, "valve2", 48, 0, "valve3", 46, 6, "rack", 38, 6, "core", 41, 0);
        put(3, Room.ENGINEERING, "panel", 50, -8, "terminal", 45, -8);
        put(4, Room.CAFETERIA, "stove", 48, -5, "prep", 48, 0, "serve", 48, 5, "order", 41, 0);
        put(5, Room.CARGO, "manifest", 40, -5, "pad1", 45, -4, "pad2", 45, 0, "pad3", 45, 4, "parcels", 50, 0);
        put(6, Room.MEDICAL, "centrifuge", 46, -4, "microscope", 46, 4, "samples", 48, 0);
        put(7, Room.HYDROPONICS, "tray1", 47, -4, "tray2", 47, 0, "tray3", 47, 4, "cards", 41, 2, "harvest", 41, -4);
        put(8, Room.COMMUNICATIONS, "dials", 46, -9.5, "receiver", 46, -6, "screen", 49, -7.5);
        put(9, Room.WASTE, "bin1", 47, -4, "bin2", 47, 0, "bin3", 47, 4, "lever", 43, 7, "intake", 41, -4);
        put(10, Room.COMMAND, "rings", 45, 0);
        put(11, Room.LIFE_SUPPORT, "charger1", 48, -9, "charger2", 48, -6, "rack", 44, -8, "socket1", 48, 0, "socket2", 48, 3, "socket3", 48, 6);
        put(12, Room.LIFE_SUPPORT, "reader", 40, 0, "gauge1", 40, 7);
        put(12, Room.ENGINEERING, "gauge2", 40, 4);
        put(13, Room.ENGINEERING, "bench", 47, 6, "blueprint", 47, 10);
        put(15, Room.LOUNGE, "filter", 47, -5, "temperature", 47, 0, "feeder", 47, 5, "card", 41, 0);
        put(16, Room.COMMUNICATIONS, "pad", 36, 5, "monitor", 42, 5, "reader", 45, 5);
        SPOTS.put("task/16/monitor", new Spot(Room.COMMUNICATIONS, 42, 5, true));
    }

    static Anchor anchor(String name, Room room) {
        Spot s = SPOTS.get(name);
        if (s == null) s = new Spot(room, 45, 0, false);
        double x = s.room.x(s.radius, s.degrees), z = s.room.z(s.radius, s.degrees);
        return new Anchor(name, s.room, new Vec3(x, 64, z), (float) (s.room.bearing() + s.degrees + (s.away ? 180 : 0)));
    }
}
