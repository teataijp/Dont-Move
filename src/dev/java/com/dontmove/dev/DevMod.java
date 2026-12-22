package com.dontmove.dev;

import com.dontmove.DontMove;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/** Isolated fixtures. Lives in its own jar and stays inert unless -Ddontmove.dev=true. */
@Mod("dontmove_dev")
public final class DevMod {
    public interface Test { void run(TestCtx t) throws Exception; }
    private static final Map<String, Test> TESTS = new LinkedHashMap<>();
    static final List<Bot> BOTS = new CopyOnWriteArrayList<>();

    /** Register a fixture. Names look like "round/victory-timeout"; the server script filters by prefix. */
    public static void add(String name, Test test) { TESTS.put(name, test); }

    public DevMod(IEventBus bus) {
        if (!Boolean.getBoolean("dontmove.dev")) return;
        Fixtures.registerAll();
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> start(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { for (Bot b : BOTS) b.tick(); TestCtx.onTick(); });
    }

    private static void start(MinecraftServer server) {
        String filter = System.getProperty("dontmove.test", "");
        if (filter.isEmpty() || filter.equals("none")) return;
        Thread t = new Thread(() -> {
            int pass = 0; List<String> failed = new ArrayList<>();
            for (var e : TESTS.entrySet()) {
                boolean match = filter.equals("all");
                for (String f : filter.split(",")) match |= e.getKey().startsWith(f);
                if (!match) continue;
                TestCtx ctx = new TestCtx(server, e.getKey());
                long t0 = System.nanoTime();
                try {
                    e.getValue().run(ctx);
                    pass++;
                    DontMove.LOG.info("[DMTEST] PASS {} ({} ms)", e.getKey(), (System.nanoTime() - t0) / 1_000_000);
                } catch (Throwable ex) {
                    failed.add(e.getKey());
                    DontMove.LOG.info("[DMTEST] FAIL {} : {}", e.getKey(), ex.toString());
                    DontMove.LOG.error("fixture failed", ex);
                }
                try { ctx.cleanup(); } catch (Throwable ex) { DontMove.LOG.error("[DMTEST] cleanup failed", ex); }
            }
            DontMove.LOG.info("[DMTEST] SUITE {} passed={} failed={} {}", failed.isEmpty() && pass > 0 ? "PASS" : "FAIL", pass, failed.size(), failed);
            server.halt(false);
        }, "dm-tests");
        t.setDaemon(true);
        t.start();
    }
}
