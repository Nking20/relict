package com.foam.relict.registry;

import com.foam.relict.RelictMod;
import com.foam.relict.block.OldAlbumBlock;
import com.foam.relict.block.AlbumPortalBlock;
import net.minecraft.world.level.material.PushReaction;
import com.foam.relict.block.OldCrops;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TallGrassBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final TreeGrower OLD_OAK_GROWER = new TreeGrower(
            RelictMod.MODID + ":old_oak", Optional.empty(),
            Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE,
                    ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_oak_variants"))), Optional.empty());

    public static final DeferredBlock<Block> OLD_ALBUM = BLOCKS.registerBlock(
            "old_album",
            OldAlbumBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(2.0F, 3.0F)
    );

    public static final DeferredBlock<AlbumPortalBlock> ALBUM_PORTAL = BLOCKS.registerBlock("album_portal",
            AlbumPortalBlock::new, BlockBehaviour.Properties.of().noCollission().noLootTable()
                    .strength(-1, 3_600_000).lightLevel(state -> 11).pushReaction(PushReaction.BLOCK));

    public static final DeferredBlock<Block> STONE = BLOCKS.registerSimpleBlock("stone", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.5F, 6.0F));
    public static final DeferredBlock<Block> COBBLESTONE = BLOCKS.registerSimpleBlock("cobblestone", BlockBehaviour.Properties.ofFullCopy(Blocks.COBBLESTONE).strength(2.0F, 6.0F));
    public static final DeferredBlock<Block> ANCIENT_COBBLESTONE = BLOCKS.registerSimpleBlock("ancient_cobblestone",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COBBLESTONE));
    public static final DeferredBlock<Block> MOSSY_COBBLESTONE = BLOCKS.registerSimpleBlock("mossy_cobblestone", BlockBehaviour.Properties.ofFullCopy(Blocks.MOSSY_COBBLESTONE).strength(2.0F, 6.0F));
    public static final DeferredBlock<Block> DIRT = BLOCKS.registerSimpleBlock("dirt", BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT));
    public static final DeferredBlock<SlabBlock> DIRT_SLAB = BLOCKS.registerBlock("dirt_slab",
            SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT));
    public static final DeferredBlock<SlabBlock> GRASS_SLAB = BLOCKS.registerBlock("grass_slab",
            SlabBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).sound(net.minecraft.world.level.block.SoundType.GRASS));
    public static final DeferredBlock<GrassBlock> GRASS_BLOCK = BLOCKS.registerBlock(
            "grass_block",
            com.foam.relict.block.OldGrassBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK)
    );
    public static final DeferredBlock<Block> ANCIENT_GRASS_BLOCK = BLOCKS.registerSimpleBlock("ancient_grass_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK));
    public static final DeferredBlock<ColoredFallingBlock> SAND = BLOCKS.registerBlock(
            "sand",
            props -> new ColoredFallingBlock(new ColorRGBA(14406560), props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.SAND)
    );
    public static final DeferredBlock<ColoredFallingBlock> GRAVEL = BLOCKS.registerBlock(
            "gravel",
            props -> new ColoredFallingBlock(new ColorRGBA(-8356741), props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRAVEL)
    );

    public static final DeferredBlock<FlowerBlock> POPPY = BLOCKS.registerBlock(
            "poppy",
            props -> new FlowerBlock(MobEffects.NIGHT_VISION, 5.0F, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.POPPY)
    );

    public static final DeferredBlock<FlowerBlock> DANDELION = BLOCKS.registerBlock(
            "dandelion", props -> new FlowerBlock(MobEffects.SATURATION, 5.0F, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.DANDELION));
    public static final DeferredBlock<TallGrassBlock> SHORT_GRASS = BLOCKS.registerBlock(
            "short_grass", TallGrassBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.SHORT_GRASS));

    public static final DeferredBlock<RotatedPillarBlock> OAK_LOG = BLOCKS.registerBlock(
            "oak_log", RotatedPillarBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LOG));
    public static final DeferredBlock<LeavesBlock> OAK_LEAVES = BLOCKS.registerBlock(
            "oak_leaves", LeavesBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_LEAVES));
    public static final DeferredBlock<SaplingBlock> OAK_SAPLING = BLOCKS.registerBlock(
            "oak_sapling", props -> new SaplingBlock(OLD_OAK_GROWER, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_SAPLING));

    public static final DeferredBlock<Block> OAK_PLANKS = BLOCKS.registerSimpleBlock("oak_planks", BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS));
    static{BLOCKS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"classic_jukebox"),net.minecraft.resources.ResourceLocation.withDefaultNamespace("jukebox"));}
    public static final DeferredBlock<StairBlock> OAK_STAIRS = BLOCKS.registerBlock("oak_stairs",
            props -> new StairBlock(OAK_PLANKS.get().defaultBlockState(), props), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS));
    public static final DeferredBlock<TransparentBlock> GLASS = BLOCKS.registerBlock("glass", TransparentBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS));
    public static final DeferredBlock<OldCrops.Farmland> FARMLAND = BLOCKS.registerBlock("farmland", OldCrops.Farmland::new, BlockBehaviour.Properties.ofFullCopy(Blocks.FARMLAND));
    public static final DeferredBlock<OldCrops.Wheat> WHEAT = BLOCKS.registerBlock("wheat", OldCrops.Wheat::new, BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT));
    public static final DeferredBlock<OldCrops.Carrots> CARROTS = BLOCKS.registerBlock("carrots", OldCrops.Carrots::new, BlockBehaviour.Properties.ofFullCopy(Blocks.CARROTS));
    public static final DeferredBlock<OldCrops.Potatoes> POTATOES = BLOCKS.registerBlock("potatoes", OldCrops.Potatoes::new, BlockBehaviour.Properties.ofFullCopy(Blocks.POTATOES));

    public static final DeferredBlock<Block> COAL_ORE = BLOCKS.registerSimpleBlock("coal_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE));
    public static final DeferredBlock<Block> IRON_ORE = BLOCKS.registerSimpleBlock("iron_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));
    public static final DeferredBlock<Block> GOLD_ORE = BLOCKS.registerSimpleBlock("gold_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_ORE));
    public static final DeferredBlock<Block> REDSTONE_ORE = BLOCKS.registerSimpleBlock("redstone_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.0F, 3.0F).requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> LAPIS_ORE = BLOCKS.registerSimpleBlock("lapis_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.LAPIS_ORE));
    public static final DeferredBlock<Block> DIAMOND_ORE = BLOCKS.registerSimpleBlock("diamond_ore", BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_ORE));

    private ModBlocks() {
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }
}
