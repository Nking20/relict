package com.foam.relict.earth;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class EarthMobs {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SkeletonWolf>> SKELETON_WOLF =
            TYPES.register("skeleton_wolf", () -> EntityType.Builder.of(SkeletonWolf::new, MobCategory.MONSTER)
                    .sized(0.6F, 0.85F).eyeHeight(0.68F).clientTrackingRange(8).build("relict:skeleton_wolf"));
    public static final DeferredHolder<EntityType<?>, EntityType<MelonGolem>> MELON_GOLEM =
            TYPES.register("melon_golem", () -> EntityType.Builder.of(MelonGolem::new, MobCategory.CREATURE)
                    .sized(0.7F, 1.9F).eyeHeight(1.7F).clientTrackingRange(8).build("relict:melon_golem"));
    public static final DeferredHolder<EntityType<?>, EntityType<MelonSeed>> MELON_SEED =
            TYPES.register("melon_seed", () -> EntityType.Builder.<MelonSeed>of(MelonSeed::new, MobCategory.MISC)
                    .sized(0.18F, 0.18F).clientTrackingRange(4).updateInterval(2).build("relict:melon_seed"));

    private static final DeferredItem<DeferredSpawnEggItem> SKELETON_WOLF_EGG = ITEMS.register("skeleton_wolf_spawn_egg",
            () -> new DeferredSpawnEggItem(SKELETON_WOLF, 0xaaa69a, 0x433c3a, new Item.Properties()));
    private static final DeferredItem<DeferredSpawnEggItem> MELON_GOLEM_EGG = ITEMS.register("melon_golem_spawn_egg",
            () -> new DeferredSpawnEggItem(MELON_GOLEM, 0xe9f0ef, 0x6d861c, new Item.Properties()));

    private EarthMobs() {}

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, path);
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        ITEMS.register(bus);
        bus.addListener(EarthMobs::attributes);
        bus.addListener(EarthMobs::placements);
        bus.addListener(EarthMobs::creative);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(SKELETON_WOLF.get(), SkeletonWolf.attributes().build());
        event.put(MELON_GOLEM.get(), SnowGolem.createAttributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        event.register(SKELETON_WOLF.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> Monster.isDarkEnoughToSpawn(level, pos, random)
                        && Mob.checkMobSpawnRules(type, level, reason, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(MELON_GOLEM.get(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Mob::checkMobSpawnRules, RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS) || event.getTabKey().equals(ModCreativeTabs.MAIN.getKey())) {
            event.accept(SKELETON_WOLF_EGG.get());
            event.accept(MELON_GOLEM_EGG.get());
        }
    }
}
