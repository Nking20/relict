package com.foam.relict.mixin;

import com.foam.relict.block.ClassicSpongeWater;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FlowingFluid.class)
abstract class ClassicSpongeFlowMixin {
    @Inject(method = "canSpreadTo", at = @At("RETURN"), cancellable = true)
    private void relict$blockWaterFlow(BlockGetter level, BlockPos from, BlockState fromState, Direction direction,
                                      BlockPos to, BlockState toState, FluidState previous, Fluid fluid,
                                      CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && fluid.is(FluidTags.WATER) && ClassicSpongeWater.blocksWater(level, to)) {
            result.setReturnValue(false);
        }
    }
}
