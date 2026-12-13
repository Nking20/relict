package com.foam.relict.client;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.fml.common.asm.enumextension.EnumProxy;
import net.neoforged.neoforge.client.IArmPoseTransformer;

/** Separate holder: enum parameters load before normal mod registration. */
public final class ClassicArmPose {
    private ClassicArmPose(){}
    public static final EnumProxy<HumanoidModel.ArmPose> BLOCK=new EnumProxy<>(HumanoidModel.ArmPose.class,false,
            (IArmPoseTransformer)(model,entity,arm)->{
                var part=arm==HumanoidArm.RIGHT?model.rightArm:model.leftArm;
                // 1.0 ModelBiped heldItem=3: 54 degrees, not the prior 72/30 pose.
                part.xRot=part.xRot*.5F-(float)(Math.PI/10)*3;
                part.yRot=0;
            });
}
