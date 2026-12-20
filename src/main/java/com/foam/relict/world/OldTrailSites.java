package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.RestorationContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** One draw per eligible chunk. A miner's surface marker always has a matching cache below. */
final class OldTrailSites extends Feature<NoneFeatureConfiguration> {
    static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_trail_sites");
    private static final int ATTEMPTS = 10;
    private static final int MIN_DEPTH = 8, MAX_DEPTH = 40;

    OldTrailSites() { super(NoneFeatureConfiguration.CODEC); }

    @Override public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        if (!(context.chunkGenerator() instanceof OldWorldChunkGenerator generator)
                || !level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)) return false;
        var chunk = level.getChunk(context.origin());
        if (!chunk.getAllReferences().isEmpty()) return false;
        var origin = chunk.getPos();
        var rng = context.random();
        int roll = rng.nextInt(10);
        boolean pasture = roll < 3;
        boolean pool = roll >= 8;
        var heights = level instanceof ServerLevel ? Heightmap.Types.WORLD_SURFACE : Heightmap.Types.WORLD_SURFACE_WG;
        for (int attempt = 0; attempt < ATTEMPTS; attempt++) {
            int x = origin.getBlockX(3 + rng.nextInt(10)), z = origin.getBlockZ(3 + rng.nextInt(10));
            var top = new BlockPos(x, level.getHeight(heights, x, z), z);
            if (level.getBlockState(top.below()).getBlock() instanceof SnowLayerBlock) top = top.below();
            if (top.getY() < 32 || top.getY() >= level.getMaxBuildHeight() - 2
                    || !TutorialRuinStructure.clearOfLandmarks(generator,
                    BoundingBox.fromCorners(top.offset(-3, -MAX_DEPTH, -3), top.offset(3, 2, 3)))) continue;
            var axis = Direction.Plane.HORIZONTAL.getRandomDirection(rng);
            var side = axis.getClockWise();
            if (!pool && !clearing(level, top, axis, side, pasture)) continue;
            if (pasture) {
                pasture(level, top, axis, side);
                return true;
            }
            int lowest = Math.max(15, top.getY() - MAX_DEPTH);
            for (int y = Math.min(56, top.getY() - MIN_DEPTH); y >= lowest; y--) {
                var p = top.atY(y);
                if (!level.isEmptyBlock(p) || !rock(level, p.below())) continue;
                if (pool) {
                    if (spring(level, p, axis, side)) return true;
                } else if (shelf(level, p, axis, side)) {
                    camp(level, top, p, axis, side);
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean clearing(WorldGenLevel level, BlockPos p, Direction axis, Direction side, boolean pasture) {
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            var at = p.relative(axis, x).relative(side, z);
            var floor = level.getBlockState(at.below());
            boolean soil = floor.is(ModBlocks.GRASS_BLOCK.get()) || floor.is(ModBlocks.DIRT.get());
            boolean mineral = floor.is(ModBlocks.SAND.get()) || floor.is(Blocks.SAND) || floor.is(ModBlocks.STONE.get());
            if (!level.ensureCanWrite(at) || PotatoRegion.contains(level.getBiome(at))
                    || !(soil || (!pasture && mineral))) return false;
            var surface = level.getBlockState(at);
            boolean snow = surface.getBlock() instanceof SnowLayerBlock && surface.getValue(SnowLayerBlock.LAYERS) <= 2;
            if ((!surface.isAir() && !snow) || !level.isEmptyBlock(at.above())) return false;
        }
        return true;
    }

    private static boolean rock(WorldGenLevel level, BlockPos p) {
        return level.getBlockState(p).is(ModBlocks.STONE.get());
    }

    private static boolean shelf(WorldGenLevel level, BlockPos p, Direction axis, Direction side) {
        for (int x = -1; x <= 1; x++) for (int z = 0; z <= 1; z++) {
            var at = p.relative(axis, x).relative(side, z);
            if (!level.ensureCanWrite(at) || PotatoRegion.contains(level.getBiome(at))
                    || !level.isEmptyBlock(at) || !level.isEmptyBlock(at.above()) || !rock(level, at.below())) return false;
        }
        return true;
    }

    private static void camp(WorldGenLevel level, BlockPos top, BlockPos cave, Direction axis, Direction side) {
        var log = ModBlocks.OAK_LOG.get().defaultBlockState();
        var fire = Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false).setValue(CampfireBlock.FACING, side);
        level.setBlock(top, fire, 2);
        for (int i = -1; i <= 0; i++)
            level.setBlock(top.relative(side, -1).relative(axis, i), log.setValue(RotatedPillarBlock.AXIS, axis.getAxis()), 2);
        level.setBlock(top.relative(axis), ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState(), 2);
        chest(level, top.relative(axis, -1).relative(side), axis, "trail_camp");
        var ring = top.relative(axis).relative(side);
        level.setBlock(ring, ModBlocks.COBBLESTONE.get().defaultBlockState(), 2);
        level.setBlock(ring.above(), Blocks.TORCH.defaultBlockState(), 2);
        level.setBlock(top.relative(side), ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState(), 2);

        var post = cave.relative(axis);
        level.setBlock(post, log, 2);
        level.setBlock(post.above(), Blocks.TORCH.defaultBlockState(), 2);
        var rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE,
                axis.getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH);
        for (int i = -1; i <= 0; i++) level.setBlock(cave.relative(side).relative(axis, i), rail, 2);
        // A small exposed ore seam in the floor, without blocking the cache or interfering with its rails.
        level.setBlock(cave.below(), ModBlocks.COAL_ORE.get().defaultBlockState(), 2);
        chest(level, cave.relative(axis, -1), side, "trail_miner");
    }

    private static void pasture(WorldGenLevel level, BlockPos p, Direction axis, Direction side) {
        var fence = HistoricalContent.OAK_FENCE.get().defaultBlockState();
        var back = p.relative(side, -1);
        level.setBlock(p.relative(axis), Blocks.HAY_BLOCK.defaultBlockState(), 2);
        level.setBlock(p.relative(side), Blocks.HAY_BLOCK.defaultBlockState(), 2);
        level.setBlock(p.relative(axis).relative(side),
                Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3), 2);
        level.setBlock(p.relative(axis, -1).relative(side), ModBlocks.OAK_LOG.get().defaultBlockState(), 2);
        chest(level, p.relative(axis, -1), axis, "trail_pasture");
        for (int i = -1; i <= 1; i++) level.setBlock(back.relative(axis, i), fence, 2);
        for (int i = -1; i <= 1; i++) {
            var at = back.relative(axis, i);
            level.setBlock(at, Block.updateFromNeighbourShapes(fence, level, at), 2);
        }
    }

    private static boolean spring(WorldGenLevel level, BlockPos p, Direction axis, Direction side) {
        var floor = p.below();
        var cells = java.util.List.of(floor, floor.relative(axis), floor.relative(side));
        for (var cell : cells) {
            if (!level.ensureCanWrite(cell) || PotatoRegion.contains(level.getBiome(cell))
                    || !rock(level, cell) || !rock(level, cell.below()) || !level.isEmptyBlock(cell.above())
                    || !level.isEmptyBlock(cell.above(2))) return false;
            for (var dir : Direction.Plane.HORIZONTAL) if (!rock(level, cell.relative(dir))) return false;
        }
        for (var cell : cells) level.setBlock(cell, Blocks.WATER.defaultBlockState(), 2);
        // The tested solid bed remains solid and can be harvested through the shallow spring.
        level.setBlock(floor.below(), Blocks.CLAY.defaultBlockState(), 2);
        var mossy = ModBlocks.MOSSY_COBBLESTONE.get().defaultBlockState();
        var cobble = ModBlocks.COBBLESTONE.get().defaultBlockState();
        for (var cell : cells) {
            for (var dir : Direction.Plane.HORIZONTAL) {
                var rim = cell.relative(dir);
                if (cells.contains(rim) || !rock(level, rim)) continue;
                level.setBlock(rim, ((rim.getX() + rim.getY() + rim.getZ()) & 1) == 0 ? mossy : cobble, 2);
            }
        }
        return true;
    }

    private static void chest(WorldGenLevel level, BlockPos pos, Direction facing, String table) {
        var state = RestorationContent.CHEST.get().defaultBlockState().setValue(ChestBlock.FACING, facing);
        level.setBlock(pos, state, 2);
        if (level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest)
            chest.setLootTable(ResourceKey.create(Registries.LOOT_TABLE, ID.withPath("chests/" + table)), level.getSeed() ^ pos.asLong());
    }
}
