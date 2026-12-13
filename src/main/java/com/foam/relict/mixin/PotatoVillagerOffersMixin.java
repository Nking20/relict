package com.foam.relict.mixin;

import com.foam.relict.potato.PotatoVillagerTrades;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractVillager.class)
abstract class PotatoVillagerOffersMixin {
    @Inject(method = "getOffers", at = @At("RETURN"))
    private void relict$adaptPotatoOffers(CallbackInfoReturnable<MerchantOffers> result) {
        if ((Object)this instanceof Villager villager) PotatoVillagerTrades.adapt(villager, result.getReturnValue());
    }
}
