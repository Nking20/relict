package com.foam.relict.prim;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** January 25 mossy-house variant, not the February wooden/stone-floor version. */
// Retained for old-save/test compatibility only. New huts are old-world structures, not spawn events.
public final class IndevSpawnHouse {
    private IndevSpawnHouse(){}
    @SubscribeEvent public static void newSpawn(LevelEvent.CreateSpawnPosition e){
        if(e.getLevel() instanceof ServerLevel level&&level.dimension()==Level.OVERWORLD){
            // Vanilla only posts this while selecting the spawn of an uninitialized world.
            var data=PrimSavedData.get(level);if(!data.hutDone){data.hutPending=true;data.setDirty();}
        }
    }
    @SubscribeEvent public static void started(ServerStartedEvent e){
        ServerLevel level=e.getServer().overworld();var data=PrimSavedData.get(level);
        if(!data.hutPending||data.hutDone)return;
        BlockPos site=findSite(level,level.getSharedSpawnPos());
        data.hutPending=false;data.hutDone=true;
        if(site!=null){build(level,site);data.hutOrigin=site;data.hutArrivalPending=true;level.setDefaultSpawnPos(site.offset(3,1,3),0);}
        else org.slf4j.LoggerFactory.getLogger("PRIM").warn("No safe Indev starting-house site near the new-world spawn; no terrain was overwritten.");
        data.setDirty();
    }
    @SubscribeEvent public static void firstArrival(net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent e){
        if(e.getEntity() instanceof net.minecraft.server.level.ServerPlayer player){
            ServerLevel level=player.getServer().overworld();var data=PrimSavedData.get(level);
            if(data.hutArrivalPending&&data.hutOrigin!=null){
                var p=data.hutOrigin.offset(3,1,3);
                if(level.getBlockState(p).isAir()&&level.getBlockState(p.above()).isAir())player.teleportTo(level,p.getX()+.5,p.getY(),p.getZ()+.5,0,0);
                data.hutArrivalPending=false;data.setDirty();
            }
        }
    }
    private static BlockPos findSite(ServerLevel level,BlockPos spawn){
        for(int radius=0;radius<=64;radius+=4)for(int dx=-radius;dx<=radius;dx+=4)for(int dz=-radius;dz<=radius;dz+=4){
            if(radius!=0&&Math.abs(dx)!=radius&&Math.abs(dz)!=radius)continue;
            int x=spawn.getX()+dx-3,z=spawn.getZ()+dz-3;
            if(!level.hasChunkAt(new BlockPos(x,spawn.getY(),z))||!level.hasChunkAt(new BlockPos(x+6,spawn.getY(),z+6)))continue;
            int low=Integer.MAX_VALUE,high=Integer.MIN_VALUE;boolean valid=true;
            for(int a=0;a<7&&valid;a++)for(int b=0;b<7;b++){
                BlockPos top=new BlockPos(x+a,level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x+a,z+b)-1,z+b);
                var ground=level.getBlockState(top);
                if(!level.getFluidState(top).isEmpty()||!ground.is(BlockTags.DIRT)||!level.getChunk(top).getAllReferences().isEmpty()){valid=false;break;}
                low=Math.min(low,top.getY());high=Math.max(high,top.getY());
            }
            if(!valid||high-low>1||high+5>=level.getMaxBuildHeight())continue;
            BlockPos floor=new BlockPos(x,high,z);
            for(int a=0;a<7&&valid;a++)for(int b=0;b<7&&valid;b++)for(int y=1;y<=5;y++){
                BlockPos p=floor.offset(a,y,b);var state=level.getBlockState(p);
                if((!state.isAir()&&!state.canBeReplaced())||!level.getFluidState(p).isEmpty()||level.getBlockEntity(p)!=null){valid=false;break;}
            }
            if(valid&&level.getWorldBorder().isWithinBounds(floor)&&level.getWorldBorder().isWithinBounds(floor.offset(6,5,6)))return floor;
        }
        return null;
    }
    /** Relative blueprint: 7x7 floor; walls 1..3; roof 4; south door 1..2; torches at 2. */
    public static boolean shell(int x,int y,int z){
        if(x<0||x>6||z<0||z>6||y<0||y>4)return false;
        if(y==0||y==4)return true;
        return (x==0||x==6||z==0||z==6)&&!(x==3&&z==6&&y<=2);
    }
    public static int adaptedCount(Item item,int historicalCount){return Math.min(historicalCount,new ItemStack(item).getMaxStackSize());}
    private static void build(ServerLevel level,BlockPos origin){
        for(int x=0;x<7;x++)for(int z=0;z<7;z++)for(int y=0;y<=4;y++){
            var state=shell(x,y,z)?ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState():Blocks.AIR.defaultBlockState();
            level.setBlock(origin.offset(x,y,z),state,2);
        }
        level.setBlock(origin.offset(1,2,3),Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.EAST),2);
        level.setBlock(origin.offset(5,2,3),Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.WEST),2);
        // Six physical chest blocks form two doubles and two singles at the four inside corners.
        doubleChest(level,origin.offset(5,1,1),Direction.WEST);
        doubleChest(level,origin.offset(1,1,4),Direction.EAST);
        singleChest(level,origin.offset(1,1,1),Direction.EAST);
        singleChest(level,origin.offset(5,1,5),Direction.WEST);
        Item[] blocks={ModItems.STONE.get(),ModItems.GRASS_BLOCK.get(),ModItems.COBBLESTONE.get(),ModItems.OAK_PLANKS.get(),ModItems.OAK_SAPLING.get(),Items.BEDROCK,
                ModItems.SAND.get(),ModItems.GRAVEL.get(),ModItems.GOLD_ORE.get(),ModItems.IRON_ORE.get(),ModItems.COAL_ORE.get(),ModItems.OAK_LOG.get(),ModItems.OAK_LEAVES.get(),Items.SPONGE,
                ModItems.GLASS.get(),ModItems.DANDELION.get(),ModItems.POPPY.get(),Items.BROWN_MUSHROOM,Items.RED_MUSHROOM,Items.GOLD_BLOCK,Items.IRON_BLOCK,
                Items.SMOOTH_STONE_SLAB,Items.BRICKS,Items.BOOKSHELF,ModItems.MOSSY_COBBLESTONE.get(),Items.OBSIDIAN,Items.TORCH};
        fill(level,origin.offset(5,1,1),blocks,99);
        Item[] explosives=new Item[54];Arrays.fill(explosives,Items.TNT);
        fillDouble(level,origin.offset(1,1,4),origin.offset(1,1,5),explosives,99);
        fill(level,origin.offset(1,1,1),new Item[]{ModItems.IRON_SHOVEL.get(),ModItems.IRON_PICKAXE.get(),ModItems.IRON_AXE.get(),Items.FLINT_AND_STEEL,Items.APPLE,Items.BOW,Items.ARROW},99);
        fill(level,origin.offset(5,1,5),new Item[]{Items.RED_WOOL,Items.ORANGE_WOOL,Items.YELLOW_WOOL,Items.LIME_WOOL,Items.GREEN_WOOL,
                Items.CYAN_WOOL,Items.LIGHT_BLUE_WOOL,Items.BLUE_WOOL,Items.PURPLE_WOOL,Items.MAGENTA_WOOL,Items.PINK_WOOL,
                Items.WHITE_WOOL,Items.LIGHT_GRAY_WOOL,Items.GRAY_WOOL,Items.BLACK_WOOL,Items.BROWN_WOOL},99);
    }
    private static void singleChest(ServerLevel level,BlockPos p,Direction facing){level.setBlock(p,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,facing),2);}
    private static void doubleChest(ServerLevel level,BlockPos p,Direction facing){
        Direction connection=Direction.SOUTH;
        var first=facing.getClockWise()==connection?ChestType.LEFT:ChestType.RIGHT;
        level.setBlock(p,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,facing).setValue(ChestBlock.TYPE,first),2);
        level.setBlock(p.south(),Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,facing).setValue(ChestBlock.TYPE,first==ChestType.LEFT?ChestType.RIGHT:ChestType.LEFT),2);
    }
    private static void fill(ServerLevel level,BlockPos p,Item[] items,int count){
        if(level.getBlockEntity(p) instanceof ChestBlockEntity chest){for(int i=0;i<Math.min(chest.getContainerSize(),items.length);i++)chest.setItem(i,new ItemStack(items[i],adaptedCount(items[i],count)));chest.setChanged();}
    }
    private static void fillDouble(ServerLevel level,BlockPos a,BlockPos b,Item[] items,int count){fill(level,a,Arrays.copyOfRange(items,0,27),count);fill(level,b,Arrays.copyOfRange(items,27,items.length),count);}
}
