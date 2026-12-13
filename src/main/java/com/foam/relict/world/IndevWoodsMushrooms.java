package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class IndevWoodsMushrooms extends Feature<NoneFeatureConfiguration> {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "indev_woods_mushrooms");
    private static final ResourceLocation WOODS = ID.withPath("indev_woods");

    private IndevWoodsMushrooms() { super(NoneFeatureConfiguration.CODEC); }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.FEATURE, ID, IndevWoodsMushrooms::new);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var random = context.random();
        var origin = context.origin();
        var plant = (random.nextInt(3) == 0 ? com.foam.relict.historical.RelictExtras.RED_MUSHROOM.get()
                : com.foam.relict.historical.RelictExtras.BROWN_MUSHROOM.get()).defaultBlockState();
        var pos = new BlockPos.MutableBlockPos();
        var probe = new BlockPos.MutableBlockPos();
        int placed = 0;
        // Lighting is populated after decoration. Use the nearby canopy as the pre-light shade check.
        for (int i = 0; i < 18 && placed < 4; i++) {
            int x = origin.getX() + random.nextInt(9) - 4, z = origin.getZ() + random.nextInt(9) - 4;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            pos.set(x, y, z);
            if (!level.isEmptyBlock(pos) || !level.getBlockState(probe.set(x, y - 1, z)).is(BlockTags.DIRT)
                    || !level.getBiome(pos).is(WOODS) || !plant.canSurvive(level, pos)) continue;
            if (!inShade(level, pos, probe)) continue;
            if (level.setBlock(pos, plant, 2)) placed++;
        }
        return placed > 0;
    }

    private static boolean inShade(WorldGenLevel level, BlockPos pos, BlockPos.MutableBlockPos probe) {
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (Math.abs(dx) + Math.abs(dz) > 3) continue;
            int x = pos.getX() + dx, z = pos.getZ() + dz;
            int roof = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
            if (roof < pos.getY() + 2 || !level.getBlockState(probe.set(x, roof, z)).is(ModBlocks.OAK_LEAVES.get())) return false;
        }
        return true;
    }
}
