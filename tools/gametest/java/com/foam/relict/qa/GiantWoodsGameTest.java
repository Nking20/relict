package com.foam.relict.qa;

import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.OldWorldBiomeSource;
import com.foam.relict.world.OldWorldKeys;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class GiantWoodsGameTest {
    static final ResourceKey<Biome> WOODS = key("indev_woods");
    static final ResourceKey<Biome> FOREST = key("old_forest");
    private static final int GRID = 129, STEP = 32;
    private static final List<String> NORMAL = List.of("old_ocean", "old_plains", "old_desert", "old_mountains", "old_forest",
            "old_birch_forest", "old_snowy_plains", "old_river", "rainforest", "classic_jungle");
    private static final List<String> POTATO = List.of("potato_fields", "potato_arboretum", "potato_corruption", "potato_hash", "potato_wasteland");

    @GameTest(batch = "relict_giant_woods", templateNamespace = "minecraft", template = "igloo/top", timeoutTicks = 400)
    public static void historicalWoodsGenerateInOldWorld(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var registry = old.registryAccess().registryOrThrow(Registries.BIOME);
        var source = (OldWorldBiomeSource) old.getChunkSource().getGenerator().getBiomeSource();
        var baseline = new OldWorldBiomeSource(NORMAL.stream().<Holder<Biome>>map(s -> registry.getHolderOrThrow(key(s))).toList(),
                source.landChance, POTATO.stream().<Holder<Biome>>map(s -> registry.getHolderOrThrow(key(s))).toList());
        baseline.bindSeed(old.getSeed());
        var sample = survey(old, baseline);
        test.assertTrue(sample.woods > 0 && sample.woods < sample.forest / 3, "Woods is a rare subset of old forest: " + sample);
        test.assertTrue(sample.largest >= 20, "The woods have a connected patch of at least 20 sample cells: " + sample);
        test.assertTrue(sample.controls > 0 && sample.shifts == 0, "Every non-woods biome is identical to pre-woods selection: " + sample);
        test.assertTrue(old.getMaxBuildHeight() == 256 && !test.getLevel().getChunkSource().getGenerator().getBiomeSource().possibleBiomes().contains(registry.getHolderOrThrow(WOODS)),
                "Woods stays inside the 256-high old world");
        var structureRegistry = old.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (var id : List.of("old_stronghold", "brick_pyramid", "old_mineshaft", "old_house", "abandoned_house", "old_stone_tower",
                "old_grave", "shadow_lodge", "stone_farmhouse", "timber_farmhouse")) {
            var structure = structureRegistry.get(ResourceLocation.fromNamespaceAndPath("relict", id));
            test.assertTrue(structure.biomes().contains(registry.getHolderOrThrow(WOODS)), id + " retains forest eligibility");
        }
        test.assertFalse(structureRegistry.get(ResourceLocation.fromNamespaceAndPath("relict", "classic_jungle_temple"))
                .biomes().contains(registry.getHolderOrThrow(WOODS)), "Jungle temple stays in classic jungle");
        var regular = inspectArea(old, sample.forestCenter, 2);
        var dense = inspectArea(old, sample.woodsCenter, 2);
        System.out.printf("Giant Woods QA: seed=%d %s%nold forest: %s%nindev woods: %s%n", old.getSeed(), sample, regular, dense);
        test.assertTrue(dense.giants >= 12 && dense.giants > dense.roots - dense.giants,
                "Large oaks outnumber small trees: " + dense);
        test.assertTrue(dense.ancients >= 1 && dense.ancients < dense.giants / 3,
                "Ancient oaks are present but less common: " + dense);
        test.assertTrue(dense.branches > dense.giants * 3, "Natural large oaks have visible branches");
        test.assertTrue(dense.mushrooms > 0 && dense.stableMushrooms > 0, "Natural mushrooms exist on the woodland floor");
        test.assertTrue(dense.canopy > regular.canopy * 1.2, "Dense stand has more overhead leaf cover");
        test.succeed();
    }

    static Survey survey(ServerLevel old, OldWorldBiomeSource baseline) {
        var source = (OldWorldBiomeSource) old.getChunkSource().getGenerator().getBiomeSource();
        var seen = new boolean[GRID * GRID];
        var cells = new byte[GRID * GRID];
        int woods = 0, forest = 0, controls = 0, shifts = 0, largest = 0;
        for (int i = 0; i < cells.length; i++) {
            var p = point(i);
            var now = biome(old, source, p);
            var before = baseline == null ? now : biome(old, baseline, p);
            if (now.is(key("ancient_plains"))) continue; // Independently verified new overlay; not a woods conversion.
            if (now.is(WOODS)) {
                cells[i] = 1; woods++;
                if (baseline != null && !before.is(FOREST)) shifts++;
            } else {
                if (now.is(FOREST)) { cells[i] = 2; forest++; }
                else controls++;
                if (!now.equals(before) && !(now.is(key("leafless_birch_forest")) && before.is(key("old_birch_forest")))) shifts++;
            }
        }
        for (int i = 0; i < cells.length; i++) {
            if (cells[i] != 1 || seen[i]) continue;
            var queue = new ArrayDeque<Integer>(); queue.add(i); seen[i] = true;
            int size = 0;
            while (!queue.isEmpty()) {
                int next = queue.remove(), x = next % GRID, z = next / GRID; size++;
                for (var d : Direction.Plane.HORIZONTAL) {
                    int nx = x + d.getStepX(), nz = z + d.getStepZ(), n = nx + nz * GRID;
                    if (nx >= 0 && nx < GRID && nz >= 0 && nz < GRID && cells[n] == 1 && !seen[n]) {
                        seen[n] = true; queue.add(n);
                    }
                }
            }
            largest = Math.max(largest, size);
        }
        System.out.printf("Giant Woods sample: seed=%d woods=%d forest=%d controls=%d shifts=%d largest=%d%n", old.getSeed(), woods, forest, controls, shifts, largest);
        var a = center(cells, (byte) 1, BlockPos.ZERO);
        return new Survey(woods, forest, controls, shifts, largest, a, center(cells, (byte) 2, a));
    }

    private static BlockPos center(byte[] cells, byte want, BlockPos prefer) {
        var candidates = new ArrayList<BlockPos>();
        for (int z = 2; z < GRID - 2; z++) for (int x = 2; x < GRID - 2; x++) {
            var p = point(x + z * GRID);
            if (Math.abs(p.getX()) < 48 || Math.abs(p.getZ()) < 48) continue;
            if (cells[x + z * GRID] != want) continue;
            int matches = 0;
            for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++)
                if (cells[x + dx + (z + dz) * GRID] == want) matches++;
            if (matches >= 6) candidates.add(p);
        }
        return candidates.stream().min(Comparator.comparingDouble(prefer::distSqr)).orElseThrow(() -> new IllegalStateException("No coherent sample for biome " + want));
    }

    static Holder<Biome> biome(ServerLevel old, OldWorldBiomeSource source, BlockPos p) {
        return source.getNoiseBiome(p.getX() >> 2, 17, p.getZ() >> 2, old.getChunkSource().randomState().sampler());
    }

    private static BlockPos point(int i) { return new BlockPos((i % GRID - GRID / 2) * STEP, 0, (i / GRID - GRID / 2) * STEP); }
    static ResourceKey<Biome> key(String path) { return ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("relict", path)); }

    static Stats inspectArea(ServerLevel old, BlockPos p, int radius) {
        var cp = new ChunkPos(p);
        var giants = new ArrayList<BlockPos>(); var fungi = new ArrayList<BlockPos>();
        var trunks = new ArrayList<BlockPos>();
        int branches = 0, canopy = 0, stableFungi = 0, ancients = 0;
        long nanos = 0;
        var chunks = new ArrayList<LevelChunk>();
        for (int cx = cp.x - radius; cx <= cp.x + radius; cx++) for (int cz = cp.z - radius; cz <= cp.z + radius; cz++) {
            long start = System.nanoTime();
            chunks.add(old.getChunk(cx, cz));
            nanos += System.nanoTime() - start;
        }
        for (var chunk : chunks) {
            var cursor = new BlockPos.MutableBlockPos();
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                boolean leaves = false;
                int bx = chunk.getPos().getBlockX(x), bz = chunk.getPos().getBlockZ(z);
                int top = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, z);
                for (int y = top; y >= Math.max(57, top - 80); y--) {
                    var state = chunk.getBlockState(cursor.set(bx, y, bz));
                    leaves |= state.is(ModBlocks.OAK_LEAVES.get());
                    if (state.is(com.foam.relict.historical.RelictExtras.RED_MUSHROOM.get())
                            || state.is(com.foam.relict.historical.RelictExtras.BROWN_MUSHROOM.get())) {
                        fungi.add(cursor.immutable()); if (state.canSurvive(old, cursor)) stableFungi++;
                    }
                    if (!state.is(BlockTags.LOGS)) continue;
                    boolean oak = state.is(ModBlocks.OAK_LOG.get());
                    if (oak && state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y && y + 3 < top) branches++;
                    if (state.getValue(RotatedPillarBlock.AXIS) != Direction.Axis.Y || !chunk.getBlockState(cursor.below()).is(BlockTags.DIRT)) continue;
                    var base = cursor.immutable();
                    if (oak) {
                        var ancient = ancientCoreNear(old, base);
                        if (ancient != null) {
                            if (base.equals(ancient)) {
                                trunks.add(base); giants.add(base); ancients++;
                            }
                            continue;
                        }
                    }
                    trunks.add(base);
                    int h = 1;
                    while (chunk.getBlockState(cursor.set(bx, y + h, bz)).is(ModBlocks.OAK_LOG.get())) h++;
                    if (oak && h >= 9) giants.add(base);
                }
                if (leaves) canopy++;
            }
        }
        return new Stats(trunks.size(), giants.size(), ancients, branches, canopy, fungi.size(), stableFungi, nanos / 1_000_000, giants, fungi, trunks);
    }

    private static BlockPos ancientCoreNear(ServerLevel level, BlockPos base) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            for (int dy = 0; dy <= 1; dy++) {
                var core = base.offset(dx, dy, dz);
                if (!uprightOak(level, core.above(27)) || !uprightOak(level, core.above(16))) continue;
                boolean wide = true;
                for (int x = -1; x <= 1 && wide; x++) for (int z = -1; z <= 1 && wide; z++) {
                    wide = uprightOak(level, core.offset(x, 2, z)) && uprightOak(level, core.offset(x, 3, z));
                }
                if (wide) return core;
            }
        }
        return null;
    }

    private static boolean uprightOak(ServerLevel level, BlockPos p) {
        var state = level.getBlockState(p);
        return state.is(ModBlocks.OAK_LOG.get()) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y;
    }

    record Survey(int woods, int forest, int controls, int shifts, int largest, BlockPos woodsCenter, BlockPos forestCenter) {}
    record Stats(int roots, int giants, int ancients, int branches, int canopy, int mushrooms, int stableMushrooms, long generationMs,
                 List<BlockPos> tallTrees, List<BlockPos> fungi, List<BlockPos> trunks) {
        @Override public String toString() {
            return "roots=" + roots + ", giants=" + giants + ", ancientOaks=" + ancients + ", axisBranches=" + branches + ", oakCanopyColumns=" + canopy
                    + ", mushrooms=" + mushrooms + ", stableMushrooms=" + stableMushrooms + ", fullChunkMs=" + generationMs;
        }
    }
}
