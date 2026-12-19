package com.foam.relict.qa;

import com.foam.relict.entity.ClassicMobs;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.world.OldWorldKeys;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_survival_test")
@PrefixGameTestTemplate(false)
public final class LegacyExtrasGameTest {
    @GameTest(template = "survival_update")
    public static void retiredPotionCauldronsBecomeVanilla(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var pos = test.absolutePos(new BlockPos(0, 170, 130));
        for (var name : java.util.List.of("slowness_cauldron", "weakness_cauldron")) {
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putString("Name", "relict:" + name);
            var properties = new net.minecraft.nbt.CompoundTag();
            properties.putString("level", "2");
            tag.put("Properties", properties);
            var state = net.minecraft.nbt.NbtUtils.readBlockState(BuiltInRegistries.BLOCK.asLookup(), tag);
            test.assertTrue(state.is(Blocks.CAULDRON), "The old potion cauldron palette loads as an empty vanilla cauldron");
        }
        level.setBlockAndUpdate(pos, Blocks.CAULDRON.defaultBlockState());
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, PotionContents.createItemStack(Items.POTION, Potions.SLOWNESS));
        use(level, pos, player);
        test.assertTrue(level.getBlockState(pos).is(Blocks.CAULDRON) && player.getMainHandItem().is(Items.POTION),
                "Vanilla cauldrons leave slowness potions alone");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void clayStaysBelowWater(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var at = test.absolutePos(new BlockPos(0, 170, 200));
        var sand = BuiltInRegistries.BLOCK.get(id("sand")).defaultBlockState();
        var clay = BuiltInRegistries.BLOCK.get(id("classic_clay"));
        for (var floor : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, -1, 4))) {
            level.setBlock(floor, sand, 2);
            level.setBlock(floor.above(), floor.getX() <= at.getX() ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        var feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("old_river_clay"));
        test.assertTrue(feature.place(level, level.getChunkSource().getGenerator(), RandomSource.create(91), at),
                "The local clay deposit can generate on a submerged sand bed");
        test.assertTrue(level.getBlockState(at.below()).is(clay) && level.getBlockState(at.east().below()).is(sand.getBlock()),
                "The river deposit does not replace neighbouring dry sand");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void windHornSeparatesHostiles(GameTestHelper test) {
        var level = test.getLevel();
        var chunk = new net.minecraft.world.level.ChunkPos(test.absolutePos(BlockPos.ZERO));
        var at = new BlockPos(chunk.getMiddleBlockX(), test.absolutePos(new BlockPos(0, 200, 0)).getY(), chunk.getMiddleBlockZ());
        boolean forced = level.setChunkForced(chunk.x, chunk.z, true);
        for (var pos : BlockPos.betweenClosed(at.offset(-5, -1, -3), at.offset(5, 2, 3))) {
            level.setBlock(pos, pos.getY() < at.getY() ? Blocks.STONE.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var zombie = new Zombie(EntityType.ZOMBIE, level) {
            @Override protected boolean shouldDespawnInPeaceful() { return false; }
        };
        zombie.moveTo(at.east(2), 0, 0);
        zombie.setNoAi(true);
        zombie.setNoGravity(true);
        zombie.setPersistenceRequired();
        var cow = EntityType.COW.create(level);
        cow.moveTo(at.west(2), 0, 0);
        cow.setNoAi(true);
        cow.setNoGravity(true);
        test.assertTrue(level.addFreshEntity(zombie) && level.addFreshEntity(cow), "Both mobs are added to the level");
        test.runAfterDelay(5, () -> {
            player.moveTo(at, 0, 0);
            var nearby = level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(5));
            test.assertTrue(nearby.contains(zombie), "Test zombie is visible to the nearby-mob query: "
                    + nearby + ", distance=" + player.distanceTo(zombie) + ", alive=" + zombie.isAlive());
            var horn = BuiltInRegistries.ITEM.get(id("wind_horn"));
            var stack = new ItemStack(horn);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack);
            horn.use(level, player, InteractionHand.MAIN_HAND);
            test.assertTrue(zombie.getDeltaMovement().x > 0 && zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN)
                            && !cow.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                    "Hostile movement " + zombie.getDeltaMovement() + ", affected "
                            + zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) + ", line of sight " + player.hasLineOfSight(zombie));
            test.assertTrue(stack.getDamageValue() == 1 && player.getCooldowns().isOnCooldown(horn),
                    "The horn uses durability and starts a cooldown");
            for (int i = 0; i < 79; i++) player.getCooldowns().tick();
            test.assertTrue(player.getCooldowns().isOnCooldown(horn), "Horn is still cooling down at 79 ticks");
            horn.use(level, player, InteractionHand.MAIN_HAND);
            test.assertTrue(stack.getDamageValue() == 1, "Blocked use does not spend durability");
            player.getCooldowns().tick();
            test.assertTrue(!player.getCooldowns().isOnCooldown(horn), "Horn cooldown expires at 80 ticks");
            horn.use(level, player, InteractionHand.MAIN_HAND);
            test.assertTrue(stack.getDamageValue() == 2, "The horn can be used again at 80 ticks");
            zombie.discard();
            cow.discard();
            if (forced) level.setChunkForced(chunk.x, chunk.z, false);
            test.succeed();
        });
    }

    @GameTest(batch = "classic_animal_hazards", template = "survival_update", timeoutTicks = 45)
    public static void classicCowFleesWithoutRunningIntoHazards(GameTestHelper test) {
        var level = test.getLevel();
        var sample = test.absolutePos(new BlockPos(0, 168, 0));
        var chunk = new ChunkPos(sample);
        var base = new BlockPos(chunk.getMiddleBlockX(), sample.getY(), chunk.getMiddleBlockZ());
        var hazards = List.of(Blocks.AIR, Blocks.FIRE, Blocks.WATER, Blocks.STONE);
        var cows = new ArrayList<ClassicMobs.Cow>();
        for (int lane = 0; lane < hazards.size(); lane++) {
            var hazard = hazards.get(lane);
            var origin = base.above(lane * 14);
            for (var floor : BlockPos.betweenClosed(origin.offset(-5, -1, -5), origin.offset(7, -1, 5))) {
                boolean cliff = hazard == Blocks.AIR && floor.getX() > origin.getX();
                boolean barrier = floor.getX() == origin.getX() + 1;
                var block = cliff ? Blocks.AIR : barrier && hazard == Blocks.WATER ? Blocks.WATER
                        : barrier && hazard == Blocks.FIRE ? Blocks.NETHERRACK : Blocks.STONE;
                if (barrier && hazard == Blocks.WATER) level.setBlock(floor.below(), Blocks.STONE.defaultBlockState(), 2);
                level.setBlock(floor, block.defaultBlockState(), 2);
                if (barrier && hazard == Blocks.FIRE) level.setBlock(floor.above(), Blocks.FIRE.defaultBlockState(), 2);
            }
            var cow = ModEntities.OLD_COW.get().create(level);
            cow.moveTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5, -90, 0);
            cow.getRandom().setSeed(17);
            test.assertTrue(level.addFreshEntity(cow), "The classic cow joins the level");
            var attacker = test.makeMockPlayer(GameType.CREATIVE);
            attacker.moveTo(origin.getX() - 1.5, origin.getY(), origin.getZ() + 0.5, 0, 0);
            cow.setLastHurtByMob(attacker);
            cows.add(cow);
        }
        test.onEachTick(() -> {
            for (int lane = 0; lane < 3; lane++) {
                var cow = cows.get(lane);
                test.assertTrue(cow.getX() < base.getX() + 1 && cow.getY() >= base.getY() + lane * 14 - 0.1
                                && !cow.isOnFire() && !cow.isInWater(),
                        "A panicked cow avoids " + hazards.get(lane) + " at " + cow.position());
            }
        });
        test.runAfterDelay(18, () -> {
            for (var cow : cows) {
                test.assertTrue(cow.tickCount >= 16, "Each fixture cow ticks long enough to flee: " + cow.tickCount);
            }
            var control = cows.getLast();
            test.assertTrue(control.getX() > base.getX() + 1.5,
                    "The control cow still flees along safe ground: start x=" + base.getX() + ", pos=" + control.position()
                            + ", attacker=" + control.getLastHurtByMob() + ", goals="
                            + control.goalSelector.getAvailableGoals().stream().filter(goal -> goal.isRunning())
                                    .map(goal -> goal.getGoal().getClass().getSimpleName()).toList());
            cows.forEach(Mob::discard);
            test.succeed();
        });
    }

    @GameTest(template = "survival_update", timeoutTicks = 145)
    public static void oldLandMobsSurfaceInDeepWater(GameTestHelper test) {
        var level = test.getLevel();
        var absolute = test.absolutePos(new BlockPos(0, 215, 64));
        var chunk = new net.minecraft.world.level.ChunkPos(absolute);
        var base = new BlockPos(chunk.getMiddleBlockX(), absolute.getY(), chunk.getMiddleBlockZ());
        boolean forced = level.setChunkForced(chunk.x, chunk.z, true);
        for (var pos : BlockPos.betweenClosed(base.offset(-4, -1, -4), base.offset(4, 8, 4))) {
            int y = pos.getY() - base.getY();
            boolean wall = y == -1 || Math.abs(pos.getX() - base.getX()) == 4 || Math.abs(pos.getZ() - base.getZ()) == 4;
            level.setBlock(pos, wall ? Blocks.GLASS.defaultBlockState()
                    : y < 6 ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
        }
        var animals = java.util.List.of(com.foam.relict.registry.ModEntities.OLD_COW.get().create(level),
                com.foam.relict.registry.ModEntities.OLD_PIG.get().create(level),
                com.foam.relict.historical.HistoricalContent.HUMAN.get().create(level));
        for (int index = 0; index < animals.size(); index++) {
            var animal = animals.get(index);
            animal.moveTo(base.offset((index - 1) * 2, 0, 0), 0, 0);
            animal.setPersistenceRequired();
            test.assertTrue(level.addFreshEntity(animal), "Swimming fixture spawns each historical mob");
        }
        test.runAfterDelay(110, () -> {
            for (var animal : animals) {
                test.assertTrue(animal.isAlive() && animal.getEyeY() > base.getY() + 5.7,
                        animal.getType() + " reaches the surface of a six-block pool (eye y=" + animal.getEyeY() + ")");
                animal.discard();
            }
            if (forced) level.setChunkForced(chunk.x, chunk.z, false);
            test.succeed();
        });
    }

    @GameTest(template = "survival_update")
    public static void dungeonCameraAndMineableGlow(GameTestHelper test) {
        var level = test.getLevel();
        test.assertTrue(level.getRecipeManager().byKey(id("pe_camera")).isEmpty(), "PE camera is no longer craftable");
        var pos = test.absolutePos(new BlockPos(0, 175, 0));
        var glow = com.foam.relict.historical.HistoricalContent.GLOWING_OBSIDIAN.get();
        var state = glow.defaultBlockState();
        var pickaxe = Items.DIAMOND_PICKAXE.getDefaultInstance();
        var drops = net.minecraft.world.level.block.Block.getDrops(state, level, pos, null, null, pickaxe);
        test.assertTrue(drops.size() == 1 && drops.getFirst().is(glow.asItem()), "Normal mining returns the luminous block");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void oldBiomeSourcesGainLeaflessGroves(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, level.registryAccess());
        var encoded = net.minecraft.world.level.biome.BiomeSource.CODEC.encodeStart(ops, source)
                .getOrThrow().getAsJsonObject();
        encoded.remove("leafless_birch");
        var decoded = net.minecraft.world.level.biome.BiomeSource.CODEC.parse(ops, encoded).getOrThrow();
        test.assertTrue(decoded.possibleBiomes().stream().anyMatch(biome -> biome.is(id("leafless_birch_forest")))
                && decoded.possibleBiomes().stream().anyMatch(biome -> biome.is(id("old_birch_forest"))),
                "Existing old-world biome-source data still resolves both birch forests");
        test.succeed();
    }

    private static void use(Level level, BlockPos pos, Player player) {
        level.getBlockState(pos).useItemOn(player.getMainHandItem(), level, player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("relict", path);
    }
}
