package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_trophy_wear_test")
@PrefixGameTestTemplate(false)
public final class TrophyWearGameTest {
    @GameTest(template = "survival_update")
    public static void wearsOneTrophyAndRetainsData(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var data = new MobTrophy.Data(AprilContent.id("diamond_chicken"), MobTrophy.Grade.DIAMOND, true);
        var stack = MobTrophy.stack(data).copyWithCount(3);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        test.assertTrue(player.getEquipmentSlotForItem(stack) == EquipmentSlot.HEAD, "The trophy is a head-slot item");
        test.assertTrue(stack.getItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "Air use equips a trophy");
        var worn = player.getItemBySlot(EquipmentSlot.HEAD);
        test.assertTrue(worn.getCount() == 1 && stack.getCount() == 2 && data.equals(MobTrophy.displayData(worn)),
                "Only one trophy is equipped and all its variant data is retained");
        stack.getItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND);
        test.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD) == worn && stack.getCount() == 2,
                "An occupied head slot cannot consume another trophy");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        test.assertTrue(worn.hasFoil(), "Removing the trophy preserves its shiny grade");
        player.server.getPlayerList().remove(player);
        test.succeed();
    }
}
