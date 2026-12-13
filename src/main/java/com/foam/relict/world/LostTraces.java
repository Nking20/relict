package com.foam.relict.world;

import com.foam.relict.historical.RelictExtras;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.RestorationContent;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import static com.foam.relict.world.FarmsteadStructure.id;

/** Single chunk, bounded work. Use a real cave opening instead of burying sealed rooms. */
@EventBusSubscriber(modid="relict",bus=EventBusSubscriber.Bus.MOD)
public final class LostTraces extends Feature<NoneFeatureConfiguration> {
    public LostTraces(){super(NoneFeatureConfiguration.CODEC);}
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.FEATURE,id("lost_traces"),LostTraces::new);
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx){
        var level=ctx.level();var rng=ctx.random();
        if(!(ctx.chunkGenerator() instanceof OldWorldChunkGenerator gen)||!level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD))return false;
        var chunk=level.getChunk(ctx.origin());
        var center=chunk.getPos().getBlockAt(8,0,8);
        if(!chunk.getAllReferences().isEmpty()||!TutorialRuinStructure.clearOfLandmarks(gen,
                BoundingBox.fromCorners(center.offset(-8,0,-8),center.offset(7,64,7))))return false;
        for(int x=-8;x<=4;x+=4)for(int z=-8;z<=4;z+=4)
            if(PotatoRegion.contains(level.getBiome(center.offset(x,60,z))))return false;
        if(rng.nextInt(36)==0 && level.getBiome(center.atY(60)).is(id("old_ocean")) && pyramid(level,center,gen.getSeaLevel()))return true;
        int kind=rng.nextInt(12);
        if(kind>=6)return false;
        for(int n=0;n<10;n++){
            var col=center.offset(rng.nextInt(10)-5,0,rng.nextInt(10)-5);
            int top=Math.min(54,floor(level,col)-6);
            for(int y=top;y>=12;y--){
                var at=col.atY(y);
                if(!level.isEmptyBlock(at)||!level.isEmptyBlock(at.above())||!stone(level,at.below()))continue;
                if(kind<2){
                    for(int i=0;i<4;i++)if(tunnel(level,at,Direction.from2DDataValue((i+n)%4),kind==0))return true;
                }else{
                    for(int i=0;i<14;i++){
                        var spot=at.offset(rng.nextInt(5)-2,0,rng.nextInt(5)-2);
                        if(!stone(level,spot.below())||!level.isEmptyBlock(spot))continue;
                        level.setBlock(spot.below(),ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState(),2);
                        if(rng.nextInt(3)==0)level.setBlock(spot,(kind==2?ModBlocks.COBBLESTONE.get():
                                RelictExtras.BROWN_MUSHROOM.get()).defaultBlockState(),2);
                    }
                    return true;
                }
            }
        }
        return false;
    }
    private static boolean stone(WorldGenLevel level,BlockPos p){return level.getBlockState(p).is(ModBlocks.STONE.get());}
    private static boolean tunnel(WorldGenLevel level,BlockPos start,Direction dir,boolean timber){
        var side=dir.getClockWise();
        int length=timber?7:10,width=timber?4:2,height=timber?3:2;
        var end=start.relative(dir,length+1).relative(side,width);
        if((end.getX()>>4)!=(start.getX()>>4)||(end.getZ()>>4)!=(start.getZ()>>4))return false;
        int solids=0;
        for(int i=0;i<=length;i++)for(int j=0;j<width;j++){
            var col=start.relative(dir,i).relative(side,j);
            if(!stone(level,col.below())||!level.getFluidState(col.above(height)).isEmpty())return false;
            for(int y=0;y<height;y++){
                var at=col.above(y);
                if(stone(level,at))solids++;
                else if(!level.isEmptyBlock(at))return false;
                for(var d:Direction.Plane.HORIZONTAL)if(!level.getFluidState(at.relative(d)).isEmpty())return false;
            }
        }
        if(solids<length*width)return false;
        for(int i=0;i<=length;i++)for(int j=0;j<width;j++){
            var col=start.relative(dir,i).relative(side,j);
            for(int y=0;y<height;y++){
                boolean beam=timber&&(i==1||i==5)&&(j==0||j==3||y==2);
                var state=(beam?ModBlocks.OAK_LOG.get():Blocks.AIR).defaultBlockState();
                if(timber&&j==1&&y==0&&i<length-1)state=Blocks.RAIL.defaultBlockState()
                        .setValue(RailBlock.SHAPE,dir.getAxis()==Direction.Axis.X?RailShape.EAST_WEST:RailShape.NORTH_SOUTH);
                level.setBlock(col.above(y),state,2);
            }
        }
        var back=start.relative(dir,length);
        if(timber){
            level.setBlock(back,RestorationContent.CHEST.get().defaultBlockState().setValue(ChestBlock.FACING,dir.getOpposite()),2);
            if(level.getBlockEntity(back) instanceof RandomizableContainerBlockEntity chest)
                chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,id("chests/old_mineshaft")),level.getSeed()^back.asLong());
            level.setBlock(back.relative(side,3),ModBlocks.COBBLESTONE.get().defaultBlockState(),2);
        }else level.setBlock(back,Blocks.REDSTONE_TORCH.defaultBlockState(),2);
        return true;
    }
    private static int floor(WorldGenLevel level,BlockPos at){
        return level.getHeight(level instanceof net.minecraft.server.level.ServerLevel?Heightmap.Types.OCEAN_FLOOR:
                Heightmap.Types.OCEAN_FLOOR_WG,at.getX(),at.getZ());
    }
    private static boolean pyramid(WorldGenLevel level,BlockPos center,int sea){
        int top=0,low=sea;
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            int y=floor(level,center.offset(x,0,z));
            top=Math.max(top,y);low=Math.min(low,y);
            if(top-low>1||top>sea-5)return false;
        }
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            var at=center.atY(top).offset(x,0,z);
            var below=at.below();
            if(level.getBlockState(below).is(Blocks.WATER))below=below.below();
            var floor=level.getBlockState(below);
            if(!floor.is(ModBlocks.SAND.get())&&!floor.is(ModBlocks.GRAVEL.get())&&!stone(level,below))return false;
            for(int i=0;i<=3-Math.max(Math.abs(x),Math.abs(z));i++)if(!level.getBlockState(at.above(i)).is(Blocks.WATER))return false;
        }
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
            var at=center.atY(top-1).offset(x,0,z);
            if(level.getBlockState(at).is(Blocks.WATER))level.setBlock(at,ModBlocks.SAND.get().defaultBlockState(),2);
        }
        for(int i=0;i<4;i++)for(int x=i-3;x<=3-i;x++)for(int z=i-3;z<=3-i;z++)
            level.setBlock(center.atY(top+i).offset(x,0,z),ModBlocks.SAND.get().defaultBlockState(),2);
        return true;
    }
}
