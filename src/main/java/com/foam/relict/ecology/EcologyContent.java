package com.foam.relict.ecology;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.*;

public final class EcologyContent {
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredItem<Item> DUST=ITEMS.registerSimpleItem("temporal_dust");
    public static final DeferredBlock<Buttercup> BUTTERCUP=BLOCKS.registerBlock("buttercup",Buttercup::new,BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION));
    public static final DeferredBlock<FlowerBlock> PAEONIA = BLOCKS.registerBlock("paeonia",
            properties -> new FlowerBlock(MobEffects.REGENERATION, 5, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY));
    public static final DeferredBlock<FlowerPotBlock> POTTED_PAEONIA = BLOCKS.registerBlock("potted_paeonia",
            properties -> new FlowerPotBlock(() -> (FlowerPotBlock) Blocks.FLOWER_POT, PAEONIA, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POTTED_POPPY));
    public static final DeferredBlock<Block> RUBY_BLOCK=BLOCKS.registerSimpleBlock("ruby_block",BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK));
    static {
        ITEMS.registerSimpleBlockItem(BUTTERCUP);
        ITEMS.registerSimpleBlockItem(RUBY_BLOCK);
        ITEMS.registerSimpleBlockItem(PAEONIA);
    }
    public static final class Buttercup extends FlowerBlock {
        public Buttercup(Properties p){super(net.minecraft.world.effect.MobEffects.SATURATION,.35F,p);}
        @Override protected boolean mayPlaceOn(BlockState soil,BlockGetter level,BlockPos p){
            return soil.is(ModBlocks.GRASS_BLOCK.get())||soil.is(ModBlocks.DIRT.get())||super.mayPlaceOn(soil,level,p);
        }
        @Override public com.mojang.serialization.MapCodec<FlowerBlock> codec(){return simpleCodec(Buttercup::new);}
    }
    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);
        ClassicJungleWood.register(bus);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() ->
                ((FlowerPotBlock) Blocks.FLOWER_POT).addPlant(
                        ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "paeonia"), POTTED_PAEONIA)));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(TemporalLoot::onDrops);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey().equals(com.foam.relict.registry.ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));
        });
    }
}
