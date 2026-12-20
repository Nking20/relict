package com.foam.relict.qa;

import com.foam.relict.potato.PotatoArchivePlants;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.PotatoArchiveVegetation;
import com.foam.relict.world.PotatoIslandBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_potato_archive_test")
@PrefixGameTestTemplate(false)
public final class PotatoArchivePlantsGameTest {
    @GameTest(template="survival_update")
    public static void potatoPlants(GameTestHelper test){
        var level=test.getLevel();
        var leaf=test.absolutePos(new BlockPos(2,5,2));
        level.setBlockAndUpdate(leaf,PotatoIslandBlocks.LEAVES.get().defaultBlockState());
        level.setBlockAndUpdate(leaf.below(),Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(leaf.below(2),Blocks.AIR.defaultBlockState());
        test.assertTrue(PotatoArchiveVegetation.tryFruit(level,leaf),"Canopy places a real stalk and fruit");
        test.assertTrue(level.getBlockState(leaf.below()).is(PotatoArchivePlants.PEDICULE.get())
                &&level.getBlockState(leaf.below(2)).is(PotatoArchivePlants.FRUIT.get())
                &&level.getBlockState(leaf.below(2)).getLightEmission()>0,"Fruit glows under stalk");
        var soil=leaf.offset(2,-2,0);
        level.setBlockAndUpdate(soil,PotatoIslandBlocks.PEELGRASS.get().defaultBlockState());
        test.assertTrue(PotatoArchivePlants.FLOWER.get().defaultBlockState().canSurvive(level,soil.above()),"Flower supports peelgrass");
        level.setBlockAndUpdate(soil.above(),Blocks.AIR.defaultBlockState());
        test.assertTrue(PotatoArchiveVegetation.tryBud(level,soil.above(),Direction.UP),"Upward bud survives on solid peelgrass");
        test.assertTrue(level.getBlockState(soil.above()).is(PotatoArchivePlants.BUD.get()),"Bud is not replaced with its vanilla lookalike");
        test.succeed();
    }
    @GameTest(template="survival_update")
    public static void expiredMasonry(GameTestHelper test){
        var level=test.getLevel();var recipes=level.getRecipeManager();
        var base=(ShapedRecipe)recipes.byKey(id("expired_baked_potato_bricks")).orElseThrow().value();
        var baked=new ItemStack(ModItems.BAKED_POTATO.get());
        var poisonous=new ItemStack(Items.POISONOUS_POTATO);
        var input=CraftingInput.of(2,2,List.of(baked,poisonous,poisonous,baked));
        var result=base.assemble(input,level.registryAccess());
        test.assertTrue(base.matches(input,level)&&result.is(PotatoArchivePlants.BRICKS.get().asItem())&&result.getCount()==4,
                "Original alternating recipe accepts both regional and vanilla ingredients");
        for(String type:List.of("slab","stairs","wall")){
            var recipe=recipes.byKey(id("expired_baked_potato_brick_"+type+"_from_expired_baked_potato_bricks_stonecutting")).orElseThrow().value();
            test.assertTrue(recipe instanceof StonecutterRecipe,"Stonecutting "+type+" is in the live recipe manager");
        }
        test.succeed();
    }
    private static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath("relict",name);}
}
