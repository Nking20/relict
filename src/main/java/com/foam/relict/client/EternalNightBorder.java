package com.foam.relict.client;

import com.foam.relict.world.EternalNight;
import com.foam.relict.world.OldWorldKeys;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.QuartPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

@EventBusSubscriber(modid="relict",value=Dist.CLIENT)
public final class EternalNightBorder {
    private static final ResourceLocation FORCEFIELD=ResourceLocation.withDefaultNamespace("textures/misc/forcefield.png");
    private static final int RANGE=10;

    private record Edge(int x,int z,boolean alongZ){}
    private static java.util.List<Edge> edges=java.util.List.of();
    private static net.minecraft.client.multiplayer.ClientLevel cachedLevel;
    private static int cachedX,cachedZ;
    private static long scannedAt;

    private static void refresh(net.minecraft.client.multiplayer.ClientLevel level,int x0,int z0){
        long now=Util.getMillis();
        if(cachedLevel==level&&cachedX==x0&&cachedZ==z0&&now-scannedAt<400)return;
        cachedLevel=level;
        cachedX=x0;
        cachedZ=z0;
        scannedAt=now;
        int size=2*RANGE+2;
        byte[][] cells=new byte[size][size];
        for(int x=0;x<size;x++)for(int z=0;z<size;z++){
            Boolean in=EternalNight.column(level,x0+x,z0+z);
            cells[x][z]=(byte)(in==null?0:in?1:2);
        }
        var next=new java.util.ArrayList<Edge>();
        for(int x=0;x<size-1;x++)for(int z=0;z<size-1;z++){
            byte cell=cells[x][z];
            if(cell==0)continue;
            int bx=QuartPos.toBlock(x0+x),bz=QuartPos.toBlock(z0+z);
            if(cells[x+1][z]!=0&&cells[x+1][z]!=cell)next.add(new Edge(bx+4,bz,true));
            if(cells[x][z+1]!=0&&cells[x][z+1]!=cell)next.add(new Edge(bx,bz+4,false));
        }
        edges=next;
    }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        if(event.getStage()!=RenderLevelStageEvent.Stage.AFTER_WEATHER)return;
        var level=Minecraft.getInstance().level;
        if(level==null||!level.dimension().equals(OldWorldKeys.OLD_WORLD)||EternalNight.open(level.getDayTime())){
            cachedLevel=null;
            edges=java.util.List.of();
            return;
        }
        var camera=event.getCamera().getPosition();
        int x0=QuartPos.fromBlock(Mth.floor(camera.x))-RANGE;
        int z0=QuartPos.fromBlock(Mth.floor(camera.z))-RANGE;
        refresh(level,x0,z0);
        if(edges.isEmpty())return;
        float shift=(Util.getMillis()%3000L)/3000F;
        // LevelRenderer has already placed the camera rotation on the model-view stack.
        // Like the vanilla world border, submit only camera-relative positions here.
        float height=Minecraft.getInstance().gameRenderer.getDepthFar();
        float v=shift-(float)Mth.frac(camera.y*.5);
        var walls=new java.util.ArrayList<Wall>();
        for(var edge:edges){
            float bx=(float)(edge.x-camera.x),bz=(float)(edge.z-camera.z);
            float xx=bx+(edge.alongZ?0:4),zz=bz+(edge.alongZ?4:0);
            int start=color(bx,bz),end=color(xx,zz);
            if((start>>>24)==0&&(end>>>24)==0)continue;
            walls.add(new Wall(bx,bz,xx,zz,start,end));
        }
        if(walls.isEmpty())return;
        var priorShader=RenderSystem.getShader();
        var priorColor=RenderSystem.getShaderColor().clone();
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.polygonOffset(-3F,-3F);
        RenderSystem.enablePolygonOffset();
        RenderSystem.setShaderColor(1F,1F,1F,1F);
        try {
            // Draw the closest boundary surface into depth before blending the stripes.
            // Otherwise every turn in the contour contributes another bright layer.
            RenderSystem.disableBlend();
            RenderSystem.depthMask(true);
            RenderSystem.colorMask(false,false,false,false);
            RenderSystem.setShader(GameRenderer::getPositionShader);
            var depth=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
            for(var wall:walls){
                depth.addVertex(wall.x,-height,wall.z);
                depth.addVertex(wall.xx,-height,wall.zz);
                depth.addVertex(wall.xx,height,wall.zz);
                depth.addVertex(wall.x,height,wall.z);
            }
            BufferUploader.drawWithShader(depth.buildOrThrow());

            RenderSystem.colorMask(true,true,true,true);
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
            RenderSystem.setShaderTexture(0,FORCEFIELD);
            var buffer=Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
            for(var wall:walls){
                buffer.addVertex(wall.x,-height,wall.z).setUv(shift,v+height).setColor(wall.start);
                buffer.addVertex(wall.xx,-height,wall.zz).setUv(shift+2,v+height).setColor(wall.end);
                buffer.addVertex(wall.xx,height,wall.zz).setUv(shift+2,v).setColor(wall.end);
                buffer.addVertex(wall.x,height,wall.z).setUv(shift,v).setColor(wall.start);
            }
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
        finally {
            RenderSystem.colorMask(true,true,true,true);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.polygonOffset(0F,0F);
            RenderSystem.disablePolygonOffset();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(priorColor[0],priorColor[1],priorColor[2],priorColor[3]);
            RenderSystem.setShader(()->priorShader);
        }
    }

    private record Wall(float x,float z,float xx,float zz,int start,int end){}

    private static int color(float x,float z){
        float distance=(float)Math.hypot(x,z);
        float fade=Mth.clamp((40-distance)/22,0,1);
        return ((int)(206*fade)<<24)|0x3798ff;
    }
}
