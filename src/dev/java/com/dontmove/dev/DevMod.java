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
    private static final java.util.Set<String> MANUAL = new java.util.HashSet<>();
    static final List<Bot> BOTS = new CopyOnWriteArrayList<>();

    /** Register a fixture. Names look like "round/victory-timeout"; the server script filters by prefix. */
    public static void add(String name, Test test) { TESTS.put(name, test); }

    /** Like add, but "all" does not include it: the filter must name it. */
    public static void addManual(String name, Test test) { TESTS.put(name, test); MANUAL.add(name); }

    /** Thrown by a fixture whose module is still an inert default. Reported as SKIP, never as a pass. */
    public static final class Skip extends RuntimeException { public Skip(String why) { super(why); } }

    public DevMod(IEventBus bus) {
        if (!Boolean.getBoolean("dontmove.dev")) return;
        bus.addListener(DevNet::register);
        Fixtures.registerAll();
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent e) -> start(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> { for (Bot b : BOTS) b.tick(); DevRound.tick(); TestCtx.onTick(); });
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.RegisterCommandsEvent e) -> DevCommands.register(e.getDispatcher()));
        NeoForge.EVENT_BUS.addListener(net.neoforged.bus.api.EventPriority.LOWEST, true, DevCommands::allow);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent e) -> DevNet.CLIENTS.remove(e.getEntity().getUUID()));
    }

    private static void start(MinecraftServer server) {
        String filter = System.getProperty("dontmove.test", "");
        if (filter.isEmpty() || filter.equals("none")) return;
        Thread t = new Thread(() -> {
            if (Integer.getInteger("dontmove.map", -1) >= 0) try { TestCtx c = new TestCtx(server, "map"); StationTests.use(c, com.dontmove.core.Layout.get(Integer.getInteger("dontmove.map"))); } catch (Throwable e) { DontMove.LOG.error("[DMTEST] map", e); }
            int pass = 0, skipped = 0; List<String> failed = new ArrayList<>();
            for (var e : TESTS.entrySet()) {
                boolean match = filter.equals("all") && !MANUAL.contains(e.getKey());
                for (String f : filter.split(",")) match |= e.getKey().startsWith(f);
                if (!match) continue;
                TestCtx ctx = new TestCtx(server, e.getKey());
                long t0 = System.nanoTime();
                try {
                    e.getValue().run(ctx);
                    pass++;
                    DontMove.LOG.info("[DMTEST] PASS {} ({} ms)", e.getKey(), (System.nanoTime() - t0) / 1_000_000);
                } catch (Skip ex) {
                    skipped++;
                    DontMove.LOG.info("[DMTEST] SKIP {} : {}", e.getKey(), ex.getMessage());
                } catch (Throwable ex) {
                    failed.add(e.getKey());
                    DontMove.LOG.info("[DMTEST] FAIL {} : {}", e.getKey(), ex.toString());
                    DontMove.LOG.error("fixture failed", ex);
                }
                try { ctx.cleanup(); } catch (Throwable ex) { DontMove.LOG.error("[DMTEST] cleanup failed", ex); }
            }
            DontMove.LOG.info("[DMTEST] SUITE {} passed={} skipped={} failed={} {}", !failed.isEmpty() || pass + skipped == 0 ? "FAIL" : pass > 0 ? "PASS" : "SKIP", pass, skipped, failed.size(), failed);
            server.halt(false);
        }, "dm-tests");
        t.setDaemon(true);
        t.start();
    }
}
