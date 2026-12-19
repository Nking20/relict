package com.foam.relict.historical;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.*;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

/** Independent historical registrations; vanilla registrations and trades are untouched. */
public final class HistoricalContent {
    private HistoricalContent() {}
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,RelictMod.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,RelictMod.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, RelictMod.MODID);
    public static final DeferredHolder<SoundEvent, SoundEvent> HUMAN_TRADE = SOUNDS.register("human_trade",
            id -> SoundEvent.createVariableRangeEvent(id));
    public static final DeferredItem<Item> RUBY=ITEMS.registerSimpleItem("ruby");
    public static final DeferredItem<Item> OLD_QUARTZ = ITEMS.registerSimpleItem("old_quartz");
    public static final DeferredBlock<Block> RUBY_ORE=BLOCKS.registerSimpleBlock("ruby_ore",BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_ORE));
    public static final DeferredBlock<CyanRose> CYAN_ROSE=BLOCKS.registerBlock("cyan_rose",CyanRose::new,BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerPotBlock> POTTED_CYAN_ROSE=BLOCKS.registerBlock("potted_cyan_rose",
            p->new FlowerPotBlock(()->(FlowerPotBlock)Blocks.FLOWER_POT,CYAN_ROSE,p),BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_POPPY));
    public static final DeferredBlock<NetherReactorBlock> REACTOR=BLOCKS.registerBlock("nether_reactor_core",NetherReactorBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3,6));
    public static final DeferredBlock<Block> GLOWING_OBSIDIAN=BLOCKS.registerBlock("glowing_obsidian",com.foam.relict.block.GlowingObsidianBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OBSIDIAN).strength(50,1200).lightLevel(s->12));
    public static final DeferredBlock<Block> OLD_NETHERRACK=BLOCKS.registerSimpleBlock("old_netherrack",BlockBehaviour.Properties.ofFullCopy(Blocks.NETHERRACK));
    public static final DeferredBlock<SoulSandBlock> OLD_SOUL_SAND = BLOCKS.registerBlock("old_soul_sand",
            SoulSandBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SOUL_SAND));
    public static final DeferredBlock<StairBlock> COBBLE_STAIRS=BLOCKS.registerBlock("old_cobblestone_stairs",
            p->new StairBlock(ModBlocks.COBBLESTONE.get().defaultBlockState(),p),BlockBehaviour.Properties.ofFullCopy(Blocks.COBBLESTONE_STAIRS));
    public static final DeferredBlock<DoorBlock> OAK_DOOR=BLOCKS.registerBlock("old_oak_door",p->new DoorBlock(com.foam.relict.expansion.ClassicExpansion.doorType(),p),BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR));
    public static final DeferredBlock<IronBarsBlock> GLASS_PANE=BLOCKS.registerBlock("old_glass_pane",IronBarsBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE));
    public static final DeferredBlock<FenceBlock> OAK_FENCE=BLOCKS.registerBlock("old_oak_fence",FenceBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE));
    public static final DeferredHolder<EntityType<?>,EntityType<HistoricalMobs.WobblySteve>> HUMAN=ENTITIES.register("human",()->EntityType.Builder
            .of(HistoricalMobs.WobblySteve::new,MobCategory.CREATURE).sized(.6F,1.8F).eyeHeight(1.62F).ridingOffset(-.64F).clientTrackingRange(8).build("relict:human"));
    public static final DeferredHolder<EntityType<?>,EntityType<HistoricalMobs.Human>> HUMAN_NPC=ENTITIES.register("human_npc",()->EntityType.Builder
            .of(HistoricalMobs.Human::new,MobCategory.CREATURE).sized(.6F,1.8F).eyeHeight(1.62F).ridingOffset(-.64F).clientTrackingRange(8).build("relict:human_npc"));
    public static final DeferredHolder<EntityType<?>, EntityType<RelictWanderer>> WANDERER = ENTITIES.register("wanderer",
            () -> EntityType.Builder.of(RelictWanderer::new, MobCategory.CREATURE).sized(.6F, 1.8F)
                    .eyeHeight(1.62F).ridingOffset(-.64F).clientTrackingRange(8).build("relict:wanderer"));
    public static final DeferredHolder<EntityType<?>,EntityType<ClassicWolf>> CLASSIC_WOLF=ENTITIES.register("classic_wolf",()->EntityType.Builder.of(ClassicWolf::new,MobCategory.CREATURE).sized(.6F,.85F).clientTrackingRange(8).build("relict:classic_wolf"));
    public static final DeferredItem<DeferredSpawnEggItem> CLASSIC_WOLF_EGG=ITEMS.register("classic_wolf_spawn_egg",()->new DeferredSpawnEggItem(CLASSIC_WOLF,0xd7d3d3,0x777777,new Item.Properties()));
    public static final DeferredHolder<EntityType<?>,EntityType<HistoricalMobs.Pigman>> PIGMAN=ENTITIES.register("old_zombie_pigman",()->EntityType.Builder
            .of(HistoricalMobs.Pigman::new,MobCategory.MONSTER).sized(.6F,1.95F).fireImmune().clientTrackingRange(8).build("relict:old_zombie_pigman"));
    public static final DeferredHolder<EntityType<?>,EntityType<HistoricalMobs.LivingPigman>> LIVING_PIGMAN=ENTITIES.register("living_pigman",()->EntityType.Builder
            .of(HistoricalMobs.LivingPigman::new,MobCategory.MONSTER).sized(.6F,1.8F).fireImmune().clientTrackingRange(8).build("relict:living_pigman"));
    public static final DeferredHolder<EntityType<?>,EntityType<Wildfire>> WILDFIRE=ENTITIES.register("wildfire",()->EntityType.Builder
            .of(Wildfire::new,MobCategory.MONSTER).sized(1.9F,2.5F).eyeHeight(2.1F).fireImmune().clientTrackingRange(10).build("relict:wildfire"));
    public static final DeferredHolder<EntityType<?>,EntityType<ClassicSpider>> CLASSIC_SPIDER=ENTITIES.register("classic_spider",()->EntityType.Builder
            .of(ClassicSpider::new,MobCategory.MONSTER).sized(1.4F,.9F).eyeHeight(.65F).clientTrackingRange(8).build("relict:classic_spider"));
    public static final DeferredHolder<EntityType<?>,EntityType<Iceologer>> ICEOLOGER=ENTITIES.register("iceologer",()->EntityType.Builder
            .of(Iceologer::new,MobCategory.MONSTER).sized(.6F,1.95F).clientTrackingRange(8).build("relict:iceologer"));
    public static final DeferredHolder<EntityType<?>,EntityType<RedDragon>> RED_DRAGON=ENTITIES.register("red_dragon",()->EntityType.Builder
            .of(RedDragon::new,MobCategory.MONSTER).sized(2.4F,1.4F).fireImmune().clientTrackingRange(12).build("relict:red_dragon"));
    public static final DeferredHolder<EntityType<?>,EntityType<ClassicCaveSpider>> CAVE_SPIDER=ENTITIES.register("classic_cave_spider",()->EntityType.Builder
            .of(ClassicCaveSpider::new,MobCategory.MONSTER).sized(.7F,.5F).clientTrackingRange(8).build("relict:classic_cave_spider"));
    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<NetherReactorBlock.ReactorEntity>> REACTOR_ENTITY=BLOCK_ENTITIES.register("nether_reactor_core",
            ()->BlockEntityType.Builder.of(NetherReactorBlock.ReactorEntity::new,REACTOR.get()).build(null));
    public static final DeferredItem<DeferredSpawnEggItem> HUMAN_EGG=ITEMS.register("human_spawn_egg",()->new DeferredSpawnEggItem(HUMAN,0x00aaaa,0x343498,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> HUMAN_NPC_EGG=ITEMS.register("human_npc_spawn_egg",()->new DeferredSpawnEggItem(HUMAN_NPC,0x00aaaa,0x343498,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> WANDERER_EGG = ITEMS.register("wanderer_spawn_egg",
            () -> new DeferredSpawnEggItem(WANDERER, 0xB59463, 0x75463A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> PIGMAN_EGG=ITEMS.register("old_zombie_pigman_spawn_egg",()->new DeferredSpawnEggItem(PIGMAN,0xea9393,0x4c682b,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> LIVING_PIGMAN_EGG=ITEMS.register("living_pigman_spawn_egg",()->new DeferredSpawnEggItem(LIVING_PIGMAN,0xe7a3a0,0x5c4534,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> WILDFIRE_EGG=ITEMS.register("wildfire_spawn_egg",()->new DeferredSpawnEggItem(WILDFIRE,0x9b4516,0xffcf42,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CLASSIC_SPIDER_EGG=ITEMS.register("classic_spider_spawn_egg",()->new DeferredSpawnEggItem(CLASSIC_SPIDER,0x6e482b,0xb58c59,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> ICEOLOGER_EGG=ITEMS.register("iceologer_spawn_egg",()->new DeferredSpawnEggItem(ICEOLOGER,0x547c94,0xbddfe8,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> RED_DRAGON_EGG=ITEMS.register("red_dragon_spawn_egg",()->new DeferredSpawnEggItem(RED_DRAGON,0x742a24,0xe2a18b,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CAVE_SPIDER_EGG=ITEMS.register("classic_cave_spider_spawn_egg",()->new DeferredSpawnEggItem(CAVE_SPIDER,0x0c424e,0xa80e0e,new Item.Properties()));
    static {
        for(var block:java.util.List.of(RUBY_ORE,CYAN_ROSE,REACTOR,GLOWING_OBSIDIAN,OLD_NETHERRACK,OLD_SOUL_SAND,COBBLE_STAIRS,OAK_DOOR,GLASS_PANE,OAK_FENCE))
            ITEMS.registerSimpleBlockItem(block);
    }
    public static void register(IEventBus bus) {
        IceologerSounds.register(bus);
        ENTITIES.addAlias(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"village_guard"),
                com.foam.relict.april.AprilContent.LOVE_GOLEM.getId());
        ITEMS.addAlias(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"village_guard_spawn_egg"),
                com.foam.relict.april.AprilContent.GOLEM_EGG.getId());
        BLOCKS.register(bus); ITEMS.register(bus); ENTITIES.register(bus); BLOCK_ENTITIES.register(bus); SOUNDS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e)->{
            e.put(HUMAN.get(),HistoricalMobs.WobblySteve.attributes().build());
            e.put(HUMAN_NPC.get(),HistoricalMobs.Human.attributes().build());
            e.put(WANDERER.get(), HistoricalMobs.Human.attributes().build());
            e.put(CLASSIC_WOLF.get(),net.minecraft.world.entity.animal.Wolf.createAttributes().add(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE,2).build());
            e.put(PIGMAN.get(),HistoricalMobs.Pigman.attributes().build());
            e.put(LIVING_PIGMAN.get(),HistoricalMobs.LivingPigman.attributes().build());
            e.put(WILDFIRE.get(),Wildfire.attributes().build());
            e.put(CLASSIC_SPIDER.get(),ClassicSpider.attributes().build());
            e.put(ICEOLOGER.get(),Iceologer.attributes().build());
            e.put(RED_DRAGON.get(),RedDragon.attributes().build());
            e.put(CAVE_SPIDER.get(),net.minecraft.world.entity.monster.CaveSpider.createCaveSpider().build());
        });
        bus.addListener(ClassicSpider::registerSpawns);
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e)->e.register(CLASSIC_WOLF.get(),net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,ClassicWolf::spawnable,net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener(Iceologer::registerSpawns);
        bus.addListener(RedDragon::registerSpawns);
        bus.addListener((net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent e)->e.register(CAVE_SPIDER.get(),net.minecraft.world.entity.SpawnPlacementTypes.ON_GROUND,net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,net.minecraft.world.entity.monster.Monster::checkMonsterSpawnRules,net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE));
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->
                ((FlowerPotBlock)Blocks.FLOWER_POT).addPlant(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"cyan_rose"),POTTED_CYAN_ROSE)));
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey())) ITEMS.getEntries().forEach(i->e.accept(i.get()));
            if(e.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS))e.accept(CLASSIC_WOLF_EGG.get());
            if(e.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)){e.accept(HUMAN_EGG.get());e.accept(HUMAN_NPC_EGG.get());e.accept(WANDERER_EGG.get());e.accept(PIGMAN_EGG.get());e.accept(LIVING_PIGMAN_EGG.get());e.accept(WILDFIRE_EGG.get());e.accept(CLASSIC_SPIDER_EGG.get());e.accept(ICEOLOGER_EGG.get());e.accept(RED_DRAGON_EGG.get());e.accept(CAVE_SPIDER_EGG.get());}
        });
    }
    /** No suspicious-stew effects or dye semantics inherited from modern FlowerBlock. */
    public static final class CyanRose extends BushBlock {
        public static final com.mojang.serialization.MapCodec<CyanRose> CODEC=simpleCodec(CyanRose::new);
        private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 10, 11);
        public CyanRose(BlockBehaviour.Properties p){super(p);}
        @Override public com.mojang.serialization.MapCodec<CyanRose> codec(){return CODEC;}
        @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            var offset = state.getOffset(level, pos);
            return SHAPE.move(offset.x, offset.y, offset.z);
        }
        @Override protected boolean mayPlaceOn(BlockState s,BlockGetter l,BlockPos p){
            return s.is(ModBlocks.GRASS_BLOCK.get())||s.is(ModBlocks.DIRT.get())||s.is(ModBlocks.FARMLAND.get())||super.mayPlaceOn(s,l,p);
        }
    }
}
