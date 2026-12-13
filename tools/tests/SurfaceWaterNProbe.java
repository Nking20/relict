import com.foam.relict.world.*;
import com.foam.relict.world.legacy.*;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.*;

/** Restores the historical sea surface without enabling underground aquifers. */
class SurfaceWaterNProbe {
    static final long SEED=-8917089343880046406L;
    static final Path OUT=Path.of("build/tmp/surface-water-n");
    static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    record Stats(int waterColumns,int dryGravel,int dryAt62,Map<Integer,Integer> dryHeights,int waterX,int waterZ){}
    static Stats scan(int sea){
        var terrain=new LegacyBetaTerrain(SEED,3,sea);var cache=new HashMap<Long,byte[]>();
        int water=0,dry=0,dry62=0,waterX=0,waterZ=0;var heights=new TreeMap<Integer,Integer>();
        for(int z=-261;z<-133;z++)for(int x=-2435;x<-2307;x++){
            final int cx=x>>4,cz=z>>4;long key=((long)cx<<32)^(cz&0xffffffffL);
            byte[] data=cache.computeIfAbsent(key,k->terrain.surfaced(cx,cz));int off=((x&15)*16+(z&15))*128,y=127;
            while(y>0&&data[off+y]==0)y--;
            if(data[off+y]==9){water++;waterX=x;waterZ=z;check(y==sea-1,"Water upper layer must be sea-1");}
            else if(data[off+y]==13){dry++;heights.merge(y,1,Integer::sum);if(y==62||y==61)dry62++;}
        }
        return new Stats(water,dry,dry62,heights,waterX,waterZ);
    }
    static int waters(ChunkAccess chunk,int maxY){int n=0;for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<=maxY;y++)if(chunk.getBlockState(new BlockPos(chunk.getPos().getMinBlockX()+x,y,chunk.getPos().getMinBlockZ()+z)).getFluidState().is(FluidTags.WATER))n++;return n;}
    public static void main(String[] args)throws Exception{
        Files.createDirectories(OUT);var old=scan(61);var restored=scan(63);
        System.out.println("N user-seed scene sea61: "+old);System.out.println("N user-seed scene sea63: "+restored);
        if(args.length>0&&args[0].equals("before")){Files.writeString(OUT.resolve("before.json"),new com.google.gson.Gson().toJson(Map.of("sea61",old,"sea63",restored)));return;}
        check(restored.waterColumns>old.waterColumns,"Restored sea63 covers former shallow dry bed");check(restored.dryGravel==0,"Underwater gravel must never replace dry grassland");
        ExpansionEProbe.main(new String[0]);var lookup=ExpansionEProbe.lookupForTests;var ops=RegistryOps.create(JsonOps.INSTANCE,lookup);
        var generator=PrimContentProbe.json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").deepCopy();generator.add("settings",PrimContentProbe.json("worldgen/noise_settings/old_world.json"));
        var gen=(OldWorldChunkGenerator)ChunkGenerator.CODEC.parse(ops,generator).getOrThrow();gen.bindSeed(SEED);check(gen.getSeaLevel()==63,"Actual generator uses historical sea63");
        var biomes=new MappedRegistry<Biome>(Registries.BIOME,Lifecycle.stable());Registry.register(biomes,Biomes.PLAINS,lookup.lookupOrThrow(Registries.BIOME).listElements().findFirst().orElseThrow().value());
        var chunk=new ProtoChunk(new ChunkPos(restored.waterX>>4,restored.waterZ>>4),UpgradeData.EMPTY,LevelHeightAccessor.create(0,128),biomes,null);
        var random=RandomState.create(gen.generatorSettings().value(),lookup.lookupOrThrow(Registries.NOISE),SEED);
        gen.fillFromNoise(net.minecraft.world.level.levelgen.blending.Blender.empty(),random,null,chunk).join();gen.applyLegacySurface(chunk);
        check(chunk.getBlockState(new BlockPos(restored.waterX,62,restored.waterZ)).is(Blocks.WATER),"Actual chunk has surface water at Y62");
        int before=waters(chunk,127);gen.applyLegacyCaves(chunk,null,SEED);check(waters(chunk,127)==before,"Cave stage preserves existing surface water");
        // Separate sealed rock fixture: adding surface water must not add water in caves below it.
        var sealed=new ProtoChunk(new ChunkPos(0,0),UpgradeData.EMPTY,LevelHeightAccessor.create(0,128),biomes,null);
        for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=0;y<=62;y++)sealed.setBlockState(new BlockPos(x,y,z),y==62?Blocks.WATER.defaultBlockState():ModBlocks.STONE.get().defaultBlockState(),false);
        gen.applyLegacyCaves(sealed,null,1030);check(waters(sealed,61)==0&&waters(sealed,62)==256,"Surface water stays above sealed caves; no aquifer injection");
        int air=0;for(int x=0;x<16;x++)for(int z=0;z<16;z++)for(int y=1;y<55;y++)if(sealed.getBlockState(new BlockPos(x,y,z)).isAir())air++;
        check(air>0,"Dry caves are still generated below the water cap");
        Files.writeString(OUT.resolve("after.json"),new com.google.gson.Gson().toJson(Map.of("sea61",old,"sea63",restored,"dryCaveCells",air)));
        System.out.println("N PASS: user-seed shallow water restored; no dry gravel blanket; actual Y62 surface water survives carving; "+air+" dry cave cells and zero injected underground water.");
    }
}
