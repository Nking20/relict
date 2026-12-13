package com.foam.relict.qa;

import com.foam.relict.april.AprilContent;
import com.foam.relict.april.DiamondChicken;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.prim.ClassicGearBlock;
import com.foam.relict.prim.PrimContent;
import com.foam.relict.registry.ModEntities;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class PrimFixGameTest {
    @GameTest(batch = "prim_fix_loot", templateNamespace = "minecraft", template = "igloo/top")
    public static void pinkLootAndTrophySubjects(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        var wither = AprilContent.PINK_WITHER.get().create(level);
        var sword = new ItemStack(Items.DIAMOND_SWORD);
        sword.enchant(level.holderLookup(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), 3);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        var lootParams = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, wither)
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player))
                .withParameter(LootContextParams.ORIGIN, wither.position())
                .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                .withParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player)
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                .create(LootContextParamSets.ENTITY);
        var loot = level.getServer().reloadableRegistries().getLootTable(wither.getLootTable());
        for (long seed = 1; seed <= 64; seed++) {
            var drops = loot.getRandomItems(lootParams, seed);
            test.assertTrue(drops.size() == 1 && drops.getFirst().is(Items.SUGAR)
                    && drops.getFirst().getCount() == 1, "Looting III yields one sugar and cannot create a nether star");
        }

        int count = 0;
        for (var type : BuiltInRegistries.ENTITY_TYPE) {
            var id = EntityType.getKey(type);
            if (!id.getNamespace().equals("relict")) continue;
            var entity = type.create(level);
            boolean expected = entity instanceof Mob && type != PrimContent.HEROBRINE.get()
                    && !(entity instanceof com.foam.relict.potato.PotatoMobs.Batato
                    || entity instanceof com.foam.relict.potato.PotatoMobs.PotatoZombie
                    || entity instanceof com.foam.relict.potato.PotatoMobs.Toxifin
                    || entity instanceof com.foam.relict.potato.PotatoMobs.Plaguewhale
                    || entity instanceof com.foam.relict.earth.SkeletonWolf
                    || entity instanceof com.foam.relict.earth.MelonGolem);
            test.assertTrue(type.is(MobTrophy.SUBJECTS) == expected, "Explicit trophy eligibility for " + id);
            if (expected) count++;
        }
        test.assertTrue(count == 26, "The trophy whitelist contains 26 subjects, including the classic squid");
        test.succeed();
    }

    @GameTest(batch = "prim_fix_chicken", templateNamespace = "minecraft", template = "igloo/top")
    public static void chickenProduction(GameTestHelper test) {
        var level = test.getLevel();
        Vec3 position = Vec3.atCenterOf(test.absolutePos(new BlockPos(4, 12, 4)));
        int diamonds = 0, lapis = 0, explosions = 0;
        // Exercise the actual laying branch at 1,000 deterministic seeds with
        // a saved timer due this tick, without adding the test animals to the world.
        for (int seed = 0; seed < 1000; seed++) {
            var chicken = chicken(test, position, 1);
            chicken.getRandom().setSeed((seed + 1L) * 138721L);
            var drops = new ArrayList<ItemEntity>();
            chicken.captureDrops(drops);
            chicken.aiStep();
            if (chicken.isRemoved()) {
                explosions++;
                test.assertTrue(drops.isEmpty(), "Explosions replace the mineral drop");
            } else {
                test.assertTrue(drops.size() == 1 && drops.getFirst().getItem().getCount() == 1,
                        "One mineral is produced per due timer");
                var item = drops.getFirst().getItem();
                if (item.is(Items.DIAMOND)) diamonds++;
                else if (item.is(Items.LAPIS_LAZULI)) lapis++;
                else test.fail("Diamond chicken produced an unexpected item");
            }
        }
        test.assertTrue(explosions >= 28 && explosions <= 76 && Math.abs(diamonds - lapis) < 90,
                "Mineral/explosion distribution: " + diamonds + "/" + lapis + "/" + explosions);
        System.out.println("PRIM QA diamond chicken diamond/lapis/explosion: " + diamonds + "/" + lapis + "/" + explosions);

        var first = chicken(test, position, 3);
        var second = chicken(test, position.add(3, 0, 0), 6);
        first.aiStep();
        second.aiStep();
        var loaded = chicken(test, position, 1);
        loaded.readAdditionalSaveData(first.saveWithoutId(new CompoundTag()));
        test.assertTrue(timer(loaded) == 2 && timer(second) == 5, "Two chickens persist independent clocks");
        var captured = new ArrayList<ItemEntity>();
        loaded.captureDrops(captured);
        loaded.aiStep();
        test.assertTrue(captured.isEmpty() && timer(loaded) == 1, "Reload did not produce early");
        loaded.aiStep();
        if (!loaded.isRemoved()) {
            int interval = timer(loaded);
            test.assertTrue(captured.size() == 1 && interval >= 6000 && interval < 12000, "Reset interval is saved with the drop");
            loaded.readAdditionalSaveData(loaded.saveWithoutId(new CompoundTag()));
            loaded.aiStep();
            test.assertTrue(captured.size() == 1 && timer(loaded) == interval - 1, "Reload did not duplicate the mineral");
        }
        test.assertTrue(!first.isFood(new ItemStack(Items.WHEAT_SEEDS))
                && ModEntities.OLD_CHICKEN.get().create(level).isFood(new ItemStack(Items.WHEAT_SEEDS)),
                "Diamond breeding guard is local to the diamond variant");
        var vanilla = EntityType.CHICKEN.create(level);
        vanilla.setNoAi(true);
        vanilla.setPos(position);
        vanilla.eggTime = 1;
        var eggs = new ArrayList<ItemEntity>();
        vanilla.captureDrops(eggs);
        vanilla.aiStep();
        test.assertTrue(eggs.size() == 1 && eggs.getFirst().getItem().is(Items.EGG), "Vanilla chicken lays a normal egg");

        var longRun = chicken(test, position, 11999);
        longRun.setNoGravity(true);
        var longRunDrops = new ArrayList<ItemEntity>();
        longRun.captureDrops(longRunDrops);
        for (int tick = 0; tick < 11998; tick++) longRun.aiStep();
        test.assertTrue(longRunDrops.isEmpty() && !longRun.isRemoved() && timer(longRun) == 1,
                "The maximum saved production interval survives an accelerated countdown");
        longRun.aiStep();
        test.assertTrue(longRun.isRemoved() ? longRunDrops.isEmpty()
                        : longRunDrops.size() == 1 && timer(longRun) >= 6000,
                "Exactly one production event occurs at the end of the countdown");
        test.succeed();
    }

    private static DiamondChicken chicken(GameTestHelper test, Vec3 position, int time) {
        var chicken = AprilContent.DIAMOND_CHICKEN.get().create(test.getLevel());
        var tag = chicken.saveWithoutId(new CompoundTag());
        tag.putInt("MineralTime", time);
        chicken.readAdditionalSaveData(tag);
        chicken.setPos(position);
        chicken.setNoAi(true);
        return chicken;
    }

    private static int timer(DiamondChicken chicken) {
        return chicken.saveWithoutId(new CompoundTag()).getInt("MineralTime");
    }

    @GameTest(batch = "prim_fix_mounts", templateNamespace = "minecraft", template = "igloo/top")
    public static void boatAndLegacyGear(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        var center = test.absolutePos(new BlockPos(4, 10, 4));
        for (BlockPos fluid : BlockPos.betweenClosed(center.offset(-1, -6, -1), center.offset(1, 0, 1))) {
            level.setBlockAndUpdate(fluid, Blocks.WATER.defaultBlockState());
        }
        var boat = AprilContent.OBSIDIAN_BOAT.get().create(level);
        boat.setPos(Vec3.atCenterOf(center));
        level.addFreshEntity(boat);
        test.assertTrue(player.startRiding(boat) && boat.getFirstPassenger() == player, "The player can board the obsidian boat");
        double height = boat.getY();
        for (int step = 0; step < 24; step++) boat.move(MoverType.SELF, Vec3.ZERO);
        test.assertTrue(boat.getY() < height - 1.8 && boat.getFirstPassenger() == player, "The occupied boat descends in deep water");
        player.stopRiding();
        test.assertTrue(!player.isPassenger() && boat.getPassengers().isEmpty(), "Vanilla dismount removes the passenger");
        var lava = center.east(4);
        level.setBlockAndUpdate(lava, Blocks.LAVA.defaultBlockState());
        boat.setPos(Vec3.atCenterOf(lava));
        test.assertTrue(boat.fireImmune() && !boat.hurt(level.damageSources().lava(), 4), "Lava cannot damage the hull");
        // A freshly joined server player is still under vanilla's spawn protection.
        // Use an ordinary living passenger to test damage apart from that protection.
        var passenger = EntityType.PIG.create(level);
        passenger.setPos(Vec3.atCenterOf(lava));
        test.assertTrue(passenger.startRiding(boat, true), "A living passenger can reboard");
        float health = passenger.getHealth();
        passenger.hurt(level.damageSources().lava(), 4);
        test.assertTrue(passenger.getHealth() < health, "The hull's fire immunity does not protect its passenger");
        passenger.stopRiding();
        var restored = AprilContent.OBSIDIAN_BOAT.get().create(level);
        restored.load(boat.saveWithoutId(new CompoundTag()));
        test.assertTrue(restored.getDropItem() == AprilContent.BOAT_ITEM.get() && restored.position().distanceToSqr(boat.position()) < 0.001,
                "Boat type, item and location survive the save round trip");
        boat.discard();

        var oldState = new CompoundTag();
        oldState.putString("Name", "relict:classic_gear");
        var facingOnly = new CompoundTag();
        facingOnly.putString("facing", "east");
        oldState.put("Properties", facingOnly);
        var state = NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), oldState);
        test.assertTrue(state.is(PrimContent.GEAR.get()) && state.getValue(ClassicGearBlock.FACING) == Direction.EAST,
                "Old facing-only gear states deserialize");
        var pos = center.east(7);
        level.setBlockAndUpdate(pos.west(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, state);
        level.setBlockAndUpdate(pos.north(), Blocks.STONE.defaultBlockState());
        state = level.getBlockState(pos);
        var south = state.getBlock().getStateDefinition().getProperty("south");
        test.assertTrue(Boolean.TRUE.equals(state.getValue(south)), "A second horizontal support activates the second gear face");
        level.removeBlock(pos.north(), false);
        test.assertTrue(level.getBlockState(pos).is(PrimContent.GEAR.get()), "Removing the extra support preserves the primary gear");
        level.removeBlock(pos.west(), false);
        test.assertTrue(level.isEmptyBlock(pos), "Removing the primary support drops the gear");
        test.succeed();
    }
}
