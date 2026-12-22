package com.dontmove.item;

import java.util.random.RandomGenerator;

/** Firearm tuning table (section 05). Pure. */
public enum Gun {
    SHOTGUN("shotgun", 12, 2, 25, 10, 35, 4.2, 3.0, new int[]{55, 30, 12, 3}),
    DESERT_EAGLE("desert_eagle", 1, 11, 11, 35, 100, 1.4, .12, new int[]{35, 28, 18, 10, 5, 3, 1}),
    TASER("taser", 1, 0, 40, 12, 18, 1.2, .3, new int[]{65, 28, 7});

    public final String id;
    /** hp is per pellet; cadence in ticks; effective and cutoff in blocks; spreads are cone half angles in degrees. */
    public final int pellets, cadence;
    public final double hp, effective, cutoff, hipSpread, aimSpread;
    private final int[] odds;

    Gun(String id, int pellets, double hp, int cadence, double effective, double cutoff, double hipSpread, double aimSpread, int[] odds) {
        this.id = id; this.pellets = pellets; this.hp = hp; this.cadence = cadence; this.effective = effective; this.cutoff = cutoff;
        this.hipSpread = hipSpread; this.aimSpread = aimSpread; this.odds = odds;
    }

    public static Gun of(String id) { for (Gun g : values()) if (g.id.equals(id)) return g; return null; }

    /** Percent chance of starting with exactly n rounds. */
    public int odds(int n) { return n >= 1 && n <= odds.length ? odds[n - 1] : 0; }
    public int maxAmmo() { return odds.length; }

    /** The one and only ammunition roll for a gun. */
    public int rollAmmo(RandomGenerator r) {
        int v = r.nextInt(100);
        for (int i = 0; i < odds.length; i++) if ((v -= odds[i]) < 0) return i + 1;
        return 1;
    }

    /** Full damage to the effective range, then a straight line to a quarter at the cutoff, nothing beyond. */
    public double falloff(double dist) {
        return dist <= effective ? 1 : dist > cutoff ? 0 : 1 - .75 * (dist - effective) / (cutoff - effective);
    }

    /** Which guns appear this round: independent chances in percent, and exactly one weighted pick when none roll. */
    public static boolean[] rollSpawns(RandomGenerator r, double shotgun, double pistol, double taser) {
        double[] c = {shotgun, pistol, taser};
        boolean[] out = new boolean[3];
        boolean any = false;
        for (int i = 0; i < 3; i++) any |= out[i] = r.nextDouble() * 100 < c[i];
        if (!any) {
            double sum = c[0] + c[1] + c[2], v = r.nextDouble() * (sum > 0 ? sum : 3);
            int pick = 2;
            for (int i = 0; i < 3; i++) if ((v -= sum > 0 ? c[i] : 1) < 0) { pick = i; break; }
            out[pick] = true;
        }
        return out;
    }
}
