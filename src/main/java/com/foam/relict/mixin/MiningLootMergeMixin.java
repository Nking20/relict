package com.foam.relict.mixin;

import com.foam.relict.addition.MiningTnt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A merged stack must keep the mining protection regardless of which entity wins. */
@Mixin(ItemEntity.class)
public abstract class MiningLootMergeMixin {
    @Inject(method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At("HEAD"))
    private static void relict$inheritMiningProtection(ItemEntity destination, ItemStack destinationStack,
                                                      ItemEntity source, ItemStack sourceStack, CallbackInfo info) {
        MiningTnt.inheritProtection(destination, source);
    }
}
