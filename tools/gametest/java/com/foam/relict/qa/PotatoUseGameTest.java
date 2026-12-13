package com.foam.relict.qa;

import com.foam.relict.potato.LashingPotatoHook;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoIslandBlocks;
import java.util.Map;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_survival_test")
@PrefixGameTestTemplate(false)
public final class PotatoUseGameTest {
    @GameTest(template = "survival_update")
    public static void poisonousPotatoPathsFollowDirtPathRules(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var origin = test.absolutePos(new BlockPos(2, 10, 2));
        var path = PotatoIslandBlocks.PATH.get();
        var soil = PotatoIslandBlocks.TERRE.get();
        var potatoes = List.of(soil, PotatoIslandBlocks.PEELGRASS.get(), PotatoIslandBlocks.CORRUPTED.get());
        for (int i = 0; i < potatoes.size(); i++) {
            var at = origin.east(i);
            level.setBlockAndUpdate(at, potatoes.get(i).defaultBlockState());
            var shovel = i == 1 ? ModItems.IRON_SHOVEL.get() : Items.IRON_SHOVEL;
            player.setItemInHand(InteractionHand.MAIN_HAND, shovel.getDefaultInstance());
            shovel.useOn(toolHit(player, at, Direction.UP));
            test.assertTrue(level.getBlockState(at).is(path), "A shovel flattens each potato soil into a poison path");
        }

        var blocked = origin.south();
        level.setBlockAndUpdate(blocked, soil.defaultBlockState());
        level.setBlockAndUpdate(blocked.above(), Blocks.STONE.defaultBlockState());
        Items.IRON_SHOVEL.useOn(toolHit(player, blocked, Direction.UP));
        test.assertTrue(level.getBlockState(blocked).is(soil), "A covered potato soil block cannot be flattened");
        var underside = origin.south(2);
        level.setBlockAndUpdate(underside, soil.defaultBlockState());
        Items.IRON_SHOVEL.useOn(toolHit(player, underside, Direction.DOWN));
        test.assertTrue(level.getBlockState(underside).is(soil), "A shovel cannot flatten potato soil from below");

        var coveredPlacement = blocked.east(2);
        level.setBlockAndUpdate(coveredPlacement.above(), Blocks.STONE.defaultBlockState());
        place(test, player, path, coveredPlacement);
        test.assertTrue(level.getBlockState(coveredPlacement).is(soil), "A path item placed under solid cover becomes potato soil");

        var tilled = origin.east();
        player.setItemInHand(InteractionHand.MAIN_HAND, Items.IRON_HOE.getDefaultInstance());
        Items.IRON_HOE.useOn(toolHit(player, tilled, Direction.UP));
        test.assertTrue(level.getBlockState(tilled).is(PotatoIslandBlocks.FARMLAND.get()), "The hoe still tills a poison path");

        var vanilla = blocked.east();
        level.setBlockAndUpdate(vanilla, Blocks.DIRT.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, Items.IRON_SHOVEL.getDefaultInstance());
        Items.IRON_SHOVEL.useOn(toolHit(player, vanilla, Direction.UP));
        test.assertTrue(level.getBlockState(vanilla).is(Blocks.DIRT_PATH), "A shovel still makes an ordinary dirt path on vanilla dirt");
        level.setBlockAndUpdate(origin.above(), Blocks.STONE.defaultBlockState());
        test.runAfterDelay(3, () -> {
            test.assertTrue(level.getBlockState(origin).is(soil), "A solid cover turns a poison path back into potato soil");
            test.assertTrue(level.getBlockState(origin.east(2)).is(path), "An exposed poison path stays a path");
            test.succeed();
        });
    }

    private static UseOnContext toolHit(Player player, BlockPos at, Direction face) {
        return new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), face, at, false));
    }

    @GameTest(template = "survival_update")
    public static void relatedCreativeItemsStayTogether(GameTestHelper test) {
        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, true, test.getLevel().registryAccess());
        var main = ModCreativeTabs.MAIN.get().getDisplayItems().stream()
                .map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()).toList();
        int flowers = main.indexOf("dandelion");
        test.assertTrue(flowers >= 0 && main.subList(flowers, flowers + 11).equals(java.util.List.of(
                        "dandelion", "poppy", "classic_poppy", "cyan_rose", "buttercup", "paeonia", "classic_brown_mushroom",
                        "classic_red_mushroom", "old_shrub", "classic_sugar_cane", "short_grass")),
                "The flowers, mushrooms and other ground plants are displayed together");
        test.assertTrue(main.indexOf("classic_boat") >= 0
                        && main.indexOf("obsidian_boat") == main.indexOf("classic_boat") + 1,
                "The boats are adjacent");
        var staves = java.util.Set.of("displacement_wand", "fire_wand", "potato_staff", "wind_wand");
        int first = main.indexOf("displacement_wand");
        test.assertTrue(first >= 0 && new java.util.HashSet<>(main.subList(first, first + staves.size())).equals(staves),
                "All four staves are adjacent in the main tab");
        test.assertTrue(ModCreativeTabs.POTATO.get().getDisplayItems().stream().anyMatch(stack -> stack.is(PotatoAdventure.STAFF.get())),
                "The potato tab retains its staff");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void hookAttachesAndCutsInCreative(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        var fixture = test.absolutePos(new BlockPos(2, 14, 2));
        // Keep the player and attachment inside the same tracked chunk.
        var start = new BlockPos(fixture.getX(), fixture.getY(), (fixture.getZ() & ~15) + 1);
        var target = start.offset(0, 1, 12);
        level.setBlockAndUpdate(target, Blocks.STONE.defaultBlockState());
        player.moveTo(start.getX() + .5, start.getY(), start.getZ() + .5, 0, 0);
        player.getAbilities().flying = true;
        var tool = PotatoAdventure.LASHING_POTATO.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
        test.assertTrue(tool.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "A flying player can attach the hook in the overworld");
        var hooks = level.getEntitiesOfClass(LashingPotatoHook.class, player.getBoundingBox().inflate(16),
                candidate -> candidate.getOwner() == player);
        test.assertTrue(hooks.size() == 1, "Initial cast registers exactly one hook for the player");
        var hook = hooks.getFirst();
        player.setItemInHand(InteractionHand.MAIN_HAND, player.getMainHandItem().copy());
        for (int i = 0; i < 6; i++) hook.tick();
        var motion = player.getDeltaMovement();
        test.assertTrue(!hook.isRemoved() && motion.z() > 0, "The hook keeps pulling after the stack is copied");
        tool.use(level, player, InteractionHand.MAIN_HAND);
        test.assertTrue(!player.isShiftKeyDown() && player.getDeltaMovement().y > motion.y()
                && player.getDeltaMovement().z > 0, "A second use releases the line with upward lift and some forward motion");
        for (int i = 0; i < 6; i++) hook.tick();
        test.assertTrue(hook.isRemoved(), "The released line retracts to the player");

        for (int i = 0; i < 6; i++) player.getCooldowns().tick();
        test.assertTrue(tool.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "The player can attach again after the cooldown");
        var replacementHooks = level.getEntitiesOfClass(LashingPotatoHook.class, player.getBoundingBox().inflate(16),
                candidate -> candidate.getOwner() == player);
        test.assertTrue(replacementHooks.size() == 1, "Recast registers exactly one hook for the player");
        var another = replacementHooks.getFirst();
        var hit = new BlockHitResult(Vec3.atCenterOf(target), Direction.NORTH, target, false);
        test.assertTrue(tool.onItemUseFirst(player.getMainHandItem(), new UseOnContext(player, InteractionHand.MAIN_HAND, hit))
                .consumesAction(), "Using on a block can retract the line before block interaction");
        another.tick();
        test.assertTrue(another.isRemoved(), "A hook recalled in flight is removed after it returns");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void wallsAndRootsConnect(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var start = test.absolutePos(new BlockPos(0, 11, 0));
        Block previous = Blocks.COBBLESTONE_WALL;
        place(test, player, previous, start);
        int offset = 1;
        for (var name : java.util.List.of("potone_wall", "taterstone_wall", "baked_potato_brick_wall", "charred_baked_potato_brick_wall")) {
            var wall = BuiltInRegistries.BLOCK.get(PotatoAdventure.id(name));
            var next = start.east(offset++);
            place(test, player, wall, next);
            test.assertTrue(level.getBlockState(next).is(BlockTags.WALLS)
                            && level.getBlockState(next).getValue(WallBlock.WEST_WALL) != WallSide.NONE
                            && level.getBlockState(next.west()).is(previous)
                            && level.getBlockState(next.west()).getValue(WallBlock.EAST_WALL) != WallSide.NONE,
                    "Wall connects in both directions: " + name);
            previous = wall;
        }

        var root = PotatoIslandBlocks.ROOTS.get();
        var at = start.south(2);
        level.setBlockAndUpdate(at, root.defaultBlockState());
        place(test, player, root, at.east());
        test.assertTrue(level.getBlockState(at).getValue(PipeBlock.EAST) && level.getBlockState(at.east()).getValue(PipeBlock.WEST),
                "Roots connect to existing roots on both sides");
        level.removeBlock(at.east(), false);
        test.assertTrue(!level.getBlockState(at).getValue(PipeBlock.EAST), "The connection is removed with its neighbor");
        test.succeed();
    }

    private static void place(GameTestHelper test, Player player, Block block, BlockPos at) {
        var hit = new BlockHitResult(Vec3.atBottomCenterOf(at), Direction.UP, at, false);
        var placement = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, new ItemStack(block), hit);
        test.getLevel().setBlockAndUpdate(at, block.getStateForPlacement(placement));
    }

    @GameTest(template = "survival_update")
    public static void squidSpawnsInOldWaters(GameTestHelper test) {
        var overworld = test.getLevel();
        var old = overworld.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var squid = ModEntities.OLD_SQUID.get();
        var biomes = old.registryAccess().registryOrThrow(Registries.BIOME);
        for (var name : java.util.List.of("old_ocean", "old_river")) {
            var spawns = biomes.get(PotatoAdventure.id(name)).getMobSettings().getMobs(MobCategory.WATER_CREATURE);
            test.assertTrue(spawns.unwrap().stream().anyMatch(entry -> entry.type == squid), name + " can generate classic squid");
        }
        var at = test.absolutePos(new BlockPos(72, 0, 72)).atY(old.getSeaLevel() - 4);
        old.setBlock(at.below(), Blocks.WATER.defaultBlockState(), 2);
        old.setBlock(at, Blocks.WATER.defaultBlockState(), 2);
        old.setBlock(at.above(), Blocks.WATER.defaultBlockState(), 2);
        test.assertTrue(SpawnPlacements.checkSpawnRules(squid, old, MobSpawnType.NATURAL, at, old.random)
                        && !SpawnPlacements.checkSpawnRules(squid, overworld, MobSpawnType.NATURAL, at, overworld.random),
                "The registered placement allows water in the old world only");
        var egg = ModItems.OLD_SQUID_SPAWN_EGG.get();
        test.assertTrue(egg.getType(egg.getDefaultInstance()) == squid, "The egg produces the classic squid");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void potatoOresCook(GameTestHelper test) {
        var level = test.getLevel();
        var outputs = Map.of(
                "potone_copper_ore", "minecraft:copper_ingot", "potone_iron_ore", "minecraft:iron_ingot",
                "potone_gold_ore", "minecraft:gold_ingot", "potone_diamond_ore", "minecraft:diamond",
                "potone_lapis_ore", "minecraft:lapis_lazuli", "potone_redstone_ore", "minecraft:redstone",
                "resin_ore", "relict:toxic_resin", "poisonous_potato_ore", "relict:poisonous_potato");
        for (var entry : outputs.entrySet()) {
            for (String method : new String[]{"smelting", "blasting"}) {
                var id = ResourceLocation.fromNamespaceAndPath("relict", entry.getKey() + "_" + method);
                var recipe = (AbstractCookingRecipe) level.getRecipeManager().byKey(id).orElseThrow().value();
                var result = recipe.getResultItem(level.registryAccess());
                test.assertTrue(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.getItem()).toString()
                        .equals(entry.getValue()), "Ore has the correct cooked output: " + id);
            }
        }
        test.succeed();
    }
}
