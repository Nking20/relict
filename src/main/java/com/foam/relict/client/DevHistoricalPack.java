package com.foam.relict.client;

import com.foam.relict.RelictMod;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(modid = RelictMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class DevHistoricalPack {
    private DevHistoricalPack() {}

    @SubscribeEvent
    public static void addPack(AddPackFindersEvent event) {
        String localPack = System.getProperty("relict.devHistoricalPack");
        if (localPack == null || event.getPackType() != PackType.CLIENT_RESOURCES) return;
        Path path = Path.of(localPack);
        if (!Files.isRegularFile(path)) return;
        var location = new PackLocationInfo("relict/historical-local",
                Component.literal("Relict Historical (local development)"), PackSource.BUILT_IN, Optional.empty());
        var selection = new PackSelectionConfig(true, Pack.Position.TOP, true);
        event.addRepositorySource(output -> {
            var pack = Pack.readMetaAndCreate(location, new FilePackResources.FileResourcesSupplier(path),
                    PackType.CLIENT_RESOURCES, selection);
            if (pack != null) output.accept(pack);
        });
    }
}
