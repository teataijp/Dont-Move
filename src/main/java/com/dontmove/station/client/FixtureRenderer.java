package com.dontmove.station.client;

import com.dontmove.client.ClientState;
import com.dontmove.core.RoundPhase;
import com.dontmove.station.MachineClock;
import com.dontmove.station.StationBlockEntity;
import com.dontmove.station.StationBlocks;
import com.dontmove.station.deck.Deck;
import com.dontmove.station.deck.Hazard;
import com.dontmove.station.deck.Meshes;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws machinery, room lettering and clocks from the shared meshes. */
final class FixtureRenderer implements BlockEntityRenderer<StationBlockEntity> {
    @Override public void render(StationBlockEntity be, float partial, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        if (be.getLevel() == null) return; BlockState s = be.getBlockState(); ps.pushPose(); ps.translate(.5, .5, .5); MeshSink out = new MeshSink(ps.last(), buf, light);
        if (s.hasProperty(StationBlocks.KIND)) {
            // fractional time wraps after days, so float precision never degrades the motion
            double t = MachineClock.now(be.getLevel()) % 1_728_000 + partial; String kind = Meshes.kind(s.getValue(StationBlocks.KIND)); Direction f = s.getValue(BlockStateProperties.HORIZONTAL_FACING);
            Meshes.build(kind, f == Direction.NORTH ? 0 : f == Direction.EAST ? 1 : f == Direction.SOUTH ? 2 : 3, t, level(kind, t), out);
        } else if (s.hasProperty(StationBlocks.ROOM)) {
            int room = s.getValue(StationBlocks.ROOM), open = 0, done = 0;
            for (var list : java.util.List.of(ClientState.tasks, ClientState.taskMarks)) for (ClientState.TaskView v : list) if (v.room() != null && v.room().ordinal() == room) { if (v.done()) done++; else open++; }
            Meshes.sign(room, s.getValue(StationBlocks.ROT), open, done, s.getValue(StationBlocks.FIT), out);
        }
        else if (s.hasProperty(StationBlocks.ROT)) {
            int done = 0; for (ClientState.TaskView v : ClientState.tasks) if (v.done()) done++;
            Meshes.clock(ClientState.phase == RoundPhase.ACTIVE ? (ClientState.remainingTicks + 19) / 20 : 0, s.getValue(StationBlocks.ROT), done, ClientState.tasks.size(), s.getValue(StationBlocks.FIT), out);
        }
        ps.popPose();
    }
    private static double level(String kind, double t) {
        String n = Meshes.hazard(kind); Deck d = StationClient.deck(); if (n == null || d == null) return 0;
        for (Hazard h : d.hazards) if (h.name.equals(n)) return h.kind == Hazard.Kind.CRUSHER ? h.plate(t) : h.level(t);
        return 0;
    }
    @Override public int getViewDistance() { return 170; }
    @Override public boolean shouldRender(StationBlockEntity be, Vec3 cam) {
        double d = be.getBlockPos().getCenter().distanceToSqr(cam); BlockState s = be.getBlockState();
        return d < (s.hasProperty(StationBlocks.KIND) && (s.getValue(StationBlocks.KIND) == 0 || s.getValue(StationBlocks.KIND) >= 25) ? 170 * 170 : s.hasProperty(StationBlocks.KIND) ? 90 * 90 : 60 * 60);
    }
    @Override public boolean shouldRenderOffScreen(StationBlockEntity be) { return false; }
    @Override public AABB getRenderBoundingBox(StationBlockEntity be) {
        BlockState s = be.getBlockState(); AABB b = new AABB(be.getBlockPos()); if (!s.hasProperty(StationBlocks.KIND)) return b.inflate(3.5, 1.1, 3.5);
        double[] e = Meshes.bounds(Meshes.kind(s.getValue(StationBlocks.KIND))); return new AABB(b.minX - e[0], b.minY - e[1], b.minZ - e[0], b.maxX + e[0], b.maxY + e[2], b.maxZ + e[0]);
    }
}
