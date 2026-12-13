package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.Iceologer;
import net.minecraft.client.model.IllagerModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Evoker proportions and native animation, independent hood/coat mesh and original UV skin. */
@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class IceologerRenderer extends IllagerRenderer<Iceologer> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"iceologer"),"main");
    public IceologerRenderer(EntityRendererProvider.Context context){super(context,new IllagerModel<>(context.bakeLayer(LAYER)),.5F);model.getHat().visible=true;}
    public static LayerDefinition layer(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        var head=root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-10,-4,8,10,8),PartPose.ZERO);
        head.addOrReplaceChild("hat",CubeListBuilder.create().texOffs(64,0).addBox(-4,-10,-4,8,10,8,new CubeDeformation(.5F)),PartPose.ZERO);
        head.addOrReplaceChild("nose",CubeListBuilder.create().texOffs(24,0).addBox(-1,-1,-6,2,4,2),PartPose.offset(0,-2,0));
        var body=root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(16,20).addBox(-4,0,-3,8,12,6)
                .texOffs(0,38).addBox(-4,0,-3,8,18,6,new CubeDeformation(.25F)),PartPose.ZERO);
        body.addOrReplaceChild("collar",CubeListBuilder.create().texOffs(64,22).addBox(-4.5F,0,-3.5F,9,2,7),PartPose.ZERO);
        var arms=root.addOrReplaceChild("arms",CubeListBuilder.create().texOffs(44,22).addBox(-8,-2,-2,4,8,4)
                .texOffs(40,38).addBox(-4,2,-2,8,4,4),PartPose.offsetAndRotation(0,3,-1,-.75F,0,0));
        arms.addOrReplaceChild("left_shoulder",CubeListBuilder.create().texOffs(44,22).mirror().addBox(4,-2,-2,4,8,4),PartPose.ZERO);
        root.addOrReplaceChild("right_leg",CubeListBuilder.create().texOffs(0,22).addBox(-2,0,-2,4,12,4),PartPose.offset(-2,12,0));
        root.addOrReplaceChild("left_leg",CubeListBuilder.create().texOffs(0,22).mirror().addBox(-2,0,-2,4,12,4),PartPose.offset(2,12,0));
        root.addOrReplaceChild("right_arm",CubeListBuilder.create().texOffs(40,46).addBox(-3,-2,-2,4,12,4),PartPose.offset(-5,2,0));
        root.addOrReplaceChild("left_arm",CubeListBuilder.create().texOffs(40,46).mirror().addBox(-1,-2,-2,4,12,4),PartPose.offset(5,2,0));
        return LayerDefinition.create(mesh,128,64);
    }
    @SubscribeEvent public static void layers(EntityRenderersEvent.RegisterLayerDefinitions e){e.registerLayerDefinition(LAYER,IceologerRenderer::layer);}
    @Override public ResourceLocation getTextureLocation(Iceologer entity){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"textures/entity/iceologer.png");}
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers event){event.registerEntityRenderer(HistoricalContent.ICEOLOGER.get(),IceologerRenderer::new);}
}
