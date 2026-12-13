package com.foam.relict.historical;

import com.foam.relict.RelictMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/** Own subtitles, vanilla Evoker audio variations. No vanilla sound event is replaced. */
public final class IceologerSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS=DeferredRegister.create(Registries.SOUND_EVENT,RelictMod.MODID);
    private static DeferredHolder<SoundEvent,SoundEvent> sound(String action){
        String path="entity.iceologer."+action;
        return SOUNDS.register(path,()->SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,path)));
    }
    public static final DeferredHolder<SoundEvent,SoundEvent> AMBIENT=sound("ambient"),HURT=sound("hurt"),DEATH=sound("death"),
            PREPARE_ATTACK=sound("prepare_attack"),CAST_SPELL=sound("cast_spell"),CELEBRATE=sound("celebrate");
    public static void register(IEventBus bus){SOUNDS.register(bus);}
    private IceologerSounds(){}
}
