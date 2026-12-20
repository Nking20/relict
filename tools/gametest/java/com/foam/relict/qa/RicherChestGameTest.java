package com.foam.relict.qa;

import com.foam.relict.historical.CraftmineGear;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_v91_test")
@PrefixGameTestTemplate(false)
public final class RicherChestGameTest {
    @GameTest(template="survival_update")
    public static void ordinaryChestsHaveSuppliesAndGrandChestsHaveRareGear(GameTestHelper test) {
        var level=test.getLevel();
        var registries=level.getServer().reloadableRegistries();
        var params=new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN,Vec3.ZERO)
                .create(LootContextParamSets.CHEST);
        for(String name:List.of("classic_jungle_temple","exploration_canopy","exploration_hillside","exploration_mining_shelter",
                "exploration_watchroom_route","exploration_watchroom_supplies","exploration_woodland","exploration_wreck",
                "foresters_cabin","heritage_site","historic_landmark","human_hamlet","human_manor","human_mining_house",
                "love_dungeon","old_desert_temple","old_dungeon","old_house_supplies","old_mineshaft","old_stronghold_corridor",
                "old_stronghold_crossing","old_stronghold_library","old_village_blacksmith","potato_colosseum","potato_island",
                "potato_mineshaft","potato_statue_cache","potato_village","ruined_portatol","shadow_lodge","statue_cache",
                "stone_farm_supplies","trail_camp","trail_miner","trail_pasture","woodland_farm_supplies")){
            var table=registries.getLootTable(key(name));
            test.assertTrue(table!=LootTable.EMPTY,"Valid loot table: "+name);
            for(long seed=1;seed<=16;seed++){
                test.assertTrue(table.getRandomItems(params,seed).stream().mapToInt(ItemStack::getCount).sum()>=5,
                        "Ordinary chest has useful quantity: "+name);
            }
        }
        var gear=List.of(CraftmineGear.WIND_WAND.get(),CraftmineGear.DISPLACEMENT_WAND.get(),CraftmineGear.BOOTS.get());
        for(String name:List.of("historic_landmark","potato_colosseum")){
            var table=registries.getLootTable(key(name));
            int[] found=new int[gear.size()];
            int samples=4096;
            for(long seed=1;seed<=samples;seed++){
                var loot=table.getRandomItems(params,seed);
                int rareCount=0;
                for(var stack:loot){
                    test.assertTrue(!stack.is(CraftmineGear.FIRE_WAND.get()),"Wildfire retains its exclusive weapon");
                    int index=gear.indexOf(stack.getItem());
                    if(index>=0){found[index]++;rareCount+=stack.getCount();}
                }
                test.assertTrue(rareCount<=1,"A grand chest rolls at most one alternate rare weapon or boots");
                test.assertTrue(loot.stream().mapToInt(ItemStack::getCount).sum()>=17,"Grand chest has substantial loot");
            }
            for(int count:found)test.assertTrue(count>samples*.01&&count<samples*.035,"Each alternate gear item stays near 2 percent: "+count);
            System.out.println("Alternate grand chest gear "+name+": "+java.util.Arrays.toString(found)+" / "+samples);
        }
        test.succeed();
    }

    private static ResourceKey<LootTable> key(String name){
        return ResourceKey.create(Registries.LOOT_TABLE,ResourceLocation.fromNamespaceAndPath("relict","chests/"+name));
    }
}
