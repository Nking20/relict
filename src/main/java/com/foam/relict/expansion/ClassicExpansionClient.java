package com.foam.relict.expansion;

import com.foam.relict.RelictMod;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.blockentity.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.minecraft.world.level.FoliageColor;
import net.neoforged.neoforge.client.extensions.common.*;
import net.minecraft.resources.ResourceLocation;

@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class ClassicExpansionClient {
    private ClassicExpansionClient(){}
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{
        ItemBlockRenderTypes.setRenderLayer(ClassicExpansion.BIRCH_LEAVES.get(),RenderType.cutoutMipped());
        ItemBlockRenderTypes.setRenderLayer(ClassicExpansion.BIRCH_SAPLING.get(),RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(ClassicExpansion.SPAWNER.get(),RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(ClassicExpansion.SUGAR_CANE.get(),RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(com.foam.relict.restoration.BetaContent.ICE.get(),RenderType.translucent());
        ItemBlockRenderTypes.setRenderLayer(ClassicFluids.STILL.get(),RenderType.solid());
        ItemBlockRenderTypes.setRenderLayer(ClassicFluids.FLOWING.get(),RenderType.solid());
    });}
    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> FoliageColor.getEvergreenColor(), ClassicExpansion.SPRUCE_LEAVES.get());
    }

    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> FoliageColor.getEvergreenColor(), ClassicExpansion.SPRUCE_LEAVES.get());
    }

    @SubscribeEvent public static void fluids(RegisterClientExtensionsEvent e){e.registerFluidType(new IClientFluidTypeExtensions(){
        @Override public ResourceLocation getStillTexture(){return ClassicExpansion.id("block/classic_lava_still");}
        @Override public ResourceLocation getFlowingTexture(){return ClassicExpansion.id("block/classic_lava_flow");}
    },ClassicFluids.TYPE.get());}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){e.registerBlockEntityRenderer(ClassicExpansion.SPAWNER_ENTITY.get(),context->(entity,partial,pose,buffer,light,overlay)->{
        if(entity.getLevel()==null)return;var spawner=entity.getSpawner();var mob=spawner.getOrCreateDisplayEntity(entity.getLevel(),entity.getBlockPos());
        if(mob!=null)SpawnerRenderer.renderEntityInSpawner(partial,pose,buffer,light,mob,context.getEntityRenderer(),spawner.getoSpin(),spawner.getSpin());
    });}
}
