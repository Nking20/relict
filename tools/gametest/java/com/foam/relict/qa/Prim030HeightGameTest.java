package com.foam.relict.qa;

import com.foam.relict.world.OldWorldChunkGenerator;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.legacy.LegacyBetaTerrain;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class Prim030HeightGameTest {
    private Prim030HeightGameTest() {}

    @GameTest(batch = "prim030_height", templateNamespace = "minecraft", template = "igloo/top")
    public static void oldWorldCeiling(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var generator = (OldWorldChunkGenerator) old.getChunkSource().getGenerator();
        var state = old.getChunkSource().randomState();
        test.assertTrue(old.getMinBuildHeight() == 0 && old.getMaxBuildHeight() == 256
                && generator.getGenDepth() == 256 && generator.getSeaLevel() == 63 && old.dimensionType().logicalHeight() == 256,
                "Dimension and generator agree on Y=0..255 and sea level 63");
        var height = LevelHeightAccessor.create(0, 256);
        var terrain = new LegacyBetaTerrain(old.getSeed(), 3, 63, generator.farLandsStart());
        for (int x : new int[] {-8193, -29, 0, 470}) {
            for (int z : new int[] {-31, 7, 214}) {
                var column = generator.getBaseColumn(x, z, height, state);
                var raw = terrain.raw(x >> 4, z >> 4);
                int offset = ((x & 15) * 16 + (z & 15)) * 128;
                int top = 0;
                for (int y = 0; y < 128; y++) {
                    var legacy = OldWorldChunkGenerator.state(raw[offset + y] & 255);
                    test.assertTrue(column.getBlock(y) == legacy, "Legacy lower terrain is unchanged");
                    if (!legacy.isAir()) top = y + 1;
                }
                test.assertTrue(generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, height, state) == top,
                        "Classic surface stays at the legacy height");
                for (int y = 128; y < 256; y++) test.assertTrue(column.getBlock(y).isAir(), "Upper base column is air");
            }
        }
        var spawn = old.getSharedSpawnPos();
        var roof = new BlockPos(spawn.getX(), 255, spawn.getZ());
        test.assertTrue(old.getBlockState(roof).isAir() && old.getBrightness(net.minecraft.world.level.LightLayer.SKY, roof) == 15,
                "Open sky at the new roof receives full skylight");
        test.assertTrue(old.setBlock(roof, Blocks.GLASS.defaultBlockState(), 2) && old.getBlockState(roof).is(Blocks.GLASS),
                "Y=255 accepts a real block");
        test.assertTrue(old.isOutsideBuildHeight(roof.above()) && !old.setBlock(roof.above(), Blocks.GLASS.defaultBlockState(), 2),
                "Y=256 is outside build height");
        old.removeBlock(roof, false);
        test.succeed();
    }
}
