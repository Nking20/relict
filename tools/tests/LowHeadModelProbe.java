package com.foam.relict.client;

/** Actual shared pose function, no client or GPU required. */
public class LowHeadModelProbe {
    private static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    public static void main(String[] args){
        var model=new History020Renderers.LowHeadModel(ClassicHumanoidModels.zombieLayer().bakeRoot());
        History020Renderers.actionPose(model,false,.5F,false,0);check(model.rightArm.xRot< -1.0F,"Visible right-handed slash");
        History020Renderers.actionPose(model,true,.5F,false,0);check(model.leftArm.xRot< -1.0F,"Visible left-handed slash");
        History020Renderers.actionPose(model,false,0,true,0);check(model.leftArm.xRot< -1.3F&&model.leftArm.xRot> -1.6F,"Food reaches face in offhand");
        check(model.head.x==0&&model.head.y==0,"Original head/bone geometry unchanged");
        System.out.println("LOW HEAD MODEL PASS: both attack arms and offhand eating pose; not an in-game render.");
    }
}
