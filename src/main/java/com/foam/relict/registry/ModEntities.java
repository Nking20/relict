package com.foam.relict.registry;

import com.foam.relict.RelictMod;
import com.foam.relict.entity.MineSpriteEntity;
import com.foam.relict.entity.ClassicMobs;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoIslandBlocks;
import com.foam.relict.world.PotatoRegion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(BuiltInRegistries.ENTITY_TYPE, RelictMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<MineSpriteEntity>> MINE_SPRITE =
            ENTITY_TYPES.register("mine_sprite", () -> EntityType.Builder
                    .of(MineSpriteEntity::new, MobCategory.CREATURE)
                    .sized(0.6F, 1.25F)
                    .eyeHeight(1.05F)
                    .clientTrackingRange(8)
                    .updateInterval(3)
                    .build(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "mine_sprite").toString()));

    public static final DeferredHolder<EntityType<?>, EntityType<ClassicMobs.Cow>> OLD_COW =
            classic("old_cow", ClassicMobs.Cow::new, MobCategory.CREATURE, 0.9F, 1.3F, 1.105F);
    public static final DeferredHolder<EntityType<?>, EntityType<ClassicMobs.Pig>> OLD_PIG =
            classic("old_pig", ClassicMobs.Pig::new, MobCategory.CREATURE, 0.9F, 0.9F, 0.765F);
    public static final DeferredHolder<EntityType<?>, EntityType<ClassicMobs.Chicken>> OLD_CHICKEN =
            classic("old_chicken", ClassicMobs.Chicken::new, MobCategory.CREATURE, 0.4F, 0.7F, 0.644F);
    public static final DeferredHolder<EntityType<?>, EntityType<ClassicMobs.Sheep>> OLD_SHEEP =
            classic("old_sheep", ClassicMobs.Sheep::new, MobCategory.CREATURE, 0.9F, 1.3F, 1.235F);
    public static final DeferredHolder<EntityType<?>, EntityType<Squid>> OLD_SQUID =
            classic("old_squid", Squid::new, MobCategory.WATER_CREATURE, 0.8F, 0.8F, 0.4F);
    public static final DeferredHolder<EntityType<?>, EntityType<ClassicMobs.Zombie>> OLD_ZOMBIE =
            classic("old_zombie", ClassicMobs.Zombie::new, MobCategory.MONSTER, 0.6F, 1.95F, 1.74F);
    public static final DeferredHolder<EntityType<?>, EntityType<ClassicMobs.Skeleton>> OLD_SKELETON =
            classic("old_skeleton", ClassicMobs.Skeleton::new, MobCategory.MONSTER, 0.6F, 1.99F, 1.74F);

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> classic(
            String name, EntityType.EntityFactory<T> factory, MobCategory category,
            float width, float height, float eyeHeight) {
        return ENTITY_TYPES.register(name, () -> EntityType.Builder.of(factory, category)
                .sized(width, height).eyeHeight(eyeHeight).clientTrackingRange(8).updateInterval(3)
                .build(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, name).toString()));
    }

    private ModEntities() {
    }

    public static void register(IEventBus bus) {
        ENTITY_TYPES.register(bus);
        bus.addListener(ModEntities::registerSpawnPlacements);
    }

    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(MINE_SPRITE.get(), MineSpriteEntity.createAttributes().build());
        event.put(OLD_COW.get(), ClassicMobs.Cow.createAttributes().build());
        event.put(OLD_PIG.get(), ClassicMobs.Pig.createAttributes().build());
        event.put(OLD_CHICKEN.get(), ClassicMobs.Chicken.createAttributes().build());
        event.put(OLD_SHEEP.get(), ClassicMobs.Sheep.createAttributes().build());
        event.put(OLD_SQUID.get(), Squid.createAttributes().build());
        event.put(OLD_ZOMBIE.get(), ClassicMobs.Zombie.createAttributes().build());
        event.put(OLD_SKELETON.get(), ClassicMobs.Skeleton.createAttributes().build());
    }

    private static void registerSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        animalPlacement(event, OLD_COW.get());
        animalPlacement(event, OLD_PIG.get());
        animalPlacement(event, OLD_CHICKEN.get());
        animalPlacement(event, OLD_SHEEP.get());
        event.register(OLD_SQUID.get(), SpawnPlacementTypes.IN_WATER, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type, level, reason, pos, random) -> level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                        && WaterAnimal.checkSurfaceWaterAnimalSpawnRules(type, level, reason, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        monsterPlacement(event, OLD_ZOMBIE.get());
        monsterPlacement(event, OLD_SKELETON.get());
        event.register(
                MINE_SPRITE.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (entityType, level, spawnType, pos, random) -> pos.getY() <= 50
                        && level.getMaxLocalRawBrightness(pos) <= 7
                        && Mob.checkMobSpawnRules(entityType, level, spawnType, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
    }

    private static <T extends Animal> void animalPlacement(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (entityType, level, reason, pos, random) -> level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                        && (Animal.checkAnimalSpawnRules(entityType, level, reason, pos, random)
                            || PotatoRegion.contains(level.getBiome(pos))
                            && (level.getBlockState(pos.below()).is(PotatoIslandBlocks.PEELGRASS.get())
                                || level.getBlockState(pos.below()).is(PotatoIslandBlocks.CORRUPTED.get()))
                            && level.getRawBrightness(pos, 0) > 8),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }

    private static <T extends Monster> void monsterPlacement(RegisterSpawnPlacementsEvent event, EntityType<T> type) {
        event.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (entityType, level, reason, pos, random) -> level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                        && Monster.checkMonsterSpawnRules(entityType, level, reason, pos, random),
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
