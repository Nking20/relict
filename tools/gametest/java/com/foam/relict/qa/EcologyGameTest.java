package com.foam.relict.qa;

import com.foam.relict.ecology.*;
import com.foam.relict.addition.*;
import com.foam.relict.registry.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class EcologyGameTest {
    private static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath("relict",name);}
    private static CraftingInput grid(Item item,int amount,boolean dust){
        var slots=NonNullList.withSize(9,ItemStack.EMPTY);
        for(int i=0;i<amount;i++)slots.set(i,new ItemStack(item,16));
        if(dust)slots.set(8,new ItemStack(EcologyContent.DUST.get(),16));
        return CraftingInput.of(3,3,slots);
    }
    @GameTest(batch="ecology",templateNamespace="relict_survival_test",template="survival_update",timeoutTicks=80)
    public static void conversions(GameTestHelper test){
        var level=test.getLevel();
        var all=level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING);
        var conversions=all.stream().filter(r->r.id().getNamespace().equals("relict")
                &&r.id().getPath().startsWith("temporal_conversion_")).toList();
        var restorations=all.stream().filter(r->r.id().getNamespace().equals("relict")
                &&r.id().getPath().startsWith("temporal_restore_")).toList();
        test.assertTrue(conversions.size()==112 && restorations.size()==112,"All conversions load in both directions");
        var byId=new HashMap<ResourceLocation, CraftingRecipe>();
        restorations.forEach(entry -> byId.put(entry.id(), entry.value()));
        for(var entry:conversions){
            var recipe=entry.value();
            test.assertTrue(recipe instanceof ShapelessRecipe&&!recipe.isSpecial(),"JEI can read the recipe layout: "+entry.id());
            var old=recipe.getIngredients().getFirst().getItems()[0].getItem();
            var expected=recipe.getResultItem(level.registryAccess());
            var modern=expected.getItem();
            var input=grid(old,4,true);var result=recipe.assemble(input,level.registryAccess());
            test.assertTrue(recipe.matches(input,level)&&result.is(modern)&&result.getCount()==4,
                    "Four historical items return four vanilla items: "+entry.id());
            test.assertTrue(input.getItem(0).getCount()==16,"Preview does not mutate a stack");
            test.assertTrue(all.stream().filter(r->r.value().matches(input,level)).count()==1,"No conflicting conversion: "+entry.id());
            test.assertTrue(!recipe.matches(grid(old,4,false),level),"Dust is required: "+entry.id());
            var named=grid(old,4,true);
            named.getItem(0).set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("keep data"));
            test.assertTrue(!recipe.matches(named,level),"Component-bearing input excluded: "+entry.id());
            var inverseId=id(entry.id().getPath().replace("temporal_conversion_", "temporal_restore_"));
            var inverse=byId.get(inverseId);
            var modernInput=grid(modern,4,true);
            test.assertTrue(inverse instanceof ShapelessRecipe && !inverse.isSpecial() && inverse.matches(modernInput,level),
                    "JEI can read the inverse recipe: "+inverseId);
            var legacyResult=inverse.assemble(modernInput,level.registryAccess());
            test.assertTrue(legacyResult.is(old)&&legacyResult.getCount()==4,"The inverse returns four historical items: "+inverseId);
            test.assertTrue(all.stream().filter(r->r.value().matches(modernInput,level)).count()==1,
                    "No competing inverse conversion: "+inverseId);
            modernInput.getItem(0).set(DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("keep data"));
            test.assertTrue(!inverse.matches(modernInput,level)&&!inverse.matches(grid(modern,4,false),level),
                    "The inverse requires dust and preserves custom items: "+inverseId);
        }
        test.assertTrue(conversions.stream().noneMatch(r->r.value().matches(grid(ModItems.STONE.get(),3,true),level)),
                "Exactly four independent stacks are required");
        test.assertTrue(conversions.stream().noneMatch(r->r.value().matches(grid(ModItems.IRON_PICKAXE.get(),4,true),level)),
                "Tools are excluded");
        var ring=NonNullList.withSize(9,ItemStack.EMPTY);for(int i=0;i<9;i++)if(i!=4)ring.set(i,new ItemStack(ClassicJungleWood.PLANKS.get()));
        var chestGrid=CraftingInput.of(3,3,ring);
        var matches=all.stream().filter(r->r.value().matches(chestGrid,level)).toList();
        test.assertTrue(matches.size()==1&&matches.getFirst().value().assemble(chestGrid,level.registryAccess()).is(com.foam.relict.restoration.RestorationContent.CHEST.get().asItem()),"Old jungle chest ring has exactly one chest recipe, not a conversion");
        test.succeed();
    }
    @GameTest(batch="ecology",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void jungleSaplings(GameTestHelper test){
        var level=test.getLevel();var at=test.absolutePos(new BlockPos(3,30,3));
        for(var p:BlockPos.betweenClosed(at.offset(-7,-1,-7),at.offset(7,-1,7)))level.setBlock(p,ModBlocks.GRASS_BLOCK.get().defaultBlockState(),2);
        for(var p:BlockPos.betweenClosed(at.offset(-7,0,-7),at.offset(7,38,7)))level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
        for(var p:List.of(at,at.east(),at.south(),at.south().east()))level.setBlock(p,ClassicJungleWood.SAPLING.get().defaultBlockState(),2);
        ClassicJungleWood.SAPLING.get().advanceTree(level,at,level.getBlockState(at),RandomSource.create(22));
        ClassicJungleWood.SAPLING.get().advanceTree(level,at,level.getBlockState(at),RandomSource.create(22));
        for(var p:List.of(at,at.east(),at.south(),at.south().east()))test.assertTrue(level.getBlockState(p).is(ClassicJungleWood.LOG.get()),"2x2 saplings grow a four-log historical tree");
        for(var direction:Direction.Plane.HORIZONTAL){
            var log=at.above(2);var cocoa=log.relative(direction);
            var state=Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.FACING,direction.getOpposite());
            test.assertTrue(state.canSurvive(level,cocoa),"Vanilla cocoa accepts historical log: "+direction);
        }
        var leaf=at.offset(-6,10,-6);var state=ClassicJungleWood.LEAVES.get().defaultBlockState().setValue(LeavesBlock.DISTANCE,7).setValue(LeavesBlock.PERSISTENT,false);
        level.setBlock(leaf,state,2);state.randomTick(level,leaf,RandomSource.create(1));test.assertTrue(level.getBlockState(leaf).isAir(),"Unsupported natural leaf decays");
        state=state.setValue(LeavesBlock.PERSISTENT,true);level.setBlock(leaf,state,2);state.randomTick(level,leaf,RandomSource.create(1));test.assertTrue(level.getBlockState(leaf).is(ClassicJungleWood.LEAVES.get()),"Player-persistent leaves remain");
        test.succeed();
    }
    @GameTest(batch="ecology",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void moobloomFlowers(GameTestHelper test){
        var level=test.getLevel();var player=test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var cow=AdditionContent.MOOBLOOM.get().create(level);var at=test.absolutePos(new BlockPos(3,20,3));cow.moveTo(at,0,0);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.SHEARS));
        test.assertTrue(cow.mobInteract(player,InteractionHand.MAIN_HAND).consumesAction()&&!cow.hasFlowers(),"Shearing hides the flowers");
        test.assertTrue(player.getMainHandItem().getDamageValue()==1,"Shears lose exactly one durability");
        var saved=cow.saveWithoutId(new CompoundTag());var clone=AdditionContent.MOOBLOOM.get().create(level);clone.load(saved);
        test.assertTrue(!clone.hasFlowers()&&clone.saveWithoutId(new CompoundTag()).getLong("ButtercupRegrowAt")==saved.getLong("ButtercupRegrowAt"),"Sheared state and absolute timer survive loading");
        var before=level.getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(at).inflate(3)).stream().filter(e->e.getItem().is(EcologyContent.BUTTERCUP.get().asItem())).mapToInt(e->e.getItem().getCount()).sum();
        clone.mobInteract(player,InteractionHand.MAIN_HAND);
        var after=level.getEntitiesOfClass(ItemEntity.class,new net.minecraft.world.phys.AABB(at).inflate(3)).stream().filter(e->e.getItem().is(EcologyContent.BUTTERCUP.get().asItem())).mapToInt(e->e.getItem().getCount()).sum();
        test.assertTrue(before>=1&&before<=3&&after==before,"Reloading and shearing twice cannot duplicate flowers");
        saved.putLong("ButtercupRegrowAt",level.getGameTime());clone.load(saved);clone.aiStep();test.assertTrue(clone.hasFlowers(),"Flowers regrow when the saved timer expires");
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BUCKET));clone.mobInteract(player,InteractionHand.MAIN_HAND);
        test.assertTrue(player.getMainHandItem().is(Items.MILK_BUCKET),"Milk interaction is preserved");
        test.assertTrue(clone.getBreedOffspring(level,cow) instanceof Moobloom,"Moobloom offspring preserved");
        for(var p:BlockPos.betweenClosed(at.offset(-5,-1,-5),at.offset(5,-1,5)))level.setBlock(p,ModBlocks.GRASS_BLOCK.get().defaultBlockState(),2);
        boolean planted=false;for(int i=0;i<20&&!planted;i++)planted=clone.tryPlantFlower();
        test.assertTrue(planted,"Moobloom can plant on valid historical grass");
        var n=clone.saveWithoutId(new CompoundTag());test.assertTrue(n.getLong("NextFlowerPlantAt")>level.getGameTime(),"Plant cooldown is stored as a future absolute time");
        test.succeed();
    }
    @GameTest(batch="ecology",templateNamespace="minecraft",template="igloo/top",timeoutTicks=240)
    public static void beePollination(GameTestHelper test){
        var level=test.getLevel();long oldTime=level.getDayTime();boolean oldRain=level.isRaining();level.setDayTime(1000);level.setWeatherParameters(6000,0,false,false);level.setRainLevel(0);level.setThunderLevel(0);level.updateSkyBrightness();var at=test.absolutePos(new BlockPos(3,30,3));
        var cow=AdditionContent.MOOBLOOM.get().create(level);cow.moveTo(at,0,0);cow.setNoAi(true);level.addFreshEntity(cow);
        var bee=EntityType.BEE.create(level);bee.moveTo(at.getX()+.5,at.getY()+1.5,at.getZ()+.5,0,0);bee.setNoAi(true);level.addFreshEntity(bee);
        var goal=new Moobloom.BeeVisitGoal(bee);test.assertTrue(goal.canUse(),"Bee finds a flowering Moobloom");goal.start();
        for(int i=0;i<100;i++)goal.tick();test.assertTrue(bee.hasNectar(),"Completed pollination sets native nectar state");goal.stop();
        var hive=at.offset(3,1,0);level.setBlock(hive,Blocks.BEEHIVE.defaultBlockState(),3);
        var data=bee.saveWithoutId(new CompoundTag());data.put("hive_pos",NbtUtils.writeBlockPos(hive));data.putInt("CannotEnterHiveTicks",0);bee.load(data);bee.setNoAi(false);
        test.runAfterDelay(180,()->{
            var be=(net.minecraft.world.level.block.entity.BeehiveBlockEntity)level.getBlockEntity(hive);
            test.assertTrue(be!=null&&be.getOccupantCount()>0,"Nectar bee returns through the normal hive AI");
            test.assertTrue(level.getBlockState(hive).getValue(BeehiveBlock.HONEY_LEVEL)==0,"Pollination does not directly conjure honey");
            level.setDayTime(oldTime);level.setWeatherParameters(oldRain?0:6000,oldRain?6000:0,oldRain,false);
            test.succeed();
        });
    }
    @GameTest(batch="ecology",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void rascalCompatibility(GameTestHelper test)throws Exception{
        var level=test.getLevel();var saved=new CompoundTag();saved.putString("id","relict:mine_sprite");saved.putInt("MineSpriteTrust",5);saved.putLong("NextFragmentTime",4567);saved.putLong("NextTemporalDustTime",8910);
        var rascal=(com.foam.relict.entity.MineSpriteEntity)EntityType.create(saved,level).orElseThrow();var n=rascal.saveWithoutId(new CompoundTag());
        test.assertTrue(n.getInt("MineSpriteTrust")==5&&n.getLong("NextFragmentTime")==4567&&n.getLong("NextTemporalDustTime")==8910,"Rascal retains trust and independent reward timers");
        test.assertTrue(((SpawnEggItem)ModItems.MINE_SPRITE_SPAWN_EGG.get()).getType(ModItems.MINE_SPRITE_SPAWN_EGG.get().getDefaultInstance())==rascal.getType(),"Existing egg still binds original entity ID");
        var method=rascal.getClass().getDeclaredMethod("giveReward",net.minecraft.world.entity.player.Player.class);method.setAccessible(true);
        var player=test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);boolean dust=false,photo=false;
        for(int i=0;i<120&&(!dust||!photo);i++){
            var fresh=ModEntities.MINE_SPRITE.get().create(level);var trust=new CompoundTag();trust.putInt("MineSpriteTrust",5);fresh.readAdditionalSaveData(trust);player.getInventory().clearContent();method.invoke(fresh,player);
            for(int slot=0;slot<player.getInventory().getContainerSize();slot++){dust|=player.getInventory().getItem(slot).is(EcologyContent.DUST.get());photo|=player.getInventory().getItem(slot).is(ModItems.PHOTOGRAPH_FRAGMENT.get());}
        }
        test.assertTrue(dust&&photo,"Both Temporal Dust and original photograph fragment remain obtainable");test.succeed();
    }
}
