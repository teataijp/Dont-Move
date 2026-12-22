package com.dontmove.body;

import com.raiiiden.ragdollified.config.ConfigSpec;
import com.raiiiden.ragdollified.config.RagdollifiedConfig;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every server-side Ragdollified reference. Loaded only when the mod is present. Our clients create articulated bodies
 * themselves, so its own death, mob and stream features are switched off in memory while the station world is running;
 * the values reach clients with its normal settings sync and nothing is written to its config file.
 */
final class RagdollifiedServer {
    private static final Map<ConfigSpec.ConfigValue<?>, Object> BEFORE = new LinkedHashMap<>();
    private RagdollifiedServer() {}

    static void pin() {
        set(RagdollifiedConfig.ENABLE_PLAYER_RAGDOLLS, false);
        set(RagdollifiedConfig.ENABLE_MOB_RAGDOLLS, false);
        set(RagdollifiedConfig.ENABLE_GENERIC_MOB_RAGDOLLS, false);
        set(RagdollifiedConfig.EXPLOSIONS_PUSH_RAGDOLLS, false);
        set(RagdollifiedConfig.CREEPER_EXPLOSION_RAGDOLLS, false);
        set(RagdollifiedConfig.KNOCKBACK_PUSHES_LIVE_RAGDOLLS, false);
        set(RagdollifiedConfig.PISTONS_PUSH_RAGDOLLS, false);
        set(RagdollifiedConfig.HIT_IMPULSE_PUNCH, 0.0);
        set(RagdollifiedConfig.HIT_IMPULSE_VANILLA_PROJECTILE, 0.0);
        set(RagdollifiedConfig.PLAYER_COLLISION_DISTANCE, 0.0);
        set(RagdollifiedConfig.GRAVITY, 28.0);
        set(RagdollifiedConfig.PHYSICS_DISTANCE, 160.0);
        set(RagdollifiedConfig.INITIAL_VELOCITY_SCALE, 1.0);
    }

    static void restore() {
        BEFORE.forEach(ConfigSpec.ConfigValue::accept);
        BEFORE.clear();
    }

    private static void set(ConfigSpec.ConfigValue<?> value, Object v) {
        BEFORE.putIfAbsent(value, value.get());
        value.accept(v);
    }
}
