package com.foam.relict.qa;

import com.foam.relict.historical.*;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.registry.ModItems;
import java.util.List;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.*;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class HumanLifeGameTest {
    @GameTest(batch="human_routine",templateNamespace="minecraft",template="igloo/top",timeoutTicks=340)
    public static void routine(GameTestHelper test){
        var level=test.getLevel();var raw=test.absolutePos(new BlockPos(3,170,3));
        var at=new BlockPos((raw.getX()&~15)+7,raw.getY(),(raw.getZ()&~15)+6);
        long oldTime=level.getDayTime();level.setDayTime(18000);
        for(var p:BlockPos.betweenClosed(at.offset(-3,-1,-3),at.offset(3,-1,6)))level.setBlock(p,Blocks.STONE.defaultBlockState(),3);
        for(int x=-3;x<=3;x++)for(int z=-3;z<=6;z++)for(int y=0;y<=4;y++){
            boolean wall=z<=3&&(x==-3||x==3||z==-3||z==3);
            level.setBlock(at.offset(x,y,z),wall||y==4&&z<=3?Blocks.OAK_PLANKS.defaultBlockState():Blocks.AIR.defaultBlockState(),3);
        }
        var door=at.offset(0,0,3);var doorState=HistoricalContent.OAK_DOOR.get().defaultBlockState().setValue(DoorBlock.FACING,Direction.SOUTH);
        level.setBlock(door,doorState.setValue(DoorBlock.HALF,DoubleBlockHalf.LOWER),3);
        level.setBlock(door.above(),doorState.setValue(DoorBlock.HALF,DoubleBlockHalf.UPPER),3);
        var bed=at.offset(0,0,-2);var bedState=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);
        level.setBlock(bed.south(),bedState.setValue(BedBlock.PART,BedPart.FOOT),3);
        level.setBlock(bed,bedState.setValue(BedBlock.PART,BedPart.HEAD),3);
        var human=HistoricalContent.HUMAN_NPC.get().create(level);
        human.settle(at,true,RandomSource.create(81));human.moveTo(at.getX()+.5,at.getY(),at.getZ()+5.5,180,0);
        level.addFreshEntity(human);boolean[] opened={false};
        test.onEachTick(()->{if(level.getBlockState(door).getValue(DoorBlock.OPEN))opened[0]=true;});
        test.runAfterDelay(220,()->{
            test.assertTrue(opened[0],"Human opens the closed wooden door while navigating: ticks="+human.tickCount+", pos="+human.blockPosition()+", path="+human.getNavigation().getPath());
            test.assertTrue(human.isSleeping()&&bed.equals(human.rememberedBed()),"Human returns to and remembers its bed at night");
            test.assertTrue(!level.getBlockState(door).getValue(DoorBlock.OPEN),"Human closes the door after passing");
            var tag=human.saveWithoutId(new CompoundTag());var clone=HistoricalContent.HUMAN_NPC.get().create(level);clone.load(tag);
            test.assertTrue(bed.equals(clone.rememberedBed())&&clone.carriedTools().stream().allMatch(s->!s.isEmpty()),"Bed and spare tools survive reload");
            level.setDayTime(1000);
        });
        final net.minecraft.world.entity.monster.Zombie[] zombie={null};
        test.runAfterDelay(245,()->{
            test.assertTrue(!human.isSleeping(),"Human wakes at daybreak");
            var z=EntityType.ZOMBIE.create(level);z.setNoAi(true);z.setPersistenceRequired();z.setItemSlot(EquipmentSlot.HEAD,new ItemStack(Items.IRON_HELMET));z.setHealth(20);z.moveTo(at.getX()+1.5,at.getY(),at.getZ()+.5,0,0);level.addFreshEntity(z);zombie[0]=z;
        });
        test.runAfterDelay(320,()->{
            test.assertTrue(zombie[0].getLastHurtByMob()==human,"Human actively attacks a nearby zombie: hp="+zombie[0].getHealth()+", alive="+zombie[0].isAlive()+", ticks="+zombie[0].tickCount+", target="+human.getTarget()+", pos="+human.blockPosition());
            test.assertTrue(human.getRestrictCenter().equals(bed)&&human.getRestrictRadius()<=12,"Sleeping bed anchors its activity range");
            human.discard();zombie[0].discard();level.setDayTime(oldTime);test.succeed();
        });
    }

    @GameTest(batch="human_beds",templateNamespace="minecraft",template="igloo/top",timeoutTicks=40)
    public static void occupiedAndBlockedBeds(GameTestHelper test){
        var level=test.getLevel();long time=level.getDayTime();level.setDayTime(18000);
        var at=test.absolutePos(new BlockPos(3,170,3));
        for(var p:BlockPos.betweenClosed(at.offset(-7,-1,-4),at.offset(7,-1,4)))level.setBlock(p,Blocks.STONE.defaultBlockState(),3);
        for(var p:BlockPos.betweenClosed(at.offset(-7,0,-4),at.offset(7,4,4)))level.setBlock(p,Blocks.AIR.defaultBlockState(),3);
        var sealed=at.east(3);var free=at.west(4);
        for(var p:BlockPos.betweenClosed(sealed.offset(-1,0,-1),sealed.offset(1,2,2)))
            if(p.getX()==sealed.getX()-1||p.getX()==sealed.getX()+1||p.getZ()==sealed.getZ()-1||p.getZ()==sealed.getZ()+2||p.getY()==sealed.getY()+2)level.setBlock(p,Blocks.STONE.defaultBlockState(),3);
        var state=Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING,Direction.NORTH);
        for(var bed:List.of(sealed,free)){
            level.setBlock(bed,state.setValue(BedBlock.PART,BedPart.HEAD),3);
            level.setBlock(bed.south(),state.setValue(BedBlock.PART,BedPart.FOOT),3);
        }
        var human=HistoricalContent.HUMAN_NPC.get().create(level);human.settle(at,true,RandomSource.create(91));human.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,0,0);human.setOnGround(true);human.setNoAi(true);level.addFreshEntity(human);
        test.runAfterDelay(3,()->{
            var goal=new HumanRestGoal(human);test.assertTrue(goal.canUse(),"An accessible alternative bed is found despite a nearer enclosed bed");goal.start();
            test.assertTrue(human.getNavigation().getTargetPos()!=null&&human.getNavigation().getTargetPos().distSqr(free)<=2,"The actual path leads to the reachable bed");goal.stop();
            level.setBlock(free,level.getBlockState(free).setValue(BedBlock.OCCUPIED,true),3);
            test.assertTrue(!new HumanRestGoal(human).canUse(),"Occupied bed is not stolen and the unreachable bed is not selected");
            level.setBlock(free,Blocks.AIR.defaultBlockState(),3);
            test.assertTrue(!new HumanRestGoal(human).canUse(),"A missing head or incomplete bed is not a sleep target");
            human.discard();level.setDayTime(time);test.succeed();
        });
    }

    @GameTest(templateNamespace="relict_survival_test",template="survival_update",timeoutTicks=285)
    public static void suppliesAndBarter(GameTestHelper test){
        var level=test.getLevel();var source=RandomSource.create(301);
        var armorSlots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        var startingSlots = java.util.EnumSet.noneOf(EquipmentSlot.class);
        int armored = 0, multiplePieces = 0;
        for(int i=0;i<100;i++){
            var human=HistoricalContent.HUMAN_NPC.get().create(level);human.settle(test.absolutePos(BlockPos.ZERO),true,source);
            test.assertTrue(human.getMainHandItem().getItem() instanceof DiggerItem||human.getMainHandItem().getItem() instanceof SwordItem,"Human holds a tool");
            test.assertTrue(human.carriedTools().size()==2&&human.carriedTools().stream().allMatch(s->!s.isEmpty()),"Human carries two additional tools");
            var equipped = armorSlots.stream().filter(slot -> !human.getItemBySlot(slot).isEmpty()).toList();
            if (!equipped.isEmpty()) {
                armored++;
                startingSlots.addAll(equipped);
            }
            if (equipped.size() >= 2) multiplePieces++;
            test.assertTrue(!equipped.contains(EquipmentSlot.LEGS) || equipped.contains(EquipmentSlot.FEET),
                    "Humans with starting leggings also get boots");
            var crop=HistoricalTrades.cropReward(source);
            test.assertTrue(crop.getCount()>=4&&crop.getCount()<=10&&List.of(ModItems.WHEAT_SEEDS.get(),ModItems.WHEAT.get(),ModItems.CARROT.get(),ModItems.POTATO.get()).contains(crop.getItem()),"Crop-only barter pool");
        }
        test.assertTrue(armored > 75 && armored < 98 && multiplePieces > 40 && startingSlots.containsAll(armorSlots),
                "Starting armor rolls independently for each slot and often equips multiple pieces");
        var player=test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(HistoricalContent.RUBY.get(),5));
        var human=HistoricalContent.HUMAN_NPC.get().create(level);var classic=HistoricalContent.HUMAN.get().create(level);
        var base = test.absolutePos(new BlockPos(3, 170, 3));
        level.setBlockAndUpdate(base.below(), Blocks.STONE.defaultBlockState());
        human.moveTo(base, 0, 0);
        human.settle(base, true, source);
        human.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.IRON_PICKAXE.get()));
        var startingArmor = armorSlots.stream().map(slot -> human.getItemBySlot(slot).getItem()).toList();
        level.addFreshEntity(human);
        test.assertTrue(human.beginBarter(player,net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction(),"Ruby crop barter succeeds");
        test.assertTrue(human.getOffhandItem().is(HistoricalContent.RUBY.get()) && human.saveWithoutId(new CompoundTag()).getInt("BarterTicks") > 0,
                "The human holds the payment during a persisted inspection period");
        test.assertFalse(human.beginBarter(player,net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction(),
                "A second interaction cannot pay again during inspection");
        test.assertFalse(classic.interact(player,net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction(),
                "Wobbly Steve is no longer a trader");
        test.assertTrue(player.getMainHandItem().getCount()==4,"Only the human barter consumes a ruby");
        classic.moveTo(base.east(3),0,0);
        classic.setHealth(0);classic.die(level.damageSources().generic());
        var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(classic.blockPosition()).inflate(2));
        test.assertTrue(drops.stream().filter(e->TechnicalRelics.rewardPool().contains(e.getItem().getItem()))
                .anyMatch(e->e.getItem().getCount()>=2&&e.getItem().getCount()<=7),"Wobbly death drops 2–7 of one technical relic");
        for (int trade = 1; trade < 4; trade++) {
            int completed = trade;
            test.runAfterDelay(trade * 65, () -> {
                test.assertTrue(human.getOffhandItem().isEmpty() && human.saveWithoutId(new CompoundTag()).getInt("BarterProgress") == completed,
                        "A completed trade clears the ruby and advances the counter");
                test.assertTrue(human.beginBarter(player, net.minecraft.world.InteractionHand.MAIN_HAND).consumesAction(),
                        "The next trade starts after the previous one finishes");
            });
        }
        test.runAfterDelay(265, () -> {
            int upgrades = human.getMainHandItem().is(ModItems.DIAMOND_PICKAXE.get()) ? 1 : 0;
            for (int i = 0; i < armorSlots.size(); i++) {
                if (human.getItemBySlot(armorSlots.get(i)).getItem() != startingArmor.get(i)) upgrades++;
            }
            test.assertTrue(upgrades == 1 && human.saveWithoutId(new CompoundTag()).getInt("BarterProgress") == 0,
                    "Four trades upgrade exactly one slot and reset the counter");
            test.succeed();
        });
    }

    @GameTest(templateNamespace="relict_survival_test",template="survival_update")
    public static void humanBarterCanYieldTemporalDust(GameTestHelper test) {
        var random = RandomSource.create(740);
        var dust = com.foam.relict.ecology.EcologyContent.DUST.get();
        int humanDust = 0;
        for (int roll = 0; roll < 1000; roll++) {
            var humanReward = HistoricalTrades.barterReward(random);
            if (humanReward.is(dust)) {
                humanDust++;
                test.assertTrue(humanReward.getCount() >= 4 && humanReward.getCount() <= 8, "Human dust reward has 4–8 items");
            }
        }
        test.assertTrue(humanDust >= 30 && humanDust <= 75, "Temporal Dust remains a rare human barter reward");
        test.succeed();
    }

    @GameTest(templateNamespace="relict_survival_test",template="survival_update",timeoutTicks=250)
    public static void humanRunsBeforeEating(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(new BlockPos(3, 175, 6));
        var forced = new java.util.ArrayList<net.minecraft.world.level.ChunkPos>();
        for (int x = (at.getX() - 20) >> 4; x <= (at.getX() + 20) >> 4; x++) {
            for (int z = (at.getZ() - 20) >> 4; z <= (at.getZ() + 20) >> 4; z++) {
                if (level.setChunkForced(x, z, true)) forced.add(new net.minecraft.world.level.ChunkPos(x, z));
            }
        }
        for (var pos : BlockPos.betweenClosed(at.offset(-20,-1,-20),at.offset(20,7,20))) {
            level.setBlock(pos, pos.getY() < at.getY() ? Blocks.STONE.defaultBlockState()
                    : Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        var human = HistoricalContent.HUMAN_NPC.get().create(level);
        human.settle(at, true, RandomSource.create(81));
        human.getRandom().setSeed(81);
        human.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        human.setHealth(6);
        var zombie = EntityType.ZOMBIE.create(level);
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.setPersistenceRequired();
        zombie.setInvulnerable(true);
        zombie.setItemSlot(EquipmentSlot.HEAD, Items.IRON_HELMET.getDefaultInstance());
        zombie.moveTo(at.getX() + 2.5, at.getY(), at.getZ() + .5, 0, 0);
        test.assertTrue(level.addFreshEntity(zombie) && level.addFreshEntity(human), "Both test mobs spawn");
        zombie.setTarget(human);
        human.setTarget(zombie);
        human.setLastHurtByMob(zombie);
        boolean[] sprinted = {false};
        boolean[] threatReturned = {false};
        test.runAfterDelay(235, () -> test.assertTrue(threatReturned[0],
                "Human should have eaten by now: ticks=" + human.tickCount + ", sprinted=" + sprinted[0]
                        + ", distance=" + human.distanceTo(zombie) + ", health=" + human.getHealth()
                        + ", pos=" + human.blockPosition() + ", path=" + human.getNavigation().getPath()));
        test.onEachTick(() -> {
            sprinted[0] |= human.isSprinting();
            if (!threatReturned[0] && human.isUsingItem()) {
                test.assertTrue(sprinted[0] && human.distanceTo(zombie) >= 16,
                        "The human sprints sixteen blocks before eating: tick=" + human.tickCount + ", sprinted="
                                + sprinted[0] + ", distance=" + human.distanceTo(zombie)
                                + ", zombie alive=" + zombie.isAlive() + ", human=" + human.position() + ", zombie=" + zombie.position());
                test.assertTrue(human.getRestrictCenter().equals(at) && human.getRestrictRadius() == 12,
                        "Fleeing beyond the daily roaming radius preserves the home restriction");
                threatReturned[0] = true;
                var beside = human.position().add(1, 0, 0);
                zombie.moveTo(beside.x, beside.y, beside.z, 0, 0);
                human.setLastHurtByMob(zombie);
                test.runAfterDelay(5, () -> {
                    test.assertTrue(!human.isUsingItem() && human.isSprinting(),
                            "A threat closing in interrupts the meal and restarts the sprint");
                    human.discard();
                    zombie.discard();
                    for (var chunk : forced) level.setChunkForced(chunk.x, chunk.z, false);
                    test.succeed();
                });
            }
        });
    }

    @GameTest(templateNamespace="minecraft",template="igloo/top",timeoutTicks=40)
    public static void contentAndContainers(GameTestHelper test){
        var level=test.getLevel();
        var tab=com.foam.relict.registry.ModCreativeTabs.MAIN.get();
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(),true,level.registryAccess()));
        var potatoTab=com.foam.relict.registry.ModCreativeTabs.POTATO.get();
        potatoTab.buildContents(new CreativeModeTab.ItemDisplayParameters(level.enabledFeatures(),true,level.registryAccess()));
        int previous=-1;var visible=new java.util.HashSet<Item>();
        var variants=net.minecraft.world.item.ItemStackLinkedSet.createTypeAndComponentsSet();
        for(var stack:tab.getDisplayItems()){
            int group=com.foam.relict.registry.ModCreativeTabs.category(stack.getItem());
            test.assertTrue(group>=previous,"Creative items follow category order after all modules contribute");
            test.assertTrue(variants.add(stack),"No duplicate creative item variants");
            visible.add(stack.getItem());previous=group;
        }
        net.minecraft.core.registries.BuiltInRegistries.ITEM.forEach(item->{
            if(item instanceof SpawnEggItem&&net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace().equals("relict"))
                test.assertTrue(visible.contains(item) || potatoTab.getDisplayItems().stream().anyMatch(stack -> stack.is(item)),"All current spawn eggs remain visible");
        });
        test.assertTrue(!visible.contains(Items.ITEM_FRAME), "Relict tab excludes the vanilla item frame");
        var paths = tab.getDisplayItems().stream().map(stack -> net.minecraft.core.registries.BuiltInRegistries.ITEM
                .getKey(stack.getItem()).getPath()).toList();
        for (String regex : List.of(".*sandstone.*", ".*stone_brick.*",
                "(classic_|old_)?(oak)_(log|planks|leaves|sapling|stairs|slab|fence|fence_gate|door)",
                "classic_birch_(log|planks|leaves|sapling|stairs|slab|fence|fence_gate)",
                "classic_jungle_(log|planks|leaves|sapling|stairs|slab)")) {
            var family = java.util.stream.IntStream.range(0, paths.size()).filter(i -> paths.get(i).matches(regex)).toArray();
            test.assertTrue(family.length > 1 && family[family.length - 1] - family[0] + 1 == family.length,
                    "Block family is displayed consecutively: " + regex);
        }
        for(var color:List.of("orange","blue")){
            var id=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("relict","classic_"+color+"_wool");
            test.assertTrue(net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(id)==(color.equals("orange")?Blocks.ORANGE_WOOL:Blocks.BLUE_WOOL),"Retired wool ID resolves to vanilla for existing saves");
        }
        var chest=com.foam.relict.restoration.RestorationContent.CHEST.get();
        int i=0;
        for(var facing:Direction.Plane.HORIZONTAL){
            var left=test.absolutePos(new BlockPos(i++*4,40,3));var right=left.relative(facing.getClockWise());
            level.setBlock(left,chest.defaultBlockState().setValue(ChestBlock.FACING,facing).setValue(ChestBlock.TYPE,ChestType.LEFT),3);
            level.setBlock(right,chest.defaultBlockState().setValue(ChestBlock.FACING,facing).setValue(ChestBlock.TYPE,ChestType.RIGHT),3);
            var container=ChestBlock.getContainer(chest,level.getBlockState(left),level,left,true);
            test.assertTrue(container!=null&&container.getContainerSize()==54,"Double chest has 54 accessible slots facing "+facing);
        }
        int helmets=0;
        for(int n=0;n<1000;n++)if(!HistoricalContent.HUMAN.get().create(level).getItemBySlot(EquipmentSlot.HEAD).isEmpty())helmets++;
        test.assertTrue(helmets>=140&&helmets<=260,"Wobbly helmet sample is consistent with 20 percent: "+helmets);
        test.succeed();
    }
}
