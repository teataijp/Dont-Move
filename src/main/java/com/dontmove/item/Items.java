package com.dontmove.item;

import com.dontmove.api.ItemService;
import com.dontmove.api.Services;
import com.dontmove.api.StationService.Anchor;
import com.dontmove.core.Room;
import com.dontmove.core.RoundSettings;
import com.dontmove.core.Setting;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaterniond;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.concurrent.atomic.AtomicInteger;

/** ItemService: creation, exactly-once transfer to the world, and the round's item placement. */
final class Items implements ItemService {
    private static final AtomicInteger SERIAL = new AtomicInteger(1);
    private static final int MAX_PROPS = 200;

    @Override public ItemStack stack(String id) { return stack(id, new SplittableRandom()); }

    private static ItemStack stack(String id, SplittableRandom r) {
        var item = ItemModule.ITEMS.get(id);
        if (item == null) return ItemStack.EMPTY;
        ItemStack s = new ItemStack(item.get());
        Gun g = item.get().gun;
        s.set(ItemModule.SECRET.get(), new Secret(SERIAL.getAndIncrement(), g == null ? -1 : g.rollAmmo(r)));
        return s;
    }

    @Override public @Nullable Entity spawn(ServerLevel level, Vec3 pos, ItemStack stack, Vec3 velocity, @Nullable ServerPlayer thrower) {
        if (stack.isEmpty() || PropItem.def(stack) == null) return null;
        ItemStack s = stack.copyWithCount(1);
        if (PropItem.serial(s) == 0) { Gun g = ((PropItem) s.getItem()).gun; s.set(ItemModule.SECRET.get(), new Secret(SERIAL.getAndIncrement(), g == null ? -1 : g.rollAmmo(new SplittableRandom()))); }
        float yaw = level.random.nextFloat() * 360; PropDef d = PropItem.def(s);
        Vec3 spin = velocity.lengthSqr() < 1e-6 ? Vec3.ZERO : new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian()).scale(d.upright ? .02 : .12);
        return PropEntity.create(level, pos, s, Hands.facing(yaw, 0), velocity, spin, thrower);
    }

    @Override public void dropAll(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (!(inv.getItem(i).getItem() instanceof PropItem)) continue;
            toss(p, inv.removeItemNoUpdate(i), HitShapes.velocity(p).scale(.6).add(p.getRandom().nextGaussian() * .05, .12, p.getRandom().nextGaussian() * .05));
        }
    }

    @Override public void ejectVisible(ServerPlayer p, Vec3 velocity) {
        Inventory inv = p.getInventory();
        if (inv.selected > 1 || !(inv.getSelected().getItem() instanceof PropItem)) return;
        toss(p, inv.removeItemNoUpdate(inv.selected), velocity);
    }

    private void toss(ServerPlayer p, ItemStack s, Vec3 vel) {
        if (s.isEmpty() || !(p.level() instanceof ServerLevel l)) return;
        Vec3 pelvis = Services.body.isRagdolled(p.getUUID()) ? Services.body.pelvis(p.getUUID()) : null;
        if (spawn(l, pelvis != null ? pelvis : p.position().add(0, Math.min(1, p.getBbHeight() * .55), 0), s, vel, p) == null)
            com.dontmove.DontMove.LOG.warn("Item {} could not enter the world", s);
    }

    static void wipe(ServerPlayer p) {
        Inventory inv = p.getInventory();
        for (List<ItemStack> l : List.of(inv.items, inv.offhand, inv.armor)) Collections.fill(l, ItemStack.EMPTY);
    }

    @Override public void clearAll(ServerLevel level) {
        PropEntity.epoch++; // copies in unloaded chunks discard themselves when they return
        List<Entity> gone = new ArrayList<>();
        for (Entity e : level.getAllEntities()) if (e instanceof PropEntity) gone.add(e);
        gone.forEach(Entity::discard);
        level.players().forEach(Items::wipe);
        Hands.reset();
    }

    // ---- round placement

    @Override public void spawnRound(ServerLevel level, long seed) {
        SplittableRandom r = new SplittableRandom(seed ^ 0x5EED17E45L);
        RoundSettings set = Services.round.settings();
        List<String> arms = new ArrayList<>();
        boolean[] g = Gun.rollSpawns(r, set.get(Setting.SHOTGUN_WEIGHT), set.get(Setting.PISTOL_WEIGHT), set.get(Setting.TASER_WEIGHT));
        for (Gun gun : Gun.values()) if (g[gun.ordinal()]) arms.add(gun.id);
        arms.add("knife"); arms.add("crowbar");
        List<Anchor> spots = shuffled(Services.station.weaponAnchors(), r);
        for (int i = 0; i < arms.size(); i++) {
            Anchor a = i < spots.size() ? spots.get(i) : somewhere(level, Room.values()[r.nextInt(Room.values().length)], r);
            place(level, a, stack(arms.get(i), r), r);
        }
        props(level, shuffled(Services.station.propAnchors(), r), r);
    }

    private static void props(ServerLevel level, List<Anchor> spots, SplittableRandom r) {
        if (spots.isEmpty()) for (Room room : Room.values()) for (int i = 0; i < 9; i++) spots.add(somewhere(level, room, r));
        if (spots.size() > MAX_PROPS) spots.subList(MAX_PROPS, spots.size()).clear();
        List<PropDef> defs = new ArrayList<>();
        for (PropDef d : Props.ALL.values()) if (d.spawn) defs.add(d);
        for (int i = 0; i < spots.size(); i++) { // an anchor may ask for one exact prop by name
            Anchor a = spots.get(i); PropDef d = Props.get(a.name().substring(a.name().lastIndexOf('/') + 1));
            if (d != null && d.spawn) { place(level, a, stack(d.id, r), r); spots.set(i, null); }
        }
        // every object of the roster appears at least once when there is room, preferably at home
        for (PropDef d : shuffled(defs, r)) {
            int at = -1;
            for (int i = 0; i < spots.size() && at < 0; i++) if (spots.get(i) != null && d.weightIn(spots.get(i).room()) > 0) at = i;
            if (at >= 0) { place(level, spots.get(at), stack(d.id, r), r); spots.set(at, null); }
        }
        for (Anchor a : spots) {
            if (a == null) continue;
            int sum = 0; for (PropDef d : defs) sum += d.weightIn(a.room());
            PropDef pick = defs.get(r.nextInt(defs.size()));
            if (sum > 0) { int v = r.nextInt(sum); for (PropDef d : defs) if ((v -= d.weightIn(a.room())) < 0) { pick = d; break; } }
            place(level, a, stack(pick.id, r), r);
        }
    }

    private static void place(ServerLevel level, Anchor a, ItemStack s, SplittableRandom r) {
        PropDef d = PropItem.def(s);
        if (d == null) return;
        float yaw = a.yaw() + (float) (r.nextDouble() * 70 - 35);
        Quaterniond q = Hands.facing(yaw, 0);
        // tall tools and long guns lie down; everything else stands the way it was modelled
        boolean lie = !d.upright && !d.sphere() && (d.gun() || d.half[1] > 1.6 * Math.max(d.half[0], d.half[2]) && d.h(1) > .3);
        if (lie) q.mul(new Quaterniond().rotationXYZ(0, 0, Math.PI / 2));
        double[] h = {d.h(0), d.h(1), d.h(2)};
        Vec3 at = a.pos().add(0, PropBody.extent(q, h, 1, d.cylAxis(), d.sphere()) + .002, 0);
        level.getChunkAt(BlockPos.containing(at));
        PropEntity e = PropEntity.create(level, at, s, q, Vec3.ZERO, Vec3.ZERO, null);
        if (e != null && !d.round()) e.sleepNow(); // unsupported ones wake at their first support check
    }

    /** Open floor inside a room, used only when the station offers no anchors. */
    private static Anchor somewhere(ServerLevel level, Room room, SplittableRandom r) {
        for (int t = 0; t < 40; t++) {
            boolean hub = room == Room.ATRIUM;
            double rad = hub ? 6 + r.nextDouble() * 22 : 33 + r.nextDouble() * 19, off = hub ? r.nextDouble() * 360 : r.nextDouble() * 20 - 10;
            double x = room.x(rad, off), z = room.z(rad, off);
            level.getChunk(((int) Math.floor(x)) >> 4, ((int) Math.floor(z)) >> 4);
            for (int y = 64; y < 67; y++) {
                AABB box = new AABB(x - .3, y + .01, z - .3, x + .3, y + 1, z + .3);
                if (level.noBlockCollision(null, box) && !level.noBlockCollision(null, box.move(0, -.1, 0))) return new Anchor("fallback", room, new Vec3(x, y, z), r.nextInt(360));
            }
        }
        return new Anchor("fallback", room, new Vec3(room.x(25, 0), 64, room.z(25, 0)), 0);
    }

    private static <T> List<T> shuffled(List<T> in, SplittableRandom r) { List<T> l = new ArrayList<>(in); Collections.shuffle(l, new Random(r.nextLong())); return l; }
}
