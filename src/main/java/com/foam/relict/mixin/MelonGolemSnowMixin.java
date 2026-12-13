package com.foam.relict.mixin;

import com.foam.relict.earth.MelonGolem;
import com.foam.relict.restoration.BetaContent;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SnowGolem.class)
abstract class MelonGolemSnowMixin {
    @ModifyExpressionValue(method = "aiStep", at = @At(value = "FIELD",
            target = "Lnet/minecraft/world/level/block/Blocks;SNOW:Lnet/minecraft/world/level/block/Block;"))
    private Block relict$useClassicSnow(Block snow) {
        return (Object) this instanceof MelonGolem ? BetaContent.SNOW.get() : snow;
    }
}
