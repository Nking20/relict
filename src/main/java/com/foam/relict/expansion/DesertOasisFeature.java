package com.foam.relict.expansion;

import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

public final class DesertOasisFeature extends Feature<NoneFeatureConfiguration> {
    public DesertOasisFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        var random = context.random();
        // The widest basin and its rim fit entirely within the origin chunk.
        int x = (context.origin().getX() & ~15) + 8;
        int z = (context.origin().getZ() & ~15) + 8;
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        if (y - 2 < level.getMinBuildHeight() || y + 2 >= level.getMaxBuildHeight()) {
            return false;
        }

        BlockPos center = new BlockPos(x, y, z);
        int radiusX = 4 + random.nextInt(2);
        int radiusZ = 3 + random.nextInt(2);
        Block sand = ModBlocks.SAND.get();
        for (int dx = -radiusX - 1; dx <= radiusX + 1; dx++) {
            for (int dz = -radiusZ - 1; dz <= radiusZ + 1; dz++) {
                boolean basin = inside(dx, dz, radiusX, radiusZ);
                if (!basin && !onRim(dx, dz, radiusX, radiusZ)) {
                    continue;
                }
                BlockPos waterline = center.offset(dx, 0, dz);
                int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, waterline.getX(), waterline.getZ()) - 1;
                if (surface < (basin ? y - 1 : y) || surface > y + 1
                        || !level.getBlockState(waterline.atY(surface)).is(sand)) {
                    return false;
                }

                if (basin) {
                    BlockState atWaterline = level.getBlockState(waterline);
                    if ((!atWaterline.isAir() && !atWaterline.is(sand))
                            || !level.getBlockState(waterline.below()).isFaceSturdy(level, waterline.below(), Direction.UP)) {
                        return false;
                    }
                } else if (!level.getBlockState(waterline).is(sand)) {
                    return false;
                }
            }
        }

        BlockState water = Blocks.WATER.defaultBlockState();
        for (int dx = -radiusX; dx <= radiusX; dx++) {
            for (int dz = -radiusZ; dz <= radiusZ; dz++) {
                if (!inside(dx, dz, radiusX, radiusZ)) {
                    continue;
                }
                BlockPos pos = center.offset(dx, 0, dz);
                if (level.getBlockState(pos.above()).is(sand)) {
                    level.setBlock(pos.above(), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                if (inside(dx, dz, radiusX - 2, radiusZ - 2) && level.getBlockState(pos.below()).is(sand)
                        && level.getBlockState(pos.below(2)).isFaceSturdy(level, pos.below(2), Direction.UP)) {
                    level.setBlock(pos.below(), water, Block.UPDATE_CLIENTS);
                }
                level.setBlock(pos, water, Block.UPDATE_CLIENTS);
            }
        }

        for (int dx = -radiusX - 1; dx <= radiusX + 1; dx++) {
            for (int dz = -radiusZ - 1; dz <= radiusZ + 1; dz++) {
                if (inside(dx, dz, radiusX, radiusZ) || !onRim(dx, dz, radiusX, radiusZ)) {
                    continue;
                }
                BlockPos shore = center.offset(dx, 0, dz);
                if (!level.isEmptyBlock(shore.above())) {
                    continue;
                }
                if (random.nextInt(3) != 0) {
                    level.setBlock(shore, ModBlocks.GRASS_BLOCK.get().defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                int roll = random.nextInt(12);
                if (roll < 3) {
                    BlockState plant = (roll == 0 ? ClassicExpansion.OLD_SHRUB.get() : ClassicExpansion.SUGAR_CANE.get())
                            .defaultBlockState();
                    if (plant.canSurvive(level, shore.above())) {
                        level.setBlock(shore.above(), plant, Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
        return true;
    }

    private static boolean onRim(int x, int z, int radiusX, int radiusZ) {
        return inside(x + 1, z, radiusX, radiusZ) || inside(x - 1, z, radiusX, radiusZ)
                || inside(x, z + 1, radiusX, radiusZ) || inside(x, z - 1, radiusX, radiusZ);
    }

    private static boolean inside(int x, int z, int radiusX, int radiusZ) {
        int xSquared = radiusX * radiusX;
        int zSquared = radiusZ * radiusZ;
        return x * x * zSquared + z * z * xSquared <= xSquared * zSquared;
    }
}
