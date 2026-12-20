package com.foam.relict.mixin;

import com.foam.relict.april.AprilContent;
import com.foam.relict.client.MobTrophyRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(CustomHeadLayer.class)
abstract class MobTrophyHeadMixin {
    @Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void relict$renderTrophy(ItemInHandRenderer renderer, LivingEntity wearer, ItemStack stack,
                                    ItemDisplayContext context, boolean leftHand, PoseStack pose,
                                    MultiBufferSource buffers, int light) {
        if (stack.is(AprilContent.TROPHY_ITEM.get())) {
            MobTrophyRenderer.renderWorn(wearer, stack, pose, buffers, light);
        } else {
            renderer.renderItem(wearer, stack, context, leftHand, pose, buffers, light);
        }
    }
}
