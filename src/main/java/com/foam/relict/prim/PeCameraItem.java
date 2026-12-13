package com.foam.relict.prim;

import net.minecraft.core.*;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class PeCameraItem extends Item {
    public PeCameraItem(Properties properties){super(properties);}
    @Override public InteractionResult useOn(UseOnContext c){
        if(c.getClickedFace()!=Direction.UP||c.getPlayer()==null)return InteractionResult.FAIL;
        BlockPos ground=c.getClickedPos();var level=c.getLevel();
        if(!level.getBlockState(ground).isFaceSturdy(level,ground,Direction.UP))return InteractionResult.FAIL;
        var camera=PrimContent.CAMERA.get().create(level);if(camera==null)return InteractionResult.FAIL;
        camera.moveTo(ground.getX()+.5,ground.getY()+1,ground.getZ()+.5,c.getPlayer().getYRot(),0);
        if(!level.getWorldBorder().isWithinBounds(camera.getBoundingBox())||!level.noCollision(camera)||!level.getFluidState(ground.above()).isEmpty())return InteractionResult.FAIL;
        if(!level.isClientSide){
            if(!level.addFreshEntity(camera))return InteractionResult.FAIL;
            if(!c.getPlayer().getAbilities().instabuild)c.getItemInHand().shrink(1);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
