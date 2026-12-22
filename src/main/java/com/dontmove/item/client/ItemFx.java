package com.dontmove.item.client;

import com.dontmove.DontMove;
import com.dontmove.api.Sfx;
import com.dontmove.client.render.Dynamics;
import com.dontmove.item.Gun;
import com.dontmove.item.ItemNet;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Shots, light, marks and small debris. World-space quads; nothing here is ever blood. */
final class ItemFx {
    private ItemFx() {}
    private record Tracer(Vec3 a, Vec3 b, float born, float life, boolean arc) {}
    private record Mark(Vec3 at, Direction face, ResourceLocation tex, float size, int spin, int born, boolean wipe) {}
    private record Pool(Vec3 at, Direction face, float size, float strength) {}
    private record Flash(Vec3 at, float born, float size, int color, List<Pool> pools) {}
    private static final class Bit { Vec3 pos, old, vel; float spin, roll; int age; final int life; final boolean page; final int color; boolean landed;
        Bit(Vec3 p, Vec3 v, boolean page, int color, int life, RandomSource r) { pos = old = p; vel = v; this.page = page; this.color = color; this.life = life; spin = r.nextFloat() * 6; roll = r.nextFloat() * 6; } }

    private static final int MAX_MARKS = 128, MARK_LIFE = 1800;
    private static final List<Tracer> TRACERS = new ArrayList<>();
    private static final ArrayDeque<Mark> MARKS = new ArrayDeque<>();
    private static final List<Flash> FLASHES = new ArrayList<>();
    private static final List<Bit> BITS = new ArrayList<>();
    static int ringing;

    private static ResourceLocation tex(String n) { return DontMove.id("textures/effect/item/" + n + ".png"); }
    private static final ResourceLocation FLASH = tex("flash"), GLOW = tex("glow"), BEAM = tex("beam"), BULLET = tex("bullet"), DENT = tex("dent"), SAUCE = tex("sauce"), FOAM = tex("foam"), PAGE = tex("page"), WHITE = tex("white"), SCORCH = tex("scorch");

    static void clear() { TRACERS.clear(); MARKS.clear(); FLASHES.clear(); BITS.clear(); ringing = 0; }

    // ---- events

    /** Where a shooter's barrel ends, in the world. */
    static Vec3 muzzlePoint(Player p, float pt) {
        Vec3 look = p.getViewVector(pt), right = Vec3.directionFromRotation(0, p.getViewYRot(pt) + 90), up = right.cross(look);
        boolean own = p == Minecraft.getInstance().player && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        float aim = HandAnim.of(p.getId()).aim(pt);
        if (p.getMainArm() == net.minecraft.world.entity.HumanoidArm.LEFT) right = right.reverse();
        return p.getEyePosition(pt).add(look.scale(own ? .95 : 1.15)).add(right.scale(own ? .22 * (1 - aim) : .28)).add(up.scale(own ? -.16 * (1 - aim) - .05 : -.18));
    }

    /** Light and brass on the shot frame. */
    static void muzzle(Player p, Gun g) {
        ClientLevel l = Minecraft.getInstance().level; if (l == null) return;
        float pt = HandAnim.partial(); Vec3 at = muzzlePoint(p, pt); RandomSource r = l.random;
        List<Pool> pools = new ArrayList<>();
        int color = g == Gun.TASER ? 0x6FD8FF : 0xFFC271; float reach = g == Gun.TASER ? 2.4f : 6;
        Dynamics.light(at, color, g == Gun.SHOTGUN ? 11 : g == Gun.TASER ? 5 : 9, g == Gun.SHOTGUN ? 1.5f : g == Gun.TASER ? .7f : 1.1f, g == Gun.TASER ? .25f : .13f);
        // Glow patches on nearby surfaces stand in where real light is not available.
        if (!Dynamics.active()) for (Direction d : Direction.values()) {
            BlockHitResult h = l.clip(new ClipContext(at, at.add(Vec3.atLowerCornerOf(d.getNormal()).scale(reach)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (h.getType() == HitResult.Type.MISS) continue;
            double dist = h.getLocation().distanceTo(at); float k = (float) (1 - dist / reach);
            pools.add(new Pool(h.getLocation(), h.getDirection(), (float) (1.2 + dist * 1.1), k * .75f));
        }
        FLASHES.add(new Flash(at, HandAnim.now(pt), g == Gun.SHOTGUN ? 1.1f : g == Gun.TASER ? .35f : .8f, color, pools));
        if (g == Gun.TASER) return;
        Vec3 look = p.getViewVector(pt), right = Vec3.directionFromRotation(0, p.getYRot() + 90);
        for (int i = 0; i < (g == Gun.SHOTGUN ? 3 : 2); i++) puff(at.add(right.scale(.10)), right.scale(.05 + r.nextFloat() * .04).add(look.scale(.03)).add(0, .02, 0), 7 + r.nextInt(4)); // drifts clear of the sight line
        if (g == Gun.DESERT_EAGLE) BITS.add(new Bit(at.add(look.scale(-.45)), right.scale(.11).add(0, .16, 0).add(p.getDeltaMovement()).add(jitter(r, .02)), false, 0xE8B84A, 120, r));
    }

    static void shot(ItemNet.Shot s) {
        Minecraft mc = Minecraft.getInstance(); ClientLevel l = mc.level; if (l == null) return;
        Gun g = Gun.values()[Mth.clamp(s.gun(), 0, 2)]; Entity e = l.getEntity(s.shooter());
        float now = HandAnim.now(HandAnim.partial()); Vec3 from = e instanceof Player p ? muzzlePoint(p, HandAnim.partial()) : null;
        if (e instanceof Player p && p != mc.player) muzzle(p, g);
        for (int i = 0; i < s.kinds().length; i++) {
            Vec3 to = new Vec3(s.ends()[i * 3], s.ends()[i * 3 + 1], s.ends()[i * 3 + 2]);
            if (from == null) from = to;
            if (g == Gun.TASER) { TRACERS.add(new Tracer(from, to, now, 14, true)); TRACERS.add(new Tracer(from.add(0, -.05, 0), to.add(0, .22, 0), now, 14, true)); Sfx.play(l, to, "weapon.taser_arc", .7f, 1); if (i == 0) Dynamics.light(to.lerp(from, .05), 0x6FD8FF, 5, .9f, .5f); for (int k = 0; k < 9; k++) add(l, ParticleTypes.ELECTRIC_SPARK, to, jitter(l.random, .25)); }
            else if (i % 2 == 0) TRACERS.add(new Tracer(from, to, now, 1.6f, false));
            int k = s.kinds()[i];
            if (k < 6 && k >= 0) impact(l, to, Direction.from3DDataValue(k), g, i);
        }
    }

    private static void impact(ClientLevel l, Vec3 at, Direction f, Gun g, int i) {
        Vec3 n = Vec3.atLowerCornerOf(f.getNormal()); RandomSource r = l.random;
        SoundType snd = l.getBlockState(BlockPos.containing(at.subtract(n.scale(.05)))).getSoundType();
        boolean soft = snd == SoundType.WOOL || snd == SoundType.WOOD || snd == SoundType.GRASS;
        mark(at, f, g == Gun.TASER ? SCORCH : BULLET, g == Gun.DESERT_EAGLE ? .16f : .1f, r.nextInt(4), false);
        for (int k = 0; k < (g == Gun.SHOTGUN ? 3 : 9); k++) if (!soft && k % 3 != 0) add(l, ParticleTypes.ELECTRIC_SPARK, at.add(n.scale(.04)), n.scale(.18 + r.nextFloat() * .2).add(jitter(r, .16)));
        if (i % 6 == 0) puff(at.add(n.scale(.06)), n.scale(.03).add(jitter(r, .02)), 6 + r.nextInt(4));
        if (i < 2 && g != Gun.TASER) { Sfx.play(l, at, soft ? "weapon.impact_soft" : "weapon.impact_metal", .6f, .95f + r.nextFloat() * .1f); if (!soft && r.nextInt(3) == 0) Sfx.play(l, at, "weapon.ricochet", .5f, .9f + r.nextFloat() * .2f); }
    }

    private static void mark(Vec3 at, Direction f, ResourceLocation t, float size, int spin, boolean wipe) { if (MARKS.size() >= MAX_MARKS) MARKS.pollFirst(); MARKS.add(new Mark(at, f, t, size, spin, HandAnim.clock(), wipe)); }

    static void effect(ItemNet.Effect e) {
        ClientLevel l = Minecraft.getInstance().level; if (l == null) return;
        RandomSource r = l.random; Vec3 at = e.pos(), d = e.dir(); PropDef def = ItemClient.def(e.prop()); ItemStack icon = ItemClient.icon(e.prop());
        if (Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(at) > 64 * 64) return;
        switch (e.fx()) {
            case SHATTER, SPLASH -> {
                for (int i = 0; i < 26; i++) add(l, new ItemParticleOption(ParticleTypes.ITEM, icon), at.add(jitter(r, .12)), d.add(jitter(r, .22)).add(0, .12, 0));
                if (e.fx() == ItemNet.Fx.SPLASH) { for (int i = 0; i < 14; i++) add(l, ParticleTypes.ITEM_SLIME, at.add(jitter(r, .15)), jitter(r, .2)); splat(l, at, FOAM, .5f); }
                else splat(l, at, DENT, .14f);
            }
            case FOAM_JET -> { for (int i = 0; i < 9; i++) add(l, i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.SPIT, at, d.scale(.5 + r.nextFloat() * .7).add(jitter(r, .07))); if (r.nextInt(3) == 0) splat(l, at.add(d), FOAM, .3f); }
            case EXTINGUISH -> { for (int i = 0; i < 12; i++) add(l, i % 4 == 0 ? ParticleTypes.CAMPFIRE_COSY_SMOKE : ParticleTypes.CLOUD, at.add(d.scale(.3 + r.nextFloat())).add(jitter(r, .05)), i % 4 == 0 ? d.scale(.06).add(jitter(r, .02)) : d.scale(.35 + r.nextFloat() * .3).add(jitter(r, .06))); if (r.nextInt(4) == 0) splat(l, at.add(d.scale(2 + r.nextFloat() * 2)), FOAM, .4f); }
            case SQUIRT -> {
                for (int i = 0; i < 12; i++) add(l, new ItemParticleOption(ParticleTypes.ITEM, icon), at.add(d.scale(i / 12.0)).add(jitter(r, .02)), jitter(r, .03));
                if (e.source() >= 0) { Vec3 n = d.normalize(); BlockHitResult h = l.clip(new ClipContext(at, at.add(d).add(n.scale(.2)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty())); if (h.getType() != HitResult.Type.MISS) mark(h.getLocation(), h.getDirection(), SAUCE, .28f + r.nextFloat() * .14f, r.nextInt(4), true); }
            }
            case PAGES -> { for (int i = 0; i < 7 && BITS.size() < 160; i++) BITS.add(new Bit(at.add(jitter(r, .1)), d.add(jitter(r, .14)).add(0, .05, 0), true, 0xFFFFFF, 160 + r.nextInt(60), r)); }
            case ZAP -> { Dynamics.light(at, 0x8FE4FF, 4, .6f, .2f); for (int i = 0; i < 12; i++) add(l, ParticleTypes.ELECTRIC_SPARK, at, jitter(r, .3)); TRACERS.add(new Tracer(at, at.add(jitter(r, .6)), HandAnim.now(0), 4, true)); TRACERS.add(new Tracer(at, at.add(jitter(r, .6)), HandAnim.now(0), 5, true)); }
            case CRUMBS -> { for (int i = 0; i < 12; i++) add(l, new ItemParticleOption(ParticleTypes.ITEM, icon), at.add(jitter(r, .08)), d.add(jitter(r, .06)).add(0, .05, 0)); }
            case RING -> { ringing = HandAnim.clock() + 22; }
            case WIPE -> MARKS.removeIf(m -> m.at.distanceToSqr(at) < (m.wipe ? 3.2 : 1));
        }
    }

    private static void splat(ClientLevel l, Vec3 at, ResourceLocation t, float size) {
        BlockHitResult h = l.clip(new ClipContext(at.add(0, .1, 0), at.add(0, -2, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
        if (h.getType() != HitResult.Type.MISS) mark(h.getLocation(), h.getDirection(), t, size * (.8f + l.random.nextFloat() * .4f), l.random.nextInt(4), true);
    }

    /** The shotgun's spent shell leaves on the pump stroke. */
    static void eject(Player p) {
        ClientLevel l = Minecraft.getInstance().level; float pt = HandAnim.partial(); if (l == null) return;
        Vec3 look = p.getViewVector(pt), right = Vec3.directionFromRotation(0, p.getYRot() + 90);
        BITS.add(new Bit(p.getEyePosition(pt).add(look.scale(.5)).add(right.scale(.3)).add(0, -.22, 0), right.scale(.13).add(0, .13, 0).add(jitter(l.random, .02)), false, 0xD8322C, 160, l.random));
    }

    private static Vec3 jitter(RandomSource r, double s) { return new Vec3((r.nextDouble() - .5) * 2 * s, (r.nextDouble() - .5) * 2 * s, (r.nextDouble() - .5) * 2 * s); }
    /** A small pale wisp that is gone within half a second. */
    private static void puff(Vec3 p, Vec3 v, int life) { var q = Minecraft.getInstance().particleEngine.createParticle(ParticleTypes.WHITE_SMOKE, p.x, p.y, p.z, v.x, v.y, v.z); if (q != null) q.setLifetime(life); }
    private static void add(ClientLevel l, ParticleOptions o, Vec3 p, Vec3 v) { l.addParticle(o, p.x, p.y, p.z, v.x, v.y, v.z); }

    static void tick(ClientLevel l) {
        float t = HandAnim.now(0);
        TRACERS.removeIf(x -> t - x.born > x.life); FLASHES.removeIf(x -> t - x.born > 3);
        while (!MARKS.isEmpty() && HandAnim.clock() - MARKS.peekFirst().born > MARK_LIFE) MARKS.pollFirst();
        for (Player p : l.players()) if (HandAnim.gun(p.getMainHandItem()) == Gun.SHOTGUN) { float a = t - HandAnim.of(p.getId()).fire; if (a >= 8 && a < 9) { eject(p); Sfx.play(l, p.getEyePosition(), "weapon.shotgun_pump", .8f, 1); } }
        for (int i = BITS.size() - 1; i >= 0; i--) {
            Bit b = BITS.get(i); b.old = b.pos;
            if (++b.age > b.life) { BITS.remove(i); continue; }
            if (b.landed) continue;
            double g = b.page ? .010 : .045;
            Vec3 v = b.vel.add(b.page ? Mth.sin(b.age * .3f + b.roll) * .012 : 0, -g, b.page ? Mth.cos(b.age * .23f + b.spin) * .012 : 0).scale(b.page ? .92 : .985);
            BlockHitResult h = l.clip(new ClipContext(b.pos, b.pos.add(v), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, net.minecraft.world.phys.shapes.CollisionContext.empty()));
            if (h.getType() != HitResult.Type.MISS) {
                b.pos = h.getLocation().add(Vec3.atLowerCornerOf(h.getDirection().getNormal()).scale(.012));
                if (h.getDirection() == Direction.UP && (b.page || v.y > -.09)) { b.landed = true; v = Vec3.ZERO; }
                else { Vec3 n = Vec3.atLowerCornerOf(h.getDirection().getNormal()); v = v.subtract(n.scale(v.dot(n) * 1.4)).scale(.7); if (!b.page && b.age < 30) Sfx.play(l, b.pos, "weapon.shell", .35f, .95f + l.random.nextFloat() * .1f); }
            } else b.pos = b.pos.add(v);
            b.vel = v; b.spin += b.page ? .12f : .7f; b.roll += b.page ? .09f : .4f;
        }
    }

    // ---- drawing

    static void render(RenderLevelStageEvent e) {
        if (e.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES && e.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance(); ClientLevel l = mc.level; if (l == null) return;
        boolean solid = e.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES;
        if (solid ? MARKS.isEmpty() && BITS.isEmpty() : TRACERS.isEmpty() && FLASHES.isEmpty()) return;
        Camera cam = e.getCamera(); Vec3 c = cam.getPosition(); PoseStack ps = e.getPoseStack(); MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        float pt = e.getPartialTick().getGameTimeDeltaPartialTick(false), t = HandAnim.now(pt);
        ps.pushPose(); ps.translate(-c.x, -c.y, -c.z);
        if (solid) {
            for (Mark m : MARKS) {
                if (m.at.distanceToSqr(c) > 48 * 48) continue;
                int light = LevelRenderer.getLightColor(l, BlockPos.containing(m.at.add(Vec3.atLowerCornerOf(m.face.getNormal()).scale(.1)))); float left = MARK_LIFE - (t - m.born);
                face(ps, buf.getBuffer(RenderType.entityTranslucent(m.tex)), m.at, m.face, m.size, m.spin, (Math.min(255, (int) (left * 4)) << 24) | 0xFFFFFF, light, .004f + (m.born % 7) * .0004f);
            }
            for (Bit b : BITS) {
                Vec3 p = b.old.lerp(b.pos, pt); if (p.distanceToSqr(c) > 40 * 40) continue;
                int light = LevelRenderer.getLightColor(l, BlockPos.containing(p.x, p.y + .05, p.z)); float s = b.page ? .16f : .035f;
                Quaternionf q = b.landed ? new Quaternionf().rotationY(b.spin).rotateX(-Mth.HALF_PI) : new Quaternionf().rotationYXZ(b.spin, b.roll + (b.page ? -1.2f : 0), b.roll * .6f);
                VertexConsumer v = buf.getBuffer(RenderType.entityCutoutNoCull(b.page ? PAGE : WHITE));
                quad(ps, v, p, q, s, b.page ? s * 1.25f : s * 2, 0xFF000000 | b.color, light);
                if (!b.page) quad(ps, v, p, q.rotateY(Mth.HALF_PI), s, s * 2, 0xFF000000 | b.color, light);
            }
            buf.endBatch(RenderType.entityTranslucent(BULLET)); buf.endBatch(RenderType.entityTranslucent(DENT)); buf.endBatch(RenderType.entityTranslucent(SAUCE)); buf.endBatch(RenderType.entityTranslucent(FOAM)); buf.endBatch(RenderType.entityTranslucent(SCORCH));
            buf.endBatch(RenderType.entityCutoutNoCull(PAGE)); buf.endBatch(RenderType.entityCutoutNoCull(WHITE));
        } else {
            LocalPlayer me = mc.player; boolean fp = mc.options.getCameraType().isFirstPerson();
            for (Flash f : FLASHES) {
                float k = Mth.clamp(1 - (t - f.born) / 2.4f, 0, 1); if (k <= 0) continue; k *= k;
                for (Pool p : f.pools) face(ps, buf.getBuffer(RenderType.eyes(GLOW)), p.at, p.face, p.size, 0, dim(f.color, k * p.strength), LightTexture.FULL_BRIGHT, .012f);
                boolean own = fp && me != null && f.at.distanceToSqr(me.getEyePosition(pt)) < 1.6;
                Quaternionf q = new Quaternionf(cam.rotation());
                if (!own) quad(ps, buf.getBuffer(RenderType.eyes(FLASH)), f.at, q, f.size * .55f, f.size * .55f, dim(0xFFFFFF, k), LightTexture.FULL_BRIGHT);
                quad(ps, buf.getBuffer(RenderType.eyes(GLOW)), f.at, q, f.size * 1.7f, f.size * 1.7f, dim(f.color, k * (own ? .25f : .6f)), LightTexture.FULL_BRIGHT);
            }
            VertexConsumer v = buf.getBuffer(RenderType.eyes(BEAM));
            for (Tracer r : TRACERS) {
                float a = Mth.clamp(1 - (t - r.born) / r.life, 0, 1);
                if (r.arc) arc(ps, v, r, c, t, a); else { float h = Mth.clamp((t - r.born) / r.life, 0, 1); beam(ps, v, r.a.lerp(r.b, h * .7), r.a.lerp(r.b, Math.min(1, h * .7 + .45)), c, .012f, dim(0xFFE2A0, a * .8f)); }
            }
            buf.endBatch(RenderType.eyes(GLOW)); buf.endBatch(RenderType.eyes(FLASH)); buf.endBatch(RenderType.eyes(BEAM));
        }
        ps.popPose();
    }

    /** Taser wires: a jagged live line that is re-rolled every tick and sags as it dies. */
    private static void arc(PoseStack ps, VertexConsumer v, Tracer r, Vec3 cam, float t, float a) {
        RandomSource n = RandomSource.create((long) Math.floor(t) * 31 + r.hashCode()); int seg = 9; Vec3 prev = r.a; double len = r.a.distanceTo(r.b);
        for (int i = 1; i <= seg; i++) {
            Vec3 p = i == seg ? r.b : r.a.lerp(r.b, i / (double) seg).add(jitter(n, Math.min(.12, len * .05))).add(0, -Math.sin(i * Math.PI / seg) * .12 * (1 - a), 0);
            beam(ps, v, prev, p, cam, .014f, dim(0x8FE4FF, a)); prev = p;
        }
    }

    private static int dim(int rgb, float k) { k = Mth.clamp(k, 0, 1); return 0xFF000000 | (int) ((rgb >> 16 & 255) * k) << 16 | (int) ((rgb >> 8 & 255) * k) << 8 | (int) ((rgb & 255) * k); }

    private static void vert(PoseStack.Pose m, VertexConsumer v, float x, float y, float z, float u, float w, int argb, int light) {
        v.addVertex(m, x, y, z).setColor(argb).setUv(u, w).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(m, 0, 1, 0);
    }

    private static void quad(PoseStack ps, VertexConsumer v, Vec3 at, Quaternionf q, float hw, float hh, int argb, int light) {
        PoseStack.Pose m = ps.last(); Vector3f p = new Vector3f(); 
        for (int i = 0; i < 4; i++) { // counter-clockwise seen from +Z
            float sx = i < 2 ? -1 : 1, sy = i == 0 || i == 3 ? 1 : -1; p.set(sx * hw, sy * hh, 0); q.transform(p);
            vert(m, v, (float) at.x + p.x, (float) at.y + p.y, (float) at.z + p.z, sx < 0 ? 0 : 1, sy > 0 ? 0 : 1, argb, light);
        }
    }

    private static void face(PoseStack ps, VertexConsumer v, Vec3 at, Direction f, float half, int spin, int argb, int light, float lift) {
        Vec3 n = Vec3.atLowerCornerOf(f.getNormal());
        quad(ps, v, at.add(n.scale(lift)), new Quaternionf().rotationTo(0, 0, 1, (float) n.x, (float) n.y, (float) n.z).rotateZ(spin * Mth.HALF_PI), half, half, argb, light);
    }

    private static void beam(PoseStack ps, VertexConsumer v, Vec3 a, Vec3 b, Vec3 cam, float w, int argb) {
        Vec3 d = b.subtract(a), s = d.cross(a.subtract(cam)); if (s.lengthSqr() < 1e-9) return; s = s.normalize().scale(w); PoseStack.Pose m = ps.last(); int l = LightTexture.FULL_BRIGHT;
        vert(m, v, (float) (a.x - s.x), (float) (a.y - s.y), (float) (a.z - s.z), 0, 0, argb, l); vert(m, v, (float) (a.x + s.x), (float) (a.y + s.y), (float) (a.z + s.z), 1, 0, argb, l);
        vert(m, v, (float) (b.x + s.x), (float) (b.y + s.y), (float) (b.z + s.z), 1, 1, argb, l); vert(m, v, (float) (b.x - s.x), (float) (b.y - s.y), (float) (b.z - s.z), 0, 1, argb, l);
        // eyes culls back faces: draw the other winding too
        vert(m, v, (float) (b.x - s.x), (float) (b.y - s.y), (float) (b.z - s.z), 0, 1, argb, l); vert(m, v, (float) (b.x + s.x), (float) (b.y + s.y), (float) (b.z + s.z), 1, 1, argb, l);
        vert(m, v, (float) (a.x + s.x), (float) (a.y + s.y), (float) (a.z + s.z), 1, 0, argb, l); vert(m, v, (float) (a.x - s.x), (float) (a.y - s.y), (float) (a.z - s.z), 0, 0, argb, l);
    }

    /** First-person flash at the barrel, in the hand's own space. */
    static void flashQuad(PoseStack ps, MultiBufferSource buf, float size, float k, float seed) {
        int c = dim(0xFFFFFF, k); Quaternionf q = new Quaternionf().rotationZ(seed);
        quad(ps, buf.getBuffer(RenderType.eyes(FLASH)), Vec3.ZERO, q, size * .5f, size * .5f, c, LightTexture.FULL_BRIGHT);
        quad(ps, buf.getBuffer(RenderType.eyes(GLOW)), Vec3.ZERO, new Quaternionf(), size, size, dim(0xFFC271, k * .5f), LightTexture.FULL_BRIGHT);
    }
}
