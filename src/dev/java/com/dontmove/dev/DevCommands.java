package com.dontmove.dev;

import com.dontmove.api.Hit;
import com.dontmove.api.Participant;
import com.dontmove.api.Services;
import com.dontmove.api.StationService;
import com.dontmove.core.DamageKind;
import com.dontmove.core.RagdollCause;
import com.dontmove.core.Role;
import com.dontmove.core.Room;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** /dmdev, only registered with -Ddontmove.dev=true. For manual sessions on a private test server. */
final class DevCommands {
    private DevCommands() {}

    /** The round module refuses every player command during play. This one exists only in the developer jar, so it stays usable. */
    static void allow(net.neoforged.neoforge.event.CommandEvent e) {
        if (e.isCanceled() && e.getParseResults().getReader().getString().matches("/?dmdev( .*)?")) e.setCanceled(false);
    }

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(literal("dmdev").requires(s -> Boolean.getBoolean("dontmove.dev"))
            .then(literal("status").executes(c -> { say(c.getSource(), status()); return 1; }))
            .then(literal("start").executes(c -> start(c.getSource(), null))
                .then(argument("aliens", EntityArgument.players()).executes(c -> { var s = new HashSet<UUID>(); for (var p : EntityArgument.getPlayers(c, "aliens")) s.add(p.getUUID()); return start(c.getSource(), s); })))
            .then(literal("bots").then(argument("count", IntegerArgumentType.integer(0, 11)).executes(c -> {
                int n = IntegerArgumentType.getInteger(c, "count");
                for (Bot b : List.copyOf(DevMod.BOTS)) b.disconnect();
                for (int i = 0; i < n; i++) Bot.join(c.getSource().getServer(), "Bot" + i);
                return n; })))
            .then(literal("tp").then(argument("anchor", StringArgumentType.greedyString()).suggests((c, b) -> { anchors().forEach(a -> b.suggest(a.name())); for (Room r : Room.values()) b.suggest(r.name()); return b.buildFuture(); }).executes(c -> {
                String n = StringArgumentType.getString(c, "anchor"); ServerPlayer p = c.getSource().getPlayerOrException();
                for (var a : anchors()) if (a.name().equals(n)) { DevRound.tp(p, a.pos().x, a.pos().y, a.pos().z, a.yaw(), 0); return 1; }
                for (Room r : Room.values()) if (r.name().equalsIgnoreCase(n)) { double q = r == Room.ATRIUM ? 9 : 36; DevRound.tp(p, Wheel.x(r, q, 0), 64, Wheel.z(r, q, 0), (float) Wheel.bearing(r) + 180, 0); return 1; }
                say(c.getSource(), "Unknown anchor " + n); return 0; })))
            .then(literal("give").then(argument("item", StringArgumentType.word()).executes(c -> {
                ItemStack s = Services.items.stack(StringArgumentType.getString(c, "item")); ServerPlayer p = c.getSource().getPlayerOrException();
                if (s.isEmpty()) { say(c.getSource(), "Unknown item"); return 0; }
                DevRound.give(p, p.getInventory().selected & 1, s); return 1; })))
            .then(literal("hurt").then(argument("target", EntityArgument.player()).then(argument("hp", FloatArgumentType.floatArg(0)).executes(c ->
                Services.health.hurt(EntityArgument.getPlayer(c, "target"), Hit.of(FloatArgumentType.getFloat(c, "hp"), DamageKind.DEV, null)) ? 1 : 0))))
            .then(literal("ragdoll").then(argument("target", EntityArgument.player()).executes(c -> { ServerPlayer p = EntityArgument.getPlayer(c, "target");
                return Services.body.ragdoll(p, RagdollCause.IMPACT, p.getLookAngle().scale(.8).add(0, .3, 0), 0, null) ? 1 : 0; })))
            .then(literal("revert").then(argument("target", EntityArgument.player()).executes(c -> { Services.alien.forceRevert(EntityArgument.getPlayer(c, "target")); return 1; })))
            .then(literal("complete").executes(c -> { DevRound.completeObjectives(living(Role.CITIZEN)); return 1; }))
            .then(literal("end").then(literal("citizens").executes(c -> { DevRound.killRole(c.getSource().getServer(), Role.ALIEN, null); return 1; }))
                .then(literal("aliens").executes(c -> { DevRound.killRole(c.getSource().getServer(), Role.CITIZEN, null); return 1; })))
            .then(literal("skip").then(argument("seconds", IntegerArgumentType.integer(1, 1800)).executes(c -> {
                c.getSource().getServer().tickRateManager().requestGameToSprint(IntegerArgumentType.getInteger(c, "seconds") * 20); return 1; }))));
    }

    private static int start(CommandSourceStack s, HashSet<UUID> aliens) {
        String err = DevRound.start(s.getServer(), s.getEntity() == null ? null : s.getEntity().getUUID(), aliens);
        say(s, err == null ? "Round started" : err); return err == null ? 1 : 0;
    }

    static List<UUID> living(Role role) {
        List<UUID> out = new ArrayList<>();
        for (Participant p : Services.round.participants()) if (p.alive && p.role == role) out.add(p.uuid);
        return out;
    }

    static List<StationService.Anchor> anchors() {
        List<StationService.Anchor> out = new ArrayList<>(Services.station.spawnAnchors());
        out.addAll(Services.station.lobbyAnchors()); out.addAll(Services.station.taskAnchors());
        out.addAll(Services.station.weaponAnchors()); out.addAll(Services.station.propAnchors());
        return out;
    }

    static String status() {
        StringBuilder b = new StringBuilder("phase " + Services.round.phase() + " round " + Services.round.roundId() + " tick " + Services.round.activeTicks()
                + " left " + Services.round.remainingTicks() + " tasks " + Services.tasks.completed() + "/" + Services.tasks.total());
        for (Participant p : Services.round.participants()) b.append("\n ").append(p.name).append(' ').append(p.role).append(' ').append(p.form).append(p.alive ? " alive " : " dead ")
                .append(p.health.hp(false)).append('/').append(p.health.hp(true)).append(' ').append(p.locomotion);
        return b.toString();
    }

    private static void say(CommandSourceStack s, String t) { s.sendSuccess(() -> Component.literal(t), false); }
}
