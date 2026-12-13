package com.foam.relict.qa;

import com.foam.relict.historical.*;
import com.foam.relict.history.*;
import com.foam.relict.registry.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("relict") @PrefixGameTestTemplate(false)
public final class ResidentInventoryGameTest {
    private static BlockPos origin(GameTestHelper t){var p=t.absolutePos(new BlockPos(3,170,3));return new BlockPos((p.getX()&~15)+5,p.getY(),(p.getZ()&~15)+5);}
    private static void floor(net.minecraft.server.level.ServerLevel level,BlockPos p){
        for(var q:BlockPos.betweenClosed(p.offset(-4,-1,-4),p.offset(9,-1,6)))level.setBlock(q,Blocks.STONE.defaultBlockState(),3);
        for(var q:BlockPos.betweenClosed(p.offset(-4,0,-4),p.offset(9,4,6)))level.setBlock(q,Blocks.AIR.defaultBlockState(),3);
    }
    private static PathfinderMob resident(net.minecraft.server.level.ServerLevel l,BlockPos p,boolean shadow){
        PathfinderMob mob=shadow?History020Mobs.LOW_HEAD_STEVE.get().create(l):HistoricalContent.HUMAN_NPC.get().create(l);
        if(mob instanceof HistoricalMobs.Human h)h.settle(p,true,RandomSource.create(92));else ((LowHeadSteve)mob).haunt(p);
        mob.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);mob.setOnGround(true);return mob;
    }
    @GameTest(batch="resident_storage",templateNamespace="minecraft",template="igloo/top",timeoutTicks=40)
    public static void storageAndDeath(GameTestHelper t){
        var l=t.getLevel();var at=origin(t);floor(l,at);
        for(boolean shadow:new boolean[]{false,true}){
            var p=at.offset(shadow?5:0,0,0);var mob=resident(l,p,shadow);mob.setNoAi(true);l.addFreshEntity(mob);var bag=((ResidentInventory.Carrier)mob).backpack();
            var axe=new ItemStack(ModItems.IRON_AXE.get());axe.setDamageValue(31);axe.set(DataComponents.CUSTOM_NAME,Component.literal("backpack-tool"));bag.addItem(axe);
            bag.addItem(new ItemStack(Items.DIAMOND,17));
            var clone=resident(l,p,shadow);clone.load(mob.saveWithoutId(new CompoundTag()));
            var restored=((ResidentInventory.Carrier)clone).backpack();
            t.assertTrue(restored.countItem(Items.DIAMOND)==17&&restored.getItems().stream().anyMatch(s->ItemStack.isSameItemSameComponents(s,axe)),"Inventory persists quantities, tool damage and custom components");
            var drops=new ItemEntity(l,p.getX()+.5,p.getY(),p.getZ()+.5,new ItemStack(Items.COBBLESTONE,64));drops.setNoPickUpDelay();l.addFreshEntity(drops);
            bag.clearContent();for(int i=0;i<27;i++)bag.setItem(i,new ItemStack(Items.COBBLESTONE,i==0?60:64));
            bag.pickup(drops);
            t.assertTrue(bag.countItem(Items.COBBLESTONE)==27*64&&drops.getItem().getCount()==60&&!drops.isRemoved(),"Only available capacity transfers; full-bag remainder stays on the ground");
            drops.discard();bag.clearContent();bag.addItem(axe);bag.addItem(new ItemStack(Items.DIAMOND,17));mob.setHealth(0);mob.die(l.damageSources().generic());
            var items=l.getEntitiesOfClass(ItemEntity.class,new AABB(p).inflate(2));
            t.assertTrue(items.stream().filter(e->e.getItem().is(Items.DIAMOND)).mapToInt(e->e.getItem().getCount()).sum()==17,"All stored valuables drop once on death");
            t.assertTrue(items.stream().filter(e->ItemStack.isSameItemSameComponents(e.getItem(),axe)).mapToInt(e->e.getItem().getCount()).sum()==1,"Stored tool drops exactly once without repaired durability");
            for(var item:items)item.discard();
        }
        t.succeed();
    }
    @GameTest(batch="resident_pickup",templateNamespace="minecraft",template="igloo/top",timeoutTicks=170)
    public static void gatheringAndIdleFood(GameTestHelper t){
        var l=t.getLevel();var at=origin(t);floor(l,at);
        var human=resident(l,at,false);var shadow=resident(l,at.offset(5,0,0),true);
        shadow.getRandom().setSeed(92);
        // Keep the anomaly peaceful without disabling its gathering or eating goals.
        human.setNoAi(true);l.addFreshEntity(human);l.addFreshEntity(shadow);
        var bag=((ResidentInventory.Carrier)shadow).backpack();
        var diamond=new ItemEntity(l,shadow.getX()+2,shadow.getY(),shadow.getZ(),new ItemStack(Items.DIAMOND,5),0,0,0);
        diamond.setNoPickUpDelay();l.addFreshEntity(diamond);
        shadow.setTarget(null);human.discard();
        t.runAfterDelay(100,()->{
            t.assertTrue(bag.countItem(Items.DIAMOND)==5&&diamond.isRemoved(),"Real AI walks to and picks up nearby non-food drops: mob="+shadow.blockPosition()+", item="+diamond.blockPosition()+", ticks="+shadow.tickCount+", target="+shadow.getTarget());
            bag.addItem(new ItemStack(Items.BREAD,3));shadow.setHealth(17);
        });
        t.runAfterDelay(155,()->{
            t.assertTrue(shadow.getTarget()==null&&shadow.getHealth()==20&&bag.countItem(Items.BREAD)==2,"Idle resident consumes exactly one stored food to heal");
            shadow.discard();t.succeed();
        });
    }
    @GameTest(batch="resident_meals",templateNamespace="minecraft",template="igloo/top",timeoutTicks=80)
    public static void bothIdleMealsAndReload(GameTestHelper t){
        var l=t.getLevel();var at=origin(t);floor(l,at);floor(l,at.above(12));
        var mobs=new java.util.ArrayList<PathfinderMob>();
        for(boolean shadow:new boolean[]{false,true}){
            var mob=resident(l,shadow?at.above(12):at,shadow);var bag=((ResidentInventory.Carrier)mob).backpack();bag.addItem(new ItemStack(Items.BREAD,3));mob.setHealth(18);l.addFreshEntity(mob);mobs.add(mob);
        }
        t.runAfterDelay(12,()->{
            for(var mob:mobs){
                t.assertTrue(mob.getTarget()==null&&mob.isUsingItem()&&mob.getOffhandItem().is(Items.BREAD),"Both types visibly eat stored food while idle");
                var tag=mob.saveWithoutId(new CompoundTag());var clone=resident(l,mob.blockPosition(),mob instanceof LowHeadSteve);clone.load(tag);
                t.assertTrue(((ResidentInventory.Carrier)clone).backpack().countItem(Items.BREAD)==3&&clone.getOffhandItem().isEmpty(),"Loading a mid-meal save refunds the pending food exactly once");
                var twice=resident(l,mob.blockPosition(),mob instanceof LowHeadSteve);twice.load(clone.saveWithoutId(new CompoundTag()));
                t.assertTrue(((ResidentInventory.Carrier)twice).backpack().countItem(Items.BREAD)==3,"Repeated saving/loading does not duplicate the refunded food");
            }
        });
        t.runAfterDelay(65,()->{
            for(var mob:mobs){t.assertTrue(mob.getHealth()==20&&((ResidentInventory.Carrier)mob).backpack().countItem(Items.BREAD)==2&&mob.getOffhandItem().isEmpty(),"Both types finish exactly one food, heal and stop at full health");mob.discard();}
            t.succeed();
        });
    }
    @GameTest(batch="resident_farming",templateNamespace="minecraft",template="igloo/top",timeoutTicks=40)
    public static void farmingAndInterruptedMeal(GameTestHelper t){
        var l=t.getLevel();var at=origin(t);floor(l,at);l.setDayTime(1000);l.setWeatherParameters(6000,0,false,false);l.setRainLevel(0);l.updateSkyBrightness();
        for(boolean shadow:new boolean[]{false,true}){
            var p=at.offset(shadow?5:0,0,0);var mob=resident(l,p,shadow);mob.setNoAi(true);l.addFreshEntity(mob);var bag=((ResidentInventory.Carrier)mob).backpack();var crop=p.east();
            l.setBlock(crop.below(),ModBlocks.FARMLAND.get().defaultBlockState(),3);l.setBlock(crop,ModBlocks.CARROTS.get().getStateForAge(7),3);
            var work=new HumanDayGoal(mob);t.assertTrue(work.canUse(),"Both resident types select mature crops");work.start();work.tick();work.stop();
            t.assertTrue(bag.countItem(ModItems.CARROT.get())>0&&l.getBlockState(crop).getValue(CropBlock.AGE)==0,"Harvest goes into the backpack and reserves planting material");
            l.setBlock(crop,Blocks.AIR.defaultBlockState(),3);int before=bag.countItem(ModItems.CARROT.get());work=new HumanDayGoal(mob);t.assertTrue(work.canUse(),"Empty farmland can be replanted from stored crops");work.start();work.tick();work.stop();
            t.assertTrue(l.getBlockState(crop).is(ModBlocks.CARROTS.get())&&bag.countItem(ModItems.CARROT.get())==before-1,"Planting consumes exactly one actual backpack crop");mob.discard();
        }
        t.succeed();
    }
}
