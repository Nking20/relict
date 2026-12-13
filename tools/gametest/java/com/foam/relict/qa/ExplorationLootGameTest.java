package com.foam.relict.qa;

import com.foam.relict.earth.EarthMobs;
import com.foam.relict.expansion.ClassicSpawnerBlock;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.BetaContent;
import com.foam.relict.world.TutorialRuinsGameTest;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_exploration_loot_test")
@PrefixGameTestTemplate(false)
public final class ExplorationLootGameTest {
    @GameTest(template = "survival_update")
    public static void melonGolemPlacesRelictSnow(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(new BlockPos(4, 5, 4));
        var ordinaryAt = at.east(3);
        level.setBlockAndUpdate(at.below(), ModBlocks.GRASS_BLOCK.get().defaultBlockState());
        level.setBlockAndUpdate(ordinaryAt.below(), Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(ordinaryAt, Blocks.AIR.defaultBlockState());
        var melon = EarthMobs.MELON_GOLEM.get().create(level);
        var ordinary = EntityType.SNOW_GOLEM.create(level);
        melon.moveTo(Vec3.atBottomCenterOf(at));
        ordinary.moveTo(Vec3.atBottomCenterOf(ordinaryAt));
        melon.aiStep();
        ordinary.aiStep();
        test.assertTrue(level.getBlockState(at).is(BetaContent.SNOW.get()) && level.getBlockState(ordinaryAt).is(Blocks.SNOW),
                "Only melon golems leave the Relict snow layer");
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void ruinsUseAChestLootTable(GameTestHelper test) {
        TutorialRuinsGameTest.forestStash(test);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void embeddedWatcherRoomUsesTheBuriedPool(GameTestHelper test) {
        TutorialRuinsGameTest.hillsideWatchroom(test);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void snowRouteLinksAWatchroomToARealMiningShelter(GameTestHelper test) {
        TutorialRuinsGameTest.snowRoute(test);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void quartzDungeonUsesRelictBlocksAndLoot(GameTestHelper test) {
        LoveUpdateGameTest.loveDungeonSamplesSuccessfulRooms(test);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void giantTreeBuildsAnAccessibleSpiderNest(GameTestHelper test) {
        var level = test.getLevel();
        var registry = level.registryAccess();
        var oak = registry.registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("infdev_ancient_oak"));
        var config = (TreeConfiguration) oak.config();
        test.assertTrue(config.decorators.size() == 1, "Naturally placed giant oaks carry the nest decorator");
        var incoming = JsonParser.parseString("""
                {"type":"relict:ancient_oak_spider_nest","chance":1}
                """);
        var always = TreeDecorator.CODEC.parse(registry.createSerializationContext(JsonOps.INSTANCE), incoming).getOrThrow();
        var testing = new TreeConfiguration.TreeConfigurationBuilder(config.trunkProvider, config.trunkPlacer,
                config.foliageProvider, config.foliagePlacer, config.rootPlacer, config.minimumSize)
                .dirt(config.dirtProvider).decorators(List.of(always)).ignoreVines().build();
        var tree = new ConfiguredFeature<>(Feature.TREE, testing);
        var origin = test.absolutePos(new BlockPos(7, 175, 7));
        for (var pos : BlockPos.betweenClosed(origin.offset(-2, -1, -2), origin.offset(2, -1, 2))) {
            level.setBlock(pos, ModBlocks.DIRT.get().defaultBlockState(), 2);
        }
        test.assertTrue(tree.place(level, level.getChunkSource().getGenerator(), RandomSource.create(434), origin),
                "The giant oak grows on a supported footprint");
        BlockPos spider = null;
        BlockPos supply = null;
        for (var pos : BlockPos.betweenClosed(origin.offset(-16, 18, -16), origin.offset(16, 74, 16))) {
            var entity = level.getBlockEntity(pos);
            if (entity instanceof ClassicSpawnerBlock.Entity spawner && spawner.saveWithoutMetadata(registry)
                    .getCompound("SpawnData").getCompound("entity").getString("id").equals("relict:classic_spider")) {
                spider = pos.immutable();
            }
            if (entity instanceof RandomizableContainerBlockEntity chest && chest.getLootTable() != null
                    && chest.getLootTable().location().equals(id("chests/exploration_canopy"))) {
                supply = pos.immutable();
            }
        }
        test.assertTrue(spider != null && supply != null && spider.distManhattan(supply) <= 2,
                "A spider spawner and loot chest share a space in the actual giant tree");
        test.assertTrue(level.isEmptyBlock(spider.above()) && level.isEmptyBlock(supply.above()),
                "Both the spawner and chest have interior headroom");
        test.succeed();
    }

    private static ResourceLocation id(String path) { return ResourceLocation.fromNamespaceAndPath("relict", path); }
}
