package com.dontmove.lobby;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

/** A short local high score table: best entry per name, highest first. */
final class Scores {
    record Entry(String name, int value, String note) {}
    static final int SIZE = 5;
    final List<Entry> top = new ArrayList<>();

    /** Records a result if it beats the player's own best. Returns true for a new overall record. */
    boolean best(String name, int value, String note) {
        for (Entry e : top) if (e.name.equals(name) && e.value >= value) return false;
        boolean record = value > 0 && (top.isEmpty() || value > top.get(0).value);
        put(name, value, note);
        return record;
    }
    void put(String name, int value, String note) {
        top.removeIf(e -> e.name.equals(name));
        top.add(new Entry(name, value, note));
        top.sort((a, b) -> Integer.compare(b.value, a.value));
        if (top.size() > SIZE) top.subList(SIZE, top.size()).clear();
    }
    int highest() { return top.isEmpty() ? 0 : top.get(0).value; }

    void write(FriendlyByteBuf b) { b.writeVarInt(top.size()); for (Entry e : top) { b.writeUtf(e.name, 32); b.writeVarInt(e.value); b.writeUtf(e.note, 48); } }
    void read(FriendlyByteBuf b) { top.clear(); int n = Math.min(SIZE, b.readVarInt()); for (int i = 0; i < n; i++) top.add(new Entry(b.readUtf(32), b.readVarInt(), b.readUtf(48))); }
    void save(CompoundTag t) {
        ListTag l = new ListTag();
        for (Entry e : top) { CompoundTag c = new CompoundTag(); c.putString("name", e.name); c.putInt("value", e.value); c.putString("note", e.note); l.add(c); }
        t.put("scores", l);
    }
    void load(CompoundTag t) { top.clear(); for (Tag x : t.getList("scores", Tag.TAG_COMPOUND)) if (x instanceof CompoundTag c && top.size() < SIZE) top.add(new Entry(c.getString("name"), c.getInt("value"), c.getString("note"))); }

    void draw(Panel g, float x, float y, float w, float line, float scale, boolean values) {
        for (int i = 0; i < SIZE; i++) {
            Entry e = i < top.size() ? top.get(i) : null;
            float yy = y + i * line;
            g.text((i + 1) + "", x, yy, scale, i == 0 ? Panel.BRASS : Panel.DIM);
            g.fit(e == null ? "-" : e.name, x + 9 * scale, yy, scale, w * .5f, e == null ? Panel.DIM : Panel.INK);
            if (e != null) g.right(values ? e.value + (e.note.isEmpty() ? "" : "  " + e.note) : e.note, x + w, yy, scale, i == 0 ? Panel.BRASS : Panel.CYAN);
        }
    }
}
