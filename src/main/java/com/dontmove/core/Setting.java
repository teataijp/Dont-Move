package com.dontmove.core;

/**
 * Every host-adjustable value: category, unit, range, default. The settings panel, validation and presets are generated
 * from this list. Fixed rules (no reloads, permanent completion, role choice) are deliberately absent.
 */
public enum Setting {
    MAP("Map", "Station", "", 0, 3, 1, 0),
    DURATION("Round", "Round length", "min", 3, 30, 1, 10),
    ALIENS("Round", "Aliens (0 = one per six)", "", 0, 4, 1, 0),
    OBJECTIVES("Objectives", "Shared objectives", "", 1, 16, 1, 4),
    TASK_DIFFICULTY("Objectives", "Task difficulty", "x", 0.5, 2, 0.25, 1),
    INITIAL_LOCK("Transformation", "First transformation after", "s", 0, 300, 5, 60),
    MIN_CREATURE("Transformation", "Minimum time transformed", "s", 0, 60, 1, 15),
    MORPH_COOLDOWN("Transformation", "Transformation cooldown", "s", 0, 180, 5, 45),
    ATTACK_LOCK("Transformation", "No reverting after attacking", "s", 0, 30, 1, 10),
    DAMAGE_LOCK("Transformation", "No reverting after damage", "s", 0, 30, 1, 10),
    ABILITY_COOLDOWN("Abilities", "Ability cooldowns", "x", 0.25, 3, 0.25, 1),
    ALIEN_DAMAGE("Abilities", "Creature damage", "x", 0.25, 3, 0.25, 1),
    LISTEN_COOLDOWN("Abilities", "Listen cooldown", "s", 5, 60, 1, 20),
    DETECTION("Abilities", "Hearing sensitivity", "x", 0.5, 2, 0.1, 1),
    HUMAN_HEALTH("Health", "Human health", "HP", 10, 40, 1, 20),
    CREATURE_HEALTH("Health", "Creature health", "HP", 20, 80, 2, 40),
    REGEN_DELAY("Health", "Regeneration delay", "s", 1, 15, 1, 3),
    SHOTGUN_WEIGHT("Weapons", "Shotgun chance", "%", 0, 100, 5, 45),
    PISTOL_WEIGHT("Weapons", "Desert Eagle chance", "%", 0, 100, 5, 65),
    TASER_WEIGHT("Weapons", "Taser chance", "%", 0, 100, 5, 80),
    HAZARDS("Physics", "Hazard severity", "x", 0, 2, 0.25, 1),
    THROW_FORCE("Physics", "Throwing force", "x", 0.5, 2, 0.1, 1),
    IMPACT_DAMAGE("Physics", "Impact damage", "x", 0, 2, 0.25, 1);

    public final String category, label, unit;
    public final double min, max, step, def;

    Setting(String category, String label, String unit, double min, double max, double step, double def) {
        this.category = category; this.label = label; this.unit = unit;
        this.min = min; this.max = max; this.step = step; this.def = def;
    }

    public double clamp(double v) {
        if (Double.isNaN(v)) return def;
        double c = Math.max(min, Math.min(max, v));
        return Math.max(min, Math.min(max, min + Math.round((c - min) / step) * step));
    }
}
