package com.foam.relict.qa;

import com.foam.relict.registry.ModBlocks;
import com.foam.relict.restoration.BetaContent;
import com.foam.relict.world.ClassicJungleTemple;
import com.foam.relict.world.OldWorldBiomeSource;
import com.foam.relict.world.OldWorldChunkGenerator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class ClassicJungleGameTest {
    private ClassicJungleGameTest() {}

    @GameTest(templateNamespace = "minecraft", template = "igloo/top", timeoutTicks = 180)
    public static void classicJungle(GameTestHelper test) {
        var level = test.getLevel();
        checkNaturalCandidate(test);
        var fixture = test.absolutePos(BlockPos.ZERO);
        var anchor = new BlockPos(fixture.getX(), 70, fixture.getZ());
        var piece = new ClassicJungleTemple.Piece(RandomSource.create(43), anchor.getX(), anchor.getZ());
        piece.setGround(anchor.getY());
        var box = piece.getBoundingBox();
        checkVegetation(test, new BlockPos(box.maxX() + 16, anchor.getY(), box.minZ()));
        // Clear the borrowed vanilla fixture before placing the real temple piece.
        for (var pos : BlockPos.betweenClosed(box.minX() - 1, box.minY(), box.minZ() - 1,
                box.maxX() + 1, box.maxY() + 1, box.maxZ() + 1))
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++)
            for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
                var chunk = new ChunkPos(x, z);
                var clip = new net.minecraft.world.level.levelgen.structure.BoundingBox(
                        chunk.getMinBlockX(), box.minY(), chunk.getMinBlockZ(), chunk.getMaxBlockX(), box.maxY(), chunk.getMaxBlockZ());
                piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(),
                        RandomSource.create(chunk.toLong()), clip, chunk, anchor);
            }
        int moss = 0, cobble = 0;
        for (var pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            var s = level.getBlockState(pos);
            if (s.is(ModBlocks.MOSSY_COBBLESTONE.get())) moss++;
            if (s.is(ModBlocks.COBBLESTONE.get())) cobble++;
            test.assertTrue(!s.is(Blocks.MOSSY_COBBLESTONE) && !s.is(Blocks.COBBLESTONE) && !s.is(Blocks.COBBLESTONE_STAIRS),
                    "No vanilla moss/cobble/stairs in temple");
        }
        test.assertTrue(moss > 300 && cobble > 200, "Temple stone counts: moss=" + moss + ", cobble=" + cobble);
        for (var pos : new BlockPos[] {piece.local(8, -3, 3), piece.local(9, -3, 10)}) {
            test.assertTrue(level.getBlockEntity(pos) instanceof ChestBlockEntity, "Both vanilla chests have block entities");
            var chest = (ChestBlockEntity)level.getBlockEntity(pos);
            test.assertTrue(ClassicJungleTemple.LOOT.equals(chest.getLootTable()), "Both chests use the intended PRIM loot table");
            boolean loot = false;
            for (int slot = 0; slot < chest.getContainerSize(); slot++) loot |= !chest.getItem(slot).isEmpty();
            test.assertTrue(loot, "Chest loot unpacks in server");
        }
        var trapA = piece.local(2, -3, 8);
        var trapB = piece.local(7, -3, 3);
        var first = (DispenserBlockEntity)level.getBlockEntity(piece.local(3, -2, 1));
        var second = (DispenserBlockEntity)level.getBlockEntity(piece.local(9, -2, 3));
        int firstAmmo = ammo(first), secondAmmo = ammo(second);
        test.assertTrue(firstAmmo >= 2 && secondAmmo >= 2, "Both dispensers have vanilla arrow loot");
        test.runAfterDelay(2, () -> {
            for (var trip : new BlockPos[] {trapA, trapB}) {
                test.assertTrue(level.getBlockState(trip).getValue(TripWireBlock.ATTACHED), "Both tripwires start armed");
                var stand = EntityType.ARMOR_STAND.create(level);
                stand.setNoGravity(true);
                stand.setPos(Vec3.atBottomCenterOf(trip));
                test.assertTrue(level.addFreshEntity(stand), "Tripwire test entity entered the server world");
                level.getBlockState(trip).entityInside(level, trip, stand);
                test.assertTrue(level.getBlockState(trip).getValue(TripWireBlock.POWERED), "Native tripwire detects entity collision");
            }
        });
        var left = piece.local(8, -2, 12);
        var right = piece.local(10, -2, 12);
        test.runAfterDelay(12, () -> {
            test.assertTrue(ammo(first) == firstAmmo - 1 && ammo(second) == secondAmmo - 1,
                    "Arrow count after trigger: trap A " + firstAmmo + "->" + ammo(first)
                            + ", trap B " + secondAmmo + "->" + ammo(second));
            test.assertTrue(level.getBlockState(piece.local(9, -2, 12)).is(Blocks.LEVER), "Middle decoy lever remains");
            pull(level, right);
        });
        test.runAfterDelay(24, () -> pull(level, left));
        test.runAfterDelay(36, () -> pull(level, left));
        test.runAfterDelay(48, () -> pull(level, right));
        test.runAfterDelay(62, () -> {
            test.assertTrue(level.getBlockState(piece.local(8, 0, 8)).isAir()
                    && level.getBlockState(piece.local(8, -1, 8)).isAir(), "Classic outer-lever sequence opens hidden entrance");
            var saved = piece.createTag(null);
            var restored = piece.getType().load(null, saved);
            test.assertTrue(restored instanceof ClassicJungleTemple.Piece restoredPiece
                    && restoredPiece.local(8, 0, 8).equals(piece.local(8, 0, 8))
                    && saved.getBoolean("placedMainChest") && saved.getBoolean("placedHiddenChest")
                    && saved.getBoolean("placedTrap1") && saved.getBoolean("placedTrap2"), "Piece and four container flags round-trip");
            test.succeed();
        });
    }

    private static void checkNaturalCandidate(GameTestHelper test) {
        var level = test.getLevel();
        var registry = level.registryAccess();
        var id = ResourceLocation.fromNamespaceAndPath("relict", "classic_jungle_temple");
        var structure = registry.registryOrThrow(Registries.STRUCTURE).get(id);
        var set = registry.registryOrThrow(Registries.STRUCTURE_SET).get(id.withSuffix("s"));
        var placement = (RandomSpreadStructurePlacement)set.placement();
        var biomeLookup = registry.lookupOrThrow(Registries.BIOME);
        var holders = List.of("old_ocean", "old_plains", "old_desert", "old_mountains", "old_forest", "old_birch_forest",
                "old_snowy_plains", "old_river", "rainforest", "classic_jungle").stream()
                .map(name -> biomeLookup.getOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("relict", name))))
                .map(h -> (net.minecraft.core.Holder<net.minecraft.world.level.biome.Biome>) h).toList();
        var settings = registry.lookupOrThrow(Registries.NOISE_SETTINGS)
                .getOrThrow(ResourceKey.create(Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath("relict", "old_world")));
        var generator = new OldWorldChunkGenerator(new OldWorldBiomeSource(holders, 3), settings);
        long seed = 1030;
        generator.bindSeed(seed);
        var randomState = RandomState.create(settings.value(), registry.lookupOrThrow(Registries.NOISE), seed);
        for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
            var candidate = placement.getPotentialStructureChunk(seed, dx * 32, dz * 32);
            var context = new Structure.GenerationContext(registry, generator, generator.getBiomeSource(),
                    randomState, level.getStructureManager(), seed, candidate, LevelHeightAccessor.create(0, 128), structure.biomes()::contains);
            var stub = structure.findValidGenerationPoint(context);
            if (stub.isPresent()) {
                org.slf4j.LoggerFactory.getLogger("PRIM Jungle QA").info("Natural candidate for seed {}: {}", seed, stub.get().position());
                return;
            }
        }
        test.fail("No natural classic jungle temple site in 841 placement regions of test seed");
    }

    private static void checkVegetation(GameTestHelper test, BlockPos origin) {
        var level = test.getLevel();
        var registry = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE);
        var generator = level.getChunkSource().getGenerator();
        var smallTree = registry.get(ResourceLocation.fromNamespaceAndPath("relict","classic_jungle_tree"));
        var megaTree = registry.get(ResourceLocation.fromNamespaceAndPath("relict","classic_mega_jungle_tree"));
        var grass = registry.get(ResourceLocation.withDefaultNamespace("patch_grass_jungle"));
        var melon = registry.get(ResourceLocation.fromNamespaceAndPath("relict", "classic_jungle_melon"));
        boolean cocoa = false, vines = false;
        for (int i = 0; i < 20 && (!cocoa || !vines); i++) {
            var root = origin.offset(11 * (i % 4), 0, 11 * (i / 4));
            soil(level, root, 4);
            test.assertTrue(smallTree.place(level, generator, RandomSource.create(34242971L * i + 1583), root), "Small jungle tree grows on PRIM grass");
            for (var pos : BlockPos.betweenClosed(root.offset(-3, 0, -3), root.offset(3, 14, 3))) {
                var s = level.getBlockState(pos);
                if (s.is(Blocks.COCOA)) {
                    cocoa = true;
                    test.assertTrue(s.canSurvive(level, pos)
                            && level.getBlockState(pos.relative(s.getValue(CocoaBlock.FACING))).is(com.foam.relict.ecology.ClassicJungleWood.LOG.get()),
                            "Generated cocoa has a facing, valid jungle log");
                }
                vines |= s.is(Blocks.VINE);
            }
        }
        test.assertTrue(cocoa && vines, "Small tree decorators: cocoa=" + cocoa + ", vines=" + vines);
        var large = origin.offset(0, 0, -14);
        soil(level, large, 5);
        test.assertTrue(megaTree.place(level, generator, RandomSource.create(22), large), "Mega jungle tree grows on PRIM grass");
        test.assertTrue(level.getBlockState(large).is(com.foam.relict.ecology.ClassicJungleWood.LOG.get())
                && level.getBlockState(large.east()).is(com.foam.relict.ecology.ClassicJungleWood.LOG.get())
                && level.getBlockState(large.south()).is(com.foam.relict.ecology.ClassicJungleWood.LOG.get())
                && level.getBlockState(large.south().east()).is(com.foam.relict.ecology.ClassicJungleWood.LOG.get()), "Mega jungle trunk has four historical jungle logs");
        var clearing = origin.offset(19, 0, -14);
        soil(level, clearing, 8);
        test.assertTrue(melon.place(level, generator, RandomSource.create(12), clearing), "Ground melon patch placed");
        boolean fern = false, shortGrass = false, sawMelon = false;
        for (int i = 0; i < 4; i++) grass.place(level, generator, RandomSource.create(93 + i), clearing);
        for (var pos : BlockPos.betweenClosed(clearing.offset(-8, -1, -8), clearing.offset(8, 2, 8))) {
            var s = level.getBlockState(pos);
            if (s.is(BetaContent.MELON.get())) {
                sawMelon = true;
                test.assertTrue(level.getBlockState(pos.below()).is(ModBlocks.GRASS_BLOCK.get()), "PRIM melon has valid ground underneath");
                var loot = Block.getDrops(s, level, pos, null);
                test.assertTrue(loot.size() == 1 && loot.getFirst().is(BetaContent.MELON_SLICE.get())
                        && loot.getFirst().getCount() >= 3 && loot.getFirst().getCount() <= 7, "Normal break drops 3–7 PRIM melon slices");
            }
            fern |= s.is(Blocks.FERN);
            shortGrass |= s.is(Blocks.SHORT_GRASS);
        }
        test.assertTrue(fern && shortGrass && sawMelon, "Fern, short grass and melon generated in clearing");
    }

    private static void soil(ServerLevel level, BlockPos center, int radius) {
        for (var pos : BlockPos.betweenClosed(center.offset(-radius, -1, -radius), center.offset(radius, -1, radius)))
            level.setBlock(pos, ModBlocks.GRASS_BLOCK.get().defaultBlockState(), 2);
    }

    private static int ammo(DispenserBlockEntity dispenser) {
        int count = 0;
        for (int slot = 0; slot < dispenser.getContainerSize(); slot++) {
            var stack = dispenser.getItem(slot);
            if (stack.is(Items.ARROW)) count += stack.getCount();
        }
        return count;
    }

    private static void pull(ServerLevel level, BlockPos pos) {
        var state = level.getBlockState(pos);
        ((LeverBlock)state.getBlock()).pull(state, level, pos, null);
    }
}
