import com.foam.relict.expansion.*;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.carver.*;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.*;
import net.minecraft.world.level.levelgen.placement.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.material.*;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Real callbacks/codecs and an in-memory block world; never opens a client/save. */
class ExpansionEProbe {
    static HolderLookup.Provider lookupForTests;
    static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    static com.google.gson.JsonElement json(String path)throws Exception{return com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/relict/"+path)));}
    static Object allocate(Class<?> c)throws Exception{var u=Class.forName("sun.misc.Unsafe");var f=u.getDeclaredField("theUnsafe");f.setAccessible(true);return u.getMethod("allocateInstance",Class.class).invoke(f.get(null),c);}
    static class CallbackLevel extends ClientLevel {
        int flash;
        private CallbackLevel(){super(null,null,null,null,0,0,()->net.minecraft.util.profiling.InactiveProfiler.INSTANCE,null,false,0L);}
        @Override public int getSkyFlashTime(){return flash;}
    }
    static class DamageLevel extends net.minecraft.server.level.ServerLevel {
        private DamageLevel(){super(null,null,null,null,null,null,null,false,0L,List.of(),true,null);}
        @Override public FluidState getFluidState(BlockPos p){return Fluids.EMPTY.defaultFluidState();}
    }
    static class DamageMob extends net.minecraft.world.entity.decoration.ArmorStand {
        int burns,moves;
        private DamageMob(){super((Level)null,0,0,0);}
        @Override public void lavaHurt(){burns++;}
        @Override public void move(net.minecraft.world.entity.MoverType type,net.minecraft.world.phys.Vec3 delta){moves++;}
        @Override public boolean isNoGravity(){return false;}
    }
    static class BlockWorld implements InvocationHandler {
        final Map<BlockPos,BlockState> blocks=new HashMap<>();int writes;
        final WorldGenLevel level=(WorldGenLevel)Proxy.newProxyInstance(WorldGenLevel.class.getClassLoader(),new Class[]{WorldGenLevel.class},this);
        BlockState get(BlockPos p){return blocks.getOrDefault(p,p.getY()<=64?ModBlocks.SAND.get().defaultBlockState():Blocks.AIR.defaultBlockState());}
        public Object invoke(Object proxy,Method method,Object[] args)throws Throwable{
            return switch(method.getName()){
                case "getBlockState"->get((BlockPos)args[0]);case "getFluidState"->get((BlockPos)args[0]).getFluidState();
                case "isEmptyBlock"->get((BlockPos)args[0]).isAir();case "getBlockEntity"->null;
                case "getHeight"->args==null||args.length==0?128:65;case "getMinBuildHeight"->0;case "getMaxBuildHeight"->128;
                case "setBlock","setBlockAndUpdate"->{blocks.put(((BlockPos)args[0]).immutable(),(BlockState)args[1]);writes++;yield true;}
                case "isStateAtPosition"->((java.util.function.Predicate<BlockState>)args[1]).test(get((BlockPos)args[0]));
                case "isFluidAtPosition"->((java.util.function.Predicate<FluidState>)args[1]).test(get((BlockPos)args[0]).getFluidState());
                case "levelEvent","scheduleTick"->null;
                default->{if(method.isDefault())yield InvocationHandler.invokeDefault(proxy,method,args==null?new Object[0]:args);throw new UnsupportedOperationException(method.toString());}
            };
        }
    }
    public static void main(String[] args)throws Exception{
        PrimContentProbe.main(args);
        var effects=new com.foam.relict.client.OldWorldDimensionEffects();var client=(CallbackLevel)allocate(CallbackLevel.class);var color=new org.joml.Vector3f();
        check(client.getSkyDarken()==0,"Deliberately stale day cache reproduces the original bug");
        effects.adjustLightmapColors(client,0,1,1,1,0,15,color);float day=color.x;
        effects.adjustLightmapColors(client,0,.2F,1,0,0,15,color);float night=color.x;
        check(night<day*.1F&&color.x==color.y&&color.y==color.z,"Real callback darkens night despite stale cache, neutral colors");
        effects.adjustLightmapColors(client,0,1,1,1,0,15,color);check(color.x==day,"Day-night-day updates without reloading world");
        effects.adjustLightmapColors(client,0,.2F,1,0,14,0,color);check(color.x>night*8,"Torch still illuminates darkness");
        client.flash=2;effects.adjustLightmapColors(client,0,.2F,1,0,0,15,color);check(color.x==day,"Lightning remains transiently bright");
        check(ClassicFluids.STILL.get()!=Fluids.LAVA&&ClassicFluids.STILL.get().getFluidType()==ClassicFluids.TYPE.get(),"Independent fluid and type");
        check(ClassicFluids.STILL.get().getBucket()==ClassicFluids.BUCKET.get(),"Independent bucket pickup");
        ClassicFluids.BLOCK.get().getStateDefinition().getPossibleStates().forEach(BlockState::initCache);
        for(int level=0;level<16;level++){var block=ClassicFluids.BLOCK.get().defaultBlockState().setValue(LiquidBlock.LEVEL,level);var fluid=block.getFluidState();check(fluid.getType().isSame(ClassicFluids.STILL.get()),"Fluid/block state round-trip level"+level+" actual="+BuiltInRegistries.FLUID.getKey(fluid.getType())+" block="+block);check(fluid.createLegacyBlock().getValue(LiquidBlock.LEVEL)==Math.min(level,8),"Native canonical falling/block level"+level);}
        check(ClassicFluids.OldLavaBlock.cooledState(ClassicFluids.STILL.get().defaultFluidState()).is(ClassicExpansion.OBSIDIAN.get()),"Source cools to old obsidian");
        check(ClassicFluids.OldLavaBlock.cooledState(ClassicFluids.FLOWING.get().defaultFluidState()).is(ModBlocks.COBBLESTONE.get()),"Flow cools to old cobble");
        var damageLevel=(DamageLevel)allocate(DamageLevel.class);var damageMob=(DamageMob)allocate(DamageMob.class);
        var inside=ClassicFluids.OldLavaBlock.class.getDeclaredMethod("entityInside",BlockState.class,Level.class,BlockPos.class,net.minecraft.world.entity.Entity.class);inside.setAccessible(true);
        damageMob.setBoundingBox(new net.minecraft.world.phys.AABB(0,.2,0,.6,1.8,.6));inside.invoke(ClassicFluids.BLOCK.get(),ClassicFluids.BLOCK.get().defaultBlockState(),damageLevel,BlockPos.ZERO,damageMob);
        check(damageMob.burns==1,"Submerged entity dispatches native lavaHurt");damageMob.setBoundingBox(new net.minecraft.world.phys.AABB(0,.95,0,.6,2.5,.6));inside.invoke(ClassicFluids.BLOCK.get(),ClassicFluids.BLOCK.get().defaultBlockState(),damageLevel,BlockPos.ZERO,damageMob);check(damageMob.burns==1,"Entity above actual fluid surface is not burned");
        var position=net.minecraft.world.entity.Entity.class.getDeclaredField("position");position.setAccessible(true);position.set(damageMob,net.minecraft.world.phys.Vec3.ZERO);damageMob.setDeltaMovement(new net.minecraft.world.phys.Vec3(1,.1,1));
        check(ClassicFluids.TYPE.get().move(ClassicFluids.STILL.get().defaultFluidState(),damageMob,net.minecraft.world.phys.Vec3.ZERO,.08)&&damageMob.moves==1&&Math.abs(damageMob.getDeltaMovement().y-.03)<.00001,"Independent type runs viscous lava movement, not generic water physics");
        var bind=Holder.Reference.class.getDeclaredMethod("bindTags",Collection.class);bind.setAccessible(true);bind.invoke(Fluids.WATER.builtInRegistryHolder(),List.of(FluidTags.WATER));
        var bank=new BlockWorld();for(int z=-5;z<=5;z++)bank.blocks.put(new BlockPos(-1,64,z),Blocks.WATER.defaultBlockState());
        var cane=ClassicExpansion.SUGAR_CANE.get().defaultBlockState();check(cane.canSurvive(bank.level,new BlockPos(0,65,0)),"Old sand beside water supports reeds");
        var dry=new BlockWorld();check(!cane.canSurvive(dry.level,new BlockPos(0,65,0)),"No reeds without water");
        check(new OldLandscapeFeatures.Reeds().place(new FeaturePlaceContext<>(Optional.empty(),bank.level,null,RandomSource.create(1),new BlockPos(0,65,0),NoneFeatureConfiguration.INSTANCE)),"Natural reeds actually place");
        check(bank.blocks.values().stream().anyMatch(s->s.is(ClassicExpansion.SUGAR_CANE.get())),"Actual independent reed blocks in world");
        var well=new BlockWorld();check(new OldLandscapeFeatures.DesertWell().place(new FeaturePlaceContext<>(Optional.empty(),well.level,null,RandomSource.create(2),new BlockPos(0,65,0),NoneFeatureConfiguration.INSTANCE)),"Well places on supported sand");
        check(well.blocks.values().stream().filter(s->s.is(Blocks.WATER)).count()==5,"Old well has exactly five water sources, no archaeology");
        var hole=new BlockWorld();hole.blocks.put(new BlockPos(2,63,2),Blocks.AIR.defaultBlockState());hole.blocks.put(new BlockPos(2,62,2),Blocks.AIR.defaultBlockState());
        check(!new OldLandscapeFeatures.DesertWell().place(new FeaturePlaceContext<>(Optional.empty(),hole.level,null,RandomSource.create(2),new BlockPos(0,65,0),NoneFeatureConfiguration.INSTANCE))&&hole.writes==0,"Unsupported well aborts without writes");
        var mix=new BlockWorld();var at=new BlockPos(0,65,0);mix.blocks.put(at,Blocks.WATER.defaultBlockState());
        var spread=ClassicFluids.OldLava.class.getDeclaredMethod("spreadTo",LevelAccessor.class,BlockPos.class,BlockState.class,Direction.class,FluidState.class);spread.setAccessible(true);
        spread.invoke(ClassicFluids.STILL.get(),mix.level,at,Blocks.WATER.defaultBlockState(),Direction.DOWN,ClassicFluids.STILL.get().defaultFluidState());check(mix.get(at).is(ModBlocks.STONE.get()),"Downward lava/water reaction creates old stone");
        var frozen=MappedRegistry.class.getDeclaredField("frozen");frozen.setAccessible(true);var event=RegisterEvent.class.getDeclaredConstructor(ResourceKey.class,Registry.class);event.setAccessible(true);
        for(Registry<?> registry:List.of(BuiltInRegistries.STRUCTURE_TYPE,BuiltInRegistries.STRUCTURE_PIECE,BuiltInRegistries.STRUCTURE_PLACEMENT,BuiltInRegistries.CARVER)){
            frozen.setBoolean(registry,false);var e=event.newInstance(registry.key(),registry);OldStoneTowerStructure.register(e);com.foam.relict.historical.HistoricalStructures.register(e);com.foam.relict.world.OldVillageStructure.register(e);com.foam.relict.world.OldWorldCarvers.register(e);com.foam.relict.world.OldMineshaftStructure.register(e);com.foam.relict.world.OldDesertTempleStructure.register(e);com.foam.relict.world.ClassicJungleTemple.register(e);com.foam.relict.addition.OldRuinStructure.register(e);com.foam.relict.world.FarmsteadStructure.register(e);
        }
        Map<BlockPos,BlockState> tower=new HashMap<>();OldStoneTowerStructure.emit(tower::put);check(tower.values().stream().allMatch(s->s.isAir()||s.is(ModBlocks.STONE.get())),"Tower uses only independent stone and air");
        check(tower.get(new BlockPos(3,1,6)).isAir()&&tower.get(new BlockPos(3,2,6)).isAir(),"Tower doorway open");
        for(int rotation=0;rotation<4;rotation++){var p=new OldStoneTowerStructure.TowerPiece(new BlockPos(20,70,30),rotation);var copy=new OldStoneTowerStructure.TowerPiece(p.createTag(null));for(BlockPos local:tower.keySet())check(p.getBoundingBox().isInside(p.world(local))&&p.world(local).equals(copy.world(local)),"Tower rotation, bounds and saved origin");}
        int[][] rim={{1,1},{2,1},{3,1},{4,1},{5,1},{5,2},{5,3},{5,4},{5,5},{4,5},{3,5},{2,5},{1,5},{1,4},{1,3},{1,2}};
        for(int step=0;step<40;step++){var q=rim[step%16];var p=new BlockPos(q[0],1+step/2,q[1]);check(tower.get(p).is(ModBlocks.STONE.get())&&tower.get(p.above()).isAir()&&tower.get(p.above(2)).isAir(),"Stone spiral has two-block headroom at step"+step);}
        Files.writeString(Path.of("build/tmp/expansion-e-preview/tower_voxels.json"),new com.google.gson.Gson().toJson(tower.entrySet().stream().filter(e->!e.getValue().isAir()).map(e->List.of(e.getKey().getX(),e.getKey().getY(),e.getKey().getZ())).toList()));
        // Native worldgen codecs, including live humidity and all new feature references.
        var configured=new MappedRegistry<ConfiguredFeature<?,?>>(Registries.CONFIGURED_FEATURE,Lifecycle.stable());var placed=new MappedRegistry<PlacedFeature>(Registries.PLACED_FEATURE,Lifecycle.stable());
        var carvers=new MappedRegistry<ConfiguredWorldCarver<?>>(Registries.CONFIGURED_CARVER,Lifecycle.stable());var biomes=new MappedRegistry<Biome>(Registries.BIOME,Lifecycle.stable());var structures=new MappedRegistry<Structure>(Registries.STRUCTURE,Lifecycle.stable());var sets=new MappedRegistry<StructureSet>(Registries.STRUCTURE_SET,Lifecycle.stable());
        var locals=List.<Registry<?>>of(configured,placed,carvers,biomes,structures,sets);var keys=locals.stream().map(Registry::key).collect(java.util.stream.Collectors.toSet());var base=net.minecraft.data.registries.VanillaRegistries.createLookup();
        var lookup=HolderLookup.Provider.create(Stream.concat(base.listRegistries().filter(k->!keys.contains(k)).map(k->(HolderLookup.RegistryLookup<?>)base.lookupOrThrow(k)),locals.stream().map(r->(HolderLookup.RegistryLookup<?>)r.asLookup())));var ops=RegistryOps.create(JsonOps.INSTANCE,lookup);
        Path root=Path.of("src/main/resources/data/relict/worldgen");
        for(String feature:List.of("trees_jungle","patch_grass_jungle","vines")){
            var key=ResourceKey.create(Registries.PLACED_FEATURE,ResourceLocation.withDefaultNamespace(feature));
            Registry.register(placed,key,base.lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(key).value());
        }
        try(var files=Files.list(root.resolve("configured_feature"))){for(Path p:files.filter(p->p.toString().endsWith(".json")).toList())Registry.register(configured,ClassicExpansion.id(p.getFileName().toString().replace(".json","")),ConfiguredFeature.DIRECT_CODEC.parse(ops,com.google.gson.JsonParser.parseString(Files.readString(p))).getOrThrow());}
        try(var files=Files.list(root.resolve("placed_feature"))){for(Path p:files.filter(p->p.toString().endsWith(".json")).toList())Registry.register(placed,ClassicExpansion.id(p.getFileName().toString().replace(".json","")),PlacedFeature.DIRECT_CODEC.parse(ops,com.google.gson.JsonParser.parseString(Files.readString(p))).getOrThrow());}
        for(String name:List.of("old_cave","old_canyon"))Registry.register(carvers,ClassicExpansion.id(name),ConfiguredWorldCarver.DIRECT_CODEC.parse(ops,json("worldgen/configured_carver/"+name+".json")).getOrThrow());
        try(var files=Files.list(root.resolve("biome"))){for(Path p:files.filter(p->p.toString().endsWith(".json")).toList())Registry.register(biomes,ClassicExpansion.id(p.getFileName().toString().replace(".json","")),Biome.DIRECT_CODEC.parse(ops,com.google.gson.JsonParser.parseString(Files.readString(p))).getOrThrow());}
        check(!biomes.get(ClassicExpansion.id("old_desert")).hasPrecipitation(),"Desert has no rain");
        NoiseGeneratorSettings.DIRECT_CODEC.parse(ops,json("worldgen/noise_settings/old_world.json")).getOrThrow();
        var source=BiomeSource.CODEC.parse(ops,json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").get("biome_source")).getOrThrow();var zero=DensityFunctions.constant(0);
        check(source instanceof com.foam.relict.world.OldWorldBiomeSource&&source.possibleBiomes().size()==10,"Layered source with ocean/river/snow, rainforest and classic jungle");
        for(String name:List.of("old_village","old_stone_tower","brick_pyramid","old_house","old_stronghold","old_mineshaft","old_desert_temple","old_grave","abandoned_house","classic_jungle_temple","timber_farmhouse","stone_farmhouse"))Registry.register(structures,ClassicExpansion.id(name),Structure.DIRECT_CODEC.parse(ops,json("worldgen/structure/"+name+".json")).getOrThrow());
        try(var files=Files.list(root.resolve("structure_set"))){for(Path p:files.filter(p->p.toString().endsWith(".json")).sorted(Comparator.comparing(p->switch(p.getFileName().toString()){case "old_villages.json"->"0";case "old_houses.json"->"1";default->"2"+p.getFileName();})).toList())Registry.register(sets,ClassicExpansion.id(p.getFileName().toString().replace(".json","")),StructureSet.DIRECT_CODEC.parse(ops,com.google.gson.JsonParser.parseString(Files.readString(p))).getOrThrow());}
        for(String name:List.of("classic_sandstone","classic_sandstone_slab","classic_paper","classic_sugar"))net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops,json("recipe/"+name+".json")).getOrThrow();
        for(String name:List.of("classic_sandstone","classic_sandstone_slab","classic_obsidian","classic_sugar_cane"))net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.parse(ops,json("loot_table/blocks/"+name+".json")).getOrThrow();
        lookupForTests=lookup;
        System.out.println("E PASS: real day/night callback with stale client cache; independent lava16 states/bucket/cooling/downward reaction/native burn dispatch/viscous movement; actual water-bank reeds and supported/unsupported well placement; stone tower4 rotations/NBT/stair headroom; complete native feature/biome/noise/structure codecs; layered biome source; recipes/loot.");
    }
}
