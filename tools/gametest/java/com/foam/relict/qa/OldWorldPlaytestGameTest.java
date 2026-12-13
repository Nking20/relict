package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.historical.ClassicSpider;
import com.foam.relict.world.OldWorldSpawnCaps;
import net.minecraft.world.entity.MobCategory;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.registry.ModItems;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.NetherReactorBlock;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.world.PotatoRegion;
import com.foam.relict.restoration.BetaContent;
import com.foam.relict.restoration.RestorationContent;
import com.foam.relict.world.OldWorldKeys;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_playtest_fixes")
@PrefixGameTestTemplate(false)
public final class OldWorldPlaytestGameTest {
    @GameTest(template = "survival_update")
    public static void trophiesUpgradeInPairs(GameTestHelper test) {
        var level = test.getLevel();
        var grades = MobTrophy.Grade.values();
        var recipe = level.getRecipeManager().byKey(AprilContent.id("trophy_upgrade")).orElseThrow();
        var player = test.makeMockServerPlayerInLevel();
        try {
            var subject = AprilContent.id("old_chicken");
            var trophies = new ArrayList<ItemStack>();
            for (boolean shiny : List.of(false, true)) {
                for (int i = 0; i < grades.length; i++) {
                    var a = MobTrophy.stack(new MobTrophy.Data(subject, grades[i], shiny));
                    trophies.add(a);
                    for (int width : List.of(2, 3)) {
                        var grid = new ArrayList<>(Collections.nCopies(width * width, ItemStack.EMPTY));
                        grid.set(width - 1, a);
                        grid.set(width * (width - 1), a.copy());
                        var input = CraftingInput.of(width, width, grid);
                        var match = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
                        if (i == grades.length - 1) {
                            test.assertTrue(match.isEmpty(), "Max grade cannot upgrade");
                            continue;
                        }
                        var output = match.orElseThrow().value().assemble(input, level.registryAccess());
                        test.assertTrue(match.get().id().equals(recipe.id()) && output.getCount() == 1
                                && new MobTrophy.Data(subject, grades[i + 1], shiny).equals(MobTrophy.displayData(output)),
                                "A matching pair advances exactly one grade");
                        player.triggerRecipeCrafted(match.get(), grid);
                        var diamond = level.getServer().getAdvancements().get(AprilContent.id("old_world/diamond_trophy"));
                        test.assertTrue(player.getAdvancements().getOrStartProgress(diamond).isDone() == (shiny || i >= 2),
                                "The first craft of a diamond trophy awards the advancement");
                    }
                }
            }
            for (var other : List.of(trophies.get(1), trophies.get(5), AprilContent.TROPHY_ITEM.get().getDefaultInstance(),
                    MobTrophy.stack(new MobTrophy.Data(AprilContent.id("old_cow"), grades[0], false)), Items.DIRT.getDefaultInstance())) {
                var grid = CraftingInput.of(2, 1, List.of(trophies.getFirst(), other));
                test.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, level).isEmpty(),
                        "Mismatched trophies and empty bases do not combine");
            }
            var first = level.getServer().getAdvancements().get(AprilContent.id("old_world/first_trophy"));
            var foil = level.getServer().getAdvancements().get(AprilContent.id("old_world/shiny_trophy"));
            for (int i : List.of(0, 5)) {
                var item = trophies.get(i);
                player.getInventory().setItem(0, item);
                net.minecraft.advancements.CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), item);
                test.assertTrue(player.getAdvancements().getOrStartProgress(first).isDone()
                        && player.getAdvancements().getOrStartProgress(foil).isDone() == (i == 5), "Shiny is independent");
            }
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void everyTrophyPlaysOneSound(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(2, 3, 2));
        var sounds = new ArrayList<net.minecraft.sounds.SoundEvent>();
        java.util.function.Consumer<net.neoforged.neoforge.event.PlayLevelSoundEvent> listener = event -> {
            if (event.getSound() != null) sounds.add(event.getSound().value());
        };
        var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        bus.addListener(listener);
        try {
            var subjects = MobTrophy.subjects();
            test.assertTrue(subjects.size() >= 29, "Trophy subjects are loaded");
            for (var subject : subjects) {
                level.setBlockAndUpdate(pos, AprilContent.TROPHY.get().defaultBlockState());
                var trophy = (com.foam.relict.april.MobTrophyBlockEntity) level.getBlockEntity(pos);
                trophy.applyComponentsFromItemStack(MobTrophy.stack(new MobTrophy.Data(subject, MobTrophy.Grade.GRASS, false)));
                sounds.clear();
                trophy.playSound();
                trophy.playSound();
                test.assertTrue(sounds.size() == 1, subject + " plays a sound and respects its cooldown");
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        } finally {
            bus.unregister(listener);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void spiderLightAndRetaliation(GameTestHelper test) {
        var level = test.getLevel();
        long saved = level.getDayTime();
        var at = test.absolutePos(new BlockPos(4, 45, 4));
        // GameTest's built-in server player hardcodes isCreative() to true.
        var cookie = net.minecraft.server.network.CommonListenerCookie.createInitial(
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "spider-qa"), false);
        var player = new net.minecraft.server.level.ServerPlayer(level.getServer(), level,
                cookie.gameProfile(), cookie.clientInformation());
        var connection = new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND);
        new io.netty.channel.embedded.EmbeddedChannel(connection);
        level.getServer().getPlayerList().placeNewPlayer(connection, player, cookie);
        var spider = HistoricalContent.CLASSIC_SPIDER.get().create(level);
        try {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.moveTo(at.east(4), 0, 0);
            spider.moveTo(at, 0, 0);
            var brain = new ClassicSpider.BasicBrain(spider);
            brain.start();
            level.setDayTime(6000);
            level.updateSkyBrightness();
            test.assertTrue(spider.getLightLevelDependentMagicValue() >= .5F, "Bright fixture");
            for (int i = 0; i < 40; i++) brain.tick();
            test.assertTrue(spider.getTarget() == null, "Spider ignores the player in daylight");
            level.setDayTime(18000);
            level.updateSkyBrightness();
            test.assertTrue(spider.getLightLevelDependentMagicValue() < .5F, "Dark fixture");
            for (int i = 0; i < 10; i++) brain.tick();
            test.assertTrue(spider.getTarget() == player, "Spider hunts in darkness");
            level.setDayTime(6000);
            level.updateSkyBrightness();
            spider.getRandom().setSeed(42);
            for (int i = 0; i < 1000; i++) brain.tick();
            test.assertTrue(spider.getTarget() == null, "Spider can disengage in sunlight");
            spider.tickCount = 50;
            spider.hurt(level.damageSources().playerAttack(player), 1);
            spider.targetSelector.tick();
            test.assertTrue(spider.getTarget() == player, "An attacked spider retaliates even in sunlight");
        } finally {
            level.setDayTime(saved);
            level.updateSkyBrightness();
            level.getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void oldWorldWildlife(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var biomes = old.registryAccess().registryOrThrow(Registries.BIOME);
        for (String name : List.of("old_plains", "old_forest", "indev_woods", "old_mountains", "old_snowy_plains",
                "classic_jungle", "rainforest", "old_birch_forest", "leafless_birch_forest")) {
            var settings = biomes.get(AprilContent.id(name)).getMobSettings();
            test.assertTrue(settings.getCreatureProbability() >= .155F, "Increased herd attempts in " + name);
            for (var type : List.of(ModEntities.OLD_CHICKEN.get(), ModEntities.OLD_COW.get(),
                    ModEntities.OLD_PIG.get(), ModEntities.OLD_SHEEP.get())) {
                test.assertTrue(settings.getMobSpawnCost(type).energyBudget() == .75, "More room for " + type);
            }
        }
        test.assertTrue(OldWorldSpawnCaps.check(true, () -> OldWorldSpawnCaps.cap(MobCategory.CREATURE, 10) == 16
                && OldWorldSpawnCaps.cap(MobCategory.MONSTER, 70) == 84)
                && OldWorldSpawnCaps.cap(MobCategory.CREATURE, 10) == 10, "Only the Old World creature cap changes");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void oldMaterialsSupplySurvivalUtilities(GameTestHelper test) {
        for (boolean legacy : List.of(true, false)) {
            Item iron = legacy ? ModItems.IRON_INGOT.get() : Items.IRON_INGOT;
            Item block = legacy ? RestorationContent.IRON.get().asItem() : Items.IRON_BLOCK;
            Item plank = legacy ? ModItems.OAK_PLANKS.get() : Items.OAK_PLANKS;
            Item empty = Items.AIR;
            craft(test, Items.BUCKET, 1, 3, iron, empty, iron, empty, iron, empty);
            craft(test, Items.SHEARS, 1, 2, empty, iron, iron, empty);
            craft(test, Items.SHIELD, 1, 3, plank, iron, plank, plank, plank, plank, empty, plank, empty);
            craft(test, Items.ANVIL, 1, 3, block, block, block, empty, iron, empty, iron, iron, iron);
            craft(test, Items.COMPASS, 1, 3, empty, iron, empty, iron, Items.REDSTONE, iron, empty, iron, empty);
            craft(test, Items.FLINT_AND_STEEL, 1, 2, Items.FLINT, iron);
            craft(test, Items.TORCH, 4, 1, legacy ? ModItems.ANCESTRAL_COAL.get() : Items.COAL, Items.STICK);
        }
        var level = test.getLevel();
        for (boolean silk : List.of(true, false)) {
            var tool = Items.DIAMOND_SHOVEL.getDefaultInstance();
            tool.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                    .getHolderOrThrow(silk ? Enchantments.SILK_TOUCH : Enchantments.FORTUNE), silk ? 1 : 3);
            var drops = net.minecraft.world.level.block.Block.getDrops(ModBlocks.GRAVEL.get().defaultBlockState(),
                    level, test.absolutePos(BlockPos.ZERO), null, null, tool);
            test.assertTrue(drops.size() == 1 && drops.getFirst().is(silk ? ModItems.GRAVEL.get() : Items.FLINT),
                    "Old gravel honors silk touch and Fortune III");
        }
        test.succeed();
    }

    private static void craft(GameTestHelper test, Item expected, int count, int width, Item... grid) {
        var level = test.getLevel();
        var input = CraftingInput.of(width, grid.length / width,
                java.util.Arrays.stream(grid).map(Item::getDefaultInstance).toList());
        var output = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(recipe -> recipe.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        test.assertTrue(output.is(expected) && output.getCount() == count,
                java.util.Arrays.toString(grid) + " should yield " + expected + ", got " + output);
    }

    @GameTest(template = "survival_update")
    public static void staffWorksBeyondPotatoBiomes(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var old = server.getLevel(OldWorldKeys.OLD_WORLD);
        var staff = PotatoAdventure.STAFF.get();
        var player = test.makeMockServerPlayerInLevel();
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, staff.getDefaultInstance());
            test.assertTrue(!staff.use(test.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction()
                    && !player.hasEffect(MobEffects.LEVITATION), "Staff remains inactive outside Old World");
            player.teleportTo(old, 8, 200, 8, 0, 0);
            test.assertTrue(!PotatoRegion.contains(old.getBiome(player.blockPosition())), "Ordinary Old World biome");
            staff.use(old, player, InteractionHand.MAIN_HAND);
            test.assertTrue(player.getEffect(MobEffects.LEVITATION).getDuration() == 20
                            && player.getEffect(MobEffects.SLOW_FALLING).getDuration() == 160
                            && player.getCooldowns().isOnCooldown(staff)
                            && !staff.use(old, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                    "The reward works in the Old World and still has a cooldown");
        } finally {
            server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void reactorProtectsNeighborsAndStorage(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(0, 65, 0));
        var user = test.makeMockServerPlayerInLevel();
        var other = test.makeMockServerPlayerInLevel();
        long saved = level.getDayTime();
        try {
            for (var at : BlockPos.betweenClosed(pos.offset(-8,0,-8), pos.offset(8,0,8))) level.getChunkAt(at);
            for (var at : BlockPos.betweenClosed(pos.offset(-1,-1,-1), pos.offset(1,1,1))) {
                var d = at.subtract(pos);
                var block = switch (NetherReactorBlock.pattern(d.getX(),d.getY(),d.getZ())) {
                    case 1 -> ModBlocks.COBBLESTONE.get();
                    case 2 -> Blocks.GOLD_BLOCK;
                    case 3 -> HistoricalContent.REACTOR.get();
                    default -> Blocks.AIR;
                };
                level.setBlock(at, block.defaultBlockState(), 2);
            }
            user.moveTo(pos.east(2), 0, 0);
            other.moveTo(pos.east(8), 0, 0);
            var hit = new BlockHitResult(pos.getCenter(), Direction.UP, pos, false);
            Runnable activate = () -> level.getBlockState(pos).useWithoutItem(level, user, hit);
            activate.run();
            test.assertTrue(level.getBlockState(pos).getValue(NetherReactorBlock.PHASE) == 0,
                    "A player in a future wall stops activation");
            other.moveTo(pos.east(48), 0, 0);
            var chestPos = pos.above(25);
            level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
            var chest = (ChestBlockEntity)level.getBlockEntity(chestPos);
            chest.setItem(0, Items.EMERALD.getDefaultInstance());
            activate.run();
            test.assertTrue(level.getBlockState(pos).getValue(NetherReactorBlock.PHASE) == 0
                    && level.getBlockEntity(chestPos) == chest && chest.getItem(0).is(Items.EMERALD)
                    && level.getBlockState(pos.east(8)).isAir(), "Protected chest cancels the entire spire");
            level.setBlockAndUpdate(chestPos, Blocks.AIR.defaultBlockState());
            level.setDayTime(1000);
            activate.run();
            test.assertTrue(level.getBlockState(pos).getValue(NetherReactorBlock.PHASE) == 1
                    && level.getDayTime() == 1000, "A distant player can keep playing during daylight");
            var core = (NetherReactorBlock.ReactorEntity)level.getBlockEntity(pos);
            for (int i = 0; i < 20; i++) NetherReactorBlock.ReactorEntity.tick(level,pos,level.getBlockState(pos),core);
            test.assertTrue(level.getDayTime() == 1000, "No repeated time forcing");
        } finally {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.getServer().getPlayerList().remove(user);
            level.getServer().getPlayerList().remove(other);
            level.setDayTime(saved);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void oldCobblestoneCraftsAFurnace(GameTestHelper test) {
        var level = test.getLevel();
        for (Item material : List.of(ModItems.COBBLESTONE.get(), Items.COBBLESTONE)) {
            var input = ring(material, ItemStack.EMPTY);
            var result = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .orElseThrow().value().assemble(input, level.registryAccess());
            test.assertTrue(result.is(Items.FURNACE) && result.getCount() == 1, material + " makes a furnace");
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void oakLeavesDropTheirOwnApple(GameTestHelper test) {
        var level = test.getLevel();
        var hoe = Items.DIAMOND_HOE.getDefaultInstance();
        hoe.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.FORTUNE), 3);
        for (var leaves : List.of(ModBlocks.OAK_LEAVES.get(), Blocks.OAK_LEAVES)) {
            var apple = leaves == ModBlocks.OAK_LEAVES.get() ? ModItems.APPLE.get() : Items.APPLE;
            var other = apple == Items.APPLE ? ModItems.APPLE.get() : Items.APPLE;
            var table = level.getServer().reloadableRegistries().getLootTable(leaves.getLootTable());
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.BLOCK_STATE, leaves.defaultBlockState())
                    .withParameter(LootContextParams.ORIGIN, test.absolutePos(new BlockPos(1, 1, 1)).getCenter())
                    .withParameter(LootContextParams.TOOL, hoe)
                    .create(LootContextParamSets.BLOCK);
            int found = 0;
            for (int seed = 1; seed <= 384; seed++) {
                for (var drop : table.getRandomItems(params, seed)) {
                    test.assertTrue(!drop.is(other), leaves + " dropped an apple from the other namespace");
                    if (drop.is(apple)) found++;
                }
            }
            test.assertTrue(found > 0, leaves + " must sometimes drop " + apple);
        }
        for (Item apple : List.of(ModItems.APPLE.get(), Items.APPLE)) {
            var golden = ring(ModItems.GOLD_INGOT.get(), apple.getDefaultInstance());
            var enchanted = ring(RestorationContent.GOLD.get().asItem(), apple.getDefaultInstance());
            test.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, golden, level)
                            .orElseThrow().value().assemble(golden, level.registryAccess()).is(ModItems.GOLDEN_APPLE.get()),
                    apple + " works in the old golden apple recipe");
            test.assertTrue(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, enchanted, level)
                            .orElseThrow().value().assemble(enchanted, level.registryAccess()).is(ModItems.ENCHANTED_GOLDEN_APPLE.get()),
                    apple + " works in the old enchanted golden apple recipe");
        }
        test.succeed();
    }

    private static CraftingInput ring(Item material, ItemStack center) {
        var stacks = new ArrayList<>(Collections.nCopies(9, material.getDefaultInstance()));
        stacks.set(4, center);
        return CraftingInput.of(3, 3, stacks);
    }

    @GameTest(template = "survival_update", timeoutTicks = 180)
    public static void sleepingInTheOldWorldAdvancesToDawn(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var old = server.getLevel(OldWorldKeys.OLD_WORLD);
        var overworld = server.overworld();
        var bed = new BlockPos(8, 198, 8);
        old.getChunkAt(bed);
        for (BlockPos pos : BlockPos.betweenClosed(bed.offset(-2, -1, -2), bed.offset(2, -1, 2))) {
            old.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
        }
        var state = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, Direction.EAST);
        old.setBlockAndUpdate(bed.west(), state.setValue(BedBlock.PART, BedPart.FOOT));
        old.setBlockAndUpdate(bed, state.setValue(BedBlock.PART, BedPart.HEAD));
        var player = test.makeMockServerPlayerInLevel();
        var daylight = overworld.getGameRules().getRule(GameRules.RULE_DAYLIGHT);
        boolean originalRule = daylight.get();
        long savedTime = overworld.getDayTime();
        Runnable restore = () -> {
            server.getPlayerList().remove(player);
            daylight.set(originalRule, server);
            overworld.setDayTime(savedTime);
        };
        try {
            daylight.set(true, server);
            overworld.setDayTime(14000);
            old.updateSkyBrightness();
            player.teleportTo(old, bed.getX() + .5, bed.getY(), bed.getZ() + 1.5, 0, 0);
            test.assertTrue(player.startSleepInBed(bed).right().isPresent() && player.isSleeping(),
                    "The player can enter a real bed at night in the Old World");
            // The embedded GameTest player has no connection in the server's network tick list.
            for (int tick = 0; tick < 100 && !player.isSleepingLongEnough(); tick++) {
                player.doTick();
            }
            test.assertTrue(player.isSleepingLongEnough(), "The player meets the vanilla deep-sleep requirement");
        } catch (RuntimeException failure) {
            restore.run();
            throw failure;
        }
        test.runAfterDelay(5, () -> {
            try {
                test.assertTrue(!player.isSleeping() && old.getDayTime() >= 24000 && old.getDayTime() < 24100
                                && old.getDayTime() == overworld.getDayTime(),
                        "The player wakes at dawn (sleeping=" + player.isSleeping() + ", old daylight="
                                + old.getDayTime() + ", shared daylight=" + overworld.getDayTime() + ")");
                test.succeed();
            } finally {
                restore.run();
            }
        });
    }

    @GameTest(template = "survival_update")
    public static void oldSheepDropsRelictMuttonAndKeepsFleece(GameTestHelper test) {
        checkSheepDrops(test, ModEntities.OLD_SHEEP.get(), false, false, BetaContent.MUTTON.get());
        checkSheepDrops(test, ModEntities.OLD_SHEEP.get(), true, false, BetaContent.COOKED_MUTTON.get());
        checkSheepDrops(test, ModEntities.OLD_SHEEP.get(), false, true, BetaContent.MUTTON.get());
        checkSheepDrops(test, EntityType.SHEEP, false, false, Items.MUTTON);
        test.succeed();
    }

    private static void checkSheepDrops(GameTestHelper test,
            EntityType<? extends net.minecraft.world.entity.animal.Sheep> type, boolean burning, boolean sheared, Item meat) {
        var level = test.getLevel();
        var pos = new BlockPos(2, 2, 2);
        var sheep = test.spawn(type, pos);
        sheep.setColor(DyeColor.BLUE);
        sheep.setSheared(sheared);
        if (burning) sheep.igniteForSeconds(5);
        sheep.hurt(level.damageSources().generic(), 100);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(test.absolutePos(pos)).inflate(2));
        int count = drops.stream().map(ItemEntity::getItem).filter(stack -> stack.is(meat)).mapToInt(ItemStack::getCount).sum();
        test.assertTrue(count >= 1 && count <= 2, "The sheep drops one or two portions of " + meat);
        test.assertTrue(drops.stream().anyMatch(drop -> drop.getItem().is(Items.BLUE_WOOL)) != sheared,
                "Only a sheep with fleece drops its colored wool");
        drops.forEach(ItemEntity::discard);
    }

    @GameTest(template = "survival_update")
    public static void stackedChestsKeepTheirInventoryAccessible(GameTestHelper test) {
        var level = test.getLevel();
        var base = test.absolutePos(new BlockPos(2, 1, 2));
        var classic = RestorationContent.CHEST.get();
        var gift = RestorationContent.RED_GIFT.get();
        var chests = List.of(classic, gift, (ChestBlock) Blocks.CHEST);
        for (ChestBlock lower : chests) {
            level.setBlockAndUpdate(base, lower.defaultBlockState());
            var stored = (ChestBlockEntity) level.getBlockEntity(base);
            stored.setItem(0, new ItemStack(Items.APPLE));
            for (ChestBlock upper : chests) {
                level.setBlockAndUpdate(base.above(), upper.defaultBlockState());
                var inventory = ChestBlock.getContainer(lower, level.getBlockState(base), level, base, false);
                test.assertTrue(inventory != null && inventory.getItem(0).is(Items.APPLE),
                        "The bottom " + lower + " still opens under " + upper);
            }
            level.setBlockAndUpdate(base.above(), Blocks.STONE.defaultBlockState());
            test.assertTrue(ChestBlock.getContainer(lower, level.getBlockState(base), level, base, false) == null,
                    "Stone still blocks the chest below");
        }
        test.succeed();
    }
}
