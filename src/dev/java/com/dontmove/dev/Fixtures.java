package com.dontmove.dev;

/** Calls every module's fixture class. Each module owns one file named (Module)Tests. */
final class Fixtures {
    private Fixtures() {}
    static void registerAll() {
        SmokeTests.register();
        Tour.register();
        for (String c : new String[]{"RoundTests", "PlayerTests", "BodyTests", "AlienTests", "ItemTests", "StationTests", "TaskTests", "AudioTests", "LobbyTests", "ScenarioTests", "OrdinaryTests", "ReviewTests", "ComplianceTests"}) {
            try { Class.forName("com.dontmove.dev." + c).getMethod("register").invoke(null); }
            catch (ClassNotFoundException ignored) {}
            catch (ReflectiveOperationException e) { throw new RuntimeException(c, e); }
        }
    }
}
