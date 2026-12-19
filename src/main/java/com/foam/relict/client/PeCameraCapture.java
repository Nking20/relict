package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.prim.*;
import net.minecraft.client.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderFrameEvent;

@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT)
public final class PeCameraCapture {
    private PeCameraCapture(){}
    private static CameraCapturePayload pending;
    // Give every recent, explicit camera click its own authorization; a click rejected by the
    // server must not replace the authorization for the camera that is already counting down.
    private static final java.util.LinkedHashMap<java.util.UUID,Long> armed=new java.util.LinkedHashMap<>();
    static void arm(java.util.UUID id){
        long now=net.minecraft.Util.getMillis();
        armed.values().removeIf(expires->expires<=now);
        armed.remove(id);armed.put(id,now+20000);
        if(armed.size()>16)armed.pollFirstEntry();
    }
    private static Entity previousCamera,photoCamera;
    private static CameraType previousPerspective;
    private static boolean previousHideGui,switched;
    private static int frames;
    public static void request(CameraCapturePayload packet){
        Long expires=armed.remove(packet.entityUuid());
        if(pending==null&&expires!=null&&net.minecraft.Util.getMillis()<expires){
            pending=packet;frames=0;
        }
    }
    static void disconnect(){armed.clear();if(pending!=null)restore(Minecraft.getInstance());}
    @SubscribeEvent public static void afterFrame(RenderFrameEvent.Post event){
        if(pending==null)return;Minecraft mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null){restore(mc);return;}
        if(switched&&mc.screen!=null){mc.gui.getChat().addMessage(Component.translatable("message.relict.camera.cancelled"));restore(mc);return;}
        // Never close a player's menu to take a photo, or accidentally photograph that menu.
        if(!switched&&mc.screen!=null){if(++frames>200){mc.gui.getChat().addMessage(Component.translatable("message.relict.camera.cancelled"));restore(mc);}return;}
        try{
            if(!switched){
                Entity target=mc.level.getEntity(pending.entityId());
                photoCamera=target instanceof PeCameraEntity&&target.getUUID().equals(pending.entityUuid())?target:null;
                previousCamera=mc.getCameraEntity();previousPerspective=mc.options.getCameraType();previousHideGui=mc.options.hideGui;
                switched=true;frames=0;
                if(photoCamera!=null){mc.setCameraEntity(photoCamera);mc.options.setCameraType(CameraType.FIRST_PERSON);}
                else mc.gui.getChat().addMessage(Component.translatable("message.relict.camera.player_view"));
                mc.options.hideGui=true;return;
            }
            if(photoCamera!=null&&(photoCamera.isRemoved()||photoCamera.level()!=mc.level)){
                mc.gui.getChat().addMessage(Component.translatable("message.relict.camera.cancelled"));restore(mc);return;
            }
            if(++frames<2)return;
            // On the render thread this copies the actual framebuffer before restoring the camera.
            // The vanilla callback reports the real asynchronous disk-write success/failure.
            Screenshot.grab(mc.gameDirectory,mc.getMainRenderTarget(),message->mc.execute(()->mc.gui.getChat().addMessage(message)));
            if(photoCamera!=null&&mc.getCameraEntity()==photoCamera&&!pending.ticket().equals(PhotoArchive.LOCAL_ONLY))
                PhotoViewer.capture(mc,pending.ticket(),pending.highResolution(),pending.square());
            restore(mc);
        }catch(RuntimeException failure){
            mc.gui.getChat().addMessage(Component.translatable("message.relict.camera.failed",failure.getMessage()));restore(mc);
        }
    }
    private static void restore(Minecraft mc){
        if(switched){
            mc.options.hideGui=previousHideGui;if(previousPerspective!=null)mc.options.setCameraType(previousPerspective);
            mc.setCameraEntity(previousCamera!=null&&!previousCamera.isRemoved()&&previousCamera.level()==mc.level?previousCamera:mc.player);
        }
        pending=null;previousCamera=null;photoCamera=null;previousPerspective=null;switched=false;frames=0;
    }
}
