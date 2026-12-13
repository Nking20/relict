package com.foam.relict.qa;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.HistoricalMobs;
import com.foam.relict.history.History020Mobs;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.registry.ModItems;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class HumanSaveGameTest {
    @GameTest(templateNamespace = "minecraft", template = "igloo/top")
    public static void humanSave(GameTestHelper test) {
        var level = test.getLevel();
        var classic = new CompoundTag();
        classic.putString("id", "relict:human");
        classic.putFloat("ClassicHeading", 0.75F);
        classic.putFloat("ClassicTurning", 0.02F);
        var restored = EntityType.create(classic, level).orElseThrow();
        test.assertTrue(restored instanceof HistoricalMobs.WobblySteve, "Original human ID loads Wobbly Steve");
        var resaved = restored.saveWithoutId(new CompoundTag());
        test.assertTrue(resaved.getFloat("ClassicHeading") == 0.75F && resaved.getFloat("ClassicTurning") == 0.02F,
                "Wobbly heading and turn inertia persist");

        var transitional = new CompoundTag();
        transitional.putString("id", "relict:human");
        transitional.putInt("HumanProfile", 3);
        var npc = EntityType.create(transitional, level).orElseThrow();
        test.assertTrue(npc instanceof HistoricalMobs.Human human && human.profile() == 3
                && npc.getType() == HistoricalContent.HUMAN_NPC.get(), "Transitional human NBT loads as the independent NPC");
        var npcTag = new CompoundTag();
        test.assertTrue(npc.save(npcTag) && npcTag.getString("id").equals("relict:human_npc"), "NPC now saves with its permanent ID");
        var retired = ResourceLocation.fromNamespaceAndPath("relict", "monster");
        test.assertTrue(History020Mobs.LOW_HEAD_STEVE.get().create(level) != null
                && !BuiltInRegistries.ENTITY_TYPE.keySet().contains(retired)
                && BuiltInRegistries.ENTITY_TYPE.get(retired) == ModEntities.OLD_ZOMBIE.get(), "Only Black-Faced Steve stays; old Monster ID has a migration alias");
        test.succeed();
    }

    @GameTest(templateNamespace = "minecraft", template = "igloo/top", timeoutTicks = 180)
    public static void humanSupplies(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(new BlockPos(3, 10, 3));
        for (var pos : BlockPos.betweenClosed(at.offset(-3, -1, -3), at.offset(3, -1, 3)))
            level.setBlock(pos, Blocks.STONE.defaultBlockState(), 3);
        var human = HistoricalContent.HUMAN_NPC.get().create(level);
        human.moveTo(at.getX() + .5, at.getY(), at.getZ() + .5, 0, 0);
        human.settle(at, true, RandomSource.create(81));
        var sword = new ItemStack(ModItems.IRON_SWORD.get());
        human.setItemSlot(EquipmentSlot.MAINHAND, sword.copy());
        int packed = portions(human);
        test.assertTrue(packed >= 10 && packed <= 32, "New NPC carries 10–32 food");
        human.setHealth(6);
        level.addFreshEntity(human);
        test.runAfterDelay(140, () -> {
            int leftover = portions(human);
            test.assertTrue(human.getHealth() >= 13 && human.getHealth() <= 20 && packed - leftover >= 2
                    && packed - leftover <= 5,
                    "NPC eats real portions and heals, health=" + human.getHealth() + ", leftover=" + leftover + "/" + packed);
            int equipped = 0;
            for (var slot : EquipmentSlot.values()) if (!human.getItemBySlot(slot).isEmpty()) equipped++;
            human.setHealth(0);
            human.die(level.damageSources().generic());
            var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(human.blockPosition()).inflate(2));
            int food = 0, gear = 0;
            for (var entity : drops) {
                var item = entity.getItem();
                if (item.is(ModItems.BAKED_POTATO.get()) || item.is(ModItems.CARROT.get()) || item.is(Items.BREAD))
                    food += item.getCount();
                else gear += item.getCount();
            }
            test.assertTrue(food == leftover && gear == equipped+2 && drops.stream().anyMatch(e -> e.getItem().is(sword.getItem())),
                    "Death drops all gear, two spare tools and only remaining food");
            test.succeed();
        });
    }

    private static int portions(HistoricalMobs.Human human) {
        var tag=human.saveWithoutId(new CompoundTag());
        return Arrays.stream(tag.getIntArray("HumanFood")).sum()+(tag.contains("HumanMeal")?1:0);
    }
}
