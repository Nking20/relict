package com.foam.relict.qa;

import com.foam.relict.block.SpikePistonBlock;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.history.TechnicalRelics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_v91_test")
@PrefixGameTestTemplate(false)
public final class V93HistoricalGearGameTest {
    @GameTest(template = "survival_update")
    public static void studdedArmorFitsBetweenLeatherAndIron(GameTestHelper test) {
        int leather = defense("leather");
        int studded = defense("studded");
        int iron = defense("iron");
        test.assertTrue(studded == 10 && leather < studded && studded < iron,
                "Studded armor has four wearable pieces and ten total armor points");
        test.assertTrue(ClassicExpansion.ANCIENT_BRICKS.size() == 4, "Four distinct ancient bricks are registered");
        test.succeed();
    }

    private static int defense(String material) {
        int total = 0;
        for (ArmorItem.Type type : new ArmorItem.Type[]{ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE,
                ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS}) {
            ArmorItem item = ClassicExpansion.ARMOR.get("classic_" + material + "_" + type.getName()).get();
            total += item.getDefense();
        }
        return total;
    }

    @GameTest(template = "survival_update")
    public static void spikePistonBelongsToMainCreativeTab(GameTestHelper test) {
        net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS,
                true,test.getLevel().registryAccess());
        var item=TechnicalRelics.SPIKE_PISTON_ITEM.get();
        var main=com.foam.relict.registry.ModCreativeTabs.MAIN.get();
        var technical=com.foam.relict.registry.ModCreativeTabs.TECHNICAL.get();
        test.assertTrue(main.getDisplayItems().stream().filter(stack->stack.is(item)).count()==1,
                "The spike piston appears once in the main Relict tab");
        test.assertTrue(technical.getDisplayItems().stream().noneMatch(stack->stack.is(item))
                &&!TechnicalRelics.rewardPool().contains(item),"The spike piston is not a technical relic");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void spikePistonExtendsDamagesAndRetracts(GameTestHelper test) {
        BlockPos piston = new BlockPos(2, 2, 2);
        BlockPos front = piston.east();
        BlockPos power = piston.west();
        SpikePistonBlock trap = TechnicalRelics.SPIKE_PISTON.get();
        test.setBlock(piston, trap.defaultBlockState().setValue(SpikePistonBlock.FACING, Direction.EAST));
        test.setBlock(front, Blocks.COBBLESTONE);
        test.setBlock(power, Blocks.REDSTONE_BLOCK);
        test.assertTrue(!test.getBlockState(piston).getValue(SpikePistonBlock.EXTENDED), "A solid block prevents extension");
        test.setBlock(front, Blocks.AIR);
        test.assertTrue(test.getBlockState(piston).getValue(SpikePistonBlock.EXTENDED), "Clearing the front extends a powered piston");
        test.setBlock(front.below(), Blocks.STONE);
        var pig = test.spawn(EntityType.PIG, front);
        pig.setNoAi(true);
        float before = pig.getHealth();
        test.runAfterDelay(3, () -> {
            test.assertTrue(pig.getHealth() == before - SpikePistonBlock.DAMAGE, "Contact with the extended spike damages the pig");
            test.setBlock(power, Blocks.AIR);
            test.assertTrue(!test.getBlockState(piston).getValue(SpikePistonBlock.EXTENDED), "Removing redstone retracts the piston");
            float after = pig.getHealth();
            test.runAfterDelay(15, () -> {
                test.assertTrue(pig.getHealth() == after, "A retracted trap does not continue damaging entities");
                pig.discard();
                test.succeed();
            });
        });
    }
}
