package com.foam.relict.history.utility;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.WrittenBookItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class HistoricalUtilities {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, RelictMod.MODID);

    public static final DeferredBlock<HeatBlock> HEAT_BLOCK = BLOCKS.register("heat_block",
            () -> new HeatBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)));
    public static final DeferredBlock<InfiniteBooksBox> BOOK_BOX = BLOCKS.register("infinite_books_box",
            () -> new InfiniteBooksBox(BlockBehaviour.Properties.ofFullCopy(Blocks.BOOKSHELF)));
    public static final DeferredItem<?> HEAT_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(HEAT_BLOCK);
    public static final DeferredItem<?> BOOK_BOX_ITEM = ITEMS.registerSimpleBlockItem(BOOK_BOX);
    public static final DeferredItem<WrittenBookItem> INFINITE_BOOK = ITEMS.register("infinite_book",
            () -> new InfiniteBooksBox.BookItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<IceBomb.BombItem> ICE_BOMB = ITEMS.register("ice_bomb",
            () -> new IceBomb.BombItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<HandlingGlove> HANDLING_GLOVE = ITEMS.register("handling_glove", HandlingGlove::new);

    public static final DeferredHolder<EntityType<?>, EntityType<IceBomb>> ICE_BOMB_PROJECTILE =
            ENTITIES.register("ice_bomb", () -> EntityType.Builder.<IceBomb>of(IceBomb::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(2).build(id("ice_bomb").toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SurvivalScatterArrow>> SCATTER_ARROW =
            ENTITIES.register("survival_scatter_arrow", () -> EntityType.Builder.<SurvivalScatterArrow>of(SurvivalScatterArrow::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(2).build(id("survival_scatter_arrow").toString()));

    private HistoricalUtilities() {}

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener(HistoricalUtilities::creative);
    }

    private static void creative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(ModCreativeTabs.MAIN.getKey())) {
            event.accept(HEAT_BLOCK_ITEM.get());
            event.accept(BOOK_BOX_ITEM.get());
            event.accept(InfiniteBooksBox.createBook(new BlockPos(8, 64, 8), Direction.NORTH));
            event.accept(ICE_BOMB.get());
            event.accept(HANDLING_GLOVE.get());
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, path);
    }
}
