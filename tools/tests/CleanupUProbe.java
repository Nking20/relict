import com.foam.relict.addition.*;
import com.foam.relict.historical.*;
import com.foam.relict.registry.*;
import com.foam.relict.restoration.*;
import com.foam.relict.world.OldWorldSpawnCaps;
import com.mojang.serialization.*;
import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.tags.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.*;
import net.minecraft.world.level.storage.loot.LootTable;

/** Actual native placement/recipe/fire/seat callbacks in memory, never a save/client. */
class CleanupUProbe {
    static void check(boolean value,String why){ExpansionEProbe.check(value,why);}
    static void chainmailFireTag(Map<TagKey<Item>,List<Holder<Item>>> tags){
        tags.put(TagKey.create(Registries.ITEM,ResourceLocation.parse("relict:chainmail_fire")),
                List.of(com.foam.relict.history.History020Blocks.FIRE_ITEM.get().builtInRegistryHolder(),
                        com.foam.relict.history.TechnicalRelics.SOUL_FIRE.get().builtInRegistryHolder()));
    }
    static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("relict",path);}
    static class Presence extends StructureManager {
        int calls;
        Presence(){super(null,null,null);}
        @Override public StructureCheckResult checkStructurePresence(ChunkPos pos,Structure structure,StructurePlacement placement,boolean skip){calls++;return pos.equals(new ChunkPos(31,34))?StructureCheckResult.START_PRESENT:StructureCheckResult.START_NOT_PRESENT;}
    }
    static class Underground extends ExpansionEProbe.BlockWorld {
        @Override BlockState get(BlockPos p){return blocks.getOrDefault(p,ModBlocks.STONE.get().defaultBlockState());}
    }
    public static void main(String[] args)throws Exception{
        AdditionTProbe.main(args);
        // The tiny RegisterEvent harness does not run GameData's normal block-item bake callback.
        for(var item:BuiltInRegistries.ITEM)if(item instanceof BlockItem blockItem)blockItem.registerBlocks(Item.BY_BLOCK,item);
        var ops=RegistryOps.create(JsonOps.INSTANCE,ExpansionEProbe.lookupForTests);
        // Validate the exact NeoForge-patched call site/handler descriptors without claiming a live Mixin run.
        var node=new org.objectweb.asm.tree.ClassNode();try(var input=NaturalSpawner.class.getResourceAsStream("NaturalSpawner.class")){new org.objectweb.asm.ClassReader(input).accept(node,0);}
        var spawn=node.methods.stream().filter(m->m.name.equals("spawnForChunk")).findFirst().orElseThrow();int targets=0;
        for(var insn:spawn.instructions)if(insn instanceof org.objectweb.asm.tree.MethodInsnNode call&&call.owner.equals("net/minecraft/world/level/NaturalSpawner$SpawnState")&&call.name.equals("canSpawnForCategory")){
            targets++;var nativeArgs=org.objectweb.asm.Type.getArgumentTypes(call.desc);var outerArgs=org.objectweb.asm.Type.getArgumentTypes(spawn.desc);
            var expected=new org.objectweb.asm.Type[1+nativeArgs.length+outerArgs.length];expected[0]=org.objectweb.asm.Type.getObjectType(call.owner);System.arraycopy(nativeArgs,0,expected,1,nativeArgs.length);System.arraycopy(outerArgs,0,expected,1+nativeArgs.length,outerArgs.length);
            var handler=Arrays.stream(com.foam.relict.mixin.NaturalSpawnerMixin.class.getDeclaredMethods()).filter(m->m.getName().equals("prim$oldCaps")).findFirst().orElseThrow();
            check(Arrays.equals(expected,org.objectweb.asm.Type.getArgumentTypes(org.objectweb.asm.Type.getMethodDescriptor(handler))),"Redirect captures exact target/enclosing args");
            check(NaturalSpawner.SpawnState.class.getDeclaredMethod("canSpawnForCategory",MobCategory.class,ChunkPos.class).getReturnType()==boolean.class,"Native invoker shape");
        }check(targets==1,"Exactly one native cap-check call to redirect");
        for(var registry:List.of(BuiltInRegistries.ITEM,BuiltInRegistries.BLOCK))for(var key:registry.keySet())check(!key.toString().contains("primordial_steel")&&!key.toString().contains("echo_adamant"),"Retired ID is absent: "+key);
        var fireRecipeTags=new HashMap<TagKey<Item>,List<Holder<Item>>>();
        chainmailFireTag(fireRecipeTags);
        BuiltInRegistries.ITEM.bindTags(fireRecipeTags);
        for(var path:Files.walk(Path.of("src/main/resources/data/relict/recipe")).filter(p->p.toString().endsWith(".json")).toList())Recipe.CODEC.parse(ops,com.google.gson.JsonParser.parseString(Files.readString(path))).getOrThrow();
        for(var path:Files.walk(Path.of("src/main/resources/data/relict/loot_table")).filter(p->p.toString().endsWith(".json")).toList())LootTable.DIRECT_CODEC.parse(ops,com.google.gson.JsonParser.parseString(Files.readString(path))).getOrThrow();
        for(var b:List.of(LegacyWoodContent.PLANKS,LegacyWoodContent.STAIRS,LegacyWoodContent.SLAB,LegacyWoodContent.FENCE,LegacyWoodContent.GATE))check(b.get().asItem()!=Items.AIR,"Birch block/item registered");
        for(String metal:List.of("iron","gold","diamond")){
            var recipe=ExpansionEProbe.json("recipe/classic_"+metal+"_block.json").getAsJsonObject();
            var ingredient=recipe.getAsJsonObject("key").entrySet().iterator().next().getValue().getAsJsonObject().get("item").getAsString();
            check(ingredient.equals("relict:"+(metal.equals("diamond")?"diamond":metal+"_ingot")),"Metal block uses its own material: "+metal);
            check(!Files.exists(Path.of("src/main/resources/data/relict/recipe/classic_"+metal+"_block_from_modern.json")),"No vanilla block conversion");
        }
        check(ExpansionEProbe.json("loot_table/blocks/diamond_ore.json").toString().contains("relict:diamond"),"Old ore drops its own diamond");
        var grid=new HistoricalStructures.GridPlacement();check(grid instanceof RandomSpreadStructurePlacement,"Native locate recognizes grid placement");
        for(long seed:new long[]{0,8,983258945})check(grid.getPotentialStructureChunk(seed,0,0).equals(new ChunkPos(31,34)),"Fixed Infdev placement independent of seed");
        var locate=ChunkGenerator.class.getDeclaredMethod("getNearestGeneratedStructure",Set.class,LevelReader.class,StructureManager.class,int.class,int.class,int.class,boolean.class,long.class,RandomSpreadStructurePlacement.class);locate.setAccessible(true);
        var structure=ExpansionEProbe.lookupForTests.lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE,id("brick_pyramid")));
        var presence=new Presence();var result=(com.mojang.datafixers.util.Pair<?,?>)locate.invoke(null,Set.of(structure),null,presence,0,0,0,false,77L,grid);
        check(result!=null&&presence.calls==1,"Native map locator actually queries and finds pyramid (no FULL chunk)");
        check(result.getFirst().equals(new BlockPos(502,64,553)),"Locator points at fixed pyramid center, not chunk corner or Y0");
        check(ExpansionEProbe.json("worldgen/structure/brick_pyramid.json").getAsJsonObject().getAsJsonArray("biomes").size()==9,"All old biome locations remain eligible, including rainforest");
        var world=AdditionTProbe.world();
        for(float yaw:new float[]{0,90,180,270}){
            var boat=AdditionContent.BOAT.get().create(world);var human=HistoricalContent.HUMAN.get().create(world);boat.moveTo(4,66,4,yaw,0);check(human.startRiding(boat,true),"Human mounts");boat.positionRider(human);
            // Bent 4-pixel thigh extends about 0.124 below its 12-pixel-high hip.
            double thighBottom=human.getY()+.75-Math.sin(1.4137167)*.125;
            check(Math.abs(thighBottom-(boat.getY()+.1875))<.02,"Native seated thigh rests on deck at yaw "+yaw);human.removeVehicle();
        }
        check(!ClassicBoat.breaksOnImpact(true,.2)&&ClassicBoat.breaksOnImpact(true,.200001)&&!ClassicBoat.breaksOnImpact(false,.4),"Historical fragile threshold, not merely movement");
        var boat=AdditionContent.BOAT.get().create(world);boat.breakApart();boat.breakApart();
        var drops=world.actors.stream().filter(ItemEntity.class::isInstance).map(ItemEntity.class::cast).toList();
        check(drops.size()==2&&drops.stream().filter(e->e.getItem().is(ModBlocks.OAK_PLANKS.get().asItem())).mapToInt(e->e.getItem().getCount()).sum()==3&&drops.stream().filter(e->e.getItem().is(Items.STICK)).mapToInt(e->e.getItem().getCount()).sum()==2,"Boat drops exactly 3 own boards + 2 sticks once");
        var fall=ClassicBoat.class.getDeclaredMethod("checkFallDamage",double.class,boolean.class,BlockState.class,BlockPos.class);fall.setAccessible(true);
        var parked=AdditionContent.BOAT.get().create(world);parked.fallDistance=3;fall.invoke(parked,0d,true,ModBlocks.STONE.get().defaultBlockState(),new BlockPos(0,64,0));check(!parked.isRemoved(),"Three-block threshold does not break idle boat");
        parked.fallDistance=3.01f;fall.invoke(parked,0d,true,ModBlocks.STONE.get().defaultBlockState(),new BlockPos(0,64,0));check(parked.isRemoved(),"Landed fall beyond three blocks breaks boat");
        int placed=0;for(int seed=0;seed<16;seed++){
            var underground=new Underground();var buried=new BlockPos(12,20,12);underground.blocks.put(buried,ModBlocks.GOLD_ORE.get().defaultBlockState());var water=new BlockPos(8,9,8);underground.blocks.put(water,Blocks.WATER.defaultBlockState());
            for(int x=1;x<=8;x++){var ore=new BlockPos(x,20,3);underground.blocks.put(ore,ModBlocks.IRON_ORE.get().defaultBlockState());underground.blocks.put(ore.above(),Blocks.CAVE_AIR.defaultBlockState());}
            check(new RestorationContent.UpdateOre().place(new FeaturePlaceContext<>(Optional.empty(),underground.level,null,RandomSource.create(seed),BlockPos.ZERO,NoneFeatureConfiguration.INSTANCE)),"Finds real exposed ores");
            check(underground.writes==4&&underground.get(buried).is(ModBlocks.GOLD_ORE.get())&&underground.get(water).is(Blocks.WATER),"Exactly four exposed anomalies; buried ore and water preserved");placed+=underground.writes;
            for(var p:underground.blocks.keySet())if(underground.get(p).is(RestorationContent.UPDATE.get()))check(p.getX()>=0&&p.getX()<16&&p.getZ()>=0&&p.getZ()<16,"Anomaly writes stay in its own chunk");
        }
        check(OldWorldSpawnCaps.cap(MobCategory.MONSTER,70)==70,"Outside old scope unchanged");
        OldWorldSpawnCaps.check(true,()->{check(OldWorldSpawnCaps.cap(MobCategory.MONSTER,70)==84&&OldWorldSpawnCaps.cap(MobCategory.CREATURE,10)==12,"Separate +20% caps");check(OldWorldSpawnCaps.cap(MobCategory.AMBIENT,15)==15,"Other categories unchanged");OldWorldSpawnCaps.check(false,()->{check(OldWorldSpawnCaps.cap(MobCategory.MONSTER,70)==70,"Nested overworld unaffected");return true;});check(OldWorldSpawnCaps.cap(MobCategory.MONSTER,70)==84,"Outer scope restored");return true;});
        try{OldWorldSpawnCaps.check(true,()->{throw new IllegalStateException("test");});}catch(IllegalStateException expected){}
        check(OldWorldSpawnCaps.cap(MobCategory.MONSTER,70)==70,"Exception restores scope");
        for(var path:Files.list(Path.of("src/main/resources/data/relict/worldgen/biome")).filter(p->p.getFileName().toString().startsWith("old_")).toList()){
            var biome=com.google.gson.JsonParser.parseString(Files.readString(path)).getAsJsonObject();var costs=biome.getAsJsonObject("spawn_costs");
            for(var entry:biome.getAsJsonObject("spawners").getAsJsonArray("monster"))check(!costs.has(entry.getAsJsonObject().get("type").getAsString()),"Monster not charged shared animal density cost");
            for(var entry:costs.entrySet())check(Math.abs(entry.getValue().getAsJsonObject().get("energy_budget").getAsDouble()-.546)<1e-8,"Animal budget +20%");
            double p=biome.get("creature_spawn_probability").getAsDouble();check(Math.abs(p/(1-p)/(.078/(1-.078))-1.2)<1e-7,"Expected generation groups +20%, not weight-only change");
        }
        LegacyWoodContent.configureFire();var fire=(FireBlock)Blocks.FIRE;
        for(var b:List.of(ModBlocks.OAK_PLANKS.get(),LegacyWoodContent.PLANKS.get(),LegacyWoodContent.STAIRS.get(),LegacyWoodContent.SLAB.get(),LegacyWoodContent.FENCE.get(),LegacyWoodContent.GATE.get()))check(fire.getBurnOdds(b.defaultBlockState())==20,"Native fire recognizes own wood: "+b);
        Map<TagKey<Item>,List<Holder<Item>>> tags=new HashMap<>();
        for(String name:List.of("planks","logs","wooden_stairs","wooden_slabs","wooden_fences","fence_gates")){
            var json=com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/minecraft/tags/item/"+name+".json"))).getAsJsonObject();var values=new ArrayList<Holder<Item>>();
            for(var v:json.getAsJsonArray("values"))if(v.isJsonPrimitive()&&!v.getAsString().startsWith("#"))values.add(BuiltInRegistries.ITEM.getHolderOrThrow(ResourceKey.create(Registries.ITEM,ResourceLocation.parse(v.getAsString()))));
            tags.put(TagKey.create(Registries.ITEM,ResourceLocation.withDefaultNamespace(name)),values);
        }
        chainmailFireTag(tags);
        BuiltInRegistries.ITEM.bindTags(tags);var cache=AbstractFurnaceBlockEntity.class.getDeclaredField("fuelCache");cache.setAccessible(true);cache.set(null,null);
        var fuel=AbstractFurnaceBlockEntity.getFuel();check(fuel.get(ModBlocks.OAK_PLANKS.get().asItem())==300&&fuel.get(LegacyWoodContent.PLANKS.get().asItem())==300&&fuel.get(LegacyWoodContent.SLAB.get().asItem())==150,"Native furnace fuel from actual resource tags");
        System.out.println("U PASS: retired registries, every native recipe/loot codec, native pyramid locate, four seated headings, exact fragile drops/fall, "+placed+" exposed updates, independent caps/density, native fire/fuel. No save touched; mixin application/live rendering not simulated.");
    }
}
