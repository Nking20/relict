import com.foam.relict.prim.*;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.*;
import io.netty.buffer.Unpooled;
import java.nio.file.*;
import java.util.*;
import net.minecraft.SharedConstants;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Native codecs and registration entry point; reflection only unfreezes this isolated test JVM. */
class PrimContentProbe {
    static void check(boolean yes,String why){if(!yes)throw new AssertionError(why);}
    static com.google.gson.JsonElement json(String file)throws Exception{return com.google.gson.JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/relict/"+file)));}
    public static void main(String[] args)throws Exception{
        net.neoforged.fml.loading.LoadingModList.of(List.of(),List.of(),List.of(),List.of(),Map.of());
        SharedConstants.tryDetectVersion();Bootstrap.bootStrap();
        var bus=BusBuilder.builder().build();new com.foam.relict.RelictMod(bus);
        var frozen=MappedRegistry.class.getDeclaredField("frozen");frozen.setAccessible(true);
        var holders=MappedRegistry.class.getDeclaredField("unregisteredIntrusiveHolders");holders.setAccessible(true);
        var ctor=RegisterEvent.class.getDeclaredConstructor(ResourceKey.class,Registry.class);ctor.setAccessible(true);
        frozen.setBoolean(BuiltInRegistries.REGISTRY,false);
        if(!BuiltInRegistries.REGISTRY.containsKey(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES.location()))
            Registry.register((Registry)BuiltInRegistries.REGISTRY,net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.FLUID_TYPES.location(),net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES);
        for(Registry<?> registry:List.of(BuiltInRegistries.MOB_EFFECT,BuiltInRegistries.SOUND_EVENT,BuiltInRegistries.ARMOR_MATERIAL,net.neoforged.neoforge.registries.NeoForgeRegistries.FLUID_TYPES,BuiltInRegistries.FLUID,BuiltInRegistries.BLOCK,BuiltInRegistries.ITEM,BuiltInRegistries.ENTITY_TYPE,BuiltInRegistries.BLOCK_ENTITY_TYPE,BuiltInRegistries.FEATURE,BuiltInRegistries.TREE_DECORATOR_TYPE)){
            frozen.setBoolean(registry,false);if(List.of(BuiltInRegistries.FLUID,BuiltInRegistries.BLOCK,BuiltInRegistries.ITEM,BuiltInRegistries.ENTITY_TYPE,BuiltInRegistries.BLOCK_ENTITY_TYPE).contains(registry))holders.set(registry,new IdentityHashMap<>());
            bus.post(ctor.newInstance(registry.key(),registry));
        }
        for(Registry<?> registry:List.of(BuiltInRegistries.BIOME_SOURCE,BuiltInRegistries.CHUNK_GENERATOR)){
            frozen.setBoolean(registry,false);var event=ctor.newInstance(registry.key(),registry);
            com.foam.relict.world.OldWorldBiomeSource.register(event);com.foam.relict.world.OldWorldChunkGenerator.register(event);
        }
        check(!PrimContent.HEROBRINE.getKey().equals(HistoricalContent.HUMAN.getKey()),"Separate Human and Herobrine IDs");
        check(PrimContent.HEROBRINE.get().getCategory()==net.minecraft.world.entity.MobCategory.MISC,"Not a hostile/boss mob category");
        check(!HerobrineEntity.shouldVanish(1,4,false)&&!HerobrineEntity.shouldVanish(100,4,false),"Nearby spawn egg must not instantly vanish");
        check(!HerobrineEntity.shouldVanish(59,4,true)&&HerobrineEntity.shouldVanish(60,63.9,true)&&HerobrineEntity.shouldVanish(1200,1000,false),"Armed approach/grace/lifetime boundaries");
        check(!HistoricalContent.LIVING_PIGMAN.getKey().equals(HistoricalContent.PIGMAN.getKey()),"Living and zombie pigmen remain separate");
        check(com.foam.relict.april.AprilContent.LOVE_GOLEM.get().getCategory()==net.minecraft.world.entity.MobCategory.MISC,"Love golem is not hostile");
        int transitions=0;for(int t=20;t<=com.foam.relict.historical.NetherReactorBlock.DURATION;t+=20)if(com.foam.relict.historical.NetherReactorBlock.historicalSecond(t)!=com.foam.relict.historical.NetherReactorBlock.historicalSecond(t-20))transitions++;
        check(transitions==45&&com.foam.relict.historical.NetherReactorBlock.DURATION==1800,"90s reactor runs every original stage exactly once");
        Map<BlockPos,BlockState> blocks=new HashMap<>();BlockPos base=new BlockPos(0,64,0),fire=base.above(2);
        for(int x=-1;x<=1;x++)for(int z=-1;z<=1;z++)blocks.put(base.offset(x,0,z),Blocks.GOLD_BLOCK.defaultBlockState());
        blocks.put(base,Blocks.MOSSY_COBBLESTONE.defaultBlockState());blocks.put(base.above(),Blocks.NETHERRACK.defaultBlockState());blocks.put(fire,Blocks.FIRE.defaultBlockState());
        for(int x:new int[]{-1,1})for(int z:new int[]{-1,1})blocks.put(base.offset(x,1,z),Blocks.REDSTONE_TORCH.defaultBlockState());
        java.util.function.Function<BlockPos,BlockState> get=p->blocks.getOrDefault(p,Blocks.AIR.defaultBlockState());
        check(HerobrineAltar.valid(fire,get),"Canonical vanilla altar");
        blocks.remove(fire);check(!HerobrineAltar.valid(fire,get),"Complete structure without fire must not trigger");blocks.put(fire,Blocks.FIRE.defaultBlockState());
        BlockPos corner=base.offset(1,1,1);blocks.remove(corner);check(!HerobrineAltar.valid(fire,get),"All four standing torches required");blocks.put(corner,Blocks.REDSTONE_TORCH.defaultBlockState());
        blocks.put(base,HistoricalContent.REACTOR.get().defaultBlockState());check(!HerobrineAltar.valid(fire,get),"Reactor cannot cross-trigger altar");
        blocks.put(base,ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState());blocks.put(base.above(),HistoricalContent.OLD_NETHERRACK.get().defaultBlockState());check(HerobrineAltar.valid(fire,get),"Existing PRIM equivalents are accepted");
        int count=0;for(int x=0;x<7;x++)for(int y=0;y<5;y++)for(int z=0;z<7;z++)if(IndevSpawnHouse.shell(x,y,z))count++;
        check(count==168,"119 shell blocks plus49 ground blocks");check(!IndevSpawnHouse.shell(3,1,6)&&!IndevSpawnHouse.shell(3,2,6)&&IndevSpawnHouse.shell(3,3,6),"Open 1x2 doorway");
        check(IndevSpawnHouse.adaptedCount(Items.TNT,99)==64&&IndevSpawnHouse.adaptedCount(Items.IRON_PICKAXE,99)==1,"No illegal 99 stacks or stacked tools");
        var configured=new MappedRegistry<ConfiguredFeature<?,?>>(Registries.CONFIGURED_FEATURE,Lifecycle.stable());
        var placed=new MappedRegistry<PlacedFeature>(Registries.PLACED_FEATURE,Lifecycle.stable());
        var biomes=new MappedRegistry<net.minecraft.world.level.biome.Biome>(Registries.BIOME,Lifecycle.stable());
        for(String name:List.of("old_plains","old_birch_forest","old_desert","old_forest","old_mountains","old_ocean","old_river","old_snowy_plains","rainforest","classic_jungle"))Registry.register(biomes,ResourceLocation.fromNamespaceAndPath("relict",name),new net.minecraft.world.level.biome.Biome.BiomeBuilder().hasPrecipitation(true).temperature(.6F).downfall(.6F).specialEffects(new net.minecraft.world.level.biome.BiomeSpecialEffects.Builder().skyColor(7907327).fogColor(12638463).waterColor(2638591).waterFogColor(329011).build()).mobSpawnSettings(net.minecraft.world.level.biome.MobSpawnSettings.EMPTY).generationSettings(net.minecraft.world.level.biome.BiomeGenerationSettings.EMPTY).build());
        List<Registry<?>> registries=new ArrayList<>();BuiltInRegistries.REGISTRY.forEach(registries::add);registries.add(configured);registries.add(placed);registries.add(biomes);
        var lookup=new RegistryAccess.ImmutableRegistryAccess(registries);var ops=RegistryOps.create(JsonOps.INSTANCE,lookup);
        var cfg=ConfiguredFeature.DIRECT_CODEC.parse(ops,json("worldgen/configured_feature/leafless_birch.json")).getOrThrow();
        Registry.register(configured,ResourceLocation.fromNamespaceAndPath("relict","leafless_birch"),cfg);
        PlacedFeature.DIRECT_CODEC.parse(ops,json("worldgen/placed_feature/leafless_birch.json")).getOrThrow();
        net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.parse(ops,json("loot_table/entities/herobrine.json")).getOrThrow();
        // New independent materials, original sound IDs and all 20 effective attack speeds.
        check(com.foam.relict.expansion.ClassicExpansion.ARMOR.size()==20,"Five complete independent armor sets");
        for(var armor:com.foam.relict.expansion.ClassicExpansion.ARMOR.values())check(armor.get().getDefaultInstance().isDamageableItem(),"Armor has real durability");
        int tools=0;for(var entry:com.foam.relict.registry.ModItems.ITEMS.getEntries())if(entry.get() instanceof net.minecraft.world.item.TieredItem){
            var modifiers=entry.get().getDefaultInstance().getOrDefault(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS,net.minecraft.world.item.component.ItemAttributeModifiers.EMPTY);
            double speed=4;for(var modifier:modifiers.modifiers())if(modifier.attribute().equals(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED))speed+=modifier.modifier().amount();
            check(speed==10,"Effective attack speed is 10: "+entry.getId());tools++;
        }check(tools==10,"Remaining iron/diamond tools checked after retirement");
        check(com.foam.relict.expansion.ClassicExpansion.BRICKS.get()!=Blocks.BRICKS&&ModBlocks.GLASS.get()!=Blocks.GLASS,"Independent brick/glass IDs");
        check(!com.foam.relict.client.HistoricalBlockModels.class.isAnnotationPresent(net.neoforged.fml.common.EventBusSubscriber.class),"No vanilla model replacement subscriber");
        check(!IndevSpawnHouse.class.isAnnotationPresent(net.neoforged.fml.common.EventBusSubscriber.class),"No overworld automatic hut subscriber");
        check(com.foam.relict.expansion.ClassicExpansion.doorType().doorOpen()==com.foam.relict.expansion.ClassicExpansion.DOOR_OPEN.get(),"Old door uses independent original sound");
        for(String feature:List.of("classic_birch","old_dungeon")){
            var decoded=ConfiguredFeature.DIRECT_CODEC.parse(ops,json("worldgen/configured_feature/"+feature+".json")).getOrThrow();Registry.register(configured,ResourceLocation.fromNamespaceAndPath("relict",feature),decoded);
            PlacedFeature.DIRECT_CODEC.parse(ops,json("worldgen/placed_feature/"+feature+".json")).getOrThrow();
        }
        for(String loot:List.of("entities/old_zombie","chests/old_dungeon","chests/indev_blocks","chests/indev_tnt","chests/indev_tools","chests/indev_cloth","blocks/classic_birch_leaves"))net.minecraft.world.level.storage.loot.LootTable.DIRECT_CODEC.parse(ops,json("loot_table/"+loot+".json")).getOrThrow();
        for(String material:List.of("leather","iron","gold","diamond"))for(String part:List.of("helmet","chestplate","leggings","boots"))net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops,json("recipe/classic_"+material+"_"+part+".json")).getOrThrow();
        var dimensionJson=json("dimension/old_world.json").getAsJsonObject().getAsJsonObject("generator").get("biome_source");
        var source=net.minecraft.world.level.biome.BiomeSource.CODEC.parse(ops,dimensionJson).getOrThrow();check(source.possibleBiomes().size()==10,"Eight preserved legacy biome choices plus rainforest and classic jungle");
        check(source instanceof com.foam.relict.world.OldWorldBiomeSource,"Own layered biome source, not modern temperature rectangles");
        check(new com.foam.relict.client.OldWorldDimensionEffects().getCloudHeight()==144,"Only old-world clouds raised to144");
        for(Registry<?> registry:List.of(BuiltInRegistries.STRUCTURE_TYPE,BuiltInRegistries.STRUCTURE_PIECE)){frozen.setBoolean(registry,false);com.foam.relict.expansion.OldHouseStructure.register(ctor.newInstance(registry.key(),registry));}
        net.minecraft.world.level.levelgen.structure.Structure.DIRECT_CODEC.parse(ops,json("worldgen/structure/old_house.json")).getOrThrow();
        var house=new com.foam.relict.expansion.OldHouseStructure.HousePiece(new BlockPos(20,70,30),1234);
        var oldTag=house.createTag(null);oldTag.remove("NpcMask");oldTag.remove("WobblyMask");oldTag.putInt("HumanMask",3);
        var houseCopy=new com.foam.relict.expansion.OldHouseStructure.HousePiece(oldTag);
        var newTag=houseCopy.createTag(null);
        check(newTag.getInt("WobblyMask")==3&&newTag.getInt("NpcMask")==3&&houseCopy.humanPosition(0).equals(house.humanPosition(0))
                &&!house.humanPosition(0).equals(house.humanPosition(1)),"Two classic house occupants have stable saved positions and legacy dedup mask");
        var cage=new com.foam.relict.expansion.ClassicSpawnerBlock.Entity(new BlockPos(0,20,0),com.foam.relict.expansion.ClassicExpansion.SPAWNER.get().defaultBlockState());
        cage.setEntityId(com.foam.relict.registry.ModEntities.OLD_ZOMBIE.get(),net.minecraft.util.RandomSource.create(3));
        var cageTag=cage.saveWithoutMetadata(lookup);var cageCopy=new com.foam.relict.expansion.ClassicSpawnerBlock.Entity(new BlockPos(0,20,0),cage.getBlockState());cageCopy.loadWithComponents(cageTag,lookup);
        check(cageCopy.getType().isValid(cageCopy.getBlockState())&&cageCopy.saveWithoutMetadata(lookup).getCompound("SpawnData").getCompound("entity").getString("id").equals("relict:old_zombie"),"Independent cage has valid type and persisted real spawner mob");
        var data=new PrimSavedData();data.hutPending=true;data.hutDone=true;data.hutArrivalPending=true;data.hutOrigin=new BlockPos(3,64,4);
        check(data.recordIgnition(fire,42)&&!data.recordIgnition(fire,42),"Same ignition processed once");
        var copy=PrimSavedData.FACTORY.deserializer().apply(data.save(new CompoundTag(),lookup),lookup);
        check(copy.hutPending&&copy.hutDone&&copy.hutArrivalPending&&copy.hutOrigin.equals(data.hutOrigin),"World-level house state and origin survive load");
        check(!copy.recordIgnition(fire,42)&&copy.recordIgnition(fire,43),"Reload does not replay an ignition; a new ignition is allowed");
        for(int i=0;i<1100;i++)copy.recordIgnition(new BlockPos(i,40,40),i);
        check(copy.save(new CompoundTag(),lookup).getList("Ignitions",Tag.TAG_COMPOUND).size()==1024,"Bounded altar history");
        var buffer=new net.minecraft.network.RegistryFriendlyByteBuf(Unpooled.buffer(),lookup);var packet=new CameraCapturePayload(15,UUID.randomUUID());
        CameraCapturePayload.CODEC.encode(buffer,packet);check(packet.equals(CameraCapturePayload.CODEC.decode(buffer)),"Camera entity ID+UUID packet roundtrip");buffer.release();
        try(var files=Files.list(Path.of("src/main/resources/data/relict/recipe"))){check(files.noneMatch(p->{try{return Files.readString(p).contains("relict:pe_camera");}catch(Exception e){throw new RuntimeException(e);}}),"Camera has no crafting recipe");}
        System.out.println("PASS: actual registrations; HIM/altar/timeline regressions; 20 armor and 10 effective attack speeds; independent visuals; old door sound; birch/dungeon/loot/16 armor recipe codecs; legacy biome source; saved two-Human hut mask; real spawner NBT; camera packet and no recipe.");
    }
}
