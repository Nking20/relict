package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyBlockEntity;
import com.foam.relict.historical.CraftmineGear;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.restoration.RestorationContent;
import com.foam.relict.restoration.RestorationContent.GiftChestEntity;
import com.foam.relict.restoration.BetaContent;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_holiday_test")
@PrefixGameTestTemplate(false)
public final class HolidayHistoryGameTest {
    @GameTest(template = "survival_update")
    public static void presentsUseNativeInventories(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var gift = RestorationContent.RED_GIFT.get();
        int index = 0;
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            var first = test.absolutePos(new BlockPos(4 + 5 * (index % 2), 5, 4 + 5 * (index / 2)));
            var second = first.relative(facing.getClockWise());
            index++;
            player.setYRot(facing.getOpposite().toYRot());
            test.assertTrue(placeOnGround(level, player, first, gift) && placeOnGround(level, player, second, gift),
                    "Two individual gift chests can be placed");
            var a = level.getBlockState(first);
            var b = level.getBlockState(second);
            test.assertTrue(a.getValue(ChestBlock.FACING) == facing && b.getValue(ChestBlock.FACING) == facing
                            && a.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                            && a.getValue(ChestBlock.TYPE).getOpposite() == b.getValue(ChestBlock.TYPE),
                    "The green halves connect in orientation " + facing);
            var left = (GiftChestEntity) level.getBlockEntity(first);
            left.setItem(0, Items.APPLE.getDefaultInstance());
            var inventory = ChestBlock.getContainer(gift, a, level, first, false);
            test.assertTrue(inventory != null && inventory.getContainerSize() == 54
                            && inventory.countItem(Items.APPLE) == 1, "A green pair shares the native inventory");
            level.destroyBlock(second, false);
            test.assertTrue(level.getBlockState(first).getValue(ChestBlock.TYPE) == ChestType.SINGLE
                    && left.getItem(0).is(Items.APPLE), "Splitting preserves contents of the remaining half");
        }

        var at = test.absolutePos(new BlockPos(4, 9, 4));
        player.setYRot(Direction.SOUTH.toYRot());
        test.assertTrue(placeOnGround(level, player, at, gift), "The single gift chest places");
        level.setBlockAndUpdate(at.east().below(), Blocks.STONE.defaultBlockState());
        test.assertTrue(place(level, player, Blocks.CHEST, at.east().below(), Direction.UP)
                && level.getBlockState(at).getValue(ChestBlock.TYPE) == ChestType.SINGLE
                && level.getBlockState(at.east()).getValue(ChestBlock.TYPE) == ChestType.SINGLE,
                "Gift chests and vanilla chests stay independent");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void retiredBlocksAndItemsLoadThroughTheirAliases(GameTestHelper test) {
        var level = test.getLevel();
        var blockLookup = level.holderLookup(Registries.BLOCK);
        var gift = RestorationContent.RED_GIFT.get();
        var savedGreen = new CompoundTag();
        savedGreen.putString("Name", "relict:green_christmas_chest");
        var properties = new CompoundTag();
        properties.putString("facing", "east");
        properties.putString("type", "left");
        savedGreen.put("Properties", properties);
        var converted = NbtUtils.readBlockState(blockLookup, savedGreen);
        test.assertTrue(converted.is(gift) && converted.getValue(ChestBlock.TYPE) == ChestType.LEFT
                && converted.getValue(ChestBlock.FACING) == Direction.EAST, "A saved green half keeps its facing and chest type");
        var at = test.absolutePos(new BlockPos(4, 5, 4));
        var stored = new GiftChestEntity(at, converted);
        stored.setItem(3, new ItemStack(Items.APPLE, 9));
        var restored = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(
                at, converted, stored.saveWithFullMetadata(level.registryAccess()), level.registryAccess());
        test.assertTrue(restored instanceof GiftChestEntity chest && chest.getItem(3).is(Items.APPLE)
                && chest.getItem(3).getCount() == 9, "The translated gift block accepts its existing saved inventory");

        var savedDirt = new CompoundTag();
        savedDirt.putString("Name", "relict:grassless_dirt");
        test.assertTrue(NbtUtils.readBlockState(blockLookup, savedDirt).is(ModBlocks.DIRT.get()), "An old dirt block loads as Relict dirt");
        for (var oldName : List.of("green_christmas_chest", "grassless_dirt")) {
            var stack = new CompoundTag();
            stack.putString("id", "relict:" + oldName);
            stack.putInt("count", 2);
            var result = ItemStack.parse(level.registryAccess(), stack).orElse(ItemStack.EMPTY);
            var expected = oldName.equals("grassless_dirt") ? ModBlocks.DIRT.get().asItem() : gift.asItem();
            test.assertTrue(result.is(expected) && result.getCount() == 2, "A saved " + oldName + " item stack is retained");
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void grassSlabStacksAndDropsBothHalves(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(new BlockPos(4, 5, 4));
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var slab = ModBlocks.GRASS_SLAB.get();
        test.assertTrue(placeOnGround(level, player, at, slab) && level.getBlockState(at).getValue(SlabBlock.TYPE) == SlabType.BOTTOM,
                "Grass slabs place as bottom slabs");
        test.assertTrue(place(level, player, slab, at, Direction.UP), "A second slab can merge");
        var state = level.getBlockState(at);
        var drops = Block.getDrops(state, level, at, null);
        test.assertTrue(state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE && drops.size() == 1
                && drops.getFirst().is(slab.asItem()) && drops.getFirst().getCount() == 2, "Double grass slabs drop two");
        level.setBlockAndUpdate(at.below(), Blocks.AIR.defaultBlockState());
        test.assertTrue(place(level, player, slab, at, Direction.DOWN)
                        && level.getBlockState(at.below()).getValue(SlabBlock.TYPE) == SlabType.TOP,
                "Grass slabs also place as top slabs");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void classicPoppyFitsTheOldWorld(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(new BlockPos(4, 5, 4));
        var flower = RestorationContent.CLASSIC_POPPY.get();
        level.setBlockAndUpdate(at.below(), ModBlocks.GRASS_BLOCK.get().defaultBlockState());
        test.assertTrue(flower != ModBlocks.POPPY.get() && flower.defaultBlockState().canSurvive(level, at),
                "The classic poppy is independent and grows on old grass");
        test.assertTrue(flower.defaultBlockState().is(BlockTags.SMALL_FLOWERS)
                && flower.asItem().getDefaultInstance().is(ItemTags.SMALL_FLOWERS), "The classic poppy joins flower tags");
        var pot = ((FlowerPotBlock) Blocks.FLOWER_POT).getFullPotsView().get(id("classic_poppy"));
        test.assertTrue(pot != null && pot.get() == RestorationContent.POTTED_CLASSIC_POPPY.get(), "Vanilla pots accept it");
        var registry = level.registryAccess();
        var features = registry.registryOrThrow(Registries.PLACED_FEATURE);
        var oldPlains = registry.registryOrThrow(Registries.BIOME).get(id("old_plains")).getGenerationSettings();
        test.assertTrue(oldPlains.hasFeature(features.get(id("patch_classic_poppy")))
                && oldPlains.hasFeature(features.get(id("patch_poppy"))), "Both flowers generate in the Old World");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void historicalRecipesAndCreativeEntriesLoad(GameTestHelper test) {
        var level = test.getLevel();
        for (String recipe : List.of("red_christmas_chest", "grass_slab", "wax_block",
                "crystallized_honey", "red_dye_from_classic_poppy")) {
            test.assertTrue(level.getRecipeManager().byKey(id(recipe)).isPresent(), recipe + " loads");
        }
        var food = RestorationContent.CRYSTALLIZED_HONEY.get().getDefaultInstance().get(DataComponents.FOOD);
        test.assertTrue(food != null && food.nutrition() == 4 && Math.abs(food.saturation() - 4.8F) < .001F,
                "Crystallized honey is edible with the intended nutrition and saturation");
        CreativeModeTabs.tryRebuildTabContents(FeatureFlags.DEFAULT_FLAGS, true, level.registryAccess());
        var items = ModCreativeTabs.MAIN.get().getDisplayItems();
        for (String name : List.of("red_christmas_chest", "classic_poppy",
                "grass_slab", "wax_block", "crystallized_honey")) {
            test.assertTrue(items.stream().anyMatch(stack -> stack.is(BuiltInRegistries.ITEM.get(id(name)))), name + " is in creative");
        }
        test.assertTrue(items.stream().noneMatch(stack -> stack.is(AprilContent.TROPHY_ITEM.get())),
                "The main tab no longer displays trophies");
        var trophyItems = ModCreativeTabs.TROPHIES.get().getDisplayItems();
        test.assertTrue(trophyItems.size() == MobTrophy.subjects().size() && !trophyItems.isEmpty()
                && trophyItems.stream().allMatch(stack -> stack.is(AprilContent.TROPHY_ITEM.get())),
                "The dedicated trophy tab contains all trophy subjects");
        PotatoUseGameTest.relatedCreativeItemsStayTogether(test);
    }

    @GameTest(template = "survival_update")
    public static void betaFeathersOnlyComeFromTheOldZombie(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var zombie = ModEntities.OLD_ZOMBIE.get().create(level);
        var modern = EntityType.ZOMBIE.create(level);
        var registry = level.getServer().reloadableRegistries();
        var oldTable = registry.getLootTable(zombie.getLootTable());
        var modernTable = registry.getLootTable(modern.getLootTable());
        var context = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, zombie)
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player))
                .withParameter(LootContextParams.ORIGIN, zombie.position())
                .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .create(LootContextParamSets.ENTITY);
        var feathers = new HashSet<Integer>();
        var flesh = new HashSet<Integer>();
        var rottenFlesh = BuiltInRegistries.ITEM.get(id("classic_rotten_flesh"));
        boolean rare = false;
        for (int seed = 1; seed <= 512; seed++) {
            var drops = oldTable.getRandomItems(context, seed);
            feathers.add(drops.stream().filter(stack -> stack.is(Items.FEATHER)).mapToInt(ItemStack::getCount).sum());
            flesh.add(drops.stream().filter(stack -> stack.is(rottenFlesh)).mapToInt(ItemStack::getCount).sum());
            rare |= drops.stream().anyMatch(stack -> !stack.is(Items.FEATHER) && !stack.is(rottenFlesh));
            test.assertTrue(modernTable.getRandomItems(context, seed).stream().noneMatch(stack -> stack.is(Items.FEATHER)),
                    "Modern zombies keep their original loot");
        }
        test.assertTrue(feathers.equals(Set.of(0, 1, 2)) && flesh.equals(Set.of(0, 1, 2)) && rare,
                "The old zombie drops zero to two feathers and retains rotten flesh and rare loot");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void classicIceMeltsOnlyInBrightBlockLight(GameTestHelper test) {
        var level = test.getLevel();
        var lit = test.absolutePos(new BlockPos(3, 5, 3));
        var dark = test.absolutePos(new BlockPos(11, 5, 11));
        var ice = BetaContent.ICE.get().defaultBlockState();
        level.setBlockAndUpdate(lit, ice);
        level.setBlockAndUpdate(dark, ice);
        level.setBlockAndUpdate(lit.east(), Blocks.GLOWSTONE.defaultBlockState());
        test.assertTrue(ice.isRandomlyTicking(), "Classic ice receives random ticks");
        test.succeedWhen(() -> {
            test.assertTrue(level.getBrightness(LightLayer.BLOCK, lit) >= 12, "The light engine has propagated the glowstone light");
            test.assertTrue(level.getBrightness(LightLayer.BLOCK, dark) < 11, "The second block is outside the glowstone light");
            if (level.getBlockState(lit).is(ice.getBlock())) ice.randomTick(level, lit, level.random);
            ice.randomTick(level, dark, level.random);
            test.assertTrue(level.getBlockState(lit).is(Blocks.WATER) && level.getBlockState(dark).is(ice.getBlock()),
                    "Classic ice melts into water in strong block light and stays frozen in low block light");
        });
    }

    @GameTest(template = "survival_update")
    public static void retiredRedstoneBugTrophiesKeepAnEmptyBase(GameTestHelper test) {
        var bug = id("redstone_bug");
        var egg = id("redstone_bug_spawn_egg");
        test.assertTrue(BuiltInRegistries.ENTITY_TYPE.getOptional(bug).isEmpty() && BuiltInRegistries.ITEM.getOptional(egg).isEmpty()
                && !MobTrophy.subjects().contains(bug), "The bug, spawn egg and trophy subject are removed");
        var saved = new MobTrophy.Data(bug, MobTrophy.Grade.GOLD, true);
        var stack = MobTrophy.stack(saved);
        test.assertTrue(MobTrophy.displayData(stack) == null && !stack.hasFoil(), "Old trophy items display as empty bases");
        var state = AprilContent.TROPHY.get().defaultBlockState();
        var trophy = new MobTrophyBlockEntity(test.absolutePos(BlockPos.ZERO), state);
        var tag = new CompoundTag();
        tag.put("Trophy", MobTrophy.Data.CODEC.encodeStart(NbtOps.INSTANCE, saved).getOrThrow());
        trophy.loadWithComponents(tag, test.getLevel().registryAccess());
        test.assertTrue(trophy.data() == null, "Old placed trophy data loads without the retired creature");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void wandsAndLashingPotatoUseTheNewDurability(GameTestHelper test) {
        test.assertTrue(CraftmineGear.FIRE_WAND.get().getDefaultInstance().getMaxDamage() == 96
                && CraftmineGear.WIND_WAND.get().getDefaultInstance().getMaxDamage() == 128
                && CraftmineGear.DISPLACEMENT_WAND.get().getDefaultInstance().getMaxDamage() == 64
                && PotatoAdventure.LASHING_POTATO.get().getDefaultInstance().getMaxDamage() == 320,
                "All four tools have their new maximum durability");
        test.assertTrue(!PotatoAdventure.STAFF.get().getDefaultInstance().isDamageableItem(),
                "The potato staff keeps its existing recharge behavior");
        test.succeed();
    }

    private static boolean placeOnGround(ServerLevel level, Player player, BlockPos at, Block block) {
        level.setBlockAndUpdate(at.below(), Blocks.STONE.defaultBlockState());
        return place(level, player, block, at.below(), Direction.UP);
    }

    private static boolean place(ServerLevel level, Player player, Block block, BlockPos clicked, Direction face) {
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(block));
        var hit = new BlockHitResult(Vec3.atCenterOf(clicked).relative(face, .5), face, clicked, false);
        return ((BlockItem) block.asItem()).place(new BlockPlaceContext(new UseOnContext(level, player,
                InteractionHand.MAIN_HAND, player.getMainHandItem(), hit))).consumesAction();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("relict", path);
    }
}
