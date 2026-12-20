package com.foam.relict.world;

import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.expansion.ClassicSpawnerBlock;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;

/** Chunk-clipped adaptations of the snapshot's village, portatol, mineshaft and bastion treasure-room layouts. */
final class PotatoAdventureStructures {
    private final WorldGenLevel level;
    private final BoundingBox clip;
    private final BlockPos origin;
    private final long seed;
    private final BlockState stone = PotatoIslandBlocks.POTONE.get().defaultBlockState();
    private final BlockState brick = PotatoIslandBlocks.BRICKS.get().defaultBlockState();
    private final BlockState planks = PotatoAdventure.PLANKS.get().defaultBlockState();
    private final BlockState stem = PotatoIslandBlocks.STEM.get().defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private PotatoAdventureStructures(WorldGenLevel level, BoundingBox clip, BlockPos origin, long seed) {
        this.level = level;
        this.clip = clip;
        this.origin = origin;
        this.seed = seed;
    }

    static void build(WorldGenLevel level, BoundingBox clip, BlockPos center, PotatoRegionStructure.Kind kind, long seed, boolean groupedMoai, boolean workshop) {
        var site = new PotatoAdventureStructures(level, clip, center, seed);
        switch (kind) {
            case MOAI -> PotatoMoaiRuin.build(level, clip, center, seed, groupedMoai);
            case PORTATOL -> {
                site.foundation(9, 10);
                site.portatol();
            }
            case VILLAGE -> {
                site.foundation(21, 22);
                site.village(workshop);
            }
            case MINE -> {
                site.foundation(3, 12);
                site.mine();
            }
            case ARENA -> {
                site.foundation(32, 32);
                site.arena();
            }
        }
    }

    private void foundation(int radiusX, int radiusZ) {
        int minX = Math.max(origin.getX() - radiusX, clip.minX());
        int minZ = Math.max(origin.getZ() - radiusZ, clip.minZ());
        int maxX = Math.min(origin.getX() + radiusX, clip.maxX());
        int maxZ = Math.min(origin.getZ() + radiusZ, clip.maxZ());
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - origin.getY() - 1;
                int dx = x - origin.getX();
                int dz = z - origin.getZ();
                if (top < 0) {
                    fill(dx, Math.max(-18, top + 1), dz, dx, -1, dz, stone);
                    put(dx, 0, dz, PotatoIslandBlocks.PEELGRASS.get().defaultBlockState());
                } else if (top > 0) {
                    fill(dx, 1, dz, dx, Math.min(top, 18), dz, AIR);
                    put(dx, 0, dz, PotatoIslandBlocks.PEELGRASS.get().defaultBlockState());
                }
            }
        }
    }

    private void path(int x1, int z1, int x2, int z2) {
        for (int x = Math.min(x1, x2) - 1; x <= Math.max(x1, x2) + 1; x++) {
            for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
                fill(x, -2, z, x, -1, z, stone);
                put(x, 0, z, PotatoIslandBlocks.PATH.get().defaultBlockState());
                fill(x, 1, z, x, 2, z, AIR);
            }
        }
    }

    private void village(boolean workshop) {
        path(0, -17, 0, 21);
        path(-18, 1, 18, 1);
        house(-15, -12, false);
        house(8, -12, true);
        house(-15, 6, false);
        house(8, 6, true);
        if (workshop) workshop(8, 6);
        fill(-6, 0, 13, 6, 0, 21, stem);
        for (int x = -5; x <= 5; x++) {
            fill(x, 0, 14, x, 0, 20, x == 0 ? Blocks.WATER.defaultBlockState()
                    : PotatoIslandBlocks.FARMLAND.get().defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            if (x != 0) fill(x, 1, 14, x, 1, 20, ModBlocks.POTATOES.get().defaultBlockState().setValue(CropBlock.AGE, 7));
        }
        for (int z : new int[] {-15, -5, 6, 11}) {
            fill(-3, 1, z, -3, 3, z, Blocks.OAK_FENCE.defaultBlockState());
            put(-3, 4, z, Blocks.LANTERN.defaultBlockState());
        }
        marker(3, 1, 2, PotatoAdventure.VILLAGE_MARKER.get());
        chest(-12, 1, 10, PotatoAdventure.VILLAGE_LOOT);
    }

    private void workshop(int x, int z) {
        // Refit an actual village lot; its roof/foundation and footprint are unchanged.
        // The southern entrance has a path running outside the adjacent east wall.
        path(x + 9, 1, x + 9, z + 9);
        path(x + 3, z + 8, x + 9, z + 8);
        for (int dx : new int[]{1, 2, 3, 4, 5, 6}) put(x+dx,0,z+1, archiveBlock("expired_baked_potato_bricks", brick));
        put(x+2,1,z+2,com.foam.relict.potato.PotatoArchiveMachines.FRYING_TABLE.get().defaultBlockState());
        put(x+5,1,z+3,com.foam.relict.potato.PotatoArchiveMachines.CUTTER.get().defaultBlockState());
        put(x+1,1,z+4,Blocks.BARREL.defaultBlockState());
        put(x+6,2,z+1,stem);
        put(x+6,1,z+1,archiveBlock("potato_fruit", PotatoIslandBlocks.PEELGRASS.get().defaultBlockState()));
        if ((seed & 3) == 0) put(x+6,1,z+4,com.foam.relict.potato.PotatoArchiveMachines.BATTERY.get().defaultBlockState());
    }

    private static BlockState archiveBlock(String id, BlockState fallback) {
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK
                .getOptional(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("relict", id))
                .map(Block::defaultBlockState).orElse(fallback);
    }

    private void house(int x, int z, boolean secondStyle) {
        fill(x, -3, z, x + 7, 0, z + 6, brick);
        for (int dx = 0; dx <= 7; dx++) {
            for (int dz = 0; dz <= 6; dz++) {
                if (dx != 0 && dx != 7 && dz != 0 && dz != 6) continue;
                boolean corner = (dx == 0 || dx == 7) && (dz == 0 || dz == 6);
                fill(x + dx, 1, z + dz, x + dx, 3, z + dz, corner ? stem : planks);
            }
        }
        put(x + 1, 2, z, HistoricalContent.GLASS_PANE.get().defaultBlockState());
        put(x + 6, 2, z, HistoricalContent.GLASS_PANE.get().defaultBlockState());
        put(x + 1, 2, z + 6, HistoricalContent.GLASS_PANE.get().defaultBlockState());
        put(x + 6, 2, z + 6, HistoricalContent.GLASS_PANE.get().defaultBlockState());
        fill(x + 3, 1, z + 6, x + 4, 2, z + 6, AIR);
        var door = Blocks.OAK_DOOR.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, Direction.SOUTH);
        put(x + 3, 1, z + 6, door);
        put(x + 3, 2, z + 6, door.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
        put(x + 4, 1, z + 6, planks);
        put(x + 4, 2, z + 6, planks);
        put(x + 2, 1, z + 2, Blocks.COMPOSTER.defaultBlockState());
        put(x + 5, 1, z + 3, Blocks.CRAFTING_TABLE.defaultBlockState());
        put(x + 5, 3, z + 3, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        for (int n = 0; n <= 3; n++) {
            var stairs = PotatoAdventure.STAIRS.get().defaultBlockState();
            fill(x + n, 4 + n, z - 1, x + n, 4 + n, z + 7, stairs.setValue(StairBlock.FACING, Direction.EAST));
            fill(x + 7 - n, 4 + n, z - 1, x + 7 - n, 4 + n, z + 7, stairs.setValue(StairBlock.FACING, Direction.WEST));
            if (n < 3) {
                fill(x + n + 1, 4 + n, z, x + 6 - n, 4 + n, z, secondStyle ? brick : planks);
                fill(x + n + 1, 4 + n, z + 6, x + 6 - n, 4 + n, z + 6, secondStyle ? brick : planks);
            }
        }
        fill(x + 1, 4, z + 1, x + 6, 4, z + 5, planks);
    }

    private void mine() {
        // Open stair from the surface to connected galleries.
        for (int step = 0; step <= 11; step++) {
            int y = -step, z = -10 + step;
            fill(-1, y + 1, z, 1, y + 4, z, AIR);
            fill(-1, y, z, 1, y, z, Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH));
        }
        fill(-2, -10, 1, 2, -7, 15, AIR);
        fill(-2, -11, 1, 2, -11, 15, planks);
        fill(-15, -10, 8, 15, -7, 12, AIR);
        fill(-15, -11, 8, 15, -11, 12, planks);
        fill(-15, -10, 0, -11, -7, 12, AIR);
        fill(11, -10, 8, 15, -7, 17, AIR);
        fill(-15, -11, 0, -11, -11, 12, planks);
        fill(11, -11, 8, 15, -11, 17, planks);
        for (int z : new int[] {3, 7, 13}) {
            fill(-2, -10, z, -2, -8, z, stem);
            fill(2, -10, z, 2, -8, z, stem);
            fill(-2, -7, z, 2, -7, z, planks);
        }
        for (int x : new int[] {-10,-5,5,10}) {
            fill(x, -10, 8, x, -8, 8, stem);
            fill(x, -10, 12, x, -8, 12, stem);
            fill(x, -7, 8, x, -7, 12, planks);
        }
        fill(-12, -10, 10, 12, -10, 10, Blocks.RAIL.defaultBlockState().setValue(net.minecraft.world.level.block.RailBlock.SHAPE,
                net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
        put(-2, -10, 6, Blocks.LANTERN.defaultBlockState());
        put(1, 1, -11, Blocks.LANTERN.defaultBlockState());
        spawner(-13, -10, 2, HistoricalContent.CAVE_SPIDER.get());
        marker(12, -10, 15, PotatoAdventure.MINE_MARKER.get());
        chest(14, -10, 16, PotatoAdventure.MINE_LOOT);
    }

    private void portatol() {
        var taterstone = PotatoAdventure.TATERSTONE.get().defaultBlockState();
        var charred = PotatoAdventure.CHARRED_BRICKS.get().defaultBlockState();
        fill(-7, 0, -5, 7, 0, 5, brick);
        for (int x = -4; x <= 4; x++) {
            put(x, 1, -1, taterstone);
            if (x == -4 || x == 4) fill(x, 2, -1, x, x < 0 ? 7 : 5, -1, taterstone);
        }
        fill(-4, 7, -1, 0, 7, -1, taterstone);
        fill(-5, 0, -2, 5, 0, 0, charred);
        put(-4, 3, -1, charred);
        put(4, 4, -1, charred);
        put(-3, 1, 0, charred);
        put(0, 1, 2, PotatoAdventure.PEDESTAL.get().defaultBlockState());
        for (int x : new int[] {-6, 6}) {
            fill(x, 1, -4, x, 3, -4, charred);
            put(x, 4, -4, Blocks.SOUL_LANTERN.defaultBlockState());
        }
        fill(-9, 1, 8, -6, 1, 10, Blocks.MAGMA_BLOCK.defaultBlockState());
        marker(7, 1, 3, PotatoAdventure.CORRUPTION_MARKER.get());
        chest(-5, 1, 2, PotatoAdventure.PORTAL_LOOT);
    }

    private void arena() {
        var foundation = ClassicExpansion.OBSIDIAN.get().defaultBlockState();
        fill(-31, -1, -31, 31, 0, 31, foundation);
        fill(-29, 0, -29, 29, 0, 29, brick);
        fill(-12, -4, -12, 12, -4, 12, foundation);
        fill(-11, -3, -11, 11, 0, 11, Blocks.WATER.defaultBlockState());
        fill(-5, -3, -5, 5, 1, 5, brick);
        fill(-2, 0, -29, 2, 0, -5, brick);
        for (int x : new int[] {-31, 31}) {
            fill(x, 1, -31, x, 16, 31, brick);
            fill(x < 0 ? x : x - 4, 8, -30, x < 0 ? x + 4 : x, 8, 30, brick);
            for (int z = -30; z <= 30; z += 10) fill(x - 1, 1, z - 1, x + 1, 22, z + 1, stone);
        }
        for (int z : new int[] {-31, 31}) {
            fill(-31, 1, z, 31, 16, z, brick);
            fill(-30, 8, z < 0 ? z : z - 4, 30, 8, z < 0 ? z + 4 : z, brick);
            for (int x = -20; x <= 20; x += 10) {
                if (x != 0) fill(x, 6, z, x + 3, 9, z, AIR);
            }
        }
        fill(-2, 1, -31, 2, 5, -31, AIR);
        for (int step = 0; step < 8; step++) {
            var stair = PotatoAdventure.STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
            fill(-28, step + 1, -20 + step, -25, step + 1, -20 + step, stair);
            fill(25, step + 1, -20 + step, 28, step + 1, -20 + step, stair);
        }
        fill(-28, 8, -12, -27, 8, -12, brick);
        fill(27, 8, -12, 28, 8, -12, brick);
        fill(-28, 8, -12, -27, 8, -30, brick);
        fill(27, 8, -12, 28, 8, -30, brick);
        for (int x : new int[] {-26, 26}) {
            for (int z : new int[] {-26, 26}) {
                for (int offset : new int[] {-2, 2}) {
                    fill(x + offset, 1, z - 2, x + offset, 21, z - 2, stone);
                    fill(x + offset, 1, z + 2, x + offset, 21, z + 2, stone);
                }
                fill(x - 2, 8, z - 2, x + 2, 8, z + 2, brick);
                fill(x - 2, 15, z - 2, x + 2, 15, z + 2, brick);
                fill(x - 3, 22, z - 3, x + 3, 23, z + 3, brick);
                put(x, 24, z, Blocks.LANTERN.defaultBlockState());
            }
        }
        for (int z = -20; z <= 20; z += 10) {
            put(-23, 1, z, Blocks.LANTERN.defaultBlockState());
            put(23, 1, z, Blocks.LANTERN.defaultBlockState());
        }

        // Under the basin, a separate reachable corridor maze.
        fill(13, -12, 2, 27, -12, 24, foundation);
        fill(14, -11, 3, 26, -7, 23, AIR);
        for (int z = 7; z <= 20; z += 4) {
            if ((z & 4) == 0) fill(14, -11, z, 23, -7, z, brick);
            else fill(17, -11, z, 26, -7, z, brick);
        }
        fill(25, -11, 3, 25, 2, 3, AIR);
        fill(26, -11, 3, 26, 2, 3, brick);
        fill(25, -11, 3, 25, 1, 3, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        put(25, 2, 3, Blocks.OAK_TRAPDOOR.defaultBlockState().setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true)
                .setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.WEST));
        put(20, -8, 17, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        fill(18, -11, 22, 23, -10, 23, Blocks.WATER.defaultBlockState());
        spawner(21, -11, 22, PotatoAdventure.TOXIFIN.get());
        chest(24, -11, 23, PotatoAdventure.ARENA_LOOT);
        marker(0, 2, 0, PotatoAdventure.ARENA_MARKER.get());
    }

    private void marker(int x, int y, int z, Block block) {
        var at = origin.offset(x, y, z);
        if (clip.isInside(at) && !level.getBlockState(at).is(block)) level.setBlock(at, block.defaultBlockState(), 2);
    }

    private void chest(int x, int y, int z, ResourceKey<LootTable> loot) {
        var at = origin.offset(x, y, z);
        if (!clip.isInside(at) || level.getBlockState(at).is(Blocks.CHEST)) return;
        level.setBlock(at, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.SOUTH), 2);
        if (level.getBlockEntity(at) instanceof RandomizableContainerBlockEntity chest) chest.setLootTable(loot, seed);
    }

    private void spawner(int x, int y, int z, EntityType<?> type) {
        var at = origin.offset(x, y, z);
        var block = ClassicExpansion.SPAWNER.get();
        if (!clip.isInside(at) || level.getBlockState(at).is(block)) return;
        level.setBlock(at, block.defaultBlockState(), 2);
        if (level.getBlockEntity(at) instanceof ClassicSpawnerBlock.Entity spawner) {
            spawner.setEntityId(type, level.getRandom());
            spawner.setChanged();
        }
    }

    private void put(int x, int y, int z, BlockState state) {
        var at = origin.offset(x, y, z);
        if (clip.isInside(at)) level.setBlock(at, state, 2);
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        int minX = Math.max(x1, clip.minX() - origin.getX()), maxX = Math.min(x2, clip.maxX() - origin.getX());
        int minY = Math.max(y1, clip.minY() - origin.getY()), maxY = Math.min(y2, clip.maxY() - origin.getY());
        int minZ = Math.max(z1, clip.minZ() - origin.getZ()), maxZ = Math.min(z2, clip.maxZ() - origin.getZ());
        var at = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                for (int y = minY; y <= maxY; y++) {
                    level.setBlock(at.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z), state, 2);
                }
            }
        }
    }
}
