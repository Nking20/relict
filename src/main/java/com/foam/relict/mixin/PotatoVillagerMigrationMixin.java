package com.foam.relict.mixin;

import com.foam.relict.potato.PotatoAppearance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Villager.class)
abstract class PotatoVillagerMigrationMixin {
    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void relict$migratePotatoVillager(CompoundTag tag, CallbackInfo callback) {
        if ("relict:potato_villager".equals(tag.getString("id"))) PotatoAppearance.mark((Villager)(Object)this);
    }
}
