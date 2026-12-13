package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.april.LoveGolem;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.expansion.ClassicSpawnerBlock;
import com.foam.relict.historical.RelictExtras;
import com.foam.relict.world.OldVillageStructure;
import java.util.Optional;
import java.util.HashSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.LoggerFactory;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class LoveUpdateGameTest {
    @GameTest(batch = "love_update", templateNamespace = "minecraft", template = "igloo/top")
    public static void legacyGuardLoadsAsLoveGolem(GameTestHelper test) {
        var level = test.getLevel();
        var oldGuard = new CompoundTag();
        oldGuard.putString("id", "relict:village_guard");
        var loaded = EntityType.create(oldGuard, level).orElseThrow();
        test.assertTrue(loaded instanceof LoveGolem && loaded.getType() == AprilContent.LOVE_GOLEM.get(),
                "Legacy guard entity data must resolve to a Love Golem");
        var player = test.makeMockServerPlayerInLevel();
        var golem = (LoveGolem) loaded;
        golem.setTarget(player);
        test.assertTrue(golem.getTarget() == null && !golem.canAttack(player), "Migrated golem has no hostile behavior");
        test.assertTrue(BuiltInRegistries.ITEM.get(AprilContent.id("village_guard_spawn_egg")) == AprilContent.GOLEM_EGG.get(),
                "Legacy eggs resolve to Love Golem eggs");
        test.succeed();
    }

    @GameTest(batch = "love_update", templateNamespace = "minecraft", template = "igloo/top")
    public static void loveArrowAppliesNormalBreeding(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        Vec3 center = Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(4, 9, 4)));
        var first = EntityType.COW.create(level);
        var second = EntityType.COW.create(level);
        var infant = EntityType.COW.create(level);
        var coolingDown = EntityType.COW.create(level);
        var diamond = AprilContent.DIAMOND_CHICKEN.get().create(level);
        var spectatorsCopy = EntityType.COW.create(level);
        infant.setAge(-24000);
        coolingDown.setAge(6000);
        test.assertTrue(AprilContent.LOVE_ARROW_ITEM.get().getDefaultInstance().is(ItemTags.ARROWS)
                && Items.ARROW.getDefaultInstance().is(ItemTags.ARROWS), "Both kinds are usable arrow ammunition");
        var animals = java.util.List.of(first, second, infant, coolingDown, diamond, spectatorsCopy);
        for (int index = 0; index < animals.size(); index++) {
            Animal animal = animals.get(index);
            animal.setPos(center.add(index % 3 * 2, 0, index / 3 * 3));
            animal.setNoAi(true);
            level.addFreshEntity(animal);
            var ammo = AprilContent.LOVE_ARROW_ITEM.get().getDefaultInstance();
            if (animal == spectatorsCopy) ammo.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
            var arrow = AprilContent.LOVE_ARROW_ITEM.get().createArrow(level, ammo, player, Items.BOW.getDefaultInstance());
            arrow.setPos(animal.position().add(-1, animal.getBbHeight() * 0.5, 0));
            arrow.setDeltaMovement(2, 0, 0);
            arrow.tick();
            test.assertTrue(arrow.isRemoved(), "Love arrow is consumed on entity collision: " + animal.getType());
            test.assertTrue(animal.getHealth() == animal.getMaxHealth(), "Love arrows deal no damage");
        }
        test.assertTrue(first.canMate(second), "Two normally fertile adult cows struck by arrows are ready to breed");
        test.assertTrue(!infant.isInLove() && !coolingDown.isInLove() && !diamond.isInLove() && !spectatorsCopy.isInLove(),
                "Babies, cooldown, diamond chicken and extra Multishot arrows are excluded");

        var normalArrow = ((net.minecraft.world.item.ArrowItem) Items.ARROW)
                .createArrow(level, Items.ARROW.getDefaultInstance(), player, Items.BOW.getDefaultInstance());
        test.assertTrue(normalArrow.getType() == EntityType.ARROW && normalArrow.pickup == AbstractArrow.Pickup.ALLOWED,
                "Vanilla arrows use regular projectiles and pickup");
        animals.forEach(Animal::discard);
        test.succeed();
    }

    @GameTest(batch = "love_update", templateNamespace = "minecraft", template = "igloo/top")
    public static void villageAddsOneLoveGolem(GameTestHelper test) {
        var level = test.getLevel();
        var origin = test.absolutePos(new BlockPos(0, 10, 0));
        var piece = new OldVillageStructure.VillagePiece(1, origin.getX(), origin.getY(), origin.getZ(), 0, false);
        var home = piece.world(6, 1, 3);
        var clip = new BoundingBox(origin.getX() - 2, origin.getY() - 9, origin.getZ() - 2,
                origin.getX() + 16, origin.getY() + 8, origin.getZ() + 16);
        var generator = level.getChunkSource().getGenerator();
        var random = RandomSource.create(1514);
        piece.postProcess(level, level.structureManager(), generator, random, clip, new ChunkPos(home), home);
        var golems = level.getEntitiesOfClass(LoveGolem.class, new AABB(home).inflate(2));
        test.assertTrue(golems.size() == 1 && golems.getFirst().isPersistenceRequired(), "One persistent Love Golem spawns");
        var reloaded = new OldVillageStructure.VillagePiece(piece.createTag(null));
        reloaded.postProcess(level, level.structureManager(), generator, random, clip, new ChunkPos(home), home);
        test.assertTrue(level.getEntitiesOfClass(LoveGolem.class, new AABB(home).inflate(2)).size() == 1,
                "Reloading a successful piece must not duplicate its golem");
        golems.getFirst().discard();
        test.succeed();
    }

    @GameTest(batch = "love_update", templateNamespace = "minecraft", template = "igloo/top")
    public static void loveDungeonSamplesSuccessfulRooms(GameTestHelper test) {
        var level = test.getLevel();
        var generator = level.getChunkSource().getGenerator();
        var dungeon = ClassicExpansion.DUNGEON.get();
        BlockPos center = test.absolutePos(new BlockPos(4, 10, 4));
        var seeds = RandomSource.create(1514);
        int loveRooms = 0;
        var chestLayouts = new HashSet<List<Integer>>();
        int samples = 192;
        for (int i = 0; i < samples; i++) {
            long seed = seeds.nextLong();
            var sizes = RandomSource.create(seed);
            int rx = 2 + sizes.nextInt(2);
            int rz = 2 + sizes.nextInt(2);
            for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 3, 4))) {
                level.setBlock(pos, Blocks.STONE.defaultBlockState(), 2);
            }
            var opening = center.offset(rx + 1, 0, 0);
            level.setBlock(opening, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(opening.above(), Blocks.AIR.defaultBlockState(), 2);
            var context = new FeaturePlaceContext<>(Optional.empty(), level, generator, RandomSource.create(seed),
                    center, FeatureConfiguration.NONE);
            test.assertTrue(dungeon.place(context), "Dry enclosed dungeon fixture should succeed");
            test.assertTrue(level.isEmptyBlock(opening) && level.isEmptyBlock(opening.above()), "Opening stays clear");
            if (level.getBlockState(center.below()).is(RelictExtras.QUARTZ.get())) {
                loveRooms++;
                test.assertTrue(level.getBlockState(center.offset(-rx, 0, rz)).is(Blocks.CRAFTING_TABLE)
                        && level.getBlockState(center.offset(rx, 0, rz)).is(Blocks.FURNACE), "Quartz room has furnishings");
                test.assertTrue(level.getBlockEntity(center) instanceof ClassicSpawnerBlock.Entity cage
                        && cage.saveWithoutMetadata(level.registryAccess()).getCompound("SpawnData")
                        .getCompound("entity").getString("id").equals("relict:old_pig"), "Quartz room has the old-pig cage");
                var cage = (ClassicSpawnerBlock.Entity) level.getBlockEntity(center);
                var spawn = cage.saveWithoutMetadata(level.registryAccess()).getCompound("SpawnData");
                test.assertTrue(spawn.contains("custom_spawn_rules") && !level.getBlockState(center.below()).is(Blocks.QUARTZ_BLOCK),
                        "The pig's spawner allows its quartz floor and uses Relict quartz");
                var chest = (RandomizableContainerBlockEntity) level.getBlockEntity(center.offset(-rx, 0, 0));
                test.assertTrue(chest.getLootTable().location().equals(AprilContent.id("chests/love_dungeon")),
                        "Quartz room uses love loot table");
                var slots = new java.util.ArrayList<Integer>();
                for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                    var stack = chest.getItem(slot);
                    if (stack.isEmpty()) continue;
                    test.assertTrue(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("relict"),
                            "The love dungeon chest contains Relict items");
                    slots.add(slot);
                }
                test.assertTrue(slots.size() >= 3 && chest.getLootTable() == null, "The chest rolls its loot on first access");
                chestLayouts.add(List.copyOf(slots));
            } else {
                test.assertTrue(level.getBlockState(center).is(ClassicExpansion.SPAWNER.get()), "Normal room still has old spawner");
            }
        }
        LoggerFactory.getLogger("Relict love update").info("Love dungeon sample: {} of {} successful rooms", loveRooms, samples);
        test.assertTrue(loveRooms >= 34 && loveRooms <= 62, "Expected about 25% love dungeons, got " + loveRooms + "/" + samples);
        test.assertTrue(chestLayouts.size() > 1, "The chests distribute their loot across different slots");
        test.succeed();
    }
}
