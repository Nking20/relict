package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.HistoricalMobs;
import com.foam.relict.historical.RelictWanderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class HistoricalMobRenderers {
    private HistoricalMobRenderers(){}
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"historical_humanoid"),"main");
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e){e.registerLayerDefinition(LAYER,ClassicHumanoidModels::zombieLayer);}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(HistoricalContent.HUMAN.get(),WobblySteveRenderer::new);
        e.registerEntityRenderer(HistoricalContent.HUMAN_NPC.get(),HumanRenderer::new);
        e.registerEntityRenderer(HistoricalContent.WANDERER.get(),HumanRenderer::new);
        e.registerEntityRenderer(HistoricalContent.CLASSIC_WOLF.get(),ClassicWolfRenderer::new);
        e.registerEntityRenderer(HistoricalContent.PIGMAN.get(),PigmanRenderer::new);
        e.registerEntityRenderer(HistoricalContent.LIVING_PIGMAN.get(),LivingPigmanRenderer::new);
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{
        ItemBlockRenderTypes.setRenderLayer(HistoricalContent.CYAN_ROSE.get(),RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(HistoricalContent.POTTED_CYAN_ROSE.get(),RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(HistoricalContent.GLASS_PANE.get(),RenderType.cutout());
        ItemBlockRenderTypes.setRenderLayer(HistoricalContent.OAK_DOOR.get(),RenderType.cutout());
    });}
    private static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"textures/entity/"+name+".png");}
    private static final class ClassicWolfRenderer extends WolfRenderer{
        ClassicWolfRenderer(EntityRendererProvider.Context context){super(context);layers.clear();}
    }
    private static final class LivingPigmanModel extends HumanoidModel<HistoricalMobs.LivingPigman>{
        LivingPigmanModel(ModelPart root){super(root);hat.visible=false;}
        @Override public void setupAnim(HistoricalMobs.LivingPigman e,float walk,float amount,float age,float yaw,float pitch){attackTime=0;super.setupAnim(e,walk,amount,age,yaw,pitch);if(e.isAggressive())rightArm.xRot=leftArm.xRot=-1.1F;}
    }
    private static final class LivingPigmanRenderer extends MobRenderer<HistoricalMobs.LivingPigman,LivingPigmanModel>{
        LivingPigmanRenderer(EntityRendererProvider.Context c){super(c,new LivingPigmanModel(c.bakeLayer(LAYER)),.45F);addLayer(new ItemInHandLayer<>(this,c.getItemInHandRenderer()));}
        @Override public ResourceLocation getTextureLocation(HistoricalMobs.LivingPigman e){return texture("living_pigman");}
        @Override protected void scale(HistoricalMobs.LivingPigman e,PoseStack p,float partial){p.scale(.9F,.9F,.9F);}
    }
    public static final class WobblySteveModel extends HumanoidModel<HistoricalMobs.WobblySteve>{
        public WobblySteveModel(ModelPart root){super(root);hat.visible=false;}
        @Override public void setupAnim(HistoricalMobs.WobblySteve e,float walk,float amount,float age,float yaw,float pitch){
            if(e.isPassenger()){super.setupAnim(e,0,0,age,yaw,pitch);rightArm.xRot=leftArm.xRot=-.45F;rightArm.zRot=leftArm.zRot=0;return;}
            rightLeg.yRot=leftLeg.yRot=rightLeg.zRot=leftLeg.zRot=0;
            float t=age*.5F+e.getId()*1.37F;
            head.xRot=Mth.sin(t*.83F);head.yRot=Mth.sin(t)*.8F;
            rightArm.xRot=Mth.sin(t*.6662F+Mth.PI)*2;rightArm.zRot=Mth.sin(t*.2312F)+1;rightArm.yRot=0;
            leftArm.xRot=Mth.sin(t*.6662F)*2;leftArm.zRot=Mth.sin(t*.2812F)-1;leftArm.yRot=0;
            rightLeg.xRot=Mth.sin(t*.6662F)*1.4F;leftLeg.xRot=Mth.sin(t*.6662F+Mth.PI)*1.4F;
        }
    }
    private static final class WobblySteveRenderer extends MobRenderer<HistoricalMobs.WobblySteve,WobblySteveModel>{
        WobblySteveRenderer(EntityRendererProvider.Context c){
            super(c,new WobblySteveModel(c.bakeLayer(LAYER)),.5F);
            addLayer(new HumanoidArmorLayer<>(this,new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),c.getModelManager()));
        }
        @Override public ResourceLocation getTextureLocation(HistoricalMobs.WobblySteve e){return texture("classic_human");}
        @Override protected void scale(HistoricalMobs.WobblySteve e,PoseStack p,float partial){if(!e.isPassenger())p.translate(0,Math.abs(Math.sin((e.tickCount+partial)*.3331+e.getId()))*.2,0);}
    }
    public static final class HumanModel extends PlayerModel<HistoricalMobs.Human>{
        public HumanModel(ModelPart root){this(root,false);}
        public HumanModel(ModelPart root,boolean slim){super(root,slim);}
        @Override public void setupAnim(HistoricalMobs.Human e,float walk,float amount,float age,float yaw,float pitch){
            boolean right=e.getMainArm()==net.minecraft.world.entity.HumanoidArm.RIGHT;
            rightArmPose=(right?e.getMainHandItem():e.getOffhandItem()).isEmpty()?ArmPose.EMPTY:ArmPose.ITEM;
            leftArmPose=(right?e.getOffhandItem():e.getMainHandItem()).isEmpty()?ArmPose.EMPTY:ArmPose.ITEM;
            super.setupAnim(e,walk,amount,age,yaw,pitch);
            if(e.isPassenger()){
                rightArm.xRot=leftArm.xRot=-.45F;
                rightArm.zRot=leftArm.zRot=0;
                rightSleeve.copyFrom(rightArm);leftSleeve.copyFrom(leftArm);
            }
            if(e.isUsingItem() && e.getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND){
                leftArm.xRot=-1.45F+head.xRot*.5F+Mth.sin(age*.7F)*.08F;
                leftArm.yRot=.30F;leftArm.zRot=0;
                leftSleeve.copyFrom(leftArm);
            }
        }
    }
    private static final class HumanRenderer extends MobRenderer<HistoricalMobs.Human,HumanModel>{
        private static final ResourceLocation[] SKINS={texture("human_traveler"),texture("human_roamer"),
                texture("human_resident"),texture("human_caretaker"),texture("human_steve"),texture("human_alex")};
        private static final ResourceLocation[] WANDERER_SKINS = {
                texture("wanderer/desertgriefer"), texture("wanderer/deserthunter"), texture("wanderer/deserttamer")
        };
        private final ResourceLocation[] wandererTextures = new ResourceLocation[RelictWanderer.SKIN_COUNT];
        private final HumanModel wide,slim;
        HumanRenderer(EntityRendererProvider.Context c){
            super(c,new HumanModel(c.bakeLayer(ModelLayers.PLAYER)),.45F);
            wide=model;slim=new HumanModel(c.bakeLayer(ModelLayers.PLAYER_SLIM),true);
            for (int i = 0; i < wandererTextures.length; i++) {
                var original = WANDERER_SKINS[i];
                wandererTextures[i] = c.getResourceManager().getResource(original).isPresent() ? original : SKINS[i];
            }
            addLayer(new ItemInHandLayer<>(this,c.getItemInHandRenderer()));
            addLayer(new HumanoidArmorLayer<>(this, new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                    new HumanoidModel<>(c.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)), c.getModelManager()));
        }
        @Override public ResourceLocation getTextureLocation(HistoricalMobs.Human e){
            return e instanceof RelictWanderer ? wandererTextures[e.appearance()] : SKINS[e.appearance()];
        }
        @Override public void render(HistoricalMobs.Human e,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
            model=e.appearance()==5?slim:wide;super.render(e,yaw,partial,pose,buffers,light);
        }
    }
    private static final class PigmanModel extends HumanoidModel<HistoricalMobs.Pigman>{
        PigmanModel(ModelPart r){super(r);hat.visible=false;}
        @Override public void setupAnim(HistoricalMobs.Pigman e,float walk,float amount,float age,float yaw,float pitch){
            attackTime=0;super.setupAnim(e,walk,amount,age,yaw,pitch);
            rightArm.xRot=leftArm.xRot=-Mth.HALF_PI;rightArm.yRot=-.1F;leftArm.yRot=.1F;
        }
    }
    private static final class PigmanRenderer extends MobRenderer<HistoricalMobs.Pigman,PigmanModel>{
        PigmanRenderer(EntityRendererProvider.Context c){super(c,new PigmanModel(c.bakeLayer(LAYER)),.5F);addLayer(new ItemInHandLayer<>(this,c.getItemInHandRenderer()));}
        @Override public ResourceLocation getTextureLocation(HistoricalMobs.Pigman e){return texture("old_zombie_pigman");}
    }
}
