package com.foam.relict.mixin;

import net.minecraft.world.entity.animal.Bee;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Narrow bridge to vanilla's existing nectar state; no bee method is replaced. */
@Mixin(Bee.class)
public interface BeeNectarAccessor {
    @Invoker("setHasNectar") void prim$setHasNectar(boolean value);
}
