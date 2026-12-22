package com.dontmove.alien.client;

import com.dontmove.alien.AlienNet.Act;
import com.dontmove.alien.Attack;
import com.dontmove.alien.VentPath;
import com.stalker.client.ClapperAnimatable;
import net.minecraft.world.entity.player.Player;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.constant.DataTickets;
import javax.annotation.Nullable;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/** Chooses Stalker's clips from the real game state on the station. Null means: leave it to Stalker. */
public final class AnimDirector {
    private static RawAnimation loop(String n) { return RawAnimation.begin().thenLoop("animation.clapper." + n); }
    private static RawAnimation once(String n) { return RawAnimation.begin().thenPlay("animation.clapper." + n); }
    private static RawAnimation keep(String n) { return RawAnimation.begin().thenPlayAndHold("animation.clapper." + n); }

    private static final RawAnimation IDLE = loop("idle"), RUN = loop("run"), CRAWL_RUN = loop("crawl_run"), CRAWL = loop("crawl"), LISTEN = loop("listen"),
            LOWER = keep("crawl_transition"), RISE = keep("stand_transition"), JUMP = keep("jump_player"), DROP = keep("drop");
    private static final RawAnimation[] FIDGETS = {once("head_tilt"), once("investigate"), once("finger_twitch"), once("breathe")};
    private static final Map<Act, RawAnimation> ACTS = new EnumMap<>(Map.of(Act.CLAW_RIGHT, once("hit"), Act.CLAW_LEFT, once("hit_left"), Act.LUNGE, once("attack_lunge"),
            Act.GRAB, once("attack_grab"), Act.STAB, once("attack_tail_stab"), Act.SWEEP, once("attack_tail_sweep")));
    private static final Map<Act, RawAnimation> REACTS = new EnumMap<>(Map.of(Act.STAGGER, once("stagger"), Act.HURT, once("hurt"), Act.LAND, once("land"), Act.RECOVER, once("land")));
    private static final Map<Integer, Integer> SEEN = new HashMap<>(), SEEN_REACT = new HashMap<>();

    private AnimDirector() {}

    private static @Nullable AlienView view(AnimationState<ClapperAnimatable> s) {
        return AlienViews.station && s.getData(DataTickets.ENTITY) instanceof Player p ? AlienViews.get(p.getUUID()) : null;
    }

    private static PlayState play(AnimationState<ClapperAnimatable> s, RawAnimation a, double speed) {
        s.getController().setAnimationSpeed(speed);
        return s.setAndContinue(a);
    }

    public static @Nullable PlayState move(AnimationState<ClapperAnimatable> s) {
        AlienView v = view(s);
        if (v == null) return null;
        Player p = (Player) s.getData(DataTickets.ENTITY);
        if (v.path != null) return play(s, v.path.gripping(v.pathTick) ? IDLE : v.path.kind() == VentPath.Kind.ENTER ? JUMP : DROP, 1);
        if (v.transition() || v.tail >= 0) return play(s, IDLE, 1);
        if (v.listening) return play(s, LISTEN, 1);
        double speed = v.speed * 20;
        // each branch has one fixed rate: GeckoLib scales total elapsed time, so a varying rate would stutter
        if (v.low) return speed > 0.4 ? play(s, CRAWL, v.surface != null && speed > 6 ? 3.8 : 2.8) : play(s, LOWER, v.surface != null ? 2 : 1.2);
        if (!p.onGround() && !(p.level().getBlockState(p.blockPosition().below()).isSolid() && v.speed < 0.05)) return play(s, p.fallDistance > 4 ? DROP : JUMP, 1);
        if (speed > 0.4) return speed > 6.3 ? play(s, CRAWL_RUN, 1.3) : play(s, RUN, 1);
        return v.lowChanged < 14 ? play(s, RISE, 1.2) : play(s, IDLE, 1);
    }

    /** Small idle business. The listening clip is never used here, because it would look like the real ability. */
    public static @Nullable PlayState fidget(AnimationState<ClapperAnimatable> s) {
        AlienView v = view(s);
        if (v == null) return null;
        AnimationController<ClapperAnimatable> c = s.getController();
        Player p = (Player) s.getData(DataTickets.ENTITY);
        boolean still = v.form == com.dontmove.core.Form.CREATURE && v.speed < 0.005 && !v.low && !v.listening && v.actTick > 30 && v.path == null && v.tail < 0 && v.holding == null;
        if (!still) return PlayState.STOP;
        if (c.getCurrentRawAnimation() != null && !c.hasAnimationFinished()) return PlayState.CONTINUE;
        int beat = p.tickCount / 170, roll = Math.floorMod(beat * 31 + p.getId() * 17, 11);
        if (p.tickCount % 170 > 2 || roll > 7) return PlayState.STOP;
        c.forceAnimationReset();
        c.setAnimation(FIDGETS[roll % FIDGETS.length]);
        return PlayState.CONTINUE;
    }

    public static @Nullable PlayState action(AnimationState<ClapperAnimatable> s) { return oneShot(s, ACTS, SEEN); }
    public static @Nullable PlayState react(AnimationState<ClapperAnimatable> s) { return oneShot(s, REACTS, SEEN_REACT); }

    private static @Nullable PlayState oneShot(AnimationState<ClapperAnimatable> s, Map<Act, RawAnimation> clips, Map<Integer, Integer> seen) {
        AlienView v = view(s);
        if (v == null) return null;
        AnimationController<ClapperAnimatable> c = s.getController();
        int id = ((Player) s.getData(DataTickets.ENTITY)).getId();
        RawAnimation a = v.act == null || v.actTick > 24 ? null : clips.get(v.act);
        if (a == null) { if (v.act == null) return PlayState.STOP; }
        else if (seen.getOrDefault(id, -1) != v.actSerial) {
            seen.put(id, v.actSerial);
            c.forceAnimationReset();
            c.setAnimationSpeed(v.act == Act.CLAW_LEFT || v.act == Act.CLAW_RIGHT ? Attack.CLAW.clipSpeed : v.act == Act.GRAB ? Attack.GRAB.clipSpeed : 1);
            c.setAnimation(a);
            return PlayState.CONTINUE;
        }
        return a != null && c.getCurrentRawAnimation() != null && !c.hasAnimationFinished() ? PlayState.CONTINUE : PlayState.STOP;
    }

    static void clear() { SEEN.clear(); SEEN_REACT.clear(); }
}
