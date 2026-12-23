package com.dontmove.station.deck;

import com.dontmove.core.Room;

/** Asterion Nova: Command and Communications, one file each. Everything a player can stand on is the main floor or low furniture. */
final class NovaBow {
    private NovaBow() {}
    static void build(Deck d) {
        NovaBowCommand.build(new View(d, Room.COMMAND, "command"));
        NovaBowComms.build(new View(d, Room.COMMUNICATIONS, "office"));
    }
}
