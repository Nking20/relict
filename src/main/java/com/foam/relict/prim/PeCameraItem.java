package com.foam.relict.prim;

import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class PeCameraItem extends Item {
    public PeCameraItem(Properties properties){super(properties);}
    static boolean standard(ItemStack stack){
        return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag().getBoolean("StandardPhoto");
    }
    static void setStandard(ItemStack stack,boolean standard){
        CustomData.update(DataComponents.CUSTOM_DATA,stack,tag->{
            if(standard)tag.putBoolean("StandardPhoto",true);
            else tag.remove("StandardPhoto");
        });
    }
    private void toggle(Player player,ItemStack stack){
        if(player.level().isClientSide)return;
        boolean next=!standard(stack);
        setStandard(stack,next);
        player.displayClientMessage(Component.translatable(next?"message.relict.camera.standard":"message.relict.camera.low"),true);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
        var stack=player.getItemInHand(hand);
        if(!player.isShiftKeyDown())return InteractionResultHolder.pass(stack);
        toggle(player,stack);
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
    @Override public InteractionResult useOn(UseOnContext c){
        if(c.getPlayer()!=null&&c.getPlayer().isShiftKeyDown()){
            toggle(c.getPlayer(),c.getItemInHand());
            return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
        }
        if(c.getClickedFace()!=Direction.UP||c.getPlayer()==null)return InteractionResult.FAIL;
        BlockPos ground=c.getClickedPos();var level=c.getLevel();
        if(!level.getBlockState(ground).isFaceSturdy(level,ground,Direction.UP))return InteractionResult.FAIL;
        var camera=PrimContent.CAMERA.get().create(level);if(camera==null)return InteractionResult.FAIL;
        camera.moveTo(ground.getX()+.5,ground.getY()+1,ground.getZ()+.5,c.getPlayer().getYRot(),0);
        if(!level.getWorldBorder().isWithinBounds(camera.getBoundingBox())||!level.noCollision(camera)||!level.getFluidState(ground.above()).isEmpty())return InteractionResult.FAIL;
        if(!level.isClientSide){
            camera.standardPhoto=standard(c.getItemInHand());
            if(!level.addFreshEntity(camera))return InteractionResult.FAIL;
            if(!c.getPlayer().getAbilities().instabuild)c.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
