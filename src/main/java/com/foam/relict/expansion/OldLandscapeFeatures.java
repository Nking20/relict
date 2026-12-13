package com.foam.relict.expansion;

import com.foam.relict.registry.ModBlocks;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Historical reeds and the pre-archaeology five-by-five well. */
public final class OldLandscapeFeatures {
    private OldLandscapeFeatures(){}
    public static final class Reeds extends Feature<NoneFeatureConfiguration> {
        public Reeds(){super(NoneFeatureConfiguration.CODEC);}
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
            var level=c.level();var random=c.random();boolean placed=false;
            for(int n=0;n<20;n++){
                int x=c.origin().getX()+random.nextInt(4)-random.nextInt(4),z=c.origin().getZ()+random.nextInt(4)-random.nextInt(4);
                BlockPos p=new BlockPos(x,level.getHeight(Heightmap.Types.WORLD_SURFACE_WG,x,z),z);
                var cane=ClassicExpansion.SUGAR_CANE.get().defaultBlockState();
                if(!level.isEmptyBlock(p)||!cane.canSurvive(level,p))continue;
                int height=2+random.nextInt(random.nextInt(3)+1);
                for(int y=0;y<height;y++){BlockPos q=p.above(y);if(!level.isEmptyBlock(q)||!cane.canSurvive(level,q))break;level.setBlock(q,cane,2);placed=true;}
            }
            return placed;
        }
    }
    public static final class DesertWell extends Feature<NoneFeatureConfiguration> {
        public DesertWell(){super(NoneFeatureConfiguration.CODEC);}
        @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
            WorldGenLevel level=c.level();BlockPos p=c.origin();
            while(level.isEmptyBlock(p)&&p.getY()>level.getMinBuildHeight()+2)p=p.below();
            if(!level.getBlockState(p).is(ModBlocks.SAND.get())&&!level.getBlockState(p).is(Blocks.SAND))return false;
            for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++){
                if(level.isEmptyBlock(p.offset(x,-1,z))&&level.isEmptyBlock(p.offset(x,-2,z)))return false;
                for(int y=1;y<=4;y++){BlockPos q=p.offset(x,y,z);if(level.getBlockEntity(q)!=null||!level.getBlockState(q).canBeReplaced())return false;}
            }
            BlockPos base=p;emitWell((offset,state)->level.setBlock(base.offset(offset),state,2));return true;
        }
    }
    /** Local offsets; shared with geometry tests, no suspicious sand or loot. */
    public static void emitWell(BiConsumer<BlockPos,BlockState> out){
        var stone=ClassicExpansion.SANDSTONE.get().defaultBlockState();var slab=ClassicExpansion.SANDSTONE_SLAB.get().defaultBlockState();
        for(int y=-1;y<=0;y++)for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)out.accept(new BlockPos(x,y,z),stone);
        out.accept(BlockPos.ZERO,Blocks.WATER.defaultBlockState());for(Direction d:Direction.Plane.HORIZONTAL)out.accept(BlockPos.ZERO.relative(d),Blocks.WATER.defaultBlockState());
        for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)if(Math.abs(x)==2||Math.abs(z)==2)out.accept(new BlockPos(x,1,z),stone);
        for(Direction d:Direction.Plane.HORIZONTAL)out.accept(new BlockPos(0,1,0).relative(d,2),slab);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)out.accept(new BlockPos(x,4,z),x==0&&z==0?stone:slab);
        for(int x:new int[]{-1,1})for(int z:new int[]{-1,1})for(int y=1;y<=3;y++)out.accept(new BlockPos(x,y,z),stone);
    }
}
