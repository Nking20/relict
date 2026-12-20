package com.foam.relict.qa;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.historical.RelictWanderer;
import com.foam.relict.history.HousePopulation;
import com.foam.relict.history.TechnicalRelics;
import com.foam.relict.potato.LashingPotatoHook;
import com.foam.relict.potato.PotatoAdventure;
import com.foam.relict.potato.PotatoMaterials;
import com.foam.relict.registry.ModBlocks;
import com.foam.relict.world.OldWorldKeys;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict_wanderer_test")
@PrefixGameTestTemplate(false)
public final class WandererGameTest {
    private WandererGameTest() {}

    @GameTest(template = "survival_update")
    public static void travelSuppliesAndOrePrices(GameTestHelper test) {
        var ores = java.util.Map.of(ModBlocks.COAL_ORE.get().asItem(), 4, ModBlocks.IRON_ORE.get().asItem(), 3,
                ModBlocks.REDSTONE_ORE.get().asItem(), 2, ModBlocks.LAPIS_ORE.get().asItem(), 2);
        var tag = net.minecraft.core.registries.BuiltInRegistries.ITEM.getTag(RelictWanderer.SOUVENIRS).orElseThrow();
        var modelItems = tag.stream().map(holder -> holder.value()).collect(java.util.stream.Collectors.toSet());
        test.assertTrue(modelItems.size() == 14, "The built-in label contains all fourteen collectible models");
        var seenModels = new java.util.HashSet<net.minecraft.world.item.Item>();
        int books = 0;
        for (int seed = 0; seed < 128; seed++) {
            var trader = HistoricalContent.WANDERER.get().create(test.getLevel());
            trader.setUUID(new java.util.UUID(0, seed));
            var offers = trader.getOffers();
            test.assertTrue(offers.size() >= 8 && offers.size() <= 12 && offers.stream().filter(o ->
                    TechnicalRelics.rewardPool().contains(o.getResult().getItem())).count() == 3,
                    "Even a book merchant keeps three relics and 8-12 slots");
            test.assertTrue(offers.stream().anyMatch(o -> o.getResult().is(com.foam.relict.ecology.EcologyContent.DUST.get())
                    || o.getResult().is(com.foam.relict.registry.ModItems.PHOTOGRAPH_FRAGMENT.get())), "Travel supplies");
            int count = 0;
            int modelCount = 0;
            var distinctModels = new java.util.HashSet<net.minecraft.world.item.Item>();
            for (var offer : offers) {
                if (offer.getResult().is(net.minecraft.world.item.Items.ENCHANTED_BOOK)) books++;
                if (modelItems.contains(offer.getResult().getItem())) {
                    modelCount++;
                    test.assertTrue(distinctModels.add(offer.getResult().getItem()) && offer.getMaxUses() == 1,
                            "Each model appears once in a trader and has one use");
                    seenModels.add(offer.getResult().getItem());
                    test.assertTrue(offer.getCostA().is(HistoricalContent.RUBY.get())
                                    && offer.getCostA().getCount() >= 32 && offer.getCostA().getCount() <= 48,
                            "Souvenir models cost 32-48 rubies");
                }
                var amount = ores.get(offer.getResult().getItem());
                if (amount == null) continue;
                count++;
                test.assertTrue(offer.getCostA().getCount() == 1 && offer.getResult().getCount() == amount, "Ore bundle");
            }
            test.assertTrue(count >= 2 && count <= 3, "Two or three ore offers");
            test.assertTrue(modelCount >= 1 && modelCount <= 3, "One to three souvenir models are for sale");
        }
        test.assertTrue(seenModels.equals(modelItems), "Deterministic first-time traders cover the whole current tag");
        test.assertTrue(books > 0 && books < 128, "Sample includes both kinds of stock");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void merchantMenuAndRestock(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        var position = test.absolutePos(new BlockPos(4, 3, 4));
        player.moveTo(position.west(), 0, 0);
        var wanderer = HistoricalContent.WANDERER.get().create(level);
        wanderer.moveTo(position, 0, 0);
        test.assertTrue(level.addFreshEntity(wanderer), "The registered wanderer can be added");
        wanderer.interact(player, InteractionHand.MAIN_HAND);
        test.assertTrue(player.containerMenu instanceof MerchantMenu && wanderer.getTradingPlayer() == player,
                "Right-click opens the vanilla merchant menu with the wanderer");
        var menu = (MerchantMenu) player.containerMenu;
        var offers = wanderer.getOffers();
        test.assertTrue(offers.size() >= 8 && offers.size() <= 12
                        && offers.stream().allMatch(offer -> offer.getCostA().is(HistoricalContent.RUBY.get())),
                "Eight to twelve initial offers all use existing rubies");
        test.assertTrue(offers.stream().filter(offer -> TechnicalRelics.rewardPool().contains(offer.getResult().getItem())).count() == 3,
                "The traveler stocks three technical relics");
        var first = offers.getFirst();
        menu.getSlot(0).set(first.getCostA().copy());
        test.assertTrue(ItemStack.matches(menu.getSlot(2).getItem(), first.getResult()), "Vanilla resolves the output");
        menu.clicked(2, 0, ClickType.PICKUP, player);
        test.assertTrue(first.getUses() == 1 && menu.getSlot(0).getItem().isEmpty()
                        && wanderer.backpack().countItem(HistoricalContent.RUBY.get()) == 0,
                "Taking the output consumes payment and advances uses without storing the payment as loot");
        test.assertTrue(wanderer.getNotifyTradeSound() == HistoricalContent.HUMAN_TRADE.get(), "The traveler uses non-villager trade audio");
        player.closeContainer();
        var data = wanderer.saveWithoutId(new CompoundTag());
        var clone = HistoricalContent.WANDERER.get().create(level);
        clone.load(data);
        test.assertTrue(clone.getOffers().size() == offers.size(), "Loading a complete trader never appends new souvenirs");
        for (int i = 0; i < offers.size(); i++) {
            var before = offers.get(i);
            var after = clone.getOffers().get(i);
            test.assertTrue(ItemStack.matches(before.getResult(), after.getResult())
                    && ItemStack.matches(before.getCostA(), after.getCostA())
                    && before.getUses() == after.getUses(), "Each saved offer, price and use count is preserved");
        }
        test.assertTrue(clone.appearance() == wanderer.appearance() && clone.getOffers().getFirst().getUses() == 1
                        && ItemStack.matches(first.getResult(), clone.getOffers().getFirst().getResult()),
                "Skin, selected goods and uses survive serialization");
        test.assertTrue(data.getInt("BarterProgress") == 1 && data.getLong("WandererRestock") > level.getGameTime(),
                "Equipment growth and the refill deadline are persisted");
        var legacy = new net.minecraft.world.item.trading.MerchantOffers();
        legacy.addAll(offers.subList(0, 4));
        wanderer.overrideOffers(legacy);
        clone.load(wanderer.saveWithoutId(new CompoundTag()));
        var expanded = clone.getOffers();
        test.assertTrue(expanded.size() >= 8 && expanded.size() <= 12 && expanded.getFirst().getUses() == 1
                        && ItemStack.matches(first.getResult(), expanded.getFirst().getResult()),
                "Legacy offers are expanded without replacing existing stock or uses");
        data.putLong("WandererRestock", Math.max(1, level.getGameTime() - 1));
        clone.load(data);
        clone.tick();
        test.assertTrue(clone.getOffers().getFirst().getUses() == 0
                        && ItemStack.matches(first.getResult(), clone.getOffers().getFirst().getResult()),
                "Due restocks refill the same goods");
        var ruby=HistoricalContent.RUBY.get();
        var pickup=new ItemEntity(level,wanderer.getX(),wanderer.getY(),wanderer.getZ(),new ItemStack(ruby,3));
        pickup.setNoPickUpDelay();level.addFreshEntity(pickup);
        wanderer.backpack().pickup(pickup);
        test.assertTrue(pickup.isRemoved()&&wanderer.backpack().countItem(ruby)==3,"Ordinary picked-up rubies still go into the backpack");
        wanderer.setHealth(0);
        wanderer.die(level.damageSources().generic());
        var drops=level.getEntitiesOfClass(ItemEntity.class,new AABB(position).inflate(2),
                item->item.isAlive()&&item.getItem().is(ruby));
        test.assertTrue(drops.stream().mapToInt(item->item.getItem().getCount()).sum()==3,
                "Only actual picked-up rubies drop on death, not the trade payment");
        drops.forEach(ItemEntity::discard);
        player.server.getPlayerList().remove(player);
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void structureResidentAndMascot(GameTestHelper test) {
        var old = test.getLevel().getServer().getLevel(OldWorldKeys.OLD_WORLD);
        var at = new BlockPos(8, 215, 8);
        old.setBlock(at.below(), Blocks.STONE.defaultBlockState(), 2);
        var wanderers = new ArrayList<RelictWanderer>();
        Consumer<EntityJoinLevelEvent> capture = event -> {
            if (event.getLevel() == old && event.getEntity() instanceof RelictWanderer wanderer
                    && wanderer.blockPosition().equals(at)) wanderers.add(wanderer);
        };
        NeoForge.EVENT_BUS.addListener(capture);
        try {
            var clip = new BoundingBox(0, 210, 0, 15, 219, 15);
            test.assertTrue(HousePopulation.spawn(old, clip, at, at, HousePopulation.Occupant.WANDERER, 42),
                    "The existing structure population path can spawn a wanderer");
        } finally {
            NeoForge.EVENT_BUS.unregister(capture);
        }
        test.assertTrue(wanderers.size() == 1, "A structure slot adds exactly one wanderer to the level");
        test.assertTrue(wanderers.getFirst().isPersistenceRequired() && !wanderers.getFirst().hasRestriction(),
                "The occupant persists and may roam");
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(HistoricalContent.RUBY.get()));
        var mascot = HistoricalContent.HUMAN.get().create(test.getLevel());
        test.assertTrue(!mascot.interact(player, InteractionHand.MAIN_HAND).consumesAction()
                && player.getMainHandItem().is(HistoricalContent.RUBY.get()), "Wobbly Steve no longer takes rubies");
        wanderers.forEach(RelictWanderer::discard);
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void hookCanReleaseWithLift(GameTestHelper test) {
        PotatoUseGameTest.hookAttachesAndCutsInCreative(test);
    }

    @GameTest(template = "survival_update")
    public static void hookFliesAndReturnsWithoutAnchor(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        var fixture = test.absolutePos(new BlockPos(4, 160, 4));
        player.moveTo(fixture.getX() + .5, fixture.getY(), fixture.getZ() + .5, 0, -90);
        var hookItem = PotatoAdventure.LASHING_POTATO.get();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(hookItem));
        test.assertTrue(hookItem.use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(),
                "An empty sky cast is accepted");
        var hook = level.getEntitiesOfClass(LashingPotatoHook.class, player.getBoundingBox().inflate(4),
                entity -> entity.getOwner() == player).getFirst();
        double initial = hook.getY();
        hook.tick();
        test.assertTrue(hook.getY() > initial + 2, "The hook really flies outward");
        for (int i = 0; i < 35 && !hook.isRemoved(); i++) hook.tick();
        test.assertTrue(hook.isRemoved() && player.getMainHandItem().getDamageValue() == 0,
                "A missed hook returns without consuming durability");
        test.succeed();
    }

    @GameTest(template = "survival_update")
    public static void peelerCleansAndKeepsBlockProperties(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var peeler = PotatoMaterials.PEELER.get();
        var stack = new ItemStack(peeler);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        var mods = stack.get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers();
        test.assertTrue(mods.stream().anyMatch(entry -> entry.attribute().equals(Attributes.ATTACK_DAMAGE) && entry.modifier().amount() == 5)
                        && mods.stream().anyMatch(entry -> entry.attribute().equals(Attributes.ATTACK_SPEED) && entry.modifier().amount() == -2),
                "Peeler totals six damage and two attack speed with player base values");
        var origin = test.absolutePos(new BlockPos(4, 3, 4));
        var targets = List.of(Blocks.GRASS_BLOCK.defaultBlockState(), ModBlocks.GRASS_BLOCK.get().defaultBlockState(),
                Blocks.MOSSY_STONE_BRICK_STAIRS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, true)
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        for (int i = 0; i < targets.size(); i++) {
            var at = origin.east(i);
            level.setBlock(at, targets.get(i), 2);
            var hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
            test.assertTrue(peeler.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit)).consumesAction(),
                    "A supported block is peeled");
        }
        test.assertTrue(level.getBlockState(origin).is(Blocks.DIRT) && level.getBlockState(origin.east()).is(ModBlocks.DIRT.get()),
                "Each grass block turns into its corresponding dirt");
        var stairs = level.getBlockState(origin.east(2));
        test.assertTrue(stairs.is(Blocks.STONE_BRICK_STAIRS) && stairs.getValue(BlockStateProperties.WATERLOGGED)
                        && stairs.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.EAST,
                "Removing moss keeps the stair shape, facing and water");
        test.succeed();
    }
}
