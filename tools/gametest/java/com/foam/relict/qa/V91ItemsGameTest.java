package com.foam.relict.qa;

import com.foam.relict.registry.ModItems;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_v91_test")
@PrefixGameTestTemplate(false)
public final class V91ItemsGameTest {
    @GameTest(template="survival_update")
    public static void smallAppleHealsFromEitherHandWithoutFoodOrCooldown(GameTestHelper test) {
        var level=test.getLevel();
        var player=test.makeMockServerPlayerInLevel();
        var apple=ModItems.SMALL_APPLE.get();
        try {
            player.setGameMode(GameType.SURVIVAL);
            player.setHealth(8.0F);
            player.getFoodData().setFoodLevel(7);
            player.getFoodData().setSaturation(1.0F);
            var main=new ItemStack(apple,4);
            var off=new ItemStack(apple,3);
            player.setItemInHand(InteractionHand.MAIN_HAND,main);
            player.setItemInHand(InteractionHand.OFF_HAND,off);
            test.assertTrue(!main.has(DataComponents.FOOD),"No vanilla food component");
            apple.use(level,player,InteractionHand.MAIN_HAND);
            test.assertTrue(player.getHealth()==11 && main.getCount()==3 && off.getCount()==3,"Main hand heals and spends one");
            apple.use(level,player,InteractionHand.MAIN_HAND);
            test.assertTrue(player.getHealth()==14 && main.getCount()==2 && !player.getCooldowns().isOnCooldown(apple),
                    "Two uses in the same tick work without cooldown");
            apple.use(level,player,InteractionHand.OFF_HAND);
            test.assertTrue(player.getHealth()==17 && main.getCount()==2 && off.getCount()==2,"Offhand heals and spends only offhand");
            player.setHealth(19);
            apple.use(level,player,InteractionHand.OFF_HAND);
            test.assertTrue(player.getHealth()==player.getMaxHealth() && off.getCount()==1,"Healing caps at maximum");
            apple.use(level,player,InteractionHand.MAIN_HAND);
            test.assertTrue(main.getCount()==2 && !player.isUsingItem(),"Full health doesn't consume or start eating");
            player.setGameMode(GameType.CREATIVE);
            player.setHealth(12);
            apple.use(level,player,InteractionHand.MAIN_HAND);
            test.assertTrue(player.getHealth()==15 && main.getCount()==2,"Creative heals without consumption");
            test.assertTrue(player.getFoodData().getFoodLevel()==7 && player.getFoodData().getSaturationLevel()==1,
                    "No hunger or saturation gain");
        } finally {
            player.server.getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template="survival_update",timeoutTicks=120)
    public static void everyChamberedLeafTableStillDropsSmallApplesAndFortuneHelps(GameTestHelper test) {
        var level=test.getLevel();
        var pick=Items.DIAMOND_HOE.getDefaultInstance();
        var fortunate=pick.copy();
        fortunate.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                .getHolderOrThrow(Enchantments.FORTUNE),3);
        var apple=ModItems.SMALL_APPLE.get();
        for(var key:List.of("oak_leaves","classic_birch_leaves","classic_spruce_leaves","classic_jungle_leaves","potato_leaves")){
            var id=ResourceLocation.fromNamespaceAndPath("relict",key);
            test.assertTrue(BuiltInRegistries.BLOCK.containsKey(id),"Leaf block registered: "+id);
            var leaves=BuiltInRegistries.BLOCK.get(id);
            var table=level.getServer().reloadableRegistries().getLootTable(leaves.getLootTable());
            int base=0,fortune=0;
            var plain=leafLoot(test,leaves.defaultBlockState(),pick);
            var bonus=leafLoot(test,leaves.defaultBlockState(),fortunate);
            for(int seed=1;seed<=8192;seed++){
                if(table.getRandomItems(plain,seed).stream().anyMatch(stack->stack.is(apple)))base++;
                if(table.getRandomItems(bonus,seed).stream().anyMatch(stack->stack.is(apple)))fortune++;
            }
            System.out.println("V91 small apple: "+key+" plain="+base+" fortuneIII="+fortune+" samples=8192");
            test.assertTrue(base>0 && fortune>base,"Existing "+id+" table still yields small apples, with a Fortune bonus");
        }
        test.succeed();
    }

    private static LootParams leafLoot(GameTestHelper test,net.minecraft.world.level.block.state.BlockState state,ItemStack tool) {
        return new LootParams.Builder(test.getLevel())
                .withParameter(LootContextParams.BLOCK_STATE,state)
                .withParameter(LootContextParams.ORIGIN,Vec3.ZERO)
                .withParameter(LootContextParams.TOOL,tool)
                .create(LootContextParamSets.BLOCK);
    }
}
