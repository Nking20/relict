package com.foam.relict.mixin;

import com.foam.relict.block.ClassicSpongeWater;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class ClassicSpongeLevelMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z",
            at = @At("HEAD"), cancellable = true)
    private void relict$blockWaterPlacement(BlockPos pos, BlockState state, int flags, int updates,
                                             CallbackInfoReturnable<Boolean> result) {
        var level = (Level) (Object) this;
        if (!state.getFluidState().is(FluidTags.WATER) || !ClassicSpongeWater.blocksWater(level, pos)) return;
        var dry = ClassicSpongeWater.dried(state);
        if (dry != null) result.setReturnValue(!dry.isAir() && level.setBlock(pos, dry, flags, updates));
    }
}
