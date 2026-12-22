package com.dontmove.lobby;

import com.dontmove.DontMove;
import com.dontmove.api.Services;
import com.dontmove.api.VoiceService;
import com.dontmove.core.Room;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.joml.Matrix4f;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The shuttle's smaller fixtures. */
public final class Amenities {
    private Amenities() {}

    /** Turning light model of Asterion's deck, with the room names. */
    static final class Holo extends Machine {
        private static final List<float[]> SHAPE = new ArrayList<>();
        private static final List<Integer> TINT = new ArrayList<>();
        private static void quad(int rgb, int alpha, float... q) { SHAPE.add(q); TINT.add(alpha << 24 | rgb & 0xFFFFFF); }
        private static float[] arc(double r0, double r1, double y0, double y1, double a0, double a1, int n) {
            float[] q = new float[n * 12]; int k = 0;
            for (int i = 0; i < n; i++) for (int c = 0; c < 4; c++) {
                double a = a0 + (a1 - a0) * (i + (c == 1 || c == 2 ? 1 : 0)) / n, r = c < 2 ? r0 : r1, y = c < 2 ? y0 : y1;
                q[k++] = (float) (Math.sin(a) * r); q[k++] = (float) y; q[k++] = (float) (-Math.cos(a) * r);
            }
            return q;
        }
        static {
            double s = 1.9 / 55; int cyan = 0x5FE8F0;
            for (Room r : Room.values()) {
                if (r.wedge < 0) continue;
                double a = Math.toRadians(r.bearing()), h = Math.toRadians(14), top = .16 + r.ceiling * .022;
                quad(r.color, 105, arc(31 * s, 54 * s, 0, 0, a - h, a + h, 3));
                quad(r.color, 60, arc(54 * s, 54 * s, 0, top, a - h, a + h, 3));
                quad(r.color, 45, arc(31 * s, 31 * s, 0, top * .8, a - h, a - h * .4, 1)); quad(r.color, 45, arc(31 * s, 31 * s, 0, top * .8, a + h * .4, a + h, 1));
                quad(r.color, 170, arc(53 * s, 54.6 * s, top, top, a - h, a + h, 3));
                for (double e = -h; e <= h; e += 2 * h) quad(r.color, 40, arc(31 * s, 40 * s, 0, 0, a + e - .012, a + e + .012, 1));
            }
            quad(cyan, 70, arc(0, 20 * s, 0, 0, 0, Math.PI * 2, 24)); quad(cyan, 190, arc(20 * s, 20.8 * s, .01, .01, 0, Math.PI * 2, 36));
            quad(cyan, 120, arc(29.4 * s, 30.2 * s, .01, .01, 0, Math.PI * 2, 48));
            for (int i = 1; i < 5; i++) { double y = .46 * Math.sin(i * Math.PI / 10), r = 20 * s * Math.cos(i * Math.PI / 10); quad(cyan, 120, arc(r, r - .014, y, y + .01, 0, Math.PI * 2, 24)); }
            for (int i = 0; i < 12; i++) for (int j = 0; j < 5; j++) { double a = i * Math.PI / 6, p = j * Math.PI / 10, q = (j + 1) * Math.PI / 10; quad(cyan, 90, arcs(a, 20 * s * Math.cos(p), .46 * Math.sin(p), 20 * s * Math.cos(q), .46 * Math.sin(q))); }
            quad(0xFFE9B9, 130, arc(2.12, 2.17, .1, .1, 0, Math.PI * 2, 48)); quad(cyan, 60, arc(2.3, 2.32, .2, .2, 0, Math.PI * 2, 48));
        }
        private static float[] arcs(double a, double r0, double y0, double r1, double y1) {
            double w = .008; float[] q = new float[12]; int k = 0;
            for (int c = 0; c < 4; c++) { double r = c < 2 ? r0 : r1, y = c < 2 ? y0 : y1, d = c == 1 || c == 2 ? w : -w; q[k++] = (float) (Math.sin(a) * r + Math.cos(a) * d); q[k++] = (float) y; q[k++] = (float) (-Math.cos(a) * r + Math.sin(a) * d); }
            return q;
        }
        private int age;
        Holo(MachineEntity be) { super(be); }
        @Override public void clientTick() { age++; }
        @Override public void draw(Sink s, View v) {
            float t = age + v.pt(), turn = t * .004f, y = 3.0f + (float) Math.sin(t * .03) * .05f;
            Matrix4f m = new Matrix4f().translate(.5f, y, .5f).rotateX(.2f).rotateY(turn).scale(1.35f);
            for (int i = 0; i < SHAPE.size(); i++) s.glow(m, SHAPE.get(i), TINT.get(i));
            for (int i = 0; i < 8; i++) { float a = i * .785f, c = (float) Math.cos(a), n = (float) Math.sin(a); s.glow(new Matrix4f().translate(.5f, 0, .5f), new float[]{c * .5f - n * .01f, 1.02f, n * .5f + c * .01f, c * .5f + n * .01f, 1.02f, n * .5f - c * .01f, c * 2.1f + n * .02f, y - .1f, n * 2.1f - c * .02f, c * 2.1f - n * .02f, y - .1f, n * 2.1f + c * .02f}, 0x285FE8F0); }
            org.joml.Vector3f p = new org.joml.Vector3f();
            for (Room r : Room.values()) {
                double a = Math.toRadians(r.bearing()), d = r.wedge < 0 ? 0 : 1.62; m.transformPosition((float) (Math.sin(a) * d), r.wedge < 0 ? .72f : .62f, (float) (-Math.cos(a) * d), p);
                s.label(r.title.toUpperCase(java.util.Locale.ROOT), p.x, p.y, p.z, .0085f, 0xFF000000 | r.color);
            }
        }
    }

    /** Hands out one full practice gun per person and swaps empty ones. */
    static final class Rack extends Machine {
        Rack(MachineEntity be) { super(be); }
        @Override public Component prompt(Player p, ItemStack held, HitResult hit) {
            if (LobbyItem.kind(held) == LobbyItem.Kind.PRACTICE_GUN) return text(LobbyItem.charges(held) < LobbyItem.SHOTS ? "gun_swap" : "gun_return");
            return held.isEmpty() ? text("gun_take") : null;
        }
        @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) {
            if (!Lobby.gearAllowed(p)) return false;
            var inv = p.getInventory();
            boolean gun = LobbyItem.kind(held) == LobbyItem.Kind.PRACTICE_GUN;
            if (gun) {
                if (inv.selected > 1) return false;
                inv.setItem(inv.selected, LobbyItem.charges(held) < LobbyItem.SHOTS ? LobbyItem.stack(LobbyItem.Kind.PRACTICE_GUN) : ItemStack.EMPTY);
            } else {
                if (!held.isEmpty()) return false;
                for (int i = 0; i < 2; i++) if (LobbyItem.kind(inv.getItem(i)) == LobbyItem.Kind.PRACTICE_GUN) return false;
                if (!Lobby.give(p, LobbyItem.stack(LobbyItem.Kind.PRACTICE_GUN))) return false;
            }
            sound("lobby.gun_rack", .7f, 1);
            return true;
        }
        @Override public void draw(Sink s, View v) {
            for (int i = 0; i < 3; i++) s.model("practice_gun", local().translate(-.02f, .28f + i * .5f, -.32f).rotateY((float) Math.PI / 2).scale(.62f).translate(-.5f, -.5f, -.5f), false);
        }
    }

    static final class Vending extends Machine {
        private static final LobbyItem.Kind[] SNACK = {LobbyItem.Kind.FIZZ, LobbyItem.Kind.CRISPS, LobbyItem.Kind.MOCHI};
        private static final String[] NAME = {"NEBULA FIZZ", "COMET CRISPS", "MOON MOCHI"};
        private static final int[] ACCENT = {Panel.CYAN, Panel.BRASS, 0xFFFF9FC4};
        private int busy, age; private UUID buyer;
        Vending(MachineEntity be) { super(be); }
        @Override public Component prompt(Player p, ItemStack held, HitResult hit) { return busy > 0 ? null : text("vend", Component.translatable("item.dontmove.lobby_" + SNACK[variant].id())); }
        @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) {
            if (busy > 0 || !Lobby.gearAllowed(p)) return false;
            boolean room = p.getInventory().getItem(0).isEmpty() || p.getInventory().getItem(1).isEmpty();
            if (!room) { sound("lobby.deny", .5f, 1); return false; }
            busy = 24; buyer = p.getUUID(); sound("lobby.vend", .8f, 1); changed();
            return true;
        }
        @Override public void tick(ServerLevel l) {
            if (busy > 0 && --busy == 0) {
                if (l.getPlayerByUUID(buyer) instanceof ServerPlayer p && Lobby.canPlay(p) && Lobby.gearAllowed(p) && p.position().distanceTo(centre()) < 6 && Lobby.give(p, LobbyItem.stack(SNACK[variant]))) sound("lobby.pickup", .6f, 1);
                changed();
            }
        }
        @Override public void close() { super.close(); busy = 0; changed(); }
        @Override protected void write(FriendlyByteBuf b) { b.writeByte(busy); }
        @Override protected void read(FriendlyByteBuf b) { busy = b.readByte(); }
        @Override public void clientTick() { age++; if (busy > 0) busy--; }
        @Override public void draw(Sink s, View v) {
            float t = busy > 0 ? 24 - busy + v.pt() : 0;
            for (int row = 0; row < 3; row++) for (int c = 0; c < 3; c++) {
                boolean falling = busy > 0 && row == 1 && c == 1;
                float y = .78f + row * .36f - (falling ? Math.max(0, t - 8) * Math.max(0, t - 8) * .006f : 0), z = -.3f - (falling ? Math.min(t, 8) * .012f : 0);
                if (falling && y < .4f) continue;
                s.model("snack_" + SNACK[variant].id(), local().translate(.2f - c * .2f, y, z).scale(.42f).translate(-.5f, 0, -.5f), true);
            }
            s.panel(face(local(), 0, 1.955f, -.505f, .84f, 84), g -> { g.rect(0, 0, 84, 17, Panel.NIGHT); g.centered(NAME[variant], 42, 5, 1, busy > 0 && age / 4 % 2 == 0 ? Panel.INK : ACCENT[variant]); });
        }
    }

    /** The glass only marks the plane; the client draws nearby players again on the far side of it. */
    static final class Mirror extends Machine {
        Mirror(MachineEntity be) { super(be); }
        @Override public void draw(Sink s, View v) {}
    }

    /** Shows whether voice is connected and how loud the viewer's own microphone is. The level never leaves their client. */
    public static final class Mic extends Machine {
        private final Map<UUID, Integer> inside = new HashMap<>();
        private int age; private float level;
        Mic(MachineEntity be) { super(be); }
        @Override public void tick(ServerLevel l) {
            if (l.getGameTime() % 10 != 0) return;
            Map<UUID, Integer> now = new HashMap<>();
            for (Lobby.Body b : Lobby.bodies()) if (now.size() < 12 && Shuttle.MIC_BOOTH.contains(b.pos)) now.put(b.player.getUUID(), Services.voice.status(b.player.getUUID()).ordinal());
            if (!now.equals(inside)) { inside.clear(); inside.putAll(now); changed(); }
        }
        public Map<UUID, Integer> occupants() { return inside; }
        @Override protected void write(FriendlyByteBuf b) { b.writeByte(inside.size()); inside.forEach((k, v) -> { b.writeUUID(k); b.writeByte(v); }); }
        @Override protected void read(FriendlyByteBuf b) { inside.clear(); for (int n = b.readByte(); n > 0; n--) inside.put(b.readUUID(), (int) b.readByte()); }
        @Override public void clientTick() { age++; }
        @Override public void draw(Sink s, View v) {
            Integer st = v.self() == null ? null : inside.get(v.self());
            level = Math.max(v.mic(), level * .93f);
            s.panel(face(local(), 0, 1.95f, .325f, .96f, 80), g -> {
                g.frame(80, 78, "MIC CHECK", Panel.CYAN);
                if (st == null) { g.centered("STEP INSIDE", 40, 32, 1, Panel.INK); g.centered("TO TEST YOUR VOICE", 40, 44, .7f, Panel.DIM); return; }
                boolean ok = st == VoiceService.Status.CONNECTED.ordinal(), off = st == VoiceService.Status.DISCONNECTED.ordinal();
                g.centered(ok ? "VOICE CONNECTED" : off ? "VOICE OFFLINE" : "VOICE UNKNOWN", 40, 19, .8f, ok ? Panel.GREEN : off ? Panel.RED : Panel.BRASS);
                for (int i = 0; i < 12; i++) { float h = 5 + 14 * (float) Math.abs(Math.sin(i * 1.3 + age * .35)) * Math.min(1, level * 1.6f) + i % 3; boolean lit = level * 12 > i; g.rect(6 + i * 5.8f, 52 - h, 4.2f, h, lit ? i < 8 ? Panel.GREEN : i < 10 ? Panel.BRASS : Panel.RED : 0xFF22384E); }
                g.centered(level < .02f ? "SAY SOMETHING" : level > .85f ? "TOO LOUD" : level < .15f ? "A LITTLE QUIET" : "SOUNDS GOOD", 40, 60, .8f, level > .85f ? Panel.RED : level >= .15f ? Panel.GREEN : Panel.DIM);
            });
        }
    }

    /** Previous round. Filled by LobbyModule.showResults. */
    public static final class Board extends Machine {
        private String title = ""; private final List<String> lines = new ArrayList<>();
        Board(MachineEntity be) { super(be); }
        void show(String t, List<String> l) {
            title = cut(t); lines.clear();
            for (String s : l) if (lines.size() < 12) lines.add(cut(s));
            keep();
        }
        private static String cut(String s) { return s.length() > 60 ? s.substring(0, 60) : s; }
        public List<String> lines() { return lines; }
        @Override protected void save(CompoundTag t) { t.putString("title", title); ListTag l = new ListTag(); for (String s : lines) l.add(StringTag.valueOf(s)); t.put("lines", l); }
        @Override protected void load(CompoundTag t) { title = cut(t.getString("title")); lines.clear(); for (Tag x : t.getList("lines", Tag.TAG_STRING)) if (lines.size() < 12) lines.add(cut(x.getAsString())); }
        @Override protected void write(FriendlyByteBuf b) { b.writeUtf(title, 60); b.writeByte(lines.size()); for (String s : lines) b.writeUtf(s, 60); }
        @Override protected void read(FriendlyByteBuf b) { title = b.readUtf(60); lines.clear(); for (int n = b.readByte(); n > 0; n--) lines.add(b.readUtf(60)); }
        @Override public void draw(Sink s, View v) {
            s.panel(face(local(), -.5f, 1.9f, .21f, 3.8f, 190), g -> {
                g.frame(190, 140, "LAST ROUND", Panel.BRASS);
                if (title.isEmpty()) { g.centered("NO ROUNDS YET", 95, 58, 1.6f, Panel.INK); g.centered("RESULTS APPEAR HERE", 95, 78, 1, Panel.DIM); return; }
                g.text(title, 6, 20, Math.min(1.7f, 178 / Math.max(1, g.width(title))), Panel.CYAN);
                for (int i = 0; i < lines.size(); i++) {
                    String l = lines.get(i); int tab = l.indexOf('\t'); float y = 40 + i * 8;
                    if (i % 2 == 0) g.rect(4, y - 1, 182, 8, 0xFF101E2E);
                    if (tab < 0) g.fit(l, 6, y, .8f, 176, Panel.INK); else { g.fit(l.substring(0, tab), 6, y, .8f, 90, Panel.INK); String r = l.substring(tab + 1); g.right(r, 184, y, Math.min(.8f, 84 / Math.max(1, g.width(r))), Panel.BRASS); }
                }
            });
        }
    }

    /** Lifetime statistics live in the round module; this is only the physical way in. */
    static final class Terminal extends Machine {
        private static Method open; private static boolean looked;
        private int age;
        Terminal(MachineEntity be) { super(be); }
        @Override public Component prompt(Player p, ItemStack held, HitResult hit) { return text("leaderboard"); }
        @Override public boolean interact(ServerPlayer p, ItemStack held, HitResult hit) {
            sound("lobby.terminal", .5f, 1);
            if (!looked) {
                looked = true;
                try { open = Class.forName("com.dontmove.round.RoundModule").getMethod("openLeaderboard", ServerPlayer.class); }
                catch (ReflectiveOperationException e) { DontMove.LOG.info("Leaderboard screen is not available in this build"); }
            }
            if (open != null) try { open.invoke(null, p); } catch (ReflectiveOperationException e) { DontMove.LOG.error("Leaderboard failed to open", e); open = null; }
            return true;
        }
        @Override public void clientTick() { age++; }
        @Override public void draw(Sink s, View v) {
            s.panel(face(local().translate(0, 1.0f, -.219f).rotateX(.3927f), 0, .468f, -.112f, .56f, 70), g -> {
                g.frame(70, 56, "RECORDS", Panel.CYAN);
                for (int i = 0; i < 5; i++) { float w = 20 + (i * 17 + 7) % 32; g.rect(6, 19 + i * 7, w, 4, i == age / 12 % 5 ? Panel.BRASS : 0xFF2C4760); g.rect(62 - (i * 5) % 12, 19 + i * 7, 4 + i * 5 % 12 - 2, 4, 0xFF2C4760); }
            });
        }
    }
}
