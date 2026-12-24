package com.foam.relict.world;

import com.foam.relict.registry.ModBlocks;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/** Predicts land without loading world chunks; placement still checks the finished ground. */
final class OldWorldLandings {
    private static final int MISSING = Integer.MIN_VALUE;
    private static final int GRID = 7, GRID_STEP = 24;
    private static final int[] RINGS = {0, 48, 112, 224, 448, 896, 1792, 3584, 4096};
    private static final int MAX_RESULTS = 8;
    private static final int[] FRONTIER = {-1, 1, -GRID, GRID};

    @FunctionalInterface
    interface ColumnSampler {
        /** Feet-height on predicted dry terrain, MIN_VALUE for a disallowed or wet column. */
        int ground(int x, int z);
    }

    record Candidate(BlockPos center, int land, int connected, int samples, int score) {
        boolean mainland() {
            return samples > 0 && land * 100 >= samples * 62 && connected * 100 >= samples * 54;
        }
    }

    private OldWorldLandings() {}

    static ColumnSampler terrain(LevelHeightAccessor height, ChunkGenerator generator, RandomState random) {
        return (x, z) -> {
            // The legacy surface sampler is costlier than the biome check and needn't run for an ocean column.
            var biome = generator.getBiomeSource().getNoiseBiome(x >> 2, 16, z >> 2, random.sampler());
            if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_RIVER) || biome.is(EternalNight.BIOME)) return MISSING;
            var id = biome.unwrapKey().map(key -> key.location()).orElse(null);
            if (id != null && id.getNamespace().equals("relict")
                    && (id.getPath().equals("old_ocean") || id.getPath().equals("old_river") || id.getPath().equals("error_chunk"))) return MISSING;
            int ground = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, random);
            return ground > generator.getSeaLevel() && ground < height.getMaxBuildHeight() - 3 ? ground : MISSING;
        };
    }

    static List<Candidate> plan(ServerLevel level, BlockPos initial) {
        var source = level.getChunkSource();
        return plan(initial, level.getWorldBorder(), terrain(level, source.getGenerator(), source.randomState()));
    }

    static List<Candidate> plan(BlockPos initial, WorldBorder border, ColumnSampler sampler) {
        BlockPos origin = clamp(border, initial);
        var sampled = new HashMap<Long, Integer>();
        ColumnSampler cached = (x, z) -> sampled.computeIfAbsent(ChunkPos.asLong(x, z), unused -> sampler.ground(x, z));
        var result = new ArrayList<Candidate>();
        var considered = new HashSet<Long>();
        for (int radius : RINGS) {
            var centers = new LinkedHashSet<BlockPos>();
            if (radius == 0) {
                centers.add(origin);
                // A world border narrower than a chunk may nevertheless have several reasonable columns.
                for (Direction direction : Direction.Plane.HORIZONTAL) centers.add(clamp(border, origin.relative(direction, 8)));
            } else {
                // At most 16 spaced entry points per tier; large oceans don't cause thousands of loaded chunks.
                for (int n = -2; n <= 2; n++) {
                    int side = radius * n / 2;
                    centers.add(clamp(border, origin.offset(side, 0, -radius)));
                    centers.add(clamp(border, origin.offset(side, 0, radius)));
                    centers.add(clamp(border, origin.offset(-radius, 0, side)));
                    centers.add(clamp(border, origin.offset(radius, 0, side)));
                }
            }

            var ring = new ArrayList<Candidate>();
            for (var pos : centers) {
                if (!fits(border, pos, .31) || !considered.add(ChunkPos.asLong(pos.getX(), pos.getZ()))) continue;
                int y = cached.ground(pos.getX(), pos.getZ());
                if (y == MISSING) continue;
                var candidate = profile(pos.atY(y), border, cached);
                ring.add(candidate);
            }
            result.addAll(ring);
            // A good nearby tier wins over a slightly better site a thousand blocks away. Retain several
            // alternatives because trees, buildings and altered save chunks aren't represented by the height sampler.
            if (result.stream().filter(Candidate::mainland).count() >= 4
                    || radius >= 224 && result.stream().anyMatch(Candidate::mainland)) break;
        }
        Comparator<Candidate> best = Comparator.comparing(Candidate::mainland).reversed()
                .thenComparingDouble(c -> -(c.score - Math.sqrt(horizontalDistanceSq(origin, c.center)) / 8))
                .thenComparingDouble(c -> horizontalDistanceSq(origin, c.center))
                .thenComparingInt(c -> c.center.getX()).thenComparingInt(c -> c.center.getZ());
        return result.stream().sorted(best).limit(MAX_RESULTS).toList();
    }

    static Candidate profile(BlockPos center, WorldBorder border, ColumnSampler sampler) {
        var heights = new int[GRID * GRID];
        int dry = 0, samples = 0, centerIndex = heights.length / 2;
        for (int i = 0; i < heights.length; i++) {
            var pos = center.offset((i % GRID - GRID / 2) * GRID_STEP, 0, (i / GRID - GRID / 2) * GRID_STEP);
            boolean within = fits(border, pos, .31);
            int y = within ? sampler.ground(pos.getX(), pos.getZ()) : MISSING;
            if (within) samples++;
            if (y != MISSING) dry++;
            heights[i] = y;
        }

        boolean[] seen = new boolean[heights.length];
        int[] frontier = new int[heights.length];
        int visited = 0;
        int count = 0;
        if (heights[centerIndex] != MISSING) {
            seen[centerIndex] = true;
            frontier[count++] = centerIndex;
        }
        while (visited < count) {
            int at = frontier[visited++];
            for (int step : FRONTIER) {
                if (step == -1 && at % GRID == 0 || step == 1 && at % GRID == GRID - 1) continue;
                int next = at + step;
                if (next < 0 || next >= heights.length || seen[next] || heights[next] == MISSING
                        || Math.abs(heights[at] - heights[next]) > 16) continue;
                seen[next] = true;
                frontier[count++] = next;
            }
        }
        int exits = 0, relief = 0;
        if (count > 0) for (int step : FRONTIER) {
            int other = heights[centerIndex + step];
            if (other == MISSING) continue;
            int delta = Math.abs(other - heights[centerIndex]);
            if (delta <= 6) exits++;
            relief += Math.min(delta, 16);
        }
        int score = samples == 0 ? 0 : (dry * 100 + count * 220) / samples + exits * 12 - relief;
        return new Candidate(center, dry, count, samples, score);
    }

    static boolean exteriorLanding(ServerLevel level, BlockPos feet, ServerPlayer player) {
        if (!level.canSeeSky(feet) || EternalNight.inside(level, feet.getBottomCenter())
                || !OldWorldTeleporter.isSafeLanding(level, feet, player)) return false;
        int exits = 0;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var step = feet.relative(direction);
            if (!fits(level.getWorldBorder(), step, .31) || !level.hasChunkAt(step)) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, step.getX(), step.getZ());
            if (y < feet.getY() - 3) return false; // Don't put the player directly on a cliff lip.
            if (Math.abs(y - feet.getY()) <= 1 && OldWorldTeleporter.isSafeLanding(level, step.atY(y), player)) exits++;
        }
        return exits >= 2;
    }

    /** Already chosen/shared landings may be on chunk seams, unlike the candidate interior probes. */
    static void loadStandingNeighborhood(ServerLevel level, BlockPos point) {
        var border = level.getWorldBorder();
        var seen = new HashSet<Long>();
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            var here = point.offset(dx, 0, dz);
            if (fits(border, here, .31) && seen.add(ChunkPos.asLong(here))) {
                level.getChunk(here.getX() >> 4, here.getZ() >> 4);
            }
        }
    }

    static BlockPos materialize(ServerLevel level, BlockPos center, ServerPlayer player) {
        level.getChunk(center.getX() >> 4, center.getZ() >> 4);
        for (int radius = 0; radius <= 6; radius++) {
            for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) != radius) continue;
                var pos = center.offset(dx, 0, dz);
                if ((pos.getX() >> 4) != (center.getX() >> 4) || (pos.getZ() >> 4) != (center.getZ() >> 4)
                        || !fits(level.getWorldBorder(), pos, .31)) continue;
                // Keep the synchronous landing scan inside this one full chunk, including the safety halo.
                if ((pos.getX() & 15) < 2 || (pos.getX() & 15) > 13
                        || (pos.getZ() & 15) < 2 || (pos.getZ() & 15) > 13) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
                var feet = pos.atY(y);
                if (exteriorLanding(level, feet, player)) return feet;
            }
        }
        return null;
    }

    /**
     * Bounded last resort: a small dry platform above the existing surface, including water,
     * rather than a raw height-map coordinate. Only fill air and only inside the border.
     */
    static BlockPos emergency(ServerLevel level, BlockPos origin, ServerPlayer player) {
        var border = level.getWorldBorder();
        var centers = new LinkedHashSet<BlockPos>();
        centers.add(clamp(border, origin));
        for (Direction direction : Direction.Plane.HORIZONTAL) centers.add(clamp(border, origin.relative(direction, 16)));
        var stone = ModBlocks.COBBLESTONE.get().defaultBlockState();
        for (var center : centers) {
            var floorCells = new ArrayList<BlockPos>();
            Set<Long> chunks = new HashSet<>();
            int top = level.getMinBuildHeight() + 1;
            for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
                var column = center.offset(x, 0, z);
                if (!fits(border, column, .31)) continue;
                if (chunks.add(ChunkPos.asLong(column))) level.getChunk(column.getX() >> 4, column.getZ() >> 4);
                top = Math.max(top, level.getHeight(Heightmap.Types.WORLD_SURFACE, column.getX(), column.getZ()));
                floorCells.add(column);
            }
            if (floorCells.isEmpty() || !fits(border, center, .31) || top + 2 >= level.getMaxBuildHeight()) continue;
            var feet = center.atY(top + 1);
            if (EternalNight.inside(level, feet.getBottomCenter())) continue;
            boolean room = true;
            for (var column : floorCells) {
                for (int dy = 0; dy <= 2; dy++) if (!level.getBlockState(column.atY(top + dy)).isAir()) room = false;
            }
            if (!room) continue;
            for (var column : floorCells) level.setBlock(column.atY(top), stone, 3);
            if (OldWorldTeleporter.isSafeLanding(level, feet, player)) return feet;
        }
        // E.g. a border narrower than a standing player or all open columns at build height.
        // The calling login/respawn hook can keep vanilla's transition instead of using an unsafe old-world position.
        return null;
    }

    static BlockPos clamp(WorldBorder border, BlockPos point) {
        return new BlockPos(clampAxis(point.getX(), border.getMinX(), border.getMaxX()), point.getY(),
                clampAxis(point.getZ(), border.getMinZ(), border.getMaxZ()));
    }

    private static int clampAxis(int value, double min, double max) {
        int lo = Mth.ceil(min + .31 - .5);
        int hi = Mth.floor(max - .31 - .5);
        return lo <= hi ? Math.clamp(value, lo, hi) : Mth.floor((min + max) / 2);
    }

    static boolean fits(WorldBorder border, BlockPos point, double halfWidth) {
        double x = point.getX() + .5, z = point.getZ() + .5;
        return x - halfWidth >= border.getMinX() && x + halfWidth <= border.getMaxX()
                && z - halfWidth >= border.getMinZ() && z + halfWidth <= border.getMaxZ();
    }

    private static double horizontalDistanceSq(BlockPos a, BlockPos b) {
        double x = (double)a.getX() - b.getX(), z = (double)a.getZ() - b.getZ();
        return x * x + z * z;
    }
}
