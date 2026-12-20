package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
    @GameTest(template = "survival_update")
    public static void armorFollowsWornComponents(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var subject = AprilContent.id("diamond_chicken");
        var empty = new ItemStack(AprilContent.TROPHY_ITEM.get());
        player.setItemSlot(EquipmentSlot.HEAD, empty);
        // ServerPlayer.doTick runs the LivingEntity equipment pass; ServerPlayer.tick alone does not.
        player.doTick();
        test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == 0, "An empty stand gives no armor");
        for (var grade : MobTrophy.Grade.values()) {
            double armor = 2.0 + grade.ordinal() * .5;
            for (boolean shiny : new boolean[]{false, true}) {
                var stack = MobTrophy.stack(new MobTrophy.Data(subject, grade, shiny));
                var serialized = stack.save(test.getLevel().registryAccess());
                var reloaded = ItemStack.parse(test.getLevel().registryAccess(), serialized).orElseThrow();
                player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
                player.setItemInHand(InteractionHand.MAIN_HAND, reloaded);
                player.doTick();
                test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == 0
                        && player.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 0, "Holding a trophy grants no defensive stats");
                reloaded.getItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND);
                player.doTick();
                double actualArmor = player.getAttributeValue(Attributes.ARMOR);
                double actualToughness = player.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
                test.assertTrue(actualArmor == armor && actualToughness == (shiny ? 2 : 0),
                        "Worn "+grade+" (shiny="+shiny+") has armor="+actualArmor+", toughness="+actualToughness);
            }
        }
        var equipped = player.getItemBySlot(EquipmentSlot.HEAD);
        equipped.set(AprilContent.TROPHY_DATA.get(), new MobTrophy.Data(subject, MobTrophy.Grade.STONE, false));
        player.doTick();
        test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == 2.5
                && player.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 0, "Changed worn component updates both stats exactly once");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        player.doTick();
        test.assertTrue(player.getAttributeValue(Attributes.ARMOR) == 0
                && player.getAttributeValue(Attributes.ARMOR_TOUGHNESS) == 0, "Unequipping removes both modifiers");
        player.server.getPlayerList().remove(player);
        test.succeed();
    }
}
