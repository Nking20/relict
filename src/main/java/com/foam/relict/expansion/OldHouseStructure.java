package com.foam.relict.expansion;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.history.HousePopulation;
import com.foam.relict.history.History020Blocks;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.prim.IndevSpawnHouse;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.OldWorldChunkGenerator;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class OldHouseStructure extends Structure {
    public static final MapCodec<OldHouseStructure> CODEC=simpleCodec(OldHouseStructure::new);
    private static final StructureType<OldHouseStructure> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=(context,tag)->new HousePiece(tag);
    public OldHouseStructure(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.STRUCTURE_TYPE,ClassicExpansion.id("old_house"),()->TYPE);
        e.register(Registries.STRUCTURE_PIECE,ClassicExpansion.id("old_house"),()->PIECE);
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        if(!(c.chunkGenerator() instanceof OldWorldChunkGenerator))return Optional.empty();
        int x=c.chunkPos().getMinBlockX()+4,z=c.chunkPos().getMinBlockZ()+4,min=1000,max=-1000;
        for(int dx:new int[]{0,3,6})for(int dz:new int[]{0,3,6}){
            int h=c.chunkGenerator().getBaseHeight(x+dx,z+dz,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState())-1;min=Math.min(min,h);max=Math.max(max,h);
        }
        if(min<c.chunkGenerator().getSeaLevel()+1||max-min>2||max+5>=c.heightAccessor().getMaxBuildHeight())return Optional.empty();
        BlockPos origin=new BlockPos(x,max,z);return Optional.of(new GenerationStub(origin,b->b.addPiece(new HousePiece(origin,c.random().nextLong()))));
    }
    public static final class HousePiece extends StructurePiece {
        private final BlockPos origin;private final long seed;private int npcMask,wobblyMask;
        public HousePiece(BlockPos p,long seed){super(PIECE,0,new BoundingBox(p.getX(),p.getY()-4,p.getZ(),p.getX()+6,p.getY()+4,p.getZ()+6));origin=p.immutable();this.seed=seed;}
        public HousePiece(CompoundTag tag){
            super(PIECE,tag);origin=BlockPos.of(tag.getLong("HouseOrigin"));seed=tag.getLong("HouseSeed");
            // Either older revision could have written HumanMask. Do not repopulate processed slots.
            int legacy=tag.getInt("HumanMask");
            npcMask=tag.contains("NpcMask")?tag.getInt("NpcMask"):legacy;
            wobblyMask=tag.contains("WobblyMask")?tag.getInt("WobblyMask"):legacy;
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag){
            tag.putLong("HouseOrigin",origin.asLong());tag.putLong("HouseSeed",seed);
            tag.putInt("NpcMask",npcMask);tag.putInt("WobblyMask",wobblyMask);
        }
        public BlockPos humanPosition(int index){var random=RandomSource.create(seed+index*7823L);return origin.offset(index==0?2:4,1,2+random.nextInt(3));}
        @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            var decor = RandomSource.create(seed ^ 0x5651CFB4606414A9L);
            int style = decor.nextInt(4); // moss cabin, timber cabin, stone workshop, log shelter
            for(int x=0;x<7;x++)for(int z=0;z<7;z++){
                for(int y=-4;y<0;y++){BlockPos p=origin.offset(x,y,z);if(clip.isInside(p)&&(level.getBlockState(p).isAir()||!level.getFluidState(p).isEmpty()))level.setBlock(p,ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState(),2);}
                for(int y=0;y<=4;y++)put(level,clip,origin.offset(x,y,z),shell(x,y,z,style));
            }
            put(level,clip,origin.offset(1,2,3),Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.EAST));
            put(level,clip,origin.offset(5,2,3),Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.WEST));
            chest(level,clip,random,5,1,Direction.WEST,ChestType.RIGHT,"old_house_supplies");chest(level,clip,random,5,2,Direction.WEST,ChestType.LEFT,"indev_empty");
            chest(level,clip,random,1,4,Direction.EAST,ChestType.LEFT,"indev_empty");chest(level,clip,random,1,5,Direction.EAST,ChestType.RIGHT,"indev_empty");
            chest(level,clip,random,1,1,Direction.EAST,ChestType.SINGLE,"old_house_supplies");chest(level,clip,random,5,5,Direction.WEST,ChestType.SINGLE,"indev_empty");
            put(level,clip,origin.offset(2,1,1),Blocks.CRAFTING_TABLE.defaultBlockState());
            boolean technicalFurnace = decor.nextInt(style==2?3:12)==0;
            var furnace = technicalFurnace ? TechnicalRelics.LIT_FURNACE.get().getBlock() : Blocks.FURNACE;
            put(level,clip,origin.offset(4,1,1),furnace.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.SOUTH));
            if(style==2 || decor.nextInt(4)==0)
                put(level,clip,origin.offset(3,1,1),History020Blocks.CLASSIC_STONECUTTER.get().defaultBlockState());
            var door=HistoricalContent.OAK_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH);
            put(level,clip,origin.offset(3,1,6),door.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));
            put(level,clip,origin.offset(3,2,6),door.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
            if(style==1||style==3){
                var bed=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);
                put(level,clip,origin.offset(3,1,5),bed.setValue(BedBlock.PART,BedPart.FOOT));
                put(level,clip,origin.offset(3,1,4),bed.setValue(BedBlock.PART,BedPart.HEAD));
            }
            synchronized(this){for(int i=0;i<2;i++){
                int bit=1<<i;
                var classicPos=humanPosition(i);
                if((wobblyMask&bit)==0&&clip.isInside(classicPos)){
                    var classic=HistoricalContent.HUMAN.get().create(level.getLevel());
                    if(classic!=null){
                        classic.moveTo(classicPos.getX()+.5,classicPos.getY(),classicPos.getZ()+.5,random.nextFloat()*360,0);
                        classic.setPersistenceRequired();
                        if(level.addFreshEntity(classic))wobblyMask|=bit;
                    }
                }
                if((npcMask&bit)!=0)continue;
                var kind=HousePopulation.select(seed,false,i);
                BlockPos p=kind==HousePopulation.Occupant.ANOMALY&&(seed&3L)==0
                        ? origin.offset(4,1,5):origin.offset(3,1,2+i);
                if(HousePopulation.spawn(level,clip,p,origin.offset(3,1,3),kind,seed))npcMask|=bit;
            }}
        }
        private static BlockState shell(int x,int y,int z,int style){
            if(!IndevSpawnHouse.shell(x,y,z))return Blocks.AIR.defaultBlockState();
            if(style==0||y==0)return ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState();
            if(style==2){
                if(y==4&&(x==0||x==6||z==0||z==6))return ModBlocks.OAK_PLANKS.get().defaultBlockState();
                if(y==2&&(x==0||x==6)&&z>=2&&z<=4)return ModBlocks.GLASS.get().defaultBlockState();
                return (y==1||y==4?ModBlocks.COBBLESTONE:ModBlocks.MOSSY_COBBLESTONE).get().defaultBlockState();
            }
            if(style==3&&y<4&&(z==0||z==6)&&y!=2)return ModBlocks.OAK_LOG.get().defaultBlockState()
                    .setValue(RotatedPillarBlock.AXIS,Direction.Axis.X);
            if(y<4&&(x==0||x==6)&&(z==0||z==6))return ModBlocks.OAK_LOG.get().defaultBlockState();
            if(x==3&&y==2&&z==0)return ModBlocks.GLASS.get().defaultBlockState();
            return ModBlocks.OAK_PLANKS.get().defaultBlockState();
        }
        private static void put(WorldGenLevel l,BoundingBox clip,BlockPos p,BlockState s){if(clip.isInside(p))l.setBlock(p,s,2);}
        private void chest(WorldGenLevel l,BoundingBox clip,RandomSource random,int x,int z,Direction facing,ChestType type,String loot){
            BlockPos p=origin.offset(x,1,z);if(!clip.isInside(p))return;
            l.setBlock(p,com.foam.relict.restoration.RestorationContent.CHEST.get().defaultBlockState().setValue(ChestBlock.FACING,facing).setValue(ChestBlock.TYPE,type),2);
            if(l.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity chest){chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,ClassicExpansion.id("chests/"+loot)),random.nextLong());chest.setChanged();}
        }
    }
}
