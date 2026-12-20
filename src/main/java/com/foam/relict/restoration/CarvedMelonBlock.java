package com.foam.relict.restoration;

import com.foam.relict.RelictMod;
import com.foam.relict.earth.EarthMobs;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

@EventBusSubscriber(modid=RelictMod.MODID)
public final class CarvedMelonBlock extends HorizontalDirectionalBlock {
    public CarvedMelonBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
    }

    @Override protected MapCodec<CarvedMelonBlock> codec() { return simpleCodec(CarvedMelonBlock::new); }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(FACING); }
    @Override public BlockState getStateForPlacement(BlockPlaceContext c) {
        return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());
    }
    @Override protected BlockState rotate(BlockState s, Rotation r) { return s.setValue(FACING,r.rotate(s.getValue(FACING))); }
    @Override protected BlockState mirror(BlockState s, Mirror m) { return s.rotate(m.getRotation(s.getValue(FACING))); }

    @SubscribeEvent
    public static void carve(PlayerInteractEvent.RightClickBlock event) {
        var player=event.getEntity();
        var level=event.getLevel();
        var at=event.getPos();
        var stack=event.getItemStack();
        if(player.isSpectator() || !stack.is(Items.SHEARS) || !level.getBlockState(at).is(BetaContent.MELON.get())
                || !level.mayInteract(player,at) || !player.mayUseItemAt(at,event.getFace(),stack))return;
        var face=event.getFace();
        if(face.getAxis().isVertical())face=player.getDirection().getOpposite();
        if(level instanceof ServerLevel server){
            if(!server.setBlockAndUpdate(at,BetaContent.CARVED_MELON.get().defaultBlockState().setValue(FACING,face)))return;
            server.playSound(null,at,SoundEvents.PUMPKIN_CARVE,SoundSource.BLOCKS,1,1);
            server.gameEvent(player,GameEvent.SHEAR,at);
            stack.hurtAndBreak(1,player,event.getHand()==net.minecraft.world.InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND);
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        super.onPlace(state,level,pos,old,moved);
        if(old.is(this) || !(level instanceof ServerLevel server))return;
        var torso=pos.below();
        var feet=torso.below();
        if(!snowBody(server.getBlockState(torso)) || !snowBody(server.getBlockState(feet)))return;
        var golem=EarthMobs.MELON_GOLEM.get().create(server);
        if(golem==null)return;
        golem.moveTo(pos.getX()+.5,feet.getY()+.05,pos.getZ()+.5,state.getValue(FACING).toYRot(),0);
        if(!server.addFreshEntity(golem))return;
        for(var part:new BlockPos[]{pos,torso,feet}){
            var replaced=server.getBlockState(part);
            server.setBlockAndUpdate(part,Blocks.AIR.defaultBlockState());
            server.levelEvent(2001,part,Block.getId(replaced));
        }
    }

    private static boolean snowBody(BlockState s) {
        return s.is(Blocks.SNOW_BLOCK) || (s.is(BetaContent.SNOW.get()) && s.getValue(SnowLayerBlock.LAYERS)==8);
    }
}
