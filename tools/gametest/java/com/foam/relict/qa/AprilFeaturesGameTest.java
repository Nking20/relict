package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.history.BurntOutTorch;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyBlock;
import com.foam.relict.april.MobTrophyBlockEntity;
import com.foam.relict.world.OldWorldKeys;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class AprilFeaturesGameTest {
    @GameTest(batch = "april_mobs", templateNamespace = "minecraft", template = "igloo/top")
    public static void mobsAndBoat(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        var wither = AprilContent.PINK_WITHER.get().create(level);
        test.assertTrue(wither.heads() == 1 && wither.isInvertedHealAndHarm(), "Pink wither starts with one head and is undead");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SUGAR, 4));
        wither.interact(player, InteractionHand.MAIN_HAND);
        wither.interact(player, InteractionHand.MAIN_HAND);
        wither.interact(player, InteractionHand.MAIN_HAND);
        test.assertTrue(wither.heads() == 3 && player.getMainHandItem().getCount() == 2, "Growth spends exactly two sugar");
        var restored = AprilContent.PINK_WITHER.get().create(level);
        restored.readAdditionalSaveData(wither.saveWithoutId(new CompoundTag()));
        test.assertTrue(restored.heads() == 3, "Head count survives NBT");

        var spawnPos = test.absolutePos(new BlockPos(4, 2, 4));
        level.setBlockAndUpdate(spawnPos.below(), Blocks.PINK_WOOL.defaultBlockState());
        level.setBlockAndUpdate(spawnPos, Blocks.POTTED_POPPY.defaultBlockState());
        var rose = new BlockHitResult(Vec3.atCenterOf(spawnPos), Direction.UP, spawnPos, false);
        var ritual = new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, spawnPos, rose);
        NeoForge.EVENT_BUS.post(ritual);
        test.assertTrue(ritual.isCanceled() && level.isEmptyBlock(spawnPos) && level.isEmptyBlock(spawnPos.below()),
                "Explicit flower-pot ritual consumes the pattern once");

        var chicken = AprilContent.DIAMOND_CHICKEN.get().create(level);
        test.assertTrue(!chicken.isFood(new ItemStack(Items.WHEAT_SEEDS)), "Diamond chicken cannot breed for diamonds");
        var savedChicken = chicken.saveWithoutId(new CompoundTag());
        savedChicken.putInt("MineralTime", 3500);
        chicken.readAdditionalSaveData(savedChicken);
        test.assertTrue(chicken.saveWithoutId(new CompoundTag()).getInt("MineralTime") == 3500, "Mineral clock survives saving");

        var golem = AprilContent.LOVE_GOLEM.get().create(level);
        golem.setTarget(player);
        test.assertTrue(golem.getMaxHealth() == 100 && golem.getTarget() == null && !golem.canAttack(player),
                "Love golem remains passive with 100 HP");
        var boat = AprilContent.OBSIDIAN_BOAT.get().create(level);
        var water = test.absolutePos(new BlockPos(4, 8, 4));
        level.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        level.setBlockAndUpdate(water.below(), Blocks.WATER.defaultBlockState());
        boat.setPos(water.getX() + .5, water.getY() + .5, water.getZ() + .5);
        var height = boat.getY();
        boat.move(MoverType.SELF, Vec3.ZERO);
        test.assertTrue(boat.getY() < height, "Boat sinks in open water: " + boat.getY() + " < " + height);
        test.assertTrue(boat.fireImmune() && boat.getDropItem() == AprilContent.BOAT_ITEM.get(),
                "Obsidian boat resists fire and has its own drop");
        test.succeed();
    }

    @GameTest(batch = "burnt_out_torch", templateNamespace = "minecraft", template = "igloo/top")
    public static void torchLifecycle(GameTestHelper test) {
        var level = test.getLevel();
        var relative = new BlockPos(3, 2, 3);
        var pos = test.absolutePos(relative);
        level.setBlockAndUpdate(pos.west(), Blocks.STONE.defaultBlockState());
        var burnt = TechnicalRelics.BURNT_TORCH.get().defaultBlockState().setValue(BurntOutTorch.FACING, Direction.EAST);
        var lit = Blocks.WALL_TORCH.defaultBlockState()
                .setValue(net.minecraft.world.level.block.WallTorchBlock.FACING, Direction.EAST);
        level.setBlockAndUpdate(pos, burnt);
        test.assertTrue(burnt.getLightEmission() == 0 && TechnicalRelics.rewardPool().contains(TechnicalRelics.BURNT_TORCH_ITEM.get()),
                "The burnt-out torch emits no light and belongs to the technical relic pool");
        var player = test.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        var lighter = new ItemStack(Items.FLINT_AND_STEEL);
        player.setItemInHand(InteractionHand.MAIN_HAND, lighter);
        burnt.useItemOn(lighter, level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.EAST, pos, false));
        test.assertTrue(level.getBlockState(pos).equals(lit) && lighter.getDamageValue() == 1,
                "One re-light preserves facing and costs one durability");
        level.removeBlock(pos.west(), false);
        test.assertTrue(level.isEmptyBlock(pos), "A historical wall torch drops with its support");
        test.assertItemEntityCountIs(Items.TORCH, relative, 1.5, 1);
        // Exercise vanilla's actual wire update path with the mixin installed.
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.REDSTONE_WIRE.defaultBlockState());
        level.setBlockAndUpdate(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
        test.assertTrue(level.getBlockState(pos).getValue(net.minecraft.world.level.block.RedStoneWireBlock.POWER) == 15,
                "Vanilla wire still updates normally");
        test.succeed();
    }

    @GameTest(batch = "april_trophy", templateNamespace = "minecraft", template = "igloo/top")
    public static void trophyDataAndDrops(GameTestHelper test) {
        var level = test.getLevel();
        var old = level.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var player = test.makeMockServerPlayerInLevel();
        var subject = AprilContent.id("diamond_chicken");
        int[] counts = new int[5];
        int shiny = 0, total = 0;
        var random = RandomSource.create(2025);
        for (int i = 0; i < 200000; i++) {
            var drop = MobTrophy.Data.roll(subject, random);
            if (drop == null) continue;
            total++;
            counts[drop.grade().ordinal()]++;
            if (drop.shiny()) shiny++;
        }
        test.assertTrue(Math.abs(total / 200000.0 - 0.10) < 0.003, "10% base drop probability");
        test.assertTrue(Math.abs(shiny / (double) total - 0.01) < 0.003, "1% shiny among trophies");
        int[] weights = {100, 50, 25, 5, 1};
        for (int i = 0; i < weights.length; i++) {
            double probability = weights[i] / 181.0;
            double tolerance = 5 * Math.sqrt(probability * (1 - probability) / total);
            test.assertTrue(Math.abs(counts[i] / (double) total - probability) < tolerance, "Weighted grade " + i);
        }

        var mob = AprilContent.DIAMOND_CHICKEN.get().create(old);
        long seed = 0;
        while (RandomSource.create(seed).nextInt(10) != 0) seed++;
        var drops = new ArrayList<ItemEntity>();
        mob.getRandom().setSeed(seed);
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(mob, old.damageSources().generic(), drops, false));
        test.assertTrue(drops.isEmpty(), "Natural death does not drop a trophy");
        var modern = EntityType.CHICKEN.create(old);
        modern.getRandom().setSeed(seed);
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(modern, old.damageSources().playerAttack(player), drops, true));
        test.assertTrue(drops.isEmpty(), "A vanilla chicken is not a trophy subject");
        mob.getRandom().setSeed(seed);
        NeoForge.EVENT_BUS.post(new LivingDropsEvent(mob, old.damageSources().playerAttack(player), drops, true));
        test.assertTrue(drops.size() == 1 && drops.getFirst().getItem().get(AprilContent.TROPHY_DATA.get()).subject().equals(subject),
                "Whitelisted player kill yields one trophy with its registered subject");

        var data = new MobTrophy.Data(subject, MobTrophy.Grade.NETHERITE, true);
        var stack = AprilContent.TROPHY_ITEM.get().getDefaultInstance();
        stack.set(AprilContent.TROPHY_DATA.get(), data);
        var copy = ItemStack.parse(level.registryAccess(), stack.save(level.registryAccess())).orElseThrow();
        test.assertTrue(ItemStack.isSameItemSameComponents(stack, copy) && stack.hasFoil(), "Item serialization preserves shiny grade");
        copy.set(AprilContent.TROPHY_DATA.get(), new MobTrophy.Data(subject, MobTrophy.Grade.GOLD, true));
        test.assertTrue(!ItemStack.isSameItemSameComponents(stack, copy), "Different grades do not stack");
        var pos = test.absolutePos(new BlockPos(3, 3, 3));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        var hit = new BlockHitResult(Vec3.atCenterOf(pos.below()).add(0, .5, 0), Direction.UP, pos.below(), false);
        var place = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit);
        test.assertTrue(AprilContent.TROPHY_ITEM.get().place(place).consumesAction(), "Trophy places as a normal block item");
        var trophy = (MobTrophyBlockEntity) level.getBlockEntity(pos);
        test.assertTrue(data.equals(trophy.data()) && trophy.getBlockState().getValue(MobTrophyBlock.GRADE) == data.grade(),
                "Placement transfers the component and applies the material grade");
        var clone = new MobTrophyBlockEntity(pos, trophy.getBlockState());
        clone.loadWithComponents(trophy.getUpdateTag(level.registryAccess()), level.registryAccess());
        test.assertTrue(data.equals(clone.data()), "Update tag preserves the trophy on the client");
        var blockDrops = Block.getDrops(trophy.getBlockState(), level, pos, trophy);
        test.assertTrue(blockDrops.size() == 1 && data.equals(blockDrops.getFirst().get(AprilContent.TROPHY_DATA.get())),
                "Breaking the block preserves all trophy data");
        test.succeed();
    }
}
