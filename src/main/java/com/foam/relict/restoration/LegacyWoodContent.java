package com.foam.relict.restoration;

import com.foam.relict.RelictMod;
import com.foam.relict.expansion.ClassicExpansion;
import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.*;
import java.util.List;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.*;

/** Historical wood derivatives; copying block properties never copies vanilla's fire table. */
public final class LegacyWoodContent {
    private LegacyWoodContent(){}
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredBlock<Block> PLANKS=BLOCKS.registerSimpleBlock("classic_birch_planks",BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_PLANKS));
    public static final DeferredBlock<StairBlock> STAIRS=BLOCKS.registerBlock("classic_birch_stairs",p->new StairBlock(PLANKS.get().defaultBlockState(),p),BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_STAIRS));
    public static final DeferredBlock<SlabBlock> SLAB=BLOCKS.registerBlock("classic_birch_slab",SlabBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_SLAB));
    public static final DeferredBlock<FenceBlock> FENCE=BLOCKS.registerBlock("classic_birch_fence",FenceBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_FENCE));
    public static final DeferredBlock<FenceGateBlock> GATE=BLOCKS.registerBlock("classic_birch_fence_gate",p->new FenceGateBlock(WoodType.BIRCH,p),BlockBehaviour.Properties.ofFullCopy(Blocks.BIRCH_FENCE_GATE));
    public static final DeferredBlock<SlabBlock> OAK_SLAB=BLOCKS.registerBlock("classic_oak_slab",SlabBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SLAB));
    public static final DeferredBlock<FenceGateBlock> OAK_GATE=BLOCKS.registerBlock("classic_oak_fence_gate",p->new FenceGateBlock(WoodType.OAK,p),BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE_GATE));
    public static final DeferredBlock<Block> SPRUCE_PLANKS = BLOCKS.registerSimpleBlock("classic_spruce_planks",
            BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_PLANKS));
    public static final DeferredBlock<StairBlock> SPRUCE_STAIRS = BLOCKS.registerBlock("classic_spruce_stairs",
            properties -> new StairBlock(SPRUCE_PLANKS.get().defaultBlockState(), properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_STAIRS));
    public static final DeferredBlock<SlabBlock> SPRUCE_SLAB = BLOCKS.registerBlock("classic_spruce_slab", SlabBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_SLAB));
    public static final DeferredBlock<FenceBlock> SPRUCE_FENCE = BLOCKS.registerBlock("classic_spruce_fence", FenceBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_FENCE));
    public static final DeferredBlock<FenceGateBlock> SPRUCE_GATE = BLOCKS.registerBlock("classic_spruce_fence_gate",
            properties -> new FenceGateBlock(WoodType.SPRUCE, properties),
            BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_FENCE_GATE));
    static {
        for (var block : List.of(PLANKS, STAIRS, SLAB, FENCE, GATE, OAK_SLAB, OAK_GATE,
                SPRUCE_PLANKS, SPRUCE_STAIRS, SPRUCE_SLAB, SPRUCE_FENCE, SPRUCE_GATE)) {
            ITEMS.registerSimpleBlockItem(block);
        }
    }
    public static void configureFire(){
        var fire=(FireBlock)Blocks.FIRE;
        for(var b:List.of(ModBlocks.OAK_PLANKS.get(),ModBlocks.OAK_STAIRS.get(),HistoricalContent.OAK_FENCE.get(),PLANKS.get(),STAIRS.get(),SLAB.get(),FENCE.get(),GATE.get(),OAK_SLAB.get(),OAK_GATE.get()))fire.setFlammable(b,5,20);
        for (var block : List.of(SPRUCE_PLANKS.get(), SPRUCE_STAIRS.get(), SPRUCE_SLAB.get(), SPRUCE_FENCE.get(), SPRUCE_GATE.get())) {
            fire.setFlammable(block, 5, 20);
        }
        for(var b:List.of(ModBlocks.OAK_LOG.get(),ClassicExpansion.BIRCH_LOG.get(),ClassicExpansion.SPRUCE_LOG.get()))fire.setFlammable(b,5,5);
        for(var b:List.of(ModBlocks.OAK_LEAVES.get(),ClassicExpansion.BIRCH_LEAVES.get(),ClassicExpansion.SPRUCE_LEAVES.get()))fire.setFlammable(b,30,60);
        fire.setFlammable(ClassicExpansion.OLD_SHRUB.get(),60,100);
        for(var b:List.of(ModBlocks.OAK_SAPLING.get(),ClassicExpansion.BIRCH_SAPLING.get(),ClassicExpansion.SPRUCE_SAPLING.get()))fire.setFlammable(b,60,100);
    }
    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);
        bus.addListener((FMLCommonSetupEvent e)->e.enqueueWork(LegacyWoodContent::configureFire));
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));});
    }
}
