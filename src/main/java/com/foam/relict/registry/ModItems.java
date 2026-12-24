package com.foam.relict.registry;

import com.foam.relict.RelictMod;
import com.foam.relict.item.ClassicSwordItem;
import com.foam.relict.item.ClassicGoldenAppleItem;
import com.foam.relict.item.ChamberedShieldItem;
import com.foam.relict.item.SmallAppleItem;
import com.foam.relict.item.RapidFertilizerItem;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);

    public static final DeferredItem<Item> POISONOUS_POTATO = ITEMS.registerSimpleItem("poisonous_potato",
            new Item.Properties().food(Foods.POISONOUS_POTATO));

    public static final DeferredItem<Item> OLD_PHOTOGRAPH = ITEMS.registerItem("old_photograph", Item::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<com.foam.relict.world.OldWorldMap> OLD_WORLD_MAP = ITEMS.registerItem("old_world_map", com.foam.relict.world.OldWorldMap::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> PAPER = ITEMS.registerSimpleItem("paper");
    public static final DeferredItem<DeferredSpawnEggItem> MINE_SPRITE_SPAWN_EGG = ITEMS.registerItem("mine_sprite_spawn_egg",
            props -> new DeferredSpawnEggItem(ModEntities.MINE_SPRITE, 0x777E8B, 0x88DDDD, props));

    public static final DeferredItem<DeferredSpawnEggItem> OLD_COW_SPAWN_EGG = ITEMS.registerItem("old_cow_spawn_egg",
            props -> new DeferredSpawnEggItem(ModEntities.OLD_COW, 0x443626, 0xA1A1A1, props));
    public static final DeferredItem<DeferredSpawnEggItem> OLD_PIG_SPAWN_EGG = ITEMS.registerItem("old_pig_spawn_egg",
            props -> new DeferredSpawnEggItem(ModEntities.OLD_PIG, 0xF0A5A2, 0xDB635F, props));
    public static final DeferredItem<DeferredSpawnEggItem> OLD_CHICKEN_SPAWN_EGG = ITEMS.registerItem("old_chicken_spawn_egg",
            props -> new DeferredSpawnEggItem(ModEntities.OLD_CHICKEN, 0xA1A1A1, 0xFF0000, props));
    public static final DeferredItem<DeferredSpawnEggItem> OLD_SHEEP_SPAWN_EGG = ITEMS.registerItem("old_sheep_spawn_egg",
            props -> new DeferredSpawnEggItem(ModEntities.OLD_SHEEP, 0xE7E7E7, 0xFFB5B5, props));
    public static final DeferredItem<DeferredSpawnEggItem> OLD_SQUID_SPAWN_EGG = ITEMS.registerItem("old_squid_spawn_egg",
            props -> new DeferredSpawnEggItem(ModEntities.OLD_SQUID, 0x223B4D, 0x738A91, props));
    public static final DeferredItem<DeferredSpawnEggItem> OLD_ZOMBIE_SPAWN_EGG = ITEMS.registerItem("old_zombie_spawn_egg",
            props -> new DeferredSpawnEggItem(ModEntities.OLD_ZOMBIE, 0x00AFAF, 0x799C65, props));
    public static final DeferredItem<DeferredSpawnEggItem> OLD_SKELETON_SPAWN_EGG = ITEMS.registerItem("old_skeleton_spawn_egg",
            props -> new DeferredSpawnEggItem(ModEntities.OLD_SKELETON, 0xC1C1C1, 0x494949, props));

    public static final DeferredItem<BlockItem> OLD_ALBUM = ITEMS.registerSimpleBlockItem(ModBlocks.OLD_ALBUM, new Item.Properties());
    public static final DeferredItem<BlockItem> STONE = ITEMS.registerSimpleBlockItem(ModBlocks.STONE, new Item.Properties());
    public static final DeferredItem<BlockItem> COBBLESTONE = ITEMS.registerSimpleBlockItem(ModBlocks.COBBLESTONE, new Item.Properties());
    public static final DeferredItem<BlockItem> ANCIENT_COBBLESTONE = ITEMS.registerSimpleBlockItem(ModBlocks.ANCIENT_COBBLESTONE);
    public static final DeferredItem<BlockItem> MOSSY_COBBLESTONE = ITEMS.registerSimpleBlockItem(ModBlocks.MOSSY_COBBLESTONE, new Item.Properties());
    public static final DeferredItem<BlockItem> DIRT = ITEMS.registerSimpleBlockItem(ModBlocks.DIRT, new Item.Properties());
    public static final DeferredItem<BlockItem> DIRT_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.DIRT_SLAB);
    public static final DeferredItem<BlockItem> GRASS_SLAB = ITEMS.registerSimpleBlockItem(ModBlocks.GRASS_SLAB);
    public static final DeferredItem<BlockItem> GRASS_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.GRASS_BLOCK, new Item.Properties());
    public static final DeferredItem<BlockItem> ANCIENT_GRASS_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.ANCIENT_GRASS_BLOCK);
    public static final DeferredItem<BlockItem> SAND = ITEMS.registerSimpleBlockItem(ModBlocks.SAND, new Item.Properties());
    public static final DeferredItem<BlockItem> GRAVEL = ITEMS.registerSimpleBlockItem(ModBlocks.GRAVEL, new Item.Properties());
    public static final DeferredItem<BlockItem> POPPY = ITEMS.registerSimpleBlockItem(ModBlocks.POPPY, new Item.Properties());
    public static final DeferredItem<BlockItem> DANDELION = ITEMS.registerSimpleBlockItem(ModBlocks.DANDELION, new Item.Properties());
    public static final DeferredItem<BlockItem> SHORT_GRASS = ITEMS.registerSimpleBlockItem(ModBlocks.SHORT_GRASS, new Item.Properties());
    public static final DeferredItem<BlockItem> OAK_LOG = ITEMS.registerSimpleBlockItem(ModBlocks.OAK_LOG, new Item.Properties());
    public static final DeferredItem<BlockItem> OAK_LEAVES = ITEMS.registerSimpleBlockItem(ModBlocks.OAK_LEAVES, new Item.Properties());
    public static final DeferredItem<BlockItem> OAK_SAPLING = ITEMS.registerSimpleBlockItem(ModBlocks.OAK_SAPLING, new Item.Properties());
    public static final DeferredItem<BlockItem> OAK_PLANKS = ITEMS.registerSimpleBlockItem(ModBlocks.OAK_PLANKS);
    static{
        for(var entry:java.util.Map.of("classic_jukebox","jukebox","classic_music_disc_13","music_disc_13","classic_music_disc_cat","music_disc_cat").entrySet())
            ITEMS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(com.foam.relict.RelictMod.MODID,entry.getKey()),net.minecraft.resources.ResourceLocation.withDefaultNamespace(entry.getValue()));
    }
    public static final DeferredItem<BlockItem> OAK_STAIRS = ITEMS.registerSimpleBlockItem(ModBlocks.OAK_STAIRS);
    public static final DeferredItem<BlockItem> GLASS = ITEMS.registerSimpleBlockItem(ModBlocks.GLASS);
    public static final DeferredItem<BlockItem> FARMLAND = ITEMS.registerSimpleBlockItem(ModBlocks.FARMLAND);
    public static final DeferredItem<ItemNameBlockItem> WHEAT_SEEDS = ITEMS.registerItem("wheat_seeds", props -> new ItemNameBlockItem(ModBlocks.WHEAT.get(), props));
    public static final DeferredItem<RapidFertilizerItem> RAPID_FERTILIZER = ITEMS.registerItem("rapid_fertilizer", RapidFertilizerItem::new);
    public static final DeferredItem<Item> WHEAT = ITEMS.registerSimpleItem("wheat");
    public static final DeferredItem<ItemNameBlockItem> CARROT = ITEMS.registerItem("carrot", props -> new ItemNameBlockItem(ModBlocks.CARROTS.get(), props), new Item.Properties().food(Foods.CARROT));
    public static final DeferredItem<ItemNameBlockItem> POTATO = ITEMS.registerItem("potato", props -> new ItemNameBlockItem(ModBlocks.POTATOES.get(), props), new Item.Properties().food(Foods.POTATO));
    public static final DeferredItem<Item> BREAD = ITEMS.registerSimpleItem("bread", new Item.Properties().food(Foods.BREAD));
    public static final DeferredItem<Item> APPLE = ITEMS.registerSimpleItem("apple", new Item.Properties().food(Foods.APPLE));
    public static final DeferredItem<SmallAppleItem> SMALL_APPLE = ITEMS.registerItem("small_apple", SmallAppleItem::new);
    public static final DeferredItem<Item> GOLD_AMULET = ITEMS.registerSimpleItem("gold_amulet", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> GOLD_RING = ITEMS.registerSimpleItem("gold_ring", new Item.Properties().stacksTo(1));
    public static final DeferredItem<ChamberedShieldItem> IRON_SHIELD = ITEMS.registerItem("iron_shield", ChamberedShieldItem::new,
            new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> GOLDEN_APPLE = ITEMS.registerItem("golden_apple", ClassicGoldenAppleItem::new,
            new Item.Properties().rarity(Rarity.RARE)
                    .food(new FoodProperties.Builder().nutrition(4).saturationModifier(1.2F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 1), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.ABSORPTION, 2400, 0), 1.0F).build()));
    public static final DeferredItem<Item> ENCHANTED_GOLDEN_APPLE = ITEMS.registerSimpleItem("enchanted_golden_apple", new Item.Properties()
            .rarity(Rarity.EPIC).component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(1.2F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 600, 4), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 6000, 0), 1.0F)
                    .effect(() -> new MobEffectInstance(ModMobEffects.CLASSIC_ABSORPTION, 2400, 0), 1.0F).build()));
    public static final DeferredItem<Item> BAKED_POTATO = ITEMS.registerSimpleItem("baked_potato", new Item.Properties().food(Foods.BAKED_POTATO));
    public static final DeferredItem<BlockItem> COAL_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.COAL_ORE, new Item.Properties());
    public static final DeferredItem<BlockItem> IRON_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.IRON_ORE, new Item.Properties());
    public static final DeferredItem<BlockItem> GOLD_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.GOLD_ORE, new Item.Properties());
    public static final DeferredItem<BlockItem> REDSTONE_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.REDSTONE_ORE, new Item.Properties());
    public static final DeferredItem<BlockItem> LAPIS_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.LAPIS_ORE, new Item.Properties());
    public static final DeferredItem<BlockItem> DIAMOND_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.DIAMOND_ORE, new Item.Properties());

    public static final DeferredItem<Item> ANCESTRAL_COAL = ITEMS.registerItem("ancestral_coal", Item::new, new Item.Properties());
    public static final DeferredItem<Item> IRON_INGOT = ITEMS.registerItem("iron_ingot", Item::new, new Item.Properties());
    public static final DeferredItem<Item> GOLD_INGOT = ITEMS.registerItem("gold_ingot", Item::new, new Item.Properties());
    public static final DeferredItem<Item> DIAMOND = ITEMS.registerSimpleItem("diamond");
    static { ITEMS.addAlias(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"faded_spirit_dust"),
            net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"temporal_dust")); }
    public static final DeferredItem<Item> PHOTOGRAPH_FRAGMENT = ITEMS.registerItem("photograph_fragment", Item::new, new Item.Properties().stacksTo(16));

    public static final DeferredItem<SwordItem> IRON_SWORD = ITEMS.registerItem("iron_sword",
            props -> new ClassicSwordItem(ModToolTiers.ANCESTRAL_IRON, props.attributes(SwordItem.createAttributes(ModToolTiers.ANCESTRAL_IRON, 3, 6.0F))),
            new Item.Properties());
    public static final DeferredItem<PickaxeItem> IRON_PICKAXE = ITEMS.registerItem("iron_pickaxe",
            props -> new PickaxeItem(ModToolTiers.ANCESTRAL_IRON, props.attributes(PickaxeItem.createAttributes(ModToolTiers.ANCESTRAL_IRON, 1.0F, 6.0F))),
            new Item.Properties());
    public static final DeferredItem<AxeItem> IRON_AXE = ITEMS.registerItem("iron_axe",
            props -> new AxeItem(ModToolTiers.ANCESTRAL_IRON, props.attributes(AxeItem.createAttributes(ModToolTiers.ANCESTRAL_IRON, 6.0F, 6.0F))),
            new Item.Properties());
    public static final DeferredItem<HoeItem> IRON_HOE = ITEMS.registerItem("iron_hoe",
            props -> new HoeItem(ModToolTiers.ANCESTRAL_IRON, props.attributes(HoeItem.createAttributes(ModToolTiers.ANCESTRAL_IRON, -2.0F, 6.0F))),
            new Item.Properties());
    public static final DeferredItem<ShovelItem> IRON_SHOVEL = ITEMS.registerItem("iron_shovel",
            props -> new ShovelItem(ModToolTiers.ANCESTRAL_IRON, props.attributes(ShovelItem.createAttributes(ModToolTiers.ANCESTRAL_IRON, 1.5F, 6.0F))),
            new Item.Properties());

    public static final DeferredItem<SwordItem> DIAMOND_SWORD = ITEMS.registerItem("diamond_sword",
            props -> new ClassicSwordItem(ModToolTiers.CLASSIC_DIAMOND, props.attributes(SwordItem.createAttributes(ModToolTiers.CLASSIC_DIAMOND, 3, 6.0F))),
            new Item.Properties());
    public static final DeferredItem<PickaxeItem> DIAMOND_PICKAXE = ITEMS.registerItem("diamond_pickaxe",
            props -> new PickaxeItem(ModToolTiers.CLASSIC_DIAMOND, props.attributes(PickaxeItem.createAttributes(ModToolTiers.CLASSIC_DIAMOND, 1.0F, 6.0F))),
            new Item.Properties());
    public static final DeferredItem<AxeItem> DIAMOND_AXE = ITEMS.registerItem("diamond_axe",
            props -> new AxeItem(ModToolTiers.CLASSIC_DIAMOND, props.attributes(AxeItem.createAttributes(ModToolTiers.CLASSIC_DIAMOND, 5.0F, 6.0F))),
            new Item.Properties());
    public static final DeferredItem<HoeItem> DIAMOND_HOE = ITEMS.registerItem("diamond_hoe",
            props -> new HoeItem(ModToolTiers.CLASSIC_DIAMOND, props.attributes(HoeItem.createAttributes(ModToolTiers.CLASSIC_DIAMOND, -3.0F, 6.0F))),
            new Item.Properties());
    public static final DeferredItem<ShovelItem> DIAMOND_SHOVEL = ITEMS.registerItem("diamond_shovel",
            props -> new ShovelItem(ModToolTiers.CLASSIC_DIAMOND, props.attributes(ShovelItem.createAttributes(ModToolTiers.CLASSIC_DIAMOND, 1.5F, 6.0F))),
            new Item.Properties());

    public static final java.util.Map<String,DeferredItem<Item>> BASIC_TOOLS=new java.util.LinkedHashMap<>();
    static{
        for(var material:java.util.List.of("wooden","stone"))for(var kind:java.util.List.of("sword","pickaxe","axe","shovel","hoe")){
            var tier=material.equals("wooden")?ModToolTiers.CLASSIC_WOOD:ModToolTiers.CLASSIC_STONE;
            BASIC_TOOLS.put(material+"_"+kind,ITEMS.registerItem(material+"_"+kind,p->switch(kind){
                case "sword"->new ClassicSwordItem(tier,p.attributes(SwordItem.createAttributes(tier,3,6)));
                case "pickaxe"->new PickaxeItem(tier,p.attributes(PickaxeItem.createAttributes(tier,1,6)));
                case "axe"->new AxeItem(tier,p.attributes(AxeItem.createAttributes(tier,6,6)));
                case "shovel"->new ShovelItem(tier,p.attributes(ShovelItem.createAttributes(tier,1.5F,6)));
                default->new HoeItem(tier,p.attributes(HoeItem.createAttributes(tier,-tier.getAttackDamageBonus(),6)));
            }));
        }
    }

    private ModItems() {
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
    }
}
