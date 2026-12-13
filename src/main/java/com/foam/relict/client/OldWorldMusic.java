package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.restoration.RestorationContent;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.Music;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/** One native MusicManager and one equal-weight pool, not a second audio scheduler. */
@EventBusSubscriber(modid=RelictMod.MODID,value=Dist.CLIENT)
public final class OldWorldMusic {
    private OldWorldMusic(){}
    private static final Music POOL=new Music(RestorationContent.MUSIC,6000,14400,true);
    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void select(SelectMusicEvent event){
        var l=Minecraft.getInstance().level;
        if(l!=null&&l.dimension().equals(OldWorldKeys.OLD_WORLD))event.overrideMusic(POOL);
        else if(event.getPlayingMusic()!=null&&event.getPlayingMusic().getLocation().equals(RestorationContent.MUSIC.getId())&&event.getMusic()!=null){
            // Stop the old-world selection on exit even if the overworld normally
            // retains an already playing track. All later selection is vanilla.
            var m=event.getMusic();event.setMusic(new Music(m.getEvent(),m.getMinDelay(),m.getMaxDelay(),true));
        }
    }
}
