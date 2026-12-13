package com.foam.relict.mixin;

import com.foam.relict.world.OldSky;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
abstract class BlueMoonMixin {
    @Shadow private ClientLevel level;
    @Inject(method="renderSky", at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getMoonPhase()I"))
    private void relict$moon(CallbackInfo ci) {
        if (OldSky.blue(level)) RenderSystem.setShaderColor(.48F,.76F,1F,RenderSystem.getShaderColor()[3]);
    }
    @Inject(method="renderSky", at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getStarBrightness(F)F"))
    private void relict$resetMoon(CallbackInfo ci) {
        if (OldSky.blue(level)) RenderSystem.setShaderColor(1,1,1,RenderSystem.getShaderColor()[3]);
    }
}
