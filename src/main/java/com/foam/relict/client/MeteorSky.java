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
        int age=OldSky.showerTime(level.getDayTime());
        if(age<0) return;
        int sequence=age/37;
        var random=new java.util.Random(sequence*234743L+level.getDayTime()/24000L);
        float t=(age%37+event.getPartialTick().getGameTimeDeltaPartialTick(false))/(12+random.nextInt(19));
        if(t>=1) return;
        var matrix=new Matrix4f(event.getModelViewMatrix()).rotateY(random.nextFloat()*6.283185F)
                .rotateX(.43F+random.nextFloat()*.74F).rotateZ(-.55F);
        int rgb=switch(random.nextInt(8)){case 0->0xffebbc;case 1->0xb4daff;default->0xffffff;};
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        try {
            var buffer=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
            for(int i=0;i<22;i++){
                float x=(t-.5F)*47-i*.42F, h=i==0?.32F:.15F;
                int color=rgb|((int)(255*Math.sin(t*Math.PI)*(1-i/22F))<<24);
                buffer.addVertex(matrix,x,-h,-75).setColor(color);
                buffer.addVertex(matrix,x+.42F,-h,-75).setColor(color);
                buffer.addVertex(matrix,x+.42F,h,-75).setColor(color);
                buffer.addVertex(matrix,x,h,-75).setColor(color);
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        } finally { RenderSystem.depthMask(true); RenderSystem.disableBlend(); }
    }
}
