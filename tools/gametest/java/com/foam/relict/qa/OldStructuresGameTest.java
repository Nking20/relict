package com.foam.relict.qa;

import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.historical.HistoricalStructures;
import com.foam.relict.world.OldStrongholdMaterials;
import com.foam.relict.world.OldStrongholdPiece;
import com.foam.relict.world.OldWorldBiomeSource;
import com.foam.relict.world.OldWorldChunkGenerator;
import com.foam.relict.world.OldWorldKeys;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class OldStructuresGameTest {
    private static final ResourceLocation STRONGHOLD = ResourceLocation.fromNamespaceAndPath("relict", "old_stronghold");
    private static final List<String> OLD_BIOMES = List.of("old_ocean", "old_plains", "old_desert", "old_mountains",
            "old_forest", "old_birch_forest", "old_snowy_plains", "old_river", "rainforest", "classic_jungle");

    private OldStructuresGameTest() {}

    @GameTest(batch = "prim_stronghold_layout", templateNamespace = "minecraft", template = "igloo/top", timeoutTicks = 160)
    public static void oldStrongholdManySeeds(GameTestHelper test) {
        var level = test.getLevel();
        var registry = level.registryAccess();
        var structure = registry.registryOrThrow(Registries.STRUCTURE).get(STRONGHOLD);
        var placement = (RandomSpreadStructurePlacement) registry.registryOrThrow(Registries.STRUCTURE_SET)
                .get(STRONGHOLD.withSuffix("s")).placement();
        var biomes = OLD_BIOMES.stream().map(name -> registry.registryOrThrow(Registries.BIOME)
                .getHolder(ResourceLocation.fromNamespaceAndPath("relict", name)).orElseThrow())
                .map(holder -> (net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>) holder).toList();
        var noise = registry.registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolder(ResourceLocation.fromNamespaceAndPath("relict", "old_world")).orElseThrow();
        var height = LevelHeightAccessor.create(0, 128);
        for (long seed : new long[] {0, 1030, 20261112}) {
            var generator = new OldWorldChunkGenerator(new OldWorldBiomeSource(biomes, 3), noise);
            generator.bindSeed(seed);
            var state = RandomState.create(noise.value(), registry.lookupOrThrow(Registries.NOISE), seed);
            Set<ChunkPos> positions = new HashSet<>();
            int fewest = Integer.MAX_VALUE, most = 0, low = Integer.MAX_VALUE, high = 0, libraries = 0, storerooms = 0;
            long began = System.nanoTime();
            for (int rx = -3; rx <= 3; rx++) {
                for (int rz = -3; rz <= 3; rz++) {
                    var candidate = placement.getPotentialStructureChunk(seed, rx * placement.spacing(), rz * placement.spacing());
                    var context = new Structure.GenerationContext(registry, generator, generator.getBiomeSource(),
                            state, level.getStructureManager(), seed, candidate, height, structure.biomes()::contains);
                    var result = structure.findValidGenerationPoint(context);
                    if (result.isEmpty()) continue;
                    var pieces = result.get().getPiecesBuilder().build().pieces();
                    verifyLayout(test, pieces);
                    for (var piece : pieces) {
                        var box = piece.getBoundingBox();
                        int ground = generator.getBaseHeight(box.getCenter().getX(), box.getCenter().getZ(),
                                Heightmap.Types.OCEAN_FLOOR_WG, height, state);
                        test.assertTrue(box.minY() >= 6 && box.maxY() <= ground - 7, "Stronghold room is underground");
                        var tag = piece.createTag(null).getCompound("Original");
                        if (tag.getString("id").equals(pieceId(StructurePieceType.STRONGHOLD_LIBRARY))) libraries++;
                        if (tag.getString("id").equals(pieceId(StructurePieceType.STRONGHOLD_ROOM_CROSSING))
                                && tag.getInt("Type") == 2) storerooms++;
                        low = Math.min(low, box.minY());
                        high = Math.max(high, box.maxY());
                    }
                    for (var found : positions) {
                        test.assertTrue(Math.max(Math.abs(found.x - candidate.x), Math.abs(found.z - candidate.z)) >= 25,
                                "Successful starts respect the spacing");
                    }
                    positions.add(candidate);
                    fewest = Math.min(fewest, pieces.size());
                    most = Math.max(most, pieces.size());
                }
            }
            test.assertTrue(positions.size() > 3 && libraries > 0 && storerooms > 0,
                    "Seed has continued distribution, libraries and storerooms: " + seed);
            System.out.printf("PRIM structures seed=%d candidates=49 valid=%d rooms=%d..%d y=%d..%d libraries=%d storerooms=%d planMs=%.2f%n",
                    seed, positions.size(), fewest, most, low, high, libraries, storerooms, (System.nanoTime() - began) / 1_000_000.0);
        }
        test.succeed();
    }

    private static void verifyLayout(GameTestHelper test, List<StructurePiece> pieces) {
        test.assertTrue(pieces.size() >= 24 && pieces.size() <= 112 && pieces.getFirst().getGenDepth() == 0,
                "A layout has a complete room network and one entrance");
        for (int i = 0; i < pieces.size(); i++) {
            var room = pieces.get(i);
            test.assertTrue(room instanceof OldStrongholdPiece
                    && !room.createTag(null).getCompound("Original").getString("id").equals(pieceId(StructurePieceType.STRONGHOLD_PORTAL_ROOM)),
                    "The room table cannot create a portal room or marker");
            boolean connected = i == 0;
            for (int j = 0; j < i; j++) {
                var earlier = pieces.get(j);
                var a = room.getBoundingBox();
                var b = earlier.getBoundingBox();
                test.assertTrue(!a.intersects(b), "Rooms do not overlap");
                connected |= earlier.getGenDepth() + 1 == room.getGenDepth() && adjacent(a, b);
            }
            test.assertTrue(connected, "Each room adjoins an earlier room at the previous depth");
        }
    }

    private static boolean adjacent(BoundingBox a, BoundingBox b) {
        if (a.minY() > b.maxY() || b.minY() > a.maxY()) return false;
        return ((a.maxX() + 1 == b.minX() || b.maxX() + 1 == a.minX())
                    && a.minZ() <= b.maxZ() && b.minZ() <= a.maxZ())
                || ((a.maxZ() + 1 == b.minZ() || b.maxZ() + 1 == a.minZ())
                    && a.minX() <= b.maxX() && b.minX() <= a.maxX());
    }

    @GameTest(batch = "prim_stronghold_locate", templateNamespace = "minecraft", template = "igloo/top", timeoutTicks = 160)
    public static void locateAndReadLegacyStronghold(GameTestHelper test) throws Exception {
        var server = test.getLevel().getServer();
        var old = server.getLevel(OldWorldKeys.OLD_WORLD);
        var structure = old.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(STRONGHOLD).orElseThrow();
        var generator = old.getChunkSource().getGenerator();
        var origin = old.getSharedSpawnPos();
        var placement = (RandomSpreadStructurePlacement) old.registryAccess().registryOrThrow(Registries.STRUCTURE_SET)
                .get(STRONGHOLD.withSuffix("s")).placement();
        var fixture = StructureStart.INVALID_START;
        for (int region = -3; region <= 3 && !fixture.isValid(); region++) {
            var probe = placement.getPotentialStructureChunk(old.getSeed(), region * placement.spacing(), -3 * placement.spacing());
            fixture = structure.value().generate(old.registryAccess(), generator, generator.getBiomeSource(),
                    old.getChunkSource().randomState(), old.getStructureManager(), old.getSeed(), probe, 0, old, structure.value().biomes()::contains);
        }
        test.assertTrue(fixture.isValid(), "Seed-zero placement produces a real structure start");
        var candidate = fixture.getChunkPos();
        // GameTest worlds disable natural structure decoration. Register the actual generated start in this fixture.
        var fixtureChunk = old.getChunk(candidate.x, candidate.z);
        fixtureChunk.setStartForStructure(structure.value(), fixture);
        old.onStructureStartsAvailable(fixtureChunk);
        var result = generator.findNearestMapStructure(old, HolderSet.direct(structure), origin, 12, false);
        test.assertTrue(result != null, "Old World generator locates the PRIM stronghold");
        var at = result.getFirst();
        int distance = server.getCommands().getDispatcher().execute("locate structure " + STRONGHOLD,
                server.createCommandSourceStack().withLevel(old).withPermission(4).withPosition(Vec3.atCenterOf(origin)));
        test.assertTrue(Math.abs(distance - Math.hypot(at.getX() - origin.getX(), at.getZ() - origin.getZ())) < 2,
                "The real locate command agrees with the PRIM placement");
        var chunk = old.getChunkAt(at);
        var start = chunk.getStartForStructure(structure.value());
        test.assertTrue(start != null && start.isValid(), "Located chunk has a real and valid start");
        verifyLayout(test, start.getPieces());
        var first = start.getPieces().getFirst().getBoundingBox();
        start.placeInChunk(old, old.structureManager(), generator, RandomSource.create(old.getSeed()), first, candidate);
        boolean oldBrick = false;
        for (var pos : BlockPos.betweenClosed(first.minX(), first.minY(), first.minZ(), first.maxX(), first.maxY(), first.maxZ())) {
            var state = old.getBlockState(pos);
            oldBrick |= state.is(OldStrongholdMaterials.BRICKS.get());
            test.assertTrue(!state.is(Blocks.END_PORTAL) && !state.is(Blocks.END_PORTAL_FRAME) && !state.is(Blocks.SPAWNER),
                    "No portal, frame or spawner in generated structure");
        }
        test.assertTrue(oldBrick, "The entrance has real PRIM masonry");
        var legacy = new StructureStart(structure.value(), chunk.getPos(), 1, new PiecesContainer(List.of(
                new OldStrongholdPiece(new StrongholdPieces.StartPiece(RandomSource.create(5), first.minX(), first.minZ())),
                new OldStrongholdPiece(new StrongholdPieces.PortalRoom(6, new BoundingBox(0, 20, 0, 10, 27, 15), Direction.SOUTH)),
                new HistoricalStructures.PillarPiece(1, 23, 1, 127),
                new HistoricalStructures.PillarPiece(5, 24, 5, 127))));
        var serialization = StructurePieceSerializationContext.fromLevel(old);
        var saved = legacy.createTag(serialization, chunk.getPos());
        var reloaded = StructureStart.loadStaticStart(serialization, saved, old.getSeed());
        test.assertTrue(reloaded != null && reloaded.getStructure() == structure.value() && reloaded.getReferences() == 1
                && reloaded.createTag(serialization, chunk.getPos()).equals(saved), "Saved ring-era portal and pillars round-trip");
        test.assertTrue(server.overworld().getChunkSource().getGenerator().findNearestMapStructure(
                server.overworld(), HolderSet.direct(structure), origin, 1, false) == null, "PRIM stronghold is absent in the vanilla Overworld");
        System.out.printf("PRIM structures locate seed=%d at=%s rooms=%d commandDistance=%d%n",
                old.getSeed(), at, start.getPieces().size(), distance);
        test.succeed();
    }

    @GameTest(batch = "prim_brick_pyramid", templateNamespace = "minecraft", template = "igloo/top")
    public static void solidBrickPyramid(GameTestHelper test) {
        var level = test.getLevel();
        var grid = new HistoricalStructures.GridPlacement();
        test.assertTrue(grid.spacing() == 64 && grid.getPotentialStructureChunk(0, 0, 0).equals(
                grid.getPotentialStructureChunk(1030, 0, 0))
                && HistoricalStructures.pyramidCenter(0, 0).equals(new BlockPos(502, 0, 553)), "The Infdev placement grid is unchanged");
        var chunkPos = new ChunkPos(test.absolutePos(BlockPos.ZERO));
        var apex = new BlockPos(chunkPos.getMiddleBlockX(), 110, chunkPos.getMiddleBlockZ());
        var pyramid = new HistoricalStructures.PyramidPiece(apex.getX(), apex.getZ(), level.getMinBuildHeight(), apex.getY());
        var clip = new BoundingBox(apex.getX() - 3, 104, apex.getZ() - 3, apex.getX() + 3, 111, apex.getZ() + 3);
        for (var pos : BlockPos.betweenClosed(clip.minX(), 103, clip.minZ(), clip.maxX(), clip.maxY(), clip.maxZ())) {
            level.setBlock(pos, (pos.getY() == 103 ? Blocks.STONE : Blocks.AIR).defaultBlockState(), 2);
        }
        Heightmap.primeHeightmaps(level.getChunkAt(apex), EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG));
        pyramid.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), RandomSource.create(0),
                clip, chunkPos, apex);
        for (var pos : BlockPos.betweenClosed(clip.minX(), clip.minY(), clip.minZ(), clip.maxX(), clip.maxY(), clip.maxZ())) {
            int cap = apex.getY() - Math.max(Math.abs(apex.getX() - pos.getX()), Math.abs(apex.getZ() - pos.getZ()));
            test.assertTrue(level.getBlockState(pos).is(ClassicExpansion.BRICKS.get()) == (pos.getY() <= cap),
                    "Pyramid slice at " + pos + " expected cap " + cap + ", found " + level.getBlockState(pos));
        }
        test.succeed();
    }

    private static String pieceId(StructurePieceType type) {
        return BuiltInRegistries.STRUCTURE_PIECE.getKey(type).toString();
    }
}
