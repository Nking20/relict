package com.foam.relict.mixin;

import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Boat.class)
public interface BoatSubmersionAccessor {
    @Accessor("outOfControlTicks")
    void relict$setOutOfControlTicks(float ticks);
}
