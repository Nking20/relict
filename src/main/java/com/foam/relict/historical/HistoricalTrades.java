package com.foam.relict.historical;

import com.foam.relict.ecology.EcologyContent;
import com.foam.relict.registry.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import java.util.UUID;

/** Small direct barter, separate from villagers and from a human's carried possessions. */
public final class HistoricalTrades {
    private static final int HUMAN_DUST_CHANCE = 5;

    private HistoricalTrades() {}
    public static ItemStack cropReward(RandomSource random) {
        var crops=java.util.List.of(ModItems.WHEAT_SEEDS.get(),ModItems.WHEAT.get(),ModItems.CARROT.get(),ModItems.POTATO.get());
        return new ItemStack(crops.get(random.nextInt(crops.size())),4+random.nextInt(7));
    }

    public static ItemStack barterReward(RandomSource random) {
        if (random.nextInt(100) < HUMAN_DUST_CHANCE) {
            return new ItemStack(EcologyContent.DUST.get(), 4 + random.nextInt(5));
        }
        return cropReward(random);
    }

    static void finishBarter(HistoricalMobs.Human human, ServerLevel level, UUID customer) {
        var player = level.getPlayerByUUID(customer);
        var item = human.spawnAtLocation(barterReward(human.getRandom()), 1);
        human.playSound(HistoricalContent.HUMAN_TRADE.get(), .55F, 1.0F);
        if (item != null && player != null && player.distanceToSqr(human) <= 100) {
            var direction = player.getEyePosition().subtract(item.position()).normalize();
            item.setDeltaMovement(direction.scale(0.3).add(0, 0.2, 0));
            item.setTarget(player.getUUID());
        }
    }
}
