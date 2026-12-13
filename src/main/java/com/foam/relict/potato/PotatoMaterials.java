package com.foam.relict.potato;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.world.PotatoIslandBlocks;
import java.util.function.Supplier;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class PotatoMaterials {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);

    public static final DeferredItem<Item> AMBER = ITEMS.registerSimpleItem("amber_gem", new Item.Properties());
    public static final DeferredItem<Item> RESIN = ITEMS.registerItem("toxic_resin", PotatoResin::new, new Item.Properties());
    public static final DeferredItem<Item> PEELER = ITEMS.registerItem("potato_peeler", PotatoPeeler::new,
            new Item.Properties().durability(238));
    public static final DeferredItem<Item> PEELS = ITEMS.registerSimpleItem("potato_peels", new Item.Properties());
    public static final DeferredItem<Item> CORRUPTED_PEELS =
            ITEMS.registerSimpleItem("corrupted_potato_peels", new Item.Properties());

    public static final DeferredBlock<Block> RESIN_ORE = ore("resin_ore", Blocks.COPPER_ORE, 0, 0);
    public static final DeferredBlock<Block> POTATO_ORE = ore("poisonous_potato_ore", Blocks.IRON_ORE, 0, 0);
    public static final DeferredBlock<Block> POTATO_BLOCK = block("poisonous_potato_block", Blocks.HAY_BLOCK);
    public static final DeferredBlock<Block> AMBER_BLOCK = block("amber_block", Blocks.EMERALD_BLOCK);

    private static final DeferredBlock<FenceGateBlock> GATE = BLOCKS.registerBlock("potato_fence_gate",
            props -> new FenceGateBlock(WoodType.OAK, props), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE_GATE));
    private static final DeferredBlock<DoorBlock> DOOR = BLOCKS.registerBlock("potato_door",
            props -> new DoorBlock(BlockSetType.OAK, props), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_DOOR));
    private static final DeferredBlock<TrapDoorBlock> TRAPDOOR = BLOCKS.registerBlock("potato_trapdoor",
            props -> new TrapDoorBlock(BlockSetType.OAK, props), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_TRAPDOOR));
    private static final DeferredBlock<ButtonBlock> BUTTON = BLOCKS.registerBlock("potato_button",
            props -> new ButtonBlock(BlockSetType.OAK, 30, props), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_BUTTON));
    private static final DeferredBlock<PressurePlateBlock> PRESSURE_PLATE = BLOCKS.registerBlock("potato_pressure_plate",
            props -> new PressurePlateBlock(BlockSetType.OAK, props), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PRESSURE_PLATE));

    static {
        for (var wood : java.util.List.of(GATE, DOOR, TRAPDOOR, BUTTON, PRESSURE_PLATE)) registerBlockItem(wood);
        for (var prefix : java.util.List.of("compressed", "double_compressed", "triple_compressed", "quadruple_compressed")) {
            block(prefix + "_poisonous_potato_block", Blocks.HAY_BLOCK);
        }
        ore("potone_copper_ore", Blocks.COPPER_ORE, 0, 0);
        ore("potone_iron_ore", Blocks.IRON_ORE, 0, 0);
        ore("potone_gold_ore", Blocks.GOLD_ORE, 0, 0);
        ore("potone_lapis_ore", Blocks.LAPIS_ORE, 2, 5);
        ore("potone_diamond_ore", Blocks.DIAMOND_ORE, 3, 7);
        registerBlockItem(BLOCKS.registerBlock("potone_redstone_ore", RedStoneOreBlock::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_ORE)));

        masonry("potone", PotatoIslandBlocks.POTONE);
        masonry("taterstone", PotatoAdventure.TATERSTONE);
        masonry("baked_potato_brick", PotatoIslandBlocks.BRICKS);
        masonry("charred_baked_potato_brick", PotatoAdventure.CHARRED_BRICKS);
        registerBlockItem(BLOCKS.registerBlock("potato_slab", SlabBlock::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SLAB)));
        registerBlockItem(BLOCKS.registerBlock("potato_fence", FenceBlock::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_FENCE)));

        for (var dye : net.minecraft.world.item.DyeColor.values()) {
            String prefix = dye == net.minecraft.world.item.DyeColor.WHITE ? "" : dye.getName() + "_";
            if (!prefix.isEmpty()) ITEMS.registerSimpleItem(prefix + "potato_peels", new Item.Properties());
            if (dye != net.minecraft.world.item.DyeColor.GRAY && dye != net.minecraft.world.item.DyeColor.GREEN
                    && dye != net.minecraft.world.item.DyeColor.LIME) {
                block(prefix + "potato_peels_block", Blocks.TERRACOTTA);
            }
        }
        block("corrupted_potato_peels_block", Blocks.TERRACOTTA);
    }

    private PotatoMaterials() {}

    private static DeferredBlock<Block> ore(String id, Block template, int minXp, int maxXp) {
        var xp = minXp == maxXp ? ConstantInt.of(minXp) : UniformInt.of(minXp, maxXp);
        var block = BLOCKS.<Block>registerBlock(id, props -> new DropExperienceBlock(xp, props),
                BlockBehaviour.Properties.ofFullCopy(template));
        registerBlockItem(block);
        return block;
    }

    private static DeferredBlock<Block> block(String id, Block template) {
        var block = BLOCKS.registerSimpleBlock(id, BlockBehaviour.Properties.ofFullCopy(template));
        registerBlockItem(block);
        return block;
    }

    private static void masonry(String prefix, Supplier<? extends Block> base) {
        registerBlockItem(BLOCKS.registerBlock(prefix + "_slab", SlabBlock::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_SLAB)));
        registerBlockItem(BLOCKS.registerBlock(prefix + "_stairs", props -> new StairBlock(base.get().defaultBlockState(), props),
                BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_STAIRS)));
        registerBlockItem(BLOCKS.registerBlock(prefix + "_wall", WallBlock::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.COBBLESTONE_WALL)));
    }

    private static void registerBlockItem(DeferredBlock<? extends Block> block) {
        ITEMS.registerSimpleBlockItem(block);
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(PotatoMaterials::registerFlammability);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(ModCreativeTabs.POTATO.getKey())) {
                ITEMS.getEntries().forEach(item -> event.accept(item.get()));
            }
        });
    }

    private static void registerFlammability(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            var fire = (FireBlock) Blocks.FIRE;
            fire.setFlammable(PotatoIslandBlocks.STEM.get(), 5, 5);
            fire.setFlammable(PotatoIslandBlocks.LEAVES.get(), 30, 60);
            fire.setFlammable(PotatoAdventure.PLANKS.get(), 5, 20);
            fire.setFlammable(PotatoAdventure.STAIRS.get(), 5, 20);
            var blocks = net.minecraft.core.registries.BuiltInRegistries.BLOCK;
            fire.setFlammable(blocks.get(PotatoAdventure.id("potato_slab")), 5, 20);
            fire.setFlammable(blocks.get(PotatoAdventure.id("potato_fence")), 5, 20);
            for (var wood : java.util.List.of(GATE, DOOR, TRAPDOOR, BUTTON, PRESSURE_PLATE)) {
                fire.setFlammable(wood.get(), 5, 20);
            }
        });
    }
}
