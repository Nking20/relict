package com.foam.relict.client;

import com.foam.relict.world.OldSky;
import com.foam.relict.world.OldWorldKeys;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.level.material.FogType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

@EventBusSubscriber(modid="relict", value=Dist.CLIENT)
public final class MeteorSky {
    @SubscribeEvent public static void sky(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_SKY) return;
        var level=Minecraft.getInstance().level;
        if(level==null || !level.dimension().equals(OldWorldKeys.OLD_WORLD) || level.isRaining()
                || event.getCamera().getFluidInCamera()!=FogType.NONE) return;
        long day=level.getDayTime();
        int tick=(int)Math.floorMod(day, 24000L);
        boolean eternal=com.foam.relict.world.EternalNight.inside(level,event.getCamera().getPosition());
        if(!eternal && (tick<13000 || tick>=23000)) return;
        int showerAge=OldSky.showerTime(day);
        boolean shower=showerAge>=0;
        long slot=Math.floorDiv(day,640L);
        int age=shower?showerAge:(int)Math.floorMod(day,640L)-new java.util.Random(slot*9127L).nextInt(241);
        if(age<0)return;
        int interval=shower?28:640;
        int sequence=age/interval;
        float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        BufferBuilder buffer=null;
        for(int back=0;back<(shower?2:1)&&sequence>=back;back++){
            int meteor=sequence-back;
            var random=new java.util.Random(meteor*234743L+(shower?Math.floorDiv(day,24000L):slot));
            float t=(age-meteor*interval+partial)/(25+random.nextInt(14));
            if(t>=1)continue;
            var matrix=new Matrix4f(event.getModelViewMatrix()).rotateY(random.nextFloat()*6.283185F)
                    .rotateX(.43F+random.nextFloat()*.74F).rotateZ(-.55F);
            int rgb=switch(random.nextInt(8)){case 0->0xffebbc;case 1->0xb4daff;default->0xffffff;};
            if(buffer==null)buffer=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
            for(int i=0;i<7;i++){
                float x=(t-.5F)*38-i*.75F, h=.34F-i*.025F;
                int color=rgb|((int)(255*Math.sin(t*Math.PI)*(1-i/7F))<<24);
                buffer.addVertex(matrix,x,-h,-75).setColor(color);
                buffer.addVertex(matrix,x+2*h,-h,-75).setColor(color);
                buffer.addVertex(matrix,x+2*h,h,-75).setColor(color);
                buffer.addVertex(matrix,x,h,-75).setColor(color);
            }
        }
        if(buffer==null)return;
        var shaders=RenderSystem.getShader();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {BufferUploader.drawWithShader(buffer.buildOrThrow());}
        finally {
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.setShader(()->shaders);
        }
    }
}
