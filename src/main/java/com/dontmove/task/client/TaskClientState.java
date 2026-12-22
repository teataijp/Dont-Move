package com.dontmove.task.client;

import com.dontmove.client.ClientState;
import com.dontmove.core.Room;
import com.dontmove.task.TaskNet;
import com.dontmove.task.logic.Roll;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.*;

/** What the server has told this client about jobs. Main thread only. */
public final class TaskClientState {
    private TaskClientState() {}

    public static final Map<Integer, CompoundTag> CLUES = new HashMap<>();
    /** Displays that were just withdrawn, kept briefly so a finished job can play its last animation. */
    static final Map<Integer, CompoundTag> FADING = new HashMap<>();
    static final Map<Integer, Integer> FADE = new HashMap<>();
    static boolean pad, padReader;
    static int padResult, padFlash, noteTicks;
    static String note = "";
    static boolean noteGood;
    /** entity id -> style, ticks left */
    static final Map<Integer, int[]> WORK = new HashMap<>();

    public static void receive(CustomPacketPayload p) {
        if (p instanceof TaskNet.Views v) {
            List<ClientState.TaskView> l = new ArrayList<>(), more = new ArrayList<>();
            for (TaskNet.View w : v.list()) {
                int job = Math.max(1, Math.min(Roll.COUNT, w.job()));
                Room room = Room.values()[Math.floorMod(w.room(), Room.values().length)];
                (w.extra() ? more : l).add(new ClientState.TaskView(String.format("task/%02d", job), Roll.TITLES[job], room, w.done(), w.quarters() / 4f, w.x(), w.y(), w.z()));
            }
            ClientState.tasks = List.copyOf(l); ClientState.taskMarks = List.copyOf(more);
        } else if (p instanceof TaskNet.Clue c) {
            if (c.tag().isEmpty()) { CompoundTag old = CLUES.remove(c.entity()); if (old != null) { FADING.put(c.entity(), old); FADE.put(c.entity(), 40); } }
            else CLUES.put(c.entity(), c.tag());
        } else if (p instanceof TaskNet.PadState s) {
            pad = s.on(); padReader = s.reader();
            if (s.result() != 0) { padResult = s.result(); padFlash = 10; }
        } else if (p instanceof TaskNet.Note n) { note = n.key(); noteGood = n.good(); noteTicks = 45; }
        else if (p instanceof TaskNet.Work w) WORK.put(w.entity(), new int[]{w.style(), 12});
    }

    static void tick() {
        if (noteTicks > 0) noteTicks--;
        if (padFlash > 0) padFlash--;
        WORK.values().removeIf(w -> --w[1] <= 0);
        FADE.entrySet().removeIf(e -> { if (e.getValue() <= 1) { FADING.remove(e.getKey()); return true; } e.setValue(e.getValue() - 1); return false; });
    }

    static void reset() { CLUES.clear(); FADING.clear(); FADE.clear(); WORK.clear(); pad = padReader = false; padFlash = noteTicks = 0; }
}
