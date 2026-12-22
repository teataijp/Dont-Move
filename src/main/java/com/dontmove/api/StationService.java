package com.dontmove.api;

import com.dontmove.core.Room;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/** Implemented by the station module. Anchors are fixed data from the authored template. */
public interface StationService {
    /** pos is a floor-standing position (feet) unless documented otherwise; yaw is Minecraft yaw. */
    record Anchor(String name, Room room, Vec3 pos, float yaw) {}
    /** ceiling is the grate centre, exit the safe standing point below it. */
    record Vent(int index, Room room, BlockPos grate, Vec3 exit) {}

    /** True when this level is the Don't Move preset. Everything in the mod is gated by it. Works on both sides. */
    default boolean isStation(Level level) { return false; }
    /** Separated Central Atrium starts (at least 12). */
    default List<Anchor> spawnAnchors() { return List.of(); }
    /** Shuttle starts (at least 12). */
    default List<Anchor> lobbyAnchors() { return List.of(); }
    /** Hidden or visible places a weapon can appear. pos is where the item rests. */
    default List<Anchor> weaponAnchors() { return List.of(); }
    /** Where ordinary props rest. name is the area key used by the item module. */
    default List<Anchor> propAnchors() { return List.of(); }
    /** Named task fixture anchors, e.g. "task/power/panel". */
    default List<Anchor> taskAnchors() { return List.of(); }
    default List<Vent> vents() { return List.of(); }
    default AABB shuttleBounds() { return new AABB(-22, 84, -150, 22, 112, -100); }
    /** Puts up the given map. Only between rounds; {@link #rebuilding()} says when the blocks have caught up. */
    default void use(ServerLevel level, com.dontmove.core.Layout map) {}
    default boolean rebuilding() { return false; }
    /** Restores all changed blocks, machinery and hazards to the template. */
    default void reset(ServerLevel level) {}
}
