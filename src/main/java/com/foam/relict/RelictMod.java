package com.foam.relict;

import com.foam.relict.client.VoidFogConfig;
import com.foam.relict.april.AprilConfig;
import com.foam.relict.april.AprilContent;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.registry.ModItems;
import com.foam.relict.registry.ModMobEffects;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

@Mod(RelictMod.MODID)
public class RelictMod {
    public static final String MODID = "relict";

    public RelictMod(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, VoidFogConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, AprilConfig.SPEC);
        ModMobEffects.register(modBus);
        com.foam.relict.registry.ModParticles.register(modBus);
        ModBlocks.register(modBus);
        com.foam.relict.world.OldStrongholdMaterials.register(modBus);
        com.foam.relict.expansion.ClassicExpansion.register(modBus);
        // Historical stairs read ModBlocks.COBBLESTONE during the block RegisterEvent.
        com.foam.relict.historical.HistoricalContent.register(modBus);
        com.foam.relict.historical.RelictExtras.register(modBus);
        com.foam.relict.historical.CraftmineGear.register(modBus);
        com.foam.relict.historical.SizePotions.register(modBus);
        com.foam.relict.restoration.RestorationContent.register(modBus);
        com.foam.relict.restoration.BetaContent.register(modBus);
        com.foam.relict.addition.AdditionContent.register(modBus);
        com.foam.relict.addition.balloon.RelictBalloons.register(modBus);
        com.foam.relict.history.utility.HistoricalUtilities.register(modBus);
        com.foam.relict.earth.EarthMobs.register(modBus);
        com.foam.relict.restoration.LegacyWoodContent.register(modBus);
        com.foam.relict.restoration.TempleContent.register(modBus);
        com.foam.relict.history.History020Blocks.register(modBus);
        com.foam.relict.history.TechnicalRelics.register(modBus);
        com.foam.relict.history.History020Mobs.register(modBus);
        ModItems.register(modBus);
        com.foam.relict.world.OldWorldMap.register(modBus);
        NeoForge.EVENT_BUS.addListener(com.foam.relict.world.OldWorldMap::onFrameJoin);
        NeoForge.EVENT_BUS.addListener(com.foam.relict.world.OldWorldMap::onFrameInteract);
        com.foam.relict.ecology.EcologyContent.register(modBus);
        ModEntities.register(modBus);
        modBus.addListener(ModEntities::registerAttributes);
        ModCreativeTabs.register(modBus);
        com.foam.relict.prim.PrimContent.register(modBus);
        AprilContent.register(modBus);
        com.foam.relict.world.PotatoIslandBlocks.register(modBus);
        com.foam.relict.potato.PotatoAdventure.register(modBus);
        com.foam.relict.potato.PotatoMaterials.register(modBus);
        com.foam.relict.potato.PotatoArchiveMachines.register(modBus);
        com.foam.relict.potato.PotatoArchivePlants.register(modBus);
        container.registerConfig(ModConfig.Type.SERVER, com.foam.relict.potato.PotatoAdventure.CONFIG,
                "relict-potato-server.toml");
        NeoForge.EVENT_BUS.addListener(ClassicMobEvents::onJoin);
        NeoForge.EVENT_BUS.addListener(ClassicMobEvents::onConversion);
        NeoForge.EVENT_BUS.addListener(ClassicMobEvents::onAnimalInteract);
    }
}
