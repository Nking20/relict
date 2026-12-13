package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.expansion.ClassicSpawnerBlock;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** A small room under a giant oak crown with its floor fastened to an existing branch. */
@EventBusSubscriber(modid = RelictMod.MODID)
public final class AncientOakSpiderNest extends TreeDecorator {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "ancient_oak_spider_nest");
    private static final ResourceKey<LootTable> LOOT = ResourceKey.create(Registries.LOOT_TABLE, ID.withPath("chests/exploration_canopy"));
    private static final MapCodec<AncientOakSpiderNest> CODEC = Codec.floatRange(0, 1).fieldOf("chance")
            .xmap(AncientOakSpiderNest::new, nest -> nest.chance);
    private static final TreeDecoratorType<AncientOakSpiderNest> TYPE = new TreeDecoratorType<>(CODEC);
    private static final int MAX_BRANCHES = 24;
    private final float chance;

    private AncientOakSpiderNest(float chance) { this.chance = chance; }

    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TREE_DECORATOR_TYPE, ID, () -> TYPE);
    }

    @Override
    protected TreeDecoratorType<?> type() { return TYPE; }

    @Override
    public void place(Context context) {
        if (!(context.level() instanceof WorldGenLevel level) || context.logs().isEmpty()
                || context.random().nextFloat() >= chance) return;
        var foot = context.logs().getFirst();
        var branches = context.logs().stream().filter(log -> log.getY() >= foot.getY() + 18
                && Math.max(Math.abs(log.getX() - foot.getX()), Math.abs(log.getZ() - foot.getZ())) >= 4).toList();
        if (branches.isEmpty()) return;
        var leaves = new HashSet<>(context.leaves());
        var logs = new HashSet<>(context.logs());
        int first = context.random().nextInt(branches.size());
        for (int i = 0; i < Math.min(MAX_BRANCHES, branches.size()); i++) {
            var branch = branches.get((first + i) % branches.size());
            var side = Direction.Plane.HORIZONTAL.getRandomDirection(context.random());
            for (int turn = 0; turn < 4; turn++, side = side.getClockWise()) {
                var floor = branch.relative(side, 2).below();
                if (fits(level, floor, side, logs, leaves)) {
                    build(context, level, floor, side, logs);
                    return;
                }
            }
        }
    }

    private static boolean fits(WorldGenLevel level, BlockPos floor, Direction entrance,
                                Set<BlockPos> logs, Set<BlockPos> leaves) {
        int roofLeaves = 0;
        for (var pos : BlockPos.betweenClosed(floor.offset(-1, 3, -1), floor.offset(1, 3, 1))) {
            if (leaves.contains(pos)) roofLeaves++;
        }
        if (roofLeaves < 5) return false;
        for (var pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 0, 2))) {
            if (!canCarve(level, pos, leaves) && !logs.contains(pos)) return false;
        }
        for (var pos : BlockPos.betweenClosed(floor.offset(-1, 1, -1), floor.offset(1, 2, 1))) {
            if (!canCarve(level, pos, leaves)) return false;
        }
        return canCarve(level, floor.relative(entrance, 2).above(), leaves)
                && canCarve(level, floor.relative(entrance, 2).above(2), leaves);
    }

    private static boolean canCarve(WorldGenLevel level, BlockPos pos, Set<BlockPos> leaves) {
        if (level.isOutsideBuildHeight(pos) || !level.ensureCanWrite(pos)) return false;
        var state = level.getBlockState(pos);
        return state.isAir() || leaves.contains(pos) && state.is(BlockTags.LEAVES) && state.getFluidState().isEmpty();
    }

    private static void build(Context context, WorldGenLevel level, BlockPos floor, Direction entrance, Set<BlockPos> logs) {
        var planks = ModBlocks.OAK_PLANKS.get().defaultBlockState();
        for (var pos : BlockPos.betweenClosed(floor.offset(-2, 0, -2), floor.offset(2, 0, 2))) {
            if (!logs.contains(pos)) context.setBlock(pos.immutable(), planks);
        }
        var air = Blocks.AIR.defaultBlockState();
        for (var pos : BlockPos.betweenClosed(floor.offset(-1, 1, -1), floor.offset(1, 2, 1))) {
            context.setBlock(pos.immutable(), air);
        }
        context.setBlock(floor.relative(entrance, 2).above(), air);
        context.setBlock(floor.relative(entrance, 2).above(2), air);

        var cross = entrance.getClockWise();
        var spawnerPos = floor.relative(entrance.getOpposite()).relative(cross.getOpposite()).above();
        var chestPos = floor.relative(entrance.getOpposite()).relative(cross).above();
        context.setBlock(spawnerPos, ClassicExpansion.SPAWNER.get().defaultBlockState());
        if (level.getBlockEntity(spawnerPos) instanceof ClassicSpawnerBlock.Entity spawner) {
            spawner.setEntityId(HistoricalContent.CLASSIC_SPIDER.get(), context.random());
        }
        context.setBlock(chestPos, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, entrance));
        if (level.getBlockEntity(chestPos) instanceof RandomizableContainerBlockEntity chest) {
            chest.setLootTable(LOOT, level.getSeed() ^ chestPos.asLong());
        }
    }
}
