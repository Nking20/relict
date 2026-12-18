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
    private record CachedPrint(ResourceLocation texture,int width,int height){}
    private static final LinkedHashMap<UUID,CachedPrint> cache=new LinkedHashMap<>(64,.75f,true);
    private static final LinkedHashMap<UUID,Long> requested=new LinkedHashMap<>();
    private static long nextRequest;
    private final CompoundTag tag;
    private PhotoViewer(ItemStack print){super(print.getHoverName());tag=metadata(print);}
    static void open(ItemStack print){Minecraft.getInstance().setScreen(new PhotoViewer(print));}
    static void capture(Minecraft mc,UUID ticket,boolean standard,boolean square){
        int factor=standard?2:1,w=WIDTH*factor,h=(square?SQUARE_HEIGHT:HEIGHT)*factor;
        byte[] bytes=new byte[w*h*2];
        try(var source=Screenshot.takeScreenshot(mc.getMainRenderTarget())){
            double scale=Math.min(source.getWidth()/(double)w,source.getHeight()/(double)h);
            int i=0;
            for(int y=0;y<h;y++)for(int x=0;x<w;x++){
                int sx=(int)(source.getWidth()*.5+(x+.5-w*.5)*scale);
                int sy=(int)(source.getHeight()*.5+(y+.5-h*.5)*scale);
                int abgr=source.getPixelRGBA(sx,sy);
                int rgb=((abgr&248)<<8)|((abgr>>5)&2016)|((abgr>>19)&31);
                bytes[i++]=(byte)(rgb>>8);bytes[i++]=(byte)rgb;
            }
        }
        for(int order=0,offset=0;offset<bytes.length;order++,offset+=PART){
            int end=Math.min(bytes.length,offset+PART);
            PacketDistributor.sendToServer(new Part(ticket,order,Arrays.copyOfRange(bytes,offset,end)));
        }
    }
    static void receive(PhotoArchive.Image image){
        if(!requested.containsKey(image.id()))return;
        int size=image.bytes().length;
        if(!validSize(size)){requested.put(image.id(),Long.MAX_VALUE);return;}
        requested.remove(image.id());
        int w=widthForSize(size),h=heightForSize(size);
        var pixels=new NativeImage(w,h,false);
        for(int i=0;i<size;i+=2){
            int rgb=((image.bytes()[i]&255)<<8)|(image.bytes()[i+1]&255);
            int r=(rgb>>11)*255/31,g=((rgb>>5)&63)*255/63,b=(rgb&31)*255/31;
            pixels.setPixelRGBA((i/2)%w,(i/2)/w,0xff000000|(b<<16)|(g<<8)|r);
        }
        var textures=Minecraft.getInstance().getTextureManager();
        cache.put(image.id(),new CachedPrint(textures.register("relict_print",new DynamicTexture(pixels)),w,h));
        if(cache.size()>64)textures.release(cache.pollFirstEntry().getValue().texture());
    }
    private static CachedPrint texture(CompoundTag tag,int frame){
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
        cache.values().forEach(p->textures.release(p.texture()));cache.clear();requested.clear();nextRequest=0;
        PeCameraCapture.disconnect();PrimRenderers.CAPES.clear();PrimRenderers.collection=java.util.List.of();
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public void render(GuiGraphics g,int mx,int my,float partial){
        super.render(g,mx,my,partial);
        var image=texture(tag,-1);
        int imgW=image!=null?image.width():metadataWidth(tag);
        int imgH=image!=null?image.height():metadataHeight(tag);
        int maxW=Math.max(1,width-28),maxH=Math.max(1,height-78);
        float aspect=(float)imgW/imgH;
        int w=maxW,h=Math.round(w/aspect);
        if(h>maxH){h=maxH;w=Math.round(h*aspect);}
        int c=width/2,x=c-w/2,y=(height-h)/2-10;
        g.fill(x-6,y-6,x+w+6,y+h+33,0xfff4efdd);
        if(image!=null)g.blit(image.texture(),x,y,w,h,0f,0f,image.width(),image.height(),image.width(),image.height());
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
        // In frame space the viewer is on -Z and screen right is -X, as for vanilla maps.
        var out=event.getMultiBufferSource().getBuffer(RenderType.text(image.texture()));
        float x=.375f,y=x*image.height()/image.width(),z=-1f/128f;
        vertex(out,pose,x,-y,z,0,1,light);
        vertex(out,pose,-x,-y,z,1,1,light);
        vertex(out,pose,-x,y,z,1,0,light);
        vertex(out,pose,x,y,z,0,0,light);
    }
    private static void vertex(VertexConsumer out,PoseStack.Pose pose,float x,float y,float z,float u,float v,int light){
        out.addVertex(pose,x,y,z).setColor(-1).setUv(u,v).setLight(light);
    }
}
