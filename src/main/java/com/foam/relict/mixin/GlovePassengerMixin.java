package com.foam.relict.mixin;

import com.foam.relict.history.utility.HandlingGlove;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class GlovePassengerMixin {
    @Inject(method = "getPassengerRidingPosition", at = @At("HEAD"), cancellable = true)
    private void relict$holdAbovePlayer(Entity passenger, CallbackInfoReturnable<Vec3> result) {
        Entity carrier = (Entity)(Object)this;
        if (HandlingGlove.isCarriedPassenger(carrier, passenger)) {
            result.setReturnValue(HandlingGlove.carryPosition(carrier));
        }
    }

    @Inject(method = "shouldBeSaved", at = @At("RETURN"), cancellable = true)
    private void relict$allowCarriedMobInChunkSave(CallbackInfoReturnable<Boolean> result) {
        Entity mob = (Entity)(Object)this;
        if (!result.getReturnValue() && !mob.isRemoved() && mob.getVehicle() instanceof ServerPlayer player
                && HandlingGlove.isCarriedPassenger(player, mob)) {
            result.setReturnValue(true);
        }
    }

    @Inject(method = "save", at = @At("HEAD"), cancellable = true)
    private void relict$saveCarriedMobAsIndependentEntity(CompoundTag tag, CallbackInfoReturnable<Boolean> result) {
        Entity mob = (Entity)(Object)this;
        if (mob.getVehicle() instanceof ServerPlayer player && HandlingGlove.isCarriedPassenger(player, mob)) {
            result.setReturnValue(mob.saveAsPassenger(tag));
        }
    }
}
