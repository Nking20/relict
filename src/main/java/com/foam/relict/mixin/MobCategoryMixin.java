package com.foam.relict.mixin;

import com.foam.relict.world.OldWorldSpawnCaps;
import net.minecraft.world.entity.MobCategory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobCategory.class)
public abstract class MobCategoryMixin {
    @Inject(method="getMaxInstancesPerChunk",at=@At("RETURN"),cancellable=true)
    private void prim$scopedCap(CallbackInfoReturnable<Integer> cir){cir.setReturnValue(OldWorldSpawnCaps.cap((MobCategory)(Object)this,cir.getReturnValue()));}
}
