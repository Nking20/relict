package com.foam.relict.mixin;

import net.minecraft.world.entity.ExperienceOrb;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ExperienceOrb.class)
public interface ExperienceOrbCountAccessor {
    @Accessor("count") int relict$getCount();
    @Accessor("count") void relict$setCount(int count);
}
