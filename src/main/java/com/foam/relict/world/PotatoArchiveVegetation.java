package com.foam.relict.world;

import com.foam.relict.potato.PotatoArchivePlants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid="relict",bus=EventBusSubscriber.Bus.MOD)
public final class PotatoArchiveVegetation extends Feature<NoneFeatureConfiguration> {
    private PotatoArchiveVegetation(){super(NoneFeatureConfiguration.CODEC);}
    @SubscribeEvent public static void register(RegisterEvent event){
        event.register(Registries.FEATURE,ResourceLocation.fromNamespaceAndPath("relict","potato_archive_vegetation"),PotatoArchiveVegetation::new);
    }
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context){
        var level=context.level();var origin=context.origin();var random=context.random();
        var id=level.getBiome(origin).unwrapKey().map(k->k.location()).orElse(null);
        if(id==null||!PotatoRegion.isPotatoBiome(id))return false;
        boolean changed=false;
        if(id.getPath().equals("potato_arboretum")){
            for(int y=1;y<=15;y++){
                BlockPos leaf=origin.above(y);
                if(tryFruit(level,leaf)){changed=true;break;}
            }
        }
        var below=level.getBlockState(origin.below());
        boolean potatoSoil=below.is(PotatoIslandBlocks.PEELGRASS.get())||below.is(PotatoIslandBlocks.CORRUPTED.get())
                    ||below.is(PotatoIslandBlocks.TERRE.get());
        if(potatoSoil&&level.isEmptyBlock(origin)&&random.nextInt(3)==0){
            changed|=level.setBlock(origin,PotatoArchivePlants.FLOWER.get().defaultBlockState(),Block.UPDATE_CLIENTS);
        }
        if(random.nextInt(4)==0){
            if(potatoSoil&&level.isEmptyBlock(origin)&&random.nextBoolean())changed|=tryBud(level,origin,Direction.UP);
            else {
                for(int y=origin.getY()-5;y>Math.max(level.getMinBuildHeight()+1,origin.getY()-48);y--){
                    BlockPos at=origin.atY(y);
                    if(tryBud(level,at,random.nextBoolean()?Direction.UP:Direction.DOWN)){changed=true;break;}
                }
            }
        }
        return changed;
    }
    public static boolean tryFruit(WorldGenLevel level,BlockPos leaf){
        BlockPos stem=leaf.below(),fruit=stem.below();
        if(!level.getBlockState(leaf).is(PotatoIslandBlocks.LEAVES.get())
                ||!level.isEmptyBlock(stem)||!level.isEmptyBlock(fruit))return false;
        if(!level.setBlock(stem,PotatoArchivePlants.PEDICULE.get().defaultBlockState(),Block.UPDATE_CLIENTS))return false;
        if(level.setBlock(fruit,PotatoArchivePlants.FRUIT.get().defaultBlockState(),Block.UPDATE_CLIENTS))return true;
        level.removeBlock(stem,false);
        return false;
    }
    public static boolean tryBud(WorldGenLevel level,BlockPos at,Direction direction){
        if(!level.isEmptyBlock(at))return false;
        var s=PotatoArchivePlants.BUD.get().defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION,direction);
        return s.canSurvive(level,at)&&level.setBlock(at,s,Block.UPDATE_CLIENTS);
    }
}
