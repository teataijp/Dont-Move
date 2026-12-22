package com.dontmove.dev;

import com.dontmove.api.Services;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;

/** Run with LEVEL=minecraft\\:flat tools/server.sh ordinary: a normal world with the mod installed must stay a normal world. */
public final class OrdinaryTests {
    public static void register() {
        DevMod.add("ordinary/untouched", t -> {
            if (t.get(() -> Services.station.isStation(t.level()))) { t.log("skipped: this is the station preset"); return; }
            Bot a = t.bot("Steve"), b = t.bot("Alex");
            t.ticks(80);
            t.run(() -> {
                t.check(a.player.gameMode.getGameModeForPlayer() == GameType.SURVIVAL, "survival stays survival");
                a.player.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 12)); a.player.getInventory().setItem(20, new ItemStack(Items.BREAD, 3)); a.player.getInventory().selected = 5;
                a.player.getFoodData().setFoodLevel(9); a.player.hurt(t.level().damageSources().generic(), 6);
                var stalker = t.server.getCommands().getDispatcher().getRoot().getChild("stalker");
                t.check(stalker != null, "Stalker's own command still exists");
                var pig = EntityType.PIG.create(t.level()); pig.setPos(a.player.position().add(3, 0, 0)); t.check(t.level().addFreshEntity(pig), "mobs may spawn"); pig.hurt(t.level().damageSources().playerAttack(a.player), 3);
                t.check(pig.getHealth() < pig.getMaxHealth(), "vanilla combat works");
                var pos = a.player.blockPosition().below(); t.check(a.player.gameMode.destroyBlock(pos) || t.level().getBlockState(pos).is(Blocks.BEDROCK), "digging works");
            });
            t.ticks(30);
            t.run(() -> {
                t.check(a.player.getHealth() < 20 && a.player.getHealth() > 10, "vanilla damage applies and is not refilled: " + a.player.getHealth());
                t.check(a.player.getInventory().getItem(5).getCount() == 12 && a.player.getInventory().getItem(20).getCount() == 3 && a.player.getInventory().selected == 5, "inventory untouched");
                t.check(a.player.getFoodData().getFoodLevel() <= 9, "hunger untouched");
                t.check(a.received(com.dontmove.round.RoundNet.State.class).stream().allMatch(s -> s.roundId() == 0) , "no round here");
                t.check(((Player) b.player).getMaxHealth() == 20 && !b.player.getAbilities().mayfly, "abilities untouched");
                a.player.kill();
            });
            t.ticks(5);
            t.check(t.get(() -> a.player.isDeadOrDying()), "vanilla death works");
        });
    }
}
