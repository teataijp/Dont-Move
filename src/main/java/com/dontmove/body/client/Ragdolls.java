package com.dontmove.body.client;

import com.dontmove.DontMove;
import com.raiiiden.ragdollified.RagdollPart;
import com.raiiiden.ragdollified.RagdollTransform;
import com.raiiiden.ragdollified.api.RagdollSpawnTransform;
import com.raiiiden.ragdollified.api.RagdollifiedApi;
import com.raiiiden.ragdollified.api.SpawnOptions;
import com.raiiiden.ragdollified.client.ClientRagdoll;
import com.raiiiden.ragdollified.client.ClientRagdollManager;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import org.joml.Quaternionf;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every client-side Ragdollified reference. The articulated body is simulated locally with its real joints and collisions,
 * while its torso is steered along the server's accepted pelvis path. It is never streamed, so no client owns the motion.
 */
public final class Ragdolls {
    /** True while the mod is loaded and every call has worked. Any failure drops back to the built-in tumble for good. */
    private static boolean usable = ModList.get().isLoaded("ragdollified");

    private static final Map<Integer, Steering.Target> TARGETS = new ConcurrentHashMap<>();
    private static final Set<Integer> UNSEEN = ConcurrentHashMap.newKeySet();
    /** Physics thread only: launches that have already been given their tumble. */
    private static final Map<Integer, Integer> SPUN = new ConcurrentHashMap<>();

    private Ragdolls() {}

    public static boolean usable() { return usable; }

    private static void fail(String what, Throwable t) {
        usable = false; TARGETS.clear(); UNSEEN.clear();
        DontMove.LOG.warn("Ragdollified {} failed, using the built-in ragdoll: {}", what, t.toString());
    }

    /** False when the previous body of this player is still being taken away; ask again. */
    static boolean spawn(AbstractClientPlayer p, Limp l) {
        if (!usable) return false;
        try {
            if (RagdollifiedApi.hasRagdoll(p.getId())) { RagdollifiedApi.remove(p.getId()); return false; }
            RagdollifiedApi.spawn(p, SpawnOptions.builder().persistent(true).hideEntity(false)
                    .spawnTransform(new RagdollSpawnTransform(l.pos.subtract(0, 0.9, 0), p.yBodyRot, 0, l.vel.scale(20), false)).build());
            return true;
        } catch (IllegalStateException e) {
            return false;
        } catch (Throwable t) { fail("spawn", t); return false; }
    }

    static boolean exists(int entity) {
        if (!usable) return false;
        try { return ClientRagdollManager.get(entity) != null; } catch (Throwable t) { fail("lookup", t); return false; }
    }

    static void hide(int entity, boolean hidden) {
        try { RagdollifiedApi.setEntityHidden(entity, hidden); } catch (Throwable t) { if (usable) fail("hide", t); }
    }

    static void remove(int entity) {
        TARGETS.remove(entity); UNSEEN.remove(entity); SPUN.remove(entity);
        if (!usable) return;
        try { RagdollifiedApi.remove(entity); } catch (Throwable t) { fail("remove", t); }
    }

    static void spasm(int entity, int ticks) {
        if (!usable || ticks <= 0) return;
        try { RagdollifiedApi.flail(entity, ticks, 2, 38, 8); } catch (Throwable t) { fail("flail", t); }
    }

    static void steer(Limp l, boolean seen) {
        TARGETS.put(l.entity, new Steering.Target(l.prev, l.pos, l.grounded, l.asleep, l.calm, l.serial));
        if (seen) UNSEEN.remove(l.entity); else UNSEEN.add(l.entity);
    }

    /** Hides or shows one body for this viewer at once, from the render thread. */
    static void veil(int entity, boolean hidden) { if (hidden) UNSEEN.add(entity); else UNSEEN.remove(entity); }

    public static boolean driven(int entity) { return TARGETS.containsKey(entity); }
    public static boolean unseen(int entity) { return !UNSEEN.isEmpty() && UNSEEN.contains(entity); }

    /** Direction from hips to head and direction of the chest, or null. */
    static Vec3[] torsoAxes(int entity) {
        if (!usable) return null;
        try {
            RagdollTransform[] pose = RagdollifiedApi.worldPose(entity).orElse(null);
            if (pose == null || pose.length == 0 || pose[0] == null) return null;
            Quaternionf q = quat(pose[0]);
            org.joml.Vector3f up = q.transform(new org.joml.Vector3f(0, 1, 0)), front = q.transform(new org.joml.Vector3f(0, 0, -1));
            return new Vec3[]{new Vec3(up), new Vec3(front)};
        } catch (Throwable t) { fail("pose", t); return null; }
    }

    record Hand(Vec3 centre, Quaternionf rotation) {}

    static Hand hand(int entity, boolean left) {
        if (!usable) return null;
        try {
            ClientRagdoll r = ClientRagdollManager.get(entity);
            RagdollTransform t = r == null ? null : r.getSmoothedTransform(left ? RagdollPart.LEFT_ARM : RagdollPart.RIGHT_ARM);
            return t == null ? null : new Hand(new Vec3(t.position.x, t.position.y, t.position.z), quat(t));
        } catch (Throwable t) { fail("hand", t); return null; }
    }

    private static Quaternionf quat(RagdollTransform t) { return new Quaternionf(t.rotation.x, t.rotation.y, t.rotation.z, t.rotation.w); }

    /** Physics thread, just before the solver steps. Metres and seconds from here on. */
    public static void preStep(Collection<?> all) {
        if (TARGETS.isEmpty()) return;
        try {
            for (Object o : all) {
                ClientRagdoll r = (ClientRagdoll) o;
                Steering.Target t = TARGETS.get(r.getOriginalEntityId());
                if (t != null && !r.isDestroyed() && r.isActivelySimulating() && !r.ragdollParts.isEmpty())
                    Steering.follow(r.ragdollParts, t, t.serial() != SPUN.getOrDefault(r.getOriginalEntityId(), -1) && spin(r.getOriginalEntityId(), t));
            }
        } catch (Throwable t) { DontMove.LOG.debug("ragdoll steering skipped", t); }
    }

    private static boolean spin(int entity, Steering.Target t) {
        if (t.grounded() || t.vel().length() < 0.45) return false;
        SPUN.put(entity, t.serial());
        return true;
    }
}
