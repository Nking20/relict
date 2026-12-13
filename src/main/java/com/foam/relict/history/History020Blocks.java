package com.foam.relict.history;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.registry.ModItems;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.StonecutterMenu;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StonecutterBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class History020Blocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);

    public static final DeferredBlock<ClassicStonecutter> CLASSIC_STONECUTTER = BLOCKS.registerBlock("classic_stonecutter", ClassicStonecutter::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.5F, 6.0F));

    public static final DeferredItem<BlockItem> STONECUTTER_ITEM = ITEMS.registerSimpleBlockItem(CLASSIC_STONECUTTER);
    public static final DeferredItem<Item> FIRE_ITEM = ITEMS.registerItem("fire_item", p -> new NativeStateItem(Blocks.FIRE, p));

    private History020Blocks() {}

    public static void register(IEventBus bus) {
        var grassless = ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "grassless_dirt");
        BLOCKS.addAlias(grassless, ModBlocks.DIRT.getId());
        ITEMS.addAlias(grassless, ModItems.DIRT.getId());
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    public static final class ClassicStonecutter extends StonecutterBlock {
        private static final MapCodec<StonecutterBlock> CODEC = simpleCodec(ClassicStonecutter::new);

        ClassicStonecutter(Properties properties) {
            super(properties);
        }

        @Override
        public MapCodec<StonecutterBlock> codec() {
            return CODEC;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.block();
        }

        @Override
        protected MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
            var access = ContainerLevelAccess.create(level, pos);
            return new SimpleMenuProvider((id, inventory, player) -> new StonecutterMenu(id, inventory, access) {
                @Override
                public boolean stillValid(Player viewer) {
                    return stillValid(access, viewer, ClassicStonecutter.this);
                }
            }, Component.translatable(getDescriptionId()));
        }
    }
}
