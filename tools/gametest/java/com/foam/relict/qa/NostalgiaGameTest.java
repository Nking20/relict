package com.foam.relict.qa;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.item.Nostalgia;
import com.foam.relict.registry.ModItems;
import com.foam.relict.world.OldWorldKeys;
import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_nostalgia_test")
@PrefixGameTestTemplate(false)
public final class NostalgiaGameTest {
    private static final BlockPos SITE = new BlockPos(-88, 196, -88);

    @GameTest(template = "survival_update")
    public static void treasureBooksTradeAndCombineOnAnvil(GameTestHelper test) {
        var old = old(test);
        var registry = old.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var nostalgia = registry.getHolderOrThrow(Nostalgia.KEY);
        var sharpness = registry.getHolderOrThrow(Enchantments.SHARPNESS);
        test.assertTrue(nostalgia.value().getMaxLevel() == 2 && nostalgia.is(EnchantmentTags.TREASURE)
                        && !nostalgia.is(EnchantmentTags.TRADEABLE) && !nostalgia.is(EnchantmentTags.IN_ENCHANTING_TABLE)
                        && Enchantment.areCompatible(nostalgia, sharpness), "Nostalgia II is treasure, stays out of vanilla merchants and tables, and can stack with Sharpness");
        for (Item item : List.of(Items.DIAMOND_SWORD, ModItems.IRON_SWORD.get(), Items.DIAMOND_AXE,
                ModItems.IRON_AXE.get(), ModItems.DIAMOND_PICKAXE.get(), ModItems.IRON_SHOVEL.get(),
                Items.DIAMOND_PICKAXE, Items.DIAMOND_CHESTPLATE, Items.BOW, Items.TRIDENT)) {
            test.assertTrue(nostalgia.value().canEnchant(item.getDefaultInstance()), "Supported item: " + item);
        }
        test.assertTrue(!nostalgia.value().canEnchant(Items.SHIELD.getDefaultInstance()), "Shield is not a Nostalgia target");

        var player = player(old);
        player.experienceLevel = 100;
        old.getChunkAt(SITE);
        var anvilPos = SITE.below();
        old.setBlockAndUpdate(anvilPos, Blocks.ANVIL.defaultBlockState());
        var anvil = new AnvilMenu(0, player.getInventory(), ContainerLevelAccess.create(old, anvilPos));
        var book = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(nostalgia, 1));
        anvil.getSlot(0).set(book.copy());
        anvil.getSlot(1).set(book.copy());
        var upgraded = anvil.getSlot(2).getItem().copy();
        test.assertTrue(upgraded.getOrDefault(DataComponents.STORED_ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY)
                .getLevel(nostalgia) == 2, "Two Nostalgia I books merge to II");
        var sword = Items.DIAMOND_SWORD.getDefaultInstance();
        sword.enchant(sharpness, 1);
        anvil.getSlot(0).set(sword);
        anvil.getSlot(1).set(upgraded);
        test.assertTrue(anvil.getSlot(2).getItem().get(DataComponents.ENCHANTMENTS).getLevel(sharpness) == 1
                        && Nostalgia.level(old.registryAccess(), anvil.getSlot(2).getItem()) == 2,
                "The vanilla anvil keeps Sharpness and adds Nostalgia II");

        int traded = 0;
        for (int i = 0; i < 48; i++) {
            var wanderer = HistoricalContent.WANDERER.get().create(old);
            wanderer.setUUID(new UUID(0x9814, i));
            var offers = wanderer.getOffers();
            test.assertTrue(offers.size() >= 8 && offers.size() <= 12, "The wanderer keeps 8–12 total offers");
            for (var offer : offers) {
                var stored = offer.getResult().get(DataComponents.STORED_ENCHANTMENTS);
                if (stored == null || stored.getLevel(nostalgia) == 0) continue;
                int cost = stored.getLevel(nostalgia) == 1 ? 6 : 10;
                test.assertTrue(offer.getBaseCostA().is(HistoricalContent.RUBY.get()) && offer.getBaseCostA().getCount() == cost,
                        "Nostalgia books cost the intended amount in rubies");
                traded++;
            }
        }
        test.assertTrue(traded > 0 && traded < 48, "Only some wanderers sell a Nostalgia book");
        var lootParams = new LootParams.Builder(old).withParameter(LootContextParams.ORIGIN, SITE.getCenter())
                .create(LootContextParamSets.CHEST);
        for (String path : List.of("exploration_watchroom_supplies", "old_stronghold_library")) {
            var key = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("relict", "chests/" + path));
            var table = old.getServer().reloadableRegistries().getLootTable(key);
            int found = 0;
            for (long seed = 1; seed <= 64; seed++) {
                found += table.getRandomItems(lootParams, seed).stream().filter(item -> item.is(Items.ENCHANTED_BOOK)
                        && item.get(DataComponents.STORED_ENCHANTMENTS).getLevel(nostalgia) > 0).count();
            }
            test.assertTrue(found > 0 && found < 64, path + " can rarely give a Nostalgia book");
        }
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void oldChestAccessoryPool(GameTestHelper test) {
        var level = test.getLevel();
        var pos = test.absolutePos(new BlockPos(0, 2, 0));
        var params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, pos.getCenter())
                .create(LootContextParamSets.CHEST);
        var ring = ModItems.GOLD_RING.get();
        var amulet = ModItems.GOLD_AMULET.get();
        for (String path : List.of("old_dungeon", "old_desert_temple", "old_stronghold_library")) {
            var key = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("relict", "chests/" + path));
            var table = level.getServer().reloadableRegistries().getLootTable(key);
            int rings = 0, amulets = 0;
            long sampleSeed = 0;
            for (long seed = 1; seed <= 512; seed++) {
                var stacks = table.getRandomItems(params, seed);
                int nr = stacks.stream().filter(stack -> stack.is(ring)).mapToInt(ItemStack::getCount).sum();
                int na = stacks.stream().filter(stack -> stack.is(amulet)).mapToInt(ItemStack::getCount).sum();
                test.assertTrue(nr + na <= 1, path + " must never give both accessories");
                test.assertTrue(stacks.stream().anyMatch(stack -> !stack.is(ring) && !stack.is(amulet)), path + " still gives original loot");
                rings += nr;
                amulets += na;
                if (nr + na > 0) sampleSeed = seed;
            }
            test.assertTrue(rings + amulets >= 25 && rings + amulets <= 80 && rings >= 10 && amulets >= 10
                    && Math.abs(rings - amulets) <= 30,
                    path + " accessory counts should approximate an equal 10% roll: " + rings + "/" + amulets);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(pos, com.foam.relict.restoration.RestorationContent.CHEST.get().defaultBlockState(), 2);
            var chest = (net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity) level.getBlockEntity(pos);
            chest.setLootTable(key, sampleSeed);
            int accessories = 0, other = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                var stack = chest.getItem(i);
                if (stack.is(ring) || stack.is(amulet)) accessories += stack.getCount();
                else if (!stack.isEmpty()) other++;
            }
            test.assertTrue(accessories == 1 && other > 0, "Bound historical chest unpacks new and existing loot: " + path);
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void miningAndWeaponBonusesStayInTheOldWorld(GameTestHelper test) {
        var old = old(test);
        var outside = test.getLevel();
        var miner = player(old);
        var outsideMiner = player(outside);
        var stone = Blocks.STONE.defaultBlockState();
        var log = Blocks.OAK_LOG.defaultBlockState();
        var axe = enchanted(old, Items.DIAMOND_AXE, 2);
        var pick = enchanted(old, Items.DIAMOND_PICKAXE, 1);
        miner.setItemInHand(InteractionHand.MAIN_HAND, axe);
        outsideMiner.setItemInHand(InteractionHand.MAIN_HAND, axe.copy());
        near(test, outsideMiner.getDestroySpeed(log) + 6, miner.getDestroySpeed(log), "Axe gains six speed on wood in the Old World");
        near(test, outsideMiner.getDestroySpeed(stone), miner.getDestroySpeed(stone), "Axe gains no speed on stone");
        miner.setItemInHand(InteractionHand.MAIN_HAND, pick);
        outsideMiner.setItemInHand(InteractionHand.MAIN_HAND, pick.copy());
        near(test, outsideMiner.getDestroySpeed(stone) + 3, miner.getDestroySpeed(stone), "Nostalgia I gains three speed on stone");
        var victim = EntityType.COW.create(old);
        var source = old.damageSources().playerAttack(miner);
        near(test, 8, EnchantmentHelper.modifyDamage(old, axe, victim, source, 6), "Axe has the bonus as a weapon");
        near(test, 6, EnchantmentHelper.modifyDamage(old, pick, victim, source, 6), "Pickaxe does not gain weapon damage");
        near(test, 7, EnchantmentHelper.modifyDamage(old, enchanted(old, Items.BOW, 1), victim,
                old.damageSources().arrow(EntityType.ARROW.create(old), miner), 6), "The stored bow grants damage to its arrow");
        near(test, 6, EnchantmentHelper.modifyDamage(outside, axe, EntityType.COW.create(outside),
                outside.damageSources().playerAttack(outsideMiner), 6), "The same weapon gives no extra damage in the Overworld");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void guardAndArmorUseSeparateReductions(GameTestHelper test) {
        var old = old(test);
        var defender = player(old);
        var attacker = EntityType.ZOMBIE.create(old);
        var hit = old.damageSources().mobAttack(attacker);
        for (int rank = 1; rank <= 2; rank++) {
            var sword = enchanted(old, rank == 1 ? ModItems.IRON_SWORD.get() : Items.DIAMOND_SWORD, rank);
            defender.setItemInHand(InteractionHand.MAIN_HAND, sword);
            defender.setItemInHand(InteractionHand.OFF_HAND, Items.SHIELD.getDefaultInstance());
            var use = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(defender, InteractionHand.MAIN_HAND));
            test.assertTrue(use.isCanceled() && defender.isUsingItem() && defender.getUseItemRemainingTicks() > 0,
                    "Right click enters the guard before the first tick with rank " + rank);
            near(test, 8 - 2 * rank, hit(defender, hit, 8), "Each guard level applies exactly once");
            test.assertTrue(sword.getDamageValue() == 0 && defender.getOffhandItem().getDamageValue() == 0,
                    "Guard spends no durability and does not activate the offhand shield");
            defender.stopUsingItem();
        }
        NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(defender, InteractionHand.MAIN_HAND));
        near(test, 4, hit(defender, old.damageSources().arrow(EntityType.ARROW.create(old), attacker), 8), "Guard reduces projectile damage");
        near(test, 4, hit(defender, old.damageSources().explosion(attacker, attacker), 8), "Guard reduces explosion damage");
        near(test, 8, hit(defender, old.damageSources().inWall(), 8), "Guard cannot prevent suffocation");
        near(test, 8, hit(defender, old.damageSources().starve(), 8), "Guard cannot prevent starvation");
        defender.stopUsingItem();

        var armorTarget = EntityType.ZOMBIE.create(old);
        var slots = List.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
        var armor = List.of(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
        for (int i = 0; i < slots.size(); i++) armorTarget.setItemSlot(slots.get(i), armor.get(i).getDefaultInstance());
        var basic = hit(armorTarget, old.damageSources().generic(), 10);
        for (int i = 0; i < slots.size(); i++) armorTarget.setItemSlot(slots.get(i), enchanted(old, armor.get(i), 2));
        near(test, basic * 0.92F, hit(armorTarget, old.damageSources().generic(), 10), "Four Nostalgia II armor pieces apply a single eight percent multiplier");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void quickHitsKeepIFramesSpecialAttackChecksAndDimensionRules(GameTestHelper test) {
        var old = old(test);
        var tool = enchanted(old, Items.DIAMOND_SWORD, 2);
        var serverPlayer = test.makeMockServerPlayerInLevel();
        try {
            serverPlayer.setGameMode(GameType.SURVIVAL);
            test.assertTrue(!Nostalgia.canGuard(serverPlayer, tool), "A sword gives no guard in the Overworld");
            serverPlayer.teleportTo(old, SITE.getX() + .5, SITE.getY(), SITE.getZ() + .5, 0, 0);
            serverPlayer.setItemInHand(InteractionHand.MAIN_HAND, tool);
            serverPlayer.setOnGround(false);
            serverPlayer.fallDistance = 1;
            serverPlayer.resetAttackStrengthTicker();
            var victim = EntityType.COW.create(old);
            float base = (float) serverPlayer.getAttributeValue(Attributes.ATTACK_DAMAGE);
            float health = victim.getHealth();
            test.assertTrue(serverPlayer.getAttackStrengthScale(.5F) < .9F,
                    "Attack starts with low actual cooldown and can attempt a crit");
            serverPlayer.attack(victim);
            near(test, base + 2, health - victim.getHealth(), "An uncharged swing deals full basic damage without a critical bonus");
            float after = victim.getHealth();
            serverPlayer.attack(victim);
            near(test, after, victim.getHealth(), "The same target retains the vanilla hurt time");

            serverPlayer.setOnGround(true);
            serverPlayer.setSprinting(true);
            serverPlayer.resetAttackStrengthTicker();
            serverPlayer.attack(EntityType.COW.create(old));
            test.assertTrue(serverPlayer.isSprinting(), "A low-charge hit does not trigger sprint knockback");
            serverPlayer.setSprinting(false);

            NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickItem(serverPlayer, InteractionHand.MAIN_HAND));
            test.assertTrue(Nostalgia.isGuarding(serverPlayer), "The same sword guards immediately in the Old World");
            var pos = test.absolutePos(new BlockPos(2, 2, 2));
            serverPlayer.teleportTo(test.getLevel(), pos.getX() + .5, pos.getY(), pos.getZ() + .5, 0, 0);
            test.assertTrue(!serverPlayer.isUsingItem() && !Nostalgia.canGuard(serverPlayer, tool),
                    "Dimension change clears the active guard and resets the normal sword rules");
        } finally {
            old.getServer().getPlayerList().remove(serverPlayer);
        }
        test.succeed();
    }

    private static ServerLevel old(GameTestHelper test) {
        return test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
    }

    private static Player player(ServerLevel level) {
        var player = new Player(level, SITE, 0, new GameProfile(UUID.randomUUID(), "nostalgia_qa")) {
            @Override public boolean isSpectator() { return false; }
            @Override public boolean isCreative() { return false; }
        };
        player.setOnGround(true);
        return player;
    }

    private static ItemStack enchanted(ServerLevel level, Item item, int rank) {
        var stack = item.getDefaultInstance();
        stack.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Nostalgia.KEY), rank);
        return stack;
    }

    private static float hit(net.minecraft.world.entity.LivingEntity target, DamageSource damage, float amount) {
        target.invulnerableTime = 0;
        target.setHealth(target.getMaxHealth());
        target.hurt(damage, amount);
        return target.getMaxHealth() - target.getHealth();
    }

    private static void near(GameTestHelper test, float expected, float actual, String message) {
        test.assertTrue(Math.abs(expected - actual) < 0.02F, message + ": expected " + expected + ", got " + actual);
    }
}
