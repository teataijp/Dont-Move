package com.dontmove.dev.client;

import com.dontmove.DontMove;
import com.dontmove.client.ClientState;
import com.dontmove.client.InputContext;
import com.dontmove.client.Inputs;
import com.dontmove.dev.DevNet;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.opengl.GL11;

import java.io.File;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeMap;

/**
 * Executes the operations a tour step asks for (see Tour on the server): raw key and mouse events through the real GLFW
 * handlers, a free film camera, named screenshots, frame-time statistics and OpenGL error detection. Inert unless
 * -Ddontmove.dev=true. Operations: key, mouse, cursor, scroll, ctx, look, cam, track, view, hud, fov, settle, shot, burst, trace,
 * where, guide, perf, state, close, quit. Pictures are captured on the render thread and compressed on another one.
 */
@Mod(value = "dontmove_dev", dist = Dist.CLIENT)
public final class ClientRunner {
    private interface Job { /** Returns null while running, otherwise the answer. Called once per rendered frame. */ String poll() throws Exception; }
    private record Pending(DevNet.Op op, Job job) {}

    private final Minecraft mc = Minecraft.getInstance();
    private final List<Pending> jobs = new ArrayList<>();
    private final List<Long> frames = new ArrayList<>();
    private final TreeMap<String, Integer> glErrors = new TreeMap<>();
    private final java.util.concurrent.ExecutorService writer = java.util.concurrent.Executors.newSingleThreadExecutor(r -> { Thread t = new Thread(r, "dm-pictures"); t.setDaemon(true); return t; });
    /** When this client was moved to the deck, got control, and first had the floor around it (and the whole deck) drawn. */
    private long revealAt, activeAt, chunksAt, nearAt, deckAt;
    private com.dontmove.core.RoundPhase lastPhase;
    private boolean hello, perf;
    private long lastFrame, clientTicks, frameNo;
    private String label = "boot";
    private Marker film;
    private Vec3 camPos, camAt;
    private String trackName;
    private double trackDist, trackHeight, trackSide;

    public ClientRunner(IEventBus bus) {
        if (!Boolean.getBoolean("dontmove.dev")) return;
        DevNet.clientHandler = op -> mc.execute(() -> begin(op));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Pre e) -> placeCamera(e.getPartialTick().getGameTimeDeltaPartialTick(true)));
        NeoForge.EVENT_BUS.addListener((RenderFrameEvent.Post e) -> frame());
    }

    private void tick() {
        clientTicks++;
        if (Boolean.getBoolean("dontmove.solo") && mc.screen instanceof net.minecraft.client.gui.screens.BackupConfirmScreen b) {
            // Vanilla's one-time "Experimental Settings" question for worlds with a custom dimension.
            for (var w : List.copyOf(b.children())) if (w instanceof net.minecraft.client.gui.components.Button x && x.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents c && c.getKey().equals("selectWorld.backupJoinSkipButton")) {
                DontMove.LOG.info("[DMCLIENT] confirming the experimental settings question"); x.onPress(); return;
            }
        }
        if (mc.player == null || mc.getConnection() == null) { hello = false; camPos = null; trackName = null; film = null; return; }
        if (!hello && !(mc.screen instanceof ReceivingLevelScreen) && mc.getOverlay() == null) {
            hello = true;
            mc.setWindowActive(true);
            mc.options.pauseOnLostFocus = false;
            answer(0, true, "ready");
            if (Boolean.getBoolean("dontmove.solo")) solo();
        }
    }

    /** Integrated-server smoke test: one settled screenshot, then quit. */
    private void solo() {
        begin(new DevNet.Op(0, "settle", "12000"));
        int[] stage = {0};
        jobs.add(new Pending(new DevNet.Op(0, "solo", ""), () -> {
            if (jobs.size() > 1) return null;
            if (stage[0]++ < 20) return null;
            DontMove.LOG.info("[DMCLIENT] integrated server {} station={}\n{}", mc.hasSingleplayerServer(), ClientState.station, state());
            shoot("integrated"); writer.shutdown(); writer.awaitTermination(30, java.util.concurrent.TimeUnit.SECONDS); mc.stop(); return "ok";
        }));
    }

    private void begin(DevNet.Op op) {
        try { jobs.add(new Pending(op, start(op.name(), op.args().split("\\|", -1)))); }
        catch (Throwable t) { DontMove.LOG.error("[DMCLIENT] {} {}", op.name(), op.args(), t); answer(op.id(), false, t.toString()); }
    }

    private void frame() {
        frameNo++;
        long now = System.nanoTime();
        if (perf && lastFrame != 0) frames.add(now - lastFrame);
        lastFrame = now;
        watchDeck(now);
        int err;
        for (int i = 0; i < 8 && (err = GL11.glGetError()) != 0; i++) glErrors.merge(label + ":0x" + Integer.toHexString(err), 1, Integer::sum);
        for (Pending p : List.copyOf(jobs)) {
            try {
                String r = p.job.poll();
                if (r != null) { jobs.remove(p); if (p.op.id() != 0) answer(p.op.id(), true, r); }
            } catch (Throwable t) { jobs.remove(p); DontMove.LOG.error("[DMCLIENT] {}", p.op, t); answer(p.op.id(), false, t.toString()); }
        }
    }

    private void answer(int id, boolean ok, String text) {
        if (mc.getConnection() != null) PacketDistributor.sendToServer(new DevNet.Ack(id, ok, text.length() > 30000 ? text.substring(0, 30000) : text));
    }

    private Job waitTicks(int n, Runnable then) {
        long end = clientTicks + n;
        return () -> { if (clientTicks < end) return null; then.run(); return "ok"; };
    }
    private static Job done(String s) { return () -> s; }
    private static double d(String s) { return Double.parseDouble(s); }

    private Job start(String name, String[] a) throws Exception {
        long window = mc.getWindow().getWindow();
        switch (name) {
            case "key" -> { // key name | down, up or hold | ticks
                int code = InputConstants.getKey(a[0]).getValue();
                if (!a[1].equals("up")) mc.keyboardHandler.keyPress(window, code, 0, 1, 0);
                if (a[1].equals("up")) mc.keyboardHandler.keyPress(window, code, 0, 0, 0);
                if (a[1].equals("hold")) return waitTicks(Integer.parseInt(a[2]), () -> mc.keyboardHandler.keyPress(window, code, 0, 0, 0));
                return done("ok");
            }
            case "mouse" -> { // button | down, up or hold | ticks
                int b = Integer.parseInt(a[0]);
                if (mc.screen == null) mc.mouseHandler.grabMouse();
                Method m = mouse("onPress", long.class, int.class, int.class, int.class);
                if (!a[1].equals("up")) m.invoke(mc.mouseHandler, window, b, 1, 0);
                else m.invoke(mc.mouseHandler, window, b, 0, 0);
                if (a[1].equals("hold")) return waitTicks(Integer.parseInt(a[2]), () -> { try { m.invoke(mc.mouseHandler, window, b, 0, 0); } catch (ReflectiveOperationException e) { throw new RuntimeException(e); } });
                return done("ok");
            }
            case "cursor" -> { // window fractions
                mouse("onMove", long.class, double.class, double.class).invoke(mc.mouseHandler, window, d(a[0]) * mc.getWindow().getScreenWidth(), d(a[1]) * mc.getWindow().getScreenHeight());
                return done("ok");
            }
            case "scroll" -> { mouse("onScroll", long.class, double.class, double.class).invoke(mc.mouseHandler, window, 0.0, d(a[0])); return done("ok"); }
            case "ctx" -> { // action | ticks: drives the input contexts directly, for modules whose key is not bound yet
                var act = InputContext.Action.valueOf(a[0]);
                for (InputContext c : List.copyOf(Inputs.contexts())) if (c.active() && c.press(act)) {
                    int n = Integer.parseInt(a[1]);
                    return waitTicks(n, () -> c.release(act, n));
                }
                return done("unhandled");
            }
            case "look" -> { mc.player.setYRot((float) d(a[0])); mc.player.setXRot((float) d(a[1])); mc.player.yRotO = mc.player.getYRot(); mc.player.xRotO = mc.player.getXRot(); return done("ok"); }
            case "cam" -> { // off, or eye x|y|z and target x|y|z
                trackName = null;
                if (a[0].equals("off")) { camPos = null; if (mc.player != null) mc.setCameraEntity(mc.player); }
                else { camPos = new Vec3(d(a[0]), d(a[1]), d(a[2])); camAt = new Vec3(d(a[3]), d(a[4]), d(a[5])); }
                return done("ok");
            }
            case "track" -> { // entity id | distance | height | side angle in degrees: films a moving entity
                trackName = a[0]; trackDist = d(a[1]); trackHeight = d(a[2]); trackSide = d(a[3]); camPos = Vec3.ZERO;
                return done("ok");
            }
            case "view" -> { mc.options.setCameraType(a[0].equals("back") ? CameraType.THIRD_PERSON_BACK : a[0].equals("front") ? CameraType.THIRD_PERSON_FRONT : CameraType.FIRST_PERSON); return done("ok"); }
            case "hud" -> { mc.options.hideGui = a[0].equals("off"); return done("ok"); }
            case "fov" -> { mc.options.fov().set(Integer.parseInt(a[0])); return done("ok"); }
            case "settle" -> { // max milliseconds: waits until the visible world is meshed and stays so
                long limit = System.nanoTime() + Long.parseLong(a[0]) * 1_000_000L, first = frameNo;
                int[] calm = {0};
                return () -> {
                    boolean ready = !(mc.screen instanceof ReceivingLevelScreen) && chunksHere() && mc.levelRenderer.hasRenderedAllSections() && mc.levelRenderer.countRenderedSections() > 0;
                    calm[0] = ready ? calm[0] + 1 : 0;
                    if (calm[0] >= 6 && frameNo - first >= 10) return "ok sections=" + mc.levelRenderer.countRenderedSections();
                    return System.nanoTime() > limit ? "timeout" : null;
                };
            }
            case "shot" -> {
                label = a[0];
                mc.getToasts().clear();
                long at = frameNo + 2; // two complete frames after the request
                return () -> frameNo < at ? null : shoot(a[0]);
            }
            case "burst" -> { // name | comma-separated client ticks from now: one picture at each
                int[] at = Arrays.stream(a[1].split(",")).mapToInt(Integer::parseInt).toArray(), next = {0};
                long begin = clientTicks;
                label = a[0];
                mc.getToasts().clear();
                StringBuilder log = new StringBuilder();
                List<Runnable> save = new ArrayList<>(); // compressing in between would cost frames
                return () -> {
                    if (clientTicks - begin < at[next[0]]) return null;
                    shoot(a[0] + "-" + (char) ('a' + next[0]), save::add);
                    log.append(clientTicks - begin).append(' ');
                    while (next[0] < at.length && at[next[0]] <= clientTicks - begin) next[0]++; // a slow frame may swallow a slot
                    if (next[0] < at.length) return null;
                    save.forEach(writer::execute);
                    return "at ticks " + log;
                };
            }
            case "trace" -> { // entity id | ticks: how smoothly this client saw it move, and where it ended
                Entity e = mc.level.getEntity(Integer.parseInt(a[0]));
                if (e == null) throw new IllegalStateException("entity not visible here");
                long end = clientTicks + Integer.parseInt(a[1]);
                Vec3[] last = {e.position()}; double[] worst = {0, 0}; long[] tick = {clientTicks};
                return () -> {
                    if (clientTicks != tick[0]) {
                        double d = e.position().distanceTo(last[0]) / (clientTicks - tick[0]);
                        if (d > worst[0]) { worst[0] = d; worst[1] = clientTicks; }
                        last[0] = e.position(); tick[0] = clientTicks;
                    }
                    return clientTicks < end ? null : String.format(java.util.Locale.ROOT, "%.4f,%.4f,%.4f,%.3f", e.getX(), e.getY(), e.getZ(), worst[0]);
                };
            }
            case "where" -> { Entity e = mc.level.getEntity(Integer.parseInt(a[0])); return done(e == null ? "none" : e.getX() + "," + e.getY() + "," + e.getZ()); }
            case "guide" -> { mc.setScreen(new com.dontmove.client.ui.GuideScreen(null, a[0].equals("controls"))); return done("ok"); }
            case "perf" -> {
                if (a[0].equals("start")) { frames.clear(); perf = true; return done("ok"); }
                perf = false;
                return done(stats());
            }
            case "close" -> { mc.setScreen(null); return done("ok"); }
            case "state" -> { return done(state()); }
            case "quit" -> { writer.shutdown(); writer.awaitTermination(60, java.util.concurrent.TimeUnit.SECONDS); mc.stop(); return done("bye"); }
            default -> throw new IllegalArgumentException("unknown operation " + name);
        }
    }

    private static Method mouse(String n, Class<?>... p) throws NoSuchMethodException {
        Method m = MouseHandler.class.getDeclaredMethod(n, p); m.setAccessible(true); return m;
    }

    private String shoot(String name) { return shoot(name, writer::execute); }

    private String shoot(String name, java.util.function.Consumer<Runnable> save) {
        File dir = new File(mc.gameDirectory, "screenshots"); dir.mkdirs();
        NativeImage img = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        long sum = 0; int n = 0, first = img.getPixelRGBA(0, 0), distinct = 0;
        for (int x = 0; x < img.getWidth(); x += 16) for (int y = 0; y < img.getHeight(); y += 16) {
            int c = img.getPixelRGBA(x, y); sum += (c & 255) + (c >> 8 & 255) + (c >> 16 & 255); n++; if (c != first) distinct++;
        }
        String r = "brightness=" + sum / (3 * n) + " varied=" + 100 * distinct / n + "%";
        DontMove.LOG.info("[DMCLIENT] shot {} {}", name, r);
        save.accept(() -> { try (img) { img.writeToFile(new File(dir, name + ".png")); } catch (java.io.IOException e) { DontMove.LOG.error("[DMCLIENT] picture {}", name, e); } });
        return r;
    }

    /** Every chunk within four of the viewer has arrived. */
    private boolean chunksHere() {
        Vec3 p = camPos != null && film != null ? film.position() : mc.player.position();
        int cx = Mth.floor(p.x) >> 4, cz = Mth.floor(p.z) >> 4, view = mc.options.getEffectiveRenderDistance() - 1;
        int px = mc.player.chunkPosition().x, pz = mc.player.chunkPosition().z;
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 4; z++)
            if (Math.max(Math.abs(cx + x - px), Math.abs(cz + z - pz)) < view && !mc.level.getChunkSource().hasChunk(cx + x, cz + z)) return false;
        return true;
    }

    private void watchDeck(long now) {
        if (mc.level == null || mc.player == null) return;
        var phase = ClientState.phase;
        if (phase != lastPhase) {
            if (phase == com.dontmove.core.RoundPhase.REVEAL) { revealAt = now; activeAt = chunksAt = nearAt = deckAt = 0; }
            if (phase == com.dontmove.core.RoundPhase.ACTIVE && lastPhase == com.dontmove.core.RoundPhase.REVEAL) activeAt = now;
            lastPhase = phase;
        }
        if (revealAt == 0 || deckAt != 0 || mc.player.getZ() < -96) return;
        if (nearAt == 0 && drawn(28)) nearAt = now;
        if (chunksAt == 0 && received()) chunksAt = now;
        if (nearAt != 0 && chunksAt != 0 && mc.levelRenderer.hasRenderedAllSections()) { deckAt = now; DontMove.LOG.info("[DMCLIENT] deck {}", deck()); }
    }
    private boolean received() {
        for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++) if (!mc.level.getChunkSource().hasChunk(x, z)) return false;
        return true;
    }
    /** All floor sections of the deck whose centre lies within this radius have been meshed. */
    private boolean drawn(double radius) {
        for (int x = -4; x < 4; x++) for (int z = -4; z < 4; z++)
            if (Math.hypot(x * 16 + 8, z * 16 + 8) < radius && !mc.levelRenderer.isSectionCompiled(new net.minecraft.core.BlockPos(x * 16 + 8, 63, z * 16 + 8))) return false;
        return true;
    }
    private String deck() {
        java.util.function.LongFunction<String> ms = v -> v == 0 || revealAt == 0 ? "never" : String.valueOf((v - revealAt) / 1_000_000);
        return "controlMs=" + ms.apply(activeAt) + " chunksMs=" + ms.apply(chunksAt) + " nearFloorMs=" + ms.apply(nearAt) + " allVisibleMs=" + ms.apply(deckAt) + " renderDistance=" + mc.options.getEffectiveRenderDistance();
    }

    private String stats() {
        if (frames.isEmpty()) return "frames=0";
        long[] f = frames.stream().mapToLong(Long::longValue).sorted().toArray();
        double avg = Arrays.stream(f).average().orElse(0) / 1e6;
        return String.format(java.util.Locale.ROOT, "frames=%d avgMs=%.1f p50Ms=%.1f p95Ms=%.1f p99Ms=%.1f maxMs=%.1f", f.length, avg,
                f[f.length / 2] / 1e6, f[(int) (f.length * .95)] / 1e6, f[(int) (f.length * .99)] / 1e6, f[f.length - 1] / 1e6);
    }

    private String state() {
        StringBuilder s = new StringBuilder();
        s.append("phase=").append(ClientState.phase).append("\nrole=").append(ClientState.role).append("\nstation=").append(ClientState.station)
         .append("\nroundId=").append(ClientState.roundId).append("\nactiveTicks=").append(ClientState.activeTicks).append("\nremaining=").append(ClientState.remainingTicks)
         .append("\nalive=").append(ClientState.alive).append("\nghost=").append(ClientState.ghost).append("\nhost=").append(ClientState.host)
         .append("\nhealth=").append(ClientState.health).append('/').append(ClientState.maxHealth).append("\nstamina=").append(ClientState.stamina)
         .append("\nammo=").append(ClientState.ammo).append("\nform=").append(ClientState.form(mc.player.getUUID())).append("\nfellowAliens=").append(ClientState.fellowAliens.size())
         .append("\nbodies=").append(ClientState.bodies.size()).append("\nscreen=").append(mc.screen == null ? "none" : mc.screen.getClass().getName())
         .append("\nentities=").append(mc.level.getEntityCount()).append("\nfps=").append(mc.getFps()).append("\nsections=").append(mc.levelRenderer.countRenderedSections())
         .append("\nheapMb=").append((Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory()) >> 20).append("\nrenderer=").append(GL11.glGetString(GL11.GL_RENDERER))
         .append("\ndeck=").append(deck()).append("\nglErrors=").append(glErrors).append("\naudio=").append(com.dontmove.audio.client.AudioClient.status());
        for (var t : ClientState.tasks) s.append("\ntask=").append(t.id()).append(',').append(t.room()).append(',').append(t.done()).append(',').append(t.x()).append(',').append(t.y()).append(',').append(t.z());
        return s.toString();
    }

    private void placeCamera(float partial) {
        if (camPos == null || mc.level == null || mc.player == null) return;
        if (film == null || film.level() != mc.level) film = new Marker(EntityType.MARKER, mc.level);
        if (trackName != null) {
            Entity t = mc.level.getEntity(Integer.parseInt(trackName));
            if (t == null) return;
            Vec3 p = t.getPosition(partial);
            double yaw = Math.toRadians(t.getViewYRot(partial) + trackSide);
            camAt = p.add(0, t.getBbHeight() * .55, 0);
            camPos = p.add(-Math.sin(yaw) * trackDist, trackHeight, Math.cos(yaw) * trackDist);
            // Never film from inside a wall: come closer instead.
            var hit = mc.level.clip(new net.minecraft.world.level.ClipContext(camAt, camPos, net.minecraft.world.level.ClipContext.Block.VISUAL, net.minecraft.world.level.ClipContext.Fluid.NONE, mc.player));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) camPos = hit.getLocation().add(camAt.subtract(camPos).normalize().scale(.35));
        }
        Vec3 v = camAt.subtract(camPos);
        float yaw = (float) Math.toDegrees(Mth.atan2(-v.x, v.z)), pitch = (float) -Math.toDegrees(Mth.atan2(v.y, Math.hypot(v.x, v.z)));
        film.moveTo(camPos.x, camPos.y, camPos.z, yaw, pitch);
        film.xo = film.xOld = camPos.x; film.yo = film.yOld = camPos.y; film.zo = film.zOld = camPos.z; film.yRotO = yaw; film.xRotO = pitch;
        if (mc.getCameraEntity() != film) mc.setCameraEntity(film);
    }
}
