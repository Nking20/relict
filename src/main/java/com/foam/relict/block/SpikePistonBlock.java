package com.foam.relict.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;

/** A stationary redstone-powered trap inspired by the unreleased spike piston. */
public final class SpikePistonBlock extends DirectionalBlock {
    public static final BooleanProperty EXTENDED = BlockStateProperties.EXTENDED;
    public static final float DAMAGE = 3.0F;
    private static final int DAMAGE_INTERVAL = 10;

    public SpikePistonBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(EXTENDED, false));
    }

    @Override protected MapCodec<SpikePistonBlock> codec() { return simpleCodec(SpikePistonBlock::new); }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, EXTENDED);
    }

    @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        super.onPlace(state, level, pos, oldState, moved);
        if (level instanceof ServerLevel server && !oldState.is(this)) updateExtension(server, pos, state);
    }

    @Override protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor,
                                              BlockPos neighborPos, boolean moved) {
        if (level instanceof ServerLevel server) updateExtension(server, pos, state);
    }

    private boolean updateExtension(ServerLevel level, BlockPos pos, BlockState state) {
        BlockPos front = pos.relative(state.getValue(FACING));
        boolean extended = level.hasNeighborSignal(pos) && level.getBlockState(front).isAir();
        if (extended != state.getValue(EXTENDED)) {
            level.setBlock(pos, state.setValue(EXTENDED, extended), Block.UPDATE_ALL);
            level.playSound(null, pos, extended ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT,
                    SoundSource.BLOCKS, 0.5F, 0.85F);
            if (extended) level.scheduleTick(pos, this, 1);
        }
        return extended;
    }

    @Override protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!updateExtension(level, pos, state)) return;
        AABB contact = new AABB(pos.relative(state.getValue(FACING))).deflate(0.0625);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, contact, LivingEntity::isAlive)) {
            entity.hurt(level.damageSources().cactus(), DAMAGE);
        }
        level.scheduleTick(pos, this, DAMAGE_INTERVAL);
    }
}
