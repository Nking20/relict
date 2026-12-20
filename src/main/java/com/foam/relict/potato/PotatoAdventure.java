package com.foam.relict.potato;

import com.foam.relict.RelictMod;
import com.foam.relict.registry.ModCreativeTabs;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoRegion;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class PotatoAdventure {
    static final String WAVE_TAG = "relict.mega_spud_wave";
    public static final ModConfigSpec CONFIG;
    public static final ModConfigSpec.DoubleValue HEALTH, DAMAGE;
    public static final ModConfigSpec.BooleanValue ENABLED, TERRAIN_DAMAGE;

    static {
        var builder = new ModConfigSpec.Builder();
        HEALTH = builder.defineInRange("megaSpudHealthMultiplier", 1.0, 0.10, 1.0);
        DAMAGE = builder.defineInRange("megaSpudDamageMultiplier", 1.0, 0.10, 5.0);
        ENABLED = builder.define("megaSpudEnabled", true);
        TERRAIN_DAMAGE = builder.define("megaSpudTerrainDamage", false);
        CONFIG = builder.build();
    }

    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, RelictMod.MODID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RelictMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RelictMod.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RelictMod.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, RelictMod.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RelictMod.MODID);
    static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> ACTIVE_LASH =
            ATTACHMENTS.register("active_lash", () -> AttachmentType.builder(() -> -1).build());
    public static final DeferredHolder<SoundEvent, SoundEvent> SPUD_IDLE = sound("entity.megaspud.idle");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPUD_HURT = sound("entity.megaspud.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPUD_DEATH = sound("entity.megaspud.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPUD_SUMMON = sound("entity.megaspud.summon");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPUD_FIREBALL = sound("entity.megaspud.fireball");
    public static final DeferredHolder<SoundEvent, SoundEvent> TOXIFIN_IDLE = sound("entity.toxifin.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHALE_IDLE = sound("entity.plaguewhale.ambient");

    public static final DeferredHolder<EntityType<?>, EntityType<PotatoMobs.Batato>> BATATO =
            entity("batato", PotatoMobs.Batato::new, MobCategory.AMBIENT, 0.5F, 0.9F);
    public static final DeferredHolder<EntityType<?>, EntityType<PotatoMobs.PotatoZombie>> ZOMBIE =
            entity("poisonous_potato_zombie", PotatoMobs.PotatoZombie::new, MobCategory.MONSTER, 0.6F, 1.95F);
    public static final DeferredHolder<EntityType<?>, EntityType<PotatoMobs.Toxifin>> TOXIFIN =
            entity("toxifin", PotatoMobs.Toxifin::new, MobCategory.MONSTER, 0.85F, 0.425F);
    public static final DeferredHolder<EntityType<?>, EntityType<PotatoMobs.Plaguewhale>> PLAGUEWHALE =
            entity("plaguewhale", PotatoMobs.Plaguewhale::new, MobCategory.MONSTER, 1.9975F, 0.99875F);
    public static final DeferredHolder<EntityType<?>, EntityType<MegaSpud>> MEGA_SPUD =
            entity("mega_spud", MegaSpud::new, MobCategory.MONSTER, 0.52F, 0.78F);
    public static final DeferredHolder<EntityType<?>, EntityType<LashingPotatoHook>> LASHING_HOOK =
            ENTITIES.register("lashing_potato_hook", () -> EntityType.Builder.of(LashingPotatoHook::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(5).updateInterval(1).noSave().noSummon()
                    .build(id("lashing_potato_hook").toString()));

    private static final List<DeferredItem<DeferredSpawnEggItem>> SPAWN_EGGS = List.of(
            egg(BATATO, 0x4c3e30, 0x0f0f0f, Rarity.COMMON),
            egg(ZOMBIE, 0xd3a446, 0x0edd1e, Rarity.COMMON),
            egg(TOXIFIN, 0x67c345, 0xae9241, Rarity.COMMON),
            egg(PLAGUEWHALE, 0xb085ba, 0x62892e, Rarity.COMMON),
            egg(MEGA_SPUD, 0xd9aa51, 0xd2e962, Rarity.EPIC)
    );

    public static final DeferredBlock<Block> PLANKS = BLOCKS.registerSimpleBlock("potato_planks",
            BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS));
    public static final DeferredBlock<Block> TATERSTONE = BLOCKS.registerSimpleBlock("taterstone",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(2, 6));
    public static final DeferredBlock<Block> CHARRED_BRICKS = BLOCKS.registerSimpleBlock("charred_baked_potato_bricks",
            BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS));
    public static final DeferredBlock<StairBlock> STAIRS = BLOCKS.registerBlock("potato_stairs",
            properties -> new StairBlock(PLANKS.get().defaultBlockState(), properties), BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_STAIRS));
    public static final DeferredBlock<PotatoRelics.Pedestal> PEDESTAL =
            BLOCKS.registerBlock("potato_pedestal", PotatoRelics.Pedestal::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BRICKS).noOcclusion());
    public static final DeferredBlock<ArenaAnchor> ARENA_MARKER = marker("potato_arena_anchor");
    public static final DeferredBlock<ArenaAnchor> VILLAGE_MARKER = marker("potato_village_anchor");
    public static final DeferredBlock<ArenaAnchor> MINE_MARKER = marker("potato_mine_anchor");
    public static final DeferredBlock<ArenaAnchor> CORRUPTION_MARKER = marker("potato_corruption_anchor");
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ArenaAnchor.State>> ANCHOR =
            BLOCK_ENTITIES.register("potato_encounter", () -> BlockEntityType.Builder.of(ArenaAnchor.State::new,
                    ARENA_MARKER.get(), VILLAGE_MARKER.get(), MINE_MARKER.get(), CORRUPTION_MARKER.get()).build(null));
    public static final DeferredItem<Item> EYE =
            ITEMS.registerItem("potato_eye", PotatoRelics.Eye::new, new Item.Properties());
    public static final DeferredItem<Item> STAFF = ITEMS.registerItem("potato_staff",
            PotatoRelics.Staff::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    public static final DeferredItem<LashingPotato> LASHING_POTATO = ITEMS.registerItem("lashing_potato",
            LashingPotato::new, new Item.Properties().durability(320));
    public static final DeferredItem<Item> MEDAL =
            ITEMS.registerSimpleItem("mega_spud_medal", new Item.Properties().rarity(Rarity.RARE));

    public static final ResourceKey<LootTable> VILLAGE_LOOT = loot("potato_village");
    public static final ResourceKey<LootTable> MINE_LOOT = loot("potato_mineshaft");
    public static final ResourceKey<LootTable> PORTAL_LOOT = loot("ruined_portatol");
    public static final ResourceKey<LootTable> ARENA_LOOT = loot("potato_colosseum");

    private PotatoAdventure() {}

    public static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath(RelictMod.MODID, name); }
    private static ResourceKey<LootTable> loot(String name) { return ResourceKey.create(Registries.LOOT_TABLE, id("chests/" + name)); }

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id(name)));
    }

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>>
            entity(String name, EntityType.EntityFactory<T> factory, MobCategory category, float width, float height) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, category).sized(width, height).clientTrackingRange(10)
                .build(id(name).toString()));
    }

    private static DeferredBlock<ArenaAnchor> marker(String name) {
        return BLOCKS.registerBlock(name, ArenaAnchor::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.BEDROCK).noCollission().noOcclusion());
    }

    private static DeferredItem<DeferredSpawnEggItem> egg(
            DeferredHolder<EntityType<?>, ? extends EntityType<? extends Mob>> type,
            int shell, int spots, Rarity rarity) {
        return ITEMS.register(type.getId().getPath() + "_spawn_egg",
                () -> new DeferredSpawnEggItem(type, shell, spots, new Item.Properties().rarity(rarity)));
    }

    public static void register(IEventBus bus) {
        PotatoAppearance.register(bus);
        ENTITIES.addAlias(id("potato_villager"), ResourceLocation.withDefaultNamespace("villager"));
        ITEMS.addAlias(id("potato_villager_spawn_egg"), ResourceLocation.withDefaultNamespace("villager_spawn_egg"));
        ENTITIES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
        SOUNDS.register(bus);
        ATTACHMENTS.register(bus);
        for (var block : List.of(PLANKS, STAIRS, PEDESTAL, TATERSTONE, CHARRED_BRICKS)) ITEMS.registerSimpleBlockItem(block);
        bus.addListener((EntityAttributeCreationEvent event) -> {
            event.put(BATATO.get(), Bat.createAttributes().build());
            event.put(ZOMBIE.get(), Zombie.createAttributes().build());
            event.put(TOXIFIN.get(), Guardian.createAttributes().build());
            event.put(PLAGUEWHALE.get(), ElderGuardian.createAttributes().build());
            event.put(MEGA_SPUD.get(), MegaSpud.attributes().build());
        });
        bus.addListener((RegisterSpawnPlacementsEvent event) -> {
            var operation = RegisterSpawnPlacementsEvent.Operation.REPLACE;
            var height = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
            event.register(BATATO.get(), SpawnPlacementTypes.ON_GROUND, height, (type, level, reason, pos, random)
                    -> level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                    && PotatoRegion.contains(level.getBiome(pos)) && Bat.checkBatSpawnRules(EntityType.BAT, level, reason, pos, random),
                    operation);
            event.register(ZOMBIE.get(), SpawnPlacementTypes.ON_GROUND, height, (type, level, reason, pos, random)
                    -> level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                    && PotatoRegion.contains(level.getBiome(pos)) && Monster.checkMonsterSpawnRules(type, level, reason, pos, random),
                    operation);
            event.register(TOXIFIN.get(), SpawnPlacementTypes.IN_WATER, height, (type, level, reason, pos, random)
                    -> level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                    && PotatoRegion.contains(level.getBiome(pos)) && Guardian.checkGuardianSpawnRules(type, level, reason, pos, random),
                    operation);
        });
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().equals(ModCreativeTabs.POTATO.getKey())) {
                ITEMS.getEntries().forEach(item -> event.accept(item.get()));
            } else if (event.getTabKey().equals(CreativeModeTabs.SPAWN_EGGS)) {
                SPAWN_EGGS.forEach(egg -> event.accept(egg.get()));
            }
        });
    }
}
