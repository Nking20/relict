package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.history.History020Blocks;
import com.foam.relict.history.HousePopulation;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.RestorationContent;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Mth;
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

/** Two new buildings with their own plans and farms; never replaces the old Indev hut. */
@EventBusSubscriber(modid=RelictMod.MODID, bus=EventBusSubscriber.Bus.MOD)
public final class FarmsteadStructure extends Structure {
    public static final MapCodec<FarmsteadStructure> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            settingsCodec(i), Codec.intRange(0,1).fieldOf("kind").forGetter(s->s.kind)).apply(i,FarmsteadStructure::new));
    private static final StructureType<FarmsteadStructure> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=(context,tag)->new FarmPiece(tag);
    private static final ResourceKey<LootTable> LOOT=ResourceKey.create(Registries.LOOT_TABLE,id("chests/old_house_supplies"));
    private final int kind;
    public FarmsteadStructure(StructureSettings settings,int kind){super(settings);this.kind=kind;}
    public static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,path);}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent event){
        event.register(Registries.STRUCTURE_TYPE,id("farmstead"),()->TYPE);
        event.register(Registries.STRUCTURE_PIECE,id("farmstead"),()->PIECE);
    }
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext context){
        if(!(context.chunkGenerator() instanceof OldWorldChunkGenerator))return Optional.empty();
        int x=context.chunkPos().getMinBlockX(),z=context.chunkPos().getMinBlockZ(),min=1000,max=-1000;
        long seed=context.random().nextLong();int rotation=context.random().nextInt(4);
        var footprint=new FarmPiece(new BlockPos(x,0,z),kind,seed,rotation);
        var heights=new ArrayList<Integer>();
        // Noise-column queries only: /locate must never wait for adjacent FULL chunks.
        // Sample actual foundations and paths, not the unused corners of the rotation envelope.
        for(var local:blueprint(kind,seed).keySet()){
            if(local.getY()!=0)continue;
            var at=footprint.world(local);
            int y=context.chunkGenerator().getBaseHeight(at.getX(),at.getZ(),Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(),context.randomState())-1;
            min=Math.min(min,y);max=Math.max(max,y);
            if(min<context.chunkGenerator().getSeaLevel()+1||max-min>4)return Optional.empty();
            heights.add(y);
        }
        // Include the lane's exit: a doorway should not lead onto water or into a cliff.
        int previous=-1;
        for(int z1=13;z1<=20;z1++){
            var at=footprint.world(new BlockPos(4,0,z1));
            int y=context.chunkGenerator().getBaseHeight(at.getX(),at.getZ(),Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(),context.randomState())-1;
            if(y<context.chunkGenerator().getSeaLevel()+1||y<min-1||y>max+1
                    ||(z1==20&&Math.abs(y-previous)>1))return Optional.empty();
            previous=y;
        }
        heights.sort(Integer::compareTo);int floor=heights.get(heights.size()/2);
        if(floor+9>=context.heightAccessor().getMaxBuildHeight())return Optional.empty();
        var origin=new BlockPos(x,floor,z);
        var piece=new FarmPiece(origin,kind,seed,rotation);
        return Optional.of(new GenerationStub(piece.world(new BlockPos(4,1,5)),b->b.addPiece(piece)));
    }

    public static final class FarmPiece extends StructurePiece {
        private final BlockPos origin;
        private final int kind,rotation;
        private final long seed;
        private int residents;
        public FarmPiece(BlockPos origin,int kind,long seed,int rotation){
            super(PIECE,0,new BoundingBox(origin.getX()-2,origin.getY()-8,origin.getZ()-2,origin.getX()+21,origin.getY()+9,origin.getZ()+21));
            this.origin=origin.immutable();this.kind=kind;this.seed=seed;this.rotation=rotation;
        }
        public FarmPiece(CompoundTag tag){
            super(PIECE,tag);origin=BlockPos.of(tag.getLong("FarmOrigin"));kind=tag.getInt("FarmKind")&1;
            seed=tag.getLong("FarmSeed");rotation=tag.getInt("FarmRotation")&3;residents=tag.getInt("FarmResidents")&3;
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext context,CompoundTag tag){
            tag.putLong("FarmOrigin",origin.asLong());tag.putInt("FarmKind",kind);tag.putLong("FarmSeed",seed);
            tag.putInt("FarmRotation",rotation);tag.putInt("FarmResidents",residents);
        }
        public BlockPos world(BlockPos p){
            int x=p.getX(),z=p.getZ();
            return origin.offset(switch(rotation){case 1->19-z;case 2->19-x;case 3->z;default->x;},p.getY(),
                    switch(rotation){case 1->x;case 2->19-z;case 3->19-x;default->z;});
        }
        public int residentCount(){return 1+(int)(seed&1L);}
        public BlockPos residentPosition(int slot){return world(new BlockPos(slot==0?4:5,1,slot==0?4:6));}

        @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator generator,
                                         RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            var turn=Rotation.values()[rotation];
            var plan=blueprint(kind,seed);
            for(var entry:plan.entrySet()){
                var at=world(entry.getKey());if(!clip.isInside(at))continue;
                var state=entry.getValue().rotate(turn);
                if(entry.getKey().getY()==0&&!state.isAir()){
                    boolean house=entry.getKey().getX()<=10&&entry.getKey().getZ()<=11;
                    support(level,clip,at,house?ModBlocks.COBBLESTONE.get().defaultBlockState():ModBlocks.DIRT.get().defaultBlockState());
                }
                level.setBlock(at,state,2);
                if(state.is(RestorationContent.CHEST.get())&&level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity chest)
                    chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,id(kind==0?"chests/woodland_farm_supplies":"chests/stone_farm_supplies")),seed^at.asLong());
            }
            blendTerrain(level,generator,clip,plan);
            spawnResidents(level,clip);
        }
        private void put(WorldGenLevel level,BoundingBox clip,BlockPos local,BlockState state){
            var at=world(local);
            // Older saved pieces retain their old bounding box; do not write outside it.
            if(clip.isInside(at)&&getBoundingBox().isInside(at))level.setBlock(at,state,2);
        }
        private void support(WorldGenLevel level,BoundingBox clip,BlockPos at,BlockState state){
            for(int d=1;d<=8;d++){
                var below=at.below(d);
                if(!clip.isInside(below)||!getBoundingBox().isInside(below))continue;
                var existing=level.getBlockState(below);
                if(!existing.isAir()&&existing.getFluidState().isEmpty()&&!existing.canBeReplaced())break;
                level.setBlock(below,state,2);
            }
        }
        private int ground(WorldGenLevel level,ChunkGenerator generator,int x,int z){
            var at=world(new BlockPos(x,0,z));
            // OldWorldChunkGenerator reads its own seeded columns and does not use RandomState.
            // Real generation supplies that generator; the fallback is for the isolated fixture.
            return (generator==null?level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,at.getX(),at.getZ()):
                    generator.getBaseHeight(at.getX(),at.getZ(),Heightmap.Types.OCEAN_FLOOR_WG,level,null))-1-origin.getY();
        }
        private void blendTerrain(WorldGenLevel level,ChunkGenerator generator,BoundingBox clip,
                                  Map<BlockPos,BlockState> plan){
            var foundations=plan.entrySet().stream().filter(e->e.getKey().getY()==0&&!e.getValue().isAir())
                    .map(Map.Entry::getKey).toList();
            var grass=ModBlocks.GRASS_BLOCK.get().defaultBlockState();
            var earth=ModBlocks.DIRT.get().defaultBlockState();
            // A two-block grass apron follows the slope instead of making a rectangular high platform.
            for(int x=-2;x<=21;x++)for(int z=-2;z<=21;z++){
                int distance=3;
                for(var p:foundations)distance=Math.min(distance,Math.max(Math.abs(p.getX()-x),Math.abs(p.getZ()-z)));
                if(distance==0||distance>2)continue;
                var at=world(new BlockPos(x,0,z));if(!clip.isInside(at)||!getBoundingBox().isInside(at))continue;
                int natural=ground(level,generator,x,z),top=Mth.clamp(natural,-distance,distance);
                if(natural==top)continue;
                support(level,clip,world(new BlockPos(x,top,z)),earth);
                put(level,clip,new BlockPos(x,top,z),grass);
                for(int y=top+1;y<=Math.min(9,natural);y++){
                    var p=new BlockPos(x,y,z);var existing=plan.get(p);
                    if(existing==null||existing.isAir())put(level,clip,p,Blocks.AIR.defaultBlockState());
                }
            }
            // Three-wide entrance lane, with half-step stairs when it climbs/descends.
            int end=Mth.clamp(ground(level,generator,4,19),-6,6),previous=0;
            for(int z=13;z<=19;z++){
                int height=Math.round(end*(z-12)/7F),base=height;
                var surface=ModBlocks.GRAVEL.get().defaultBlockState();
                if(height!=previous){
                    if(height<previous)base++;
                    surface=HistoricalContent.COBBLE_STAIRS.get().defaultBlockState()
                            .setValue(StairBlock.FACING,height>previous?Direction.SOUTH:Direction.NORTH)
                            .rotate(Rotation.values()[rotation]);
                }
                for(int x=3;x<=5;x++){
                    support(level,clip,world(new BlockPos(x,base,z)),earth);
                    put(level,clip,new BlockPos(x,base,z),surface);
                    for(int y=base+1;y<=Math.min(9,Math.max(base+3,ground(level,generator,x,z)));y++)
                        put(level,clip,new BlockPos(x,y,z),Blocks.AIR.defaultBlockState());
                }
                previous=height;
            }
        }
        public synchronized void spawnResidents(WorldGenLevel level,BoundingBox clip){
            for(int slot=0;slot<residentCount();slot++){
                int bit=1<<slot;if((residents&bit)!=0)continue;
                var occupant = slot == 0 && HousePopulation.choosesWanderer(seed, 18)
                        ? HousePopulation.Occupant.WANDERER : HousePopulation.Occupant.RESIDENT;
                if(HousePopulation.spawn(level,clip,residentPosition(slot),world(new BlockPos(4,1,5)),
                        occupant,seed+slot*7823L))residents|=bit;
            }
        }
    }

    public static Map<BlockPos,BlockState> blueprint(int kind,long seed){
        var b=new Plan();var random=RandomSource.create(seed);
        var plank=ModBlocks.OAK_PLANKS.get().defaultBlockState();
        var cobble=ModBlocks.COBBLESTONE.get().defaultBlockState();
        var log=ModBlocks.OAK_LOG.get().defaultBlockState();
        int right=kind==0?8:7,back=kind==0?8:9;
        b.box(0,1,0,11,9,11,Blocks.AIR.defaultBlockState());
        b.box(1,0,1,right,0,back,cobble);
        b.box(2,0,2,right-1,0,back-1,plank);
        for(int y=1;y<=3;y++)for(int x=1;x<=right;x++)for(int z=1;z<=back;z++){
            if(x!=1&&x!=right&&z!=1&&z!=back)continue;
            boolean corner=(x==1||x==right)&&(z==1||z==back);
            b.put(x,y,z,corner?log:kind==0?plank:cobble);
        }
        for(int x=1;x<=right;x++){b.put(x,4,1,log.setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));b.put(x,4,back,log.setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));}
        for(int z=1;z<=back;z++){b.put(1,4,z,log.setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));b.put(right,4,z,log.setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));}
        // Overhanging, stair-built gable, not the old hut's flat lid.
        int roofWidth=right+2;
        for(int x=0;x<roofWidth;x++){
            int rise=Math.min(x,roofWidth-1-x),y=4+rise;
            var roof=(kind==0?ModBlocks.OAK_STAIRS.get():HistoricalContent.COBBLE_STAIRS.get()).defaultBlockState()
                    .setValue(StairBlock.FACING,x<roofWidth/2?Direction.EAST:Direction.WEST);
            for(int z=0;z<=back+1;z++)b.put(x,y,z,roof);
            for(int g=4;g<y;g++){b.put(x,g,1,kind==0?plank:cobble);b.put(x,g,back,kind==0?plank:cobble);}
        }
        for(int z:new int[]{3,6})for(int x:new int[]{1,right})b.put(x,2,z,ModBlocks.GLASS.get().defaultBlockState());
        for(int x:new int[]{2,right-1})b.put(x,2,back,ModBlocks.GLASS.get().defaultBlockState());
        b.door(4,1,back);
        b.bed(2,3,Blocks.RED_BED);b.bed(right-1,3,kind==0?Blocks.RED_BED:Blocks.WHITE_BED);
        b.put(2,1,back-2,Blocks.CRAFTING_TABLE.defaultBlockState());
        b.put(2,1,back-1,RestorationContent.CHEST.get().defaultBlockState().setValue(ChestBlock.FACING,Direction.EAST));
        b.put(right-1,2,4,Blocks.WALL_TORCH.defaultBlockState().setValue(WallTorchBlock.FACING,Direction.WEST));
        b.box(3,0,back+1,6,0,11,plank); // Porch and entrance route.
        if(kind==0){
            b.box(3,4,back+1,6,4,11,plank);
            for(int x:new int[]{3,6})for(int y=1;y<=3;y++)b.put(x,y,11,HistoricalContent.OAK_FENCE.get().defaultBlockState());
            b.put(3,1,6,Blocks.FURNACE.defaultBlockState().setValue(FurnaceBlock.FACING,Direction.SOUTH));
            b.put(6,1,6,ModBlocks.OAK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING,Direction.WEST));
            for(int x:new int[]{3,6})b.put(x,1,10,ModBlocks.OAK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH));
        }else{
            // An attached low workroom makes the stone cottage L-shaped.
            b.box(8,0,5,10,0,9,cobble);b.box(8,1,5,10,3,9,Blocks.AIR.defaultBlockState());
            for(int y=1;y<=3;y++)for(int x=8;x<=10;x++)for(int z=5;z<=9;z++)
                if(x==10||z==5||z==9)b.put(x,y,z,y==1?cobble:plank);
            b.box(7,1,6,7,2,7,Blocks.AIR.defaultBlockState());
            b.box(8,4,4,11,4,10,plank);
            b.put(10,2,7,ModBlocks.GLASS.get().defaultBlockState());
            var furnace=random.nextInt(3)==0?TechnicalRelics.LIT_FURNACE.get().getBlock():Blocks.FURNACE;
            b.put(9,1,5,furnace.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,Direction.SOUTH));
            b.put(9,1,8,History020Blocks.CLASSIC_STONECUTTER.get().defaultBlockState());
            b.box(9,5,5,9,7,5,cobble); // Low chimney, no smoke emitter or fake particles.
            b.box(8,0,10,10,0,10,cobble);
            b.box(8,1,10,10,1,10,log.setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
            b.put(9,2,10,log.setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
        }
        // Small fenced plot, five-source irrigation channel, four productive rows.
        b.box(12,1,2,18,5,8,Blocks.AIR.defaultBlockState());
        for(int x=12;x<=18;x++)for(int z=2;z<=8;z++){
            boolean edge=x==12||x==18||z==2||z==8;
            b.put(x,0,z,edge?log: x==15?Blocks.WATER.defaultBlockState():
                    ModBlocks.FARMLAND.get().defaultBlockState().setValue(FarmBlock.MOISTURE,7));
            b.put(x,-1,z,ModBlocks.DIRT.get().defaultBlockState());
            if(!edge&&x!=15){
                var crop=(kind==0?ModBlocks.WHEAT.get():x<15?ModBlocks.CARROTS.get():ModBlocks.POTATOES.get());
                b.put(x,1,z,crop.defaultBlockState().setValue(CropBlock.AGE,2+random.nextInt(6)));
            }
        }
        for(int x=11;x<=19;x++)for(int z=1;z<=9;z++){
            if(x!=11&&x!=19&&z!=1&&z!=9)continue;
            b.put(x,0,z,ModBlocks.GRASS_BLOCK.get().defaultBlockState());
            if(!(x==15&&z==9))b.put(x,1,z,HistoricalContent.OAK_FENCE.get().defaultBlockState());
        }
        for(int x=4;x<=15;x++)b.put(x,0,12,ModBlocks.GRAVEL.get().defaultBlockState());
        for(int z=9;z<=12;z++)b.put(15,0,z,ModBlocks.GRAVEL.get().defaultBlockState());
        // Fence edges and paths need headroom too, not only the house and crop rows.
        for(var at:new ArrayList<>(b.blocks.keySet())){
            if(at.getY()!=0)continue;
            for(int y=1;y<=5;y++)b.blocks.putIfAbsent(at.above(y),Blocks.AIR.defaultBlockState());
        }
        b.put(11,2,1,Blocks.TORCH.defaultBlockState());b.put(19,2,9,Blocks.TORCH.defaultBlockState());
        // WorldGenRegion does not perform normal neighbor updates. Bake fence joins
        // explicitly so the plot and porch don't appear as disconnected posts.
        for(var entry:b.blocks.entrySet()){
            var state=entry.getValue();if(!state.is(HistoricalContent.OAK_FENCE.get()))continue;
            var at=entry.getKey();
            for(var direction:Direction.Plane.HORIZONTAL){
                var neighbor=b.blocks.get(at.relative(direction));
                boolean joins=neighbor!=null&&!neighbor.isAir()
                        &&(neighbor.is(HistoricalContent.OAK_FENCE.get())||neighbor.isSolid());
                var property=switch(direction){
                    case NORTH->BlockStateProperties.NORTH;case SOUTH->BlockStateProperties.SOUTH;
                    case EAST->BlockStateProperties.EAST;default->BlockStateProperties.WEST;
                };
                state=state.setValue(property,joins);
            }
            entry.setValue(state);
        }
        return b.blocks;
    }
    private static final class Plan{
        final Map<BlockPos,BlockState> blocks=new LinkedHashMap<>();
        void put(int x,int y,int z,BlockState state){blocks.put(new BlockPos(x,y,z),state);}
        void box(int x0,int y0,int z0,int x1,int y1,int z1,BlockState state){
            for(int x=x0;x<=x1;x++)for(int y=y0;y<=y1;y++)for(int z=z0;z<=z1;z++)put(x,y,z,state);
        }
        void door(int x,int y,int z){
            var state=HistoricalContent.OAK_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH);
            put(x,y,z,state.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER));put(x,y+1,z,state.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER));
        }
        void bed(int x,int z,Block block){
            var state=block.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);
            put(x,1,z,state.setValue(BedBlock.PART,BedPart.FOOT));put(x,1,z-1,state.setValue(BedBlock.PART,BedPart.HEAD));
        }
    }
}
