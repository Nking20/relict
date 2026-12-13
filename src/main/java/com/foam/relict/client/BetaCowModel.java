package com.foam.relict.client;

import com.foam.relict.RelictMod;
import java.util.List;
import net.minecraft.client.model.CowModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Cow;

/** b1.8.1 tg/ht mesh: independently pivoted horns and a separate two-pixel udder. */
public final class BetaCowModel<T extends Cow> extends CowModel<T> {
    public static final ModelLayerLocation LAYER=new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"beta_cow"),"main");
    private final ModelPart rightHorn,leftHorn,udder;
    public BetaCowModel(ModelPart root){super(root);rightHorn=root.getChild("right_horn");leftHorn=root.getChild("left_horn");udder=root.getChild("udder");}
    public static LayerDefinition createLayer(){
        var mesh=new MeshDefinition();var root=mesh.getRoot();
        root.addOrReplaceChild("head",CubeListBuilder.create().texOffs(0,0).addBox(-4,-4,-6,8,8,6),PartPose.offset(0,4,-8));
        // Legacy horns overlap the head by one pixel: inset their coplanar side faces.
        root.addOrReplaceChild("right_horn",CubeListBuilder.create().texOffs(22,0).addBox(-4,-5,-4,1,3,1,new CubeDeformation(-.01F)),PartPose.offset(0,3,-7));
        root.addOrReplaceChild("left_horn",CubeListBuilder.create().texOffs(22,0).addBox(3,-5,-4,1,3,1,new CubeDeformation(-.01F)),PartPose.offset(0,3,-7));
        root.addOrReplaceChild("body",CubeListBuilder.create().texOffs(18,4).addBox(-6,-10,-7,12,18,10),PartPose.offsetAndRotation(0,5,2,(float)Math.PI/2,0,0));
        root.addOrReplaceChild("udder",CubeListBuilder.create().texOffs(52,0).addBox(-2,-3,0,4,6,2),PartPose.offsetAndRotation(0,14,6,(float)Math.PI/2,0,0));
        var legs=CubeListBuilder.create().texOffs(0,16).addBox(-2,0,-2,4,12,4);
        root.addOrReplaceChild("right_hind_leg",legs,PartPose.offset(-4,12,7));
        root.addOrReplaceChild("left_hind_leg",legs,PartPose.offset(4,12,7));
        root.addOrReplaceChild("right_front_leg",legs,PartPose.offset(-4,12,-6));
        root.addOrReplaceChild("left_front_leg",legs,PartPose.offset(4,12,-6));
        return LayerDefinition.create(mesh,64,32);
    }
    @Override protected Iterable<ModelPart> headParts(){return List.of(head,rightHorn,leftHorn);}
    @Override protected Iterable<ModelPart> bodyParts(){return List.of(body,udder,rightHindLeg,leftHindLeg,rightFrontLeg,leftFrontLeg);}
    @Override public void setupAnim(T cow,float swing,float amount,float age,float yaw,float pitch){
        super.setupAnim(cow,swing,amount,age,yaw,pitch);
        rightHorn.xRot=leftHorn.xRot=head.xRot;rightHorn.yRot=leftHorn.yRot=head.yRot;
    }
}
