package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.RedDragon;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Native dragon geometry and local Java 1.0 grey dragon skin, tinted only for this renderer. */
@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class RedDragonRenderer extends EntityRenderer<RedDragon> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"textures/entity/red_dragon.png");
    private final EnderDragonRenderer.DragonModel model;
    private EnderDragon visual;
    public RedDragonRenderer(EntityRendererProvider.Context context){super(context);model=new EnderDragonRenderer.DragonModel(context.bakeLayer(ModelLayers.ENDER_DRAGON));shadowRadius=.8F;}
    @Override public ResourceLocation getTextureLocation(RedDragon entity){return TEXTURE;}
    @Override public void render(RedDragon entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        // A client-only model driver: never added to a level and never runs dragon AI.
        if(visual==null||visual.level()!=entity.level())visual=new EnderDragon(EntityType.ENDER_DRAGON,entity.level());
        visual.oFlapTime=(entity.tickCount-1)*.08F;visual.flapTime=entity.tickCount*.08F;
        model.prepareMobModel(visual,0,0,partial);
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(180-yaw));pose.scale(.28F,.28F,.28F);
        pose.translate(0,0,1);pose.scale(-1,-1,1);pose.translate(0,-1.501F,0);
        model.renderToBuffer(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE)),light,OverlayTexture.NO_OVERLAY,0xffff5555);
        pose.popPose();super.render(entity,yaw,partial,pose,buffers,light);
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(HistoricalContent.RED_DRAGON.get(),RedDragonRenderer::new);}
}
