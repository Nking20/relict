package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.Wildfire;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class WildfireRenderer extends MobRenderer<Wildfire,WildfireRenderer.Model> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"wildfire"),"main");
    private static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"textures/entity/wildfire.png");
    public WildfireRenderer(EntityRendererProvider.Context context){super(context,new Model(context.bakeLayer(LAYER)),.7F);}
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event){event.registerLayerDefinition(LAYER,WildfireRenderer::layer);}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(HistoricalContent.WILDFIRE.get(),WildfireRenderer::new);}
    @Override public ResourceLocation getTextureLocation(Wildfire entity){return TEXTURE;}
    @Override protected int getBlockLightLevel(Wildfire entity,BlockPos pos){return 15;}
    /** Keep geometry synchronized with tools/prepare_wildfire_q.py and art/models/wildfire.bbmodel. */
    public static LayerDefinition layer(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        var head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-4,-4,8,8,8),PartPose.offset(0,-6,0));
        head.addOrReplaceChild("crown",CubeListBuilder.create().texOffs(40,0).addBox(-5,-6,-5,10,2.1F,10),PartPose.ZERO);
        root.addOrReplaceChild("core",CubeListBuilder.create().texOffs(0,20).addBox(-3,-3,-3,6,12,6),PartPose.offset(0,4,0));
        var orbit=root.addOrReplaceChild("orbit",CubeListBuilder.create(),PartPose.ZERO);
        for(int i=0;i<4;i++){
            float angle=i*Mth.HALF_PI;
            orbit.addOrReplaceChild("shield_"+i,CubeListBuilder.create().texOffs(40,20).addBox(-5,-2,-1.5F,10,20,3),
                    PartPose.offsetAndRotation(Mth.sin(angle)*12,2,Mth.cos(angle)*12,0,angle,0));
        }
        return LayerDefinition.create(mesh,128,64);
    }
    public static final class Model extends HierarchicalModel<Wildfire> {
        private final ModelPart root,head,orbit;
        public Model(ModelPart root){this.root=root;head=root.getChild("head");orbit=root.getChild("orbit");}
        @Override public ModelPart root(){return root;}
        @Override public void setupAnim(Wildfire entity,float walk,float amount,float age,float yaw,float pitch){
            root.getAllParts().forEach(ModelPart::resetPose);
            head.yRot=yaw*Mth.DEG_TO_RAD;head.xRot=pitch*Mth.DEG_TO_RAD;
            head.y+=Mth.sin(age*.1F)*.6F;orbit.yRot=age*.025F;
            float open=entity.charging()||entity.isOnFire()?.65F:entity.shielded()?.06F:.28F;
            for(int i=0;i<4;i++){var shield=orbit.getChild("shield_"+i);shield.xRot=open;shield.y+=Mth.sin(age*.1F+i)*.7F;}
        }
    }
}
