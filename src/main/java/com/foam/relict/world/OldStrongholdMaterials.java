package com.foam.relict.world;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.*;

/** Separate old stone-brick palette; vanilla blocks and their textures remain untouched. */
public final class OldStrongholdMaterials {
    private OldStrongholdMaterials(){}
    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredBlock<Block> BRICKS=BLOCKS.registerSimpleBlock("classic_stone_bricks",BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS));
    public static final DeferredBlock<Block> MOSSY=BLOCKS.registerSimpleBlock("classic_mossy_stone_bricks",BlockBehaviour.Properties.ofFullCopy(Blocks.MOSSY_STONE_BRICKS));
    public static final DeferredBlock<Block> CRACKED=BLOCKS.registerSimpleBlock("classic_cracked_stone_bricks",BlockBehaviour.Properties.ofFullCopy(Blocks.CRACKED_STONE_BRICKS));
    public static final DeferredBlock<StairBlock> STAIRS=BLOCKS.registerBlock("classic_stone_brick_stairs",p->new StairBlock(BRICKS.get().defaultBlockState(),p),BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICK_STAIRS));
    public static final DeferredBlock<SlabBlock> SLAB=BLOCKS.registerBlock("classic_stone_brick_slab",SlabBlock::new,BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICK_SLAB));
    public static final DeferredBlock<InfestedBlock> INFESTED=BLOCKS.registerBlock("classic_infested_stone_bricks",p->new InfestedBlock(BRICKS.get(),p),BlockBehaviour.Properties.ofFullCopy(Blocks.INFESTED_STONE_BRICKS));
    static{for(var block:java.util.List.of(BRICKS,MOSSY,CRACKED,STAIRS,SLAB))ITEMS.registerSimpleBlockItem(block);}
    public static void register(IEventBus bus){
        BLOCKS.register(bus);ITEMS.register(bus);
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey()))ITEMS.getEntries().forEach(i->e.accept(i.get()));});
    }
}
