package com.dontmove.task;

import com.dontmove.DontMove;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything a job asks someone to carry. One item per family; the look and label come from the variant number. */
public final class TaskItems {
    static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DontMove.MODID);

    /** variant 0 mixed, 1 approved. data v = doses */
    public static final DeferredItem<Item> FLASK = item("flask", "vial", 3.6, 5.9, 3.8, 6.9);
    /** variant = mark 0..2 */
    public static final DeferredItem<Item> CARTRIDGE = item("cartridge", "data_cartridge", 3.4, 6.7, 3.6, 7.3);
    /** variant = cable 0..4. data n = serial of the live cable end */
    public static final DeferredItem<Item> PLUG = item("plug", "data_cartridge", 2.4, 6.2, 2.8, 5.2);
    /** variant = 3 * (beef 0, fish 1) + (raw 0, cooked 1, burnt 2) */
    public static final DeferredItem<Item> FOOD = item("food", "burger", 5, 1.1, 5, 2.1);
    /** data v = layers */
    public static final DeferredItem<Item> MEAL = item("meal", "burger", 6, 3.9, 6, 3.9);
    /** variant = 4 * stripe + hazard. data i = parcel, s = serial */
    public static final DeferredItem<Item> PARCEL = item("parcel", "parcel", 5.3, 4.2, 4.4, 4);
    /** variant = weight 0..5 */
    public static final DeferredItem<Item> SAMPLE = item("sample", "vial", 1.9, 5.5, 2, 6.1);
    /** variant = species 0..5 */
    public static final DeferredItem<Item> CROP = item("crop", "plant_tray", 4.4, 6.9, 3.9, 6.9);
    /** variant = kind 0..8. data i = position on the list */
    public static final DeferredItem<Item> REFUSE = item("refuse", "trash_bag", 6, 5.6, 4, 5.2);
    /** variant = 2 * mark + charged. data u = unique cell, q = charge 0..1000 */
    public static final DeferredItem<Item> CELL = item("cell", "coolant_cell", 3, 6, 2.8, 6.4);
    /** variant = part kind + 4 * model */
    public static final DeferredItem<Item> PART = item("part", "wrench", 5.6, 5.2, 5.6, 5.2);
    public static final DeferredItem<Item> SCRUBBER = item("scrubber", "mop", 4.3, 7.5, 2.5, 7.5);
    /** variant 0 clean, 1 clogged */
    public static final DeferredItem<Item> FILTER = item("filter", "filter_cartridge", 3.6, 6, 3.6, 6.6);

    private TaskItems() {}

    /** like is the prop it falls, rolls and sounds like; then half extents and centre height of its model in pixels. */
    private static DeferredItem<Item> item(String id, String like, double x, double y, double z, double centre) {
        return ITEMS.registerItem("task_" + id, p -> new TaskItem(p, PropDef.carried(like, x, y, z, centre)), new Item.Properties().stacksTo(1));
    }

    static final class TaskItem extends Item implements PropItem.Carried {
        private final PropDef body;
        TaskItem(Properties p, PropDef body) { super(p); this.body = body; }
        @Override public PropDef body() { return body; }
        @Override public Component getName(ItemStack s) {
            String serial = data(s).getString("s");
            return Component.translatable(getDescriptionId() + "." + variant(s), serial);
        }
    }

    public static boolean isTask(ItemStack s) { return s.getItem() instanceof TaskItem; }
    public static boolean is(ItemStack s, DeferredItem<Item> i) { return !s.isEmpty() && s.is(i.get()); }
    public static int variant(ItemStack s) { CustomModelData d = s.get(DataComponents.CUSTOM_MODEL_DATA); return d == null ? 0 : d.value(); }
    public static CompoundTag data(ItemStack s) { return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }

    public static ItemStack of(DeferredItem<Item> i, int variant) { return of(i, variant, null); }
    public static ItemStack of(DeferredItem<Item> i, int variant, CompoundTag data) {
        ItemStack s = new ItemStack(i.get());
        s.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(variant));
        if (data != null) s.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        return s;
    }

    /** Selected hand first, then the other pocket. False when both are full. */
    static boolean stow(ServerPlayer p, ItemStack s) {
        var inv = p.getInventory();
        int a = inv.selected == 1 ? 1 : 0;
        for (int slot : new int[]{a, 1 - a}) if (inv.getItem(slot).isEmpty()) { inv.setItem(slot, s); return true; }
        return false;
    }
}
