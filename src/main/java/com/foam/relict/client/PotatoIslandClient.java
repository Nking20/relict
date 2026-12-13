package com.foam.relict.client;

import com.foam.relict.RelictMod;
import com.foam.relict.world.PotatoIslandBlocks;
import net.minecraft.client.renderer.BiomeColors;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class PotatoIslandClient {
    private static final int FIELDS_FOLIAGE = 0x218F46;

    private PotatoIslandClient() {}

    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> level == null || pos == null ? FIELDS_FOLIAGE
                : BiomeColors.getAverageFoliageColor(level, pos), PotatoIslandBlocks.LEAVES.get());
    }

    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> FIELDS_FOLIAGE, PotatoIslandBlocks.LEAVES.get());
    }
}
