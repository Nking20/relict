package com.foam.relict.block;

import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.LightEngine;

/** Vanilla survival rules, with independent dirt/grass IDs in both directions. */
public final class OldGrassBlock extends GrassBlock {
    public static final MapCodec<GrassBlock> CODEC=simpleCodec(OldGrassBlock::new);
    public OldGrassBlock(Properties p){super(p);}
    @Override public MapCodec<GrassBlock> codec(){return CODEC;}
    private static boolean survives(BlockState state,LevelReader l,BlockPos p){
        var above=p.above();var cover=l.getBlockState(above);
        if(cover.is(BlockTags.SNOW)&&cover.hasProperty(SnowLayerBlock.LAYERS)&&cover.getValue(SnowLayerBlock.LAYERS)==1)return true;
        if(cover.getFluidState().getAmount()==8)return false;
        return LightEngine.getLightBlockInto(l,state,p,cover,above,Direction.UP,cover.getLightBlock(l,above))<l.getMaxLightLevel();
    }
    @Override protected void randomTick(BlockState state,ServerLevel l,BlockPos p,RandomSource r){
        if(!l.isAreaLoaded(p,3))return;
        if(!survives(state,l,p))l.setBlockAndUpdate(p,ModBlocks.DIRT.get().defaultBlockState());
        else if(l.getMaxLocalRawBrightness(p.above())>=9){
            var grass=defaultBlockState();
            for(int i=0;i<4;i++){
                var q=p.offset(r.nextInt(3)-1,r.nextInt(5)-3,r.nextInt(3)-1);
                if(l.getBlockState(q).is(ModBlocks.DIRT.get())&&survives(grass,l,q)&&!l.getFluidState(q.above()).is(FluidTags.WATER))
                    l.setBlockAndUpdate(q,grass.setValue(SNOWY,l.getBlockState(q.above()).is(BlockTags.SNOW)));
            }
        }
    }
}
