package com.dontmove.lobby.client;

import com.dontmove.lobby.*;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Draws whatever a machine describes: models, screens, light, labels and photographed players. */
final class MachineRenderer implements BlockEntityRenderer<MachineEntity> {
    private final PlayerModel<Player> wide, slim;
    private final Font font;

    MachineRenderer(BlockEntityRendererProvider.Context c) {
        wide = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER), false); slim = new PlayerModel<>(c.bakeLayer(ModelLayers.PLAYER_SLIM), true);
        font = c.getFont();
    }

    @Override public int getViewDistance() { return 80; }
    @Override public AABB getRenderBoundingBox(MachineEntity be) {
        AABB b = new AABB(be.getBlockPos());
        Machine m = be.machine();
        return m instanceof PracticeRange ? b.inflate(4, 5, 22) : m instanceof PhotoBooth || m instanceof Hoop ? b.inflate(9) : m instanceof BowlingLane ? b.inflate(6) : b.inflate(4);
    }

    @Override public void render(MachineEntity be, float pt, PoseStack pose, MultiBufferSource buf, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || be.getLevel() == null) return;
        boolean mine = be.machine().uses(mc.player);
        be.machine().draw(new Out(pose, buf, be), new View(mc.player.getUUID(), pt, mc.player.getViewYRot(pt), mine ? Controls.charge() : 0, MicLevel.now(), mc.gameRenderer.getMainCamera().getYRot()));
    }

    static void model(PoseStack pose, MultiBufferSource buf, String id, int light) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel m = mc.getModelManager().getModel(LobbyClient.model(id));
        mc.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buf.getBuffer(Sheets.cutoutBlockSheet()), null, m, 1, 1, 1, light, OverlayTexture.NO_OVERLAY);
    }

    private final class Out implements Sink {
        private final PoseStack pose; private final MultiBufferSource buf; private final MachineEntity be;
        Out(PoseStack p, MultiBufferSource b, MachineEntity e) { pose = p; buf = b; be = e; }

        @Override public void model(String id, Matrix4f m, boolean bright) {
            Vector3f c = m.transformPosition(.5f, .5f, .5f, new Vector3f());
            BlockPos at = be.getBlockPos().offset((int) Math.floor(c.x), (int) Math.floor(c.y), (int) Math.floor(c.z));
            pose.pushPose(); pose.mulPose(m);
            MachineRenderer.model(pose, buf, id, bright ? LightTexture.FULL_BRIGHT : LevelRenderer.getLightColor(be.getLevel(), at));
            pose.popPose();
        }
        @Override public void panel(Matrix4f m, Consumer<Panel> draw) {
            Matrix4f full = new Matrix4f(pose.last().pose()).mul(m);
            draw.accept(new Panel() {
                @Override public void rect(float x, float y, float w, float h, int c) {
                    if (w <= 0 || h <= 0) return;
                    VertexConsumer v = buf.getBuffer(Types.PANEL);
                    v.addVertex(full, x, y, 0).setColor(c); v.addVertex(full, x, y + h, 0).setColor(c); v.addVertex(full, x + w, y + h, 0).setColor(c); v.addVertex(full, x + w, y, 0).setColor(c);
                }
                @Override public void text(String s, float x, float y, float scale, int c) {
                    if (s.isEmpty() || !(scale > 0)) return;
                    font.drawInBatch(s, 0, 0, c, false, new Matrix4f(full).translate(x, y, 0).scale(scale, scale, 1), buf, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
                }
                @Override public float width(String s) { return font.width(s); }
            });
        }
        @Override public void glow(Matrix4f m, float[] q, int c) {
            Matrix4f full = new Matrix4f(pose.last().pose()).mul(m);
            VertexConsumer v = buf.getBuffer(Types.GLOW);
            for (int i = 0; i + 2 < q.length; i += 3) v.addVertex(full, q[i], q[i + 1], q[i + 2]).setColor(c);
        }
        @Override public void label(String s, float x, float y, float z, float scale, int c) {
            pose.pushPose();
            pose.translate(x, y, z); pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation()); pose.scale(scale, -scale, scale);
            font.drawInBatch(s, -font.width(s) / 2f, 0, c, false, pose.last().pose(), buf, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            pose.popPose();
        }
        @Override public void figure(Figure f, Matrix4f m) {
            PlayerSkin skin = skin(f.id());
            PlayerModel<Player> p = skin.model() == PlayerSkin.Model.SLIM ? slim : wide;
            p.young = false; p.crouching = f.crouch(); p.riding = false; p.attackTime = 0;
            p.head.setRotation((float) Math.toRadians(f.pitch()), (float) Math.toRadians(net.minecraft.util.Mth.wrapDegrees(f.headYaw() - f.bodyYaw())), 0);
            p.body.setRotation(f.crouch() ? .5f : 0, 0, 0); p.rightArm.setRotation(f.crouch() ? .4f : 0, 0, .08f); p.leftArm.setRotation(f.crouch() ? .4f : 0, 0, -.08f); p.rightLeg.setRotation(0, 0, .02f); p.leftLeg.setRotation(0, 0, -.02f);
            float drop = f.crouch() ? 3.2f : 0, back = f.crouch() ? 4 : 0;
            p.head.setPos(0, f.crouch() ? 4.2f : 0, 0); p.body.setPos(0, drop, 0); p.rightArm.setPos(-5, 2 + drop, 0); p.leftArm.setPos(5, 2 + drop, 0); p.rightLeg.setPos(-1.9f, 12 + (f.crouch() ? .2f : 0), back); p.leftLeg.setPos(1.9f, 12 + (f.crouch() ? .2f : 0), back);
            LobbyPoses.arms(p, Figure.arms(f.pose()));
            p.hat.copyFrom(p.head); p.jacket.copyFrom(p.body); p.rightSleeve.copyFrom(p.rightArm); p.leftSleeve.copyFrom(p.leftArm); p.rightPants.copyFrom(p.rightLeg); p.leftPants.copyFrom(p.leftLeg);
            p.setAllVisible(true);
            pose.pushPose(); pose.mulPose(m);
            if (f.lying()) { pose.translate(0, .15f, 0); pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(90)); }
            pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(180 - f.bodyYaw()));
            pose.scale(-.9375f, -.9375f, .9375f); pose.translate(0, -1.501f, 0);
            p.renderToBuffer(pose, buf.getBuffer(RenderType.entityCutoutNoCull(skin.texture())), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
    }

    /** Skins stay on the photo after their owner has left. */
    private static final Map<UUID, PlayerSkin> SKINS = new HashMap<>();
    private static PlayerSkin skin(UUID id) {
        var net = Minecraft.getInstance().getConnection();
        PlayerInfo i = net == null ? null : net.getPlayerInfo(id);
        if (i != null) { if (SKINS.size() > 200) SKINS.clear(); SKINS.put(id, i.getSkin()); return i.getSkin(); }
        return SKINS.getOrDefault(id, DefaultPlayerSkin.get(id));
    }

    /** Flat colour without depth writes, so a screen's layers stack in drawing order and never flicker. */
    private static final class Types extends RenderType {
        private Types() { super("", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 0, false, false, () -> {}, () -> {}); }
        static final RenderType PANEL = create("dontmove_panel", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false, CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setCullState(NO_CULL).setLayeringState(POLYGON_OFFSET_LAYERING).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
        static final RenderType GLOW = create("dontmove_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 4096, false, false, CompositeState.builder()
                .setShaderState(POSITION_COLOR_SHADER).setTransparencyState(LIGHTNING_TRANSPARENCY).setCullState(NO_CULL).setWriteMaskState(COLOR_WRITE).createCompositeState(false));
    }
}
