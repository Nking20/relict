package com.foam.relict.world;

import com.foam.relict.historical.HistoricalContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_human_sites_test")
@PrefixGameTestTemplate(false)
public final class HumanSitesGameTest {
    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void manor(GameTestHelper test) {
        check(test, "human_manor", 0, 29, 25, 1, 4, 6);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void hamlet(GameTestHelper test) {
        check(test, "human_hamlet", 1, 31, 31, 3, 6, 9);
    }

    @GameTest(template = "survival_update", timeoutTicks = 200)
    public static void miningHouse(GameTestHelper test) {
        check(test, "human_mining_house", 2, 13, 15, 1, 2, 3);
    }

    private static void check(GameTestHelper test, String id, int kind, int width, int depth,
                              int doors, int minPeople, int maxPeople) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var registries = old.registryAccess();
        var structure = registries.registryOrThrow(Registries.STRUCTURE).get(FarmsteadStructure.id(id));
        test.assertTrue(structure instanceof HumanSites, "Site is registered as a HumanSites structure");
        var origin = new BlockPos(16014 + kind * 80, 95, 16014);
        var piece = new HumanSites.SitePiece(origin, kind, 20);
        var box = piece.getBoundingBox();
        test.assertTrue(box.getXSpan() == width && box.getZSpan() == depth, "Site has the documented footprint");
        for (int pass = 0; pass < 2; pass++) {
            for (int x = box.maxX() >> 4; x >= box.minX() >> 4; x--) {
                for (int z = box.maxZ() >> 4; z >= box.minZ() >> 4; z--) {
                    var chunk = new ChunkPos(x, z);
                    old.getChunk(x, z);
                    var clip = new BoundingBox(chunk.getMinBlockX(), old.getMinBuildHeight(), chunk.getMinBlockZ(),
                            chunk.getMaxBlockX(), old.getMaxBuildHeight() - 1, chunk.getMaxBlockZ());
                    piece.postProcess(old, old.structureManager(), old.getChunkSource().getGenerator(),
                            RandomSource.create(20), clip, chunk, origin);
                }
            }
        }
        int doorCount = 0;
        for (var pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var state = old.getBlockState(pos);
            if (state.is(Blocks.OAK_DOOR) && state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER) doorCount++;
        }
        test.assertTrue(doorCount == doors, "Site has the expected number of entrances");
        var bounds = new AABB(box.minX(), box.minY(), box.minZ(), box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1);
        var count = old.getEntities(HistoricalContent.HUMAN_NPC.get(), bounds, entity -> true).size();
        test.assertTrue(count >= minPeople && count <= maxPeople, "Expected resident count after replay, found " + count);
        test.succeed();
    }
}
