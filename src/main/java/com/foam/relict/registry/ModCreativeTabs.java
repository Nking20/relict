package com.foam.relict.registry;

import com.foam.relict.RelictMod;
import com.foam.relict.april.MobTrophy;
import com.foam.relict.history.History020Blocks;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.item.ChargedStaffItem;
import com.foam.relict.potato.PotatoAdventure;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RelictMod.MODID);
    private static final List<String> GROUND_PLANTS = List.of(
            "dandelion", "poppy", "classic_poppy", "cyan_rose", "buttercup", "paeonia",
            "classic_brown_mushroom", "classic_red_mushroom", "old_shrub", "classic_sugar_cane", "short_grass");
    private static final List<String> SOUVENIRS = List.of(
            "moai", "mossy_moai", "red_hat_moai", "mini_minecart", "mini_pyramid", "mini_obelisk", "mini_stonehenge",
            "mini_pagoda", "mini_triumphal_arch", "mini_brick_mausoleum",
            "potato_moai", "corrupted_potato_moai", "baked_potato_moai", "golden_potato_moai");

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.relict.main"))
            .icon(() -> ModItems.OLD_PHOTOGRAPH.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(ModItems.OLD_PHOTOGRAPH.get());
                output.accept(ModItems.OLD_ALBUM.get());
                output.accept(ModItems.OLD_WORLD_MAP.get());
                output.accept(ModItems.MINE_SPRITE_SPAWN_EGG.get());
                output.accept(ModItems.OLD_COW_SPAWN_EGG.get());
                output.accept(ModItems.OLD_PIG_SPAWN_EGG.get());
                output.accept(ModItems.OLD_CHICKEN_SPAWN_EGG.get());
                output.accept(ModItems.OLD_SHEEP_SPAWN_EGG.get());
                output.accept(ModItems.OLD_SQUID_SPAWN_EGG.get());
                output.accept(ModItems.OLD_ZOMBIE_SPAWN_EGG.get());
                output.accept(ModItems.OLD_SKELETON_SPAWN_EGG.get());
                output.accept(ModItems.STONE.get());
                output.accept(ModItems.COBBLESTONE.get());
                output.accept(ModItems.ANCIENT_COBBLESTONE.get());
                output.accept(ModItems.MOSSY_COBBLESTONE.get());
                output.accept(ModItems.DIRT.get());
                output.accept(ModItems.DIRT_SLAB.get());
                output.accept(ModItems.GRASS_SLAB.get());
                output.accept(History020Blocks.STONECUTTER_ITEM.get());
                output.accept(TechnicalRelics.SPIKE_PISTON_ITEM.get());
                output.accept(ModItems.GRASS_BLOCK.get());
                output.accept(ModItems.ANCIENT_GRASS_BLOCK.get());
                output.accept(ModItems.SAND.get());
                output.accept(ModItems.GRAVEL.get());
                output.accept(ModItems.POPPY.get());
                output.accept(ModItems.DANDELION.get());
                output.accept(ModItems.SHORT_GRASS.get());
                output.accept(ModItems.OAK_LOG.get());
                output.accept(ModItems.OAK_LEAVES.get());
                output.accept(ModItems.OAK_SAPLING.get());
                output.accept(ModItems.OAK_PLANKS.get());
                output.accept(ModItems.OAK_STAIRS.get());
                output.accept(ModItems.GLASS.get());
                output.accept(ModItems.FARMLAND.get());
                output.accept(ModItems.RAPID_FERTILIZER.get());
                output.accept(ModItems.WHEAT_SEEDS.get());
                output.accept(ModItems.WHEAT.get());
                output.accept(ModItems.CARROT.get());
                output.accept(ModItems.POTATO.get());
                output.accept(ModItems.POISONOUS_POTATO.get());
                output.accept(ModItems.BREAD.get());
                output.accept(ModItems.APPLE.get());
                output.accept(ModItems.SMALL_APPLE.get());
                output.accept(ModItems.GOLD_AMULET.get());
                output.accept(ModItems.GOLD_RING.get());
                output.accept(ModItems.IRON_SHIELD.get());
                output.accept(ModItems.GOLDEN_APPLE.get());
                output.accept(ModItems.ENCHANTED_GOLDEN_APPLE.get());
                output.accept(ModItems.BAKED_POTATO.get());
                output.accept(ModItems.COAL_ORE.get());
                output.accept(ModItems.IRON_ORE.get());
                output.accept(ModItems.GOLD_ORE.get());
                output.accept(ModItems.REDSTONE_ORE.get());
                output.accept(ModItems.LAPIS_ORE.get());
                output.accept(ModItems.DIAMOND_ORE.get());
                output.accept(ModItems.ANCESTRAL_COAL.get());
                output.accept(ModItems.IRON_INGOT.get());
                output.accept(ModItems.GOLD_INGOT.get());
                output.accept(ModItems.DIAMOND.get());
                output.accept(ModItems.PHOTOGRAPH_FRAGMENT.get());
                output.accept(ModItems.PAPER.get());
                output.accept(com.foam.relict.world.PotatoIslandBlocks.POTATO_MOAI.get());
                output.accept(com.foam.relict.world.PotatoIslandBlocks.CORRUPTED_POTATO_MOAI.get());
                output.accept(com.foam.relict.world.PotatoIslandBlocks.BAKED_POTATO_MOAI.get());
                output.accept(com.foam.relict.world.PotatoIslandBlocks.GOLDEN_POTATO_MOAI.get());
                output.accept(ModItems.IRON_SWORD.get());
                output.accept(ModItems.IRON_PICKAXE.get());
                output.accept(ModItems.IRON_AXE.get());
                output.accept(ModItems.IRON_HOE.get());
                output.accept(ModItems.IRON_SHOVEL.get());
                output.accept(ModItems.DIAMOND_SWORD.get());
                output.accept(ModItems.DIAMOND_PICKAXE.get());
                output.accept(ModItems.DIAMOND_AXE.get());
                output.accept(ModItems.DIAMOND_HOE.get());
                output.accept(ModItems.DIAMOND_SHOVEL.get());
                ModItems.BASIC_TOOLS.values().forEach(i->output.accept(i.get()));
            })
            .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TECHNICAL = TABS.register("technical_relics",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.relict.technical_relics"))
                    .icon(() -> History020Blocks.FIRE_ITEM.get().getDefaultInstance())
                    .displayItems((parameters, output) -> TechnicalRelics.addToTab(output))
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TROPHIES = TABS.register("mob_trophies",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.relict.mob_trophies"))
                    .icon(() -> MobTrophy.stack(new MobTrophy.Data(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, "old_cow"),
                            MobTrophy.Grade.GRASS, false)))
                    .displayItems((parameters, output) -> MobTrophy.subjects().forEach(subject ->
                            output.accept(MobTrophy.stack(new MobTrophy.Data(subject, MobTrophy.Grade.GRASS, false)))))
                    .build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> POTATO = TABS.register("potato",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.relict.potato"))
                    .icon(() -> PotatoAdventure.STAFF.get().getDefaultInstance())
                    .withTabsBefore(MAIN.getKey())
                    .displayItems((parameters, output) -> output.accept(ModItems.POISONOUS_POTATO.get()))
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus bus) {
        TABS.register(bus);
        bus.addListener(ModCreativeTabs::addSpawnEggs);
        bus.addListener(net.neoforged.bus.api.EventPriority.LOWEST,ModCreativeTabs::sortContents);
    }

    /** Sort after all feature modules have contributed; don't remove any live content. */
    private static void sortContents(BuildCreativeModeTabContentsEvent event){
        if (!event.getTabKey().equals(MAIN.getKey()) && !event.getTabKey().equals(POTATO.getKey())) return;
        var entries = new java.util.ArrayList<>(event.getParentEntries());
        entries.sort(java.util.Comparator.comparingInt((ItemStack stack) -> category(stack.getItem()))
                .thenComparingInt(stack -> photoOrder(stack.getItem()))
                .thenComparing(stack -> groupName(stack.getItem()))
                .thenComparingInt(stack -> familyOrder(stack.getItem()))
                .thenComparingInt(stack -> armorOrder(stack.getItem()))
                .thenComparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem())));
        var visibility=CreativeModeTab.TabVisibility.PARENT_TAB_ONLY;
        for(var stack:entries)event.remove(stack,visibility);
        for(var stack:entries)event.accept(stack,visibility);
    }

    private static int photoOrder(Item item) {
        if (item == ModItems.OLD_PHOTOGRAPH.get()) return 0;
        if (item == ModItems.OLD_ALBUM.get()) return 1;
        if (item == ModItems.PHOTOGRAPH_FRAGMENT.get()) return 2;
        return BuiltInRegistries.ITEM.getKey(item).getPath().equals("pe_camera") ? 3 : -1;
    }

    private static String groupName(Item item) {
        if (item instanceof ChargedStaffItem || item == PotatoAdventure.STAFF.get()) return "staves";
        if (item instanceof ArmorItem armor) {
            return armor.getMaterial().unwrapKey().map(k -> k.location().toString()).orElse("");
        }
        String family = blockFamily(item);
        if (!family.isEmpty()) return family;
        if (item == ModItems.POISONOUS_POTATO.get()) return "potato";
        var id = BuiltInRegistries.ITEM.getKey(item);
        if (id.getNamespace().equals(RelictMod.MODID)
                && (id.getPath().equals("classic_boat") || id.getPath().equals("obsidian_boat"))) return "boats";
        return id.getPath();
    }

    private static String blockFamily(Item item) {
        if (!(item instanceof net.minecraft.world.item.BlockItem)) return "";
        var id = BuiltInRegistries.ITEM.getKey(item);
        if (!id.getNamespace().equals(RelictMod.MODID)) return "";
        String name = id.getPath();
        if (GROUND_PLANTS.contains(name)) return "ground_plants";
        if (SOUVENIRS.contains(name)) return "souvenirs";
        if (name.endsWith("poisonous_potato_block")) return "poisonous_potato_block";
        if (name.contains("sandstone")) return "sandstone";
        if (name.contains("stone_brick")) return "stone_bricks";
        if (name.matches("(classic_|old_)?(oak|birch|jungle|spruce)_(log|planks|leaves|sapling|stairs|slab|fence|fence_gate|door)"))
            return name.replaceFirst("^(classic_|old_)", "").split("_", 2)[0];
        if (name.matches("potato_(stem|planks|leaves|sprouts|stairs|slab|fence|fence_gate|door|trapdoor|button|pressure_plate)")) return "potato_wood";
        return "";
    }

    private static int familyOrder(Item item) {
        if (item == ModItems.POISONOUS_POTATO.get()) return 1;
        String family = blockFamily(item);
        if (family.isEmpty()) return 0;
        String name = BuiltInRegistries.ITEM.getKey(item).getPath();
        if (family.equals("ground_plants")) return GROUND_PLANTS.indexOf(name);
        if (family.equals("souvenirs")) return SOUVENIRS.indexOf(name);
        if (family.equals("poisonous_potato_block")) {
            return switch (name) {
                case "compressed_poisonous_potato_block" -> 1;
                case "double_compressed_poisonous_potato_block" -> 2;
                case "triple_compressed_poisonous_potato_block" -> 3;
                case "quadruple_compressed_poisonous_potato_block" -> 4;
                default -> 0;
            };
        }
        if (name.endsWith("_stairs")) return 4;
        if (name.endsWith("_slab")) return 5;
        if (name.endsWith("_fence")) return 6;
        if (name.endsWith("_fence_gate")) return 7;
        if (name.endsWith("_door")) return 8;
        if (name.endsWith("_trapdoor")) return 9;
        if (name.endsWith("_button")) return 10;
        if (name.endsWith("_pressure_plate")) return 11;
        if (name.contains("infested")) return 9;
        if (name.endsWith("_planks") || name.contains("_cut_") || name.contains("_mossy_")) return 1;
        if (name.endsWith("_leaves") || name.contains("_chiseled_") || name.contains("_cracked_")) return 2;
        if (name.endsWith("_sapling") || name.endsWith("_sprouts")) return 3;
        return 0;
    }

    private static int armorOrder(Item item) {
        if (!(item instanceof ArmorItem armor)) return 0;
        return switch (armor.getType()) {
            case HELMET -> 0; case CHESTPLATE -> 1; case LEGGINGS -> 2; case BOOTS -> 3; default -> 4;
        };
    }

    public static int category(net.minecraft.world.item.Item item){
        var name=net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getPath();
        if (photoOrder(item) >= 0) return -1;
        String family = blockFamily(item);
        if (family.equals("ground_plants")) return 3;
        if (!family.isEmpty()) return family.equals("sandstone") || family.equals("stone_bricks")
                || family.equals("souvenirs") || family.equals("poisonous_potato_block") ? 0 : 1;
        if(item instanceof net.minecraft.world.item.SpawnEggItem)return 10;
        if(item instanceof net.minecraft.world.item.ArmorItem)return 8;
        if(item instanceof net.minecraft.world.item.DiggerItem||item instanceof net.minecraft.world.item.SwordItem||name.contains("bow"))return 7;
        if(item.components().has(net.minecraft.core.component.DataComponents.FOOD)||name.matches(".*(seeds|wheat|melon_slice).*"))return 6;
        if(item instanceof net.minecraft.world.item.BlockItem block){
            if(name.matches(".*(ore|iron_block|gold_block|diamond_block|lapis_block).*"))return 4;
            if(name.matches(".*(sapling|leaves|rose|poppy|dandelion|grass|cactus|cane|pumpkin|melon).*"))return 3;
            if(name.matches(".*(log|planks|wood|fence|door|stairs|slab).*"))return 1;
            if(name.matches(".*(chest|furnace|crafting|stonecutter|jukebox|reactor|spawner|album).*"))return 2;
            return 0;
        }
        if(name.matches(".*(ingot|coal|diamond|ruby|dust|fragment).*"))return 5;
        return 9;
    }

    private static void addSpawnEggs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
            event.accept(ModItems.MINE_SPRITE_SPAWN_EGG.get());
            event.accept(ModItems.OLD_COW_SPAWN_EGG.get());
            event.accept(ModItems.OLD_PIG_SPAWN_EGG.get());
            event.accept(ModItems.OLD_CHICKEN_SPAWN_EGG.get());
            event.accept(ModItems.OLD_SHEEP_SPAWN_EGG.get());
            event.accept(ModItems.OLD_SQUID_SPAWN_EGG.get());
            event.accept(ModItems.OLD_ZOMBIE_SPAWN_EGG.get());
            event.accept(ModItems.OLD_SKELETON_SPAWN_EGG.get());
        }
    }
}
