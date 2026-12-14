package com.foam.relict.world;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.prim.PrimContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.RestorationContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import static com.foam.relict.world.FarmsteadStructure.id;

@EventBusSubscriber(modid="relict",bus=EventBusSubscriber.Bus.MOD)
public final class HeritageSite extends Structure {
    private static final int MANOR=0, MILL=1, DEPOT=2, LIGHT=3, WRECK=4;
    private static final MapCodec<HeritageSite> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            settingsCodec(i),Codec.intRange(0,4).fieldOf("kind").forGetter(s->s.kind)).apply(i,HeritageSite::new));
    private static final StructureType<HeritageSite> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=(context,tag)->new SitePiece(tag);
    private static final ResourceKey<LootTable> LOOT=ResourceKey.create(Registries.LOOT_TABLE,id("chests/heritage_site"));
    private final int kind;
    public HeritageSite(StructureSettings settings,int kind){super(settings);this.kind=kind;}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent event){
        event.register(Registries.STRUCTURE_TYPE,id("heritage_site"),()->TYPE);
        event.register(Registries.STRUCTURE_PIECE,id("heritage_site"),()->PIECE);
    }

    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext ctx){
        if(!(ctx.chunkGenerator() instanceof OldWorldChunkGenerator gen))return Optional.empty();
        int x=ctx.chunkPos().getMinBlockX(),z=ctx.chunkPos().getMinBlockZ();
        int width=kind==MANOR?19:kind==LIGHT?9:kind==WRECK?11:17;
        int depth=kind==LIGHT?9:kind==WRECK?11:15;
        int sea=gen.getSeaLevel(),min=1000,max=-1000;
        // The old biome source is two-dimensional. Reject unrelated /locate candidates before sampling terrain.
        if(!ctx.validBiome().test(gen.getBiomeSource().getNoiseBiome((x+width/2)>>2,16,(z+depth/2)>>2,ctx.randomState().sampler())))
            return Optional.empty();
        if(!TutorialRuinStructure.clearOfLandmarks(gen,new BoundingBox(x,0,z,x+width-1,128,z+depth-1)))return Optional.empty();
        for(int u=0;u<width;u+=2)for(int v=0;v<depth;v+=2){
            if(PotatoRegion.contains(gen.getBiomeSource().getNoiseBiome((x+u)>>2,16,(z+v)>>2,ctx.randomState().sampler())))return Optional.empty();
            int y=gen.getBaseHeight(x+u,z+v,Heightmap.Types.OCEAN_FLOOR_WG,ctx.heightAccessor(),ctx.randomState())-1;
            min=Math.min(min,y);max=Math.max(max,y);
            if(max-min>4 || (kind==WRECK ? max>sea-9 : kind==LIGHT ? min<sea-4 || max>sea+3 : min<sea))return Optional.empty();
        }
        if(kind==LIGHT && min>=sea-1)return Optional.empty();
        int floor=kind==LIGHT?Math.max(max,sea):max-1;
        if(floor+16>=ctx.heightAccessor().getMaxBuildHeight() || floor-6<ctx.heightAccessor().getMinBuildHeight())return Optional.empty();
        var box=new BoundingBox(x,floor-6,z,x+width-1,floor+16,z+depth-1);
        return Optional.of(new GenerationStub(new BlockPos(x+width/2,floor+1,z+depth/2),
                b->b.addPiece(new SitePiece(box,kind))));
    }

    private static final class SitePiece extends StructurePiece {
        private final int kind;
        SitePiece(BoundingBox box,int kind){super(PIECE,0,box);this.kind=kind;}
        SitePiece(CompoundTag tag){super(PIECE,tag);kind=tag.getInt("Site");}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag){tag.putInt("Site",kind);}
        @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator gen,RandomSource random,
                BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            var p=new Plan(level,clip,boundingBox,kind);
            if(kind==LIGHT)p.light();else p.house();
        }
    }

    // All writes belong to this chunk. No terrain or neighbour reads outside the clip during placement.
    private static final class Plan {
        final WorldGenLevel level;
        final BoundingBox clip;
        final BlockPos base;
        final int kind;
        final BlockState log=ModBlocks.OAK_LOG.get().defaultBlockState(),board=ModBlocks.OAK_PLANKS.get().defaultBlockState(),
                stone=ModBlocks.COBBLESTONE.get().defaultBlockState(),glass=ModBlocks.GLASS.get().defaultBlockState(),
                moss=ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState(),empty;
        Plan(WorldGenLevel level,BoundingBox clip,BoundingBox box,int kind){
            this.level=level;this.clip=clip;this.kind=kind;
            base=new BlockPos(box.minX(),box.minY()+6,box.minZ());
            empty=(kind==WRECK?Blocks.WATER:Blocks.AIR).defaultBlockState();
        }
        void put(int x,int y,int z,BlockState s){
            var at=base.offset(x,y,z);
            if(!clip.isInside(at)||level.getBlockEntity(at)!=null)return;
            if(y==0)for(int down=1;down<=6;down++){
                var below=at.below(down);
                if(level.getBlockState(below).isSolid()||level.getBlockEntity(below)!=null)break;
                level.setBlock(below,stone,2);
            }
            level.setBlock(at,s,2);
            if(s.is(RestorationContent.CHEST.get())&&level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity chest)
                chest.setLootTable(LOOT,level.getSeed()^at.asLong());
        }
        void chest(int x,int y,int z){
            put(x,y,z,RestorationContent.CHEST.get().defaultBlockState().setValue(ChestBlock.FACING,Direction.SOUTH)
                    .setValue(ChestBlock.WATERLOGGED,kind==WRECK));
        }
        void house(){
            boolean wreck=kind==WRECK;
            for(int x=1;x<=9;x++)for(int z=1;z<=9;z++){
                boolean edge=x==1||x==9||z==1||z==9,corner=(x==1||x==9)&&(z==1||z==9);
                put(x,0,z,wreck && (x+z)%3==0?moss:edge?stone:board);
                for(int y=1;y<=4;y++){
                    boolean gap=(x==5&&z==9&&y<=2)||(wreck&&x+z+y>16);
                    boolean window=(y==2||y==3)&&((x==3||x==7)||(z==3||z==7));
                    put(x,y,z,!edge||gap?empty:corner?log:window?(wreck?empty:glass):y==1?stone:board);
                }
            }
            for(int x=0;x<=10;x++)for(int z=0;z<=10;z++){
                if(wreck && (x>5||z>6))continue;
                int h=5+Math.min(x,10-x)/2;
                for(int y=5;y<h;y++)put(x,y,z,z==1||z==9?board:empty);
                put(x,h,z,x%2==0&&x!=5?ModBlocks.OAK_STAIRS.get().defaultBlockState()
                        .setValue(StairBlock.FACING,x<5?Direction.EAST:Direction.WEST):board);
            }
            chest(2,1,2);
            if(wreck){put(7,1,3,moss);put(7,2,3,Blocks.SEA_LANTERN.defaultBlockState());return;}
            put(8,1,2,Blocks.CRAFTING_TABLE.defaultBlockState());
            put(7,1,2,Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING,Direction.SOUTH));
            put(5,4,5,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
            put(5,5,5,board);
            var door=HistoricalContent.OAK_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH);
            put(5,1,9,door);put(5,2,9,door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
            for(int x=4;x<=6;x++)for(int z=10;z<=12;z++){
                put(x,0,z,stone);put(x,1,z,empty);put(x,2,z,empty);
            }
            if(kind==MANOR)garden();
            if(kind==MILL){
                // Open loading bay facing the log racks.
                for(int z=4;z<=6;z++)for(int y=1;y<=3;y++)put(9,y,z,empty);
                for(int x=4;x<=8;x++)put(x,1,4,log.setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
                for(int x=10;x<=11;x++)for(int z=4;z<=6;z++){
                    put(x,0,z,board);put(x,1,z,empty);put(x,2,z,empty);
                }
                for(int z=2;z<=9;z++)for(int x=12;x<=15;x++){
                    put(x,0,z,stone);
                    boolean post=(z==2||z==9)&&(x==12||x==15);
                    for(int y=1;y<=4;y++)put(x,y,z,post?log:y<=2&&z<=6?log.setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z):empty);
                    put(x,5,z,board);
                }
                put(13,1,8,Blocks.STONECUTTER.defaultBlockState());
            }
            if(kind==DEPOT){
                for(int x=3;x<=7;x++)if(x!=5)put(x,1,6,ModBlocks.OAK_STAIRS.get().defaultBlockState()
                        .setValue(StairBlock.FACING,Direction.SOUTH));
                for(int z=3;z<=7;z++)put(2,1,z,z==3||z==7?log:board);
                put(2,2,5,com.foam.relict.prim.PrimContent.MINI_MINECART.get().defaultBlockState());
                for(int x=10;x<=15;x++)for(int z=0;z<=14;z++){
                    put(x,0,z,x<=12?board:stone);
                    put(x,1,z,x==14&&z>0&&z<14?Blocks.RAIL.defaultBlockState():empty);
                    put(x,2,z,empty);
                }
                for(int z:new int[]{2,8}){
                    for(int y=1;y<=4;y++)put(12,y,z,log);
                    for(int x=10;x<=12;x++)for(int k=z;k<=z+3;k++)put(x,5,k,board);
                }
                put(9,1,5,empty);put(9,2,5,empty);
                put(11,1,7,Blocks.BARREL.defaultBlockState());
            }
        }
        void garden(){
            for(int x=11;x<=17;x++)for(int z=2;z<=8;z++){
                boolean edge=x==11||x==17||z==2||z==8;
                put(x,-1,z,stone);
                put(x,0,z,edge?log:x==14?Blocks.WATER.defaultBlockState():ModBlocks.FARMLAND.get().defaultBlockState().setValue(FarmBlock.MOISTURE,7));
                put(x,1,z,edge||x==14?empty:ModBlocks.WHEAT.get().defaultBlockState().setValue(CropBlock.AGE,5+(x+z)%3));
                put(x,2,z,empty);
            }
            for(int x=12;x<=16;x++)for(int z=10;z<=14;z++){
                if(Math.abs(x-14)+Math.abs(z-12)>3)continue;
                put(x,0,z,stone);
                put(x,1,z,x==14&&z==12?Blocks.WATER.defaultBlockState():Math.abs(x-14)+Math.abs(z-12)==1?moss:empty);
                for(int y=2;y<=3;y++)put(x,y,z,z==12&&Math.abs(x-14)==1?HistoricalContent.OAK_FENCE.get().defaultBlockState():empty);
                if(Math.abs(x-14)<2&&Math.abs(z-12)<2)put(x,4,z,board);
            }
            for(int x=2;x<=4;x++)put(x,1,6,Blocks.BOOKSHELF.defaultBlockState());
            var home=base.offset(5,1,5);
            if(clip.isInside(home)){
                var npc=PrimContent.NOTCH.get().create(level.getLevel());
                if(npc!=null){npc.moveTo(home,0,0);npc.restrictTo(home,10);level.addFreshEntity(npc);}
            }
        }
        void light(){
            for(int x=1;x<=7;x++)for(int z=1;z<=7;z++){
                int radius=Math.max(Math.abs(x-4),Math.abs(z-4));
                if(Math.abs(x-4)+Math.abs(z-4)>5)continue;
                put(x,0,z,stone);
                for(int y=1;y<=12;y++){
                    var s=radius==3?empty:radius<2?empty:y==9?board:y==10||y==11?glass:y%4==0?log:stone;
                    if(y<=2&&z==6&&x==4)s=empty;
                    if(y==9&&radius<3)s=board;
                    if(y==12)s=board;
                    put(x,y,z,s);
                }
            }
            for(int y=1;y<=10;y++)put(4,y,3,Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.SOUTH));
            put(4,11,4,Blocks.GLOWSTONE.defaultBlockState());chest(5,10,5);
        }
    }
}
