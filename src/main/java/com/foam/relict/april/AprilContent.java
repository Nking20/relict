package com.foam.relict.april;

import com.foam.relict.RelictMod;
import com.foam.relict.prim.PrimContent;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

public final class AprilContent {
    public static final DeferredHolder<EntityType<?>, EntityType<PinkWither>> PINK_WITHER =
            PrimContent.ENTITIES.register("pink_wither", () -> EntityType.Builder.of(PinkWither::new, MobCategory.CREATURE)
                    .sized(0.9F, 3.5F).fireImmune().clientTrackingRange(8).build("relict:pink_wither"));
    public static final DeferredHolder<EntityType<?>, EntityType<DiamondChicken>> DIAMOND_CHICKEN =
            PrimContent.ENTITIES.register("diamond_chicken", () -> EntityType.Builder.of(DiamondChicken::new, MobCategory.CREATURE)
                    .sized(0.4F, 0.7F).clientTrackingRange(8).build("relict:diamond_chicken"));
    public static final DeferredHolder<EntityType<?>, EntityType<LoveGolem>> LOVE_GOLEM =
            PrimContent.ENTITIES.register("love_golem", () -> EntityType.Builder.of(LoveGolem::new, MobCategory.MISC)
                    .sized(1.4F, 2.7F).clientTrackingRange(10).build("relict:love_golem"));
    public static final DeferredHolder<EntityType<?>, EntityType<LoveArrow>> LOVE_ARROW =
            PrimContent.ENTITIES.register("love_arrow", () -> EntityType.Builder.<LoveArrow>of(LoveArrow::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(20).build("relict:love_arrow"));
    public static final DeferredItem<LoveArrow.Ammo> LOVE_ARROW_ITEM = PrimContent.ITEMS.register("love_arrow",
            () -> new LoveArrow.Ammo(new Item.Properties()));
    public static final DeferredHolder<EntityType<?>, EntityType<ObsidianBoat>> OBSIDIAN_BOAT =
            PrimContent.ENTITIES.register("obsidian_boat", () -> EntityType.Builder.<ObsidianBoat>of(ObsidianBoat::new, MobCategory.MISC)
                    .sized(1.375F, 0.5625F).fireImmune().clientTrackingRange(10).build("relict:obsidian_boat"));

    public static final DeferredItem<ObsidianBoat.BoatItem> BOAT_ITEM = PrimContent.ITEMS.register("obsidian_boat",
            () -> new ObsidianBoat.BoatItem(new Item.Properties().stacksTo(1).fireResistant()));
    public static final DeferredItem<DeferredSpawnEggItem> PINK_EGG = PrimContent.ITEMS.register("pink_wither_spawn_egg",
            () -> new DeferredSpawnEggItem(PINK_WITHER, 0xe794ac, 0xffe2e9, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CHICKEN_EGG = PrimContent.ITEMS.register("diamond_chicken_spawn_egg",
            () -> new DeferredSpawnEggItem(DIAMOND_CHICKEN, 0x43c5db, 0xbfffff, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GOLEM_EGG = PrimContent.ITEMS.register("love_golem_spawn_egg",
            () -> new DeferredSpawnEggItem(LOVE_GOLEM, 0xeea7bc, 0xcd2838, new Item.Properties()));
    public static final DeferredBlock<MobTrophyBlock> TROPHY = PrimContent.BLOCKS.register("mob_trophy",
            () -> new MobTrophyBlock(BlockBehaviour.Properties.of().strength(0.6F).noOcclusion().sound(SoundType.STONE)));
    public static final DeferredItem<MobTrophy.Item> TROPHY_ITEM = PrimContent.ITEMS.register("mob_trophy",
            () -> new MobTrophy.Item(TROPHY.get(), new Item.Properties()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MobTrophyBlockEntity>> TROPHY_ENTITY =
            ClassicExpansion.BLOCK_ENTITIES.register("mob_trophy",
                    () -> BlockEntityType.Builder.of(MobTrophyBlockEntity::new, TROPHY.get()).build(null));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<MobTrophy.Data>> TROPHY_DATA =
            PrimContent.COMPONENTS.registerComponentType("trophy_data", builder -> builder.persistent(MobTrophy.Data.CODEC));

    private AprilContent() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, path);
    }

    public static void register(IEventBus bus) {
        bus.addListener(TrophyUpgradeRecipe::register);
        bus.addListener(AprilContent::attributes);
        bus.addListener(AprilContent::creative);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(PINK_WITHER.get(), PinkWither.attributes().build());
        event.put(DIAMOND_CHICKEN.get(), DiamondChicken.attributes().build());
        event.put(LOVE_GOLEM.get(), IronGolem.createAttributes().build());
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModCreativeTabs.MAIN.getKey())) {
            event.accept(BOAT_ITEM.get());
            event.accept(LOVE_ARROW_ITEM.get());
        } else if (!event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            return;
        }
        event.accept(PINK_EGG.get());
        event.accept(CHICKEN_EGG.get());
        event.accept(GOLEM_EGG.get());
    }
}
