package com.dontmove.dev;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/** Server-side remote control of one real client process. Call from the test thread, never from the server thread. */
public final class RealClient {
    private static final AtomicInteger IDS = new AtomicInteger();
    private final Map<Integer, CompletableFuture<DevNet.Ack>> open = new ConcurrentHashMap<>();
    public final ServerPlayer player;

    RealClient(ServerPlayer p) { player = p; }

    void ack(DevNet.Ack a) { var f = open.remove(a.id()); if (f != null) f.complete(a); }

    /** Runs one operation and waits for the answer. Operations are listed in ClientRunner. */
    public String op(String name, Object... args) {
        int id = IDS.incrementAndGet();
        StringBuilder sb = new StringBuilder();
        for (Object o : args) sb.append(sb.isEmpty() ? "" : "|").append(o);
        var f = new CompletableFuture<DevNet.Ack>();
        open.put(id, f);
        PacketDistributor.sendToPlayer(player, new DevNet.Op(id, name, sb.toString()));
        try {
            DevNet.Ack a = f.get(90, TimeUnit.SECONDS);
            if (!a.ok()) throw new AssertionError(player.getScoreboardName() + " " + name + " " + sb + ": " + a.text());
            return a.text();
        } catch (InterruptedException | java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
            open.remove(id);
            throw new AssertionError(player.getScoreboardName() + " did not answer " + name + " " + sb);
        }
    }

    /** Closes the client. No answer comes back, the connection goes away. */
    public void quit() { PacketDistributor.sendToPlayer(player, new DevNet.Op(0, "quit", "")); }

    /** One "key=value" entry of the client's state dump, or an empty string. */
    public String state(String key) {
        for (String l : op("state").split("\n")) if (l.startsWith(key + "=")) return l.substring(key.length() + 1);
        return "";
    }
}
