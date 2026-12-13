package com.foam.relict.mixin;

import com.foam.relict.historical.HistoricalContent;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityType.class)
abstract class HumanNpcSaveMixin {
    @Inject(method = "by(Lnet/minecraft/nbt/CompoundTag;)Ljava/util/Optional;", at = @At("HEAD"), cancellable = true)
    private static void relict$loadTransitionalNpc(CompoundTag tag, CallbackInfoReturnable<Optional<EntityType<?>>> result) {
        // Only the intermediate NPC implementation wrote this integer; Classic Human wrote ClassicHeading.
        if ("relict:human".equals(tag.getString("id")) && tag.contains("HumanProfile", Tag.TAG_INT) && !tag.contains("ClassicHeading")) {
            result.setReturnValue(Optional.of(HistoricalContent.HUMAN_NPC.get()));
        }
    }
}
