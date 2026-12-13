package com.foam.relict.mixin;

import com.foam.relict.item.Nostalgia;
import com.foam.relict.world.OldWorldKeys;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EnchantmentHelper.class)
abstract class NostalgiaDamageMixin {
    @ModifyReturnValue(method = "modifyDamage", at = @At("RETURN"))
    private static float relict$nostalgiaWeaponDamage(float damage, ServerLevel level, ItemStack weapon,
                                                      Entity target, DamageSource source, float originalDamage) {
        return level.dimension().equals(OldWorldKeys.OLD_WORLD) && weapon.is(Nostalgia.WEAPONS)
                ? damage + Nostalgia.level(level.registryAccess(), weapon) : damage;
    }
}
