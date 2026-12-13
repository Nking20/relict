package com.foam.relict.world;

import com.foam.relict.RelictMod;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@EventBusSubscriber(modid = RelictMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class DevTutorialRuinsPack {
    private DevTutorialRuinsPack() {}

    @SubscribeEvent
    public static void addPack(AddPackFindersEvent event) {
        String directory = System.getProperty("relict.devTutorialRuinsPack");
        if (directory == null || event.getPackType() != PackType.SERVER_DATA) return;
        Path root = Path.of(directory);
        if (!Files.isRegularFile(root.resolve("pack.mcmeta"))) return;
        var location = new PackLocationInfo("relict/tutorial-ruins-local",
                Component.literal("Relict Tutorial Ruins (local development)"), PackSource.BUILT_IN, Optional.empty());
        var selection = new PackSelectionConfig(true, Pack.Position.TOP, true);
        event.addRepositorySource(output -> {
            var pack = Pack.readMetaAndCreate(location, new PathPackResources.PathResourcesSupplier(root),
                    PackType.SERVER_DATA, selection);
            if (pack != null) output.accept(pack);
        });
    }
}
