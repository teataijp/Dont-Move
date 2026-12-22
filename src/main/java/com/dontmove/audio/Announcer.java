package com.dontmove.audio;

import com.dontmove.api.Net;
import com.dontmove.api.Services;
import com.dontmove.core.RoundPhase;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Corporate messages every 90 to 180 seconds. The clock runs on its own and never looks at the match, so a message says
 * nothing about aliens, deaths or progress. Lines are dealt from a shuffled deck: none repeats until all were heard.
 */
public final class Announcer {
    public static final int LINES = 28;
    private final Random random = new Random();
    private final List<Integer> deck = new ArrayList<>();
    private int wait = 90 * 20 + random.nextInt(90 * 20 + 1), last = -1;

    void tick(MinecraftServer server) {
        if (server.getPlayerCount() == 0 || --wait > 0) return;
        RoundPhase phase = Services.round.phase();
        if (phase != RoundPhase.ACTIVE && phase != RoundPhase.LOBBY) return;   // never talk over the reveal or the results
        wait = 90 * 20 + random.nextInt(90 * 20 + 1);
        int line = next();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (Services.station.isStation(p.level())) Net.to(p, new AudioPayloads.Announce(line));
    }

    public int next() {
        if (deck.isEmpty()) {
            for (int i = 0; i < LINES; i++) deck.add(i);
            Collections.shuffle(deck, random);
            if (deck.get(deck.size() - 1) == last) Collections.swap(deck, 0, deck.size() - 1);
        }
        return last = deck.remove(deck.size() - 1);
    }
}
