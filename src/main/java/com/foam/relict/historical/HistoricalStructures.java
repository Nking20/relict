package com.foam.relict.historical;

import com.foam.relict.RelictMod;
import com.foam.relict.world.OldStrongholdStructure;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import java.util.Random;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.levelgen.structure.placement.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class HistoricalStructures {
    private HistoricalStructures(){}
    private static final StructureType<Pyramid> PYRAMID=()->Pyramid.CODEC;
    private static final StructurePieceType PYRAMID_PIECE=(c,t)->new PyramidPiece(t);
    private static final StructurePieceType PILLAR_PIECE=(c,t)->new PillarPiece(t);
    private static final StructurePlacementType<GridPlacement> GRID=()->GridPlacement.CODEC;
    private static ResourceLocation id(String p){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,p);}
    @SubscribeEvent public static void register(RegisterEvent e){
        e.register(Registries.STRUCTURE_TYPE,id("brick_pyramid"),()->PYRAMID);
        e.register(Registries.STRUCTURE_TYPE,id("marked_stronghold"),()->OldStrongholdStructure.TYPE);
        e.register(Registries.STRUCTURE_PIECE,id("brick_pyramid"),()->PYRAMID_PIECE);
        e.register(Registries.STRUCTURE_PIECE,id("glass_pillar"),()->PILLAR_PIECE);
        e.register(Registries.STRUCTURE_PIECE,id("old_stronghold_piece"),()->com.foam.relict.world.OldStrongholdPiece.TYPE);
        e.register(Registries.STRUCTURE_PLACEMENT,id("infdev_grid"),()->GRID);
    }
    /** Infdev227: cell RNG deliberately excludes the world seed. First center = (502,553). */
    public static BlockPos pyramidCenter(int cellX,int cellZ){
        Random r=new Random((long)cellX+(long)cellZ*13871);
        return new BlockPos(cellX*1024+128+r.nextInt(512),0,cellZ*1024+128+r.nextInt(512));
    }
    public static final class GridPlacement extends RandomSpreadStructurePlacement {
        public static final MapCodec<GridPlacement> CODEC=MapCodec.unit(GridPlacement::new);
        public GridPlacement(){super(64,0,RandomSpreadType.LINEAR,0);}
        // Native /locate only visits concentric-ring and random-spread placements.
        // Adapt its candidate API, while keeping Infdev's seed-independent grid.
        @Override public ChunkPos getPotentialStructureChunk(long ignoredSeed,int x,int z){
            BlockPos center=pyramidCenter(Math.floorDiv(x,64),Math.floorDiv(z,64));
            return new ChunkPos(center.getX()>>4,center.getZ()>>4);
        }
        @Override public BlockPos getLocatePos(ChunkPos chunk){return pyramidCenter(Math.floorDiv(chunk.x,64),Math.floorDiv(chunk.z,64)).atY(64);}
        @Override protected boolean isPlacementChunk(ChunkGeneratorStructureState s,int x,int z){
            if(x<0||z<0)return false;BlockPos center=pyramidCenter(x/64,z/64);
            return x==(center.getX()>>4)&&z==(center.getZ()>>4);
        }
        @Override public StructurePlacementType<?> type(){return GRID;}
    }
    public static final class Pyramid extends Structure {
        public static final MapCodec<Pyramid> CODEC=simpleCodec(Pyramid::new);
        public Pyramid(StructureSettings settings){super(settings);}
        @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
            if(c.chunkPos().x<0||c.chunkPos().z<0)return Optional.empty();
            BlockPos center=pyramidCenter(c.chunkPos().x/64,c.chunkPos().z/64);
            int top=Math.min(c.heightAccessor().getMaxBuildHeight()-1,c.heightAccessor().getMinBuildHeight()+127);
            return Optional.of(new GenerationStub(center.atY(top),b->b.addPiece(new PyramidPiece(center.getX(),center.getZ(),c.heightAccessor().getMinBuildHeight(),top))));
        }
        @Override public StructureType<?> type(){return PYRAMID;}
    }
    public static final class PyramidPiece extends StructurePiece {
        private final int centerX,centerZ,top;
        public PyramidPiece(int x,int z,int min,int top){super(PYRAMID_PIECE,0,new BoundingBox(x-127,min,z-127,x+127,top,z+127));centerX=x;centerZ=z;this.top=top;}
        public PyramidPiece(CompoundTag t){super(PYRAMID_PIECE,t);centerX=t.getInt("CenterX");centerZ=t.getInt("CenterZ");top=t.getInt("Top");}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag t){t.putInt("CenterX",centerX);t.putInt("CenterZ",centerZ);t.putInt("Top",top);}
        @Override public void postProcess(WorldGenLevel l,StructureManager m,ChunkGenerator g,RandomSource r,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            for(int x=Math.max(clip.minX(),boundingBox.minX());x<=Math.min(clip.maxX(),boundingBox.maxX());x++)
                for(int z=Math.max(clip.minZ(),boundingBox.minZ());z<=Math.min(clip.maxZ(),boundingBox.maxZ());z++){
                    int cap=top-Math.max(Math.abs(x-centerX),Math.abs(z-centerZ));
                    // Ground conformity is per column; ocean water is replaced down to the seabed.
                    int floor=l.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z);
                    if(x==centerX&&z==centerZ&&cap>floor){
                        var apex=new BlockPos(x,cap,z);
                        if(clip.isInside(apex)&&l.isEmptyBlock(apex))
                            l.setBlock(apex,com.foam.relict.prim.PrimContent.MINI_PYRAMID.get().defaultBlockState(),2);
                    }
                    for(int y=Math.max(floor,l.getMinBuildHeight());y<=cap;y++){
                        BlockPos p=new BlockPos(x,y,z);if(clip.isInside(p)&&(l.getBlockState(p).isAir()||!l.getFluidState(p).isEmpty()))l.setBlock(p,com.foam.relict.expansion.ClassicExpansion.BRICKS.get().defaultBlockState(),2);
                    }
                }
        }
    }
    /** Loader retained for starts already stored in old chunks. */
    public static final class PillarPiece extends StructurePiece {
        public PillarPiece(int x,int y,int z,int top){super(PILLAR_PIECE,0,new BoundingBox(x,y,z,x,top,z));}
        public PillarPiece(CompoundTag t){super(PILLAR_PIECE,t);}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag t){}
        @Override public void postProcess(WorldGenLevel l,StructureManager m,ChunkGenerator g,RandomSource r,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            for(int y=Math.max(boundingBox.minY(),l.getMinBuildHeight());y<=Math.min(boundingBox.maxY(),l.getMaxBuildHeight()-1);y++){
                BlockPos p=new BlockPos(boundingBox.minX(),y,boundingBox.minZ());if(clip.isInside(p))l.setBlock(p,com.foam.relict.registry.ModBlocks.GLASS.get().defaultBlockState(),2);
            }
        }
    }
}
