package com.dontmove.audio.client;

import com.dontmove.client.ClientState;
import com.dontmove.api.Sfx;
import com.dontmove.client.ui.Ui;
import com.dontmove.core.Room;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Station address system: chime, synthetic voice from the nearest fixed ceiling speaker, and an on-screen caption. */
final class AddressSystem {
    private static final int CHIME = 34;
    private static Component text;
    private static int age, length;

    private AddressSystem() {}

    static void announce(int line, Vec3 ear) {
        String key = "dontmove.pa." + line;
        text = Component.translatable(key);
        age = 0; length = CHIME + 64 + text.getString().length() * 6 / 5;
        Vec3 at = speaker(ear);
        play("pa.chime", at, 0.7f, 0);
        play("pa.line_" + line, at, 0.9f, CHIME);
    }

    private static void play(String name, Vec3 at, float volume, int delay) {
        var s = new SimpleSoundInstance(Sfx.event(name).getLocation(), SoundSource.VOICE, volume, 1, RandomSource.create(), false, 0, SoundInstance.Attenuation.LINEAR, at.x, at.y, at.z, false);
        var m = Minecraft.getInstance().getSoundManager();
        if (delay == 0) m.play(s); else m.playDelayed(s, delay);
    }

    /** One speaker per department, four in the hall, a line of them in the corridors, one in the shuttle. */
    private static Vec3 speaker(Vec3 ear) {
        if (ear.z < -98) return new Vec3(0, 96, -125);
        Room r = Room.at(ear.x, ear.z);
        if (r != null && r != Room.ATRIUM) return new Vec3(r.cx(), 64 + Math.min(r.ceiling() - 1, 8), r.cz());
        if (com.dontmove.core.Layout.now() == com.dontmove.core.Layout.WHEEL) return new Vec3(ear.x < 0 ? -13.4 : 13.4, 71, ear.z < 0 ? -13.4 : 13.4);
        var q = com.dontmove.core.Layout.now().nearest(ear.x, ear.z);
        if (q != null && q.corridor()) return new Vec3(Math.max(q.x0 + 2, Math.min(q.x1 - 2, ear.x)), 71, Math.max(q.z0 + 2, Math.min(q.z1 - 2, ear.z)));
        if (com.dontmove.core.Layout.now() == com.dontmove.core.Layout.NOVA) return new Vec3(ear.x < -14 ? -24 : -4, 71, ear.z < -9 ? -18 : 0);
        if (com.dontmove.core.Layout.now() == com.dontmove.core.Layout.PRIME) return new Vec3(ear.x < 0 ? -20 : 20, 71, ear.z < 18 ? 6 : 30);
        return new Vec3(ear.x < 0 ? -12 : 12, 71, ear.z < 4 ? -8 : 16);
    }

    static void tick() { if (text != null && ++age > length) text = null; }
    static void reset() { text = null; }

    static void render(GuiGraphics g, DeltaTracker delta) {
        if (text == null || age < CHIME / 2 || Minecraft.getInstance().options.hideGui
                || ClientState.phase != com.dontmove.core.RoundPhase.ACTIVE && ClientState.phase != com.dontmove.core.RoundPhase.LOBBY) return; // the reveal and the winners have the screen to themselves
        List<FormattedCharSequence> lines = Ui.font().split(text, Math.max(120, Math.min(190, g.guiWidth() / 3)));
        String title = Component.translatable("dontmove.pa.title").getString();
        int w = Ui.font().width(title);
        for (var l : lines) w = Math.max(w, Ui.font().width(l));
        int x = 14, y = 13; // the corner, so it never covers what someone is working on
        Ui.panel(g, x - 7, y - 5, w + 14, 16 + lines.size() * 10 + 4);
        Ui.text(g, title, x, y, Ui.CYAN);
        for (int i = 0; i < lines.size(); i++) g.drawString(Ui.font(), lines.get(i), x, y + 13 + i * 10, Ui.INK, false);
    }
}
