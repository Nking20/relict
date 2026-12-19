package com.foam.relict.mixin;

import com.foam.relict.world.EternalNight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LevelRenderer.class)
abstract class EternalNightSkyMixin {
    private static boolean relict$localNight(ClientLevel level) {
        return EternalNight.inside(level, Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
    }

    @Redirect(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getSkyColor(Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"))
    private net.minecraft.world.phys.Vec3 relict$nightColor(ClientLevel level,net.minecraft.world.phys.Vec3 pos,float partial) {
        return relict$localNight(level)?new net.minecraft.world.phys.Vec3(.016,.022,.05):level.getSkyColor(pos,partial);
    }

    @Redirect(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"),require=0)
    private float relict$nightTime(ClientLevel level,float partial) {
        return relict$localNight(level)?.5F:level.getTimeOfDay(partial);
    }
    @Redirect(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getSunAngle(F)F"),require=0)
    private float relict$nightAngle(ClientLevel level,float partial) {
        return relict$localNight(level)?(float)Math.PI:level.getSunAngle(partial);
    }
    @Redirect(method="renderSky",at=@At(value="INVOKE",target="Lnet/minecraft/client/multiplayer/ClientLevel;getStarBrightness(F)F"),require=0)
    private float relict$stars(ClientLevel level,float partial) {
        return relict$localNight(level)?1F:level.getStarBrightness(partial);
    }
}
