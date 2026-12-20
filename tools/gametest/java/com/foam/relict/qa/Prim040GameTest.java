package com.foam.relict.qa;

import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.potato.MegaSpud;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.world.OldWorldBiomeSource;
import com.foam.relict.world.OldWorldChunkGenerator;
import com.foam.relict.world.PotatoRegion;
import com.foam.relict.world.PotatoRegionStructure;
import com.foam.relict.world.PotatoIslandBlocks;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class Prim040GameTest {
    private static final int LIMIT = PotatoRegion.SPACING * 2;
    private static final List<String> SITES = List.of("potato_village", "potato_mineshaft", "ruined_portatol", "potato_colosseum");
    private static final List<String> REGIONAL_BIOMES = List.of("potato_fields", "potato_arboretum", "potato_corruption",
            "potato_hash", "potato_wasteland");

    private Prim040GameTest() {}

    @GameTest(batch = "relict_potato_regions", templateNamespace = "minecraft", template = "igloo/top")
    public static void groundedRegionsAcrossSeeds(GameTestHelper test) {
        var level = test.getLevel();
        var registries = level.registryAccess();
        var biomeRegistry = registries.registryOrThrow(Registries.BIOME);
        var structureRegistry = registries.registryOrThrow(Registries.STRUCTURE);
        var sets = registries.registryOrThrow(Registries.STRUCTURE_SET);
        var regionalBiomes = REGIONAL_BIOMES.stream()
                .<Holder<Biome>>map(name -> biomeRegistry.getHolder(PotatoAdventure.id(name)).orElseThrow()).toList();
        List<Holder<Biome>> normal = List.of("old_ocean", "old_plains", "old_desert", "old_mountains",
                        "old_forest", "old_birch_forest", "old_snowy_plains", "old_river", "rainforest", "classic_jungle").stream()
                .<Holder<Biome>>map(name -> biomeRegistry.getHolder(PotatoAdventure.id(name)).orElseThrow()).toList();
        var noise = registries.registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolder(PotatoAdventure.id("old_world")).orElseThrow();
        test.assertTrue(sets.get(PotatoAdventure.id("potato_islands")) == null
                && structureRegistry.get(PotatoAdventure.id("potato_island")) == null, "Floating islands disabled");
        int[] totals = new int[SITES.size()];
        for (long seed : new long[] {0, 1030, 20261112, 70966941, -6101731113L, 2077315184321L}) {
            long started = System.nanoTime();
            var generator = new OldWorldChunkGenerator(new OldWorldBiomeSource(normal, 3, regionalBiomes), noise);
            generator.bindSeed(seed);
            var region = new PotatoRegion(seed);
            var state = RandomState.create(noise.value(), registries.lookupOrThrow(Registries.NOISE), seed);
            var placementState = generator.createState(registries.lookupOrThrow(Registries.STRUCTURE_SET), state, seed);
            var height = LevelHeightAccessor.create(0, 256);
            int[] counts = new int[REGIONAL_BIOMES.size()];
            var centers = new java.util.ArrayList<BlockPos>();
            int minArea = Integer.MAX_VALUE, maxArea = 0;
            for (int startX = -LIMIT; startX < LIMIT; startX += PotatoRegion.SPACING) {
                for (int startZ = -LIMIT; startZ < LIMIT; startZ += PotatoRegion.SPACING) {
                    int mask = 0, area = 0, sumX = 0, sumZ = 0;
                    for (int x = startX + 16; x < startX + PotatoRegion.SPACING; x += 32) {
                        for (int z = startZ + 16; z < startZ + PotatoRegion.SPACING; z += 32) {
                            var sample = region.sample(x + 2, z + 2);
                            if (sample.kind() == null) continue;
                            int kind = sample.kind().ordinal();
                            if ((mask & 1 << kind) == 0) {
                                test.assertTrue(generator.getBiomeSource().getNoiseBiome(x >> 2, 16, z >> 2, state.sampler())
                                        .equals(regionalBiomes.get(kind)), "Biome source agrees with the regional planner");
                            }
                            counts[kind]++;
                            mask |= 1 << kind;
                            area += 1024;
                            sumX += x;
                            sumZ += z;
                        }
                    }
                    test.assertTrue(mask == 31, "Each region includes all five biomes on seed " + seed);
                    minArea = Math.min(minArea, area);
                    maxArea = Math.max(maxArea, area);
                    centers.add(new BlockPos(sumX / (area / 1024), 0, sumZ / (area / 1024)));
                }
            }
            int[] sites = new int[SITES.size()];
            for (int index = 0; index < SITES.size(); index++) {
                var id = PotatoAdventure.id(SITES.get(index));
                var structure = structureRegistry.get(id);
                var placement = (RandomSpreadStructurePlacement) sets.get(id).placement();
                int step = placement.spacing();
                int start = Math.floorDiv(-LIMIT / 16, step) * step;
                for (int x = start; x < LIMIT / 16; x += step) {
                    for (int z = start; z < LIMIT / 16; z += step) {
                        var chunk = placement.getPotentialStructureChunk(seed, x, z);
                        if (Math.abs(chunk.getMiddleBlockX()) >= LIMIT || Math.abs(chunk.getMiddleBlockZ()) >= LIMIT) continue;
                        if (!placement.isStructureChunk(placementState, chunk.x, chunk.z)) continue;
                        var context = new Structure.GenerationContext(registries, generator, generator.getBiomeSource(),
                                state, level.getStructureManager(), seed, chunk, height, structure.biomes()::contains);
                        var stub = structure.findValidGenerationPoint(context);
                        if (stub.isEmpty()) continue;
                        var site = (PotatoRegionStructure.Site) stub.orElseThrow().getPiecesBuilder().build().pieces().getFirst();
                        var center = site.center();
                        test.assertTrue(center.getY() >= 65 && center.getY() < 128, "Site starts on ground at " + center);
                        sites[index]++;
                    }
                }
                totals[index] += sites[index];
            }
            test.assertTrue(sites[3] > 0, "Colosseums on seed " + seed);
            test.assertTrue(!PotatoRegion.contains(generator.getBiomeSource().getNoiseBiome(0, 16, 0, state.sampler())),
                    "Spawn remains in classic terrain");
            verifyUnderground(test, generator, state, region, height, biomeRegistry, seed);
            double minDistance = Double.POSITIVE_INFINITY;
            for (int i = 0; i < centers.size(); i++) for (int j = 0; j < i; j++) {
                minDistance = Math.min(minDistance, Math.sqrt(centers.get(i).distSqr(centers.get(j))));
            }
            test.assertTrue(minDistance >= 2300, "Nearest regional centers stay several thousand blocks apart");
            System.out.printf("Relict region seed=%d regions=16 sampledAreaRange=%d..%d minCenterGap=%.0f biomeCells=%s sites=%s sampleAndPlanMs=%.2f%n",
                    seed, minArea, maxArea, minDistance, Arrays.toString(counts), Arrays.toString(sites), (System.nanoTime() - started) / 1e6);
        }
        for (int index = 0; index < totals.length; index++) {
            test.assertTrue(totals[index] > 0, "Natural placements for " + SITES.get(index));
        }
        test.succeed();
    }

    private static void verifyUnderground(GameTestHelper test, OldWorldChunkGenerator generator, RandomState state,
                                          PotatoRegion region, LevelHeightAccessor height,
                                          net.minecraft.core.Registry<Biome> biomes, long seed) {
        int mask = 0;
        for (int x = -2400; x < -800 && mask != 31; x += 64) {
            for (int z = -2400; z < -800 && mask != 31; z += 64) {
                var sample = region.sample(x + 8, z + 8);
                if (sample.kind() == null || sample.land() < 0.98) continue;
                int bit = 1 << sample.kind().ordinal();
                if ((mask & bit) != 0) continue;
                var chunk = new ProtoChunk(new ChunkPos(x >> 4, z >> 4), UpgradeData.EMPTY, height, biomes, null);
                generator.fillFromNoise(null, state, null, chunk).join();
                generator.buildSurface(null, null, state, chunk);
                int before = countPotone(chunk);
                generator.applyLegacyCaves(chunk, null, seed);
                test.assertTrue(before > 1000 && countPotone(chunk) > 1000,
                        "Subsurface Potone survives carving on " + sample.kind() + " seed " + seed);
                test.assertTrue(chunk.getBlockState(new BlockPos(x + 8, 0, z + 8)).is(Blocks.BEDROCK),
                        "Regional stone preserves bedrock");
                mask |= bit;
            }
        }
        test.assertTrue(mask == 31, "Sampled actual chunks from all five biomes on seed " + seed);
        var ordinary = new ProtoChunk(new ChunkPos(0, 0), UpgradeData.EMPTY, height, biomes, null);
        generator.fillFromNoise(null, state, null, ordinary).join();
        generator.buildSurface(null, null, state, ordinary);
        test.assertTrue(countPotone(ordinary) == 0, "No Potone at ordinary old-world spawn");
    }

    private static int countPotone(ProtoChunk chunk) {
        int count = 0;
        var position = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) for (int y = 1; y <= 48; y++) {
            if (chunk.getBlockState(position.set(chunk.getPos().getMinBlockX() + x, y,
                    chunk.getPos().getMinBlockZ() + z)).is(PotatoIslandBlocks.POTONE.get())) count++;
        }
        return count;
    }

    @GameTest(batch = "relict_classic_wall", templateNamespace = "minecraft", template = "igloo/top")
    public static void coordinateWallsUseClassicObsidian(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(com.foam.relict.world.OldWorldKeys.OLD_WORLD);
        test.assertTrue(level.getBlockState(new BlockPos(0, 8, 112)).is(ClassicExpansion.OBSIDIAN.get()),
                "New coordinate wall chunk contains the old world obsidian");
        test.assertTrue(!level.getBlockState(new BlockPos(1, 8, 112)).is(ClassicExpansion.OBSIDIAN.get()),
                "Classic obsidian placement stays on the axis");
        test.succeed();
    }

    @GameTest(batch = "prim040_spud", templateNamespace = "minecraft", template = "igloo/top", timeoutTicks = 380)
    public static void defeatAllTenWaves(GameTestHelper test) {
        var level = test.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        var origin = test.absolutePos(BlockPos.ZERO).atY(105);
        var center = new ChunkPos(origin);
        for (int x = center.x - 2; x <= center.x + 2; x++) {
            for (int z = center.z - 2; z <= center.z + 2; z++) level.setChunkForced(x, z, true);
        }
        for (var pos : BlockPos.betweenClosed(origin.offset(-31, -2, -31), origin.offset(31, -2, 31))) {
            level.setBlock(pos, Blocks.OBSIDIAN.defaultBlockState(), 2);
        }
        for (var pos : BlockPos.betweenClosed(origin.offset(-11, -4, -11), origin.offset(11, -2, 11))) {
            level.setBlock(pos, Blocks.WATER.defaultBlockState(), 2);
        }
        var boss = PotatoAdventure.MEGA_SPUD.get().create(level);
        boss.bindArena(origin);
        boss.moveTo(Vec3.atBottomCenterOf(origin), 0, 0);
        test.assertTrue(level.addFreshEntity(boss) && boss.stage() == 0 && boss.getHealth() == 1024
                && !boss.shielded() && boss.getSize() == 10, "Initial Mega Spud attributes and stage");
        var player = test.makeMockServerPlayerInLevel();
        player.teleportTo(level, origin.getX() - 8.0, origin.getY() + 2.0, origin.getZ() + 0.5,
                java.util.Set.of(), 0, 0);
        player.setGameMode(GameType.CREATIVE);
        boss.setTarget(null);
        test.runAtTickTime(50, () -> checkStage(test, boss, player, 1));
    }

    private static void checkStage(GameTestHelper test, MegaSpud boss, ServerPlayer player, int expected) {
        var level = test.getLevel();
        var damage = level.damageSources().playerAttack(player);
        if (expected == 11) {
            // This fixture owns no published arena anchor. Read it back as an unbound boss for the reward check.
            var tag = new CompoundTag();
            boss.addAdditionalSaveData(tag);
            tag.remove("Arena");
            var end = PotatoAdventure.MEGA_SPUD.get().create(level);
            end.readAdditionalSaveData(tag);
            end.moveTo(boss.getX(), boss.getY(), boss.getZ(), 0, 0);
            boss.discard();
            test.assertTrue(level.addFreshEntity(end) && end.hurt(damage, 100000) && end.isDeadOrDying(), "Mega Spud dies after stage 10");
            for (var item : List.of(PotatoAdventure.STAFF.get(), PotatoAdventure.MEDAL.get())) {
                test.assertTrue(level.getEntitiesOfClass(ItemEntity.class, end.getBoundingBox().inflate(5),
                        drop -> drop.getItem().is(item)).size() == 1, "Exactly one finisher reward " + item);
            }
            var center = new ChunkPos(player.blockPosition().east(8));
            for (int x = center.x - 2; x <= center.x + 2; x++) {
                for (int z = center.z - 2; z <= center.z + 2; z++) level.setChunkForced(x, z, false);
            }
            test.succeed();
            return;
        }
        boss.invulnerableTime = 0;
        float threshold = boss.nextThreshold();
        test.assertTrue(boss.hurt(damage, 100000) && boss.stage() == expected
                && boss.getHealth() < threshold && boss.getHealth() >= Math.nextDown(threshold)
                && boss.getSize() == Math.max(1, 10 - expected), "One hit reaches exactly stage " + expected);
        var wave = boss.summons();
        test.assertTrue(boss.shielded() && wave.size() == expected, "Stage " + expected + " spawns exactly " + expected + ", got " + wave.size());
        String classicType = switch (expected) {
            case 1 -> "old_chicken"; case 4 -> "classic_spider"; case 5 -> "old_skeleton";
            case 7 -> "old_zombie_pigman"; case 10 -> "giant"; default -> "";
        };
        if (!classicType.isEmpty()) test.assertTrue(net.minecraft.world.entity.EntityType.getKey(MegaSpud.summonedType(expected))
                .equals(PotatoAdventure.id(classicType)), "Use the existing Old World mob for wave " + expected);
        for (var id : wave) {
            var entity = level.getEntity(id);
            if (expected == 5) {
                var hand = ((net.minecraft.world.entity.Mob) entity).getMainHandItem();
                test.assertTrue(hand.isEmpty() || hand.is(net.minecraft.world.item.Items.BOW),
                        "Summoned old skeleton has a valid classic loadout");
            }
            test.assertTrue(entity != null && entity.getType() == MegaSpud.summonedType(expected), "Correct summon type in stage " + expected);
        }
        System.out.printf("PRIM040 wave stage=%d type=%s count=%d threshold=%.2f size=%d shield=%s%n",
                expected, net.minecraft.world.entity.EntityType.getKey(MegaSpud.summonedType(expected)), wave.size(),
                threshold, boss.getSize(), boss.shielded());
        test.assertTrue(!boss.hurt(damage, 100000), "Shield blocks damage in stage " + expected);
        var persisted = new CompoundTag();
        boss.addAdditionalSaveData(persisted);
        var restored = PotatoAdventure.MEGA_SPUD.get().create(level);
        restored.readAdditionalSaveData(persisted);
        test.assertTrue(restored.stage() == expected && restored.getSize() == boss.getSize() && restored.shielded()
                && restored.summons().equals(wave), "Stage size, shield and UUIDs survive save");
        for (var id : wave) {
            var entity = level.getEntity(id);
            if (expected == 1) entity.discard();
            else if (expected == 10) {
                test.assertTrue(entity.hurt(damage, 3000), "Player defeats the summoned Giant");
                test.assertTrue(!level.getEntitiesOfClass(ItemEntity.class, entity.getBoundingBox().inflate(2),
                        drop -> drop.getItem().is(com.foam.relict.registry.ModItems.POISONOUS_POTATO.get())).isEmpty(),
                        "A lootless historical summon drops a poisonous potato when defeated by the player");
            } else entity.hurt(level.damageSources().generic(), 3000);
        }
        if (expected == 1) {
            // Missing entities retain a short load grace; the final cleanup takes effect once the arena is active.
            var cleanup = new CompoundTag();
            boss.addAdditionalSaveData(cleanup);
            test.assertTrue(cleanup.getList("Summons", 10).size() == expected, "Unloaded wave remains remembered");
        }
        test.runAfterDelay(expected == 1 ? 200 : 5, () -> {
            test.assertTrue(!boss.shielded() && boss.summons().isEmpty(), "Shield clears after defeated or absent wave " + expected);
            checkStage(test, boss, player, expected + 1);
        });
    }
}
