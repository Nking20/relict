package com.foam.relict.potato;

import com.foam.relict.registry.ModItems;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

public final class PotatoVillagerTrades {
    private PotatoVillagerTrades() {}

    public static void adapt(Villager villager, MerchantOffers offers) {
        if (villager.level().isClientSide || !PotatoAppearance.isMarked(villager)) return;
        for (int i = 0; i < offers.size(); i++) {
            var original = offers.get(i);
            var first = original.getItemCostA();
            var second = original.getItemCostB();
            boolean firstEmerald = first.itemStack().is(Items.EMERALD);
            boolean secondEmerald = second.filter(cost -> cost.itemStack().is(Items.EMERALD)).isPresent();
            boolean resultEmerald = original.getResult().is(Items.EMERALD);
            if (!firstEmerald && !secondEmerald && !resultEmerald) continue;

            var price = firstEmerald ? amber(first) : first;
            var extra = secondEmerald ? second.map(PotatoVillagerTrades::amber) : second;
            var result = resultEmerald ? new ItemStack(ModItems.POISONOUS_POTATO.get(), original.getResult().getCount()) : original.getResult().copy();
            var adapted = new MerchantOffer(price, extra, result, original.getUses(), original.getMaxUses(),
                    original.getXp(), original.getPriceMultiplier(), original.getDemand());
            adapted.setSpecialPriceDiff(original.getSpecialPriceDiff());
            offers.set(i, adapted);
        }
    }

    private static ItemCost amber(ItemCost original) {
        return new ItemCost(PotatoMaterials.AMBER.get(), original.count());
    }
}
