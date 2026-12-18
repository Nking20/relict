package com.foam.relict.block;

import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModParticles;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.OldWorldTeleporter;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The two-block aperture attached to an album. */
public final class AlbumPortalBlock extends HorizontalDirectionalBlock implements Portal {
    public static final MapCodec<AlbumPortalBlock> CODEC = simpleCodec(AlbumPortalBlock::new);
    public static final int FRAME_HEIGHT = 4;
    private static final VoxelShape PLANE_X = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape PLANE_Z = box(6, 0, 0, 10, 16, 16);

    public AlbumPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER));
    }

    @Override
    protected MapCodec<AlbumPortalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BlockStateProperties.DOUBLE_BLOCK_HALF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? PLANE_X : PLANE_Z;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    private static BlockState part(Direction facing, DoubleBlockHalf half) {
        return ModBlocks.ALBUM_PORTAL.get().defaultBlockState().setValue(FACING, facing)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, half);
    }

    private static boolean open(Level level, BlockPos album, Direction facing) {
        if (isOpen(level, album)) return true;
        var lower = album.above();
        var upper = album.above(2);
        if (level.isOutsideBuildHeight(upper) || !level.getWorldBorder().isWithinBounds(upper)
                || !level.isEmptyBlock(lower) || !level.isEmptyBlock(upper)) return false;
        // Put both parts in place before notifying neighbors so a half can't see an incomplete gate.
        if (!level.setBlock(lower, part(facing, DoubleBlockHalf.LOWER), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE)) return false;
        if (!level.setBlock(upper, part(facing, DoubleBlockHalf.UPPER), UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE)) {
            level.removeBlock(lower, false);
            return false;
        }
        level.updateNeighborsAt(lower, ModBlocks.ALBUM_PORTAL.get());
        level.updateNeighborsAt(upper, ModBlocks.ALBUM_PORTAL.get());
        return true;
    }

    public static boolean canBuildFrame(Level level, BlockPos album, Direction facing) {
        var frame = frameBlock(level);
        for (var pos : framePositions(album, facing)) {
            if (!canUsePosition(level, pos) || !(level.isEmptyBlock(pos) || level.getBlockState(pos).is(frame))) return false;
        }
        if (!canUsePosition(level, album) || !canUsePosition(level, album.above())
                || !canUsePosition(level, album.above(2))) return false;
        return isOpen(level, album) || (level.isEmptyBlock(album.above()) && level.isEmptyBlock(album.above(2)));
    }

    public static boolean buildFrame(Level level, BlockPos album, Direction facing) {
        if (!canBuildFrame(level, album, facing) || !open(level, album, facing)) return false;
        for (var pos : framePositions(album, facing)) {
            if (level.isEmptyBlock(pos)) level.setBlockAndUpdate(pos, frameBlock(level).defaultBlockState());
        }
        return true;
    }

    public static Block frameBlock(Level level) {
        return level.dimension().equals(OldWorldKeys.OLD_WORLD) ? ModBlocks.COBBLESTONE.get() : Blocks.COBBLESTONE;
    }

    public static boolean canUsePosition(Level level, BlockPos pos) {
        return !level.isOutsideBuildHeight(pos) && level.getWorldBorder().isWithinBounds(pos) && level.hasChunkAt(pos);
    }

    private static java.util.List<BlockPos> framePositions(BlockPos album, Direction facing) {
        var side = facing.getClockWise();
        var positions = new java.util.ArrayList<BlockPos>(2 * FRAME_HEIGHT + 1);
        for (int height = 0; height < FRAME_HEIGHT; height++) {
            var center = album.above(height);
            positions.add(center.relative(side));
            positions.add(center.relative(side.getOpposite()));
            if (height == FRAME_HEIGHT - 1) positions.add(center);
        }
        return positions;
    }

    public static boolean isOpen(LevelReader level, BlockPos album) {
        var base = level.getBlockState(album);
        if (!base.is(ModBlocks.OLD_ALBUM.get())) return false;
        var facing = base.getValue(FACING);
        return level.getBlockState(album.above()).equals(part(facing, DoubleBlockHalf.LOWER))
                && level.getBlockState(album.above(2)).equals(part(facing, DoubleBlockHalf.UPPER));
    }

    public static boolean touches(Level level, BlockPos album, AABB bounds) {
        if (!isOpen(level, album)) return false;
        var facing = level.getBlockState(album).getValue(FACING);
        var shape = facing.getAxis() == Direction.Axis.Z ? PLANE_X : PLANE_Z;
        return bounds.intersects(shape.bounds().move(album.above()))
                || bounds.intersects(shape.bounds().move(album.above(2)));
    }

    private static BlockPos album(BlockState state, BlockPos pos) {
        return pos.below(state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? 1 : 2);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return direction.getAxis() == Direction.Axis.Y && !isOpen(level, album(state, pos))
                ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!entity.canUsePortal(false)) return;
        var album = album(state, pos);
        if (level.isClientSide) {
            // Client-side PortalProcessor drives the vanilla confusion overlay and trigger sound.
            entity.setAsInsidePortal(this, album);
        } else if (entity instanceof ServerPlayer player && !player.isSpectator()) {
            OldWorldTeleporter.teleport(player, album);
        }
    }

    @Override
    public Portal.Transition getLocalTransition() {
        return Portal.Transition.CONFUSION;
    }

    @Override
    public DimensionTransition getPortalDestination(ServerLevel level, Entity entity, BlockPos pos) {
        // Server travel is scheduled by OldWorldTeleporter after its visual transition timer.
        return null;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.45F,
                    random.nextFloat() * 0.4F + 0.8F, false);
        }
        boolean planeX = state.getValue(FACING).getAxis() == Direction.Axis.Z;
        for (int i = 0; i < 4; i++) {
            double x = planeX ? pos.getX() + random.nextDouble()
                    : pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.3;
            double y = pos.getY() + random.nextDouble();
            double z = planeX ? pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.3
                    : pos.getZ() + random.nextDouble();
            level.addParticle(ModParticles.ALBUM_PORTAL.get(), x, y, z,
                    (random.nextFloat() - 0.5) * 0.5,
                    (random.nextFloat() - 0.5) * 0.5,
                    (random.nextFloat() - 0.5) * 0.5);
        }
    }
}
