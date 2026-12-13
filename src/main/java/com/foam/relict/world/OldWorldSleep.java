package com.foam.relict.world;

import com.foam.relict.RelictMod;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class OldWorldSleep {
    private OldWorldSleep() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void advanceSharedClock(SleepFinishedTimeEvent event) {
        if (event.getLevel() instanceof ServerLevel level && level.dimension().equals(OldWorldKeys.OLD_WORLD)) {
            // The Old World's derived level data reads the primary clock but ignores writes.
            level.getServer().overworld().setDayTime(event.getNewTime());
        }
    }
}
