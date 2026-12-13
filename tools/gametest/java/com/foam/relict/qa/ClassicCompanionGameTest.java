package com.foam.relict.qa;

import com.foam.relict.historical.*;
import com.foam.relict.registry.*;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("relict") @PrefixGameTestTemplate(false)
public final class ClassicCompanionGameTest {
    private static ResourceLocation id(String p){return ResourceLocation.fromNamespaceAndPath("relict",p);}
    @GameTest(batch="classic_wolf",templateNamespace="minecraft",template="igloo/top",timeoutTicks=40)
    public static void wolfLifecycle(GameTestHelper t){
        var level=t.getLevel();var wolf=HistoricalContent.CLASSIC_WOLF.get().create(level);
        t.assertTrue(wolf.getType()!=EntityType.WOLF&&wolf.getMaxHealth()==8,"Separate classic wolf starts with eight health");
        var owner=t.makeMockServerPlayerInLevel();owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.BONE,64));
        for(int i=0;i<100&&!wolf.isTame();i++)wolf.mobInteract(owner,InteractionHand.MAIN_HAND);
        t.assertTrue(wolf.isTame()&&wolf.isOwnedBy(owner)&&wolf.getMaxHealth()==20&&wolf.isOrderedToSit(),"Bones tame the classic wolf and establish ownership, sitting, and twenty health");
        wolf.setHealth(6);owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(com.foam.relict.restoration.BetaContent.PORKCHOP.get(),2));
        wolf.mobInteract(owner,InteractionHand.MAIN_HAND);
        t.assertTrue(wolf.getHealth()>6&&owner.getMainHandItem().getCount()==2,"Creative food heals without consumption");
        owner.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.WOLF_ARMOR));wolf.mobInteract(owner,InteractionHand.MAIN_HAND);
        t.assertTrue(wolf.getBodyArmorItem().isEmpty(),"Modern wolf armor is not equipable");
        owner.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);wolf.mobInteract(owner,InteractionHand.MAIN_HAND);
        t.assertTrue(!wolf.isOrderedToSit(),"Owner can release the wolf to follow");
        float hp=wolf.getHealth();var clone=HistoricalContent.CLASSIC_WOLF.get().create(level);clone.load(wolf.saveWithoutId(new CompoundTag()));
        t.assertTrue(clone.getOwnerUUID().equals(owner.getUUID())&&clone.getMaxHealth()==20&&clone.getHealth()==hp,"Ownership, classic health limit, and current health survive saving");
        t.assertTrue(clone.getTexture().getPath().endsWith("classic_wolf_tame.png")&&clone.getBreedOffspring(level,wolf)==null,"Single historical coat and no modern offspring fallback");
        var old=level.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        for(String biome:java.util.List.of("old_forest","old_birch_forest")){
            var spawns=old.registryAccess().registryOrThrow(Registries.BIOME).get(id(biome)).getMobSettings().getMobs(MobCategory.CREATURE).unwrap();
            t.assertTrue(spawns.stream().anyMatch(s->s.type==HistoricalContent.CLASSIC_WOLF.get()&&s.minCount==2&&s.maxCount==4),"Forest biome modifier loads a pack of two to four wolves: "+biome);
        }
        for(String table:java.util.List.of("woodland_farm_supplies","stone_farm_supplies"))
            t.assertTrue(level.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,id("chests/"+table)))!=net.minecraft.world.level.storage.loot.LootTable.EMPTY,"Farm loot table decodes: "+table);
        t.succeed();
    }
    @GameTest(batch="human_day",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void harvestAndShelter(GameTestHelper t){
        var level=t.getLevel();var at=t.absolutePos(new BlockPos(3,170,3));long time=level.getDayTime();boolean rain=level.isRaining();
        level.setDayTime(1000);level.setWeatherParameters(6000,0,false,false);
        level.setRainLevel(0);level.setThunderLevel(0);level.updateSkyBrightness();
        for(var p:BlockPos.betweenClosed(at.offset(-3,-1,-3),at.offset(3,-1,3)))level.setBlock(p,Blocks.STONE.defaultBlockState(),3);
        for(var p:BlockPos.betweenClosed(at.offset(-3,0,-3),at.offset(3,4,3)))level.setBlock(p,Blocks.AIR.defaultBlockState(),3);
        var crop=at.east();level.setBlock(crop.below(),ModBlocks.FARMLAND.get().defaultBlockState(),3);
        level.setBlock(crop,ModBlocks.CARROTS.get().getStateForAge(7),3);
        var human=HistoricalContent.HUMAN_NPC.get().create(level);human.settle(at,true,RandomSource.create(83));human.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);
        human.setNoAi(true);human.setOnGround(true);level.addFreshEntity(human);
        var goal=new HumanDayGoal(human);boolean grief=level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(false,level.getServer());
        t.assertTrue(!goal.canUse(),"Disabled mobGriefing prevents crop modifications");
        level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(true,level.getServer());
        goal=new HumanDayGoal(human);t.assertTrue(goal.canUse(),"Daytime worker finds a mature crop near home");goal.start();goal.tick();goal.stop();
        t.assertTrue(level.getBlockState(crop).is(ModBlocks.CARROTS.get())&&level.getBlockState(crop).getValue(CropBlock.AGE)==0,"Harvest replants the original crop at age zero");
        t.assertTrue(human.backpack().countItem(ModItems.CARROT.get())>0,"Surplus produce enters the real backpack after reserving planting material");
        // A mature crop enclosed by walls must neither trap work selection nor
        // be harvested through the wall merely because it is numerically close.
        var sealed=at.west(2);
        human.backpack().clearContent();
        level.setBlock(sealed.below(),ModBlocks.FARMLAND.get().defaultBlockState(),3);
        level.setBlock(sealed,ModBlocks.CARROTS.get().getStateForAge(7),3);
        for(var direction:Direction.Plane.HORIZONTAL)for(int y=0;y<=2;y++)level.setBlock(sealed.relative(direction).above(y),Blocks.STONE.defaultBlockState(),3);
        level.setBlock(sealed.above(2),Blocks.STONE.defaultBlockState(),3);
        t.assertTrue(!new HumanDayGoal(human).canUse(),"An unreachable enclosed crop is skipped");
        level.setBlock(sealed,Blocks.AIR.defaultBlockState(),3);
        for(var direction:Direction.Plane.HORIZONTAL)for(int y=0;y<=2;y++)level.setBlock(sealed.relative(direction).above(y),Blocks.AIR.defaultBlockState(),3);
        level.setBlock(sealed.above(2),Blocks.AIR.defaultBlockState(),3);
        level.setBlock(at.west().above(2),Blocks.OAK_PLANKS.defaultBlockState(),3);
        level.setWeatherParameters(0,6000,true,false);
        t.runAfterDelay(30,()->{
            var shelter=new HumanDayGoal(human);t.assertTrue(shelter.canUse(),"Rain makes the worker choose a covered position");shelter.start();shelter.tick();
            t.assertTrue(human.getNavigation().getTargetPos()!=null,"Shelter goal requests a real path instead of teleporting");shelter.stop();
            level.getGameRules().getRule(GameRules.RULE_MOBGRIEFING).set(grief,level.getServer());
            level.setDayTime(time);level.setWeatherParameters(rain?0:6000,rain?6000:0,rain,false);human.discard();t.succeed();
        });
    }
}
