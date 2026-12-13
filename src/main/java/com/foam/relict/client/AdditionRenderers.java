package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.addition.*;
import com.foam.relict.registry.ModBlocks;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class AdditionRenderers {
    private AdditionRenderers(){}
    public static final ModelLayerLocation BOAT_LAYER=new ModelLayerLocation(AdditionContent.id("classic_boat"),"main");
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e){e.registerLayerDefinition(BOAT_LAYER,AdditionRenderers::boatLayer);}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(AdditionContent.PRIMED_TNT.get(),TntRenderer::new);
        e.registerEntityRenderer(AdditionContent.MOOBLOOM.get(),FlowerCowRenderer::new);
        e.registerEntityRenderer(AdditionContent.BOAT.get(),HullRenderer::new);
    }
    /** Historical five-board hull: bottom, bow, stern and two sides. No oar cubes. */
    public static LayerDefinition boatLayer(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        root.addOrReplaceChild("bottom",CubeListBuilder.create().texOffs(0,8).addBox(-12,-8,-3,24,16,4),PartPose.offsetAndRotation(0,4,0,Mth.HALF_PI,0,0));
        root.addOrReplaceChild("bow",CubeListBuilder.create().texOffs(0,0).addBox(-10,-7,-1,20,6,2),PartPose.offsetAndRotation(-11,4,0,0,Mth.PI*1.5F,0));
        root.addOrReplaceChild("stern",CubeListBuilder.create().texOffs(0,0).addBox(-10,-7,-1,20,6,2),PartPose.offsetAndRotation(11,4,0,0,Mth.HALF_PI,0));
        root.addOrReplaceChild("port",CubeListBuilder.create().texOffs(0,0).addBox(-10,-7,-1,20,6,2),PartPose.offsetAndRotation(0,4,-9,0,Mth.PI,0));
        root.addOrReplaceChild("starboard",CubeListBuilder.create().texOffs(0,0).addBox(-10,-7,-1,20,6,2),PartPose.offset(0,4,9));
        return LayerDefinition.create(mesh,64,32);
    }
    public static final class HullRenderer extends EntityRenderer<ClassicBoat> {
        private final ModelPart hull;
        public HullRenderer(EntityRendererProvider.Context c){super(c);shadowRadius=.5F;hull=c.bakeLayer(BOAT_LAYER);}
        @Override public ResourceLocation getTextureLocation(ClassicBoat e){return AdditionContent.id("textures/entity/classic_boat.png");}
        @Override public void render(ClassicBoat boat,float yaw,float partial,PoseStack p,MultiBufferSource buffer,int light){
            p.pushPose();p.translate(0,.375,0);p.mulPose(Axis.YP.rotationDegrees(90-yaw));
            float hurt=boat.getHurtTime()-partial,damage=Math.max(0,boat.getDamage()-partial);
            if(hurt>0)p.mulPose(Axis.XP.rotationDegrees(Mth.sin(hurt)*hurt*damage/10*boat.getHurtDir()));
            p.scale(-1,-1,1);hull.render(p,buffer.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(boat))),light,OverlayTexture.NO_OVERLAY);p.popPose();
            super.render(boat,yaw,partial,p,buffer,light);
        }
    }
    public static final class FlowerCowRenderer extends MobRenderer<Moobloom,CowModel<Moobloom>> {
        public FlowerCowRenderer(EntityRendererProvider.Context c){super(c,new BetaCowModel<>(c.bakeLayer(BetaCowModel.LAYER)),.7F);addLayer(new Flowers(this,c.getBlockRenderDispatcher()));}
        @Override public ResourceLocation getTextureLocation(Moobloom e){return AdditionContent.id("textures/entity/moobloom.png");}
    }
    private static final class Flowers extends RenderLayer<Moobloom,CowModel<Moobloom>> {
        private final net.minecraft.client.renderer.block.BlockRenderDispatcher blocks;
        Flowers(FlowerCowRenderer parent,net.minecraft.client.renderer.block.BlockRenderDispatcher blocks){super(parent);this.blocks=blocks;}
        @Override public void render(PoseStack p,MultiBufferSource buffer,int light,Moobloom cow,float walk,float amount,float partial,float age,float yaw,float pitch){
            if(cow.isBaby()||cow.isInvisible()||!cow.hasFlowers())return;
            for(float z:new float[]{-.25F,.35F}){
                p.pushPose();p.translate(0,-.2F,z);p.scale(-.65F,-.65F,.65F);p.translate(-.5,-.5,-.5);
                blocks.renderSingleBlock(com.foam.relict.ecology.EcologyContent.BUTTERCUP.get().defaultBlockState(),p,buffer,light,LivingEntityRenderer.getOverlayCoords(cow,0));p.popPose();
            }
            p.pushPose();getParentModel().getHead().translateAndRotate(p);p.translate(0,-.475,-.15);p.scale(-.45F,-.45F,.45F);p.translate(-.5,-.5,-.5);
            blocks.renderSingleBlock(com.foam.relict.ecology.EcologyContent.BUTTERCUP.get().defaultBlockState(),p,buffer,light,LivingEntityRenderer.getOverlayCoords(cow,0));p.popPose();
        }
    }
}
