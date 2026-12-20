package com.foam.relict.prim;

import com.mojang.serialization.Codec;
import com.foam.relict.RelictMod;
import com.foam.relict.april.MobTrophyMenu;
import com.foam.relict.registry.ModCreativeTabs;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.*;

/** Display name is PRIM; the relict namespace and all existing save IDs deliberately remain stable. */
public final class PrimContent {
    private PrimContent(){}
    public static final DeferredRegister<EntityType<?>> ENTITIES=DeferredRegister.create(Registries.ENTITY_TYPE,RelictMod.MODID);
    public static final DeferredRegister.Items ITEMS=DeferredRegister.createItems(RelictMod.MODID);
    public static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(Registries.FEATURE,RelictMod.MODID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    public static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, RelictMod.MODID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, RelictMod.MODID);
    public static final DeferredBlock<ClassicGearBlock> GEAR = BLOCKS.register("classic_gear",
            () -> new ClassicGearBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(1.5F, 6.0F).sound(SoundType.METAL).requiresCorrectToolForDrops().noCollission().noOcclusion()));
    public static final DeferredItem<BlockItem> GEAR_ITEM = ITEMS.registerSimpleBlockItem(GEAR);
    public static final DeferredItem<ClassicQuiverItem> QUIVER_ITEM = ITEMS.register("classic_quiver",
            () -> new ClassicQuiverItem(new Item.Properties()));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> QUIVER_ARROWS =
            COMPONENTS.registerComponentType("quiver_arrows", builder -> builder
                    .persistent(Codec.intRange(1, ClassicQuiverItem.CAPACITY)).networkSynchronized(ByteBufCodecs.VAR_INT));
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Long>> STAFF_CHARGED_AT =
            COMPONENTS.registerComponentType("staff_charged_at", builder -> builder
                    .persistent(Codec.LONG).networkSynchronized(ByteBufCodecs.VAR_LONG));
    public static final DeferredHolder<MenuType<?>, MenuType<ClassicQuiverMenu>> QUIVER_MENU =
            MENUS.register("classic_quiver", () -> new MenuType<>(ClassicQuiverMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<MenuType<?>, MenuType<MobTrophyMenu>> TROPHY_MENU =
            MENUS.register("mob_trophy_editor", () -> new MenuType<>(MobTrophyMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<EntityType<?>,EntityType<ManorKeeper>> NOTCH=ENTITIES.register("notch",()->EntityType.Builder
            .of(ManorKeeper::new,MobCategory.MISC).sized(.6F,1.8F).eyeHeight(1.62F).clientTrackingRange(10).build("relict:notch"));
    public static final DeferredHolder<EntityType<?>,EntityType<HerobrineEntity>> HEROBRINE=ENTITIES.register("herobrine",()->EntityType.Builder
            .of(HerobrineEntity::new,MobCategory.MISC).sized(.6F,1.8F).eyeHeight(1.62F).clientTrackingRange(10).build("relict:herobrine"));
    public static final DeferredHolder<EntityType<?>,EntityType<PeCameraEntity>> CAMERA=ENTITIES.register("pe_camera",()->EntityType.Builder
            .of(PeCameraEntity::new,MobCategory.MISC).sized(1,1.5F).eyeHeight(.82F).clientTrackingRange(8).updateInterval(1).build("relict:pe_camera"));
    public static final DeferredItem<PeCameraItem> CAMERA_ITEM=ITEMS.register("pe_camera",()->new PeCameraItem(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<PhotoArchive.Print> PHOTOGRAPH=ITEMS.register("photograph",PhotoArchive.Print::new);
    public static final DeferredItem<DeferredSpawnEggItem> HEROBRINE_EGG=ITEMS.register("herobrine_spawn_egg",()->new DeferredSpawnEggItem(HEROBRINE,0x00aaaa,0xffffff,new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> NOTCH_EGG=ITEMS.register("notch_spawn_egg",()->new DeferredSpawnEggItem(NOTCH,0x57382B,0xE4A78C,new Item.Properties()));
    public static final DeferredHolder<Feature<?>,LeaflessBirchFeature> LEAFLESS_BIRCH=FEATURES.register("leafless_birch",LeaflessBirchFeature::new);
    public static final DeferredBlock<SouvenirBlock> MOAI=souvenir("moai");
    public static final DeferredBlock<SouvenirBlock> MOSSY_MOAI=souvenir("mossy_moai");
    public static final DeferredBlock<SouvenirBlock> RED_HAT_MOAI=souvenir("red_hat_moai");
    public static final DeferredBlock<SouvenirBlock> MINI_MINECART=souvenir("mini_minecart");
    public static final DeferredBlock<SouvenirBlock> MINI_PYRAMID=souvenir("mini_pyramid");
    public static final DeferredBlock<SouvenirBlock> MINI_OBELISK=souvenir("mini_obelisk");
    public static final DeferredBlock<SouvenirBlock> MINI_STONEHENGE=souvenir("mini_stonehenge");
    public static final DeferredBlock<SouvenirBlock> MINI_PAGODA=souvenir("mini_pagoda");
    public static final DeferredBlock<SouvenirBlock> MINI_TRIUMPHAL_ARCH=souvenir("mini_triumphal_arch");
    public static final DeferredBlock<SouvenirBlock> MINI_BRICK_MAUSOLEUM=souvenir("mini_brick_mausoleum");
    private static DeferredBlock<SouvenirBlock> souvenir(String name){
        var block=BLOCKS.registerBlock(name,SouvenirBlock::new,BlockBehaviour.Properties.of()
                .mapColor(MapColor.STONE).strength(1.3F).sound(SoundType.STONE).noOcclusion().requiresCorrectToolForDrops());
        ITEMS.registerSimpleBlockItem(block);
        return block;
    }
    public static void register(IEventBus bus){
        ENTITIES.register(bus);ITEMS.register(bus);FEATURES.register(bus);
        BLOCKS.register(bus);
        COMPONENTS.register(bus);
        MENUS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e)->e.put(HEROBRINE.get(),HerobrineEntity.attributes().build()));
        bus.addListener(CameraCapturePayload::register);
        bus.addListener(PhotoArchive::register);
        bus.addListener(CreatorCape::register);
        bus.addListener((EntityAttributeCreationEvent e)->e.put(NOTCH.get(),Mob.createMobAttributes()
                .add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,.24).build()));
        bus.addListener((net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent e)->{
            if(e.getTabKey().equals(ModCreativeTabs.MAIN.getKey())){
                e.accept(CAMERA_ITEM.get());
                e.accept(HEROBRINE_EGG.get());
                e.accept(NOTCH_EGG.get());
                e.accept(GEAR_ITEM.get());
                e.accept(MOAI.get());
                e.accept(MOSSY_MOAI.get());
                e.accept(RED_HAT_MOAI.get());
                e.accept(MINI_MINECART.get());
                e.accept(MINI_PYRAMID.get());
                e.accept(MINI_OBELISK.get());
                e.accept(MINI_STONEHENGE.get());
                e.accept(MINI_PAGODA.get());
                e.accept(MINI_TRIUMPHAL_ARCH.get());
                e.accept(MINI_BRICK_MAUSOLEUM.get());

                e.accept(QUIVER_ITEM.get());
            }
            if(e.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)){
                e.accept(HEROBRINE_EGG.get());
                e.accept(NOTCH_EGG.get());
            }
        });
    }
}
