package com.dontmove.item.client;

import com.dontmove.item.Gun;
import com.dontmove.item.ItemNet.Act;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;

/** What each visible player's hands are doing, on the client clock. First and third person read the same markers. */
public final class HandAnim {
    private HandAnim() {}
    public static final class State {
        public float fire = -999, empty = -999, swing = -999, hit = -999, use = -999, eat = -999, thrown = -999, inspect = -999, equip = -999;
        public boolean spraying, aiming, charging;
        float aimO, aim, chargeO, charge, sprayO, spray;
        int seen; ItemStack last = ItemStack.EMPTY;
        public PropDef thrownDef;

        public float aim(float pt) { return smooth(Mth.lerp(pt, aimO, aim)); }
        public float charge(float pt) { return smooth(Mth.lerp(pt, chargeO, charge)); }
        public float spray(float pt) { return Mth.lerp(pt, sprayO, spray); }
        void step() {
            aimO = aim; aim = Mth.approach(aim, aiming ? 1 : 0, .22f);
            chargeO = charge; charge = Mth.approach(charge, charging ? 1 : 0, charging ? .07f : .25f);
            sprayO = spray; spray = Mth.approach(spray, spraying ? 1 : 0, .34f);
        }
    }
    /** Everything at rest, for loose objects and icons. */
    static final State IDLE = new State();
    private static final Map<Integer, State> STATES = new HashMap<>();
    private static int clock;

    static float now(float pt) { return clock + pt; }
    static int clock() { return clock; }
    static State of(int id) { return STATES.computeIfAbsent(id, k -> new State()); }
    static float smooth(float t) { t = Mth.clamp(t, 0, 1); return t * t * (3 - 2 * t); }

    static void play(int id, Act act, PropDef def) {
        State s = of(id); float t = clock + partial();
        switch (act) {
            case FIRE -> { s.fire = t; s.inspect = -999; }
            case EMPTY -> s.empty = t;
            case SWING -> { s.swing = t; s.inspect = -999; }
            case HIT -> s.hit = t;
            case USE -> { s.use = t; s.inspect = -999; }
            case EAT -> s.eat = t;
            case EAT_STOP -> s.eat = -999;
            case SPRAY_ON -> s.spraying = true;
            case SPRAY_OFF -> s.spraying = false;
            case AIM_ON -> { s.aiming = true; s.inspect = -999; }
            case AIM_OFF -> s.aiming = false;
            case CHARGE_ON -> { s.charging = true; s.inspect = -999; }
            case CHARGE_OFF -> s.charging = false;
            case THROW -> { s.thrown = t; s.thrownDef = def; s.charging = s.aiming = s.spraying = false; }
            case DROP -> { s.charging = s.aiming = s.spraying = false; }
            case INSPECT -> s.inspect = t;
            case PICKUP -> s.equip = t;
        }
    }

    static float partial() { return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false); }

    static void tick(ClientLevel level) {
        clock++;
        for (Player p : level.players()) {
            State s = of(p.getId()); s.seen = clock; s.step();
            ItemStack h = p.getMainHandItem();
            if (h.getItem() != s.last.getItem()) { // a new object comes up from below; whatever the old one did is over
                s.equip = clock; s.aiming = s.charging = s.spraying = false; s.inspect = s.eat = s.swing = s.fire = s.use = -999;
            }
            s.last = h;
        }
        if (clock % 100 == 0) STATES.values().removeIf(s -> s.seen < clock - 100);
    }

    static void clear() { STATES.clear(); }

    /** Seconds-free helper: 0 outside the window, else progress 0..1. */
    static float window(float t, float start, float len) { float d = t - start; return d < 0 || d >= len ? 0 : d / len; }
    /** Sharp kick that decays. */
    static float kick(float t, float start, float len) { float d = t - start; return d < 0 || d > len ? 0 : (1 - d / len) * (1 - d / len); }

    /** -1 wound up .. +1 struck .. 0 at rest, matching the server's hit frame. */
    static float swing(float t, State s, PropDef d) {
        float a = t - s.swing, w = d.windup, end = d.cooldown;
        if (a < 0 || a >= end) return 0;
        if (a < w * .62f) return -smooth(a / (w * .62f));
        if (a < w + 1) return -1 + 2 * smooth((a - w * .62f) / (w * .38f + 1));
        return 1 - smooth((a - w - 1) / Math.max(1, end - w - 1));
    }

    static Gun gun(ItemStack s) { return s.getItem() instanceof PropItem p ? p.gun : null; }
}
