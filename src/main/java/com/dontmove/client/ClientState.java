package com.dontmove.client;

import com.dontmove.core.*;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * What this client is allowed to know. Each group of fields is written by one module's payload handlers and may be read by
 * all client code. Main thread only. Nothing secret about other players ever arrives here except fellowAliens.
 */
public final class ClientState {
    private ClientState() {}

    // round module
    public static boolean station;
    public static RoundPhase phase = RoundPhase.LOBBY;
    public static int roundId, activeTicks, remainingTicks, lockTicks;
    /** Own role, null outside a round. */
    public static Role role;
    public static boolean alive = true, ghost, trial, host;
    public static final Set<UUID> ghosts = new HashSet<>();
    /** Only ever filled on an alien's client. */
    public static final Set<UUID> fellowAliens = new HashSet<>();

    // player module
    public static float health = 20, maxHealth = 20, stamina = 1;
    public static int ammo = -1;

    // body module: player -> body serial
    public static final Map<UUID, Integer> bodies = new HashMap<>();

    // alien module: public body forms of everyone, and capture pairs (victim -> alien)
    public static final Map<UUID, Form> forms = new HashMap<>();
    public static final Map<UUID, UUID> captures = new HashMap<>();
    public static int listenTicks;

    // task module
    public record TaskView(String id, String title, Room room, boolean done, float progress, double x, double y, double z) {}
    public static List<TaskView> tasks = List.of();
    /** Further stations of listed jobs that stand in another room; same id, never counted as jobs of their own. */
    public static List<TaskView> taskMarks = List.of();

    public static Form form(UUID id) { return forms.getOrDefault(id, Form.HUMAN); }
    public static boolean living() { return phase == RoundPhase.ACTIVE && alive && !ghost; }

    public static void reset() {
        station = false; phase = RoundPhase.LOBBY; role = null; alive = true; ghost = false; trial = false; host = false;
        roundId = activeTicks = remainingTicks = lockTicks = listenTicks = 0; ammo = -1; health = maxHealth = 20; stamina = 1;
        ghosts.clear(); fellowAliens.clear(); bodies.clear(); forms.clear(); captures.clear(); tasks = taskMarks = List.of();
    }
}
