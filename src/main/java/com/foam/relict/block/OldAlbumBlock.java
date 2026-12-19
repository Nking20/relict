package com.foam.relict.block;

import com.foam.relict.registry.ModItems;
import com.foam.relict.world.OldWorldTeleporter;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

public class OldAlbumBlock extends net.minecraft.world.level.block.HorizontalDirectionalBlock {
    public OldAlbumBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING,net.minecraft.core.Direction.NORTH));
    }
    @Override protected com.mojang.serialization.MapCodec<OldAlbumBlock> codec(){return simpleCodec(OldAlbumBlock::new);}
    @Override protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected BlockState rotate(BlockState state,net.minecraft.world.level.block.Rotation rotation){return state.setValue(FACING,rotation.rotate(state.getValue(FACING)));}
    @Override protected BlockState mirror(BlockState state,net.minecraft.world.level.block.Mirror mirror){return state.rotate(mirror.getRotation(state.getValue(FACING)));}

    @Override
    protected void neighborChanged(BlockState state,Level level,BlockPos pos,Block neighbor,BlockPos neighborPos,boolean moving) {
        super.neighborChanged(state,level,pos,neighbor,neighborPos,moving);
        AlbumPortalBlock.validateColumn(level,pos);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (!stack.is(ModItems.OLD_PHOTOGRAPH.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        if (level instanceof ServerLevel && player instanceof ServerPlayer serverPlayer) {
            if(AlbumGate.openAt(level,pos)!=null)return ItemInteractionResult.CONSUME;
            var gate=AlbumGate.row(level,pos);
            if (gate!=null&&gate.build(level,false,java.util.Map.of())) {
                stack.consume(1,player);
                level.playSound(null, pos, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, .7F, .9F);
                OldWorldTeleporter.prepare(serverPlayer, gate.base());
            } else {
                player.displayClientMessage(Component.translatable("message.relict.travel.clear_above"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
}
