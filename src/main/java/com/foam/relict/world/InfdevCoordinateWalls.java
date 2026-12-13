package com.foam.relict.world;

import com.foam.relict.expansion.ClassicExpansion;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Infdev's two coordinate axes, bounded and written only to the current worldgen chunk. */
final class InfdevCoordinateWalls {
    private InfdevCoordinateWalls() {}

    static void generate(ChunkAccess chunk, int radius) {
        if (radius == 0 || !(chunk instanceof ProtoChunk) || chunk instanceof ImposterProtoChunk) return;
        var bounds = chunk.getPos();
        boolean xWall = bounds.getMinBlockX() == 0 && bounds.getMaxBlockZ() >= -radius && bounds.getMinBlockZ() <= radius;
        boolean zWall = bounds.getMinBlockZ() == 0 && bounds.getMaxBlockX() >= -radius && bounds.getMinBlockX() <= radius;
        if (!xWall && !zWall) return;
        // At SURFACE, the structures themselves are not yet placed. Their later
        // writes win at actual intersections; a reference must not skip a full chunk.
        // Never fetch the structure's origin chunk here.

        var obsidian = ClassicExpansion.OBSIDIAN.get().defaultBlockState();
        var pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < 16; i++) {
            int x = bounds.getBlockX(i), z = bounds.getBlockZ(i);
            if (xWall && Math.abs(z) <= radius) column(chunk, pos, 0, z, obsidian);
            if (zWall && Math.abs(x) <= radius && !(xWall && x == 0)) column(chunk, pos, x, 0, obsidian);
        }
    }

    private static void column(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int x, int z,
                               BlockState obsidian) {
        int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x & 15, z & 15);
        if (chunk.getBlockState(pos.set(x, surface, z)).is(obsidian.getBlock())) return;
        int top = Math.min(chunk.getMaxBuildHeight() - 1, surface + 2);
        for (int y = chunk.getMinBuildHeight() + 1; y <= top; y++) {
            pos.set(x, y, z);
            var state = chunk.getBlockState(pos);
            if (!state.is(Blocks.BEDROCK) && !state.hasBlockEntity()) chunk.setBlockState(pos, obsidian, false);
        }
    }
}
