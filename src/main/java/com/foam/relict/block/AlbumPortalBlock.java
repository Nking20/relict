package com.foam.relict.block;

import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModParticles;
import com.foam.relict.historical.HistoricalContent;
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
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Each doorway block retains the old half/facing values; framed gates additionally validate the full row. */
public final class AlbumPortalBlock extends HorizontalDirectionalBlock implements Portal {
    public static final MapCodec<AlbumPortalBlock> CODEC = simpleCodec(AlbumPortalBlock::new);
    public static final int FRAME_HEIGHT = 4;
    public static final BooleanProperty FRAMED = BooleanProperty.create("framed");
    private static final VoxelShape PLANE_X = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape PLANE_Z = box(6, 0, 0, 10, 16, 16);

    public AlbumPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.LOWER).setValue(FRAMED,false));
    }

    @Override
    protected MapCodec<AlbumPortalBlock> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BlockStateProperties.DOUBLE_BLOCK_HALF, FRAMED);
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

    static BlockState part(Direction facing,DoubleBlockHalf half,boolean framed) {
        return ModBlocks.ALBUM_PORTAL.get().defaultBlockState().setValue(FACING,facing)
                .setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,half).setValue(FRAMED,framed);
    }

    public static boolean buildFrame(Level level,BlockPos album,Direction facing) {
        var gate=AlbumGate.row(level,album);
        return gate!=null&&gate.facing()==facing&&gate.build(level,false,java.util.Map.of());
    }

    public static Block frameBlock(Level level) {
        return HistoricalContent.GLOWING_OBSIDIAN.get();
    }

    public static boolean canUsePosition(Level level,BlockPos pos) {
        return !level.isOutsideBuildHeight(pos)&&level.getWorldBorder().isWithinBounds(pos)&&level.hasChunkAt(pos);
    }

    public static boolean isOpen(LevelReader level,BlockPos album) {
        return AlbumGate.openAt(level,album)!=null;
    }

    public static boolean touches(Level level,BlockPos album,AABB bounds) {
        var gate=AlbumGate.openAt(level,album);
        return gate!=null&&gate.touches(bounds);
    }

    public static void validateColumn(Level level,BlockPos base) {
        if(level instanceof ServerLevel) for(int i=1;i<=2;i++) {
            var at=base.above(i);
            if(level.getBlockState(at).is(ModBlocks.ALBUM_PORTAL.get()))level.scheduleTick(at,ModBlocks.ALBUM_PORTAL.get(),1);
        }
    }

    private static BlockPos album(BlockState state, BlockPos pos) {
        return pos.below(state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.LOWER ? 1 : 2);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        // On normal block updates validate on the next server tick, after a whole row has changed.
        if(level instanceof ServerLevel server)server.scheduleTick(pos,this,1);
        return state;
    }

    @Override
    protected void tick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random) {
        var base=album(state,pos);
        var gate=AlbumGate.openAt(level,base);
        if(gate!=null)return;
        if(state.getValue(FRAMED)) {
            // A gate touching an unloaded neighbour is not known to be broken. Do not destroy part of it.
            var right=state.getValue(FACING).getClockWise();
            for(int offset=-AlbumGate.MAX_WIDTH;offset<=AlbumGate.MAX_WIDTH;offset++)
                if(!level.hasChunkAt(base.relative(right,offset)))return;
        }
        level.removeBlock(pos,false);
        validateColumn(level,base);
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
