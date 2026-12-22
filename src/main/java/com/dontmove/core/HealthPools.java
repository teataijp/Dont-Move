package com.dontmove.core;

/**
 * Two independent pools with a shared regeneration delay (section 02). Fixed point: 1 HP = 1000 units, so the
 * documented 10 percent per second is exact at 20 ticks per second.
 */
public final class HealthPools {
    public static final int UNIT = 1000;
    private final int maxHuman, maxCreature, delayTicks;
    private int human, creature, sinceDamage;

    public HealthPools(double maxHuman, double maxCreature, int delayTicks) {
        this.maxHuman = (int) Math.round(maxHuman * UNIT);
        this.maxCreature = (int) Math.round(maxCreature * UNIT);
        this.delayTicks = delayTicks;
        this.human = this.maxHuman; this.creature = this.maxCreature; this.sinceDamage = delayTicks;
    }

    /** Damages only the active pool. Returns true when that pool reaches zero. */
    public boolean damage(boolean creaturePool, double hp) {
        if (hp <= 0 || dead()) return dead();
        int u = (int) Math.round(hp * UNIT);
        if (creaturePool) creature = Math.max(0, creature - u); else human = Math.max(0, human - u);
        sinceDamage = 0;
        return dead();
    }

    /** One server tick. The first healing lands on the tick after the full undamaged delay. */
    public void tick() {
        if (dead()) return;
        if (sinceDamage < delayTicks) { sinceDamage++; return; }
        human = Math.min(maxHuman, human + maxHuman / 200);
        creature = Math.min(maxCreature, creature + maxCreature / 200);
    }

    public boolean dead() { return human <= 0 || creature <= 0; }
    public double hp(boolean creaturePool) { return (creaturePool ? creature : human) / (double) UNIT; }
    public double max(boolean creaturePool) { return (creaturePool ? maxCreature : maxHuman) / (double) UNIT; }
    public int ticksSinceDamage() { return sinceDamage; }
}
