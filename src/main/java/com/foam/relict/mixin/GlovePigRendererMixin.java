package com.foam.relict.mixin;

import com.foam.relict.history.utility.HandlingGlove;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
abstract class GlovePigRendererMixin {
    @Inject(method = "isEntityUpsideDown", at = @At("HEAD"), cancellable = true)
    private static void relict$flipCarriedPig(LivingEntity entity, CallbackInfoReturnable<Boolean> result) {
        if (entity instanceof Pig && entity.getVehicle() != null
                && HandlingGlove.isCarriedPassenger(entity.getVehicle(), entity)) {
            result.setReturnValue(true);
        }
    }
}
