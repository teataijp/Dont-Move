package com.dontmove.task;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** What a click would do right now, judged from public state and the item in hand only. */
final class Prompts {
    private Prompts() {}

    private static Component t(String key, Object... args) { return Component.translatable("task.dontmove.do." + key, args); }
    private static Component mark(int i) { return Component.translatable("task.dontmove.mark." + i); }
    private static Component layer(int i) { return Component.translatable("task.dontmove.layer." + i); }

    static Component of(TaskFixture f, int part, ItemStack held, Player who) {
        CompoundTag s = f.state();
        if (s.getInt("done") != 0) return null;
        int v = TaskItems.variant(held);
        boolean mine = s.getInt("occ") == who.getId(), taken = s.getInt("occ") != 0 && !mine;
        switch (f.kind()) {
            case DISPENSER: {
                int total = 0; for (int q : s.getIntArray("v")) total += q;
                if (part < 4) return total < 20 ? t("dose", mark(part)) : null;
                if (part == 4) return TaskItems.is(held, TaskItems.FLASK) ? t("pour_out") : total > 0 ? t("flush") : null;
                return total > 0 ? t("bottle") : null;
            }
            case ANALYZER:
                if (s.getInt("in") == 0) return TaskItems.is(held, TaskItems.FLASK) ? t("analyze") : null;
                return s.getInt("res") != 0 ? t("take_flask") : null;
            case DELIVERY: return TaskItems.is(held, TaskItems.FLASK) ? t("deliver") : null;
            case VALVE: return taken ? null : t(part == 0 ? "valve_down" : part == 1 ? "valve_up" : mine ? "valve_held" : "valve_hold");
            case CARTRIDGE_RACK: return t("take_cartridge", mark(part));
            case CORE: { int[] a = s.getIntArray("f"); return a.length == 3 && a[part] == 0 && TaskItems.is(held, TaskItems.CARTRIDGE) ? t("insert_cartridge") : null; }
            case POWER_PANEL: {
                int[] at = s.getIntArray("at");
                if (at.length != 5) return null;
                boolean plug = TaskItems.is(held, TaskItems.PLUG);
                if (part >= 5) return plug ? t("plug_back") : at[part - 5] == -1 ? t("pull_cable", mark(part - 5)) : null;
                for (int a : at) if (a == part) return plug ? null : t("unplug");
                return plug ? t("plug_in") : null;
            }
            case POWER_TERMINAL: { for (int a : s.getIntArray("at")) if (a < 0) return null; return t("breaker"); }
            case STOVE: {
                if (part == 2) return TaskItems.is(held, TaskItems.FOOD) || TaskItems.is(held, TaskItems.MEAL) ? t("bin") : null;
                if (s.getInt("p" + part) < 0) return TaskItems.is(held, TaskItems.FOOD) && v % 3 == 0 ? t("cook") : null;
                return t("take_pan");
            }
            case PREP:
                if (part == 4 || part == 5) return t("take_raw", layer(part));
                if (part < 4) return t("add_layer", layer(part));
                if (part == 7) return t("bin");
                if (TaskItems.is(held, TaskItems.FOOD)) return v % 3 == 1 ? t("add_cooked") : null;
                { int[] a = s.getIntArray("s"); return a.length > 1 && a[a.length - 1] == 0 ? t("take_meal") : null; }
            case SERVE: return TaskItems.is(held, TaskItems.MEAL) ? t("serve") : null;
            case PARCELS:
                if (TaskItems.is(held, TaskItems.PARCEL)) return t("return_parcel");
                return (s.getInt("out") >> part & 1) == 0 ? t("take_parcel", s.getString("s" + part)) : null;
            case CARGO_PAD: return s.getInt("p") < 0 && TaskItems.is(held, TaskItems.PARCEL) ? t("place_parcel") : null;
            case CENTRIFUGE: {
                if (s.getInt("sep") != 0 || s.getInt("spin") != 0) return null;
                int[] a = s.getIntArray("s");
                if (a.length != 4) return null;
                if (part == 4) { for (int w : a) if (w == 0) return null; return t("spin"); }
                return a[part] != 0 ? TaskItems.is(held, TaskItems.SAMPLE) ? null : t("take_sample", a[part]) : TaskItems.is(held, TaskItems.SAMPLE) ? t("load_sample") : null;
            }
            case MICROSCOPE: return s.getInt("sep") == 0 ? null : t(part == 0 ? "slide_prev" : part == 1 ? "slide_next" : "slide_pick");
            case SAMPLES: {
                if (TaskItems.is(held, TaskItems.SAMPLE)) return t("return_sample");
                int[] w = s.getIntArray("w");
                return w.length == 6 && (s.getInt("out") >> part & 1) == 0 ? t("take_sample", w[part]) : null;
            }
            case TRAY: return part == 3 ? s.getInt("g") >= 18 ? t("harvest") : null : t("tray." + part);
            case HARVEST: return TaskItems.is(held, TaskItems.CROP) ? t("store_crop") : null;
            case DIALS:
                if (part < 6) return s.getInt("lock") != 0 ? null : t("dial." + part / 2 + (part % 2 == 0 ? ".down" : ".up"));
                return s.getInt("lock") == 0 ? null : t("key", part - 5);
            case BIN: return s.getInt("jam") == 0 && TaskItems.is(held, TaskItems.REFUSE) ? t("throw_away") : null;
            case LEVER: return s.getInt("jam") != 0 ? t("clear_jam") : s.getInt("full") != 0 && s.getInt("run") == 0 ? t("cycle") : null;
            case INTAKE: return s.getInt("k") >= 0 ? t("take_refuse") : null;
            case RINGS: return t(part % 2 == 0 ? "ring_left" : "ring_right", part / 2 + 1);
            case CHARGER: return s.getInt("m") < 0 ? TaskItems.is(held, TaskItems.CELL) ? t("dock_cell") : null : t(s.getInt("q") >= 20 ? "take_charged" : "take_cell");
            case CELL_RACK: return TaskItems.is(held, TaskItems.CELL) && v % 2 == 0 ? t("return_cell") : t("grab_cell", mark(part));
            case CELL_SOCKET: return s.getInt("on") == 0 && TaskItems.is(held, TaskItems.CELL) ? t("install_cell") : null;
            case PRESS_READER: return taken || mine ? null : t("read_panel");
            case PRESS_GAUGE: return taken ? null : t(part == 0 ? "press_down" : part == 1 ? "press_up" : mine ? "valve_held" : "valve_hold");
            case BENCH: {
                int n = s.getIntArray("s").length;
                if (part < 8) return TaskItems.is(held, TaskItems.PART) ? t("return_part") : t("take_part", Component.translatable("item.dontmove.task_part." + part));
                if (part == 8) return TaskItems.is(held, TaskItems.PART) && n < 4 ? t("fit_part") : null;
                return part == 9 ? n > 0 ? t("undo") : null : n == 4 ? t("fasten") : null;
            }
            case TOOL_STAND: return t(TaskItems.is(held, TaskItems.SCRUBBER) ? "return_tool" : "take_tool");
            case PATCH: return s.getInt("d") > 0 ? t(TaskItems.is(held, TaskItems.SCRUBBER) ? "scrub" : "needs_scrub") : null;
            case FILTER: {
                boolean cart = TaskItems.is(held, TaskItems.FILTER);
                if (part == 0) return s.getInt("st") == 0 ? t("filter_out") : s.getInt("st") == 1 && cart ? t("filter_in") : null;
                return part == 1 ? t("filter_new") : cart ? t("filter_bin") : null;
            }
            case TEMPERATURE: return t(part == 0 ? "cooler" : "warmer");
            case FEEDER: return part == 3 ? t("skim") : t("feed", Component.translatable("task.dontmove.feed." + part));
            case CAL_PAD: return s.getInt("occ") == 0 ? t("pad") : null;
            default: return null;
        }
    }
}
