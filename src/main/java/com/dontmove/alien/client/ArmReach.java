package com.dontmove.alien.client;

import com.dontmove.alien.mixin.BoneMathAccess;
import net.minecraft.util.Mth;
import software.bernie.geckolib.cache.object.GeoBone;

/** Two-bone reach in model units: puts the middle of the palm on a point, elbow out and down. */
public final class ArmReach {
    /** Palm centre below the hand joint, model units. */
    public static final double PALM = 3;
    private ArmReach() {}

    public static void solve(GeoBone upper, GeoBone elbow, GeoBone fore, GeoBone wrist, GeoBone hand, double[] to) {
        float sx = upper.getPivotX(), sy = upper.getPivotY(), sz = upper.getPivotZ();
        double[] a = {fore.getPivotX() - sx, fore.getPivotY() - sy, fore.getPivotZ() - sz};
        double[] b = {hand.getPivotX() - fore.getPivotX(), hand.getPivotY() - PALM - fore.getPivotY(), hand.getPivotZ() - fore.getPivotZ()};
        double[] parent = BoneMathAccess.boneMatrix(upper.getParent()), root = BoneMathAccess.rot3(parent);
        double[] from = at(parent, sx, sy, sz), d = {to[0] - from[0], to[1] - from[1], to[2] - from[2]};
        double la = len(a), lb = len(b), l = Mth.clamp(len(d), Math.abs(la - lb) + 0.5, (la + lb) * 0.985);
        double[] u = unit(d), pole = {Math.signum(sx), -0.8, 0.35};
        double along = pole[0] * u[0] + pole[1] * u[1] + pole[2] * u[2];
        double[] k = unit(new double[]{pole[0] - u[0] * along, pole[1] - u[1] * along, pole[2] - u[2] * along});
        double cos = Mth.clamp((la * la + l * l - lb * lb) / (2 * la * l), -1, 1), sin = Math.sqrt(1 - cos * cos);
        double[] e1 = {u[0] * cos + k[0] * sin, u[1] * cos + k[1] * sin, u[2] * cos + k[2] * sin};
        double[] e2 = unit(new double[]{u[0] * l - e1[0] * la, u[1] * l - e1[1] * la, u[2] * l - e1[2] * la});
        double[] r1 = BoneMathAccess.rotationBetween(unit(a), e1), r2 = BoneMathAccess.rotationBetween(unit(b), e2);
        for (GeoBone x : new GeoBone[]{upper, elbow, fore, wrist, hand}) { x.updatePosition(0, 0, 0); x.updateRotation(0, 0, 0); }
        BoneMathAccess.setRotation(upper, BoneMathAccess.mul3(BoneMathAccess.transpose3(root), r1));
        BoneMathAccess.setRotation(fore, BoneMathAccess.mul3(BoneMathAccess.transpose3(r1), r2));
    }

    public static double[] at(double[] m, double x, double y, double z) {
        return new double[]{m[0] * x + m[1] * y + m[2] * z + m[3], m[4] * x + m[5] * y + m[6] * z + m[7], m[8] * x + m[9] * y + m[10] * z + m[11]};
    }
    private static double len(double[] v) { return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]); }
    private static double[] unit(double[] v) { double n = len(v); return n < 1e-9 ? new double[]{0, -1, 0} : new double[]{v[0] / n, v[1] / n, v[2] / n}; }
}
