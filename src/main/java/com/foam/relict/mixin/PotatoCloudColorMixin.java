package com.foam.relict.mixin;

import com.foam.relict.client.OldWorldFogEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
abstract class PotatoCloudColorMixin {
    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void relict$colorPotatoClouds(float partialTick, CallbackInfoReturnable<Vec3> result) {
        var client = Minecraft.getInstance();
        float blend = OldWorldFogEvents.potatoBlend((ClientLevel)(Object)this, client.gameRenderer.getMainCamera());
        if (blend > 0) {
            var color = result.getReturnValue();
            result.setReturnValue(color.lerp(color.multiply(221 / 255.0, 1, 170 / 255.0), blend));
        }
    }
}
