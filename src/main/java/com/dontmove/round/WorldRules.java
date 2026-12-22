package com.dontmove.round;

import com.dontmove.api.Services;
import com.dontmove.core.RoundPhase;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.CommandEvent;
import net.neoforged.neoforge.event.ServerChatEvent;
import net.neoforged.neoforge.event.VanillaGameEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.*;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/** Vanilla mechanics that do not exist aboard the station. Ordinary worlds never pass the first check. */
public final class WorldRules {
    public static final Component FULL = Component.translatable("round.dontmove.full");
    /** Everything else, including /me, /msg, /tell, /w, /teammsg, /tm, /say, /tellraw and /execute, is refused to players during play. */
    private static final Set<String> ALLOWED_IN_PLAY = Set.of("voicechat", "kick", "ban", "stop", "save-all", "whitelist");
    /** The dependencies' own debug commands would bypass roles, cooldowns and the single corpse. */
    private static final Set<String> NEVER = Set.of("stalker", "spawnragdoll", "ragdollified");

    private WorldRules() {}

    private static RoundEngine engine() { return RoundModule.ENGINE; }
    /** True while the running server is the station preset. */
    public static boolean active() { return engine().station(); }
    private static boolean here(Player p) { return Services.station.isStation(p.level()); }
    private static boolean server(Player p) { return !p.level().isClientSide && here(p); }

    public static boolean full(PlayerList list, UUID joining) {
        if (!active()) return false;
        int n = 0;
        for (ServerPlayer p : list.getPlayers()) if (!p.getUUID().equals(joining)) n++;
        return n >= RoundEngine.MAX_PLAYERS;
    }

    /** Join, leave, death and advancement lines. */
    public static boolean suppressBroadcast(MinecraftServer s, Component message) {
        return active() && s == engine().server() && message.getContents() instanceof TranslatableContents t
                && (t.getKey().startsWith("multiplayer.player.") || t.getKey().startsWith("death.") || t.getKey().startsWith("chat.type.advancement"));
    }

    public static boolean frozenInventory(ServerPlayer p) { return server(p); }

    static void prepareWorld(MinecraftServer s, ServerLevel level) {
        GameRules r = level.getGameRules();
        for (var key : java.util.List.of(GameRules.RULE_DAYLIGHT, GameRules.RULE_WEATHER_CYCLE, GameRules.RULE_DOMOBSPAWNING, GameRules.RULE_DOFIRETICK, GameRules.RULE_MOBGRIEFING,
                GameRules.RULE_ANNOUNCE_ADVANCEMENTS, GameRules.RULE_SHOWDEATHMESSAGES, GameRules.RULE_NATURAL_REGENERATION, GameRules.RULE_FALL_DAMAGE, GameRules.RULE_DROWNING_DAMAGE,
                GameRules.RULE_DO_PATROL_SPAWNING, GameRules.RULE_DO_TRADER_SPAWNING, GameRules.RULE_DO_WARDEN_SPAWNING, GameRules.RULE_DOINSOMNIA, GameRules.RULE_DOENTITYDROPS))
            r.getRule(key).set(false, s);
        for (var key : java.util.List.of(GameRules.RULE_KEEPINVENTORY, GameRules.RULE_DO_IMMEDIATE_RESPAWN, GameRules.RULE_DISABLE_RAIDS, GameRules.RULE_REDUCEDDEBUGINFO))
            r.getRule(key).set(true, s);
        r.getRule(GameRules.RULE_RANDOMTICKING).set(0, s);
        r.getRule(GameRules.RULE_SPAWN_RADIUS).set(0, s);
        s.setDefaultGameType(GameType.ADVENTURE);
        s.setDifficulty(Difficulty.PEACEFUL, true);
        level.setWeatherParameters(6000, 0, false, false);
        // The deck and the shuttle stay loaded, so loose items and corpses never unload behind a distant player.
        for (int x = -4; x <= 3; x++) for (int z = -4; z <= 3; z++) level.setChunkForced(x, z, true);
        for (int x = -2; x <= 1; x++) for (int z = -10; z <= -5; z++) level.setChunkForced(x, z, true);
    }

    static void upkeep(ServerPlayer p, boolean ghost) {
        if (p.gameMode.getGameModeForPlayer() != GameType.ADVENTURE) p.setGameMode(GameType.ADVENTURE);
        if (p.getHealth() < p.getMaxHealth()) p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(5);
        p.setAirSupply(p.getMaxAirSupply());
        if (p.experienceLevel != 0 || p.experienceProgress != 0) { p.setExperienceLevels(0); p.setExperiencePoints(0); }
        if (ghost && !p.getAbilities().mayfly) ghostAbilities(p);
    }

    static void ghostAbilities(ServerPlayer p) {
        var a = p.getAbilities();
        a.mayfly = true; a.flying = false; a.invulnerable = true; a.mayBuild = false;
        p.onUpdateAbilities();
    }

    static void plainAbilities(ServerPlayer p) {
        var a = p.getAbilities();
        if (!a.mayfly && !a.flying && !a.invulnerable && !a.mayBuild) return;
        a.mayfly = a.flying = a.invulnerable = a.mayBuild = false;
        p.onUpdateAbilities();
    }

    static void register(IEventBus bus) {
        // Vanilla use, attack and pickup. The player module sends its own validated requests instead.
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.RightClickBlock e) -> deny(e, e.getEntity()));
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.RightClickItem e) -> deny(e, e.getEntity()));
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteract e) -> deny(e, e.getEntity()));
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.EntityInteractSpecific e) -> deny(e, e.getEntity()));
        bus.addListener(EventPriority.HIGH, (PlayerInteractEvent.LeftClickBlock e) -> deny(e, e.getEntity()));
        bus.addListener(EventPriority.HIGH, (AttackEntityEvent e) -> deny(e, e.getEntity()));
        bus.addListener((ItemEntityPickupEvent.Pre e) -> { if (server(e.getPlayer())) e.setCanPickup(TriState.FALSE); });
        bus.addListener((BlockEvent.BreakEvent e) -> deny(e, e.getPlayer()));
        bus.addListener((BlockEvent.EntityPlaceEvent e) -> { if (e.getEntity() instanceof Player p) deny(e, p); });
        bus.addListener((PlayerXpEvent.XpChange e) -> { if (e.getAmount() > 0) deny(e, e.getEntity()); });
        bus.addListener((PlayerXpEvent.PickupXp e) -> deny(e, e.getEntity()));
        bus.addListener((FinalizeSpawnEvent e) -> { if (Services.station.isStation(e.getLevel().getLevel())) { e.setSpawnCancelled(true); e.setCanceled(true); } });
        bus.addListener((PlayerEvent.PlayerChangeGameModeEvent e) -> { if (e.getNewGameMode() != GameType.ADVENTURE) deny(e, e.getEntity()); });
        // Real damage goes through HealthService. Vanilla damage can neither hurt nor kill, so no death screen can appear.
        bus.addListener(EventPriority.HIGHEST, (LivingIncomingDamageEvent e) -> { if (e.getEntity() instanceof Player p) deny(e, p); });
        bus.addListener(EventPriority.HIGHEST, (LivingDeathEvent e) -> { if (e.getEntity() instanceof Player p && server(p)) { e.setCanceled(true); ((LivingEntity) p).setHealth(p.getMaxHealth()); } });
        bus.addListener(EventPriority.HIGHEST, (VanillaGameEvent e) -> { if (e.getCause() != null && Ghosts.is(e.getCause())) e.setCanceled(true); });
        bus.addListener((ServerChatEvent e) -> {
            if (!active() || !engine().inPlay()) return;
            e.setCanceled(true);
            refuse(e.getPlayer(), "round.dontmove.no_chat");
        });
        bus.addListener(EventPriority.HIGHEST, WorldRules::command);
    }

    private static void deny(ICancellableEvent e, Player p) { if (server(p)) e.setCanceled(true); }
    private static void refuse(ServerPlayer p, String key) { p.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GRAY), true); }

    private static void command(CommandEvent e) {
        if (!active()) return;
        String root = e.getParseResults().getReader().getString().strip();
        if (root.startsWith("/")) root = root.substring(1);
        root = root.split("\\s", 2)[0].toLowerCase(Locale.ROOT);
        root = root.substring(root.indexOf(':') + 1);
        ServerPlayer p = e.getParseResults().getContext().getSource().getEntity() instanceof ServerPlayer s ? s : null;
        boolean busy = engine().phase() != RoundPhase.LOBBY;
        if (NEVER.contains(root) ? p != null || busy : p != null && busy && !ALLOWED_IN_PLAY.contains(root)) {
            e.setCanceled(true);
            if (p != null) refuse(p, "round.dontmove.no_command");
        }
    }
}
