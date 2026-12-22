package com.dontmove.item.client;

import com.dontmove.client.ClientState;
import com.dontmove.client.Poses;
import com.dontmove.core.Form;
import com.dontmove.item.Gun;
import com.dontmove.item.PropDef;
import com.dontmove.item.PropItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/** Third-person arms: hold, aim, recoil, pump, swing, throw, eat, inspect. Same timing as the first-person hands. */
final class HoldPose implements Poses.Layer {
    @Override public int order() { return 110; }

    @Override public void apply(AbstractClientPlayer p, HumanoidModel<?> m, float pt) {
        if (!ItemClient.station() || ClientState.form(p.getUUID()) != Form.HUMAN || ClientState.bodies.containsKey(p.getUUID()) || ClientState.captures.containsKey(p.getUUID())) return;
        HandAnim.State s = HandAnim.of(p.getId()); float t = HandAnim.now(pt);
        ItemStack held = p.getMainHandItem(); PropDef d = PropItem.def(held);
        boolean right = p.getMainArm() == HumanoidArm.RIGHT; float side = right ? 1 : -1;
        ModelPart main = right ? m.rightArm : m.leftArm, off = right ? m.leftArm : m.rightArm;
        float thrown = t - s.thrown;
        if (thrown >= 0 && thrown < 9) { // release and follow through
            float k = thrown < 2 ? thrown / 2 : 1 - (thrown - 2) / 7;
            main.xRot = Mth.lerp(k, main.xRot, thrown < 2 ? -2.2f + thrown * .5f : -1.2f); main.yRot = -.25f * side * k; m.body.yRot += .22f * side * k;
            return;
        }
        if (d == null) return;
        float look = m.head.xRot, turn = m.head.yRot, walk = main.xRot * .22f, up = HandAnim.smooth((t - s.equip) / 6);
        float rest = -d.arm * Mth.DEG_TO_RAD;
        Gun gun = HandAnim.gun(held);
        if (gun != null || d.style.equals("pistol")) {
            float aim = s.aim(pt), low = (1 - aim) * .28f, k = HandAnim.kick(t, s.fire, 8) * (gun == Gun.TASER ? .1f : gun == null ? .05f : .42f), pump = gun == Gun.SHOTGUN ? PartRenderer.pump(s, t) : 0;
            main.xRot = -Mth.HALF_PI + look + low - k; main.yRot = (-.12f * side + turn); main.zRot = 0;
            off.xRot = -Mth.HALF_PI + look + low - k + pump * .16f; off.yRot = (gun == Gun.SHOTGUN ? .46f : .56f) * side + turn; off.zRot = 0;
            m.head.zRot += aim * .10f * side;
        } else {
            boolean two = d.left != null;
            main.xRot = rest + (two ? 0 : walk) + (d.arm > 40 ? look * .35f : 0); main.yRot = two ? -.22f * side : -.06f * side; main.zRot = 0;
            if (two) { off.xRot = main.xRot; off.yRot = .22f * side; off.zRot = 0; }
        }
        float swing = HandAnim.swing(t, s, d);
        if (swing != 0) {
            float b = Math.max(0, -swing), h = Math.max(0, swing);
            boolean stab = d.tip != null;
            main.xRot += stab ? b * .5f - h * .75f : -b * 1.35f + h * .55f; main.yRot += side * (b * .3f - h * .45f);
            if (d.left != null) off.xRot += stab ? b * .4f - h * .6f : -b * 1.1f + h * .4f;
            m.body.yRot += side * (b * .22f - h * .28f);
        }
        float c = s.charge(pt);
        if (c > 0) { main.xRot = Mth.lerp(c, main.xRot, d.mass > 5 ? -2.5f : -2.75f); main.yRot = Mth.lerp(c, main.yRot, .22f * side); if (d.left != null || d.mass > 5) { off.xRot = Mth.lerp(c, off.xRot, d.mass > 5 ? -2.5f : -1.2f); off.yRot = Mth.lerp(c, off.yRot, .2f * side); } m.body.yRot += .2f * side * c; }
        float eat = t - s.eat;
        if (eat >= 0 && eat < 28) { float w = HandAnim.smooth(Math.min(eat / 5, (28 - eat) / 4)); main.xRot = Mth.lerp(w, main.xRot, -1.95f + look * .4f + Mth.sin(eat * .95f) * .09f); main.yRot = Mth.lerp(w, main.yRot, -.55f * side); m.head.xRot += w * (d.use.equals("soda") ? -.35f : .08f); }
        float in = t - s.inspect;
        if (in >= 0 && in < 56) { float w = HandAnim.smooth(Math.min(in / 9, (56 - in) / 9)); main.xRot = Mth.lerp(w, main.xRot, -1.3f); main.yRot = Mth.lerp(w, main.yRot, side * (-.42f + Mth.sin(in * .13f) * .22f)); main.zRot = w * Mth.sin(in * .1f) * .25f * side; m.head.xRot = Mth.lerp(w, m.head.xRot, .32f); }
        float use = HandAnim.kick(t, s.use, 7);
        if (use > 0) main.xRot -= use * (d.use.equals("cone") || d.use.endsWith("horn") ? .75f : d.use.equals("dribble") ? -.5f : .28f);
        if (d.use.equals("soda") && use > 0) main.xRot += Mth.sin((t - s.use) * 2.6f) * .22f * use;
        float spray = s.spray(pt); if (spray > 0) { main.xRot = Mth.lerp(spray, main.xRot, -1.1f + look); off.xRot = Mth.lerp(spray, off.xRot, -1.35f + look); off.yRot = Mth.lerp(spray, off.yRot, .35f * side); }
        if (up < 1) main.xRot = Mth.lerp(up, main.xRot * .25f, main.xRot);
    }
}
