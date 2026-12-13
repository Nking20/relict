package com.foam.relict.qa;

import com.foam.relict.registry.*;
import com.foam.relict.history.History020Mobs;
import com.foam.relict.historical.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class RecipeCompletionGameTest {
    private static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath("relict",name);}
    private static CraftingInput input(ShapedRecipe recipe){
        var grid=NonNullList.withSize(9,ItemStack.EMPTY);var ingredients=recipe.getIngredients();
        for(int y=0;y<recipe.getHeight();y++)for(int x=0;x<recipe.getWidth();x++){
            var ingredient=ingredients.get(y*recipe.getWidth()+x);if(ingredient.isEmpty())continue;
            var choices=ingredient.getItems();if(choices.length>0)grid.set(y*3+x,choices[(x+y)%choices.length].copy());
        }
        return CraftingInput.of(3,3,grid);
    }
    @GameTest(batch="completion",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void craftingConflicts(GameTestHelper test){
        var level=test.getLevel();var recipes=level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        int checked=0;
        for(var holder:recipes){
            if(!holder.id().getNamespace().equals("relict")||!(holder.value() instanceof ShapedRecipe shaped))continue;
            var grid=input(shaped);test.assertTrue(shaped.matches(grid,level),"Craftable shaped pattern "+holder.id());
            var expected=shaped.assemble(grid,level.registryAccess());
            var conflicts=recipes.stream().filter(r->r.value().matches(grid,level))
                    .filter(r->!ItemStack.matches(expected,r.value().assemble(grid,level.registryAccess()))).map(r->r.id().toString()).toList();
            test.assertTrue(conflicts.isEmpty(),"No alternate output for "+holder.id()+": "+conflicts+" grid="+grid.items()+" native="+recipes.stream().filter(r->conflicts.contains(r.id().toString())).map(r->r.value().getIngredients().stream().map(i->Arrays.toString(i.getItems())).toList()).toList());checked++;
        }
        test.assertTrue(checked>=45,"Enough existing and new patterns were checked: "+checked);
        for(var name:ModItems.BASIC_TOOLS.keySet()){
            var holder=level.getRecipeManager().byKey(id(name)).orElseThrow();var shaped=(ShapedRecipe)holder.value();
            test.assertTrue(shaped.assemble(input(shaped),level.registryAccess()).is(ModItems.BASIC_TOOLS.get(name).get()),"New basic tool has the original pattern: "+name);
        }
        var wood=ModItems.BASIC_TOOLS.get("wooden_pickaxe").get().getDefaultInstance();
        var stone=ModItems.BASIC_TOOLS.get("stone_pickaxe").get().getDefaultInstance();
        test.assertTrue(wood.isCorrectToolForDrops(ModBlocks.STONE.get().defaultBlockState())&&!wood.isCorrectToolForDrops(ModBlocks.IRON_ORE.get().defaultBlockState()),"Wood pickaxe mines stone but not iron ore");
        test.assertTrue(stone.isCorrectToolForDrops(ModBlocks.IRON_ORE.get().defaultBlockState())&&!stone.isCorrectToolForDrops(ModBlocks.DIAMOND_ORE.get().defaultBlockState()),"Stone pickaxe keeps the correct harvest tier");
        test.succeed();
    }
    @GameTest(batch="completion",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void furnaceAndRetirements(GameTestHelper test){
        var level=test.getLevel();
        for(var type:List.of(RecipeType.SMELTING,RecipeType.BLASTING,RecipeType.SMOKING)){
            for(var holder:level.getRecipeManager().getAllRecipesFor(type)){
                if(!holder.id().getNamespace().equals("relict"))continue;
                var recipe=holder.value();var choices=recipe.getIngredients().getFirst().getItems();
                test.assertTrue(choices.length>0,"Cooking ingredient exists: "+holder.id());
                var input=new SingleRecipeInput(choices[0]);var expected=recipe.assemble(input,level.registryAccess());
                var alternatives=level.getRecipeManager().getAllRecipesFor(type).stream().filter(r->r.value().matches(input,level))
                        .filter(r->!ItemStack.matches(expected,r.value().assemble(input,level.registryAccess()))).map(r->r.id().toString()).toList();
                test.assertTrue(alternatives.isEmpty(),"No competing cooking output: "+holder.id()+" "+alternatives);
            }
        }
        var furnace=level.getRecipeManager().getRecipeFor(RecipeType.SMELTING,new SingleRecipeInput(new ItemStack(ModBlocks.COBBLESTONE.get())),level).orElseThrow();
        test.assertTrue(furnace.value().getResultItem(level.registryAccess()).is(ModBlocks.STONE.get().asItem()),"Historical cobblestone smelts to historical stone");
        var pane=(ShapedRecipe)level.getRecipeManager().byKey(id("old_glass_pane")).orElseThrow().value();
        test.assertTrue(pane.assemble(input(pane),level.registryAccess()).getCount()==16,"Six glass make sixteen panes");
        for(var old:Map.of("classic_jukebox","jukebox","classic_music_disc_13","music_disc_13","classic_music_disc_cat","music_disc_cat","classic_stone_pressure_plate","stone_pressure_plate").entrySet()){
            test.assertTrue(!BuiltInRegistries.ITEM.keySet().contains(id(old.getKey()))&&BuiltInRegistries.ITEM.get(id(old.getKey()))==BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(old.getValue())),"Retired item retains only its native migration alias: "+old.getKey());
        }
        var ruby=(ShapedRecipe)level.getRecipeManager().byKey(id("ruby_block")).orElseThrow().value();
        var block=ruby.assemble(input(ruby),level.registryAccess());
        var unpack=(CraftingRecipe)level.getRecipeManager().byKey(id("ruby_from_block")).orElseThrow().value();
        var back=unpack.assemble(CraftingInput.of(1,1,List.of(block)),level.registryAccess());
        test.assertTrue(back.is(HistoricalContent.RUBY.get())&&back.getCount()==9,"Ruby block roundtrip conserves nine rubies");test.succeed();
    }
    @GameTest(batch="completion",templateNamespace="minecraft",template="igloo/top",timeoutTicks=100)
    public static void hostileAndSkins(GameTestHelper test){
        var level=test.getLevel();var at=test.absolutePos(new BlockPos(3,70,3));
        for(var p:BlockPos.betweenClosed(at.offset(-4,-1,-4),at.offset(4,-1,4)))level.setBlock(p,Blocks.STONE.defaultBlockState(),3);
        var enemy=History020Mobs.LOW_HEAD_STEVE.get().create(level);enemy.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);enemy.haunt(at);level.addFreshEntity(enemy);
        for(var slot:List.of(EquipmentSlot.HEAD,EquipmentSlot.CHEST,EquipmentSlot.LEGS,EquipmentSlot.FEET,EquipmentSlot.MAINHAND))test.assertTrue(!enemy.getItemBySlot(slot).isEmpty(),"Dark-faced Steve spawns with complete equipment");
        var cow=EntityType.COW.create(level);cow.setNoAi(true);cow.setHealth(10);cow.moveTo(at.getX()+1.7,at.getY(),at.getZ()+.5,0,0);level.addFreshEntity(cow);
        boolean steve=false,alex=false;
        for(int seed=0;seed<80;seed++){
            var human=HistoricalContent.HUMAN_NPC.get().create(level);human.settle(at,true,RandomSource.create(seed));
            steve|=human.appearance()==4;alex|=human.appearance()==5;
            var saved=human.saveWithoutId(new CompoundTag());var restored=HistoricalContent.HUMAN_NPC.get().create(level);restored.load(saved);
            test.assertTrue(restored.appearance()==human.appearance()&&restored.profile()==human.profile(),"Skin and role persist separately");
        }
        test.assertTrue(steve&&alex,"The human skin pool contains both Steve and Alex");
        test.runAfterDelay(80,()->{test.assertTrue(cow.getHealth()<10||!cow.isAlive(),"Dark-faced Steve attacks a non-player living mob");enemy.discard();cow.discard();test.succeed();});
    }
}
