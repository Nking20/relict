package com.foam.relict.qa;

import com.foam.relict.RelictMod;
import com.foam.relict.ecology.EcologyContent;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.ReleaseValidationGameTest;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_flower_test")
@PrefixGameTestTemplate(false)
@EventBusSubscriber(modid = RelictMod.MODID)
public final class FlowerWorldgenGameTest {
    private static final int RADIUS = 4;
    private static final List<String> BIOMES = List.of("old_plains", "old_forest", "old_birch_forest");
    private static final List<ChunkPos> ANCHORS = List.of(new ChunkPos(0, 0), new ChunkPos(72, -72), new ChunkPos(-72, 72));

    @GameTest(template = "patch_sample", timeoutTicks = 400)
    public static void sampleFreshOldWorldChunks(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var pot = ((FlowerPotBlock) Blocks.FLOWER_POT).getFullPotsView().get(id("paeonia"));
        test.assertTrue(pot != null && pot.get() == EcologyContent.POTTED_PAEONIA.get(),
                "The vanilla flower pot accepts paeonia");

        var totals = survey(level, test::assertTrue);
        test.assertTrue(totals.buttercup() > totals.paeonia(), "Buttercups occur more often across the surveyed chunks: " + totals);
        test.assertTrue(totals.buttercup() <= totals.paeonia() * 2, "Buttercups remain within twice the paeonia density: " + totals);
        test.assertTrue(totals.clustered() * 2 >= totals.buttercup(), "Most buttercups have another flower nearby: " + totals);
        test.succeed();
    }

    @SubscribeEvent
    public static void surveyDedicatedSeed(ServerStartedEvent event) {
        if (!Boolean.getBoolean("relict.qa.flowerSurvey")) return;
        var server = event.getServer();
        try {
            var old = server.getLevel(OldWorldKeys.OLD_WORLD);
            ReleaseValidationGameTest.logMonolithSample(old);
            survey(old, (valid, message) -> {
                if (!valid) throw new IllegalStateException(message);
            });
        } finally {
            server.halt(false);
        }
    }

    private static Sample survey(ServerLevel level, BiConsumer<Boolean, String> check) {
        var totals = new Sample(0, 0, 0);
        for (String biome : BIOMES) {
            var key = ResourceKey.create(Registries.BIOME, id(biome));
            var interior = new ArrayList<ChunkPos>();
            var subtotal = new Sample(0, 0, 0);
            for (var anchor : ANCHORS) {
                var center = findInterior(level, key, anchor, interior);
                interior.add(center);
                var sample = sample(check, level, key, center);
                System.out.printf("Relict flower sample seed=%d biome=%s center=%s chunks=%d paeonia=%d buttercup=%d clustered=%d%n",
                        level.getSeed(), biome, center, (2 * RADIUS + 1) * (2 * RADIUS + 1),
                        sample.paeonia(), sample.buttercup(), sample.clustered());
                subtotal = subtotal.plus(sample);
            }
            check.accept(subtotal.paeonia() > 0 && subtotal.buttercup() > 0, "Both flowers generated in " + biome + ": " + subtotal);
            totals = totals.plus(subtotal);
        }
        System.out.printf("Relict flower aggregate seed=%d paeonia=%d buttercup=%d clustered=%d%n",
                level.getSeed(), totals.paeonia(), totals.buttercup(), totals.clustered());
        return totals;
    }

    private static ChunkPos findInterior(ServerLevel level, ResourceKey<Biome> biome, ChunkPos anchor, List<ChunkPos> sampled) {
        var source = level.getChunkSource().getGenerator().getBiomeSource();
        var sampler = level.getChunkSource().randomState().sampler();
        ChunkPos nearest = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int x = -192; x <= 192; x += 6) {
            for (int z = -192; z <= 192; z += 6) {
                int dx = x - anchor.x, dz = z - anchor.z;
                int distance = dx * dx + dz * dz;
                if (distance >= bestDistance || !source.getNoiseBiome(x * 4 + 2, 17, z * 4 + 2, sampler).is(biome)) {
                    continue;
                }
                var candidate = new ChunkPos(x, z);
                if (sampled.stream().anyMatch(p -> p.getChessboardDistance(candidate) <= 2 * RADIUS)) continue;
                int edge = (RADIUS + 1) * 4;
                int quartX = x * 4 + 2;
                int quartZ = z * 4 + 2;
                if (source.getNoiseBiome(quartX - edge, 17, quartZ - edge, sampler).is(biome)
                        && source.getNoiseBiome(quartX - edge, 17, quartZ + edge, sampler).is(biome)
                        && source.getNoiseBiome(quartX + edge, 17, quartZ - edge, sampler).is(biome)
                        && source.getNoiseBiome(quartX + edge, 17, quartZ + edge, sampler).is(biome)) {
                    nearest = candidate;
                    bestDistance = distance;
                }
            }
        }
        if (nearest == null) {
            throw new IllegalStateException("No interior site for " + biome.location());
        }
        return nearest;
    }

    private static Sample sample(BiConsumer<Boolean, String> check, ServerLevel level, ResourceKey<Biome> biome, ChunkPos center) {
        var paeonia = EcologyContent.PAEONIA.get();
        var buttercup = EcologyContent.BUTTERCUP.get();
        Set<BlockPos> buttercups = new HashSet<>();
        int paeonias = 0;
        for (int cx = center.x - RADIUS; cx <= center.x + RADIUS; cx++) {
            for (int cz = center.z - RADIUS; cz <= center.z + RADIUS; cz++) {
                var chunk = level.getChunk(cx, cz);
                var sections = chunk.getSections();
                for (int i = 0; i < sections.length; i++) {
                    var section = sections[i];
                    if (!section.maybeHas(state -> state.is(paeonia) || state.is(buttercup))) {
                        continue;
                    }
                    int baseY = chunk.getSectionYFromSectionIndex(i) * 16;
                    for (int y = 0; y < 16; y++) {
                        for (int x = 0; x < 16; x++) {
                            for (int z = 0; z < 16; z++) {
                                var state = section.getBlockState(x, y, z);
                                if (!state.is(paeonia) && !state.is(buttercup)) {
                                    continue;
                                }
                                var pos = new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z);
                                if (!level.getBiome(pos).is(biome)) {
                                    continue;
                                }
                                check.accept(state.canSurvive(level, pos), "Generated flower can grow at " + pos);
                                if (state.is(paeonia)) {
                                    paeonias++;
                                } else {
                                    buttercups.add(pos);
                                }
                            }
                        }
                    }
                }
            }
        }
        int clustered = 0;
        for (BlockPos flower : buttercups) {
            if (buttercups.stream().anyMatch(other -> !other.equals(flower) && other.distSqr(flower) <= 16)) {
                clustered++;
            }
        }
        return new Sample(paeonias, buttercups.size(), clustered);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("relict", path);
    }

    private record Sample(int paeonia, int buttercup, int clustered) {
        Sample plus(Sample other) {
            return new Sample(paeonia + other.paeonia, buttercup + other.buttercup, clustered + other.clustered);
        }
    }
}
