package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.entity.MineSpriteEntity;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public final class MineSpriteRenderer extends MobRenderer<MineSpriteEntity, MineSpriteRenderer.Model> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "mine_sprite"),
            "main"
    );
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            RelictMod.MODID,
            "textures/entity/rascal.png"
    );

    public MineSpriteRenderer(EntityRendererProvider.Context context) {
        super(context, new Model(context.bakeLayer(LAYER_LOCATION)), 0.28F);
        addLayer(new net.minecraft.client.renderer.entity.layers.ItemInHandLayer<>(this,context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(MineSpriteEntity entity) {
        return TEXTURE;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        var body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(32, 0).addBox(-3.5F, 0, -2, 7, 7, 4), PartPose.offset(0, 11, .5F));
        body.addOrReplaceChild("scarf",
                CubeListBuilder.create().texOffs(18, 42).addBox(-3, 0, -2, 6, 2, 4), PartPose.offset(0, -.5F, -.85F));
        var pack = body.addOrReplaceChild("backpack",
                CubeListBuilder.create().texOffs(0, 32).addBox(-3, 0, 0, 6, 6, 3), PartPose.offset(0, 1.25F, 2));
        pack.addOrReplaceChild("roll",
                CubeListBuilder.create().texOffs(0, 43).addBox(-3, 0, 0, 6, 2, 3), PartPose.offset(0, -1, .5F));
        pack.addOrReplaceChild("clasp",
                CubeListBuilder.create().texOffs(34, 37).addBox(-1, 0, 0, 2, 2, 1), PartPose.offset(0, 1.75F, 2.95F));
        var head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0).addBox(-4, -7, -3.5F, 8, 7, 7), PartPose.offset(0, 11, -.65F));
        head.addOrReplaceChild("hood", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-4, -7, -3.5F, 8, 7, 7, new CubeDeformation(.25F)), PartPose.ZERO);
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(24, 32)
                .addBox(-1, -3, -5.15F, 2, 2, 2, new CubeDeformation(-.15F)), PartPose.ZERO);
        root.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(32, 16)
                .addBox(-1.5F, 0, -1.5F, 3, 8, 3), PartPose.offset(-4.75F, 11.5F, .25F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(32, 16).mirror()
                .addBox(-1.5F, 0, -1.5F, 3, 8, 3), PartPose.offset(4.75F, 11.5F, .25F));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create().texOffs(48, 16)
                .addBox(-1.5F, 0, -1.5F, 3, 6, 3), PartPose.offset(-1.8F, 18, .5F));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(48, 16).mirror()
                .addBox(-1.5F, 0, -1.5F, 3, 6, 3), PartPose.offset(1.8F, 18, .5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    public static final class Model extends HierarchicalModel<MineSpriteEntity> implements net.minecraft.client.model.ArmedModel {
        private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);
        private final ModelPart root;
        private final ModelPart body;
        private final ModelPart head;
        private final ModelPart rightArm;
        private final ModelPart leftArm;
        private final ModelPart rightLeg;
        private final ModelPart leftLeg;

        public Model(ModelPart root) {
            this.root = root;
            body = root.getChild("body");
            head = root.getChild("head");
            rightArm = root.getChild("right_arm");
            leftArm = root.getChild("left_arm");
            rightLeg = root.getChild("right_leg");
            leftLeg = root.getChild("left_leg");
        }

        @Override
        public ModelPart root() {
            return root;
        }
        @Override public void translateToHand(net.minecraft.world.entity.HumanoidArm arm,com.mojang.blaze3d.vertex.PoseStack pose){
            (arm==net.minecraft.world.entity.HumanoidArm.RIGHT?rightArm:leftArm).translateAndRotate(pose);pose.translate(0,-.25,0);
        }

        @Override
        public void setupAnim(
                MineSpriteEntity entity,
                float limbSwing,
                float limbSwingAmount,
                float ageInTicks,
                float netHeadYaw,
                float headPitch
        ) {
            head.yRot = netHeadYaw * DEG_TO_RAD;
            head.xRot = headPitch * DEG_TO_RAD;
            rightLeg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
            leftLeg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
            rightArm.xRot = leftLeg.xRot * 0.8F;
            leftArm.xRot = rightLeg.xRot * 0.8F;
            rightArm.zRot = .045F;
            leftArm.zRot = -.045F;
            body.zRot = Mth.sin(limbSwing * .6662F) * .045F * limbSwingAmount;
        }
    }
}
