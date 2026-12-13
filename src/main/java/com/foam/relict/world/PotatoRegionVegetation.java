package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class PotatoRegionVegetation extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "potato_region_vegetation");
    private static final ResourceLocation TREE = ID.withPath("potato_region_tree");
    private static final ResourceLocation TALL_TREE = ID.withPath("potato_region_tall_tree");
    private static final String[] ARBORETUM_TREES = {"oak", "fancy_oak", "birch", "spruce", "pine",
            "acacia", "cherry", "jungle_tree", "huge_red_mushroom", "huge_brown_mushroom"};

    private PotatoRegionVegetation() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.FEATURE, ID, PotatoRegionVegetation::new);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var pos = context.origin();
        var random = context.random();
        var ground = level.getBlockState(pos.below());
        if (!level.isEmptyBlock(pos) || !isRegionalGround(ground)) return false;
        var id = level.getBiome(pos).unwrapKey().orElseThrow().location();
        if (!PotatoRegion.isPotatoBiome(id)) return false;
        int chance = random.nextInt(48);
        return switch (id.getPath()) {
            case "potato_fields" -> chance == 0 ? tree(context, TREE)
                    : chance == 1 ? patch(context)
                    : plant(context, (chance < 32 ? PotatoIslandBlocks.SPROUTS.get() : Blocks.SHORT_GRASS).defaultBlockState());
            case "potato_arboretum" -> {
                if (chance < 22) {
                    var species = chance < 4 ? TREE : ResourceLocation.withDefaultNamespace(
                            ARBORETUM_TREES[random.nextInt(ARBORETUM_TREES.length)]);
                    yield tree(context, species);
                }
                yield plant(context, (chance < 34 ? PotatoIslandBlocks.SPROUTS.get()
                        : chance < 40 ? Blocks.FERN : Blocks.ALLIUM).defaultBlockState());
            }
            case "potato_corruption" -> chance < 11 ? tree(context, chance == 0 ? TALL_TREE : TREE)
                    : plant(context, (chance < 43 ? PotatoIslandBlocks.SPROUTS.get() : PotatoIslandBlocks.VICIOUS.get())
                    .defaultBlockState());
            case "potato_hash" -> chance < 3 ? column(context)
                    : chance < 10 && plant(context, Blocks.DEAD_BUSH.defaultBlockState());
            case "potato_wasteland" -> chance == 0 ? pool(context)
                    : chance == 1 ? tree(context, TREE)
                    : chance < 7 && plant(context, Blocks.BROWN_MUSHROOM.defaultBlockState());
            default -> false;
        };
    }

    private static boolean isRegionalGround(BlockState state) {
        return state.is(PotatoIslandBlocks.PEELGRASS.get()) || state.is(PotatoIslandBlocks.CORRUPTED.get())
                || state.is(PotatoIslandBlocks.TERRE.get()) || state.is(PotatoIslandBlocks.GRAVTATER.get())
                || state.is(PotatoIslandBlocks.GRAY_PEELS.get()) || state.is(PotatoIslandBlocks.GREEN_PEELS.get())
                || state.is(PotatoIslandBlocks.LIME_PEELS.get());
    }

    private static boolean tree(FeaturePlaceContext<NoneFeatureConfiguration> context, ResourceLocation id) {
        var configured = context.level().registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id);
        return configured != null && configured.place(context.level(), context.chunkGenerator(), context.random(), context.origin());
    }

    private static boolean plant(FeaturePlaceContext<NoneFeatureConfiguration> context, BlockState plant) {
        return plant.canSurvive(context.level(), context.origin()) && context.level().setBlock(context.origin(), plant, 2);
    }

    private static boolean patch(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var pos = context.origin();
        for (var at : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (!level.isEmptyBlock(at) || !level.getBlockState(at.below()).is(PotatoIslandBlocks.PEELGRASS.get())) return false;
        }
        level.setBlock(pos.below(), Blocks.WATER.defaultBlockState(), 2);
        var soil = PotatoIslandBlocks.FARMLAND.get().defaultBlockState().setValue(FarmBlock.MOISTURE, 7);
        for (var at : BlockPos.betweenClosed(pos.offset(-1, 0, -1), pos.offset(1, 0, 1))) {
            if (at.equals(pos)) continue;
            level.setBlock(at.below(), soil, 2);
            level.setBlock(at, ModBlocks.POTATOES.get().defaultBlockState()
                    .setValue(CropBlock.AGE, 2 + context.random().nextInt(6)), 2);
        }
        return true;
    }

    private static boolean column(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var pos = context.origin();
        int height = 1 + context.random().nextInt(3);
        for (int y = 0; y <= height; y++) {
            if (!level.isEmptyBlock(pos.above(y))) return false;
        }
        for (int y = 0; y < height; y++) {
            level.setBlock(pos.above(y), PotatoIslandBlocks.LIME_PEELS.get().defaultBlockState(), 2);
        }
        return level.setBlock(pos.above(height), PotatoIslandBlocks.VICIOUS.get().defaultBlockState(), 2);
    }

    private static boolean pool(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var pos = context.origin();
        int radius = 2 + context.random().nextInt(3);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) continue;
                var at = pos.offset(x, 0, z);
                if (!level.isEmptyBlock(at) || !isRegionalGround(level.getBlockState(at.below()))) return false;
            }
        }
        var poolWater = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.WATERLOGGED, true);
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                int distance = x * x + z * z;
                if (distance > radius * radius) continue;
                var at = pos.offset(x, -1, z);
                boolean inside = distance <= (radius - 1) * (radius - 1);
                level.setBlock(at, inside ? poolWater : Blocks.SLIME_BLOCK.defaultBlockState(), 2);
                if (inside) level.setBlock(at.below(), poolWater, 2);
            }
        }
        return true;
    }
}
