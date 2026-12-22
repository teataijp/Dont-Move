package com.dontmove.task.client;

import com.dontmove.DontMove;
import com.dontmove.task.Kind;
import com.dontmove.task.TaskFixture;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.Map;
import java.util.WeakHashMap;

/** Draws every workstation through Painter with baked models, one glowing icon sheet and the vanilla font. */
public final class FixtureRenderer extends EntityRenderer<TaskFixture> {
    private static final ResourceLocation ICONS = DontMove.id("textures/entity/task/icons.png");
    private static final Map<String, ModelResourceLocation> IDS = new java.util.concurrent.ConcurrentHashMap<>();
    private final Map<TaskFixture, FixtureView> views = new WeakHashMap<>();
    private final GameDraw draw = new GameDraw();

    public FixtureRenderer(EntityRendererProvider.Context c) { super(c); }

    /** Every fixture part and every component variant is baked as a free-standing model. */
    static void models(ModelEvent.RegisterAdditional e) {
        var rm = Minecraft.getInstance().getResourceManager();
        for (String dir : new String[]{"models/task", "models/item"})
            for (ResourceLocation f : rm.listResources(dir, r -> r.getNamespace().equals(DontMove.MODID) && r.getPath().endsWith(".json")).keySet()) {
                String path = f.getPath().substring(7, f.getPath().length() - 5);
                if (path.startsWith("task/") || path.matches("item/task_\\w+_\\d+")) e.register(id(path));
            }
    }
    private static ModelResourceLocation id(String path) { return IDS.computeIfAbsent(path, p -> ModelResourceLocation.standalone(DontMove.id(p))); }

    @Override public ResourceLocation getTextureLocation(TaskFixture f) { return ICONS; }

    @Override public void render(TaskFixture f, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        FixtureView v = views.computeIfAbsent(f, x -> new FixtureView());
        v.entity = f; v.partial = partial;
        v.kind = f.kind(); v.index = f.index(); v.color = f.color(); v.s = f.state();
        v.clue = TaskClientState.CLUES.get(f.getId());
        if (v.clue == null && v.done()) v.clue = TaskClientState.FADING.get(f.getId());
        v.begin(f.level().getGameTime() % 72000 + partial);
        draw.buffers = buffers; draw.light = light; draw.color = v.color;
        draw.text = entityRenderDispatcher.distanceToSqr(f) < 26 * 26;
        PoseStack.Pose at = pose.last();
        draw.p.pushPose();
        draw.p.last().pose().set(at.pose());
        draw.p.last().normal().set(at.normal());
        draw.ry(-f.yaw()).size(1 / 16.0);
        try { Painter.paint(draw, v); } finally { while (!draw.p.clear()) draw.p.popPose(); draw.buffers = null; v.entity = null; } // the weak map only works if views do not point back
        super.render(f, yaw, partial, pose, buffers, light);
    }

    private static final class FixtureView extends View {
        TaskFixture entity; float partial;
        @Override public String tr(String key) { return I18n.get(key); }
        @Override public Vector3f hand(int id) {
            Entity e = entity.level().getEntity(id);
            if (e == null) return null;
            Minecraft mc = Minecraft.getInstance();
            Vec3 at;
            if (e == mc.player && mc.options.getCameraType().isFirstPerson()) {
                Vec3 look = e.getViewVector(partial), right = new Vec3(-look.z, 0, look.x).normalize();
                at = e.getEyePosition(partial).add(look.scale(0.55)).add(right.scale(0.28)).add(0, -0.28, 0);
            } else {
                double a = Math.toRadians(e instanceof net.minecraft.world.entity.LivingEntity l ? l.yBodyRot : e.getYRot());
                at = e.getPosition(partial).add(-Math.cos(a) * 0.36 - Math.sin(a) * 0.4, 0.95, -Math.sin(a) * 0.36 + Math.cos(a) * 0.4);
            }
            Vec3 q = Kind.toLocal(at.subtract(entity.position()), entity.yaw()).scale(16);
            return new Vector3f((float) q.x, (float) q.y, (float) q.z);
        }
    }

    private static final class GameDraw extends Draw {
        MultiBufferSource buffers; int light, color; boolean text;

        @Override protected void quad(float[] v, int argb, boolean glow) {
            // Fetched per call: another render type in between closes the shared buffer.
            VertexConsumer c = buffers.getBuffer(RenderType.text(ICONS));
            PoseStack.Pose at = p.last();
            for (int i = 0; i < 20; i += 5) c.addVertex(at, v[i], v[i + 1], v[i + 2]).setColor(argb).setUv(v[i + 3], v[i + 4]).setLight(glow ? LightTexture.FULL_BRIGHT : light);
        }
        private void baked(String path, boolean lift, RenderType type) {
            Minecraft mc = Minecraft.getInstance();
            BakedModel m = mc.getModelManager().getModel(id(path));
            p.pushPose();
            p.scale(16, 16, 16);
            p.translate(-0.5f, lift ? 1 : 0, -0.5f);
            mc.getBlockRenderer().getModelRenderer().renderModel(p.last(), buffers.getBuffer(type), null, m, (color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, light, OverlayTexture.NO_OVERLAY, ModelData.EMPTY, null);
            p.popPose();
        }
        @Override public void model(String n) { baked("task/" + n, !n.startsWith("m_"), Sheets.cutoutBlockSheet()); }
        @Override public void glass(String n) { baked("task/" + n, !n.startsWith("m_"), Sheets.translucentCullBlockSheet()); }
        @Override public void item(String id, int v) { baked("item/task_" + id + "_" + v, false, Sheets.cutoutBlockSheet()); }
        @Override protected int pixels(String s) { return Minecraft.getInstance().font.width(s); }
        @Override protected void line(String s, float size, int argb) {
            if (!text || argb >>> 24 < 8) return;
            Font f = Minecraft.getInstance().font;
            p.pushPose();
            float k = size / 7;
            p.scale(k, -k, k);
            f.drawInBatch(s, -f.width(s) / 2f + 0.5f, -3.5f, argb, false, new Matrix4f(p.last().pose()), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            p.popPose();
        }
    }
}
