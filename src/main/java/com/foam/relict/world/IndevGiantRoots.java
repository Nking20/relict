package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class IndevGiantRoots extends TreeDecorator {
    private static final MapCodec<IndevGiantRoots> CODEC = MapCodec.unit(IndevGiantRoots::new);
    private static final TreeDecoratorType<IndevGiantRoots> TYPE = new TreeDecoratorType<>(CODEC);

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TREE_DECORATOR_TYPE,
                ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "indev_giant_roots"), () -> TYPE);
    }

    @Override
    protected TreeDecoratorType<?> type() { return TYPE; }

    @Override
    public void place(Context context) {
        if (context.logs().isEmpty()) return;
        var base = context.logs().getFirst();
        var state = ModBlocks.OAK_LOG.get().defaultBlockState();
        // Broaden the base on two sides where the soil supports it; keep the tall single stem.
        var side = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
        for (var direction : new Direction[]{side, side.getClockWise()}) {
            var foot = base.relative(direction);
            if (!context.isAir(foot) || !context.level().isStateAtPosition(foot.below(), soil -> soil.is(BlockTags.DIRT))) continue;
            context.setBlock(foot, state.setValue(RotatedPillarBlock.AXIS, direction.getAxis()));
            if (context.isAir(foot.above())) context.setBlock(foot.above(), state);
        }
    }
}
