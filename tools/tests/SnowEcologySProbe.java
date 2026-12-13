import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.BetaContent;
import com.foam.relict.world.OldWorldBiomeSource;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/** Native codecs, biome layers and snow feature; no live client or save files. */
class SnowEcologySProbe {
    static void check(boolean value,String why){ExpansionEProbe.check(value,why);}
    static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("relict",path);}
    static Holder<Biome> biome(String path){return ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.BIOME).getOrThrow(ResourceKey.create(Registries.BIOME,id(path)));}
    static JsonObject json(String path)throws Exception{return ExpansionEProbe.json(path).getAsJsonObject();}

    static class Surface extends ExpansionEProbe.BlockWorld {
        @Override BlockState get(BlockPos p){
            if(blocks.containsKey(p))return blocks.get(p);
            if(p.getZ()<4){
                if(p.getY()==62)return Blocks.WATER.defaultBlockState();
                return p.getY()<62?ModBlocks.STONE.get().defaultBlockState():Blocks.AIR.defaultBlockState();
            }
            return p.getY()==64?ModBlocks.GRASS_BLOCK.get().defaultBlockState():p.getY()<64?ModBlocks.STONE.get().defaultBlockState():Blocks.AIR.defaultBlockState();
        }
        @Override public Object invoke(Object proxy,Method method,Object[] args)throws Throwable{
            return switch(method.getName()){
                case "getBiome"->biome(((BlockPos)args[0]).getX()<8?"old_snowy_plains":"old_plains");
                case "getHeight"->args==null||args.length==0?128:(int)args[2]<4?63:65;
                case "getBrightness"->0;
                case "getLevel","getChunk"->throw new AssertionError("Snow pass must stay on WorldGenLevel; no full chunk/ServerLevel lookup");
                default->super.invoke(proxy,method,args);
            };
        }
    }

    static void surface()throws Exception{
        var bind=Holder.Reference.class.getDeclaredMethod("bindTags",Collection.class);bind.setAccessible(true);
        bind.invoke(BetaContent.SNOW.get().builtInRegistryHolder(),List.of(BlockTags.SNOW));
        bind.invoke(BetaContent.ICE.get().builtInRegistryHolder(),List.of(BlockTags.ICE,BlockTags.SNOW_LAYER_CANNOT_SURVIVE_ON));
        BuiltInRegistries.BLOCK.forEach(b->b.getStateDefinition().getPossibleStates().forEach(BlockState::initCache));
        var world=new Surface();var underground=new BlockPos(1,12,8);
        world.blocks.put(underground,Blocks.WATER.defaultBlockState());
        check(BetaContent.SNOW_SURFACE.get().place(new FeaturePlaceContext<>(Optional.empty(),world.level,null,RandomSource.create(1030),BlockPos.ZERO,NoneFeatureConfiguration.INSTANCE)),"Native snow feature executes");
        long snow=world.blocks.values().stream().filter(s->s.is(BetaContent.SNOW.get())).count();
        long ice=world.blocks.values().stream().filter(s->s.is(BetaContent.ICE.get())).count();
        check(snow==96&&ice==32,"Only cold surface: 96 snowy grass columns and 32 frozen surface water columns: "+snow+"/"+ice);
        check(world.get(underground).is(Blocks.WATER),"Underground water is not touched by the surface pass");
        check(world.get(new BlockPos(10,62,2)).is(Blocks.WATER)&&world.get(new BlockPos(10,65,8)).isAir(),"Warm neighbor keeps its water and bare surface");
        check(world.get(new BlockPos(1,64,8)).getValue(SnowyDirtBlock.SNOWY),"Snowy grass side explicitly enabled");
        check(world.blocks.keySet().stream().filter(p->!p.equals(underground)).allMatch(p->p.getX()>=0&&p.getX()<16&&p.getZ()>=0&&p.getZ()<16&&p.getY()>=62),"No writes outside the decorated chunk or below the surface");
        var position=new BlockPos(1,64,8);var grass=ModBlocks.GRASS_BLOCK.get().defaultBlockState();
        check(grass.updateShape(Direction.UP,BetaContent.SNOW.get().defaultBlockState(),world.level,position,position.above()).getValue(SnowyDirtBlock.SNOWY),"Neighbor update recognizes independent snow tag");
        var survives=com.foam.relict.block.OldGrassBlock.class.getDeclaredMethod("survives",BlockState.class,net.minecraft.world.level.LevelReader.class,BlockPos.class);survives.setAccessible(true);
        check((boolean)survives.invoke(null,grass,world.level,position),"Thin independent snow does not kill old grass");
        System.out.println("SNOW native pass: 96 thin snow, 32 surface ice, warm biome/underground untouched; no full-chunk access.");
    }

    static void biomes()throws Exception{
        var ops=RegistryOps.create(JsonOps.INSTANCE,ExpansionEProbe.lookupForTests);
        var source=(OldWorldBiomeSource)BiomeSource.CODEC.parse(ops,json("dimension/old_world.json").getAsJsonObject("generator").get("biome_source")).getOrThrow();
        check(source.possibleBiomes().size()==9,"Nine distinct biomes, including preserved snow and birch forest");
        check(biome("old_snowy_plains").value().getPrecipitationAt(new BlockPos(0,65,0))==Biome.Precipitation.SNOW,"Snow biome actually precipitates snow");
        var steps=FeatureSorter.buildFeaturesPerStep(source.possibleBiomes().stream().toList(),b->b.value().getGenerationSettings().features(),true);
        check(steps.size()==11,"All biome feature orders sort without a generation cycle");
        for(long seed:new long[]{1030,42}){
            source.bindSeed(seed);var counts=new TreeMap<String,Integer>();
            for(int x=-4096;x<=4096;x+=256)for(int z=-4096;z<=4096;z+=256){
                var name=source.getNoiseBiome(x>>2,16,z>>2,null).unwrapKey().orElseThrow().location().getPath();counts.merge(name,1,Integer::sum);
            }
            for(String name:List.of("old_snowy_plains","old_birch_forest","old_forest","old_plains","old_ocean","old_desert","old_mountains","old_river","rainforest"))check(counts.getOrDefault(name,0)>0,"Natural layer sampling includes "+name+" at seed "+seed+": "+counts);
            System.out.println("BIOMES seed="+seed+" "+counts);
        }
        for(String name:List.of("classic_snow","classic_ice"))LootTable.DIRECT_CODEC.parse(ops,json("loot_table/blocks/"+name+".json")).getOrThrow();
        for(String name:List.of("old_village","old_house","old_stone_tower","old_mineshaft","old_stronghold","brick_pyramid"))check(json("worldgen/structure/"+name+".json").getAsJsonArray("biomes").asList().stream().anyMatch(v->v.getAsString().equals("relict:old_snowy_plains")),"Structure allows snowy region: "+name);
    }

    static void density()throws Exception{
        var villages=json("worldgen/structure_set/old_villages.json").getAsJsonObject("placement");
        double ratio=28D*28/Math.pow(villages.get("spacing").getAsInt(),2)*villages.get("frequency").getAsDouble();
        check(Math.abs(ratio-1.2)<1e-8,"Village theoretical candidate density exactly +20%, not a no-op weight");
        for(var entry:Map.of("old_houses",24,"old_stone_towers",40,"old_desert_temples",32).entrySet()){
            var placement=json("worldgen/structure_set/"+entry.getKey()+".json").getAsJsonObject("placement");
            int spacing=placement.get("spacing").getAsInt();double increase=Math.pow((double)entry.getValue()/spacing,2)-1;
            check(increase>.2&&increase<.32&&placement.get("separation").getAsInt()<spacing,"Bounded building density with valid minimum separation");
        }
        check(Math.abs(json("worldgen/structure_set/old_mineshafts.json").getAsJsonObject("placement").get("frequency").getAsDouble()/.004-1.2)<1e-8,"Mineshaft probability +20%");
        for(String name:List.of("old_strongholds","brick_pyramids")){
            var relative="src/main/resources/data/relict/worldgen/structure_set/"+name+".json";
            check(Arrays.equals(Files.readAllBytes(Path.of(relative)),Files.readAllBytes(Path.of("build/tmp/snow-ecology-s-backup/"+relative))),"Fixed historical placement preserved: "+name);
        }
    }

    public static void main(String[] args)throws Exception{
        ExpansionEProbe.main(args);
        surface();biomes();density();
        System.out.println("S PASS: native snow/ice behavior, nine natural biomes, feature ordering, loot codecs, bounded structure density; no live saves opened.");
    }
}
