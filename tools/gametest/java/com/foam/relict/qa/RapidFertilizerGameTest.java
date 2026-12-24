package com.foam.relict.qa;

import com.foam.relict.potato.PotatoArchivePlants;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.PotatoIslandBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_rapid_fertilizer_test")
@PrefixGameTestTemplate(false)
public final class RapidFertilizerGameTest {
    @GameTest(template = "survival_update", timeoutTicks = 100)
    public static void supportedCropsMatureOnce(GameTestHelper test) {
        var level = test.getLevel();
        List<CropBlock> crops = List.of((CropBlock) Blocks.WHEAT, (CropBlock) Blocks.CARROTS,
                (CropBlock) Blocks.POTATOES, ModBlocks.WHEAT.get(), ModBlocks.CARROTS.get(), ModBlocks.POTATOES.get());
        for (int i = 0; i < crops.size(); i++) {
            var pos = test.absolutePos(new BlockPos(2 + i % 3, 5, 2 + i / 3));
            var soil = i == 5 ? PotatoIslandBlocks.FARMLAND.get().defaultBlockState()
                    : i >= 3 ? ModBlocks.FARMLAND.get().defaultBlockState() : Blocks.FARMLAND.defaultBlockState();
            level.setBlockAndUpdate(pos.below(), soil.setValue(FarmBlock.MOISTURE, 7));
            level.setBlockAndUpdate(pos.above(), Blocks.LIGHT.defaultBlockState());
        }
        test.runAfterDelay(12, () -> {
            var player = test.makeMockServerPlayerInLevel();
            player.setGameMode(GameType.SURVIVAL);
            try {
                for (int i = 0; i < crops.size(); i++) {
                    var pos = test.absolutePos(new BlockPos(2 + i % 3, 5, 2 + i / 3));
                    var crop = crops.get(i);
                    level.setBlockAndUpdate(pos, crop.getStateForAge(1));
                    var stack = new ItemStack(ModItems.RAPID_FERTILIZER.get(), 2);
                    player.setItemInHand(InteractionHand.MAIN_HAND, stack);
                    var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
                    var context = new UseOnContext(player, InteractionHand.MAIN_HAND, hit);
                    test.assertTrue(stack.useOn(context).consumesAction(), "Fertilizer succeeds on " + crop);
                    test.assertTrue(level.getBlockState(pos).equals(crop.getStateForAge(crop.getMaxAge()))
                            && stack.getCount() == 1, "Native mature state and exactly one use for " + crop);
                    test.assertTrue(!stack.useOn(context).consumesAction() && stack.getCount() == 1,
                            "Repeating on mature " + crop + " must not consume");
                }
                player.setGameMode(GameType.CREATIVE);
                var pos = test.absolutePos(new BlockPos(2, 5, 2));
                level.setBlockAndUpdate(pos, crops.getFirst().getStateForAge(0));
                var free = new ItemStack(ModItems.RAPID_FERTILIZER.get());
                player.setItemInHand(InteractionHand.MAIN_HAND, free);
                var creativeUse = new UseOnContext(player, InteractionHand.MAIN_HAND,
                        new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
                test.assertTrue(free.useOn(creativeUse).consumesAction() && free.getCount() == 1
                        && crops.getFirst().isMaxAge(level.getBlockState(pos)), "Creative use matures without spending");
            } finally {
                player.server.getPlayerList().remove(player);
            }
            test.succeed();
        });
    }

    @GameTest(template = "survival_update")
    public static void skipsSpecialPlantsAndHasAcquisition(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var pos = test.absolutePos(new BlockPos(2, 4, 2));
        var stack = new ItemStack(ModItems.RAPID_FERTILIZER.get(), 4);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var context = new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        try {
            for (var block : List.of(Blocks.STONE, Blocks.BEETROOTS, Blocks.MELON_STEM, Blocks.OAK_SAPLING,
                    PotatoIslandBlocks.SPROUTS.get(), PotatoArchivePlants.BUD.get(), PotatoArchivePlants.PEDICULE.get())) {
                // Keep this artificial fixture in place until the actual item interaction runs.
                level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                var before = level.getBlockState(pos);
                test.assertTrue(before.is(block) && !stack.useOn(context).consumesAction()
                        && stack.getCount() == 4 && before.equals(level.getBlockState(pos)), "Does not modify " + block);
            }
            level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
            var misplaced = ((CropBlock) Blocks.WHEAT).getStateForAge(1);
            level.setBlock(pos, misplaced, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            test.assertTrue(!stack.useOn(context).consumesAction() && stack.getCount() == 4
                    && level.getBlockState(pos).equals(misplaced), "Supported crop on invalid soil cannot be forced to mature");
            var recipe = (CraftingRecipe) level.getRecipeManager().byKey(ResourceLocation.parse("relict:rapid_fertilizer"))
                    .orElseThrow().value();
            var input = CraftingInput.of(3, 1, List.of(new ItemStack(Items.BONE_MEAL),
                    new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.BONE_MEAL)));
            var result = recipe.assemble(input, level.registryAccess());
            test.assertTrue(recipe.matches(input, level) && result.is(ModItems.RAPID_FERTILIZER.get())
                    && result.getCount() == 2, "Survival recipe crafts two fertilizers");
            var tab = ModCreativeTabs.MAIN.get();
            tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(), false, level.registryAccess()));
            test.assertTrue(tab.getDisplayItems().stream().anyMatch(item -> item.is(ModItems.RAPID_FERTILIZER.get())),
                    "Relict creative tab contains the fertilizer");
        } finally {
            player.server.getPlayerList().remove(player);
        }
        test.succeed();
    }
}
