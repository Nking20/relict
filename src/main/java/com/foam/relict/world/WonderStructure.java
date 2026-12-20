package com.foam.relict.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import static com.foam.relict.world.FarmsteadStructure.id;

@EventBusSubscriber(modid="relict",bus=EventBusSubscriber.Bus.MOD)
public final class WonderStructure extends Structure {
    private static final MapCodec<WonderStructure> CODEC=RecordCodecBuilder.mapCodec(i->i.group(
            settingsCodec(i),Codec.intRange(0,3).fieldOf("kind").forGetter(s->s.kind)).apply(i,WonderStructure::new));
    private static final StructureType<WonderStructure> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=(context,tag)->new Piece(tag);
    private static final OldWonders.Kind[] TYPES={OldWonders.Kind.MOAI,OldWonders.Kind.QANAT,OldWonders.Kind.DOLMEN,OldWonders.Kind.MOSAIC};
    private final int kind;
    private WonderStructure(StructureSettings settings,int kind){super(settings);this.kind=kind;}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent event){
        event.register(Registries.STRUCTURE_TYPE,id("wonder"),()->TYPE);
        event.register(Registries.STRUCTURE_PIECE,id("wonder"),()->PIECE);
    }
    private static int height(GenerationContext c,int x,int z){
        return c.chunkGenerator().getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState());
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        var gen=c.chunkGenerator();
        var center=c.chunkPos().getBlockAt(8,0,8);
        int x=center.getX(),z=center.getZ(),sea=gen.getSeaLevel();
        // Vanilla /place supplies an unrestricted predicate. None of these four sites includes overworld plains.
        boolean manual=c.validBiome().test(c.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.PLAINS));
        if(!manual&&!c.validBiome().test(c.biomeSource().getNoiseBiome(x>>2,16,z>>2,c.randomState().sampler())))return Optional.empty();
        int ground=height(c,x,z);
        int y=Math.max(ground,c.heightAccessor().getMinBuildHeight()+(kind==1?10:kind==2?6:1));
        Direction front=manual?Direction.NORTH:Direction.from2DDataValue(c.random().nextInt(4));
        if(!manual){
            if(!(gen instanceof OldWorldChunkGenerator old))return Optional.empty();
            if(kind==0){
                if(y<sea-15||y>sea+44)return Optional.empty();
                int highest=Integer.MIN_VALUE;
                for(var side:Direction.Plane.HORIZONTAL){
                    var probe=center.relative(side,16);
                    int h=height(c,probe.getX(),probe.getZ());
                    if(h>highest){highest=h;front=side;}
                }
                if(highest<sea-12)return Optional.empty();
            }else if(y<sea)return Optional.empty();
            if(!TutorialRuinStructure.clearOfLandmarks(old,new BoundingBox(x-14,0,z-14,x+14,128,z+14)))return Optional.empty();
            int reach=kind==1?12:kind==0?13:kind==3?7:4;
            int tolerance=kind==0?6:4;
            for(int i=-reach;i<=reach;i+=3)for(int k=-4;k<=4;k+=2){
                var sample=center.relative(front.getCounterClockWise(),i).relative(front,k);
                int sx=sample.getX(),sz=sample.getZ();
                if(PotatoRegion.contains(c.biomeSource().getNoiseBiome(sx>>2,16,sz>>2,c.randomState().sampler())))return Optional.empty();
                int h=height(c,sx,sz);
                if(Math.abs(h-y)>tolerance||kind!=0&&h<sea)return Optional.empty();
            }
        }
        if(y+18>=c.heightAccessor().getMaxBuildHeight())return Optional.empty();
        var at=center.atY(y);
        int span=kind==1?12:kind==0?13:7;
        int dx=front.getAxis()==Direction.Axis.Z?span:7,dz=front.getAxis()==Direction.Axis.X?span:7;
        var box=new BoundingBox(x-dx,Math.max(y-10,c.heightAccessor().getMinBuildHeight()),z-dz,x+dx,y+18,z+dz);
        var piece=new Piece(box,at,kind,front,c.random().nextLong(),!manual&&y<sea);
        return Optional.of(new GenerationStub(at,b->b.addPiece(piece)));
    }

    private static final class Piece extends StructurePiece {
        final int kind;
        final BlockPos at;
        final Direction front;
        final long seed;
        final boolean drowned;
        final boolean groupedMoai;
        Piece(BoundingBox box,BlockPos at,int kind,Direction front,long seed,boolean drowned){
            super(PIECE,0,box);
            this.kind=kind;this.at=at;this.front=front;this.seed=seed;this.drowned=drowned;
            groupedMoai=kind==0;
        }
        Piece(CompoundTag tag){
            super(PIECE,tag);
            at=BlockPos.of(tag.getLong("Anchor"));kind=tag.getInt("Wonder");
            front=Direction.from2DDataValue(tag.getInt("Front"));seed=tag.getLong("Pattern");drowned=tag.getBoolean("Drowned");
            groupedMoai=tag.getBoolean("GroupedMoai");
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag){
            tag.putLong("Anchor",at.asLong());tag.putInt("Wonder",kind);
            tag.putInt("Front",front.get2DDataValue());tag.putLong("Pattern",seed);tag.putBoolean("Drowned",drowned);
            if(groupedMoai)tag.putBoolean("GroupedMoai",true);
        }
        @Override public void postProcess(WorldGenLevel level,StructureManager manager,ChunkGenerator gen,RandomSource random,
                BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            OldWonders.build(level,at,front,TYPES[kind],RandomSource.create(seed),drowned,clip,groupedMoai);
        }
    }
}
