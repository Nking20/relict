package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.ClassicCaveSpider;
import com.foam.relict.historical.HistoricalContent;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class ClassicCaveSpiderRenderer extends MobRenderer<ClassicCaveSpider,SpiderModel<ClassicCaveSpider>> {
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"textures/entity/classic_cave_spider.png");
    public ClassicCaveSpiderRenderer(EntityRendererProvider.Context context){super(context,new SpiderModel<>(context.bakeLayer(ModelLayers.CAVE_SPIDER)),.56F);}
    @Override protected void scale(ClassicCaveSpider entity,PoseStack pose,float partial){pose.scale(.7F,.7F,.7F);}
    @Override protected float getFlipDegrees(ClassicCaveSpider entity){return 180;}
    @Override public ResourceLocation getTextureLocation(ClassicCaveSpider entity){return TEXTURE;}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(HistoricalContent.CAVE_SPIDER.get(),ClassicCaveSpiderRenderer::new);}
}
