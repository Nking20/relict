package com.foam.relict.expansion;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Screenshot-based plain stone tower; not claimed to be a vanilla Alpha structure. */
@EventBusSubscriber(modid=RelictMod.MODID,bus=EventBusSubscriber.Bus.MOD)
public final class OldStoneTowerStructure extends Structure {
    public static final MapCodec<OldStoneTowerStructure> CODEC=simpleCodec(OldStoneTowerStructure::new);
    private static final StructureType<OldStoneTowerStructure> TYPE=()->CODEC;
    private static final StructurePieceType PIECE=(context,tag)->new TowerPiece(tag);
    public OldStoneTowerStructure(StructureSettings s){super(s);}
    @Override public StructureType<?> type(){return TYPE;}
    @SubscribeEvent public static void register(RegisterEvent e){e.register(Registries.STRUCTURE_TYPE,ClassicExpansion.id("old_stone_tower"),()->TYPE);e.register(Registries.STRUCTURE_PIECE,ClassicExpansion.id("old_stone_tower"),()->PIECE);}
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        int x=c.chunkPos().getMinBlockX()+4,z=c.chunkPos().getMinBlockZ()+4,min=1000,max=-1000;
        for(int dx:new int[]{0,3,6})for(int dz:new int[]{0,3,6}){int y=c.chunkGenerator().getBaseHeight(x+dx,z+dz,Heightmap.Types.OCEAN_FLOOR_WG,c.heightAccessor(),c.randomState())-1;min=Math.min(min,y);max=Math.max(max,y);}
        if(min<c.chunkGenerator().getSeaLevel()+1||max-min>3||max+23>=c.heightAccessor().getMaxBuildHeight())return Optional.empty();
        var origin=new BlockPos(x,max,z);return Optional.of(new GenerationStub(origin,b->b.addPiece(new TowerPiece(origin,c.random().nextInt(4)))));
    }
    public static final class TowerPiece extends StructurePiece {
        private final BlockPos origin;private final int rotation;
        public TowerPiece(BlockPos p,int rotation){super(PIECE,0,new BoundingBox(p.getX(),p.getY()-5,p.getZ(),p.getX()+6,p.getY()+22,p.getZ()+6));origin=p.immutable();this.rotation=rotation&3;}
        public TowerPiece(CompoundTag tag){super(PIECE,tag);origin=BlockPos.of(tag.getLong("TowerOrigin"));rotation=tag.getInt("TowerRotation")&3;}
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag){tag.putLong("TowerOrigin",origin.asLong());tag.putInt("TowerRotation",rotation);}
        public BlockPos world(BlockPos p){return origin.offset(switch(rotation){case 1->new BlockPos(6-p.getZ(),p.getY(),p.getX());case 2->new BlockPos(6-p.getX(),p.getY(),6-p.getZ());case 3->new BlockPos(p.getZ(),p.getY(),6-p.getX());default->p;});}
        @Override public void postProcess(WorldGenLevel level,StructureManager m,ChunkGenerator g,RandomSource random,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            var stone=ModBlocks.STONE.get().defaultBlockState();
            for(int x=0;x<7;x++)for(int z=0;z<7;z++)for(int y=-5;y<0;y++){BlockPos p=world(new BlockPos(x,y,z));if(clip.isInside(p)&&(level.getBlockState(p).isAir()||!level.getFluidState(p).isEmpty()))level.setBlock(p,stone,2);}
            emit((p,s)->{BlockPos q=world(p);if(clip.isInside(q))level.setBlock(q,s,2);});
        }
    }
    public static void emit(BiConsumer<BlockPos,BlockState> out){
        var stone=ModBlocks.STONE.get().defaultBlockState();var air=Blocks.AIR.defaultBlockState();
        for(int y=0;y<=22;y++)for(int x=0;x<7;x++)for(int z=0;z<7;z++){
            boolean wall=x==0||x==6||z==0||z==6;
            boolean solid=y==0||y==20||(wall&&y<22);
            if(y==22)solid=wall&&((x%2==0&&z%2==0));
            if(y==1||y==2)if(z==6&&x==3)solid=false;
            for(int window:new int[]{5,10,15})if(y==window||y==window+1)if((x==0||x==6)&&z==3||(z==0&&x==3))solid=false;
            out.accept(new BlockPos(x,y,z),solid?stone:air);
        }
        // A continuous jumpable stone-only spiral; no ladders, wood or loot.
        int[][] rim={{1,1},{2,1},{3,1},{4,1},{5,1},{5,2},{5,3},{5,4},{5,5},{4,5},{3,5},{2,5},{1,5},{1,4},{1,3},{1,2}};
        for(int step=0;step<40;step++){int[] q=rim[step%16];out.accept(new BlockPos(q[0],1+step/2,q[1]),stone);}
        for(int step=34;step<=37;step++){int[] q=rim[step%16];out.accept(new BlockPos(q[0],20,q[1]),air);}
    }
}
