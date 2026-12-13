package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.item.ClassicSwordItem;
import com.foam.relict.item.Nostalgia;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;

/** Mirrored old sword-across-body pose, scoped to the item currently in use. */
@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT)
public final class ClassicBlockingClient {
    private ClassicBlockingClient(){}
    @SubscribeEvent public static void hand(RenderHandEvent event){
        var minecraft=Minecraft.getInstance();var player=minecraft.player;
        if(player==null||!player.isUsingItem()||player.getUsedItemHand()!=event.getHand()
                ||(!(event.getItemStack().getItem() instanceof ClassicSwordItem) && !Nostalgia.isGuarding(player)))return;
        var arm=event.getHand()==InteractionHand.MAIN_HAND?player.getMainArm():player.getMainArm().getOpposite();
        boolean right=arm==HumanoidArm.RIGHT;int sign=right?1:-1;var pose=event.getPoseStack();
        pose.pushPose();
        try{
            ClassicBlockingPose.firstPerson(pose,sign,event.getEquipProgress());
            minecraft.gameRenderer.itemInHandRenderer.renderItem(player,event.getItemStack(),
                    ItemDisplayContext.NONE,
                    !right,pose,event.getMultiBufferSource(),event.getPackedLight());
        }finally{pose.popPose();}
        event.setCanceled(true);
    }
    @SubscribeEvent public static void thirdPerson(net.neoforged.neoforge.client.event.RenderPlayerEvent.Pre event){
        var player=event.getEntity();
        if(!player.isUsingItem()||(!(player.getUseItem().getItem() instanceof ClassicSwordItem) && !Nostalgia.isGuarding(player)))return;
        // PlayerRenderer's BLOCK branch returns before IClientItemExtensions.
        // Pre fires after setModelProperties but before setupAnim, including sleeves.
        var arm=player.getUsedItemHand()==InteractionHand.MAIN_HAND?player.getMainArm():player.getMainArm().getOpposite();
        var model=event.getRenderer().getModel();
        if(arm==HumanoidArm.RIGHT)model.rightArmPose=ClassicArmPose.BLOCK.getValue();
        else model.leftArmPose=ClassicArmPose.BLOCK.getValue();
    }
}
