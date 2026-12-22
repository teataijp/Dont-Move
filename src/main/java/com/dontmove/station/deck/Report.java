package com.dontmove.station.deck;

/** Authoring diagnostics for the offline tools. */
public final class Report {
    private Report() {}
    public static java.util.List<String> problems(Deck d) { return d.problems; }
    public static void print(Deck d) {
        System.out.println("vents " + d.vents.size() + " spawns " + d.spawns.size() + " weapons " + d.weapons.size() + " props " + d.props.size() + " tasks " + d.tasks.size() + " hazards " + d.hazards.size());
        d.problems.stream().limit(80).forEach(s -> System.out.println("PROBLEM " + s));
        System.out.println(d.problems.size() + " problems");
    }
}
