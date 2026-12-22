package com.dontmove.dev;

import com.dontmove.api.Services;
import com.dontmove.lobby.Arcade;
import com.dontmove.lobby.BowlingLane;
import com.dontmove.lobby.Hoop;
import com.dontmove.lobby.Lobby;
import com.dontmove.lobby.LobbyItem;
import com.dontmove.lobby.Machine;
import com.dontmove.lobby.PhotoBooth;
import com.dontmove.lobby.PoolTable;
import com.dontmove.lobby.PracticeRange;
import com.dontmove.lobby.Shuttle;
import com.dontmove.lobby.StrengthBag;
import com.dontmove.lobby.sim.RangeSim;
import net.minecraft.world.phys.Vec3;

/** Every shuttle activity, really used through mouse and keyboard, filmed while it happens. */
final class TourLobby {
    private final Tour o; private final TestCtx t; private final RealClient a, b;
    TourLobby(Tour o) { this.o = o; t = o.t; a = o.a; b = o.b; }

    void run() throws InterruptedException {
        o.step("guide", () -> { for (String tab : new String[]{"controls", "rules"}) { a.op("guide", tab); t.ticks(4); o.shot(a, "guide-" + tab); a.op("close"); } });
        o.step("basketball", this::basketball);
        o.step("bowling", this::bowling);
        o.step("pool", this::pool);
        o.step("range", this::range);
        o.step("arcade", this::arcade);
        o.step("photobooth", this::booth);
        o.step("strength", this::strength);
        o.step("mirror", this::mirror);
        o.step("amenities", this::amenities);
        o.step("push", this::push);
        o.step("lobby-ragdoll", this::ragdoll);
        o.step("leaderboard-empty", () -> leaderboard(o, "leaderboard-empty"));
    }

    private <T extends Machine> T machine(Class<T> c) { T m = t.get(() -> Shuttle.machine(t.level(), c)); t.check(m != null, c.getSimpleName() + " is there"); return m; }
    private void stand(double x, double y, double z, double lx, double ly, double lz) throws InterruptedException { o.place(a.player, new Vec3(x, y, z), new Vec3(lx, ly, lz)); t.ticks(8); }
    private void look(double yaw, double pitch) { a.op("look", yaw, pitch); }
    private void film(double x, double y, double z, double tx, double ty, double tz) { b.op("hud", "off"); b.op("cam", x, y, z, tx, ty, tz); b.op("settle", 8000); }
    private LobbyItem.Kind held() { return t.get(() -> LobbyItem.kind(a.player.getMainHandItem())); }
    private void clearHands() throws InterruptedException { t.run(() -> { a.player.getInventory().clearContent(); DevRound.select(a.player, 0); a.player.inventoryMenu.broadcastChanges(); }); t.ticks(4); }

    /** Walks up to a cradle and picks the ball up with a right click, as a player does. */
    private void take(LobbyItem.Kind k, Vec3 from) throws InterruptedException {
        clearHands();
        t.run(() -> Lobby.balls(t.level(), k).stream().filter(x -> !x.resting()).toList().forEach(com.dontmove.lobby.LobbyBall::sendHome)); t.ticks(25);
        Vec3 ball = t.get(() -> Lobby.balls(t.level(), k).stream().filter(x -> x.resting()).findFirst().orElseThrow(() -> new AssertionError("no " + k + " in its rack")).getBoundingBox().getCenter());
        stand(from.x, from.y, from.z, ball.x, ball.y, ball.z);
        o.shot(a, "take-" + k.name().toLowerCase());
        a.op("mouse", 1, "hold", 2); t.ticks(6);
        t.check(held() == k, "right click picks up a " + k + ", hand holds " + held());
    }

    private void basketball() throws Exception {
        t.ticks(10); film(-1.6, 92, -138.4, -3.5, 90.6, -140.5); o.shot(b, "basketball-rack"); film(-15.4, 92, -118, -17.5, 90.6, -119.5); o.shot(b, "bowling-rack");
        Hoop hoop = machine(Hoop.class);
        int start = t.get(hoop::total);
        int[][] tries = {{9, -32}, {10, -38}, {9, -38}, {10, -32}, {8, -26}, {11, -45}};
        for (int i = 0; i < tries.length; i++) {
            take(LobbyItem.Kind.BASKETBALL, new Vec3(-4.5, 90, -138.6));
            stand(.5, 90, -135.2, .5, 91.6, -145);
            look(180, tries[i][1]); t.ticks(3);
            if (i == 0) o.shot(a, "basketball-hold");
            film(4.6, 92.6, -135.4, .5, 92.7, -139.4);
            o.pace(2); // one client tick per picture, so the wind-up is exact
            a.op("mouse", 0, "hold", tries[i][0]);
            var shots = b.go("burst", "basketball-" + (i + 1), "2,5,8,11,14,17,20,24"); o.pace(5);
            shots.done(); o.pace(20); t.ticks(20);
            if (t.get(hoop::total) > start) { film(2.5, 92.5, -134.5, 1.5, 92.9, -141.5); o.shot(b, "basketball-scored"); t.log("basket on try " + (i + 1)); return; }
        }
        throw new AssertionError("no basket in " + tries.length + " throws by a real client");
    }

    private void bowling() throws Exception {
        BowlingLane lane = machine(BowlingLane.class);
        take(LobbyItem.Kind.BOWLING_BALL, new Vec3(-16.2, 90, -118.8));
        stand(-14.5, 90, -120.9, -14.5, 90.6, -138);
        o.shot(a, "bowling-aim");
        film(-13.1, 91.9, -134.6, -14.6, 90.3, -139.4);
        o.pace(10);
        var shots = b.go("burst", "bowling", "24,34,40,44,48,54,62");
        a.op("mouse", 0, "hold", 20);
        shots.done(); o.pace(20);
        t.until(200, "a counted roll", () -> !lane.call().isEmpty());
        t.log("bowling result: " + t.get(lane::call));
        film(-14.5, 92.4, -131.5, -14.5, 92.7, -137); o.shot(b, "bowling-score");
    }

    private void pool() throws Exception {
        PoolTable p = machine(PoolTable.class);
        clearHands();
        stand(-12.4, 96, -138.5, -14, 96.6, -138);
        o.shot(a, "pool-prompt");
        a.op("mouse", 1, "hold", 2); t.ticks(6);
        t.check(t.get(() -> p.uses(a.player)), "right click takes the pool table");
        look(181, 28); t.ticks(4);
        film(-12.3, 98.5, -136.2, -14.6, 96.8, -139.3);
        a.op("mouse", 0, "down"); t.ticks(16);
        o.both("pool-aim-first-person", "pool-aim");
        t.ticks(14); o.pace(8);
        var shots = b.go("burst", "pool-break", "1,3,6,10,16,24");
        a.op("mouse", 0, "up"); shots.done(); o.pace(20);
        t.until(400, "the balls stop", () -> !p.sim().moving());
        t.log("pool: " + t.get(() -> p.sim().remaining()) + " balls left, call '" + t.get(p::call) + "'");
        film(-13, 98.4, -138.5, -18, 98.8, -138.5); o.shot(b, "pool-board");
        a.op("key", "key.keyboard.space", "hold", 2); t.ticks(4);
        t.check(!t.get(() -> p.uses(a.player)), "Space leaves the table");
    }

    private void range() throws Exception {
        PracticeRange r = machine(PracticeRange.class);
        clearHands();
        stand(15.6, 90, -118.5, 17.4, 91.2, -118.5);
        o.shot(a, "range-rack");
        a.op("mouse", 1, "hold", 2); t.ticks(6);
        t.check(held() == LobbyItem.Kind.PRACTICE_GUN, "the rack hands out a practice gun, hand holds " + held());
        stand(15.5, 90, -120.7, 15.5, 91.6, -135);
        film(13.4, 92.1, -119.2, 15.6, 91.6, -132);
        Vec3 g = Shuttle.RANGE_ORIGIN;
        for (int shot = 0; shot < 5; shot++) {
            int target = t.get(() -> { for (int k = 0; k < RangeSim.N; k++) if (r.sim().up[k] && r.sim().tick - r.sim().pop[k] < 40) return k; return -1; });
            if (target < 0) { t.ticks(10); continue; }
            o.pace(6);
            Vec3 at = t.get(() -> new Vec3(g.x + RangeSim.x(target, r.sim().tick + 2), g.y + RangeSim.HEIGHT[target], g.z - RangeSim.DIST[target]));
            Vec3 d = at.subtract(t.get(() -> a.player.getEyePosition()));
            look(Math.toDegrees(Math.atan2(-d.x, d.z)), -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
            var x = a.go("burst", "range-shot-" + (shot + 1), "0,1,3"); var y = b.go("burst", "range-film-" + (shot + 1), "1,3");
            a.op("mouse", 0, "hold", 1); x.done(); y.done(); o.pace(20); t.ticks(6);
        }
        var s = t.get(() -> r.session(a.player.getUUID()));
        t.log("range: " + (s == null ? "no session" : s.hits + "/" + s.shots));
        t.check(s != null && s.hits > 0, "a real client can hit a moving target");
        film(15.5, 93, -117.6, 15.5, 94.4, -121.5); o.shot(b, "range-board");
        clearHands();
    }

    private void arcade() throws Exception {
        for (int i = 0; i < 3; i++) {
            double z = -142.5 + i * 2; int n = i;
            stand(16.9, 96, z, 18.3, 97.35, z);
            if (i == 0) o.shot(a, "arcade-prompt");
            a.op("mouse", 1, "hold", 2); t.ticks(8);
            Arcade m = t.get(() -> (Arcade) ((com.dontmove.lobby.MachineEntity) t.level().getBlockEntity(new net.minecraft.core.BlockPos(18, 96, -143 + n * 2))).machine());
            t.check(t.get(m::playing), "right click starts cabinet " + (i + 1));
            String[] keys = {"w", "d", "s", "a", "w", "d"};
            for (int k = 0; k < keys.length; k++) { a.op("key", "key.keyboard." + keys[k], "hold", 2); t.ticks(5); if (k == 2) o.shot(a, "arcade-" + (n + 1) + "-play"); }
            o.shot(a, "arcade-" + (n + 1) + "-later");
            if (i == 0) { film(15.4, 98.3, -140.6, 18, 97.2, -142.6); o.shot(b, "arcade-player"); }
            a.op("key", "key.keyboard.space", "hold", 2); t.ticks(5);
            t.check(t.get(m::user) == null, "Space leaves the cabinet");
        }
    }

    private void booth() throws Exception {
        PhotoBooth p = machine(PhotoBooth.class);
        int before = t.get(() -> p.photos().size());
        o.place(b.player, new Vec3(16.6, 96, -130.7), new Vec3(12.5, 97.4, -129.8));
        for (int i = 0; i < 2 && i < o.bots.size(); i++) { Bot x = o.bots.get(i); int n = i; t.run(() -> { DevRound.tp(x.player, 17.2, 96, -129.9 + n * 1.1, 90, 0); x.player.yBodyRot = 90; }); }
        stand(13.8, 96, -129.5, 12.5, 97.1, -129.5);
        o.shot(a, "photobooth-prompt");
        film(12.9, 97.8, -127.6, 16.8, 97, -129.7); // before the click: the countdown is short
        a.op("mouse", 1, "hold", 2); t.ticks(3);
        t.check(t.get(p::countdown) > 0, "right click starts the countdown");
        o.pace(5);
        stand(16.4, 96, -128.4, 12.5, 97.4, -129.5);
        a.op("mouse", 0, "hold", 1); t.ticks(3); a.op("mouse", 0, "hold", 1); // step through two poses
        o.both("photobooth-stage-first-person", "photobooth-countdown");
        t.until(120, "the picture", () -> p.photos().size() > before || p.countdown() == 0);
        o.shot(b, "photobooth-flash"); o.pace(20);
        t.ticks(30);
        t.check(t.get(() -> !p.photos().isEmpty() && p.photos().get(0).size() >= 3), "the picture holds everyone on the stage");
        film(14.4, 98.6, -122.5, 19, 99.2, -122.5); o.shot(b, "photobooth-wall");
    }

    private void strength() throws Exception {
        StrengthBag s = machine(StrengthBag.class);
        clearHands();
        stand(-13.9, 96, -128.5, -15.5, 97.3, -128.5);
        o.shot(a, "strength-prompt");
        film(-13.2, 98.2, -125.9, -15.9, 97.5, -128.8);
        a.op("mouse", 0, "down"); t.ticks(14); o.both("strength-windup-first-person", "strength-windup");
        t.ticks(5); o.pace(6);
        var x = b.go("burst", "strength-hit", "1,2,4,7,12"); a.op("mouse", 0, "up"); x.done(); o.pace(20); t.ticks(20);
        t.check(t.get(s::peak) > 0, "the bag shows a reading");
        t.log("strength reading " + t.get(s::peak));
        film(-14, 98.8, -128.5, -18, 99.7, -128.5); o.shot(b, "strength-board");
    }

    private void mirror() throws Exception {
        o.place(b.player, new Vec3(-11.7, 90, -113), new Vec3(-15, 91.5, -114));
        stand(-12.4, 90, -114.4, -14.5, 91.4, -114.1);
        a.op("settle", 8000); o.shot(a, "mirror-first-person");
        film(-11.6, 91.9, -115.4, -14, 91.3, -114); o.shot(b, "mirror-film");
    }

    private void amenities() throws Exception {
        clearHands();
        stand(-16.1, 90, -109.5, -17.6, 91.3, -109.5); o.shot(a, "vending-prompt");
        a.op("mouse", 1, "hold", 2); t.ticks(34); t.check(held() != null, "the vending machine hands something out"); o.shot(a, "vending-snack");
        a.op("mouse", 0, "hold", 2); t.ticks(6);
        stand(15.9, 90, -114.5, 18.3, 91.6, -114.5); o.shot(a, "microphone-booth");
        stand(13.8, 90, -110.5, 18, 92.3, -110.6); o.shot(a, "results-board");
        film(4.8, 93.4, -119.6, 0, 92.6, -125); o.shot(b, "hologram");
        film(-5.5, 92.4, -108.5, -17.5, 91, -111); o.shot(b, "lounge");
    }

    /** B sprints into A: both should visibly give way. */
    private void push() throws Exception {
        o.place(a.player, new Vec3(1, 90, -134.5), new Vec3(8, 91.6, -134.5)); o.place(b.player, new Vec3(-5.5, 90, -134.5), new Vec3(8, 91.6, -134.5)); t.ticks(10);
        Vec3 from = t.get(() -> a.player.position());
        a.op("view", "back"); a.op("settle", 6000); // the pushed client must keep its own camera, or it would not move itself
        o.pace(8);
        var x = a.go("burst", "push", "10,16,20,23,26,30,36");
        b.op("key", "key.keyboard.left.control", "down"); b.op("key", "key.keyboard.w", "hold", 30); b.op("key", "key.keyboard.left.control", "up");
        x.done(); o.pace(20); t.ticks(10);
        double moved = t.get(() -> a.player.position().distanceTo(from));
        t.log(String.format("pushed %.2f blocks", moved));
        t.check(moved > .3, "sprinting into someone moves them, moved " + moved);
    }

    private void ragdoll() throws Exception {
        o.place(b.player, new Vec3(-5.5, 90, -136), new Vec3(8, 91.6, -136)); t.ticks(8);
        a.op("hud", "off"); a.op("cam", 0, 92.6, -131, 0, 90.4, -136); a.op("settle", 6000);
        new TourFight(o).fall(b, a, "lobby-ragdoll", true);
        t.check(t.get(() -> b.player.getHealth() == b.player.getMaxHealth()), "no damage in the shuttle");
    }

    static void leaderboard(Tour o, String name) throws Exception {
        o.place(o.a.player, new Vec3(13.6, 90, -107.5), new Vec3(15.4, 91, -107.5)); o.t.ticks(10);
        o.shot(o.a, name + "-terminal");
        o.a.op("mouse", 1, "hold", 2); o.t.ticks(12);
        o.t.check(o.a.state("screen").endsWith(".LeaderboardScreen"), "the terminal opens the leaderboard, but the screen is " + o.a.state("screen"));
        o.shot(o.a, name);
        o.a.op("close");
    }
}
