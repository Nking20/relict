package com.foam.relict.addition;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.history.HousePopulation;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.OldWorldChunkGenerator;
import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Small, locate-able ruins. All block reads/collisions stay inside WorldGenLevel. */
@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class OldRuinStructure extends Structure {
    public static final MapCodec<OldRuinStructure> CODEC=RecordCodecBuilder.mapCodec(i->i.group(settingsCodec(i),Codec.BOOL.fieldOf("grave").forGetter((OldRuinStructure s)->s.grave)).apply(i,OldRuinStructure::new));
    private static final StructureType<OldRuinStructure> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=(context,tag)->new RuinPiece(tag);
    private final boolean grave;
    public OldRuinStructure(StructureSettings settings,boolean grave){super(settings);this.grave=grave;}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.STRUCTURE_TYPE,AdditionContent.id("old_ruin"),()->TYPE);
        e.register(Registries.STRUCTURE_PIECE,AdditionContent.id("old_ruin"),()->PIECE);
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        if(!(c.chunkGenerator() instanceof OldWorldChunkGenerator))return Optional.empty();
        int x=c.chunkPos().getMinBlockX()+3,z=c.chunkPos().getMinBlockZ()+3,min=1000,max=-1000,size=grave?6:8;
        for(int dx:new int[]{0,size/2,size})for(int dz:new int[]{0,size/2,size}){
            int height=c.chunkGenerator().getBaseHeight(x+dx,z+dz,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState())-1;
            min=Math.min(min,height);max=Math.max(max,height);
        }
        if(min<c.chunkGenerator().getSeaLevel()+1||max-min>(grave?3:2)||max+6>=c.heightAccessor().getMaxBuildHeight())return Optional.empty();
        var origin=new BlockPos(x,max,z);return Optional.of(new GenerationStub(origin,b->b.addPiece(new RuinPiece(origin,c.random().nextLong(),grave,c.random().nextInt(4)))));
    }
    public static final class RuinPiece extends StructurePiece {
        private final BlockPos origin;private final long seed;private final boolean grave;private final int rotation;
        private boolean npcOccupant,wobblyOccupant;
        public RuinPiece(BlockPos p,long seed,boolean grave,int rotation){super(PIECE,0,new BoundingBox(p.getX(),p.getY()-4,p.getZ(),p.getX()+8,p.getY()+5,p.getZ()+8));this.origin=p.immutable();this.seed=seed;this.grave=grave;this.rotation=rotation;}
        public RuinPiece(CompoundTag n){
            super(PIECE,n);origin=BlockPos.of(n.getLong("RuinOrigin"));seed=n.getLong("RuinSeed");grave=n.getBoolean("Grave");rotation=n.getInt("RuinRotation")&3;
            boolean legacy=n.getBoolean("OccupantsAdded");
            npcOccupant=n.contains("NpcOccupantAdded")?n.getBoolean("NpcOccupantAdded"):legacy;
            wobblyOccupant=n.contains("WobblyOccupantAdded")?n.getBoolean("WobblyOccupantAdded"):legacy;
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag n){
            n.putLong("RuinOrigin",origin.asLong());n.putLong("RuinSeed",seed);n.putBoolean("Grave",grave);n.putInt("RuinRotation",rotation);
            n.putBoolean("NpcOccupantAdded",npcOccupant);n.putBoolean("WobblyOccupantAdded",wobblyOccupant);
        }
        public BlockPos world(BlockPos p){int x=p.getX(),z=p.getZ();return origin.offset(switch(rotation){case 1->8-z;case 2->8-x;case 3->z;default->x;},p.getY(),switch(rotation){case 1->x;case 2->8-z;case 3->8-x;default->z;});}
        /** One stable layout per seed, not fresh randomness each chunk/reload. */
        public static void emit(boolean grave,long seed,BiConsumer<BlockPos,BlockState> put){
            var moss=ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState();var cobble=ModBlocks.COBBLESTONE.get().defaultBlockState();
            var plank=ModBlocks.OAK_PLANKS.get().defaultBlockState();var log=ModBlocks.OAK_LOG.get().defaultBlockState();
            var air=Blocks.AIR.defaultBlockState();var random=RandomSource.create(seed);
            if(grave){
                for(int x=2;x<=4;x++)for(int z=2;z<=5;z++)put.accept(new BlockPos(x,0,z),random.nextInt(4)==0?cobble:moss);
                for(int x=2;x<=4;x++)put.accept(new BlockPos(x,1,1),moss);
                put.accept(new BlockPos(3,2,1),moss);put.accept(new BlockPos(3,1,5),moss);return;
            }
            for(int x=0;x<9;x++)for(int z=0;z<9;z++){
                put.accept(new BlockPos(x,0,z),(x==0||z==0||x==8||z==8)?moss:plank);
                for(int y=1;y<=4;y++){
                    boolean corner=(x==0||x==8)&&(z==0||z==8);
                    boolean wall=x==0||x==8||z==0||z==8;
                    boolean door=z==8&&(x==4||x==5)&&y<=3;
                    boolean window=(x==0||x==8)&&(z==3||z==4)&&(y==2||y==3);
                    boolean hole=random.nextInt(9)==0;
                    put.accept(new BlockPos(x,y,z),corner?log:wall&&!door&&!window&&!hole?(y==1?moss:plank):air);
                }
                // Broken roof with one large missing patch, not random floating debris.
                if(!(x>=3&&x<=6&&z>=2&&z<=5))put.accept(new BlockPos(x,5,z),plank);
            }
        }
        @Override public void postProcess(WorldGenLevel l,StructureManager manager,ChunkGenerator generator,RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            emit(grave,seed,(p,state)->{
                var q=world(p);if(clip.isInside(q))l.setBlock(q,state,2);
                if(p.getY()==0&&!state.isAir())for(int down=1;down<=4;down++){
                    var support=q.below(down);if(!clip.isInside(support))continue;
                    if(!l.getBlockState(support).isAir()&&l.getFluidState(support).isEmpty())break;
                    l.setBlock(support,ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState(),2);
                }
            });
            if(!grave)spawnOccupants(l,clip);
        }
        public synchronized void spawnOccupants(WorldGenLevel l,BoundingBox clip){
            if(grave)return;
            var home=world(new BlockPos(4,1,4));
            if(!wobblyOccupant&&clip.isInside(home))wobblyOccupant=spawnClassicBoat(l,home);
            if(npcOccupant)return;
            var kind=HousePopulation.select(seed,true,0);
            var at=kind==HousePopulation.Occupant.ANOMALY&&(seed&1L)==0
                    ?world(new BlockPos(4,1,8)):world(new BlockPos(3,1,6));
            npcOccupant=HousePopulation.spawn(l,clip,at,home,kind,seed);
        }
        private boolean spawnClassicBoat(WorldGenLevel l,BlockPos seat){
            var boat=AdditionContent.BOAT.get().create(l.getLevel());var human=HistoricalContent.HUMAN.get().create(l.getLevel());
            if(boat==null||human==null)return false;
            boat.moveTo(seat.getX()+.5,seat.getY(),seat.getZ()+.5,rotation*90F,0);
            human.moveTo(seat.getX()+.5,seat.getY()+.35,seat.getZ()+.5,rotation*90F,0);human.setPersistenceRequired();
            if(!l.noCollision(boat)||!l.noCollision(human)||!human.startRiding(boat,true))return false;
            if(l.addFreshEntity(boat)){
                if(l.addFreshEntity(human))return true;
                human.removeVehicle();boat.discard();
            }else human.removeVehicle();
            return false;
        }
    }
}
