import com.foam.relict.client.*;
import com.foam.relict.historical.*;
import com.foam.relict.registry.ModItems;
import net.minecraft.client.model.*;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.ItemStack;

/** Client model math only, not a visual screenshot or a GPU render. */
class HumanVisualProbe {
    static void check(boolean condition,String reason){if(!condition)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{
        History020Probe.main(args);
        var world=AdditionTProbe.world();
        var human=HistoricalContent.HUMAN_NPC.get().create(world);
        human.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(ModItems.IRON_AXE.get()));
        var model=new HistoricalMobRenderers.HumanModel(PlayerModel.createMesh(CubeDeformation.NONE,false).getRoot().bake(64,64));
        model.setupAnim(human,0,0,0,0,0);
        check(model.rightArmPose==HumanoidModel.ArmPose.ITEM&&model.rightArm.xRot<-.2F,"Main-hand tool gets a real held-item arm pose");
        for(var arm:HumanoidArm.values()){
            var pose=new com.mojang.blaze3d.vertex.PoseStack();model.translateToHand(arm,pose);
            var p=pose.last().pose().transformPosition(new org.joml.Vector3f());
            check(arm==HumanoidArm.RIGHT?p.x<0:p.x>0,"Hand socket stays on its own arm");
        }
        human.setItemSlot(EquipmentSlot.MAINHAND,ItemStack.EMPTY);model.setupAnim(human,0,0,0,0,0);
        check(model.rightArmPose==HumanoidModel.ArmPose.EMPTY,"Clearing a hand resets the item pose");
        var classic=HistoricalContent.HUMAN.get().create(world);
        var wobble=new HistoricalMobRenderers.WobblySteveModel(ClassicHumanoidModels.zombieLayer().bakeRoot());
        var armor=new HumanoidModel<HistoricalMobs.WobblySteve>(HumanoidModel.createMesh(CubeDeformation.NONE,0).getRoot().bake(64,64));
        for(float age:new float[]{0,5,19,40}){
            wobble.setupAnim(classic,0,0,age,0,0);wobble.copyPropertiesTo(armor);
            check(armor.head.xRot==wobble.head.xRot&&armor.head.yRot==wobble.head.yRot,"Helmet copies the animated head rather than standing still");
        }
        System.out.println("HUMAN VISUAL MATH PASS: held/empty arm poses, both hand sockets, animated helmet attachment.");
    }
}
