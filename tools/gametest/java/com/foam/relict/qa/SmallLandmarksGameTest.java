package com.foam.relict.qa;

import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.april.AprilContent;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.april.MobTrophyMenu;
import com.foam.relict.registry.ModItems;
import com.foam.relict.restoration.RestorationContent;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.BetaContent;
import com.foam.relict.world.OldWorldKeys;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.structures.BuriedTreasurePieces.BuriedTreasurePiece;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_landmarks_test")
@PrefixGameTestTemplate(false)
public final class SmallLandmarksGameTest {
    private static final ResourceLocation LANDMARKS = id("old_small_landmarks");

    @GameTest(template = "survival_update")
    public static void survivalTrophyJournal(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var subject = id("old_cow");
        var trophy = AprilContent.TROPHY_ITEM.get();
        try {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (var data : List.of(new MobTrophy.Data(subject, MobTrophy.Grade.DIAMOND, false),
                    new MobTrophy.Data(subject, MobTrophy.Grade.STONE, true))) {
                var stack = MobTrophy.stack(data);
                player.setItemInHand(hand, stack);
                trophy.inventoryTick(stack, level, player, 0, true);
            }
            var held = MobTrophy.stack(new MobTrophy.Data(id("mine_sprite"), MobTrophy.Grade.GRASS, false));
            player.setItemInHand(hand, held);
            player.setShiftKeyDown(true);
            trophy.use(level, player, hand);
            var menu = (MobTrophyMenu) player.containerMenu;
            int index = menu.subjects().indexOf(subject);
            test.assertTrue(menu.readOnly() && menu.collected() == 2 && menu.best(index) == 4 && menu.bestShiny(index) == 2,
                    "The highest overall and shiny grades survive removing the original trophy");
            test.assertTrue(menu.clickMenuButton(player, MobTrophyMenu.SUBJECT_START + index)
                    && menu.data().subject().equals(subject) && !menu.clickMenuButton(player, MobTrophyMenu.APPLY)
                    && !menu.clickMenuButton(player, MobTrophyMenu.TOGGLE_SHINY) && !menu.clickMenuButton(player, 4)
                    && MobTrophy.displayData(held).subject().equals(id("mine_sprite")), "Survival browsing cannot edit items");
            player.closeContainer();
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            var editor = new MobTrophyMenu(3, player.getInventory(), hand);
            test.assertTrue(!editor.readOnly() && editor.clickMenuButton(player, 2)
                    && editor.clickMenuButton(player, MobTrophyMenu.APPLY)
                    && MobTrophy.displayData(held).grade() == MobTrophy.Grade.GOLD, "Creative editor still works");
        } finally {
            level.getServer().getPlayerList().remove(player);
        }
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void naturalTrailSites(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var center = surveyCenter(old, id("old_plains"));
        int pastures = 0, camps = 0;
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) {
            var chunk = old.getChunk(center.x + x, center.z + z);
            BlockPos camp = null, mine = null;
            for (var pos : List.copyOf(chunk.getBlockEntitiesPos())) {
                if (!(old.getBlockEntity(pos) instanceof RestorationContent.AlphaChestEntity chest)
                        || chest.getLootTable() == null) continue;
                var key = chest.getLootTable().location();
                if (key.equals(id("chests/trail_pasture"))) pastures++;
                if (key.equals(id("chests/trail_camp"))) camp = pos;
                if (key.equals(id("chests/trail_miner"))) mine = pos;
            }
            test.assertTrue((mine == null) == (camp == null), "No orphan camp or cache in " + chunk.getPos());
            if (camp == null) continue;
            test.assertTrue(camp.getY() - mine.getY() >= 8 && camp.getY() - mine.getY() <= 40
                    && Math.abs(camp.getX() - mine.getX()) + Math.abs(camp.getZ() - mine.getZ()) == 1,
                    "The miner cache is under the marked campsite");
            boolean exposedCoal = false;
            for (var direction : Direction.Plane.HORIZONTAL)
                exposedCoal |= old.getBlockState(mine.relative(direction).below()).is(ModBlocks.COAL_ORE.get());
            test.assertTrue(exposedCoal, "The mine shelter has a reachable single coal seam beside the cache");
            camps++;
        }
        System.out.printf("Relict trails: seed=%d center=%s chunks=121 pastures=%d camps=%d%n", old.getSeed(), center, pastures, camps);
        test.assertTrue(camps > 0 && pastures > 0, "Both trail types appear in naturally generated chunks");
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 150)
    public static void caveWaterStaysSealed(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var config = old.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("old_trail_sites"));
        var center = new BlockPos(-344, 80, -344);
        setPadBiome(old, center, "old_plains");
        for (var at : BlockPos.betweenClosed(center.offset(-7, -40, -7), center.offset(7, 20, 7))) {
            var block = at.getY() >= 80 || at.getY() == 48 || at.getY() >= 50 && at.getY() < 54
                    ? Blocks.AIR : ModBlocks.STONE.get();
            old.setBlock(at, block.defaultBlockState(), 2);
        }
        int seed = 0;
        while (RandomSource.create(seed).nextInt(10) < 8) seed++;
        var generator = old.getChunkSource().getGenerator();
        test.assertTrue(!config.place(old, generator, RandomSource.create(seed), center), "No water through a thin floor");
        for (var at : BlockPos.betweenClosed(center.offset(-7, -32, -7), center.offset(7, -32, 7))) {
            old.setBlock(at, ModBlocks.STONE.get().defaultBlockState(), 2);
        }
        test.assertTrue(config.place(old, generator, RandomSource.create(seed), center), "A sealed cave floor accepts a pool");
        int water = 0, clay = 0;
        for (var at : BlockPos.betweenClosed(center.offset(-7, -31, -7), center.offset(7, -31, 7))) {
            if (old.getBlockState(at).is(Blocks.WATER)) {
                water++;
                if (old.getBlockState(at.below()).is(Blocks.CLAY)) clay++;
            }
        }
        test.assertTrue(water == 3 && clay == 1, "Three source blocks stay sealed, with one harvestable clay block below");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void trailSupplies(GameTestHelper test) {
        var level = test.getLevel();
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN,
                        test.absolutePos(BlockPos.ZERO).getCenter())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        boolean gear = false, trophy = false;
        for (String name : List.of("pasture", "camp", "miner")) {
            var table = level.getServer().reloadableRegistries().getLootTable(
                    net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE, id("chests/trail_" + name)));
            for (int i = 1; i <= 64; i++) {
                var items = table.getRandomItems(params, i);
                if (name.equals("pasture")) test.assertTrue(items.stream().anyMatch(s -> s.is(ModItems.WHEAT.get()))
                        && items.stream().anyMatch(s -> s.is(ModItems.WHEAT_SEEDS.get())), "Feed and seeds");
                if (name.equals("camp")) test.assertTrue(items.stream().noneMatch(s -> s.is(Items.PAPER))
                        && items.stream().anyMatch(s -> s.is(Items.LADDER)), "Ladders without notes");
                if (name.equals("miner")) {
                    gear |= items.stream().anyMatch(s -> s.getOrDefault(
                            net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false));
                    trophy |= items.stream().anyMatch(s -> MobTrophy.displayData(s) != null
                            && MobTrophy.displayData(s).subject().equals(id("mine_sprite")));
                }
            }
        }
        test.assertTrue(gear && trophy, "The keepsake and mine sprite can both be found");
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 150)
    public static void layoutsUseTheRightSurface(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var generator = old.getChunkSource().getGenerator();
        var feature = old.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(LANDMARKS);
        var center = new BlockPos(-72, 207, -72);
        setPadBiome(old, center, "old_plains");
        var sizes = new HashSet<Integer>();
        for (int seed : List.of(1, 4096)) {
            resetPad(old, center, ModBlocks.GRASS_BLOCK.get().defaultBlockState());
            test.assertTrue(feature.place(old, generator, RandomSource.create(seed), center), "Supported grass accepts a landmark");
            int count = 0;
            for (var at : BlockPos.betweenClosed(center.offset(-2, 0, -2), center.offset(2, 1, 2))) {
                var state = old.getBlockState(at);
                if (state.isAir()) continue;
                test.assertTrue(state.is(ModBlocks.COBBLESTONE.get()) || state.is(ModBlocks.MOSSY_COBBLESTONE.get()),
                        "Grass landmarks use Relict stone only");
                test.assertTrue(!old.isEmptyBlock(at.below()), "Raised stone is supported");
                count++;
            }
            sizes.add(count);
        }
        test.assertTrue(sizes.equals(Set.of(4, 6)), "Both the cairn and the short wall place");

        resetPad(old, center, ModBlocks.SAND.get().defaultBlockState());
        test.assertTrue(feature.place(old, generator, RandomSource.create(4096), center), "Sand accepts a sandstone foundation");
        test.assertTrue(old.getBlockState(center).is(ClassicExpansion.SANDSTONE_SLAB.get()), "The foundation uses Relict sandstone");

        resetPad(old, center, ModBlocks.GRASS_BLOCK.get().defaultBlockState());
        old.setBlock(center, Blocks.CHEST.defaultBlockState(), 2);
        primeSurface(old, center);
        test.assertTrue(!feature.place(old, generator, RandomSource.create(81), center) && old.getBlockState(center).is(Blocks.CHEST),
                "A blocked site is left intact");

        var nearWall = new BlockPos(-8, 207, -8);
        resetPad(old, nearWall, ModBlocks.GRASS_BLOCK.get().defaultBlockState());
        test.assertTrue(!feature.place(old, generator, RandomSource.create(1), nearWall), "Landmarks avoid the coordinate wall");
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 150)
    public static void snowMarkerAndDesertArchAdaptToTerrain(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var generator = old.getChunkSource().getGenerator();
        var feature = old.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(LANDMARKS);
        var edge = new BlockPos(-112, 207, -112);
        var snowCenter = edge.offset(2, 0, 2);
        setPadBiome(old, snowCenter, "old_snowy_plains");
        resetPad(old, snowCenter, ModBlocks.GRASS_BLOCK.get().defaultBlockState());
        var thinSnow = BetaContent.SNOW.get().defaultBlockState().setValue(SnowLayerBlock.LAYERS, 2);
        for (var at : BlockPos.betweenClosed(edge, edge.offset(4, 0, 4))) old.setBlock(at, thinSnow, 2);
        primeSurface(old, snowCenter);

        test.assertTrue(feature.place(old, generator, RandomSource.create(1), edge.above()),
                "A snowy origin on a chunk corner finds a site in the same chunk");
        test.assertTrue(old.getBlockState(snowCenter).is(ModBlocks.MOSSY_COBBLESTONE.get())
                        && old.getBlockState(snowCenter.above()).is(ClassicExpansion.SPRUCE_LOG.get())
                        && old.getBlockState(snowCenter.offset(2, 0, 2)).equals(thinSnow),
                "The spruce marker uses a solid base and clips only the snow in its footprint");

        var dune = new BlockPos(-152, 207, -152);
        var sand = ModBlocks.SAND.get().defaultBlockState();
        setPadBiome(old, dune, "old_desert");
        resetPad(old, dune, sand);
        var layoutRandom = RandomSource.create(1);
        test.assertTrue(layoutRandom.nextBoolean(), "The fixed seed selects the arch");
        var axis = Direction.Plane.HORIZONTAL.getRandomDirection(layoutRandom);
        var highSide = dune.relative(axis);
        old.setBlock(highSide, sand, 2);
        old.setBlock(highSide.above(), sand, 2);
        primeSurface(old, dune);

        test.assertTrue(feature.place(old, generator, RandomSource.create(1), dune),
                "A two-block dune shoulder still accepts a broken arch");
        var arch = old.getBlockState(dune.above(2));
        var upperPier = old.getBlockState(highSide.above(3));
        var upperGround = old.getBlockState(highSide.above());
        test.assertTrue(arch.is(ClassicExpansion.SANDSTONE_SLAB.get())
                        && upperPier.is(ClassicExpansion.SANDSTONE_SLAB.get()) && upperGround.equals(sand),
                "The arch follows the slope and keeps the dune surface: " + List.of(arch, upperPier, upperGround));
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 150)
    public static void snowMarkerCanPointTowardAnExistingRuin(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var feature = old.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(LANDMARKS);
        var center = new BlockPos(-184, 207, -184);
        setPadBiome(old, center, "old_snowy_plains");
        resetPad(old, center, ModBlocks.GRASS_BLOCK.get().defaultBlockState());
        var chunk = old.getChunkAt(center);
        var cellar = old.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id("tutorial_trapdoor_cellar"));
        var ruin = center.east(5).below(5);
        var start = new StructureStart(cellar, chunk.getPos(), 0, new PiecesContainer(List.of(new BuriedTreasurePiece(ruin))));
        chunk.setStartForStructure(cellar, start);
        chunk.addReferenceForStructure(cellar, chunk.getPos().toLong());

        long seed = 0;
        while (RandomSource.create(seed).nextInt(3) != 0) seed++;
        test.assertTrue(feature.place(old, old.getChunkSource().getGenerator(), RandomSource.create(seed), center),
                "The landmark can be placed outside a known buried ruin's footprint");
        var arrow = old.getBlockState(center.east().above());
        test.assertTrue(arrow.is(ClassicExpansion.SPRUCE_LOG.get())
                        && arrow.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.X,
                "The horizontal marker points toward the actual recorded structure to the east");
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void landmarksAppearInNaturallyDecoratedChunks(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        for (boolean snow : new boolean[] {true, false}) {
            var biome = id(snow ? "old_snowy_plains" : "old_desert");
            var center = surveyCenter(old, biome);
            test.assertTrue(center != null, "The seed has an inland survey site for " + biome);
            int decorated = 0;
            for (int x = center.x - 3; x <= center.x + 3; x++) {
                for (int z = center.z - 3; z <= center.z + 3; z++) {
                    if (hasLandmark(old, new ChunkPos(x, z), biome, snow)) decorated++;
                }
            }
            System.out.printf("Relict landmark survey seed=%d biome=%s center=%s chunks=49 marked=%d%n",
                    old.getSeed(), biome, center, decorated);
            test.assertTrue(decorated > 0, "Naturally decorated chunks contain the new " + biome + " landmark");
        }
        test.succeed();
    }

    private static ChunkPos surveyCenter(ServerLevel level, ResourceLocation expected) {
        var chunks = level.getChunkSource();
        var generator = chunks.getGenerator();
        var state = chunks.randomState();
        var offsets = new int[] {-3, 0, 3};
        ChunkPos best = null;
        int bestScore = 0;
        for (int x = -160; x <= 160; x += 8) {
            for (int z = -160; z <= 160; z += 8) {
                if (x >= 0 && z >= 0 || Math.max(Math.abs(x), Math.abs(z)) < 40) continue;
                var candidate = new ChunkPos(x, z);
                if (!generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(candidate.getMiddleBlockX()), 16,
                        QuartPos.fromBlock(candidate.getMiddleBlockZ()), state.sampler()).is(expected)) continue;
                int score = 0;
                for (int dx : offsets) {
                    for (int dz : offsets) {
                        int blockX = candidate.getMiddleBlockX() + dx * 16;
                        int blockZ = candidate.getMiddleBlockZ() + dz * 16;
                        if (generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(blockX), 16,
                                QuartPos.fromBlock(blockZ), state.sampler()).is(expected)
                                && generator.getBaseHeight(blockX, blockZ, Heightmap.Types.OCEAN_FLOOR_WG, level, state)
                                        >= generator.getSeaLevel()) score++;
                    }
                }
                if (score == 9) return candidate;
                if (score > bestScore) {
                    best = candidate;
                    bestScore = score;
                }
            }
        }
        return best;
    }

    private static boolean hasLandmark(ServerLevel level, ChunkPos position, ResourceLocation biome, boolean snow) {
        var chunk = level.getChunk(position.x, position.z);
        var target = snow ? ClassicExpansion.SPRUCE_LOG.get() : ClassicExpansion.SANDSTONE_SLAB.get();
        for (int x = 1; x < 15; x++) {
            for (int z = 1; z < 15; z++) {
                int height = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                var top = position.getWorldPosition().offset(x, height, z);
                for (int depth = 0; depth < 5; depth++) {
                    var at = top.below(depth);
                    var state = chunk.getBlockState(at);
                    if (!state.is(target) || !level.getBiome(at).is(biome)) continue;
                    if (snow && state.getValue(RotatedPillarBlock.AXIS).isHorizontal()) return true;
                    if (!snow && chunk.getBlockState(at.below()).isAir()
                            && Direction.Plane.HORIZONTAL.stream().anyMatch(dir -> chunk.getBlockState(at.relative(dir)).is(target))) return true;
                }
            }
        }
        return false;
    }

    @GameTest(template = "survival_update")
    public static void placedFeatureIsScopedToOldLand(GameTestHelper test) {
        var level = test.getLevel();
        var access = level.registryAccess();
        var feature = access.registryOrThrow(Registries.PLACED_FEATURE).get(LANDMARKS);
        var biomes = access.registryOrThrow(Registries.BIOME);
        for (String biome : List.of("old_plains", "old_snowy_plains", "old_mountains", "old_forest",
                "old_birch_forest", "old_desert")) {
            test.assertTrue(biomes.get(id(biome)).getGenerationSettings().hasFeature(feature), "Registered in " + biome);
        }
        test.assertTrue(!biomes.get(id("potato_fields")).getGenerationSettings().hasFeature(feature)
                && !biomes.get(id("old_ocean")).getGenerationSettings().hasFeature(feature)
                && !biomes.get(ResourceLocation.withDefaultNamespace("plains")).getGenerationSettings().hasFeature(feature),
                "No placement in potato fields, the old ocean, or vanilla plains");
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void sharedSurfacePoolFindsSnowAndDesertSites(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source = old.getChunkSource();
        var generator = source.getGenerator();
        var biomes = generator.getBiomeSource();
        var registry = old.registryAccess();
        var pool = registry.registryOrThrow(Registries.STRUCTURE_SET).get(id("tutorial_surface_ruins"));
        var placement = (RandomSpreadStructurePlacement) pool.placement();
        var cache = registry.registryOrThrow(Registries.STRUCTURE).get(id("tutorial_roadside_cache"));
        var missing = new HashSet<>(Set.of(id("old_desert"), id("old_snowy_plains")));

        for (int radius = 0; radius <= 32 && !missing.isEmpty(); radius++) {
            for (int x = -radius; x <= radius; x++) for (int z = -radius; z <= radius; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) != radius) continue;
                var chunk = placement.getPotentialStructureChunk(old.getSeed(), x * placement.spacing(), z * placement.spacing());
                var biome = biomes.getNoiseBiome(QuartPos.fromBlock(chunk.getMiddleBlockX()),
                        QuartPos.fromBlock(generator.getSeaLevel()), QuartPos.fromBlock(chunk.getMiddleBlockZ()),
                        source.randomState().sampler());
                var key = biome.unwrapKey().orElseThrow().location();
                if (!missing.contains(key) || !placement.isStructureChunk(source.getGeneratorState(), chunk.x, chunk.z)) continue;
                var start = cache.generate(registry, generator, biomes, source.randomState(), old.getStructureManager(),
                        old.getSeed(), chunk, 0, old, cache.biomes()::contains);
                if (start.isValid()) missing.remove(key);
            }
        }
        test.assertTrue(missing.isEmpty(), "The shared pool produces eligible starts in snow and desert, missing " + missing);
        test.succeed();
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void surveyRuinCandidates(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var source = old.getChunkSource();
        var generator = source.getGenerator();
        var registry = old.registryAccess();
        for (String name : List.of("surface", "buried", "water")) {
            var pool = registry.registryOrThrow(Registries.STRUCTURE_SET).get(id("tutorial_" + name + "_ruins"));
            var placement = (RandomSpreadStructurePlacement) pool.placement();
            int candidates = 0;
            int valid = 0;
            int minCell = Math.floorDiv(-64, placement.spacing());
            int maxCell = Math.floorDiv(63, placement.spacing());
            for (int x = minCell; x <= maxCell; x++) for (int z = minCell; z <= maxCell; z++) {
                var chunk = placement.getPotentialStructureChunk(old.getSeed(), x * placement.spacing(), z * placement.spacing());
                if (chunk.x < -64 || chunk.x >= 64 || chunk.z < -64 || chunk.z >= 64
                        || !placement.isStructureChunk(source.getGeneratorState(), chunk.x, chunk.z)) continue;
                candidates++;
                for (var entry : pool.structures()) {
                    var structure = entry.structure().value();
                    var start = structure.generate(registry, generator, generator.getBiomeSource(), source.randomState(),
                            old.getStructureManager(), old.getSeed(), chunk, 0, old, structure.biomes()::contains);
                    if (start.isValid()) {
                        valid++;
                        break;
                    }
                }
            }
            System.out.printf("Relict ruin survey seed=%d area=2048x2048 pool=%s candidates=%d valid=%d%n",
                    old.getSeed(), name, candidates, valid);
            test.assertTrue(candidates > 0 && valid < candidates, "Site filters reject some " + name + " candidates");
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void rubyOreDropsOneOrTwoBeforeFortune(GameTestHelper test) {
        var level = test.getLevel();
        var at = test.absolutePos(BlockPos.ZERO);
        var state = HistoricalContent.RUBY_ORE.get().defaultBlockState();
        var fortune = Items.DIAMOND_PICKAXE.getDefaultInstance();
        fortune.enchant(level.holderLookup(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE), 3);
        var plain = Items.DIAMOND_PICKAXE.getDefaultInstance();
        var quantities = new HashSet<Integer>();
        int enriched = 0;
        for (int i = 0; i < 48; i++) {
            var drops = Block.getDrops(state, level, at, null, null, plain);
            test.assertTrue(drops.size() == 1 && drops.getFirst().is(HistoricalContent.RUBY.get()),
                    "Plain tools drop rubies");
            quantities.add(drops.getFirst().getCount());
            enriched += Block.getDrops(state, level, at, null, null, fortune).stream().mapToInt(ItemStack::getCount).sum();
        }
        test.assertTrue(quantities.equals(Set.of(1, 2)) && enriched > 96,
                "Base yield is one or two rubies and Fortune III lifts the total");
        test.succeed();
    }

    private static void resetPad(ServerLevel level, BlockPos center, BlockState ground) {
        for (var at : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 5, 2))) {
            level.setBlock(at, at.getY() < center.getY() ? ground : Blocks.AIR.defaultBlockState(), 2);
        }
        primeSurface(level, center);
    }

    private static void primeSurface(ServerLevel level, BlockPos center) {
        Heightmap.primeHeightmaps(level.getChunkAt(center), EnumSet.of(Heightmap.Types.WORLD_SURFACE_WG));
    }

    private static void setPadBiome(ServerLevel level, BlockPos center, String biome) {
        var holder = level.registryAccess().registryOrThrow(Registries.BIOME).getHolder(id(biome)).orElseThrow();
        level.getChunkAt(center).fillBiomesFromNoise((x, y, z, sampler) -> holder, level.getChunkSource().randomState().sampler());
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("relict", path);
    }
}
