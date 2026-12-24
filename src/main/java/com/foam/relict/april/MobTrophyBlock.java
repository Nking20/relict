package com.foam.relict.april;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class MobTrophyBlock extends BaseEntityBlock {
    private static final MapCodec<MobTrophyBlock> CODEC = simpleCodec(MobTrophyBlock::new);
    public static final EnumProperty<MobTrophy.Grade> GRADE = EnumProperty.create("grade", MobTrophy.Grade.class);
    public static final BooleanProperty SHOW_BASE = BooleanProperty.create("show_base");
    private static final VoxelShape FIGURE = box(3, 0, 3, 13, 9, 13);
    private static final VoxelShape FIGURE_COLLISION = box(4, 0, 4, 12, 3, 12);
    private static final VoxelShape BASE = box(2, 0, 2, 14, 4, 14);

    public MobTrophyBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(GRADE, MobTrophy.Grade.GRASS)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH).setValue(SHOW_BASE, true));
    }

    @Override
    protected MapCodec<MobTrophyBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GRADE, SHOW_BASE, BlockStateProperties.HORIZONTAL_FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        var data = MobTrophy.displayData(context.getItemInHand());
        return displayState(defaultBlockState(), data)
                .setValue(BlockStateProperties.HORIZONTAL_FACING, context.getHorizontalDirection().getOpposite());
    }

    static BlockState displayState(BlockState state, MobTrophy.Data data) {
        boolean hasFigure = data != null && BuiltInRegistries.ENTITY_TYPE.containsKey(data.subject());
        return state.setValue(GRADE, hasFigure ? data.grade() : MobTrophy.Grade.GRASS)
                .setValue(SHOW_BASE, !hasFigure || data.showBase());
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof MobTrophyBlockEntity trophy) trophy.updateDisplay();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MobTrophyBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SHOW_BASE) ? BASE : FIGURE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(SHOW_BASE) ? BASE : FIGURE_COLLISION;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof MobTrophyBlockEntity trophy
                ? trophy.displayStack() : super.getCloneItemStack(level, pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                            Player player, InteractionHand hand, BlockHitResult hit) {
        if ((stack.is(ItemTags.PICKAXES) || stack.getItem() instanceof PickaxeItem)
                && level.getBlockEntity(pos) instanceof MobTrophyBlockEntity trophy
                && trophy.data() != null && MobTrophy.validSubject(trophy.data().subject())) {
            if (!level.isClientSide) trophy.toggleBase();
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MobTrophyBlockEntity trophy) || trophy.data() == null) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) trophy.playSound();
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
