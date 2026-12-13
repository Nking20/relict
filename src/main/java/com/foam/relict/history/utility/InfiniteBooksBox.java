package com.foam.relict.history.utility;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class InfiniteBooksBox extends HorizontalDirectionalBlock {
    public static final MapCodec<InfiniteBooksBox> CODEC = simpleCodec(InfiniteBooksBox::new);
    private static final String ALPHABET = " ,.abcdefghijklmnopqrstuvwxyz";
    private static final int PAGES = 16;
    private static final int CHARACTERS = 128;

    public InfiniteBooksBox(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<InfiniteBooksBox> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.isSpectator()) return InteractionResult.PASS;
        if (!level.isClientSide) {
            Direction facing = state.getValue(FACING);
            BlockPos front = pos.relative(facing);
            Direction outlet = level.getBlockState(front).getCollisionShape(level, front).isEmpty()
                    ? facing : hit.getDirection();
            Vec3 mouth = Vec3.atCenterOf(pos).relative(outlet, .8);
            var book = new ItemEntity(level, mouth.x, mouth.y, mouth.z, createBook(pos, facing));
            book.setDeltaMovement(outlet.getStepX() * .25, .14 + outlet.getStepY() * .25, outlet.getStepZ() * .25);
            book.setDefaultPickUpDelay();
            level.addFreshEntity(book);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static int column(BlockPos pos, Direction facing) {
        return switch (facing) {
            case NORTH -> 15 - (pos.getX() & 15);
            case SOUTH -> pos.getX() & 15;
            case EAST -> 15 - (pos.getZ() & 15);
            default -> pos.getZ() & 15;
        };
    }

    public static ItemStack createBook(BlockPos pos, Direction facing) {
        ChunkPos chunk = new ChunkPos(pos);
        int side = switch (facing) {
            case NORTH -> 0;
            case EAST -> 1;
            case SOUTH -> 2;
            default -> 3;
        };
        int column = column(pos, facing);
        Random x = new Random(chunk.x);
        Random z = new Random(chunk.z);
        Random shelf = new Random((column << 8) + (pos.getY() << 4) + side);
        List<Filterable<Component>> pages = new ArrayList<>(PAGES);
        for (int page = 0; page < PAGES; page++) {
            StringBuilder text = new StringBuilder(CHARACTERS);
            for (int character = 0; character < CHARACTERS; character++) {
                int random = x.nextInt() + z.nextInt() - shelf.nextInt();
                text.append(ALPHABET.charAt(Math.floorMod(random, ALPHABET.length())));
            }
            pages.add(Filterable.passThrough(Component.literal(text.toString())));
        }
        String title = chunk.x + "/" + chunk.z + "/" + side + "/" + column + "/" + pos.getY();
        ItemStack book = new ItemStack(HistoricalUtilities.INFINITE_BOOK.get());
        book.set(DataComponents.WRITTEN_BOOK_CONTENT,
                new WrittenBookContent(Filterable.passThrough(title), ChatFormatting.OBFUSCATED + "Universe itself", 0, pages, true));
        return book;
    }

    static final class BookItem extends WrittenBookItem {
        BookItem(Properties properties) {
            super(properties);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer serverPlayer && stack.has(DataComponents.WRITTEN_BOOK_CONTENT)) {
                serverPlayer.connection.send(new ClientboundOpenBookPacket(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }
}
