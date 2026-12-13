package com.foam.relict.block;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.PotatoIslandBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CarrotBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.PotatoBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Independent crops and soil; hoe actions only change relict blocks. */
@EventBusSubscriber(modid = RelictMod.MODID)
public final class OldCrops {
    private OldCrops() {
    }

    public static final class Wheat extends CropBlock {
        public Wheat(BlockBehaviour.Properties properties) { super(properties); }
        @Override
        protected ItemLike getBaseSeedId() { return ModItems.WHEAT_SEEDS.get(); }
    }

    public static final class Carrots extends CarrotBlock {
        public Carrots(BlockBehaviour.Properties properties) { super(properties); }
        @Override
        protected ItemLike getBaseSeedId() { return ModItems.CARROT.get(); }
    }

    public static final class Potatoes extends PotatoBlock {
        public Potatoes(BlockBehaviour.Properties properties) { super(properties); }
        @Override
        protected ItemLike getBaseSeedId() { return ModItems.POTATO.get(); }
        @Override
        protected boolean mayPlaceOn(BlockState soil, BlockGetter level, BlockPos pos) {
            return soil.is(PotatoIslandBlocks.FARMLAND.get()) || super.mayPlaceOn(soil, level, pos);
        }
    }

    public static final class Farmland extends FarmBlock {
        public Farmland(BlockBehaviour.Properties properties) { super(properties); }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().canSurvive(context.getLevel(), context.getClickedPos())
                    ? defaultBlockState() : dirt(defaultBlockState());
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (!state.canSurvive(level, pos)) toOldDirt(null, state, level, pos);
        }

        @Override
        protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            boolean hydrated = level.isRainingAt(pos.above());
            if (!hydrated) {
                for (BlockPos water : BlockPos.betweenClosed(pos.offset(-4, 0, -4), pos.offset(4, 1, 4))) {
                    if (level.getFluidState(water).is(FluidTags.WATER)) { hydrated = true; break; }
                }
            }
            int moisture = state.getValue(MOISTURE);
            if (hydrated) {
                if (moisture < 7) level.setBlock(pos, state.setValue(MOISTURE, 7), 2);
            } else if (moisture > 0) {
                level.setBlock(pos, state.setValue(MOISTURE, moisture - 1), 2);
            } else if (!level.getBlockState(pos.above()).is(BlockTags.MAINTAINS_FARMLAND)) {
                toOldDirt(null, state, level, pos);
            }
        }

        @Override
        public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float distance) {
            if (!level.isClientSide && CommonHooks.onFarmlandTrample(level, pos,
                    dirt(state), distance, entity)) {
                toOldDirt(entity, state, level, pos);
            }
            entity.causeFallDamage(distance, 1.0F, level.damageSources().fall());
        }

        private static void toOldDirt(Entity entity, BlockState state, Level level, BlockPos pos) {
            BlockState dirt = Block.pushEntitiesUp(state, dirt(state), level, pos);
            level.setBlockAndUpdate(pos, dirt);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(entity, dirt));
        }

        private static BlockState dirt(BlockState state) {
            return state.is(PotatoIslandBlocks.FARMLAND.get()) ? PotatoIslandBlocks.TERRE.get().defaultBlockState()
                    : ModBlocks.DIRT.get().defaultBlockState();
        }
    }

    @SubscribeEvent
    public static void onSoilToolUse(BlockEvent.BlockToolModificationEvent event) {
        var ability = event.getItemAbility();
        if (ability != ItemAbilities.HOE_TILL && ability != ItemAbilities.SHOVEL_FLATTEN) return;
        var context = event.getContext();
        if (context.getClickedFace() == Direction.DOWN || !context.getLevel().isEmptyBlock(context.getClickedPos().above())) return;
        var state = event.getState();
        boolean potatoSoil = state.is(PotatoIslandBlocks.TERRE.get()) || state.is(PotatoIslandBlocks.PEELGRASS.get())
                || state.is(PotatoIslandBlocks.CORRUPTED.get());
        if (ability == ItemAbilities.SHOVEL_FLATTEN) {
            if (potatoSoil) event.setFinalState(PotatoIslandBlocks.PATH.get().defaultBlockState());
        } else if (potatoSoil || state.is(PotatoIslandBlocks.PATH.get())) {
            event.setFinalState(PotatoIslandBlocks.FARMLAND.get().defaultBlockState());
        } else if (state.is(ModBlocks.GRASS_BLOCK.get()) || state.is(ModBlocks.DIRT.get())) {
            event.setFinalState(ModBlocks.FARMLAND.get().defaultBlockState());
        }
    }
}
