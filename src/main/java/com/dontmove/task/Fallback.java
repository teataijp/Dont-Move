package com.dontmove.task;

import com.dontmove.api.StationService.Anchor;
import com.dontmove.core.Room;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Places for workstations when the station does not author an anchor: spread around the middle of the room, facing inwards. */
final class Fallback {
    private static final Map<Room, List<String>> SPOTS = new HashMap<>();
    private Fallback() {}
    static {
        SPOTS.put(Room.LABORATORY, List.of("01/dispenser", "01/analyzer", "01/delivery", "01/terminal"));
        SPOTS.put(Room.REACTOR, List.of("02/valve1", "02/valve2", "02/valve3", "02/rack", "02/core"));
        SPOTS.put(Room.ENGINEERING, List.of("03/panel", "03/terminal", "12/gauge2", "13/bench", "13/blueprint"));
        SPOTS.put(Room.CAFETERIA, List.of("04/stove", "04/prep", "04/serve", "04/order"));
        SPOTS.put(Room.CARGO, List.of("05/manifest", "05/pad1", "05/pad2", "05/pad3", "05/parcels"));
        SPOTS.put(Room.MEDICAL, List.of("06/centrifuge", "06/microscope", "06/samples"));
        SPOTS.put(Room.HYDROPONICS, List.of("07/tray1", "07/tray2", "07/tray3", "07/cards", "07/harvest"));
        SPOTS.put(Room.COMMUNICATIONS, List.of("16/pad", "16/monitor", "08/dials", "08/receiver", "08/screen", "16/reader"));
        SPOTS.put(Room.WASTE, List.of("09/bin1", "09/bin2", "09/bin3", "09/lever", "09/intake"));
        SPOTS.put(Room.COMMAND, List.of("10/rings"));
        SPOTS.put(Room.LIFE_SUPPORT, List.of("11/charger1", "11/charger2", "11/rack", "11/socket1", "11/socket2", "11/socket3", "12/reader", "12/gauge1"));
        SPOTS.put(Room.LOUNGE, List.of("15/filter", "15/temperature", "15/feeder", "15/card"));
    }

    static Anchor anchor(String name, Room room) {
        for (var e : SPOTS.entrySet()) {
            int i = e.getValue().indexOf(name.replaceFirst("^task/", "")); if (i < 0) continue;
            double a = i * Math.PI * 2 / e.getValue().size(); Room r = e.getKey();
            return new Anchor(name, r, new Vec3(r.cx() + Math.sin(a) * 7, 64, r.cz() - Math.cos(a) * 7), (float) Math.toDegrees(a));
        }
        return new Anchor(name, room, new Vec3(room.cx(), 64, room.cz()), 0);
    }
}
