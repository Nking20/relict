package com.foam.relict.client;

import com.foam.relict.prim.PhotoArchive;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.*;
import java.util.*;
import net.minecraft.Util;
import net.minecraft.client.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.network.PacketDistributor;
import static com.foam.relict.prim.PhotoArchive.*;

@EventBusSubscriber(modid="relict",value=Dist.CLIENT)
public final class PhotoViewer extends Screen {
    private static final LinkedHashMap<UUID,ResourceLocation> cache=new LinkedHashMap<>(64,.75f,true);
    private static final LinkedHashMap<UUID,Long> requested=new LinkedHashMap<>();
    private static long nextRequest;
    private final CompoundTag tag;
    private PhotoViewer(ItemStack print){super(print.getHoverName());tag=metadata(print);}
    static void open(ItemStack print){Minecraft.getInstance().setScreen(new PhotoViewer(print));}
    static void capture(Minecraft mc,UUID ticket){
        byte[] bytes=new byte[SIZE];
        try(var source=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            double scale=Math.min(source.getWidth()/(double)WIDTH,source.getHeight()/(double)HEIGHT);
            int i=0;
            for(int y=0;y<HEIGHT;y++)for(int x=0;x<WIDTH;x++){
                int sx=(int)(source.getWidth()*.5+(x+.5-WIDTH*.5)*scale);
                int sy=(int)(source.getHeight()*.5+(y+.5-HEIGHT*.5)*scale);
                int abgr=source.getPixelRGBA(sx,sy);
                int rgb=((abgr&248)<<8)|((abgr>>5)&2016)|((abgr>>19)&31);
                bytes[i++]=(byte)(rgb>>8);bytes[i++]=(byte)rgb;
            }
        }
        for(int n=0;n<3;n++)PacketDistributor.sendToServer(new Part(ticket,n,Arrays.copyOfRange(bytes,n*PART,(n+1)*PART)));
    }
    static void receive(PhotoArchive.Image image){
        if(!requested.containsKey(image.id()))return;
        if(image.bytes().length!=SIZE){requested.put(image.id(),Long.MAX_VALUE);return;}
        requested.remove(image.id());
        var pixels=new NativeImage(WIDTH,HEIGHT,false);
        for(int i=0;i<SIZE;i+=2){
            int rgb=((image.bytes()[i]&255)<<8)|(image.bytes()[i+1]&255);
            int r=(rgb>>11)*255/31,g=((rgb>>5)&63)*255/63,b=(rgb&31)*255/31;
            pixels.setPixelRGBA((i/2)%WIDTH,(i/2)/WIDTH,0xff000000|(b<<16)|(g<<8)|r);
        }
        var textures=Minecraft.getInstance().getTextureManager();
        cache.put(image.id(),textures.register("relict_print",new DynamicTexture(pixels)));
        if(cache.size()>64)textures.release(cache.pollFirstEntry().getValue());
    }
    private static ResourceLocation texture(CompoundTag tag,int frame){
        if(!tag.hasUUID("Print"))return null;
        var id=tag.getUUID("Print");var result=cache.get(id);
        long now=Util.getMillis();
        if(result==null&&now>=nextRequest&&now>=requested.getOrDefault(id,0L)){
            nextRequest=now+140;
            requested.put(id,now+3500);
            if(requested.size()>128)requested.pollFirstEntry();
            PacketDistributor.sendToServer(new Fetch(id,frame));
        }
        return result;
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event){
        var textures=Minecraft.getInstance().getTextureManager();
        cache.values().forEach(textures::release);cache.clear();requested.clear();nextRequest=0;
        PeCameraCapture.disconnect();PrimRenderers.CAPES.clear();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);
        int w=Math.min(width-28,(height-78)*16/9),h=w*9/16,c=width/2,x=c-w/2,y=(height-h)/2-10;
        g.fill(x-6,y-6,x+w+6,y+h+33,0xfff4efdd);
        var image=texture(tag,-1);
        if(image!=null)g.blit(image,x,y,w,h,0f,0f,WIDTH,HEIGHT,WIDTH,HEIGHT);
        else g.drawCenteredString(font,Component.translatable(tag.hasUUID("Print")&&requested.getOrDefault(tag.getUUID("Print"),0L)!=Long.MAX_VALUE?
                "message.relict.photo.loading":"message.relict.photo.missing"),c,y+h/2,0xff9c6352);
        long ticks=tag.getLong("Ticks");
        String clock=String.format(Locale.ROOT,"%02d:%02d",(ticks/1000+6)%24,(ticks%1000)*60/1000);
        g.drawCenteredString(font,title,c,y-20,0xffffffff);
        line(g,tag.getString("Author")+"   "+tag.getString("Date")+"   #"+tag.getString("Number"),y+h+5);
        String world=tag.getString("World");
        line(g,Component.translatableWithFallback("dimension."+world.replace(':','.'),world).getString()+" · "+
                Component.translatable(tag.getString("Biome")).getString()+"   "+tag.getString("Location")+"   "+
                Component.translatable("message.relict.photo.day",ticks/24000+1,clock).getString(),y+h+17);
    }
    private void line(GuiGraphics g,String text,int y){
        float scale=Math.min(1f,(width-18f)/Math.max(1,font.width(text)));
        g.pose().pushPose();g.pose().translate(width*.5f,y,0);g.pose().scale(scale,scale,1);
        g.drawString(font,text,-font.width(text)/2,0,0xff302d29,false);g.pose().popPose();
    }
    @SubscribeEvent public static void frame(RenderItemInFrameEvent event){
        var frame=event.getItemFrameEntity();
        if(Minecraft.getInstance().player==null||frame.distanceToSqr(Minecraft.getInstance().player)>63*63)return;
        var image=texture(metadata(event.getItemStack()),frame.getId());
        if(image==null)return;
        event.setCanceled(true);
        int light=frame instanceof GlowItemFrame?LightTexture.FULL_BRIGHT:event.getPackedLight();
        var pose=event.getPoseStack().last();
        quad(event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS)),
                pose,.394f,.231f,.006f,light,0xfff4efdd,true);
        quad(event.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(image)),pose,.375f,.2109375f,.009f,light,-1,false);
    }
    private static void quad(VertexConsumer out,PoseStack.Pose pose,float x,float y,float z,int light,int color,boolean border){
        float u=0,v=0,du=1,dv=1;
        if(border){
            var sprite=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS)
                    .apply(ResourceLocation.withDefaultNamespace("block/white_concrete"));
            u=sprite.getU0();v=sprite.getV0();du=sprite.getU1()-u;dv=sprite.getV1()-v;
        }
        vertex(out,pose,-x,-y,z,u,v+dv,light,color);vertex(out,pose,x,-y,z,u+du,v+dv,light,color);
        vertex(out,pose,x,y,z,u+du,v,light,color);vertex(out,pose,-x,y,z,u,v,light,color);
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,float x,float y,float z,float u,float v,int light,int color){
        out.addVertex(pose,x,y,z).setColor(color).setUv(u,v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose,0,0,1);
    }
}
