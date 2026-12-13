package com.foam.relict.qa;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.history.History020Mobs;
import com.foam.relict.registry.ModEntities;
import com.foam.relict.potato.PotatoAppearance;
import com.foam.relict.potato.PotatoMaterials;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoIslandBlocks;
import com.foam.relict.world.PotatoRegion;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class Potato041GameTest {
    private Potato041GameTest() {}

    @GameTest(batch = "relict_potato_recipes", templateNamespace = "minecraft", template = "igloo/top")
    public static void restoredSnapshotRecipesCraftAndUnpack(GameTestHelper test) {
        var level = test.getLevel();
        var manager = level.getRecipeManager();
        var items = net.minecraft.core.registries.BuiltInRegistries.ITEM;
        var crafting = net.minecraft.world.item.crafting.RecipeType.CRAFTING;
        var block = items.get(PotatoAdventure.id("poisonous_potato_block"));
        for (var prefix : List.of("compressed", "double_compressed", "triple_compressed", "quadruple_compressed")) {
            String higher = prefix + "_poisonous_potato_block";
            var next = items.get(PotatoAdventure.id(higher));
            var packing = net.minecraft.world.item.crafting.CraftingInput.of(3, 3,
                    java.util.Collections.nCopies(9, new ItemStack(block)));
            var packed = manager.getRecipeFor(crafting, packing, level).orElseThrow().value().assemble(packing, level.registryAccess());
            test.assertTrue(packed.is(next) && packed.getCount() == 1, "Nine blocks pack into the next level");
            var unpack = net.minecraft.world.item.crafting.CraftingInput.of(1, 1, List.of(new ItemStack(next)));
            var back = manager.getRecipeFor(crafting, unpack, level).orElseThrow().value().assemble(unpack, level.registryAccess());
            test.assertTrue(back.is(block) && back.getCount() == 9, "Each level unpacks to nine of the previous block");
            block = next;
        }
        var baked = net.minecraft.world.item.crafting.CraftingInput.of(2, 2,
                java.util.Collections.nCopies(4, new ItemStack(com.foam.relict.registry.ModItems.BAKED_POTATO.get())));
        var bricks = manager.getRecipeFor(crafting, baked, level).orElseThrow().value().assemble(baked, level.registryAccess());
        test.assertTrue(bricks.is(PotatoIslandBlocks.BRICKS.get().asItem()) && bricks.getCount() == 4,
                "Four baked potatoes craft four bricks");
        var planks = new ItemStack(PotatoAdventure.PLANKS.get());
        var doorInput = net.minecraft.world.item.crafting.CraftingInput.of(2, 3, java.util.Collections.nCopies(6, planks));
        var door = manager.getRecipeFor(crafting, doorInput, level).orElseThrow().value().assemble(doorInput, level.registryAccess());
        test.assertTrue(door.is(items.get(PotatoAdventure.id("potato_door"))) && door.getCount() == 3,
                "Six potato planks craft three potato doors");
        var burning = new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(PotatoAdventure.CHARRED_BRICKS.get()));
        var charcoal = manager.getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING, burning, level)
                .orElseThrow().value().assemble(burning, level.registryAccess());
        test.assertTrue(charcoal.is(Items.CHARCOAL), "Overcooked bricks turn into charcoal");
        test.succeed();
    }

    @GameTest(batch = "relict_old_potato", templateNamespace = "minecraft", template = "igloo/top")
    public static void matureOldPotatoesYieldOldPoisonousPotatoes(GameTestHelper test) {
        var level = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var pos = new BlockPos(104, 100, 104);
        level.getChunkAt(pos);
        var crop = com.foam.relict.registry.ModBlocks.POTATOES.get();
        var old = com.foam.relict.registry.ModItems.POISONOUS_POTATO.get();
        test.assertTrue(old != Items.POISONOUS_POTATO && new ItemStack(old).has(DataComponents.FOOD),
                "Old poisonous potato is a separate edible item");
        var mature = crop.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7);
        int toxic = 0;
        for (int i = 0; i < 1024; i++) {
            var drops = Block.getDrops(mature, level, pos, null);
            toxic += (int)drops.stream().filter(stack -> stack.is(old)).count();
            test.assertTrue(drops.stream().noneMatch(stack -> stack.is(Items.POISONOUS_POTATO)),
                    "The old crop doesn't mix old and vanilla toxic potatoes");
        }
        test.assertTrue(toxic > 0, "A ripe crop can drop an Old Poisonous Potato");
        var eyeRecipe = level.getRecipeManager().byKey(PotatoAdventure.id("potato_eye")).orElseThrow().value();
        test.assertTrue(eyeRecipe.getIngredients().getFirst().test(new ItemStack(old))
                        && eyeRecipe.getIngredients().getFirst().test(new ItemStack(Items.POISONOUS_POTATO)),
                "Potato Eye recipe accepts new and existing stock");
        test.succeed();
    }

    @GameTest(batch = "relict_potato041", templateNamespace = "minecraft", template = "igloo/top")
    public static void regionalAppearancesPersist(GameTestHelper test) {
        var level = test.getLevel();
        List<EntityType<?>> variants = List.of(EntityType.ARMADILLO, EntityType.BEE, EntityType.BOGGED,
                EntityType.CHICKEN, EntityType.CREEPER, EntityType.ENDERMAN, EntityType.GIANT,
                EntityType.HUSK, EntityType.PIG, EntityType.SHEEP, EntityType.SKELETON, EntityType.SPIDER,
                EntityType.STRAY, EntityType.VILLAGER, EntityType.ZOMBIE, EntityType.WOLF, EntityType.CAVE_SPIDER,
                ModEntities.OLD_CHICKEN.get(), ModEntities.OLD_COW.get(), ModEntities.OLD_PIG.get(), ModEntities.OLD_SHEEP.get(),
                ModEntities.OLD_ZOMBIE.get(), ModEntities.OLD_SKELETON.get(), HistoricalContent.CLASSIC_SPIDER.get(),
                HistoricalContent.CAVE_SPIDER.get(), HistoricalContent.CLASSIC_WOLF.get(), History020Mobs.GIANT.get());
        for (var type : variants) {
            var entity = type.create(level);
            test.assertTrue(!PotatoAppearance.isMarked(entity), "Vanilla entity starts with its ordinary texture");
            PotatoAppearance.mark(entity);
            var data = entity.saveWithoutId(new CompoundTag());
            var loaded = type.create(level);
            loaded.load(data);
            test.assertTrue(PotatoAppearance.isMarked(loaded) && loaded.getType() == type,
                    "Historical appearance survives save for " + EntityType.getKey(type));
        }
        var cow = EntityType.COW.create(level);
        PotatoAppearance.mark(cow);
        test.assertTrue(!PotatoAppearance.isMarked(cow), "The vanilla cow retains its normal appearance");
        var fox = EntityType.FOX.create(level);
        PotatoAppearance.mark(fox);
        test.assertTrue(!PotatoAppearance.isMarked(fox), "Species without a potato skin remain unmarked");
        var oldVillager = new CompoundTag();
        oldVillager.putString("id", "relict:potato_villager");
        var migrated = EntityType.create(oldVillager, level).orElseThrow();
        test.assertTrue(migrated.getType() == EntityType.VILLAGER && PotatoAppearance.isMarked(migrated),
                "Retired villager ID resolves to a marked vanilla villager");
        test.succeed();
    }


    @GameTest(batch = "relict_potato_spawn", templateNamespace = "minecraft", template = "igloo/top", timeoutTicks = 300)
    public static void naturalPotatoEcologyUsesRelictMobs(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var biomes = old.registryAccess().registryOrThrow(Registries.BIOME);
        for (String name : List.of("fields", "arboretum", "corruption", "hash", "wasteland")) {
            var biome = biomes.get(PotatoAdventure.id("potato_" + name));
            for (var category : MobCategory.values()) {
                for (var entry : biome.getMobSettings().getMobs(category).unwrap()) {
                    test.assertTrue(EntityType.getKey(entry.type).getNamespace().equals("relict"),
                            "Regional spawn pool contains a non-Relict mob: " + name + "/" + entry.type);
                }
            }
            var monsters = biome.getMobSettings().getMobs(MobCategory.MONSTER).unwrap();
            test.assertTrue(monsters.stream().anyMatch(entry -> entry.type == ModEntities.OLD_SKELETON.get()),
                    "Old skeleton is present in " + name);
            if (!name.equals("wasteland")) {
                test.assertTrue(monsters.stream().anyMatch(entry -> entry.type == PotatoAdventure.ZOMBIE.get())
                                && monsters.stream().anyMatch(entry -> entry.type == HistoricalContent.CLASSIC_SPIDER.get()),
                        "Potato zombies and classic spiders are present in " + name);
            }
        }
        var region = new PotatoRegion(old.getSeed());
        BlockPos pos = null;
        for (int x = 3680; x <= 5968 && pos == null; x += 48) {
            for (int z = -2240; z <= -960 && pos == null; z += 48) {
                if (region.sample(x, z).kind() == PotatoRegion.BiomeKind.ARBORETUM) pos = new BlockPos(x, 160, z);
            }
        }
        if (pos == null) throw new IllegalStateException("No sampled arboretum");
        old.getChunkAt(pos);
        old.setBlock(pos.below(), PotatoIslandBlocks.PEELGRASS.get().defaultBlockState(), 3);
        final BlockPos ground = pos;
        test.runAtTickTime(10, () -> {
            for (var animal : List.of(ModEntities.OLD_COW.get(), ModEntities.OLD_PIG.get(),
                    ModEntities.OLD_SHEEP.get(), ModEntities.OLD_CHICKEN.get(), HistoricalContent.CLASSIC_WOLF.get())) {
                test.assertTrue(SpawnPlacements.checkSpawnRules(animal, old, MobSpawnType.NATURAL, ground, old.random),
                        "Natural spawn can use regional grass: " + animal);
            }
            var playerMob = EntityType.SKELETON.create(old);
            var naturalVanilla = regionalSpawnEvent(playerMob, old, ground, MobSpawnType.NATURAL);
            test.assertTrue(naturalVanilla.isSpawnCancelled(), "Vanilla skeleton is blocked by regional natural spawning");
            var eggMob = EntityType.SKELETON.create(old);
            test.assertTrue(!regionalSpawnEvent(eggMob, old, ground, MobSpawnType.SPAWN_EGG).isSpawnCancelled()
                            && PotatoAppearance.isMarked(eggMob),
                    "Vanilla skeleton still accepts the skin when spawned with an egg");
            var oldSkeleton = ModEntities.OLD_SKELETON.get().create(old);
            test.assertTrue(!regionalSpawnEvent(oldSkeleton, old, ground, MobSpawnType.NATURAL).isSpawnCancelled()
                            && PotatoAppearance.isMarked(oldSkeleton),
                    "The naturally spawned old skeleton accepts the same potato appearance");
            old.removeBlock(ground.below(), false);
            test.succeed();
        });
    }

    @GameTest(batch = "relict_potato_tools", templateNamespace = "minecraft", template = "igloo/top")
    public static void potatoBlocksUseTheirIntendedTools(GameTestHelper test) {
        var registry = test.getLevel().registryAccess().registryOrThrow(Registries.BLOCK);
        for (var dye : net.minecraft.world.item.DyeColor.values()) {
            String prefix = dye == net.minecraft.world.item.DyeColor.WHITE ? "" : dye.getName() + "_";
            var block = registry.get(PotatoAdventure.id(prefix + "potato_peels_block"));
            var state = block.defaultBlockState();
            test.assertTrue(new ItemStack(Items.IRON_PICKAXE).getDestroySpeed(state) > new ItemStack(Items.IRON_AXE).getDestroySpeed(state),
                    "A pickaxe mines the peel block faster: " + dye);
        }
        var vicious = PotatoIslandBlocks.VICIOUS.get().defaultBlockState();
        test.assertTrue(vicious.isCollisionShapeFullBlock(test.getLevel(), test.absolutePos(BlockPos.ZERO))
                        && new ItemStack(Items.IRON_AXE).getDestroySpeed(vicious) > 1,
                "Vicious potato is a solid block with an axe speed bonus");
        test.succeed();
    }

    private static FinalizeSpawnEvent regionalSpawnEvent(Mob mob, net.minecraft.server.level.ServerLevel level,
                                                          BlockPos pos, MobSpawnType type) {
        return NeoForge.EVENT_BUS.post(new FinalizeSpawnEvent(mob, level, pos.getX(), pos.getY(), pos.getZ(),
                level.getCurrentDifficultyAt(pos), type, null, null));
    }

    @GameTest(batch = "relict_potato041", templateNamespace = "minecraft", template = "igloo/top")
    public static void markedVillagerCurrencies(GameTestHelper test) {
        var level = test.getLevel();
        var villager = EntityType.VILLAGER.create(level);
        var ordinary = EntityType.VILLAGER.create(level);
        ordinary.setOffers(wares());
        villager.setOffers(wares());
        PotatoAppearance.mark(villager);
        var offers = villager.getOffers();
        var sale = offers.getFirst();
        var purchase = offers.get(1);
        test.assertTrue(sale.getResult().is(com.foam.relict.registry.ModItems.POISONOUS_POTATO.get()) && sale.getResult().getCount() == 2,
                "Villager pays two poisonous potatoes for the sale");
        test.assertTrue(purchase.getBaseCostA().is(PotatoMaterials.AMBER.get())
                && purchase.getBaseCostA().getCount() == 3 && purchase.getXp() == 4, "Amber preserves cost and XP");
        var payment = new ItemStack(PotatoMaterials.AMBER.get(), 7);
        test.assertTrue(purchase.take(payment, ItemStack.EMPTY) && payment.getCount() == 4, "Trade consumes real amber");
        purchase.increaseUses();
        villager.restock();
        test.assertTrue(purchase.getUses() == 0, "Normal restock resets the trade");
        var data = villager.saveWithoutId(new CompoundTag());
        Villager reloaded = EntityType.VILLAGER.create(level);
        reloaded.load(data);
        test.assertTrue(reloaded.getOffers().get(1).getBaseCostA().is(PotatoMaterials.AMBER.get()), "Offer survives reload");
        test.assertTrue(ordinary.getOffers().getFirst().getResult().is(Items.EMERALD)
                && ordinary.getOffers().get(1).getBaseCostA().is(Items.EMERALD), "Ordinary economy is unaffected");
        test.succeed();
    }

    private static MerchantOffers wares() {
        var offers = new MerchantOffers();
        offers.add(new MerchantOffer(new ItemCost(Items.WHEAT, 20), new ItemStack(Items.EMERALD, 2), 12, 2, 0.05F));
        offers.add(new MerchantOffer(new ItemCost(Items.EMERALD, 3), new ItemStack(Items.BREAD), 12, 4, 0.05F));
        return offers;
    }

    @GameTest(batch = "relict_potato041", templateNamespace = "minecraft", template = "igloo/top")
    public static void peelerReturnsPotatoesAndScraps(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(1, 3, 1));
        level.setBlockAndUpdate(pos, PotatoMaterials.POTATO_BLOCK.get().defaultBlockState());
        var player = test.makeMockServerPlayerInLevel();
        var tool = new ItemStack(PotatoMaterials.PEELER.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var result = tool.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        test.assertTrue(result.consumesAction() && level.getBlockState(pos).is(PotatoIslandBlocks.GREEN_PEELS.get()),
                "Peeling replaces a potato block with its green peels");
        var drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2),
                item -> item.getItem().is(com.foam.relict.registry.ModItems.POISONOUS_POTATO.get()));
        test.assertTrue(drops.stream().mapToInt(item -> item.getItem().getCount()).sum() == 9,
                "Peeling drops nine potatoes");
        test.succeed();
    }

    @GameTest(batch = "relict_potato041", templateNamespace = "minecraft", template = "igloo/top", timeoutTicks = 300)
    public static void actualOldWorldChunkHasRegionalOres(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var region = new PotatoRegion(old.getSeed());
        BlockPos inside = null;
        for (int x = 3680; x <= 5968 && inside == null; x += 64) {
            for (int z = -2240; z <= -960 && inside == null; z += 64) {
                if (region.sample(x, z).land() > 0.99) inside = new BlockPos(x, 70, z);
            }
        }
        if (inside == null) throw new IllegalStateException("No sampled regional center");
        var chunk = old.getChunkAt(inside);
        var registry = old.registryAccess().registryOrThrow(Registries.BLOCK);
        var mineral = registry.get(PotatoAdventure.id("potone_iron_ore"));
        int minerals = 0;
        int resin = 0;
        int potone = 0;
        for (var pos : BlockPos.betweenClosed(chunk.getPos().getMinBlockX(), 5, chunk.getPos().getMinBlockZ(),
                chunk.getPos().getMaxBlockX(), 63, chunk.getPos().getMaxBlockZ())) {
            var state = chunk.getBlockState(pos);
            if (state.is(mineral)) minerals++;
            if (state.is(PotatoMaterials.RESIN_ORE.get())) resin++;
            if (state.is(PotatoIslandBlocks.POTONE.get())) potone++;
        }
        System.out.printf("Relict041 actual geology seed=%d chunk=%s Potone=%d iron=%d resin=%d%n",
                old.getSeed(), chunk.getPos(), potone, minerals, resin);
        test.assertTrue(minerals + resin > 0, "Fully generated Old World chunk contains natural regional ore");
        var stone = PotatoIslandBlocks.POTONE.get().defaultBlockState();
        var hoe = new ItemStack(Items.IRON_HOE);
        test.assertTrue(hoe.isCorrectToolForDrops(stone), "Hoe is the proper Potone digging tool");
        var drops = Block.getDrops(stone, old, inside, null, null, hoe);
        test.assertTrue(drops.stream().anyMatch(stack -> stack.is(PotatoAdventure.TATERSTONE.get().asItem())),
                "Mining loot yields Taterstone");
        test.assertTrue(old.registryAccess().registryOrThrow(Registries.PLACED_FEATURE)
                .containsKey(PotatoAdventure.id("potato_geode")), "Historical geode placement loads");
        var geode = old.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE)
                .getHolder(PotatoAdventure.id("potato_geode")).orElseThrow().value();
        var generator = old.getChunkSource().getGenerator();
        BlockPos cavity = null;
        for (int attempt = 0; attempt < 5 && cavity == null; attempt++) {
            var candidate = inside.offset(8, -49 + attempt * 2, 8);
            if (geodeLayers(old, candidate) == 15 || geode.place(old, generator, RandomSource.create(240414L + attempt), candidate)) {
                cavity = candidate;
            }
        }
        if (cavity == null) throw new IllegalStateException("Historical geode could not place in regional stone");
        test.assertTrue(geodeLayers(old, cavity) == 15, "Geode contains its three regional shell layers and potato blocks, without vanilla stone variants");
        var cow = ModEntities.OLD_COW.get().create(old);
        NeoForge.EVENT_BUS.post(new FinalizeSpawnEvent(cow, old, inside.getX(), inside.getY(), inside.getZ(),
                old.getCurrentDifficultyAt(inside), MobSpawnType.NATURAL, null, null));
        test.assertTrue(PotatoAppearance.isMarked(cow), "Natural spawn callback applies regional appearance");
        var ordinary = EntityType.COW.create(test.getLevel());
        var outside = test.absolutePos(BlockPos.ZERO);
        NeoForge.EVENT_BUS.post(new FinalizeSpawnEvent(ordinary, test.getLevel(), outside.getX(), outside.getY(),
                outside.getZ(), test.getLevel().getCurrentDifficultyAt(outside), MobSpawnType.NATURAL, null, null));
        test.assertTrue(!PotatoAppearance.isMarked(ordinary), "Natural spawn callback leaves ordinary dimension alone");
        var table = inside.atY(113);
        old.setBlockAndUpdate(table, Blocks.FLETCHING_TABLE.defaultBlockState());
        var player = test.makeMockServerPlayerInLevel();
        player.teleportTo(old, table.getX() + 0.5, table.getY() + 1, table.getZ() + 0.5, java.util.Set.of(), 0, 0);
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        var resinStack = new ItemStack(PotatoMaterials.RESIN.get());
        var quality = new CompoundTag();
        quality.putString("RelictResinQuality", "j");
        resinStack.set(DataComponents.CUSTOM_DATA, CustomData.of(quality));
        player.setItemInHand(InteractionHand.MAIN_HAND, resinStack);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.FEATHER));
        var hit = new BlockHitResult(Vec3.atCenterOf(table), Direction.UP, table, false);
        resinStack.getItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        test.assertTrue(resinStack.isEmpty() && player.getOffhandItem().is(Items.FEATHER)
                && player.getInventory().contains(new ItemStack(PotatoMaterials.AMBER.get())),
                "Fletching consumes high grade resin, returns amber and keeps the feather");
        test.succeed();
    }

    private static int geodeLayers(net.minecraft.server.level.ServerLevel level, BlockPos center) {
        int layers = 0;
        for (var pos : BlockPos.betweenClosed(center.offset(-16, -16, -16), center.offset(16, 16, 16))) {
            var state = level.getBlockState(pos);
            if (state.is(com.foam.relict.registry.ModBlocks.COBBLESTONE.get())) layers |= 1;
            if (state.is(PotatoIslandBlocks.POTONE.get())) layers |= 2;
            if (state.is(Blocks.GRANITE) || state.is(Blocks.DIORITE) || state.is(Blocks.ANDESITE)) layers |= 16;
            if (state.is(PotatoIslandBlocks.TERRE.get())) layers |= 4;
            if (state.is(PotatoMaterials.POTATO_BLOCK.get())) layers |= 8;
        }
        return layers;
    }
}
