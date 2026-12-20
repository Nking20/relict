package com.foam.relict.qa;

import com.foam.relict.entity.ClassicCombatGoals;
import com.foam.relict.history.utility.SurvivalScatterArrow;
import com.foam.relict.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_skeleton_test")
@PrefixGameTestTemplate(false)
public final class OldSkeletonGameTest {
    @GameTest(template="utilities", timeoutTicks=100)
    public static void loadoutsAndReload(GameTestHelper test) {
        var level=test.getLevel();
        var at=test.absolutePos(new BlockPos(4,3,4));
        for(var reason:new MobSpawnType[]{MobSpawnType.NATURAL,MobSpawnType.SPAWN_EGG,MobSpawnType.MOB_SUMMONED}){
            int ranged=0;
            for(int i=0;i<128;i++){
                var mob=ModEntities.OLD_SKELETON.get().create(level);
                mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5);
                mob.finalizeSpawn(level,level.getCurrentDifficultyAt(at),reason,null);
                boolean bow=mob.getMainHandItem().is(Items.BOW);
                test.assertTrue(bow||mob.getMainHandItem().isEmpty(),"Only bow or empty loadouts");
                var saved=mob.saveWithoutId(new CompoundTag());
                var loaded=ModEntities.OLD_SKELETON.get().create(level);
                loaded.load(saved);
                test.assertTrue(ItemStack.matches(mob.getMainHandItem(),loaded.getMainHandItem())
                        && !loaded.canPickUpLoot(),"NBT preserves own loadout without enabling pickup");
                if(bow)ranged++;
            }
            System.out.println("Old skeleton bow loadouts "+reason+": "+ranged+"/128");
            test.assertTrue(ranged>=40&&ranged<=88,"Spawn split is near half");
        }
        test.succeed();
    }

    @GameTest(template="utilities", timeoutTicks=160)
    public static void meleeThenInstantShot(GameTestHelper test) {
        for(int x=1;x<=7;x++)for(int z=2;z<=6;z++){
            test.setBlock(new BlockPos(x,2,z),Blocks.STONE);
            test.setBlock(new BlockPos(x,3,z),Blocks.AIR);
            test.setBlock(new BlockPos(x,4,z),Blocks.AIR);
            test.setBlock(new BlockPos(x,5,z),Blocks.STONE);
        }
        var old=test.spawn(ModEntities.OLD_SKELETON.get(),new BlockPos(1,3,4));
        var cow=test.spawn(EntityType.COW,new BlockPos(6,3,4));
        cow.setNoAi(true);
        old.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);
        old.setTarget(cow);
        double starting=old.distanceToSqr(cow);
        test.runAfterDelay(70,()->{
            test.assertTrue(old.distanceToSqr(cow)<starting&&cow.getHealth()<cow.getMaxHealth(),"Empty skeleton pursues and damages its target");
            test.assertTrue(test.getLevel().getEntitiesOfClass(SurvivalScatterArrow.class,test.getBounds().inflate(3),
                    a->a.getOwner()==old).isEmpty(),"Empty skeleton never fires arrows");
            var newTarget=test.spawn(EntityType.COW,new BlockPos(1,3,4));
            newTarget.setNoAi(true);
            old.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.BOW));
            old.setTarget(newTarget);
            test.succeedWhen(()->{
                test.assertTrue(!old.isUsingItem(),"Classic shot does not draw its bow");
                var running=old.goalSelector.getAvailableGoals().stream().filter(g->g.isRunning()).map(g->g.getGoal()).toList();
                test.assertTrue(running.stream().noneMatch(g->g instanceof ClassicCombatGoals.SkeletonMelee),
                        "No melee goal while bow mode runs");
                test.assertTrue(!test.getLevel().getEntitiesOfClass(SurvivalScatterArrow.class,test.getBounds().inflate(3),
                        a->a.getOwner()==old).isEmpty(),"Bow mode fires a real historical arrow");
            });
        });
    }
}
