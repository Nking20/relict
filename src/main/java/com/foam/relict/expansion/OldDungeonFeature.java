package com.foam.relict.expansion;

import com.foam.relict.historical.RelictExtras;
import com.foam.relict.registry.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Small dry classic dungeon, with real persistent vanilla spawner logic on its own block ID. */
public final class OldDungeonFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<net.minecraft.world.level.storage.loot.LootTable> OLD_DUNGEON_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, ClassicExpansion.id("chests/old_dungeon"));
    private static final ResourceKey<net.minecraft.world.level.storage.loot.LootTable> LOVE_DUNGEON_LOOT =
            ResourceKey.create(Registries.LOOT_TABLE, ClassicExpansion.id("chests/love_dungeon"));

    public OldDungeonFeature(){super(NoneFeatureConfiguration.CODEC);}
    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        var level=c.level();var random=c.random();var center=c.origin();int rx=2+random.nextInt(2),rz=2+random.nextInt(2),openings=0;
        if(center.getY()<level.getMinBuildHeight()+3||center.getY()+4>=level.getMaxBuildHeight())return false;
        for(int x=-rx-1;x<=rx+1;x++)for(int z=-rz-1;z<=rz+1;z++)for(int y=-1;y<=3;y++){
            var p=center.offset(x,y,z);var state=level.getBlockState(p);
            if(!level.getFluidState(p).isEmpty()||level.getBlockEntity(p)!=null)return false;
            if((y==-1||y==3)&&!state.isSolid())return false;
            if(y==0&&(Math.abs(x)==rx+1||Math.abs(z)==rz+1)&&state.isAir()&&level.getBlockState(p.above()).isAir())openings++;
        }
        if(openings<1||openings>5)return false;
        // Roll only for rooms which passed every placement check.
        boolean loveRoom = random.nextInt(4) == 0;
        for(int x=-rx-1;x<=rx+1;x++)for(int z=-rz-1;z<=rz+1;z++)for(int y=-1;y<=3;y++){
            var p=center.offset(x,y,z);boolean wall=y==-1||y==3||Math.abs(x)==rx+1||Math.abs(z)==rz+1;
            if(wall){
                if(y==-1||!level.getBlockState(p).isAir()){
                    var material = loveRoom ? RelictExtras.QUARTZ.get()
                            : (y==-1&&random.nextInt(4)!=0?ModBlocks.MOSSY_COBBLESTONE:ModBlocks.COBBLESTONE).get();
                    level.setBlock(p,material.defaultBlockState(),2);
                }
            }
            else level.setBlock(p,Blocks.CAVE_AIR.defaultBlockState(),2);
        }
        for(int side:new int[]{-1,1}){
            var p=center.offset(side*rx,0,0);level.setBlock(p,com.foam.relict.restoration.RestorationContent.CHEST.get().defaultBlockState().setValue(ChestBlock.FACING,side<0?Direction.EAST:Direction.WEST),2);
            if(level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity chest){chest.setLootTable(loveRoom ? LOVE_DUNGEON_LOOT : OLD_DUNGEON_LOOT,random.nextLong());chest.setChanged();}
        }
        if (loveRoom) {
            level.setBlock(center.offset(-rx, 0, rz), Blocks.CRAFTING_TABLE.defaultBlockState(), 2);
            level.setBlock(center.offset(rx, 0, rz), Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING, Direction.NORTH), 2);
        }
        level.setBlock(center,ClassicExpansion.SPAWNER.get().defaultBlockState(),2);
        if (level.getBlockEntity(center) instanceof ClassicSpawnerBlock.Entity spawner) {
            EntityType<?> type = loveRoom ? ModEntities.OLD_PIG.get() : switch (random.nextInt(4)) {
                case 0 -> ModEntities.OLD_SKELETON.get();
                case 1 -> com.foam.relict.historical.HistoricalContent.CLASSIC_SPIDER.get();
                default -> ModEntities.OLD_ZOMBIE.get();
            };
            spawner.setEntityId(type, random);
            if (loveRoom) {
                // The room has neither grass nor daylight. Permit the cage to spawn its pig on quartz.
                var data = spawner.getSpawner().save(new CompoundTag());
                data.getCompound("SpawnData").put("custom_spawn_rules", new CompoundTag());
                data.remove("SpawnPotentials");
                spawner.getSpawner().load(null, center, data);
                spawner.setChanged();
            }
        }
        return true;
    }
}
