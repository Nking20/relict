package com.foam.relict.client;

import com.foam.relict.potato.PotatoAdventure;
import java.util.Set;
import net.minecraft.client.model.BatModel;
import net.minecraft.client.model.GuardianModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Guardian;

/** Model layers used by the local 24w14potato skins, separate from the vanilla model registry. */
final class PotatoMobModels {
    static final ModelLayerLocation BATATO = new ModelLayerLocation(PotatoAdventure.id("batato"), "main");
    static final ModelLayerLocation SLAB = new ModelLayerLocation(PotatoAdventure.id("potato_guardian"), "main");

    private PotatoMobModels() {}

    static LayerDefinition batato() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, 17, 0));
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(19, 20).addBox(-1.5F, -2, -.01F, 13, 12, 0, Set.of(Direction.NORTH))
                .texOffs(6, 20).mirror().addBox(-1.5F, -2, .01F, 13, 12, 0, Set.of(Direction.SOUTH)),
                PartPose.offset(0, 17, 0));
        var right = body.addOrReplaceChild("right_wing",
                CubeListBuilder.create().texOffs(12, 0).addBox(-2, -2, 0, 2, 7, 0), PartPose.offset(-1.5F, 0, 0));
        right.addOrReplaceChild("right_wing_tip",
                CubeListBuilder.create().texOffs(16, 0).addBox(-6, -2, 0, 6, 8, 0), PartPose.offset(-2, 0, 0));
        var left = body.addOrReplaceChild("left_wing",
                CubeListBuilder.create().texOffs(12, 7).addBox(0, -2, 0, 2, 7, 0), PartPose.offset(11.5F, 2, 0));
        left.addOrReplaceChild("left_wing_tip",
                CubeListBuilder.create().texOffs(16, 8).addBox(0, -2, 0, 6, 8, 0), PartPose.offset(2, 0, 0));
        body.addOrReplaceChild("feet",
                CubeListBuilder.create().texOffs(16, 16).addBox(-1.5F, 0, 0, 3, 2, 0), PartPose.offset(3, 10, 0));
        return LayerDefinition.create(mesh, 32, 32);
    }

    static LayerDefinition slab() {
        var mesh = new MeshDefinition();
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, 16, -8, 12, 6, 16)
                .texOffs(0, 28).addBox(-8, 16, -6, 2, 6, 12)
                .texOffs(0, 28).addBox(6, 16, -6, 2, 6, 12, true)
                .texOffs(16, 40).addBox(-6, 14, -6, 12, 2, 12)
                .texOffs(16, 40).addBox(-6, 22, -6, 12, 2, 12), PartPose.ZERO);
        var spike = CubeListBuilder.create().texOffs(0, 0).addBox(-1, -4.5F, -1, 2, 9, 2);
        for (int i = 0; i < 12; i++) head.addOrReplaceChild("spike" + i, spike, PartPose.ZERO);
        head.addOrReplaceChild("eye", CubeListBuilder.create().texOffs(8, 0).addBox(-1, 18, 0, 2, 2, 1),
                PartPose.offset(0, 0, -8.25F));
        var tail = head.addOrReplaceChild("tail0",
                CubeListBuilder.create().texOffs(40, 0).addBox(-2, 17, 7, 4, 4, 8), PartPose.ZERO);
        tail = tail.addOrReplaceChild("tail1", CubeListBuilder.create().texOffs(0, 54).addBox(0, 17, 0, 3, 3, 7),
                PartPose.offset(-1.5F, .5F, 14));
        tail.addOrReplaceChild("tail2", CubeListBuilder.create().texOffs(41, 32).addBox(0, 17, 0, 2, 2, 6)
                .texOffs(25, 19).addBox(1, 13.5F, 3, 1, 9, 9), PartPose.offset(.5F, .5F, 6));
        return LayerDefinition.create(mesh, 64, 64);
    }

    static final class SlabModel extends GuardianModel {
        private static final float[] Z = {6, -6, 0, 0, -6, -6, 6, 6, 6, -6, -6, 6};
        private final ModelPart[] fins = new ModelPart[12];

        SlabModel(ModelPart root) {
            super(root);
            for (int i = 0; i < fins.length; i++) fins[i] = root.getChild("head").getChild("spike" + i);
        }

        @Override
        public void setupAnim(Guardian fish, float walk, float speed, float age, float yaw, float pitch) {
            super.setupAnim(fish, walk, speed, age, yaw, pitch);
            boolean grounded = !fish.isInWater() && fish.onGround();
            float retract = (1 - fish.getSpikesAnimation(age - fish.tickCount)) * .55F;
            for (int i = 0; i < fins.length; i++) {
                var fin = fins[i];
                float reach = 1 + Mth.cos(age * 1.5F + i) * .01F - retract;
                fin.x = i < 4 ? 0 : i < 8 ? 3 : -3;
                fin.y = 19;
                fin.z = Z[i] * reach;
                fin.xRot = fin.yRot = 0;
                fin.zRot = Mth.PI * (i < 4 ? (grounded ? 1 : 0) : i < 8 ? .5F : -.5F);
                fin.visible = i >= 4 || !grounded;
            }
        }
    }
}
