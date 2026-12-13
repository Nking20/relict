package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelSimulatedReader;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.foliageplacers.FoliagePlacer.FoliageAttachment;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacer;
import net.minecraft.world.level.levelgen.feature.trunkplacers.TrunkPlacerType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Broad tapered oak with buttress roots and a high, irregular crown. */
@EventBusSubscriber(modid = RelictMod.MODID)
public final class InfdevAncientOakTrunk extends TrunkPlacer {
    private static final MapCodec<InfdevAncientOakTrunk> CODEC =
            RecordCodecBuilder.mapCodec(i -> trunkPlacerParts(i).apply(i, InfdevAncientOakTrunk::new));
    private static final TrunkPlacerType<InfdevAncientOakTrunk> TYPE = new TrunkPlacerType<>(CODEC);

    private InfdevAncientOakTrunk(int baseHeight, int heightRandA, int heightRandB) {
        super(baseHeight, heightRandA, heightRandB);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TRUNK_PLACER_TYPE,
                ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "infdev_ancient_oak"), () -> TYPE);
    }

    @Override
    protected TrunkPlacerType<?> type() { return TYPE; }

    @Override
    public List<FoliageAttachment> placeTrunk(LevelSimulatedReader level, BiConsumer<BlockPos, BlockState> setter,
                                              RandomSource random, int height, BlockPos origin, TreeConfiguration config) {
        var wood = new LinkedHashMap<BlockPos, Direction.Axis>();
        // Root each column of the 3x3 foot. A one-block drop is allowed if there is real soil below.
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            var foot = origin.offset(x, 0, z);
            if (!hasSoil(level, foot.below())) {
                if (!hasSoil(level, foot.below(2)) || !add(level, wood, foot.below(), Direction.Axis.Y)) return List.of();
            }
            int end = x == 0 && z == 0 ? height
                    : x >= 0 && z >= 0 ? height * 3 / 4
                    : x == 0 || z == 0 ? height * 2 / 5 + 2 : height / 4 + 1;
            for (int y = 0; y < end; y++) if (!add(level, wood, foot.above(y), Direction.Axis.Y)) return List.of();
        }
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            var root = origin.relative(direction, 2);
            if (hasSoil(level, root.below()) && add(level, wood, root, direction.getAxis()) && random.nextBoolean()) {
                add(level, wood, root.above(), Direction.Axis.Y);
            }
        }

        var crowns = new ArrayList<FoliageAttachment>();
        crowns.add(new FoliageAttachment(origin.above(height - 2), 0, false));
        var first = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        int skipped = random.nextInt(4);
        for (int i = 0; i < 4; i++, first = first.getClockWise()) {
            // Three or four ascending branches at staggered heights and lengths.
            if (i == skipped && random.nextBoolean()) continue;
            int start = height / 2 + i * Math.max(2, height / 16) + random.nextInt(2);
            int length = 7 + random.nextInt(3);
            var side = random.nextBoolean() ? first.getClockWise() : first.getCounterClockWise();
            var branch = new LinkedHashMap<BlockPos, Direction.Axis>();
            var point = origin.above(start);
            for (int step = 1; step <= length; step++) {
                point = point.relative(first);
                if (!add(level, branch, point, first.getAxis())) break;
                // Double the first portion of the limb, thinning it as it rises.
                if (step <= 3 && !add(level, branch, point.below(), first.getAxis())) break;
                if (step == 3 || step == 5) {
                    point = point.relative(side);
                    if (!add(level, branch, point, side.getAxis())) break;
                }
                if (step > 1) {
                    point = point.above();
                    if (!add(level, branch, point, Direction.Axis.Y)) break;
                }
                if (step == length) {
                    branch.forEach(wood::putIfAbsent);
                    crowns.add(new FoliageAttachment(point, 0, false));
                }
            }
        }
        if (crowns.size() < 3) return List.of();

        for (var entry : wood.entrySet()) {
            setter.accept(entry.getKey(), config.trunkProvider.getState(random, entry.getKey())
                    .setValue(RotatedPillarBlock.AXIS, entry.getValue()));
        }
        return crowns;
    }

    private static boolean hasSoil(LevelSimulatedReader level, BlockPos pos) {
        return level.isStateAtPosition(pos, state -> state.is(BlockTags.DIRT));
    }

    private boolean add(LevelSimulatedReader level, Map<BlockPos, Direction.Axis> wood, BlockPos pos, Direction.Axis axis) {
        if (!validTreePos(level, pos) || !level.isFluidAtPosition(pos, fluid -> fluid.isEmpty())) return false;
        wood.putIfAbsent(pos, axis);
        return true;
    }
}
