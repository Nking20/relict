package com.foam.relict.ecology;

import com.foam.relict.RelictMod;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

public final class ClassicJungleWood {
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    private static ResourceKey<net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?,?>> tree(String name){
        return ResourceKey.create(Registries.CONFIGURED_FEATURE,ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,name));
    }
    private static final TreeGrower GROWER=new TreeGrower("relict:classic_jungle",Optional.of(tree("classic_mega_jungle_tree")),
            Optional.of(tree("classic_jungle_tree")),Optional.empty());
    public static final DeferredBlock<RotatedPillarBlock> LOG=BLOCKS.registerBlock("classic_jungle_log",RotatedPillarBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_LOG));
    public static final DeferredBlock<Block> PLANKS=BLOCKS.registerSimpleBlock("classic_jungle_planks",BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_PLANKS));
    public static final DeferredBlock<LeavesBlock> LEAVES=BLOCKS.registerBlock("classic_jungle_leaves",LeavesBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_LEAVES));
    public static final DeferredBlock<SaplingBlock> SAPLING=BLOCKS.registerBlock("classic_jungle_sapling",p->new SaplingBlock(GROWER,p),BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_SAPLING));
    public static final DeferredBlock<StairBlock> STAIRS=BLOCKS.registerBlock("classic_jungle_stairs",p->new StairBlock(PLANKS.get().defaultBlockState(),p),BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_STAIRS));
    public static final DeferredBlock<SlabBlock> SLAB=BLOCKS.registerBlock("classic_jungle_slab",SlabBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.JUNGLE_SLAB));
    static{for(var block:List.of(LOG,PLANKS,LEAVES,SAPLING,STAIRS,SLAB))ITEMS.registerSimpleBlockItem(block);}
    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);
        bus.addListener((net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent e)->e.enqueueWork(()->{
            var fire=(FireBlock)Blocks.FIRE;
            fire.setFlammable(LOG.get(),5,5);fire.setFlammable(LEAVES.get(),30,60);fire.setFlammable(SAPLING.get(),60,100);
            for(var block:List.of(PLANKS,STAIRS,SLAB))fire.setFlammable(block.get(),5,20);
        }));
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey().equals(com.foam.relict.registry.ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));
        });
    }
}
