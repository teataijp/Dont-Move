package com.dontmove.api;

/**
 * Cross-module server API. Every field starts as an inert default, so any module runs without the others.
 * Each module replaces its own field in its init(). All methods are server thread only unless stated.
 */
public final class Services {
    private Services() {}
    public static volatile RoundService round = new RoundService() {};
    public static volatile HealthService health = new HealthService() {};
    public static volatile BodyService body = new BodyService() {};
    public static volatile AlienService alien = new AlienService() {};
    public static volatile ItemService items = new ItemService() {};
    public static volatile TaskService tasks = new TaskService() {};
    public static volatile NoiseService noise = new NoiseService() {};
    public static volatile VoiceService voice = new VoiceService() {};
    public static volatile StationService station = new StationService() {};
    public static volatile LobbyService lobby = new LobbyService() {};
}
