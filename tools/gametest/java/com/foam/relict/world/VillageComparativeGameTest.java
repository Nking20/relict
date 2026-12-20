package com.foam.relict.world;

import com.mojang.serialization.JsonOps;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_village_comparison_test")
@PrefixGameTestTemplate(false)
public final class VillageComparativeGameTest {
    private static final long SEED = 0L;

    @GameTest(template = "survival_update", timeoutTicks = 600)
    public static void seedZeroVillageComparison(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var registry = old.registryAccess();
        // Clone the entire actual dimension generator config before binding seed zero.
        // Never reseed the live level (whose runner seed can differ).
        var ops = RegistryOps.create(JsonOps.INSTANCE, registry);
        var codec = OldWorldChunkGenerator.CODEC.codec();
        var data = codec.encodeStart(ops, (OldWorldChunkGenerator) old.getChunkSource().getGenerator()).getOrThrow();
        var generator = codec.parse(ops, data).getOrThrow();
        var noise = registry.registryOrThrow(Registries.NOISE_SETTINGS)
                .getHolder(FarmsteadStructure.id("old_world")).orElseThrow();
        var random = RandomState.create(noise.value(), registry.lookupOrThrow(Registries.NOISE), SEED);
        var state = generator.createState(registry.lookupOrThrow(Registries.STRUCTURE_SET), random, SEED);
        test.assertTrue(state.getLevelSeed() == SEED, "The structure state must actually use seed zero");
        var ordinary = new Survey(old, generator, state, random, "old_village", "old_villages");
        ordinary.sweep(0, 0, 9);
        ordinary.report();
        var potato = new Survey(old, generator, state, random, "potato_village", "potato_village");
        for (int x=-1; x<=1; x++) for (int z=-1; z<=1; z++) {
            int cx = Math.floorDiv((x * PotatoRegion.SPACING + PotatoRegion.SPACING / 2) >> 4, potato.grid.spacing());
            int cz = Math.floorDiv((z * PotatoRegion.SPACING + PotatoRegion.SPACING / 2) >> 4, potato.grid.spacing());
            potato.sweep(cx, cz, 4);
        }
        potato.report();
        test.assertTrue(ordinary.eligible > 0 && potato.eligible > 0, "Both placement grids were sampled");
        test.succeed();
    }

    private static final class Survey {
        final ServerLevel level;
        final OldWorldChunkGenerator generator;
        final net.minecraft.world.level.chunk.ChunkGeneratorStructureState state;
        final RandomState random;
        final String name;
        final net.minecraft.world.level.levelgen.structure.Structure structure;
        final RandomSpreadStructurePlacement grid;
        final Map<String, Integer> legalBiomes = new TreeMap<>(), keptBiomes = new TreeMap<>();
        int candidates, eligible, legal, kept, compact, abandoned, workshops;

        Survey(ServerLevel level, OldWorldChunkGenerator generator,
               net.minecraft.world.level.chunk.ChunkGeneratorStructureState state, RandomState random,
               String name, String setName) {
            this.level = level;
            this.generator = generator;
            this.state = state;
            this.random = random;
            this.name = name;
            var registry = level.registryAccess();
            this.structure = registry.registryOrThrow(Registries.STRUCTURE).get(FarmsteadStructure.id(name));
            this.grid = (RandomSpreadStructurePlacement) registry.registryOrThrow(Registries.STRUCTURE_SET)
                    .get(FarmsteadStructure.id(setName)).placement();
        }

        void sweep(int cx, int cz, int radius) {
            var registry = level.registryAccess();
            var biomes = registry.registryOrThrow(Registries.BIOME);
            for (int x = cx - radius; x <= cx + radius; x++) for (int z = cz - radius; z <= cz + radius; z++) {
                ChunkPos cp = grid.getPotentialStructureChunk(SEED, x * grid.spacing(), z * grid.spacing());
                candidates++;
                if (!grid.isStructureChunk(state,cp.x,cp.z)) continue;
                eligible++;
                var candidate = structure.generate(registry,generator,generator.getBiomeSource(),random,level.getStructureManager(),
                        SEED,cp,0,level,structure.biomes()::contains);
                if (!candidate.isValid()) continue;
                legal++;
                legalBiomes.merge(biomeAt(cp), 1, Integer::sum);
                // Invalid candidates cannot survive placement; run the real final structure-start entry for every legal candidate.
                var chunk = new ProtoChunk(cp,UpgradeData.EMPTY,level,biomes,null);
                generator.createStructures(registry,state,level.structureManager(),chunk,level.getStructureManager());
                var actual = chunk.getStartForStructure(structure);
                if (actual == null || !actual.isValid()) continue;
                kept++;
                keptBiomes.merge(biomeAt(cp), 1, Integer::sum);
                boolean hasCompact=false, hasAbandoned=false, hasWorkshop=false;
                for (var piece : actual.getPieces()) {
                    var tag=piece.createTag(null);
                    hasCompact |= tag.contains("Kind") && tag.getInt("Kind")==8;
                    hasAbandoned |= tag.getBoolean("Abandoned");
                    hasWorkshop |= tag.getBoolean("Workshop");
                }
                if (hasCompact) compact++;
                if (hasAbandoned) abandoned++;
                if (hasWorkshop) workshops++;
            }
        }

        private String biomeAt(ChunkPos cp) {
            int x=cp.getMiddleBlockX(), z=cp.getMiddleBlockZ();
            int y=generator.getBaseHeight(x,z,Heightmap.Types.WORLD_SURFACE_WG,level,random)-1;
            return generator.getBiomeSource().getNoiseBiome(x>>2,y>>2,z>>2,random.sampler())
                    .unwrapKey().orElseThrow().location().toString();
        }

        void report() {
            System.out.printf("RELICT_VILLAGE_COMPARATIVE seed=%d structure=%s spacing=%d candidates=%d placement=%d legal=%d retained=%d normal=%d compact=%d abandoned=%d workshops=%d legalBiomes=%s retainedBiomes=%s%n",
                    SEED,name,grid.spacing(),candidates,eligible,legal,kept,kept-abandoned,compact,abandoned,workshops,legalBiomes,keptBiomes);
        }
    }
}
