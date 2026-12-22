import com.dontmove.api.*; import com.dontmove.client.*; import com.dontmove.client.render.*; import com.dontmove.client.ui.*; import com.dontmove.core.*; import com.dontmove.station.*;
import com.mojang.blaze3d.pipeline.RenderTarget; import com.mojang.blaze3d.platform.Window; import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.*; import net.minecraft.client.gui.*; import net.minecraft.client.gui.screens.Screen; import net.minecraft.client.renderer.RenderType; import net.minecraft.locale.Language;
import net.minecraft.network.chat.*; import net.minecraft.util.FormattedCharSequence; import net.minecraft.world.level.block.Blocks; import net.minecraft.world.level.Level;
import org.joml.*; import org.lwjgl.opengl.*;
import net.minecraft.client.gui.Font; import com.dontmove.station.Canvas; import java.awt.Color; import java.awt.GradientPaint; import java.awt.Graphics2D; import java.awt.Rectangle; import java.awt.RenderingHints; import java.awt.geom.AffineTransform; import java.awt.image.BufferedImage; import java.io.File; import java.lang.Math; import java.lang.reflect.*; import java.nio.file.*; import java.util.*; import java.util.List;

/** Runs the real client render and UI classes without a game: Mesa for GL, Java2D for GuiGraphics. See run.sh. */
public class Preview {
    static sun.misc.Unsafe U;
    static Field field(Class<?> c, String n) throws Exception { for (; c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException e) {} throw new NoSuchFieldException(n); }
    static void put(Object o, String n, Object v) throws Exception { Field f = field(o.getClass(), n); long a = U.objectFieldOffset(f); if (f.getType() == int.class) U.putInt(o, a, (Integer) v); else if (f.getType() == float.class) U.putFloat(o, a, ((Number) v).floatValue()); else if (f.getType() == double.class) U.putDouble(o, a, (Double) v); else if (f.getType() == boolean.class) U.putBoolean(o, a, (Boolean) v); else U.putObject(o, a, v); }
    static void stat(Class<?> c, String n, Object v) throws Exception { Field f = field(c, n); Object b = U.staticFieldBase(f); long a = U.staticFieldOffset(f); if (f.getType() == boolean.class) U.putBoolean(b, a, (Boolean) v); else U.putObject(b, a, v); }
    static int glyph(int c) { return switch (c) { case 'i', '.', ',', '!', ':', ';', '\'', '|' -> 2; case 'l' -> 3; case 't', 'I', ' ', '[', ']' -> 4; case 'f', 'k', '(', ')', '"', '<', '>', '*' -> 5; case '…' -> 8; default -> 6; }; }

    static class FakeFont extends Font {
        final StringSplitter sp = new StringSplitter((c, s) -> glyph(c));
        FakeFont() { super(r -> null, false); }
        @Override public int width(String s) { return (int) Math.ceil(sp.stringWidth(s)); }
        @Override public int width(FormattedText s) { return (int) Math.ceil(sp.stringWidth(s)); }
        @Override public int width(FormattedCharSequence s) { return (int) Math.ceil(sp.stringWidth(s)); }
        @Override public String plainSubstrByWidth(String s, int w) { return sp.plainHeadByWidth(s, w, Style.EMPTY); }
        @Override public List<FormattedCharSequence> split(FormattedText t, int w) { return sp.splitLines(t, w, Style.EMPTY).stream().map(x -> FormattedCharSequence.forward(x.getString(), Style.EMPTY)).toList(); }
    }
    /** GuiGraphics onto a BufferedImage in physical pixels. */
    static class G extends GuiGraphics {
        final Graphics2D g; final double s; final int w, h; static final java.awt.Font F = new java.awt.Font("DejaVu Sans Mono", java.awt.Font.BOLD, 9);
        G(BufferedImage im, double s) { super(Minecraft.getInstance(), null); g = im.createGraphics(); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON); this.s = s; w = (int) Math.ceil(im.getWidth() / s); h = (int) Math.ceil(im.getHeight() / s); }
        void t() { Matrix4f m = pose().last().pose(); AffineTransform a = AffineTransform.getScaleInstance(s, s); a.concatenate(new AffineTransform(m.m00(), m.m01(), m.m10(), m.m11(), m.m30(), m.m31())); g.setTransform(a); }
        @Override public int guiWidth() { return w; } @Override public int guiHeight() { return h; } @Override public void flush() {}
        @Override public void fill(int a, int b, int c, int d, int col) { t(); g.setColor(new Color(col, true)); g.fill(new Rectangle(Math.min(a, c), Math.min(b, d), Math.abs(c - a), Math.abs(d - b))); }
        @Override public void fill(RenderType r, int a, int b, int c, int d, int z, int col) { fill(a, b, c, d, col); }
        @Override public void fillGradient(int a, int b, int c, int d, int p, int q) { t(); g.setPaint(new GradientPaint(0, b, new Color(p, true), 0, d, new Color(q, true))); g.fill(new Rectangle(a, b, c - a, d - b)); }
        @Override public int drawString(Font f, String str, int x, int y, int col, boolean shadow) { t(); if ((col >>> 24) < 4) col |= 0xFF000000; if (shadow) { g.setColor(new Color((col & 0xFCFCFC) >> 2 | col & 0xFF000000, true)); str(str, x + 1, y + 1); } g.setColor(new Color(col, true)); str(str, x, y); return x + f.width(str); }
        void str(String str, int x, int y) { AffineTransform k = g.getTransform(); for (char c : str.toCharArray()) { int w = glyph(c); g.setTransform(k); g.translate(x, y + 7); g.scale(Math.min(1.05, w / 5.6), 1); g.setFont(F); g.drawString(String.valueOf(c), 0, 0); x += w; } g.setTransform(k); }
        @Override public int drawString(Font f, FormattedCharSequence q, int x, int y, int col, boolean sh) { StringBuilder b = new StringBuilder(); q.accept((i, st, c) -> { b.appendCodePoint(c); return true; }); return drawString(f, b.toString(), x, y, col, sh); }
        @Override public void enableScissor(int a, int b, int c, int d) { g.setTransform(AffineTransform.getScaleInstance(s, s)); g.setClip(a, b, c - a, d - b); } @Override public void disableScissor() { g.setClip(null); }
    }

    static int W, H, tex, depth, fbo;
    static RenderTarget main;
    static void target(int w, int h) throws Exception {
        W = w; H = h; tex = GL11C.glGenTextures(); depth = GL11C.glGenTextures(); fbo = GL30C.glGenFramebuffers();
        GL11C.glBindTexture(3553, tex); GL11C.glTexImage2D(3553, 0, 0x8058, w, h, 0, 0x1908, 0x1401, 0L);
        for (int t : new int[]{tex, depth}) { GL11C.glBindTexture(3553, t); if (t == depth) GL11C.glTexImage2D(3553, 0, 0x1902, w, h, 0, 0x1902, 0x1406, 0L); for (int p : new int[]{0x2801, 0x2800}) GL11C.glTexParameteri(3553, p, 0x2600); GL11C.glTexParameteri(3553, 0x2802, 0x812F); GL11C.glTexParameteri(3553, 0x2803, 0x812F); }
        GL30C.glBindFramebuffer(0x8D40, fbo); GL30C.glFramebufferTexture2D(0x8D40, 0x8CE0, 3553, tex, 0); GL30C.glFramebufferTexture2D(0x8D40, 0x8D00, 3553, depth, 0);
        if (GL30C.glCheckFramebufferStatus(0x8D40) != 0x8CD5) throw new IllegalStateException("fbo");
        put(main, "width", w); put(main, "height", h); put(main, "viewWidth", w); put(main, "viewHeight", h); put(main, "frameBufferId", fbo); put(main, "colorTextureId", tex); put(main, "depthBufferId", depth);
    }
    static BufferedImage grab() { GL30C.glBindFramebuffer(0x8D40, fbo); int[] p = GL11C.read(W, H); BufferedImage im = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) { int c = p[x + (H - 1 - y) * W]; im.setRGB(x, y, 0xFF000000 | (c & 255) << 16 | c & 0xFF00 | c >> 16 & 255); } return im; }
    static void save(BufferedImage im, String n) throws Exception { BufferedImage o = new BufferedImage(im.getWidth(), im.getHeight(), BufferedImage.TYPE_INT_RGB); o.createGraphics().drawImage(im, 0, 0, null); javax.imageio.ImageIO.write(o, "png", new File(OUT, n + ".png")); System.out.println("wrote " + n); }
    static String OUT;

    static String state() { int was = GL11C.glGetInteger(0x8069); StringBuilder b = new StringBuilder(); for (int c : new int[]{0x0BE2, 0x0B71, 0x0B44, 0x0C11, 0x0B90, 0x884F}) b.append(GL11C.glIsEnabled(c)).append(' '); for (int n : new int[]{0x8CA6, 0x8CAA, 0x8B8D, 0x85B5, 0x8894, 0x84E0, 0x0B74, 0x80C9, 0x80C8, 0x80CB, 0x80CA, 0x0B45}) b.append(Integer.toHexString(GL11C.glGetInteger(n))).append(' '); int a = GL11C.glGetInteger(0x84E0); for (int i = 0; i < 12; i++) { GL13C.glActiveTexture(0x84C0 + i); b.append(GL11C.glGetInteger(0x8069)).append(','); } GL13C.glActiveTexture(a); int[] v = new int[4]; GL11C.glGetIntegerv(0x0BA2, v); b.append(Arrays.toString(v)); GL11C.glGetIntegerv(0x0C23, v); b.append(Arrays.toString(v)).append(GL11C.glGetBoolean(0x0B72)); GL11C.glBindTexture(3553, tex); b.append(GL11C.glGetTexParameteri(3553, 0x2801)).append(GL11C.glGetTexParameteri(3553, 0x2800)); GL11C.glBindTexture(3553, was); return b.toString(); }

    static Matrix4f proj, mv; static Vector3f cam;
    /** One frame: our sky, the synthetic room, the hand, then the post chain. */
    static void frame(float yaw, float pitch, int kind, boolean post, boolean hand, double time) throws Exception {
        float bob = .4f;
        proj = new Matrix4f().setPerspective((float) Math.toRadians(70), (float) W / H, .05f, 512).translate(.02f, -.03f, 0).rotateZ((float) Math.toRadians(bob)).rotateX((float) Math.toRadians(bob));
        mv = new Matrix4f().rotateX((float) Math.toRadians(pitch)).rotateY((float) Math.toRadians(yaw + 180));
        GL30C.glBindFramebuffer(0x8D40, fbo); GL11C.glViewport(0, 0, W, H); GL11C.glDepthMask(true); GL11C.glColorMask(true, true, true, true); GL11C.glClearColor(.02f, .02f, .03f, 1); GL11C.glClear(0x4100);
        String before = state();
        Method sky = Class.forName("com.dontmove.client.render.SkyRenderer").getDeclaredMethod("draw", net.minecraft.client.multiplayer.ClientLevel.class, double.class, Matrix4f.class, double.class, double.class, double.class, Matrix4f.class, int.class); sky.setAccessible(true);
        sky.invoke(null, null, time, mv, (double) cam.x, (double) cam.y, (double) cam.z, proj, 8);
        if (!before.equals(state())) throw new IllegalStateException("sky leaked GL state\n" + before + "\n" + state());
        Matrix4f vp = new Matrix4f(proj).mul(mv).translate(-cam.x, -cam.y, -cam.z);
        if (kind >= 0) try (Gl.State s = new Gl.State()) {
            if (room == null) room = new Gl.Program("full.vsh", "scene.fsh");
            GL11C.glEnable(0x0B71); GL11C.glDepthMask(true);
            room.use().set("uInv", new Matrix4f(proj).mul(mv).invert()).set("uVp", vp).set("uCam", cam.x, cam.y, cam.z).set("uKind", kind); Gl.fullscreen();
        }
        if (!post) return;
        Object ev = U.allocateInstance(net.neoforged.neoforge.client.event.RenderLevelStageEvent.class); put(ev, "projectionMatrix", proj); put(ev, "modelViewMatrix", mv); put(ev, "camera", eye());
        Method cap = PostFx.class.getDeclaredMethod("captureDepth", net.neoforged.neoforge.client.event.RenderLevelStageEvent.class); cap.setAccessible(true); cap.invoke(null, ev);
        GL11C.glDepthMask(true); GL11C.glClear(0x100);
        if (hand) try (Gl.State s = new Gl.State()) {
            if (cube == null) { Mesh m = new Mesh(); m.box(-.12f, -.12f, -.45f, .12f, .12f, .45f, Mesh.color(0xC98F6B, 0), 0); cube = new Gl.Vbo(m); lit = new Gl.Program("mesh.vsh", "mesh.fsh"); }
            GL11C.glEnable(0x0B71); GL11C.glDepthMask(true); GL11C.glEnable(0x0B44);
            Matrix4f h = new Matrix4f().setPerspective((float) Math.toRadians(70), (float) W / H, .05f, 512).translate(.62f, -.52f, -.95f).rotateY(.35f).rotateX(.25f);
            lit.use().set("uMvp", h).set("uRot", new Matrix3f().rotateY(2.6f)).set("uFill", .5f, .5f, .5f).set("uFade", 1f).set("uSunlit", 1f); cube.draw();
        }
        String b2 = state(); PostFx.afterWorld(); if (!b2.equals(state())) throw new IllegalStateException("post leaked GL state\n" + b2 + "\n" + state());
        if (PostFx.unavailable()) throw new IllegalStateException("post chain failed");
    }
    static Gl.Program room, lit; static Gl.Vbo cube;
    static Object eye() throws Exception { Object c = U.allocateInstance(net.minecraft.client.Camera.class); put(c, "position", new net.minecraft.world.phys.Vec3(cam.x, cam.y, cam.z)); return c; }
    static Object dyn(String m, Class<?>[] t, Object... a) throws Exception { Method x = Dynamics.class.getDeclaredMethod(m, t); x.setAccessible(true); return x.invoke(null, a); }
    static void shade(double x, double y, double z, float ax, float az, float w) throws Exception { dyn("add", new Class<?>[]{double.class, double.class, double.class, float.class, float.class, float.class, float.class}, x, y, z, ax, az, w, 1f); }

    static void mockDeck(Canvas c) { // stands in for the station module's rooms: hull, radial walls with arches, furniture, balcony
        var wall = Blocks.WHITE_CONCRETE.defaultBlockState(); var glass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState(); var lamp = Blocks.SEA_LANTERN.defaultBlockState();
        for (int x = -56; x <= 56; x++) for (int z = -56; z <= 56; z++) {
            double r = Math.hypot(x, z), deg = Math.toDegrees(Math.atan2(x, -z)), off = Math.abs(((deg + 375) % 30) - 15 - 0);
            c.fill(x, 64, z, x, 85, z, Blocks.AIR.defaultBlockState()); if (r > 56) { c.set(x, 63, z, Blocks.AIR.defaultBlockState()); c.set(x, 75, z, Blocks.AIR.defaultBlockState()); continue; }
            c.set(x, 63, z, wall); c.set(x, r < 31 ? 85 : 75, z, x % 5 == 0 && z % 5 == 0 ? lamp : wall);
            double border = Math.abs((((deg % 30) + 45) % 30) - 15) * Math.PI / 180 * r; // distance to a wedge border
            if (r > 55) c.fill(x, 64, z, x, 74, z, x % 4 < 2 ? wall : glass);
            else if (r > 30 && border < .8 && Math.abs(r - 43) > 3.5) c.fill(x, 64, z, x, 74, z, wall);
            else if (r > 30 && r < 31.2 && border > 5.5) c.fill(x, 64, z, x, 84, z, wall);
            else if (r > 46 && r < 50 && border > 5 && border < 9) c.fill(x, 64, z, x, 65, z, wall);
            else if (r < 6 && r > 3) c.set(x, 64, z, wall); else if (r <= 3) c.fill(x, 64, z, x, 68, z, wall);
            else if (Math.abs(r - 15) < 1.2 && Math.abs(deg % 45) < 8) c.fill(x, 64, z, x, 64, z, wall);
            if (r > 24 && r < 29) c.set(x, 71, z, wall);
        }
    }

    public static void main(String[] a) throws Exception {
        OUT = a[0]; Set<String> modes = new HashSet<>(List.of(a).subList(1, a.length)); boolean all = modes.isEmpty();
        Field uf = sun.misc.Unsafe.class.getDeclaredField("theUnsafe"); uf.setAccessible(true); U = (sun.misc.Unsafe) uf.get(null);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion(); net.minecraft.server.Bootstrap.bootStrap();
        Map<String, String> lang = new HashMap<>(); try (var in = Preview.class.getResourceAsStream("/assets/dontmove/lang/en_us.json")) { Language.loadFromJson(in, lang::put); } lang.put("gui.done", "Done");
        Language.inject(new Language() { public String getOrDefault(String k, String d) { return lang.getOrDefault(k, d); } public boolean has(String k) { return lang.containsKey(k); } public boolean isDefaultRightToLeft() { return false; } public FormattedCharSequence getVisualOrder(FormattedText t) { return FormattedCharSequence.forward(t.getString(), Style.EMPTY); } });
        stat(net.minecraft.client.resources.language.I18n.class, "language", Language.getInstance());
        Minecraft mc = (Minecraft) U.allocateInstance(Minecraft.class); stat(Minecraft.class, "instance", mc); put(mc, "font", new FakeFont()); main = (RenderTarget) U.allocateInstance(com.mojang.blaze3d.pipeline.TextureTarget.class); put(mc, "mainRenderTarget", main);
        put(mc, "level", U.allocateInstance(net.minecraft.client.multiplayer.ClientLevel.class));
        Services.station = new StationService() { public boolean isStation(Level l) { return true; } }; stat(Compat.class, "looked", true);
        Inputs.keyName = k -> switch (k) { case FORWARD -> "W"; case BACK -> "S"; case LEFT -> "A"; case RIGHT -> "D"; case SPRINT -> "Left Control"; case CROUCH -> "Left Shift"; case JUMP -> "Space"; case ATTACK -> "Left Button"; case USE -> "Right Button"; case THROW -> "G"; case RAGDOLL -> "Z"; case MORPH -> "V"; case VENT -> "E"; case MAP -> "Tab"; case HOST -> "Q"; case LISTEN -> "F"; case TAIL -> "R"; default -> k.name(); };
        StationTemplate.addPart(0, Preview::shuttle); StationTemplate.addPart(100, Preview::mockDeck);
        GL11C.context(3, 3); target(1280, 720); cam = new Vector3f(0, 65.62f, 12);
        VisualConfig cfg = VisualConfig.get();
        for (int i = 0; i < 9; i++) frame(180, 4, 0, true, true, 30); Thread.sleep(700);
        if (all || modes.contains("post")) for (VisualConfig.Preset p : VisualConfig.Preset.values()) { cfg.preset = p; PostFx.reload(); for (int i = 0; i < 9; i++) frame(180, 4, 0, true, true, 30); Thread.sleep(650); long t0 = System.nanoTime(); for (int i = 0; i < 8; i++) { frame(180, 4, 0, true, true, 30); GL11C.glFinish(); } System.out.println(p + " " + (System.nanoTime() - t0) / 8_000_000 + " ms per 720p frame on llvmpipe"); save(grab(), "java_post_" + p.name().toLowerCase()); }
        if (all || modes.contains("perf")) for (VisualConfig.Preset p : VisualConfig.Preset.values()) { cfg.preset = p; PostFx.reload(); for (int i = 0; i < 9; i++) frame(180, 4, 0, true, false, 30); Method cap = PostFx.class.getDeclaredMethod("captureDepth", net.neoforged.neoforge.client.event.RenderLevelStageEvent.class); cap.setAccessible(true); Object ev = U.allocateInstance(net.neoforged.neoforge.client.event.RenderLevelStageEvent.class); put(ev, "projectionMatrix", proj); put(ev, "modelViewMatrix", mv); put(ev, "camera", eye()); GL11C.glFinish(); long t0 = System.nanoTime(); for (int i = 0; i < 6; i++) { cap.invoke(null, ev); PostFx.afterWorld(); GL11C.glFinish(); } long t1 = System.nanoTime(); for (int i = 0; i < 6; i++) { frame(180, 4, -1, false, false, 30); GL11C.glFinish(); } System.out.println("PERF " + p + " post " + (t1 - t0) / 6_000_000 + " ms, sky " + (System.nanoTime() - t1) / 6_000_000 + " ms (software GL, 720p)"); }
        cfg.preset = VisualConfig.Preset.HIGH; PostFx.reload();
        if (all || modes.contains("sky")) { // what the shuttle lounge sees, with the far half of Asterion as impostor
            for (int i = 0; i < 8; i++) { frame(0, 6, -1, false, false, 40); Thread.sleep(150); }
            cam = new Vector3f(0, 95, -112); frame(0, 8, -1, true, false, 62); save(grab(), "java_shuttle_view"); frame(12, -6, -1, true, false, 118); save(grab(), "java_space_traffic");
            cam = new Vector3f(0, 65.62f, 12);
        }
        if (all || modes.contains("dynamics")) { // shadows under the figure, in the air and stretched; then a shot and an arc
            shade(4, 64, -2.95, .4f, 0, .4f); shade(1.6, 64, 7.6, .4f, 0, .4f); shade(-.2, 64, 7, .55f, -.55f, .4f); shade(-1.6, 65, 7.4, .4f, 0, .4f); shade(-2.6, 64, 8.6, .12f, 0, .12f); shade(-1, 65, -9.6, .4f, 0, .4f);
            frame(180, 22, 0, true, true, 30); frame(180, 22, 0, true, true, 30); save(grab(), "java_shadows");
            Dynamics.light(new net.minecraft.world.phys.Vec3(1.5, 65.6, 8), 0xFFC271, 11, 1.5f, 30); Dynamics.light(new net.minecraft.world.phys.Vec3(-7, 65, 3.6), 0x6FD8FF, 5, .9f, 30);
            frame(180, 22, 0, true, true, 30); frame(180, 22, 0, true, true, 30); save(grab(), "java_lights");
            for (int round = 0; round < 2; round++) for (int n : new int[]{0, 5, 24}) { // cost of the extra terms on top of the whole frame
                dyn("clear", new Class<?>[0]); for (int i = 0; i < n; i++) shade(i % 6 - 3, 64, 9 - i / 6 * 2, .4f, .2f, .4f); if (n == 24) for (int i = 0; i < 8; i++) Dynamics.light(new net.minecraft.world.phys.Vec3(i - 4, 65, 6), 0xFFC271, 9, .3f, 600);
                frame(180, 22, 0, true, true, 30); GL11C.glFinish(); long t0 = System.nanoTime(); for (int i = 0; i < 10; i++) { frame(180, 22, 0, true, true, 30); GL11C.glFinish(); }
                if (round == 1) System.out.println("DYNAMICS " + n + " shadows, " + (n == 24 ? 8 : 0) + " lights: " + (System.nanoTime() - t0) / 10_000_000 + " ms per 720p frame (software GL)");
            } dyn("clear", new Class<?>[0]);
        }
        if (all || modes.contains("dof")) { long end = System.nanoTime() + 2_500_000_000L; while (System.nanoTime() < end) { PostFx.focus(1.1f, .25f, .85f); frame(180, 4, 0, true, true, 30); } PostFx.focus(1.1f, .25f, .85f); frame(180, 4, 0, true, true, 30); save(grab(), "java_inspect"); }
        if (all || modes.contains("resize")) { target(333, 777); frame(180, 4, 0, true, true, 30); frame(180, 4, 0, true, true, 30); target(64, 32); frame(180, 4, 0, true, true, 30); System.out.println("resize ok"); }
        ClientState.phase = RoundPhase.ACTIVE; ClientState.remainingTicks = 7 * 1200 + 640;
        List<ClientState.TaskView> tv = new ArrayList<>(); String[] names = {"Restore the main power bus", "Calibrate the antenna", "Balance reactor coolant", "Sort and scan the samples", "Clear the waste conveyor", "Prime the water pumps", "Load the cargo crane", "Serve three meals", "Trim the irrigation grid", "Tune the aquarium", "Align the captain's chart", "Repair the turbine coupling", "Match the pathogen slide", "Vent the pressure lines", "Reset the arcade", "Sign off the manifest"};
        int[] rooms = {5, 2, 6, 3, 8, 7, 9, 10, 11, 12, 1, 5, 4, 7, 10, 9};
        for (int i = 0; i < 16; i++) { Room r = Room.values()[rooms[i]]; tv.add(new ClientState.TaskView("t" + i, names[i], r, i % 5 == 1, i % 3 == 0 ? .4f : 0, r.x(47, i * 7 % 20 - 10), 65, r.z(47, i * 7 % 20 - 10))); }
        int[][] sizes = {{1280, 720, 2, 4}, {1920, 1080, 3, 4}, {1920, 1080, 1, 4}, {1920, 1440, 6, 4}, {1280, 720, 3, 16}, {2560, 1080, 3, 6}, {1920, 1080, 2, 16}};
        for (int[] z : sizes) {
            String tag = z[0] + "x" + z[1] + "_s" + z[2] + "_n" + z[3];
            if (!all && !modes.contains("ui")) break;
            target(z[0], z[1]); for (int i = 0; i < 2; i++) frame(180, 4, 0, true, true, 30);
            BufferedImage back = grab(); ClientState.tasks = tv.subList(0, z[3]);
            BufferedImage ov = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); G g = new G(ov, z[2]);
            Object hud = field(Class.forName("com.dontmove.client.ui.MapHud"), "INSTANCE").get(null); net.minecraft.client.player.LocalPlayer lp = (net.minecraft.client.player.LocalPlayer) U.allocateInstance(net.minecraft.client.player.LocalPlayer.class);
            put(lp, "position", new net.minecraft.world.phys.Vec3(9, 64, 14)); put(lp, "xo", 9.0); put(lp, "yo", 64.0); put(lp, "zo", 14.0);
            Method d = hud.getClass().getDeclaredMethod("draw", GuiGraphics.class, int.class, int.class, double.class, float.class, net.minecraft.client.player.LocalPlayer.class, int.class); d.setAccessible(true);
            GL30C.glBindFramebuffer(0x8D40, fbo); GL11C.glViewport(0, 0, W, H);
            for (int k = 0; k < 60 && k < 60; k++) { ov = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); g = new G(ov, z[2]); String s0 = state(); d.invoke(hud, g, g.w, g.h, (double) z[2], 1f, lp, H); if (!s0.equals(state())) throw new IllegalStateException("map leaked GL state"); if (field(Class.forName("com.dontmove.client.ui.MapRenderer"), "mesh").get(null) != null) break; Thread.sleep(100); }
            BufferedImage im = grab(); im.createGraphics().drawImage(ov, 0, 0, null); save(im, "java_map_" + tag);
            if (z[0] == 1280 && z[3] == 4) for (int dir = -1; dir <= 1; dir += 2) { // looking around turns the model
                for (int k = 1; k <= 14; k++) { put(lp, "yRot", dir * Math.min(100f, k * 12f)); put(lp, "xRot", dir * -Math.min(30f, k * 4f)); GL30C.glBindFramebuffer(0x8D40, fbo); GL11C.glViewport(0, 0, W, H); ov = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); g = new G(ov, z[2]); d.invoke(hud, g, g.w, g.h, (double) z[2], 1f, lp, H); Thread.sleep(60); }
                target(z[0], z[1]); for (int i = 0; i < 2; i++) frame(180, 4, 0, true, true, 30); GL30C.glBindFramebuffer(0x8D40, fbo); GL11C.glViewport(0, 0, W, H);
                ov = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); g = new G(ov, z[2]); d.invoke(hud, g, g.w, g.h, (double) z[2], 1f, lp, H); im = grab(); im.createGraphics().drawImage(ov, 0, 0, null); save(im, "java_map_turned_" + (dir < 0 ? "left" : "right"));
            }
            for (String sc : new String[]{"guide_controls", "guide_play", "visuals"}) {
                if (z[3] == 16 && z[2] == 2) break;
                Screen s = sc.equals("visuals") ? new VisualScreen(null) : new GuideScreen(null, sc.endsWith("controls")); put(s, "minecraft", mc); put(s, "font", mc.font); s.width = (int) Math.ceil((double) W / z[2]); s.height = (int) Math.ceil((double) H / z[2]);
                Method init = s.getClass().getDeclaredMethod("init"); init.setAccessible(true); init.invoke(s);
                ov = new BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB); g = new G(ov, z[2]); s.render(g, 0, 0, 1); im = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); im.createGraphics().drawImage(back, 0, 0, null); im.createGraphics().drawImage(ov, 0, 0, null); save(im, "java_" + sc + "_" + tag);
            }
        }
        System.out.println("PREVIEW OK");
        System.exit(0);
    }
    static void shuttle(Canvas c) { var w = Blocks.WHITE_CONCRETE.defaultBlockState(); c.shell(-19, 89, -147, 19, 101, -103, w); }
}
