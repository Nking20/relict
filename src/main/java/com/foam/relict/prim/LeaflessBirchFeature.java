package com.foam.relict.prim;

import net.minecraft.core.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** A rare independent old-world trunk, never a leaf-deleting operation on an existing tree. */
public final class LeaflessBirchFeature extends Feature<NoneFeatureConfiguration> {
    public LeaflessBirchFeature(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        var level=c.level();BlockPos p=c.origin();int height=5+c.random().nextInt(3);
        if(p.getY()<level.getMinBuildHeight()+1||p.getY()+height>=level.getMaxBuildHeight())return false;
        if(!level.getBlockState(p.below()).is(BlockTags.DIRT)||!level.getFluidState(p.below()).isEmpty())return false;
        // Conservative whole-chunk exclusion also protects other mods' structure courtyards.
        if(!level.getChunk(p).getAllReferences().isEmpty())return false;
        for(int y=0;y<=height;y++)for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++){
            BlockPos q=p.offset(x,y,z);var state=level.getBlockState(q);
            if((!state.isAir()&&!state.canBeReplaced())||!level.getFluidState(q).isEmpty()||level.getBlockEntity(q)!=null)return false;
        }
        for(int y=0;y<height;y++)level.setBlock(p.above(y),com.foam.relict.expansion.ClassicExpansion.BIRCH_LOG.get().defaultBlockState(),2);
        return true;
    }
}
