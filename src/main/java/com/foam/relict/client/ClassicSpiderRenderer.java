package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.ClassicSpider;
import com.foam.relict.historical.HistoricalContent;
import net.minecraft.client.model.SpiderModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Ordinary cutout renderer, not SpiderRenderer: no emissive SpiderEyesLayer is installed. */
@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class ClassicSpiderRenderer extends MobRenderer<ClassicSpider,SpiderModel<ClassicSpider>> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"classic_spider"),"main");
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"textures/entity/classic_spider.png");
    public ClassicSpiderRenderer(EntityRendererProvider.Context context){super(context,new SpiderModel<>(context.bakeLayer(LAYER)),.8F);}
    public static LayerDefinition layer(){return SpiderModel.createSpiderBodyLayer();}
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event){event.registerLayerDefinition(LAYER,ClassicSpiderRenderer::layer);}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(HistoricalContent.CLASSIC_SPIDER.get(),ClassicSpiderRenderer::new);}
    @Override public ResourceLocation getTextureLocation(ClassicSpider entity){return TEXTURE;}
    @Override protected float getFlipDegrees(ClassicSpider entity){return 180;}
}
