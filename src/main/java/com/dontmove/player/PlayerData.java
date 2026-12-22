package com.dontmove.player;

import net.minecraft.world.phys.Vec3;

/** Transient server state of one connected player. Never persisted; replaced on reconnect. */
final class PlayerData {
    final Stamina stamina = new Stamina();
    final Gait gait = new Gait();
    final RateLimit interacts = new RateLimit(5, 4), intents = new RateLimit(20, 1);
    /** Last MOVING/POINT/INSPECT request. Movement is assumed until the client says otherwise. */
    int intent = Payloads.Act.MOVING;
    /** Flags last broadcast to observers. */
    int shown;
    int roundId = -1, breathIn;
    Vec3 last;
    boolean touching;
    Payloads.Vitals sent;
    /** Hands were already up last tick. */
    boolean surrendered;
}
