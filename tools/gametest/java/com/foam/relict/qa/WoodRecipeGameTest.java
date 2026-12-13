package com.foam.relict.qa;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.LegacyWoodContent;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class WoodRecipeGameTest {
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath("relict",path);}
    @GameTest(templateNamespace="minecraft",template="igloo/top",timeoutTicks=40)
    public static void woodCrafting(GameTestHelper test){
        var level=test.getLevel();
        var recipes=level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        for(int mask=0;mask<64;mask++)for(int shift=0;shift<=1;shift++){
            var slots=NonNullList.withSize(9,ItemStack.EMPTY);
            for(int y=0;y<3;y++)for(int x=0;x<2;x++)
                slots.set(y*3+x+shift,new ItemStack(((mask>>(y*2+x))&1)==0?ModBlocks.OAK_PLANKS.get():LegacyWoodContent.PLANKS.get()));
            var grid=CraftingInput.of(3,3,slots);
            var matches=recipes.stream().filter(r->r.value().matches(grid,level)).toList();
            test.assertTrue(matches.size()==1,"Exactly one door recipe for each old-plank mix and grid offset: "+mask+"/"+shift);
            var result=matches.getFirst().value().assemble(grid,level.registryAccess());
            test.assertTrue(result.is(HistoricalContent.OAK_DOOR.get().asItem())&&result.getCount()==1,"Every mixture produces one historical wooden door");
        }
        for(var name:List.of("classic_oak_slab","classic_oak_fence_gate","old_oak_fence")){
            var recipe=level.getRecipeManager().byKey(id(name));
            test.assertTrue(recipe.isPresent(),"Oak derivative has a recipe: "+name);
            var item=BuiltInRegistries.ITEM.get(id(name));
            test.assertTrue(item!=Items.AIR,"Registered item: "+name);
            test.assertTrue(recipe.get().value().getResultItem(level.registryAccess()).is(item),"Correct recipe output: "+name);
        }
        var slab=LegacyWoodContent.OAK_SLAB.get();var gate=LegacyWoodContent.OAK_GATE.get();
        var at=test.absolutePos(new BlockPos(3,30,3));
        var doubleSlab=slab.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.DOUBLE);
        var drops=Block.getDrops(doubleSlab,level,at,null,null,new ItemStack(Items.IRON_AXE));
        test.assertTrue(drops.stream().filter(s->s.is(slab.asItem())).mapToInt(ItemStack::getCount).sum()==2,"Double oak slab drops two slabs");
        test.assertTrue(slab.defaultBlockState().setValue(SlabBlock.WATERLOGGED,true).getFluidState().is(net.minecraft.tags.FluidTags.WATER),"Oak slab supports waterlogging");
        test.assertTrue(slab.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE)&&gate.defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE),"Both oak derivatives are axe-mineable");
        test.assertTrue(slab.defaultBlockState().getFlammability(level,at,Direction.UP)>0&&gate.defaultBlockState().getFlammability(level,at,Direction.UP)>0,"Both oak derivatives are flammable");
        test.succeed();
    }
}
