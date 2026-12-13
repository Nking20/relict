package com.foam.relict.mixin;

import com.foam.relict.item.Nostalgia;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
abstract class NostalgiaItemStackMixin {
    @Inject(method = "getUseDuration", at = @At("HEAD"), cancellable = true)
    private void relict$nostalgiaGuardDuration(LivingEntity entity, CallbackInfoReturnable<Integer> callback) {
        if (Nostalgia.canGuard(entity, (ItemStack) (Object) this)) callback.setReturnValue(Nostalgia.GUARD_DURATION);
    }
}
