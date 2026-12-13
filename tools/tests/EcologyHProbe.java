import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.item.ClassicSwordItem;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.OldMineshaftStructure;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.tags.*;
import net.minecraft.util.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraft.world.level.levelgen.structure.structures.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Actual placement/palette/damage callbacks in isolated native fixtures; not GPU QA. */
class EcologyHProbe {
    static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    static <T> net.minecraft.resources.ResourceKey<T> key(net.minecraft.resources.ResourceKey<? extends Registry<T>> registry,String name){return net.minecraft.resources.ResourceKey.create(registry,ClassicExpansion.id(name));}
    static class TreeWorld extends ExpansionEProbe.BlockWorld {
        Holder<Biome> biome;boolean rock;
        final Map<ChunkPos,net.minecraft.world.level.chunk.ProtoChunk> chunks=new HashMap<>();
        Registry<Biome> chunkBiomes;
        @Override BlockState get(BlockPos p){return blocks.getOrDefault(p,p.getY()>64?Blocks.AIR.defaultBlockState():rock?ModBlocks.STONE.get().defaultBlockState():p.getY()==64?ModBlocks.GRASS_BLOCK.get().defaultBlockState():ModBlocks.DIRT.get().defaultBlockState());}
        @Override public Object invoke(Object proxy,Method method,Object[] args)throws Throwable{
            return switch(method.getName()){
                case "getBiome","getNoiseBiome"->biome;
                case "isClientSide"->false;
                case "hasChunkAt","hasChunk","ensureCanWrite"->true;
                case "getMaxLocalRawBrightness","getRawBrightness","getBrightness"->15;
                case "getHeight"->{if(args==null||args.length==0)yield 128;int x=(int)args[1],z=(int)args[2],height=65;for(var entry:blocks.entrySet())if(entry.getKey().getX()==x&&entry.getKey().getZ()==z&&!entry.getValue().isAir()&&entry.getValue().getFluidState().isEmpty())height=Math.max(height,entry.getKey().getY()+1);yield height;}
                case "blockUpdated","neighborChanged","scheduleTick"->null;
                case "getRandom"->RandomSource.create(1030);
                case "getChunk"->{
                    if(chunkBiomes==null){chunkBiomes=new MappedRegistry<>(Registries.BIOME,com.mojang.serialization.Lifecycle.stable());Registry.register(chunkBiomes,net.minecraft.world.level.biome.Biomes.PLAINS,biome.value());}
                    ChunkPos pos=args[0] instanceof BlockPos p?new ChunkPos(p):new ChunkPos((int)args[0],(int)args[1]);
                    yield chunks.computeIfAbsent(pos,p->new net.minecraft.world.level.chunk.ProtoChunk(p,net.minecraft.world.level.chunk.UpgradeData.EMPTY,LevelHeightAccessor.create(0,128),chunkBiomes,null));
                }
                case "addFreshEntity"->false;
                default->super.invoke(proxy,method,args);
            };
        }
    }
    static void treeTags()throws Exception{
        var bind=Holder.Reference.class.getDeclaredMethod("bindTags",Collection.class);bind.setAccessible(true);
        for(Block block:List.of(ModBlocks.DIRT.get(),ModBlocks.GRASS_BLOCK.get()))bind.invoke(block.builtInRegistryHolder(),List.of(BlockTags.DIRT));
        for(Block block:List.of(ModBlocks.OAK_LOG.get(),ClassicExpansion.BIRCH_LOG.get()))bind.invoke(block.builtInRegistryHolder(),List.of(BlockTags.LOGS));
        for(Block block:List.of(ModBlocks.OAK_LEAVES.get(),ClassicExpansion.BIRCH_LEAVES.get()))bind.invoke(block.builtInRegistryHolder(),List.of(BlockTags.LEAVES,BlockTags.REPLACEABLE_BY_TREES));
        for(Block block:List.of(ModBlocks.SHORT_GRASS.get(),ModBlocks.POPPY.get(),ModBlocks.DANDELION.get(),HistoricalContent.CYAN_ROSE.get()))bind.invoke(block.builtInRegistryHolder(),List.of(BlockTags.REPLACEABLE_BY_TREES));
    }
    static void forest()throws Exception{
        var lookup=ExpansionEProbe.lookupForTests;var world=new TreeWorld();world.biome=lookup.lookupOrThrow(Registries.BIOME).getOrThrow(key(Registries.BIOME,"old_forest"));
        var settings=NoiseGeneratorSettings.DIRECT_CODEC.parse(net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,lookup),ExpansionEProbe.json("worldgen/noise_settings/old_world.json")).getOrThrow();
        var generator=new NoiseBasedChunkGenerator(new FixedBiomeSource(world.biome),Holder.direct(settings));
        var feature=lookup.lookupOrThrow(Registries.PLACED_FEATURE).getOrThrow(key(Registries.PLACED_FEATURE,"old_woodland_trees")).value();
        int chunks=0;for(int x=0;x<4;x++)for(int z=0;z<4;z++)if(feature.placeWithBiomeCheck(world.level,generator,RandomSource.create(1000+x*4+z),new BlockPos(x*16,0,z*16)))chunks++;
        long oak=world.blocks.values().stream().filter(s->s.is(ModBlocks.OAK_LOG.get())).count();
        long birch=world.blocks.values().stream().filter(s->s.is(ClassicExpansion.BIRCH_LOG.get())).count();
        long foliage=world.blocks.values().stream().filter(s->s.is(ModBlocks.OAK_LEAVES.get())||s.is(ClassicExpansion.BIRCH_LEAVES.get())).count();
        long footprint=world.blocks.entrySet().stream().filter(e->e.getValue().is(BlockTags.LEAVES)&&e.getKey().getX()>=0&&e.getKey().getX()<64&&e.getKey().getZ()>=0&&e.getKey().getZ()<64).map(e->List.of(e.getKey().getX(),e.getKey().getZ())).distinct().count();
        check(chunks>=14&&oak>100&&birch>30&&foliage>1500&&footprint>1600,"Actual 4x4-chunk forest must have both tree types and contiguous canopy, not just placement counts: "+chunks+"/"+oak+"/"+birch+"/"+foliage+"/"+footprint);
        var source=BiomeSource.CODEC.parse(net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,lookup),ExpansionEProbe.json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").get("biome_source")).getOrThrow();var zero=DensityFunctions.constant(0);
        check(source.getNoiseBiome(0,0,0,new Climate.Sampler(DensityFunctions.constant(.35),zero,zero,zero,zero,zero,List.of())).unwrapKey().orElseThrow().location().getPath().equals("old_forest"),"Real climate selects mixed forest");
        for(long seed:new long[]{1030,42,8675309}){
            var randomState=RandomState.create(settings,lookup.lookupOrThrow(Registries.NOISE),seed);var counts=new TreeMap<String,Integer>();
            int nearest=Integer.MAX_VALUE;
            for(int x=-2048;x<=2048;x+=64)for(int z=-2048;z<=2048;z+=64){String name=source.getNoiseBiome(x>>2,16,z>>2,randomState.sampler()).unwrapKey().orElseThrow().location().getPath();counts.merge(name,1,Integer::sum);if(name.equals("old_forest"))nearest=Math.min(nearest,(int)Math.hypot(x,z));}
            System.out.println("BIOME seed="+seed+" counts="+counts+" nearest-mixed-forest~"+nearest);
            check(counts.getOrDefault("old_plains",0)>845&&counts.getOrDefault("old_forest",0)>634&&counts.getOrDefault("old_birch_forest",0)>126&&nearest<=1024,"Sampled climate keeps visible forest AND open plains near test origin");
        }
        System.out.println("FOREST actual chunks="+chunks+" oakLogs="+oak+" birchLogs="+birch+" leafBlocks="+foliage+" canopyColumns="+footprint+"/4096");
    }
    static void mineshaft()throws Exception{
        var world=new TreeWorld();world.rock=true;world.biome=ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.BIOME).getOrThrow(key(Registries.BIOME,"old_forest"));
        var random=new net.minecraft.world.level.levelgen.LegacyRandomSource(3){@Override public int nextInt(int bound){return bound-1;}};
        var original=new MineshaftPieces.MineShaftCorridor(0,random,new BoundingBox(0,20,0,2,22,14),Direction.SOUTH,MineshaftStructure.Type.NORMAL);
        var wrapper=new OldMineshaftStructure.WoodPiece(original);var clip=new BoundingBox(-16,0,-16,31,127,31);
        wrapper.postProcess(world.level,null,null,random,clip,new ChunkPos(0,0),BlockPos.ZERO);
        long wood=world.blocks.values().stream().filter(s->s.is(ModBlocks.OAK_PLANKS.get())||s.is(HistoricalContent.OAK_FENCE.get())).count();
        check(wood>10&&world.blocks.values().stream().noneMatch(s->s.is(Blocks.OAK_PLANKS)||s.is(Blocks.OAK_FENCE)||s.is(Blocks.OAK_LOG)),"Actual corridor writes only independent old wood");
        var context=new StructurePieceSerializationContext(null,RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY),null);
        var tag=wrapper.createTag(context);var loaded=BuiltInRegistries.STRUCTURE_PIECE.get(ClassicExpansion.id("old_mineshaft")).load(context,tag);
        check(loaded instanceof OldMineshaftStructure.WoodPiece&&loaded.createTag(context).equals(tag),"Native corridor delegate persists and reloads");
        var state=OldMineshaftStructure.historical(Blocks.OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS,Direction.Axis.X));
        check(state.is(ModBlocks.OAK_LOG.get())&&state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS)==Direction.Axis.X,"Log axis survives palette mapping");
        check(MineshaftStructure.Type.NORMAL.getPlanksState().is(Blocks.OAK_PLANKS),"Vanilla mineshaft enum is not globally changed");
        System.out.println("MINESHAFT actual old-wood blocks="+wood+"; native piece save/reload passed");
    }
    static void shores()throws Exception{
        var world=(VisualGProbe.BlockLevel)VisualGProbe.allocate(VisualGProbe.BlockLevel.class);world.blocks=new HashMap<>();
        for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++)for(int y=64;y<=65;y++)world.blocks.put(new BlockPos(x,y,z),Blocks.WATER.defaultBlockState());
        var animal=VisualGProbe.animal(world);var field=Entity.class.getDeclaredField("blockPosition");field.setAccessible(true);field.set(animal,new BlockPos(0,65,0));
        var goal=VisualGProbe.wander(animal);goal.tick();field=goal.getClass().getDeclaredField("restingTicks");field.setAccessible(true);
        check(field.getInt(goal)>0&&animal.getMoveControl().getWantedZ()==0,"Shoreline probe stops ordinary wandering before entry");
        var search=Class.forName("com.foam.relict.ClassicMobEvents$LeaveWater").getDeclaredMethod("findShore",Animal.class);search.setAccessible(true);
        var shore=(BlockPos)search.invoke(null,animal);check(shore!=null&&world.getFluidState(shore).isEmpty()&&world.getFluidState(shore.below()).isEmpty(),"Water recovery finds an actual dry supported shore");
    }
    static class Blocker extends VisualGProbe.TestAnimal {
        ItemStack held;
        @Override public boolean isUsingItem(){return true;}
        @Override public ItemStack getUseItem(){return held;}
        @Override public float getViewXRot(float partial){return 0;}
        @Override public float getViewYRot(float partial){return 0;}
    }
    static void blocking()throws Exception{
        var blocker=(Blocker)VisualGProbe.allocate(Blocker.class);var f=Entity.class.getDeclaredField("position");f.setAccessible(true);f.set(blocker,new Vec3(.5,65,.5));
        var damage=ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypes.GENERIC);
        int count=0;for(var entry:com.foam.relict.registry.ModItems.ITEMS.getEntries())if(entry.get() instanceof ClassicSwordItem sword){
            blocker.held=sword.getDefaultInstance();check(sword.getUseAnimation(blocker.held)==UseAnim.BLOCK&&sword.getUseDuration(blocker.held,blocker)==72000,"Real sword use properties");
            check(!blocker.held.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHIELD_BLOCK),"Do not accidentally grant a modern full shield");
            for(int direction:new int[]{1,-1}){var event=new LivingIncomingDamageEvent(blocker,new DamageContainer(new DamageSource(damage,new Vec3(.5,65,.5+direction*4)),10));ClassicSwordItem.blockDamage(event);check(event.getAmount()==(direction==1?5:10),"Front halves damage; rear does not");}
            var event=new LivingIncomingDamageEvent(blocker,new DamageContainer(new DamageSource(damage),10));ClassicSwordItem.blockDamage(event);check(event.getAmount()==10,"Non-directional damage unaffected");count++;
        }
        check(count==2,"Remaining iron/diamond swords support blocking");blocker.held=Items.IRON_SWORD.getDefaultInstance();var event=new LivingIncomingDamageEvent(blocker,new DamageContainer(new DamageSource(damage,new Vec3(.5,65,4)),10));ClassicSwordItem.blockDamage(event);check(event.getAmount()==10,"Vanilla sword not changed");
    }
    public static void main(String[] args)throws Exception{
        ExpansionEProbe.main(args);BuiltInRegistries.BLOCK.forEach(b->b.getStateDefinition().getPossibleStates().forEach(BlockState::initCache));treeTags();
        forest();mineshaft();shores();blocking();
        var model=com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/relict/models/item/classic_birch_sapling.json"))).getAsJsonObject();check(model.get("parent").getAsString().equals("minecraft:item/generated"),"Birch hand item is a flat generated sprite");
        System.out.println("H PASS: actual mixed forest placement/canopy, native corridor old-wood save/reload, shore avoidance/recovery target, all four sword damage callbacks, flat birch item; complete worldgen codecs include seabed strata.");
    }
}
