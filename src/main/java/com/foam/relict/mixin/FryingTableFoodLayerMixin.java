package com.foam.relict.mixin;

import com.foam.relict.potato.PotatoArchiveMachines;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.CampfireRenderer;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CampfireRenderer.class)
public abstract class FryingTableFoodLayerMixin {
    // The 24w14potato pan surface is 11/16 high, whereas the stock campfire is 7/16.
    private static final String RENDER = "render(Lnet/minecraft/world/level/block/entity/CampfireBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V";

    @Inject(method=RENDER,at=@At("HEAD"))
    private void relict$raiseFood(CampfireBlockEntity tile,float delta,PoseStack pose,MultiBufferSource buf,int light,int overlay,CallbackInfo ci) {
        if (!tile.getBlockState().is(PotatoArchiveMachines.FRYING_TABLE.get())) return;
        pose.pushPose();
        pose.translate(0.0,0.25,0.0);
    }

    @Inject(method=RENDER,at=@At("RETURN"))
    private void relict$restoreFoodPose(CampfireBlockEntity tile,float delta,PoseStack pose,MultiBufferSource buf,int light,int overlay,CallbackInfo ci) {
        if (tile.getBlockState().is(PotatoArchiveMachines.FRYING_TABLE.get())) pose.popPose();
    }
}
