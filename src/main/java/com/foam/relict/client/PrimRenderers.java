package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.prim.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class PrimRenderers {
    private PrimRenderers(){}
    private static ResourceLocation texture(String name){return ResourceLocation.fromNamespaceAndPath("relict","textures/entity/"+name+".png");}
    private static final ModelLayerLocation HIM=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("relict","herobrine"),"main");
    private static final ModelLayerLocation CAMERA=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("relict","pe_camera"),"main");
    private static final ModelLayerLocation TRIPOD=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("relict","pe_camera"),"tripod");
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e){
        e.registerLayerDefinition(HIM,ClassicHumanoidModels::zombieLayer);
        e.registerLayerDefinition(CAMERA,()->{
            MeshDefinition m=new MeshDefinition();m.getRoot().addOrReplaceChild("body",CubeListBuilder.create().texOffs(0,0).addBox(-4,7,-6,8,8,10),PartPose.ZERO);
            return LayerDefinition.create(m,64,32);
        });
        e.registerLayerDefinition(TRIPOD,()->{
            MeshDefinition m=new MeshDefinition();
            m.getRoot().addOrReplaceChild("cross_a",CubeListBuilder.create().texOffs(0,0).addBox(-8,8,0,16,16,0),PartPose.rotation(0,(float)Math.PI/4,0));
            m.getRoot().addOrReplaceChild("cross_b",CubeListBuilder.create().texOffs(0,0).addBox(-8,8,0,16,16,0),PartPose.rotation(0,-(float)Math.PI/4,0));
            return LayerDefinition.create(m,16,16);
        });
    }
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers e){
        e.registerEntityRenderer(PrimContent.NOTCH.get(),KeeperRenderer::new);
        e.registerEntityRenderer(PrimContent.HEROBRINE.get(),HimRenderer::new);e.registerEntityRenderer(PrimContent.CAMERA.get(),CameraRenderer::new);
    }
    static java.util.List<ItemStack> collection=java.util.List.of();
    private static final class KeeperRenderer extends MobRenderer<ManorKeeper,HumanoidModel<ManorKeeper>> {
        KeeperRenderer(EntityRendererProvider.Context c){
            super(c,new HumanoidModel<>(c.bakeLayer(ClassicHumanoidModels.ZOMBIE)),.5F);
            // The legacy skin has an opaque black hat layer.
            this.model.hat.visible=false;
            addLayer(new net.minecraft.client.renderer.entity.layers.RenderLayer<ManorKeeper,HumanoidModel<ManorKeeper>>(this){
                @Override public void render(PoseStack poses,MultiBufferSource buffers,int light,ManorKeeper keeper,
                        float swing,float amount,float partial,float age,float yaw,float pitch){
                    if(keeper.isInvisible()||collection.isEmpty())return;
                    poses.pushPose();
                    getParentModel().body.translateAndRotate(poses);
                    for(int i=0;i<collection.size();i++){
                        poses.pushPose();
                        poses.translate((2.5-i%6)*.078,.16+i/6*.09,-.166);
                        poses.mulPose(Axis.ZP.rotationDegrees(180));
                        poses.scale(.073F,.073F,.073F);
                        Minecraft.getInstance().getItemRenderer().renderStatic(collection.get(i),ItemDisplayContext.FIXED,
                                light,OverlayTexture.NO_OVERLAY,poses,buffers,keeper.level(),i);
                        poses.popPose();
                    }
                    poses.popPose();
                }
            });
        }
        @Override public ResourceLocation getTextureLocation(ManorKeeper keeper){return texture("notch");}
    }
    public static final java.util.Map<java.util.UUID,ResourceLocation> CAPES=new java.util.concurrent.ConcurrentHashMap<>();
    private static final ResourceLocation[] CREATOR_CAPES={
        texture("cape_mojang_classic"),texture("cape_mojang"),texture("cape_mojang_studios")
    };
    @SubscribeEvent public static void setup(FMLClientSetupEvent e){e.enqueueWork(()->{
        CameraCapturePayload.clientHandler=PeCameraCapture::request;
        CameraCapturePayload.arm=PeCameraCapture::arm;
        PhotoArchive.open=PhotoViewer::open;
        CreatorCape.display=p->collection=p.items().stream()
                .map(id->net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id).getDefaultInstance()).toList();
        PhotoArchive.receive=PhotoViewer::receive;
        com.foam.relict.world.OldWorldMap.receiver=OldWorldSurveyScreen::receive;
        CreatorCape.receive=p->{
            if(p.style()>=1 && p.style()<=CREATOR_CAPES.length) CAPES.put(p.owner(),CREATOR_CAPES[p.style()-1]);
            else CAPES.remove(p.owner());
        };
    });}
    @SubscribeEvent public static void items(RegisterClientExtensionsEvent e){
        e.registerItem(new IClientItemExtensions(){
            private BlockEntityWithoutLevelRenderer renderer;
            @Override public BlockEntityWithoutLevelRenderer getCustomRenderer(){
                if(renderer==null)renderer=new BlockEntityWithoutLevelRenderer(Minecraft.getInstance().getBlockEntityRenderDispatcher(),Minecraft.getInstance().getEntityModels()){
                    private final ModelPart body=Minecraft.getInstance().getEntityModels().bakeLayer(CAMERA),tripod=Minecraft.getInstance().getEntityModels().bakeLayer(TRIPOD);
                    @Override public void renderByItem(ItemStack stack,ItemDisplayContext context,PoseStack pose,MultiBufferSource buffer,int light,int overlay){
                        pose.pushPose();pose.translate(.5,0,.5);
                        drawCamera(body,tripod,pose,buffer,light,180);pose.popPose();
                    }
                };
                return renderer;
            }
        },PrimContent.CAMERA_ITEM.get());
    }
    private static final class HimModel extends HumanoidModel<HerobrineEntity>{
        HimModel(ModelPart root){super(root);hat.visible=false;}
    }
    private static final class HimRenderer extends MobRenderer<HerobrineEntity,HimModel>{
        HimRenderer(EntityRendererProvider.Context c){super(c,new HimModel(c.bakeLayer(HIM)),.5F);}
        @Override public ResourceLocation getTextureLocation(HerobrineEntity entity){return texture("herobrine");}
    }
    private static final class CameraRenderer extends EntityRenderer<PeCameraEntity>{
        private final ModelPart body,tripod;
        CameraRenderer(EntityRendererProvider.Context c){super(c);body=c.bakeLayer(CAMERA);tripod=c.bakeLayer(TRIPOD);shadowRadius=.35F;}
        @Override public void render(PeCameraEntity entity,float yaw,float partial,PoseStack pose,MultiBufferSource buffer,int light){drawCamera(body,tripod,pose,buffer,light,yaw);super.render(entity,yaw,partial,pose,buffer,light);}
        @Override public ResourceLocation getTextureLocation(PeCameraEntity entity){return texture("pe_camera");}
    }
    private static void drawCamera(ModelPart body,ModelPart tripod,PoseStack pose,MultiBufferSource buffer,int light,float yaw){
        pose.pushPose();pose.mulPose(Axis.YP.rotationDegrees(180-yaw));pose.scale(-1,-1,1);pose.translate(0,-1.5,0);
        body.render(pose,buffer.getBuffer(RenderType.entityCutoutNoCull(texture("pe_camera"))),light,OverlayTexture.NO_OVERLAY);
        tripod.render(pose,buffer.getBuffer(RenderType.entityCutoutNoCull(texture("pe_camera_tripod"))),light,OverlayTexture.NO_OVERLAY);pose.popPose();
    }
}
