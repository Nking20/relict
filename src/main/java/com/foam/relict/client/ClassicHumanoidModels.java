package com.foam.relict.client;

import com.foam.relict.RelictMod;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.SkeletonModel;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Editable native model definitions: release-1.0 skins have a 64x32 mirrored-arm UV layout. */
public final class ClassicHumanoidModels {
    public static final ModelLayerLocation ZOMBIE = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_zombie"), "main");

    private ClassicHumanoidModels() {
    }

    public static LayerDefinition zombieLayer() {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(40, 16).mirror()
                .addBox(-1, -2, -2, 4, 12, 4), PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create().texOffs(0, 16).mirror()
                .addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(1.9F, 12, 0));
        return LayerDefinition.create(mesh, 64, 32);
    }

    public static final class Zombie extends ZombieModel<net.minecraft.world.entity.monster.Zombie> {
        public Zombie(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(net.minecraft.world.entity.monster.Zombie entity, float walk, float amount,
                              float age, float yaw, float pitch) {
            attackTime = 0;
            super.setupAnim(entity, walk, amount, age, yaw, pitch);
            // The original arms stay forward; attacking does not raise/swing them.
            rightArm.xRot = leftArm.xRot = -Mth.HALF_PI;
            rightArm.yRot = -0.1F;
            leftArm.yRot = 0.1F;
            rightArm.zRot = Mth.cos(age * 0.09F) * 0.05F + 0.05F;
            leftArm.zRot = -rightArm.zRot;
            rightArm.xRot += Mth.sin(age * 0.067F) * 0.05F;
            leftArm.xRot -= Mth.sin(age * 0.067F) * 0.05F;
        }
    }

    public static final class Skeleton extends SkeletonModel<net.minecraft.world.entity.monster.Skeleton> {
        public Skeleton(ModelPart root) {
            super(root);
        }

        @Override
        public void setupAnim(net.minecraft.world.entity.monster.Skeleton entity, float walk, float amount,
                              float age, float yaw, float pitch) {
            boolean armed = entity.getMainHandItem().is(net.minecraft.world.item.Items.BOW);
            if (armed) attackTime = 0;
            rightArmPose = leftArmPose = HumanoidModel.ArmPose.EMPTY;
            super.setupAnim(entity, walk, amount, age, yaw, pitch);
            if (!armed) return; // Keep the melee swing from the vanilla skeleton model.
            // Target acquisition raises both arms immediately; there is no bow-use windup.
            if (entity.isAggressive()) {
                rightArm.xRot = leftArm.xRot = -Mth.HALF_PI + head.xRot;
                rightArm.yRot = head.yRot - 0.1F;
                leftArm.yRot = head.yRot + 0.1F + 0.4F;
            } else {
                rightArm.xRot = Mth.cos(walk * 0.6662F + Mth.PI) * amount;
                leftArm.xRot = Mth.cos(walk * 0.6662F) * amount;
                rightArm.yRot = leftArm.yRot = 0;
            }
            rightArm.zRot = Mth.cos(age * 0.09F) * 0.05F + 0.05F;
            leftArm.zRot = -rightArm.zRot;
            rightArm.xRot += Mth.sin(age * 0.067F) * 0.05F;
            leftArm.xRot -= Mth.sin(age * 0.067F) * 0.05F;
        }
    }
}
