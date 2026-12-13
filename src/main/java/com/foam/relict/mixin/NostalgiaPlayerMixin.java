package com.foam.relict.mixin;

import com.foam.relict.item.Nostalgia;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class NostalgiaPlayerMixin {
    @ModifyExpressionValue(method = "getDigSpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;getDestroySpeed(Lnet/minecraft/world/level/block/state/BlockState;)F"))
    private float relict$nostalgiaDigSpeed(float speed, BlockState target) {
        var player = (Player) (Object) this;
        var tool = player.getMainHandItem();
        return tool.isCorrectToolForDrops(target) ? speed + 3F * Nostalgia.activeLevel(player, tool) : speed;
    }

    @Inject(method = "attack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;getAttackStrengthScale(F)F"))
    private void relict$rememberFullDamage(Entity target, CallbackInfo callback, @Local(ordinal = 0) float base,
            @Local(ordinal = 1) float enchantments, @Share("relict$nostalgiaAttack") LocalRef<float[]> fullDamage) {
        var player = (Player) (Object) this;
        if (Nostalgia.canGuard(player, player.getWeaponItem())) fullDamage.set(new float[] {base, enchantments});
    }

    @Inject(method = "attack", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getType()Lnet/minecraft/world/entity/EntityType;", ordinal = 0))
    private void relict$restoreDamageWithoutChangingCooldown(Entity target, CallbackInfo callback,
            @Local(ordinal = 0) LocalFloatRef base, @Local(ordinal = 1) LocalFloatRef enchantments,
            @Share("relict$nostalgiaAttack") LocalRef<float[]> fullDamage) {
        var full = fullDamage.get();
        if (full != null) {
            base.set(full[0]);
            enchantments.set(full[1]);
        }
    }
}
