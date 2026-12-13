package com.foam.relict.prim;

import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class ClassicGearBlock extends Block {
    public static final MapCodec<ClassicGearBlock> CODEC = simpleCodec(ClassicGearBlock::new);
    public static final DirectionProperty FACING = DirectionProperty.create("facing", face -> face != Direction.DOWN);
    private static final Map<Direction, BooleanProperty> SIDE = Map.of(
            Direction.NORTH, BooleanProperty.create("north"), Direction.SOUTH, BooleanProperty.create("south"),
            Direction.EAST, BooleanProperty.create("east"), Direction.WEST, BooleanProperty.create("west"));
    private static final Map<Direction, VoxelShape> OUTLINES = Map.of(
            Direction.UP, box(0, 0, 0, 16, 1, 16),
            Direction.NORTH, box(0, 0, 15, 16, 16, 16),
            Direction.SOUTH, box(0, 0, 0, 16, 16, 1),
            Direction.EAST, box(0, 0, 0, 1, 16, 16),
            Direction.WEST, box(15, 0, 0, 16, 16, 16));

    public ClassicGearBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(FACING, Direction.UP);
        for (BooleanProperty property : SIDE.values()) state = state.setValue(property, false);
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<ClassicGearBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
        SIDE.values().forEach(property -> builder.add(property));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction face = context.getClickedFace();
        if (face == Direction.DOWN) return null;
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(FACING, face);
        if (!state.canSurvive(context.getLevel(), pos)) return null;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            state = updateSecondary(state, context.getLevel(), pos, side);
        }
        return state;
    }

    private static boolean supported(LevelReader level, BlockPos pos, Direction face) {
        BlockPos support = pos.relative(face.getOpposite());
        return level.getBlockState(support).isFaceSturdy(level, support, face);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return supported(level, pos, state.getValue(FACING));
    }

    private static BlockState updateSecondary(BlockState state, LevelReader level, BlockPos pos, Direction face) {
        return state.setValue(SIDE.get(face), face != state.getValue(FACING) && supported(level, pos, face));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level,
                                     BlockPos pos, BlockPos neighborPos) {
        Direction face = side.getOpposite();
        if (face == state.getValue(FACING) && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return SIDE.containsKey(face) ? updateSecondary(state, level, pos, face) : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape outline = OUTLINES.get(state.getValue(FACING));
        for (Direction face : Direction.Plane.HORIZONTAL) {
            if (state.getValue(SIDE.get(face))) outline = Shapes.or(outline, OUTLINES.get(face));
        }
        return outline;
    }
}
