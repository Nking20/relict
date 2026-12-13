package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.HistoricalMobs;
import com.foam.relict.historical.NetherReactorBlock;
import com.foam.relict.historical.NetherReactorBlock.ReactorEntity;
import com.foam.relict.historical.Wildfire;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_survival_test")
@PrefixGameTestTemplate(false)
public final class ReactorGameTest {
    @GameTest(template = "survival_update")
    public static void wildfireRewards(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(0, 75, 0));
        for (var floor : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, -1, 2))) {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        }
        var wildfire = HistoricalContent.WILDFIRE.get().create(level);
        test.assertTrue(wildfire.getDefaultLootTable().equals(net.minecraft.world.entity.EntityType.BLAZE.getDefaultLootTable()),
                "The normal blaze loot table supplies blaze rods");
        wildfire.moveTo(pos.getX()+.5, pos.getY(), pos.getZ()+.5, 0, 0);
        level.addFreshEntity(wildfire);
        var player = test.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        test.assertTrue(wildfire.hurt(level.damageSources().playerAttack(player), 1000), "Player can defeat Wildfire");
        test.assertTrue(level.getBlockEntity(pos) instanceof ChestBlockEntity, "Defeating Wildfire creates a prize chest");
        var chest = (ChestBlockEntity)level.getBlockEntity(pos);
        var wildfireTrophy = chest.getItem(11).get(AprilContent.TROPHY_DATA.get());
        var pigmanTrophy = chest.getItem(12).get(AprilContent.TROPHY_DATA.get());
        test.assertTrue(wildfireTrophy != null && wildfireTrophy.subject().getPath().equals("wildfire")
                        && pigmanTrophy != null && pigmanTrophy.subject().getPath().equals("old_zombie_pigman"),
                "The two trophies carry their entity IDs and grade data");
        test.assertTrue(chest.getItem(13).is(HistoricalContent.OLD_QUARTZ.get())
                        && chest.getItem(14).is(HistoricalContent.OLD_SOUL_SAND.get().asItem())
                        && chest.getItem(15).is(HistoricalContent.RUBY.get()), "Chest has its three material rewards");
        wildfire.die(level.damageSources().playerAttack(player));
        int chestCount = 0;
        for (var spot : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 0, 2))) {
            if (level.getBlockEntity(spot) instanceof ChestBlockEntity) chestCount++;
        }
        test.assertTrue(chestCount == 1, "A repeated death cannot create a second chest");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void reactorTimelineAndBoss(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(0, 40, 0));
        var area = new AABB(pos).inflate(9, 3, 9);
        for (var floor : BlockPos.betweenClosed(pos.offset(-8, -2, -8), pos.offset(8, -2, 8))) {
            level.setBlockAndUpdate(floor, Blocks.STONE.defaultBlockState());
        }
        level.setBlockAndUpdate(pos, HistoricalContent.REACTOR.get().defaultBlockState().setValue(NetherReactorBlock.PHASE, 1));
        var reactor = (ReactorEntity) level.getBlockEntity(pos);
        load(reactor, level, 2, 600, true);
        var migrated = reactor.saveWithoutMetadata(level.registryAccess());
        test.assertTrue(migrated.getInt("Progress") == 1200 && migrated.getBoolean("WildfireSpawned"),
                "Old 90-second timelines keep their phase and the boss spawn flag");

        tickAt(reactor, level, pos, 6 * 20, false);
        test.assertTrue(hasPigmen(level, area), "The reactor spawns a pigman wave in the first six seconds");
        tickAt(reactor, level, pos, 60 * 20 - 20, false);
        var upper = new AABB(pos.above(24)).inflate(4);
        test.assertTrue(level.getEntitiesOfClass(Wildfire.class, upper).isEmpty(), "Wildfire is absent before 60 seconds");
        tickAt(reactor, level, pos, 60 * 20, false);
        var bosses = level.getEntitiesOfClass(Wildfire.class, upper);
        test.assertTrue(bosses.size() == 1 && bosses.getFirst().getMaxHealth() == 100
                && bosses.getFirst().getHealth() == 100, "One 100 HP Wildfire appears at 60 seconds");
        tickAt(reactor, level, pos, 61 * 20, true);
        test.assertTrue(level.getEntitiesOfClass(Wildfire.class, upper).size() == 1, "Wildfire is not spawned twice");

        clearPigmen(level, area);
        tickAt(reactor, level, pos, 174 * 20, true);
        test.assertTrue(hasPigmen(level, area), "The reactor still spawns enemies late in its run");
        clearPigmen(level, area);
        tickAt(reactor, level, pos, 180 * 20 - 20, true);
        test.assertTrue(level.getBlockState(pos).getValue(NetherReactorBlock.PHASE) == 1, "The reactor stays active past 179 seconds");
        tickAt(reactor, level, pos, 180 * 20, true);
        test.assertTrue(hasPigmen(level, area) && level.getBlockState(pos).getValue(NetherReactorBlock.PHASE) == 2,
                "The reactor spawns its last wave and ends at 180 seconds");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void reactorDropsAndPigmanTargets(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(0, 56, 0));
        level.setBlockAndUpdate(pos, HistoricalContent.REACTOR.get().defaultBlockState().setValue(NetherReactorBlock.PHASE, 1));
        var reactor = (ReactorEntity) level.getBlockEntity(pos);
        tickAt(reactor, level, pos, 40 * 20, false);
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(9, 3, 9));
        test.assertTrue(drops.size() == 15 && drops.stream().allMatch(drop ->
                        BuiltInRegistries.ITEM.getKey(drop.getItem().getItem()).getNamespace().equals("relict")),
                "The first reactor loot wave emits 15 historical item stacks");
        var neutral = HistoricalContent.LIVING_PIGMAN.get().create(level);
        var hostile = HistoricalContent.PIGMAN.get().create(level);
        test.assertTrue(!huntsTargets(neutral) && huntsTargets(hostile),
                "Living pigmen only retaliate, while zombie pigmen still seek attack targets");
        test.succeed();
    }

    private static boolean huntsTargets(Mob mob) {
        return mob.targetSelector.getAvailableGoals().stream()
                .anyMatch(goal -> goal.getGoal() instanceof NearestAttackableTargetGoal<?>);
    }

    private static void load(ReactorEntity reactor, ServerLevel level, int version, int progress, boolean boss) {
        var tag = new CompoundTag();
        tag.putInt("TimelineVersion", version);
        tag.putInt("Progress", progress);
        tag.putBoolean("WildfireSpawned", boss);
        reactor.loadCustomOnly(tag, level.registryAccess());
    }

    private static void tickAt(ReactorEntity reactor, ServerLevel level, BlockPos pos, int tick, boolean boss) {
        load(reactor, level, 3, tick - 1, boss);
        ReactorEntity.tick(level, pos, level.getBlockState(pos), reactor);
    }

    private static boolean pigman(Mob mob) {
        return mob instanceof HistoricalMobs.LivingPigman || mob instanceof HistoricalMobs.Pigman;
    }

    private static boolean hasPigmen(ServerLevel level, AABB area) {
        return !level.getEntitiesOfClass(Mob.class, area, ReactorGameTest::pigman).isEmpty();
    }

    private static void clearPigmen(ServerLevel level, AABB area) {
        level.getEntitiesOfClass(Mob.class, area, ReactorGameTest::pigman).forEach(Mob::discard);
    }
}
