package com.foam.relict.qa;

import com.foam.relict.addition.AdditionContent;
import com.foam.relict.prim.PeCameraItem;
import com.foam.relict.prim.PhotoArchive;
import com.foam.relict.prim.PrimContent;
import com.foam.relict.registry.ModItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_phase1_test")
@PrefixGameTestTemplate(false)
public final class DevelopmentPhaseOneGameTest {
    @GameTest(template="survival_update")
    public static void bothWheatsTemptAndBreedMoobloom(GameTestHelper test) {
        var level=test.getLevel();
        var at=test.absolutePos(new BlockPos(4,3,4));
        var player=test.makeMockServerPlayerInLevel();
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.moveTo(at.east(),0,0);
            for (Item wheat:List.of(Items.WHEAT,ModItems.WHEAT.get())) {
                var mob=AdditionContent.MOOBLOOM.get().create(level);
                mob.moveTo(at,0,0);
                var goal=mob.goalSelector.getAvailableGoals().stream().map(wrapped->wrapped.getGoal())
                        .filter(TemptGoal.class::isInstance).findFirst().orElseThrow();
                player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(wheat,2));
                test.assertTrue(goal.canUse(),"The registered TemptGoal follows "+wheat);
                mob.interact(player,InteractionHand.MAIN_HAND);
                test.assertTrue(mob.isInLove()&&player.getMainHandItem().getCount()==1,
                        "Survival breeding accepts and consumes one "+wheat);
                mob.discard();
            }
            var ordinary=net.minecraft.world.entity.EntityType.COW.create(level);
            test.assertTrue(!ordinary.isFood(new ItemStack(ModItems.WHEAT.get())),
                    "Relict wheat is not added to vanilla cows' diet by this repair");
        } finally {
            player.server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template="survival_update")
    public static void allFourCameraModesStillSelectable(GameTestHelper test) {
        var level=test.getLevel();
        var player=test.makeMockServerPlayerInLevel();
        try {
            var camera=(PeCameraItem)PrimContent.CAMERA_ITEM.get();
            var stack=new ItemStack(camera);
            player.setItemInHand(InteractionHand.MAIN_HAND,stack);
            cameraSize(test,stack,256,144);
            player.setShiftKeyDown(false);
            camera.use(level,player,InteractionHand.MAIN_HAND);
            cameraSize(test,stack,256,256);
            player.setShiftKeyDown(true);
            camera.use(level,player,InteractionHand.MAIN_HAND);
            cameraSize(test,stack,512,512);
            player.setShiftKeyDown(false);
            camera.use(level,player,InteractionHand.MAIN_HAND);
            cameraSize(test,stack,512,288);
        } finally {
            player.server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    private static void cameraSize(GameTestHelper test,ItemStack stack,int width,int height) {
        var bytes=width*height*2;
        test.assertTrue(PeCameraItem.width(stack)==width&&PeCameraItem.height(stack)==height
                        &&PhotoArchive.validSize(bytes)&&PhotoArchive.widthForSize(bytes)==width
                        &&PhotoArchive.heightForSize(bytes)==height,"Camera and archive agree on "+width+"×"+height);
    }
}
