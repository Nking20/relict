package com.foam.relict.april;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MobTrophyBlock extends BaseEntityBlock {
    private static final MapCodec<MobTrophyBlock> CODEC = simpleCodec(MobTrophyBlock::new);
    public static final EnumProperty<MobTrophy.Grade> GRADE = EnumProperty.create("grade", MobTrophy.Grade.class);
    private static final VoxelShape BASE = box(2, 0, 2, 14, 4, 14);

    public MobTrophyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GRADE, MobTrophy.Grade.GRASS)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<MobTrophyBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GRADE, BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var data = MobTrophy.displayData(context.getItemInHand());
        return defaultBlockState().setValue(GRADE, data == null ? MobTrophy.Grade.GRASS : data.grade())
                .setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MobTrophyBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return BASE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MobTrophyBlockEntity trophy) || trophy.data() == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) trophy.playSound();
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
