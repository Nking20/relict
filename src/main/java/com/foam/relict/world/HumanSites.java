package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.history.HousePopulation;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class HumanSites extends Structure {
    private static final String ID="human_site";
    public static final MapCodec<HumanSites> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            settingsCodec(i),Codec.intRange(0,2).fieldOf("kind").forGetter(s->s.kind)).apply(i,HumanSites::new));
    private static final StructureType<HumanSites> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=(context,tag)->new SitePiece(tag);
    private final int kind;
    private HumanSites(StructureSettings settings,int kind){super(settings);this.kind=kind;}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.STRUCTURE_TYPE,FarmsteadStructure.id(ID),()->TYPE);
        e.register(Registries.STRUCTURE_PIECE,FarmsteadStructure.id(ID),()->PIECE);
    }
    private record House(int x,int z,int width,int depth,int stories){}
    private static final List<List<House>> PLANS=List.of(
            List.of(new House(6,4,17,13,2)),
            List.of(new House(2,3,9,8,1),new House(20,3,8,8,1),new House(3,18,10,9,1)),
            List.of(new House(2,2,9,10,1)));
    private static final int[] WIDTH={29,31,13}, DEPTH={25,31,15};
    @Override public Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        if(!(c.chunkGenerator() instanceof OldWorldChunkGenerator gen))return Optional.empty();
        int x=c.chunkPos().getMiddleBlockX()-WIDTH[kind]/2,z=c.chunkPos().getMiddleBlockZ()-DEPTH[kind]/2;
        var area=new BoundingBox(x,0,z,x+WIDTH[kind]-1,127,z+DEPTH[kind]-1);
        if(!TutorialRuinStructure.clearOfLandmarks(gen,area))return Optional.empty();
        int lo=Integer.MAX_VALUE,hi=Integer.MIN_VALUE;
        for(int u=0;;u=Math.min(u+4,WIDTH[kind]-1)){
            for(int v=0;;v=Math.min(v+4,DEPTH[kind]-1)){
                int y=gen.getBaseHeight(x+u,z+v,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState())-1;
                lo=Math.min(lo,y);hi=Math.max(hi,y);
                if(lo<=gen.getSeaLevel()||hi-lo>5)return Optional.empty();
                if(v==DEPTH[kind]-1)break;
            }
            if(u==WIDTH[kind]-1)break;
        }
        if(hi+11>=c.heightAccessor().getMaxBuildHeight())return Optional.empty();
        var origin=new BlockPos(x,(lo+hi)/2,z);
        var piece=new SitePiece(origin,kind,c.random().nextLong());
        return Optional.of(new GenerationStub(origin.offset(WIDTH[kind]/2,1,DEPTH[kind]/2),b->b.addPiece(piece)));
    }

    static final class SitePiece extends StructurePiece {
        private final BlockPos origin;
        private final int kind;
        private final long seed;
        private final int version;
        private int residents;
        private int containers;
        private int supplies;
        SitePiece(BlockPos p,int kind,long seed){
            super(PIECE,0,new BoundingBox(p.getX(),p.getY()-5,p.getZ(),p.getX()+WIDTH[kind]-1,p.getY()+11,p.getZ()+DEPTH[kind]-1));
            this.origin=p;this.kind=kind;this.seed=seed;this.version=2;
        }
        SitePiece(CompoundTag nbt){
            super(PIECE,nbt);origin=BlockPos.of(nbt.getLong("Origin"));
            kind=Math.clamp(nbt.getInt("Layout"),0,2);seed=nbt.getLong("Seed");residents=nbt.getInt("Residents");
            version=nbt.getInt("SiteVersion");containers=nbt.getInt("Containers");supplies=nbt.getInt("Supplies");
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag nbt){
            nbt.putLong("Origin",origin.asLong());nbt.putInt("Layout",kind);nbt.putLong("Seed",seed);nbt.putInt("Residents",residents);
            nbt.putInt("SiteVersion",version);nbt.putInt("Containers",containers);nbt.putInt("Supplies",supplies);
        }
        private void put(WorldGenLevel level,BoundingBox clip,int x,int y,int z,BlockState state){
            var at=origin.offset(x,y,z);
            if(clip.isInside(at)&&getBoundingBox().isInside(at)&&level.getBlockEntity(at)==null)level.setBlock(at,state,2);
        }
        private void floor(WorldGenLevel level,BoundingBox clip,int x,int z,BlockState state){
            floor(level,clip,x,z,state,Block.UPDATE_CLIENTS);
        }
        private void floor(WorldGenLevel level,BoundingBox clip,int x,int z,BlockState state,int flags){
            var at=origin.offset(x,0,z);if(!clip.isInside(at))return;
            for(int d=1;d<=5;d++){
                var below=level.getBlockState(at.below(d));
                if(!below.isAir()&&!below.canBeReplaced()&&below.getFluidState().isEmpty())break;
                put(level,clip,x,-d,z,ModBlocks.COBBLESTONE.get().defaultBlockState());
            }
            if(getBoundingBox().isInside(at)&&level.getBlockEntity(at)==null)level.setBlock(at,state,flags);
        }
        @Override public synchronized void postProcess(WorldGenLevel level,StructureManager manager,net.minecraft.world.level.chunk.ChunkGenerator gen,
                           RandomSource rng,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            for(int i=0;i<PLANS.get(kind).size();i++){
                House h=PLANS.get(kind).get(i);
                build(level,clip,h);
                if(version>=1) {
                    chest(level,clip,h.x+h.width-2,1,h.z+1,i);
                    if(kind==0) {
                        furnishManor(level,clip,h);
                        chest(level,clip,h.x+13,5,h.z+2,3);
                    }
                }
            }
            var gravel=ModBlocks.GRAVEL.get().defaultBlockState();
            int mid=WIDTH[kind]/2;
            for(int z=0;z<DEPTH[kind];z++)for(int x=0;x<WIDTH[kind];x++){
                boolean path=kind==1?(x>=13&&x<=17||z>=12&&z<=15):Math.abs(x-mid)<=1&&(kind==0?z>=17:z>=12);
                if(path){
                    floor(level,clip,x,z,gravel);
                    for(int y=1;y<=3;y++)put(level,clip,x,y,z,Blocks.AIR.defaultBlockState());
                }
            }
            if(kind==0){
                for(int x=2;x<=26;x++)if(x<mid-1||x>mid+1)put(level,clip,x,1,23,Blocks.OAK_FENCE.defaultBlockState());
                for(int z=18;z<=23;z++)for(int x:new int[]{2,26})put(level,clip,x,1,z,Blocks.OAK_FENCE.defaultBlockState());
                for(int x=5;x<=9;x++)for(int z=18;z<=21;z++)
                    if(version<2||x<6||x>8||z<19)floor(level,clip,x,z,ModBlocks.DIRT.get().defaultBlockState(),
                            version<2?Block.UPDATE_CLIENTS:Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE);
            }
            if(version>=2)stockYard(level,clip);
            spawn(level,clip);
        }
        private boolean stockCell(WorldGenLevel level,BoundingBox clip,int x,int y,int z,int bit){
            var at=origin.offset(x,y,z);
            if((supplies&(1<<bit))!=0||!clip.isInside(at)||!getBoundingBox().isInside(at)
                    ||level.getBlockEntity(at)!=null)return false;
            supplies|=1<<bit;
            return true;
        }
        private void stockYard(WorldGenLevel level,BoundingBox clip){
            if(kind<2){
                int startX=kind==0?6:23,startZ=kind==0?19:18;
                for(int dx=0;dx<3;dx++)for(int dz=0;dz<3;dz++){
                    int x=startX+dx,z=startZ+dz;
                    if(!stockCell(level,clip,x,0,z,dx*3+dz))continue;
                    // Layout may run before the light engine has built this chunk's light. Prevent neighboring
                    // unfinished columns from revalidating (and removing) already placed crops as too dark.
                    int flags=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE;
                    for(int y=2;y<=6;y++){
                        var at=origin.offset(x,y,z);
                        if(clip.isInside(at)&&level.getBlockEntity(at)==null)
                            level.setBlock(at,Blocks.AIR.defaultBlockState(),flags);
                    }
                    boolean irrigation=dx==1&&dz==1;
                    floor(level,clip,x,z,irrigation?Blocks.WATER.defaultBlockState()
                            :ModBlocks.FARMLAND.get().defaultBlockState().setValue(FarmBlock.MOISTURE,7),flags);
                    var plant=origin.offset(x,1,z);
                    if(clip.isInside(plant)&&level.getBlockEntity(plant)==null)
                        level.setBlock(plant,irrigation?Blocks.AIR.defaultBlockState()
                                :ModBlocks.WHEAT.get().defaultBlockState().setValue(CropBlock.AGE,7),flags);
                }
                // Small lamp post lights the entire plot, including under an overhanging tree or slope.
                int lampX=startX-1,lampZ=startZ+1;
                if(stockCell(level,clip,lampX,1,lampZ,11)){
                    int flags=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE;
                    floor(level,clip,lampX,lampZ,ModBlocks.DIRT.get().defaultBlockState(),flags);
                    var post=origin.offset(lampX,1,lampZ);
                    level.setBlock(post,Blocks.OAK_FENCE.defaultBlockState(),flags);
                    if(clip.isInside(post.above())&&level.getBlockEntity(post.above())==null)
                        level.setBlock(post.above(),Blocks.LANTERN.defaultBlockState(),flags);
                }
                for(int i=0;i<2;i++){
                    int x=kind==0?11:27,z=startZ+i;
                    if(stockCell(level,clip,x,1,z,9+i)){
                        floor(level,clip,x,z,ModBlocks.DIRT.get().defaultBlockState());
                        put(level,clip,x,1,z,Blocks.HAY_BLOCK.defaultBlockState());
                    }
                }
            }else{
                // Short loading rails and exposed seam in a side yard, away from doorway and residents.
                for(int x=0;x<2;x++)for(int z=7;z<=8;z++){
                    if(!stockCell(level,clip,x,1,z,x*2+z-7))continue;
                    floor(level,clip,x,z,ModBlocks.COBBLESTONE.get().defaultBlockState());
                    put(level,clip,x,1,z,z==7?ModBlocks.COAL_ORE.get().defaultBlockState()
                            :Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE,
                                    net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
                }
            }
        }
        private void build(WorldGenLevel level,BoundingBox clip,House h){
            var stone=ModBlocks.COBBLESTONE.get().defaultBlockState();
            var wood=ModBlocks.OAK_PLANKS.get().defaultBlockState();
            var log=ModBlocks.OAK_LOG.get().defaultBlockState();
            var glass=ModBlocks.GLASS.get().defaultBlockState();
            int door=h.width/2,wall=h.stories*4;
            for(int x=0;x<h.width;x++)for(int z=0;z<h.depth;z++){
                boolean edge=x==0||z==0||x==h.width-1||z==h.depth-1, corner=(x==0||x==h.width-1)&&(z==0||z==h.depth-1);
                floor(level,clip,h.x+x,h.z+z,edge?stone:wood);
                for(int y=1;y<=wall;y++){
                    BlockState state=Blocks.AIR.defaultBlockState();
                    if(edge){
                        state=corner?log:y==1||kind==2?stone:wood;
                        if(!corner&&y%4==2&&(x+z)%3==1)state=glass;
                        if(version>=1&&kind==0&&!corner&&(y==4||y==8||((z==0||z==h.depth-1)?x%5==0:z%4==0)))
                            state=(y==4||y==8)?log.setValue(RotatedPillarBlock.AXIS,
                                    z==0||z==h.depth-1?Direction.Axis.X:Direction.Axis.Z):log;
                        if(z==h.depth-1&&x==door&&y<=2)
                            state=Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH)
                                    .setValue(DoorBlock.HALF,y==1?DoubleBlockHalf.LOWER:DoubleBlockHalf.UPPER);
                    }else if(y==4&&h.stories==2&&(x!=2||z<2||z>6))state=wood;
                    put(level,clip,h.x+x,y,h.z+z,state);
                }
                int edgeDistance=Math.min(x,h.width-1-x);
                int roof=wall+1+Math.min(2,edgeDistance);
                for(int y=wall+1;y<roof;y++)put(level,clip,h.x+x,y,h.z+z,
                        z==0||z==h.depth-1?wood:Blocks.AIR.defaultBlockState());
                BlockState roofState=x==0||x==h.width-1?stone:wood;
                if(version>=1&&kind==0&&edgeDistance<2)roofState=Blocks.OAK_STAIRS.defaultBlockState()
                        .setValue(StairBlock.FACING,x<h.width/2?Direction.EAST:Direction.WEST);
                put(level,clip,h.x+x,roof,h.z+z,roofState);
            }
            if(h.stories==2){
                for(int step=0;step<4;step++)put(level,clip,h.x+2,step+1,h.z+6-step,
                        Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,Direction.NORTH));
                put(level,clip,h.x+6,5,h.z+2,Blocks.BOOKSHELF.defaultBlockState());
                put(level,clip,h.x+7,5,h.z+2,Blocks.BOOKSHELF.defaultBlockState());
                put(level,clip,h.x+6,5,h.z+3,Blocks.CRAFTING_TABLE.defaultBlockState());
            }
            put(level,clip,h.x+1,1,h.z+1,kind==2?Blocks.FURNACE.defaultBlockState():Blocks.CRAFTING_TABLE.defaultBlockState());
            if(version==0)put(level,clip,h.x+h.width-2,1,h.z+1,Blocks.CHEST.defaultBlockState());
            put(level,clip,h.x+3,1,h.z+3,Blocks.TORCH.defaultBlockState());
            if(h.stories==2)put(level,clip,h.x+9,5,h.z+4,Blocks.TORCH.defaultBlockState());
        }
        private static final List<String> CHESTS=List.of("human_manor","human_hamlet","human_mining_house");
        private void chest(WorldGenLevel level,BoundingBox clip,int x,int y,int z,int slot){
            var at=origin.offset(x,y,z);
            int bit=1<<slot;
            if((containers&bit)!=0||!clip.isInside(at)||level.getBlockEntity(at)!=null)return;
            put(level,clip,x,y,z,Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,Direction.SOUTH));
            if(level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity chest){
                chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                        FarmsteadStructure.id("chests/"+CHESTS.get(kind))),seed^at.asLong());
                chest.setChanged();
                containers|=bit;
            }
        }
        private void furnishManor(WorldGenLevel level,BoundingBox clip,House h){
            var beam=ModBlocks.OAK_LOG.get().defaultBlockState();
            var plaster=ModBlocks.OAK_PLANKS.get().defaultBlockState();
            // The three-wide central hall joins an open kitchen/dining area below and two bedrooms above.
            for(int y:new int[]{1,5})for(int x:new int[]{6,10})for(int z=1;z<=11;z++){
                int arch=x==6?7:6;
                for(int dy=0;dy<3;dy++){
                    if(Math.abs(z-arch)<=1&&dy<2)continue;
                    if(z==5&&(y==1||x==6)&&dy<2)continue; // protect existing resident spawn slots
                    put(level,clip,h.x+x,y+dy,h.z+z,z%4==1?beam:plaster);
                }
            }
            put(level,clip,h.x+1,1,h.z+2,Blocks.FURNACE.defaultBlockState());
            put(level,clip,h.x+2,1,h.z+2,Blocks.CAULDRON.defaultBlockState());
            for(int x=12;x<=14;x++)put(level,clip,h.x+x,1,h.z+8,Blocks.OAK_SLAB.defaultBlockState());
            for(int x:new int[]{12,14})for(int z:new int[]{7,9})put(level,clip,h.x+x,1,h.z+z,
                    Blocks.OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING,z==7?Direction.SOUTH:Direction.NORTH));
            for(int x:new int[]{4,12})for(int z:new int[]{2,9}){
                for(int part=0;part<2;part++)put(level,clip,h.x+x,5,h.z+z+part,Blocks.WHITE_BED.defaultBlockState()
                        .setValue(BedBlock.FACING,Direction.SOUTH).setValue(BedBlock.PART,part==0?BedPart.FOOT:BedPart.HEAD));
                put(level,clip,h.x+x+1,5,h.z+z,Blocks.TORCH.defaultBlockState());
            }
            for(int z=1;z<=3;z++)put(level,clip,h.x+14,5,h.z+z,Blocks.BOOKSHELF.defaultBlockState());
            put(level,clip,h.x+8,3,h.z+9,Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));
        }
        private synchronized void spawn(WorldGenLevel level,BoundingBox clip){
            int slot=0;
            for(var h:PLANS.get(kind)){
                int count=kind==0?4+(int)Math.floorMod(seed,3):2+(int)Math.floorMod(seed+h.x,2);
                for(int i=0;i<count;i++,slot++){
                    int bit=1<<slot;
                    if((residents&bit)!=0)continue;
                    var at=origin.offset(h.x+(kind==0?4:2)+i,kind==0&&i>=3?5:1,h.z+5);
                    var home=origin.offset(h.x+h.width/2,1,h.z+h.depth-2);
                    if(HousePopulation.spawn(level,clip,at,home,HousePopulation.Occupant.RESIDENT,seed+slot*7823L))residents|=bit;
                }
            }
        }
    }
}
