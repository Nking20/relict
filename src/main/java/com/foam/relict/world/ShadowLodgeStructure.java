package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.history.HousePopulation;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.RestorationContent;
import com.mojang.serialization.MapCodec;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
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

/** A separate small household, entirely inside one chunk. Locate uses seeded height columns only. */
@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class ShadowLodgeStructure extends Structure {
    public static final MapCodec<ShadowLodgeStructure> CODEC=simpleCodec(ShadowLodgeStructure::new);
    private static final StructureType<ShadowLodgeStructure> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=(context,tag)->new Piece(tag);
    private static ResourceLocation id(String p){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,p);}
    private static final ResourceKey<LootTable> LOOT=ResourceKey.create(Registries.LOOT_TABLE,id("chests/shadow_lodge"));
    public ShadowLodgeStructure(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.STRUCTURE_TYPE,id("shadow_lodge"),()->TYPE);e.register(Registries.STRUCTURE_PIECE,id("shadow_lodge"),()->PIECE);}
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        if(!(c.chunkGenerator() instanceof OldWorldChunkGenerator))return Optional.empty();
        int x=c.chunkPos().getMinBlockX(),z=c.chunkPos().getMinBlockZ();long seed=c.random().nextLong();int turn=c.random().nextInt(4);
        var probe=new Piece(new BlockPos(x,0,z),seed,turn);var heights=new ArrayList<Integer>();
        for(var p:List.of(new BlockPos(2,0,2),new BlockPos(10,0,2),new BlockPos(2,0,10),new BlockPos(10,0,10),new BlockPos(6,0,13))){
            var at=probe.world(p);int y=c.chunkGenerator().getBaseHeight(at.getX(),at.getZ(),Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState())-1;heights.add(y);
        }
        heights.sort(Integer::compareTo);int floor=heights.get(2);
        if(heights.getFirst()<c.chunkGenerator().getSeaLevel()+1||heights.getLast()-heights.getFirst()>3||floor+10>=c.heightAccessor().getMaxBuildHeight())return Optional.empty();
        var piece=new Piece(new BlockPos(x,floor,z),seed,turn);
        return Optional.of(new GenerationStub(piece.world(new BlockPos(6,1,6)),builder->builder.addPiece(piece)));
    }
    public static final class Piece extends StructurePiece {
        private final BlockPos origin;private final long seed;private final int turn;private int occupants;
        public Piece(BlockPos origin,long seed,int turn){super(PIECE,0,new BoundingBox(origin.getX(),origin.getY()-4,origin.getZ(),origin.getX()+15,origin.getY()+10,origin.getZ()+15));this.origin=origin.immutable();this.seed=seed;this.turn=turn&3;}
        public Piece(CompoundTag tag){super(PIECE,tag);origin=BlockPos.of(tag.getLong("LodgeOrigin"));seed=tag.getLong("LodgeSeed");turn=tag.getInt("LodgeTurn")&3;occupants=tag.getInt("LodgeOccupants")&3;}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){tag.putLong("LodgeOrigin",origin.asLong());tag.putLong("LodgeSeed",seed);tag.putInt("LodgeTurn",turn);tag.putInt("LodgeOccupants",occupants);}
        public int residentCount(){return 1+(int)(seed&1);}
        public BlockPos home(){return world(new BlockPos(6,1,6));}
        public BlockPos world(BlockPos p){int x=p.getX(),z=p.getZ();return origin.offset(switch(turn){case 1->15-z;case 2->15-x;case 3->z;default->x;},p.getY(),switch(turn){case 1->x;case 2->15-z;case 3->15-x;default->z;});}
        @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            for(var entry:blueprint().entrySet()){
                var at=world(entry.getKey());if(!clip.isInside(at)||!getBoundingBox().isInside(at))continue;
                var state=entry.getValue().rotate(Rotation.values()[turn]);
                if(entry.getKey().getY()==0&&!state.isAir())for(int d=1;d<=4;d++){
                    var below=at.below(d);if(!clip.isInside(below)||!getBoundingBox().isInside(below))continue;
                    var ground=level.getBlockState(below);if(!ground.isAir()&&ground.getFluidState().isEmpty()&&!ground.canBeReplaced())break;
                    level.setBlock(below,ModBlocks.COBBLESTONE.get().defaultBlockState(),2);
                }
                level.setBlock(at,state,2);
                if(state.is(RestorationContent.CHEST.get())&&level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity chest)chest.setLootTable(LOOT,seed^at.asLong());
            }
            spawnResidents(level,clip);
        }
        public synchronized void spawnResidents(WorldGenLevel level,BoundingBox clip){
            for(int i=0;i<residentCount();i++){
                int bit=1<<i;if((occupants&bit)!=0)continue;
                if(HousePopulation.spawn(level,clip,world(new BlockPos(i==0?4:8,1,7)),home(),HousePopulation.Occupant.ANOMALY,seed+i*7823L))occupants|=bit;
            }
        }
    }
    public static Map<BlockPos,BlockState> blueprint(){
        var b=new LinkedHashMap<BlockPos,BlockState>();
        var wood=ModBlocks.OAK_PLANKS.get().defaultBlockState();var stone=ModBlocks.COBBLESTONE.get().defaultBlockState();var log=ModBlocks.OAK_LOG.get().defaultBlockState();
        for(int x=1;x<=11;x++)for(int z=1;z<=13;z++)for(int y=1;y<=10;y++)b.put(new BlockPos(x,y,z),Blocks.AIR.defaultBlockState());
        for(int x=2;x<=10;x++)for(int z=2;z<=10;z++){
            b.put(new BlockPos(x,0,z),wood);
            if(x==2||x==10||z==2||z==10)for(int y=1;y<=4;y++)b.put(new BlockPos(x,y,z),(x==2||x==10)&&(z==2||z==10)?log:stone);
        }
        for(int z=11;z<=13;z++)for(int x=5;x<=7;x++)b.put(new BlockPos(x,0,z),stone);
        var door=HistoricalContent.OAK_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH);
        b.put(new BlockPos(6,1,10),door.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));b.put(new BlockPos(6,2,10),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        for(int x:new int[]{4,8})b.put(new BlockPos(x,2,10),ModBlocks.GLASS.get().defaultBlockState());
        for(int x:new int[]{2,10})for(int z:new int[]{5,8})b.put(new BlockPos(x,2,z),ModBlocks.GLASS.get().defaultBlockState());
        for(int row=0;row<5;row++)for(int z=1;z<=11;z++){
            b.put(new BlockPos(1+row,5+row,z),ModBlocks.OAK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING,Direction.EAST));
            b.put(new BlockPos(11-row,5+row,z),ModBlocks.OAK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING,Direction.WEST));
        }
        for(int y=5;y<=8;y++)for(int x=2;x<=10;x++)if(Math.abs(x-6)<=8-y)for(int z:new int[]{2,10})b.put(new BlockPos(x,y,z),wood);
        for(int z=1;z<=11;z++)b.put(new BlockPos(6,9,z),com.foam.relict.restoration.LegacyWoodContent.OAK_SLAB.get().defaultBlockState());
        for(int x:new int[]{4,8}){
            var bed=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);
            b.put(new BlockPos(x,1,4),bed.setValue(BedBlock.PART,BedPart.FOOT));b.put(new BlockPos(x,1,3),bed.setValue(BedBlock.PART,BedPart.HEAD));
        }
        b.put(new BlockPos(6,1,3),RestorationContent.CHEST.get().defaultBlockState().setValue(ChestBlock.FACING,Direction.SOUTH));
        b.put(new BlockPos(3,1,6),Blocks.CRAFTING_TABLE.defaultBlockState());b.put(new BlockPos(9,1,6),Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING,Direction.WEST));
        b.put(new BlockPos(3,2,4),Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.EAST));
        b.put(new BlockPos(9,2,4),Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.WEST));
        return b;
    }
}
