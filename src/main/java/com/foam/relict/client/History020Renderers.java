package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.history.History020Mobs;
import com.foam.relict.history.LowHeadSteve;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.GiantMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Giant;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

final class History020Renderers {
    private History020Renderers() {}

    private static ResourceLocation skin(String name) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "textures/entity/" + name + ".png");
    }

    static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(History020Mobs.LOW_HEAD_STEVE.get(), LowHeadRenderer::new);
        event.registerEntityRenderer(History020Mobs.GIANT.get(), ctx -> new GiantMobRenderer(ctx, 6.0F) {
            @Override public ResourceLocation getTextureLocation(Giant entity) { return skin("giant"); }
        });
    }

    static final class LowHeadModel extends HumanoidModel<LowHeadSteve> {
        LowHeadModel(ModelPart root) { super(root); hat.visible = false; }

        @Override public void setupAnim(LowHeadSteve entity, float walk, float amount, float age, float yaw, float pitch) {
            boolean right=entity.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT;
            rightArmPose=(right?entity.getMainHandItem():entity.getOffhandItem()).isEmpty()?ArmPose.EMPTY:ArmPose.ITEM;
            leftArmPose=(right?entity.getOffhandItem():entity.getMainHandItem()).isEmpty()?ArmPose.EMPTY:ArmPose.ITEM;
            super.setupAnim(entity, walk, amount * .65F, age, yaw, pitch);
            head.xRot = Mth.clamp(36F + pitch * .25F, 25F, 49F) * Mth.DEG_TO_RAD;
            head.yRot = Mth.clamp(yaw, -25F, 25F) * Mth.DEG_TO_RAD;
            hat.copyFrom(head);
            actionPose(this,entity.getMainArm()==net.minecraft.world.entity.HumanoidArm.LEFT,attackTime,
                    entity.isUsingItem()&&entity.getUsedItemHand()==net.minecraft.world.InteractionHand.OFF_HAND,age);
        }

        @Override public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
            // Keep the original 64x32 Monster skin and its pixel contrast; tint only the head.
            int shaded = (color & 0xff000000) | ((color >> 16 & 255) * 65 / 255 << 16)
                    | ((color >> 8 & 255) * 62 / 255 << 8) | (color & 255) * 72 / 255;
            head.skipDraw = true;
            try { super.renderToBuffer(pose, buffer, light, overlay, color); }
            finally { head.skipDraw = false; }
            head.render(pose, buffer, light, overlay, shaded);
        }
    }

    static void actionPose(HumanoidModel<?> model,boolean left,float progress,boolean eating,float age){
        var weapon=left?model.leftArm:model.rightArm;
        if(progress>0){float swing=Mth.sin(Mth.sqrt(progress)*Mth.PI);weapon.xRot=-.2F-1.8F*swing;weapon.yRot=(left?.45F:-.45F)*swing;weapon.zRot=(left?.2F:-.2F)*swing;}
        if(eating){var hand=left?model.rightArm:model.leftArm;hand.xRot=-1.45F+Mth.sin(age*.7F)*.08F;hand.yRot=left?-.3F:.3F;hand.zRot=0;}
    }

    private static final class LowHeadRenderer extends MobRenderer<LowHeadSteve, LowHeadModel> {
        private static final ResourceLocation SKIN = skin("monster");
        LowHeadRenderer(EntityRendererProvider.Context ctx) {
            super(ctx, new LowHeadModel(ctx.bakeLayer(ClassicHumanoidModels.ZOMBIE)), .45F);
            addLayer(new net.minecraft.client.renderer.entity.layers.ItemInHandLayer<>(this,ctx.getItemInHandRenderer()));
            addLayer(new net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer<>(this,
                    new HumanoidModel<>(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<>(ctx.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_OUTER_ARMOR)),ctx.getModelManager()));
        }
        @Override public ResourceLocation getTextureLocation(LowHeadSteve entity) { return SKIN; }
    }
}
