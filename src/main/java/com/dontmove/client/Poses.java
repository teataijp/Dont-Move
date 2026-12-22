package com.dontmove.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.player.AbstractClientPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Third-person rigid limb poses, applied after vanilla setupAnim by the player module's single PlayerModel mixin. */
public final class Poses {
    public interface Layer {
        /** Lower runs first. Locomotion 0, hands 100, tasks 200, captured 300. */
        int order();
        void apply(AbstractClientPlayer player, HumanoidModel<?> model, float partialTick);
    }
    private static final List<Layer> LAYERS = new ArrayList<>();
    private Poses() {}
    public static void register(Layer l) { LAYERS.add(l); LAYERS.sort(Comparator.comparingInt(Layer::order)); }
    public static List<Layer> layers() { return LAYERS; }
}
