package com.dontmove.alien;

import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import javax.annotation.Nullable;

import java.util.UUID;
import java.util.function.Function;

/** Hitboxes of the creature on both sides. The client installs its own lookup so an integrated server never mixes the two. */
public final class AlienBody {
    public enum Mode {
        NONE(null, null),
        STAND(EntityDimensions.scalable(1.2f, 2.9f).withEyeHeight(2.5f), EntityDimensions.scalable(1.2f, 1.25f).withEyeHeight(0.95f)),
        SURFACE(EntityDimensions.scalable(1.2f, 1.2f).withEyeHeight(0.6f), null),
        VENT(EntityDimensions.scalable(1.2f, 1.3f).withEyeHeight(0.8f), null);
        public final EntityDimensions tall, low;
        Mode(EntityDimensions tall, EntityDimensions low) { this.tall = tall; this.low = low == null ? tall : low; }
    }
    public static volatile Function<UUID, Mode> client = id -> Mode.NONE;

    private AlienBody() {}

    public static Mode mode(Player p) {
        return p.level().isClientSide ? client.apply(p.getUUID()) : AlienServer.INSTANCE.mode(p.getUUID());
    }

    /** Null keeps the human size. */
    public static @Nullable EntityDimensions dimensions(Player p, Pose pose) {
        if (p.level() == null) return null;
        Mode m = mode(p);
        return pose == Pose.CROUCHING || pose == Pose.SWIMMING ? m.low : m.tall;
    }
}
