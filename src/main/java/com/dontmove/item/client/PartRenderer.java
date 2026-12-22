package com.dontmove.item.client;

import com.dontmove.DontMove;
import com.dontmove.client.ClientState;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** Draws articulated items: every moving part is its own baked model turned or slid about its pivot. */
public final class PartRenderer extends BlockEntityWithoutLevelRenderer {
    /** Whose hands the item is in while it draws. Set around player and hand rendering, main render thread only. */
    static HandAnim.State holder = HandAnim.IDLE;
    static boolean local;
    private static final Map<String, ModelResourceLocation> MODELS = new HashMap<>();
    private static PartRenderer instance;

    private PartRenderer(Minecraft mc) { super(mc.getBlockEntityRenderDispatcher(), mc.getEntityModels()); }
    static PartRenderer get() { if (instance == null) instance = new PartRenderer(Minecraft.getInstance()); return instance; }

    static ModelResourceLocation model(String id, String part) {
        return MODELS.computeIfAbsent(id + "_" + part, k -> ModelResourceLocation.standalone(DontMove.id("item/part/" + k)));
    }

    @Override public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        PropDef d = PropItem.def(stack);
        if (d == null) return;
        boolean icon = ctx == ItemDisplayContext.GUI || ctx == ItemDisplayContext.FIXED;
        HandAnim.State s = icon ? HandAnim.IDLE : holder;
        float t = HandAnim.now(HandAnim.partial());
        for (var e : d.parts.entrySet()) { // glass bodies are drawn last so what is inside shows through
            ps.pushPose();
            float[] v = e.getValue();
            ps.translate(v[0] / 16, v[1] / 16, v[2] / 16);
            pose(d, e.getKey(), stack, s, t, ps, icon);
            ps.translate(-v[0] / 16, -v[1] / 16, -v[2] / 16);
            draw(model(d.id, e.getKey()), stack, ps, buf, light, overlay);
            ps.popPose();
        }
        draw(model(d.id, "body"), stack, ps, buf, light, overlay);
    }

    private static void draw(ModelResourceLocation id, ItemStack stack, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance(); BakedModel m = mc.getModelManager().getModel(id);
        mc.getItemRenderer().renderModelLists(m, stack, light, overlay, ps, buf.getBuffer(Sheets.translucentCullBlockSheet()));
    }

    /** How far the shotgun's fore-end is back, 0..1. The left hand rides along with it. */
    static float pump(HandAnim.State s, float t) {
        float a = t - s.fire;
        return a < 6 || a > 16 ? 0 : a < 9 ? HandAnim.smooth((a - 6) / 3) : a < 11 ? 1 : 1 - HandAnim.smooth((a - 11) / 5);
    }

    private static void pose(PropDef d, String part, ItemStack stack, HandAnim.State s, float t, PoseStack ps, boolean icon) {
        float f = t - s.fire, u = t - s.use, time = icon ? 0 : t, press = HandAnim.kick(t, s.use, 5);
        switch (part) {
            case "pump" -> ps.translate(0, 0, pump(s, t) * 3.2f / 16);
            case "bolt" -> ps.translate(0, 0, pump(s, t) * 2.2f / 16);
            case "slide" -> { // snaps back on the shot frame; its owner sees it stay open on an empty gun
                float b = f >= 0 && f < 1 ? 1 : f >= 1 && f < 4 ? 1 - (f - 1) / 3 : 0;
                if (local && !icon && ClientState.ammo == 0 && f > 1) b = .85f;
                ps.translate(0, 0, b * 2.6f / 16);
            }
            case "hammer" -> ps.mulPose(Axis.XP.rotationDegrees(f >= 0 && f < 1.2f || t - s.empty < 2 ? 0 : 38));
            case "trigger" -> { float k = Math.max(HandAnim.kick(t, s.fire, 5), HandAnim.kick(t, s.empty, 5)); ps.mulPose(Axis.XP.rotationDegrees(k * -22)); }
            case "lever" -> ps.mulPose(Axis.XP.rotationDegrees(-15 * s.spray(HandAnim.partial())));
            case "plunger" -> ps.translate(0, 0, -HandAnim.kick(t, s.use, 9) * 2.4f / 16);
            case "needle" -> ps.mulPose(Axis.ZP.rotationDegrees(Mth.sin(time * .11f) * 22 + Mth.sin(time * .53f) * 5 - press * 70));
            case "top" -> ps.mulPose(Axis.XP.rotationDegrees(press * 7));
            case "button" -> ps.translate(0, 0, -press * .6f / 16);
            case "handset" -> { float r = ringing(stack) ? 1 : 0, k = HandAnim.kick(t, s.use, 12); ps.translate(0, k * 2.5f / 16 + r * Math.abs(Mth.sin(time * 2.1f)) * .5f / 16, 0); ps.mulPose(Axis.ZP.rotationDegrees(r * Mth.sin(time * 2.7f) * 5 + k * 16)); }
            case "lid" -> ps.mulPose(Axis.ZP.rotationDegrees(-(PropItem.state(stack) == 0 ? HandAnim.kick(t, s.use, 7) * 62 : 62 * (1 - HandAnim.kick(t, s.use, 7)))));
            case "bulb" -> { float k = 1 - .42f * HandAnim.kick(t, s.use, 8); ps.scale(k, k, 1 + (1 - k) * .4f); }
            case "drum" -> ps.mulPose(Axis.ZP.rotationDegrees(60 * (PropItem.state(stack) - 1 + HandAnim.smooth(Math.min(1, Math.max(0, f) / 4)))));
            case "creature", "tentacles" -> {
                float scare = HandAnim.kick(t, s.use, 24);
                ps.translate(Mth.sin(time * .9f) * scare * .5f / 16, (Mth.sin(time * .07f) * .45f + scare * 1.1f) / 16, 0);
                ps.mulPose(Axis.YP.rotationDegrees(Mth.sin(time * .035f) * 40 + scare * Mth.sin(time * 1.9f) * 30));
                if (part.equals("tentacles")) { float k = 1 + Mth.sin(time * .16f) * .16f - scare * .35f; ps.mulPose(Axis.XP.rotationDegrees(Mth.sin(time * .09f) * 7)); ps.scale(1 + (1 - k) * .5f, k, 1 + (1 - k) * .5f); }
                else ps.scale(1 + scare * .12f, 1 - scare * .1f, 1 + scare * .12f);
            }
            default -> {}
        }
    }

    private static boolean ringing(ItemStack stack) { return ItemFx.ringing > HandAnim.clock(); }
}
