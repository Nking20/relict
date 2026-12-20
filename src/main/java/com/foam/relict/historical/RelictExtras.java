package com.foam.relict.historical;

import com.foam.relict.RelictMod;
import com.foam.relict.block.ClassicSpongeBlock;
import net.minecraft.data.worldgen.features.TreeFeatures;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MushroomBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class RelictExtras {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);
    private static final DeferredBlock<Block> CLAY =
            BLOCKS.registerSimpleBlock("classic_clay", copy(Blocks.CLAY));
    public static final DeferredBlock<Block> QUARTZ =
            BLOCKS.registerSimpleBlock("classic_quartz_block", copy(Blocks.QUARTZ_BLOCK));
    public static final DeferredBlock<MushroomBlock> BROWN_MUSHROOM = BLOCKS.registerBlock("classic_brown_mushroom",
            p -> new MushroomBlock(TreeFeatures.HUGE_BROWN_MUSHROOM, p), copy(Blocks.BROWN_MUSHROOM));
    public static final DeferredBlock<MushroomBlock> RED_MUSHROOM = BLOCKS.registerBlock("classic_red_mushroom",
            p -> new MushroomBlock(TreeFeatures.HUGE_RED_MUSHROOM, p), copy(Blocks.RED_MUSHROOM));
    public static final DeferredBlock<ClassicSpongeBlock> CLASSIC_SPONGE = BLOCKS.registerBlock("classic_sponge",
            ClassicSpongeBlock::new, copy(Blocks.SPONGE));
    static {
        // Existing saves keep the cauldron itself when the potion feature is removed.
        var cauldron = ResourceLocation.withDefaultNamespace("cauldron");
        BLOCKS.addAlias(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "slowness_cauldron"), cauldron);
        BLOCKS.addAlias(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "weakness_cauldron"), cauldron);
        ITEMS.registerSimpleBlockItem(CLAY);
        ITEMS.registerSimpleItem("classic_clay_ball");
        ITEMS.registerSimpleItem("classic_brick");
        ITEMS.registerSimpleBlockItem(QUARTZ);
        ITEMS.registerSimpleBlockItem(BLOCKS.registerSimpleBlock("classic_chiseled_quartz_block", copy(Blocks.CHISELED_QUARTZ_BLOCK)));
        ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock("classic_quartz_pillar", RotatedPillarBlock::new, copy(Blocks.QUARTZ_PILLAR)));
        ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock("classic_quartz_slab", SlabBlock::new, copy(Blocks.QUARTZ_SLAB)));
        ITEMS.registerSimpleBlockItem(BLOCKS.registerBlock("classic_quartz_stairs",
                p -> new StairBlock(QUARTZ.get().defaultBlockState(), p), copy(Blocks.QUARTZ_STAIRS)));
        ITEMS.registerSimpleBlockItem(BLOCKS.registerSimpleBlock("classic_smooth_quartz", copy(Blocks.SMOOTH_QUARTZ)));
        ITEMS.registerSimpleBlockItem(BROWN_MUSHROOM);
        ITEMS.registerSimpleBlockItem(RED_MUSHROOM);
        ITEMS.registerSimpleBlockItem(CLASSIC_SPONGE);
        ITEMS.registerItem("wind_horn", WindHornItem::new, new Item.Properties().durability(48));
    }

    private RelictExtras() {}

    private static BlockBehaviour.Properties copy(Block block) {
        return BlockBehaviour.Properties.ofFullCopy(block);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(com.foam.relict.registry.ModCreativeTabs.MAIN.getKey())) {
                ITEMS.getEntries().stream()
                        .filter(item -> item.get() != CLASSIC_SPONGE.get().asItem())
                        .forEach(item -> event.accept(item.get()));
            }
        });
    }

}
