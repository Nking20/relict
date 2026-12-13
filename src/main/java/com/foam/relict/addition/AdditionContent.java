package com.foam.relict.addition;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.*;
import net.neoforged.neoforge.registries.*;

/** Independent additions; never replaces a vanilla block, cow, boat or TNT entity. */
public final class AdditionContent {
    private AdditionContent(){}
    public static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,name);}
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,RelictMod.MODID);
    public static final DeferredBlock<MiningTnt> MINING_TNT=BLOCKS.registerBlock("mining_tnt",MiningTnt::new,BlockBehaviour.Properties.ofFullCopy(Blocks.TNT));
    public static final DeferredHolder<EntityType<?>,EntityType<MiningTnt.Primed>> PRIMED_TNT=ENTITIES.register("mining_tnt",()->EntityType.Builder.<MiningTnt.Primed>of(MiningTnt.Primed::new,MobCategory.MISC).fireImmune().sized(.98F,.98F).clientTrackingRange(10).updateInterval(10).build("relict:mining_tnt"));
    public static final DeferredHolder<EntityType<?>,EntityType<Moobloom>> MOOBLOOM=ENTITIES.register("moobloom",()->EntityType.Builder.of(Moobloom::new,MobCategory.CREATURE).sized(.9F,1.4F).clientTrackingRange(10).build("relict:moobloom"));
    public static final DeferredHolder<EntityType<?>,EntityType<ClassicBoat>> BOAT=ENTITIES.register("classic_boat",()->EntityType.Builder.<ClassicBoat>of(ClassicBoat::new,MobCategory.MISC).sized(1.5F,.6F).clientTrackingRange(10).build("relict:classic_boat"));
    public static final DeferredItem<ClassicBoat.BoatItem> BOAT_ITEM=ITEMS.register("classic_boat",()->new ClassicBoat.BoatItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<DeferredSpawnEggItem> MOOBLOOM_EGG=ITEMS.register("moobloom_spawn_egg",()->new DeferredSpawnEggItem(MOOBLOOM,0xeebd32,0xfff9d3,new Item.Properties()));
    static{ITEMS.registerSimpleBlockItem(MINING_TNT);}
    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);ENTITIES.register(bus);
        bus.addListener((net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent e)->e.put(MOOBLOOM.get(),Moobloom.attributes().build()));
        bus.addListener(Moobloom::registerSpawns);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));
            if(e.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS))e.accept(MOOBLOOM_EGG.get());
        });
        NeoForge.EVENT_BUS.addListener(MiningTnt::onItemJoin);
        NeoForge.EVENT_BUS.addListener(MiningTnt::onDetonate);
        NeoForge.EVENT_BUS.addListener(MiningTnt::onExpire);
        NeoForge.EVENT_BUS.addListener(Moobloom::onBeeJoin);
    }
}
