package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.item.ClassicSwordItem;
import com.foam.relict.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/** 1.0 n/zr source poses, adapted from its mirrored UV sprite to generated meshes. */
@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT,bus=EventBusSubscriber.Bus.MOD)
public final class ClassicBlockingPose {
    private ClassicBlockingPose(){}
    public static void firstPerson(PoseStack pose,int sign,float equip){
        pose.translate(sign*.56F,-.52F-equip*.6F,-.72F);
        pose.mulPose(Axis.YP.rotationDegrees(sign*45));pose.scale(.4F,.4F,.4F);
        pose.translate(sign*-.5F,.2F,0);pose.mulPose(Axis.YP.rotationDegrees(sign*30));
        pose.mulPose(Axis.XP.rotationDegrees(-80));pose.mulPose(Axis.YP.rotationDegrees(sign*60));
        pose.translate(0,-.3F,0);pose.scale(1.5F,1.5F,1.5F);
        pose.mulPose(Axis.YP.rotationDegrees(sign*50));pose.mulPose(Axis.ZP.rotationDegrees(sign*-25));
        pose.translate(sign*-.4375F,.4375F,-.03125F);
        // Legacy x=0 sampled maxU; modern x=-.5 samples minU. Translation alone
        // cannot convert these frames. The missing reflection inverted the blade.
        pose.scale(-sign,1,1);
    }
    @SubscribeEvent public static void setup(FMLClientSetupEvent event){event.enqueueWork(ClassicBlockingPose::registerPredicates);}
    public static void registerPredicates(){
        var id=ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"blocking");
        ModItems.ITEMS.getEntries().forEach(holder->{if(holder.get() instanceof ClassicSwordItem)
            ItemProperties.register(holder.get(),id,(stack,level,user,seed)->user!=null&&user.isUsingItem()&&user.getUseItem()==stack?1F:0F);
        });
    }
}
