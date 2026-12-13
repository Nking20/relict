package com.foam.relict.expansion;

import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.*;

/** Native reed growth and harvesting, accepting the independent historical soil. */
public final class OldSugarCaneBlock extends SugarCaneBlock {
    public OldSugarCaneBlock(BlockBehaviour.Properties p){super(p);}
    @Override protected boolean canSurvive(BlockState state,LevelReader level,BlockPos pos){
        BlockPos below=pos.below();BlockState soil=level.getBlockState(below);
        if(soil.is(this))return true;
        if(soil.is(ModBlocks.SAND.get())||soil.is(ModBlocks.DIRT.get())||soil.is(ModBlocks.GRASS_BLOCK.get())){
            for(Direction d:Direction.Plane.HORIZONTAL)if(level.getFluidState(below.relative(d)).is(FluidTags.WATER))return true;
        }
        return super.canSurvive(state,level,pos);
    }
}
