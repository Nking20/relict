package com.foam.relict.qa;

import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.registry.ModItems;
import java.util.List;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_classic_achievements_test")
@PrefixGameTestTemplate(false)
public final class ClassicAchievementsGameTest {
    private static final String DIRECTORY = "classic_achievements/";

    @GameTest(template = "survival_update")
    public static void removedAchievementsLoadAndUseCraftedRecipes(GameTestHelper test) {
        var server = test.getLevel().getServer();
        var entries = server.getAdvancements().getAllAdvancements().stream()
                .filter(entry -> entry.id().getNamespace().equals("relict") && entry.id().getPath().startsWith(DIRECTORY))
                .toList();
        test.assertTrue(entries.size() == 13 && entries.stream().allMatch(entry ->
                        entry.value().parent().isPresent() && entry.value().display().isPresent()
                                && !entry.value().criteria().isEmpty()),
                "All thirteen visible classic achievements have parents");
        var oldWorldRoot = ResourceLocation.parse("relict:old_world/root");
        var gettingWood = server.getAdvancements().get(ResourceLocation.parse("relict:classic_achievements/getting_wood"));
        test.assertTrue(gettingWood != null && gettingWood.value().parent().filter(oldWorldRoot::equals).isPresent(),
                "Getting Wood is a branch of the Old World page");
        for (var entry : entries) {
            for (var criterion : entry.value().criteria().values()) {
                if (criterion.triggerInstance() instanceof net.minecraft.advancements.critereon.RecipeCraftedTrigger.TriggerInstance recipe) {
                    test.assertTrue(server.getRecipeManager().byKey(recipe.recipeId()).isPresent(),
                            entry.id() + " references the live recipe " + recipe.recipeId());
                }
            }
        }

        var player = test.makeMockServerPlayerInLevel();
        try {
            var log = new ItemStack(ModBlocks.OAK_LOG.get());
            player.getInventory().add(log.copy());
            CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), log);
            test.assertTrue(done(player, "getting_wood"), "Relict logs satisfy Getting Wood");
            var photo = new ItemStack(ModItems.OLD_PHOTOGRAPH.get());
            player.getInventory().add(photo.copy());
            CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), photo);
            test.assertTrue(player.getAdvancements().getOrStartProgress(server.getAdvancements().get(oldWorldRoot)).isDone(),
                    "The Old World page still unlocks by obtaining a photo");

            var bread = new ItemStack(ModItems.BREAD.get());
            player.getInventory().add(bread.copy());
            CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), bread);
            test.assertTrue(!done(player, "bake_bread"), "Obtaining existing bread does not count as crafting it");
            craft(player, "minecraft:crafting_table");
            craft(player, "minecraft:wooden_pickaxe");
            craft(player, "relict:wooden_hoe");
            craft(player, "relict:bread");
            craft(player, "minecraft:cake");
            craft(player, "minecraft:cooked_cod");
            for (String name : List.of("benchmarking", "time_to_mine", "time_to_farm", "bake_bread", "the_lie", "delicious_fish")) {
                test.assertTrue(done(player, name), name + " responds to its vanilla or Relict recipe");
            }
        } finally {
            server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void overkillAndOverpoweredHaveRealThresholds(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        try {
            var target = EntityType.ZOMBIE.create(level);
            var arrow = EntityType.ARROW.create(level);
            var melee = level.damageSources().playerAttack(player);
            CriteriaTriggers.PLAYER_HURT_ENTITY.trigger(player, target, melee, 17, 17, false);
            CriteriaTriggers.PLAYER_HURT_ENTITY.trigger(player, target, level.damageSources().arrow(arrow, player), 20, 20, false);
            test.assertTrue(!done(player, "overkill"), "Sub-threshold and projectile hits do not award Overkill");
            CriteriaTriggers.PLAYER_HURT_ENTITY.trigger(player, target, melee, 18, 18, false);
            test.assertTrue(done(player, "overkill"), "One melee hit with nine hearts of damage awards Overkill");

            CriteriaTriggers.CONSUME_ITEM.trigger(player, new ItemStack(Items.GOLDEN_APPLE));
            test.assertTrue(!done(player, "overpowered"), "An ordinary golden apple does not award Overpowered");
            craft(player, "relict:enchanted_golden_apple");
            test.assertTrue(done(player, "overpowered"), "Crafting Relict's enchanted apple awards Overpowered");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void loveArrowsAcceptRelictFlowers(GameTestHelper test) {
        var level = test.getLevel();
        var recipe = (ShapelessRecipe) level.getRecipeManager()
                .byKey(ResourceLocation.parse("relict:love_arrow")).orElseThrow().value();
        for (String id : List.of("minecraft:poppy", "relict:dandelion", "relict:poppy", "relict:classic_poppy",
                "relict:cyan_rose", "relict:buttercup", "relict:paeonia")) {
            var flower = BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)).getDefaultInstance();
            var input = arrowInput(flower);
            test.assertTrue(recipe.matches(input, level), id + " can be used in the Love Arrow recipe");
            test.assertTrue(recipe.assemble(input, level.registryAccess()).getCount() == 4,
                    "Each set of ingredients still makes four Love Arrows");
        }
        test.assertTrue(!recipe.matches(arrowInput(ModBlocks.OAK_SAPLING.get().asItem().getDefaultInstance()), level),
                "A sapling cannot replace the flower");
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 220)
    public static void rascalRewardsOnlyTheThirdFind(GameTestHelper test) {
        var level = test.getLevel();
        var rascal = ModEntities.MINE_SPRITE.get().create(level);
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var origin = test.absolutePos(new BlockPos(3, 2, 3));
        rascal.moveTo(origin.getX(), origin.getY(), origin.getZ());
        player.moveTo(origin.getX() + 1, origin.getY(), origin.getZ());
        var data = player.getPersistentData();

        rascal.interact(player, InteractionHand.MAIN_HAND);
        test.assertTrue(data.getInt("relictMineSpriteFinds") == 1 && player.getInventory().isEmpty(),
                "The first find records progress without rewarding an item");
        test.runAfterDelay(40, () -> {
            rascal.interact(player, InteractionHand.MAIN_HAND);
            test.assertTrue(data.getInt("relictMineSpriteFinds") == 1 && player.getInventory().isEmpty(),
                    "Repeated clicks within the find delay do not advance progress");
        });
        test.runAfterDelay(81, () -> {
            rascal.interact(player, InteractionHand.MAIN_HAND);
            test.assertTrue(data.getInt("relictMineSpriteFinds") == 2 && player.getInventory().isEmpty(),
                    "The second find records progress without rewarding an item");
        });
        test.runAfterDelay(162, () -> {
            rascal.interact(player, InteractionHand.MAIN_HAND);
            int torches = player.getInventory().countItem(Items.TORCH);
            test.assertTrue(torches >= 8 && torches <= 12, "The third find pays the guaranteed torch reward");
            test.assertTrue(!data.contains("relictMineSpriteFinds")
                            && data.getLong("relictMineSpriteCooldown") > level.getGameTime(),
                    "The third find clears progress and starts the reward cooldown");
            test.succeed();
        });
    }

    private static CraftingInput arrowInput(ItemStack flower) {
        return CraftingInput.of(3, 2, List.of(new ItemStack(Items.ARROW), new ItemStack(Items.ARROW),
                new ItemStack(Items.ARROW), new ItemStack(Items.ARROW), flower, ItemStack.EMPTY));
    }

    private static void craft(ServerPlayer player, String recipe) {
        var recipes = player.serverLevel().getRecipeManager();
        player.triggerRecipeCrafted(recipes.byKey(ResourceLocation.parse(recipe)).orElseThrow(), List.of());
    }

    private static boolean done(ServerPlayer player, String advancement) {
        var id = ResourceLocation.fromNamespaceAndPath("relict", DIRECTORY + advancement);
        var holder = player.serverLevel().getServer().getAdvancements().get(id);
        return player.getAdvancements().getOrStartProgress(holder).isDone();
    }
}
