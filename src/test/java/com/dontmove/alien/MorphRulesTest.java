package com.dontmove.alien;

import com.dontmove.core.*;

public final class MorphRulesTest {
    static void ok(boolean b, String s) { if (!b) throw new AssertionError(s); }
    public static void main(String[] a) {
        RoundSettings d = RoundSettings.DEFAULT;
        int lock = d.ticks(Setting.INITIAL_LOCK);
        ok(!MorphRules.canMorph(1199, 0, lock), "1199 denied");
        ok(MorphRules.canMorph(1200, 0, lock), "1200 allowed");
        ok(!MorphRules.canMorph(1300, 1301, lock) && MorphRules.canMorph(1301, 1301, lock), "cooldown");
        int done = 1230, stay = done + d.ticks(Setting.MIN_CREATURE), att = 1500 + d.ticks(Setting.ATTACK_LOCK), dmg = 1450 + d.ticks(Setting.DAMAGE_LOCK);
        ok(MorphRules.revertAt(stay, 0, 0) == 1530, "minimum stay");
        ok(!MorphRules.canRevert(1699, stay, att, dmg) && MorphRules.canRevert(1700, stay, att, dmg), "latest lock wins");
        ok(MorphRules.canRevert(1650, stay, 0, dmg), "locks are independent");
    }
}
