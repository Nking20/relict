package com.foam.relict.qa;

import com.foam.relict.prim.ClassicGearBlock;
import com.foam.relict.prim.ClassicQuiverItem;
import com.foam.relict.prim.ClassicQuiverMenu;
import com.foam.relict.prim.PrimContent;
import com.foam.relict.prim.QuiverAmmo;
import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ArrowLooseEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("relict")
@PrefixGameTestTemplate(false)
public final class HistoricalFeaturesGameTest {
    private static final int HELD = 28;
    private static final int INVENTORY = 1;

    @GameTest(batch = "historical_gear", templateNamespace = "minecraft", template = "igloo/top")
    public static void gearMounts(GameTestHelper test) {
        var level = test.getLevel();
        var old = level.getServer().getLevel(OldWorldKeys.OLD_WORLD);
        test.assertTrue(old != null && old.getMinBuildHeight() == 0 && old.getHeight() == 256,
                "Old World has a 0..255 build range");
        var player = test.makeMockServerPlayerInLevel();
        var relative = new BlockPos(3, 3, 3);
        var pos = test.absolutePos(relative);
        int drops = 0;
        for (Direction face : Direction.values()) {
            if (face == Direction.DOWN) continue;
            var support = pos.relative(face.getOpposite());
            level.setBlockAndUpdate(support, Blocks.STONE.defaultBlockState());
            var stack = PrimContent.GEAR_ITEM.get().getDefaultInstance();
            var hit = new BlockHitResult(Vec3.atCenterOf(support).relative(face, 0.5), face, support, false);
            var place = new BlockPlaceContext(player, InteractionHand.MAIN_HAND, stack, hit);
            test.assertTrue(PrimContent.GEAR_ITEM.get().place(place).consumesAction(), "Places on " + face);
            var state = level.getBlockState(pos);
            test.assertTrue(state.is(PrimContent.GEAR.get()) && state.getValue(ClassicGearBlock.FACING) == face,
                    "One block ID with correct facing " + face);
            var shape = state.getShape(level, pos);
            test.assertTrue(state.getCollisionShape(level, pos).isEmpty() && !shape.isEmpty()
                    && shape.max(face.getAxis()) - shape.min(face.getAxis()) == 1.0 / 16,
                    "Non-solid gear with thin selection on attachment axis " + face);
            test.assertTrue(state.equals(NbtUtils.readBlockState(level.holderLookup(Registries.BLOCK), NbtUtils.writeBlockState(state))),
                    "Facing survives block-state serialization");
            level.removeBlock(support, false);
            test.assertTrue(level.isEmptyBlock(pos), "Gear releases when support is removed");
            test.assertItemEntityCountIs(PrimContent.GEAR_ITEM.get(), relative, 1.5, ++drops);
        }
        test.succeed();
    }

    @GameTest(batch = "historical_quiver_menu", templateNamespace = "minecraft", template = "igloo/top")
    public static void quiverMenu(GameTestHelper test) {
        var player = test.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        var inv = player.getInventory();
        inv.selected = 0;
        inv.setItem(0, new ItemStack(PrimContent.QUIVER_ITEM.get(), 3));
        var quiver = inv.getItem(0);
        test.assertTrue(quiver.getMaxStackSize() > 1, "Empty quivers stack");
        quiver.getItem().use(test.getLevel(), player, InteractionHand.MAIN_HAND);
        var menu = (ClassicQuiverMenu) player.containerMenu;
        test.assertTrue(quiver.getCount() == 1 && inv.getItem(1).getCount() == 2 && menu.arrowCount() == 0,
                "Opening separates one empty quiver without consuming the rest");

        menu.setCarried(new ItemStack(Items.ARROW, 32));
        menu.clicked(0, 1, ClickType.PICKUP, player);
        test.assertTrue(menu.arrowCount() == 1 && ClassicQuiverItem.arrows(quiver) == 1 && menu.getCarried().getCount() == 31,
                "Right-click puts one arrow in and commits immediately");
        menu.clicked(0, 0, ClickType.PICKUP, player);
        test.assertTrue(menu.arrowCount() == 32 && menu.getCarried().isEmpty(), "Left-click merges to 32");
        inv.setItem(9, new ItemStack(Items.ARROW, 64));
        menu.quickMoveStack(player, INVENTORY);
        test.assertTrue(menu.arrowCount() == 64 && inv.getItem(9).getCount() == 32 && quiver.getMaxStackSize() == 1,
                "Shift-click stops at capacity, keeps remainder, and the filled quiver is unstackable");
        inv.setItem(10, new ItemStack(Items.SPECTRAL_ARROW, 8));
        test.assertTrue(menu.quickMoveStack(player, INVENTORY + 1).isEmpty() && inv.getItem(10).getCount() == 8
                && !menu.getSlot(0).mayPlace(new ItemStack(Items.TIPPED_ARROW))
                && !menu.getSlot(0).mayPlace(PrimContent.QUIVER_ITEM.get().getDefaultInstance()),
                "Rejects spectral and tipped arrows and nested quivers");

        menu.clicked(HELD, 1, ClickType.THROW, player);
        menu.clicked(INVENTORY, 0, ClickType.SWAP, player);
        test.assertTrue(inv.getItem(0) == quiver && ClassicQuiverItem.arrows(quiver) == 64, "Open quiver cannot move via menu");
        var saved = ItemStack.parse(test.getLevel().registryAccess(), quiver.save(test.getLevel().registryAccess())).orElseThrow();
        test.assertTrue(ClassicQuiverItem.arrows(saved) == 64 && saved.getMaxStackSize() == 1,
                "Serialized quiver retains count and stack cap");

        menu.quickMoveStack(player, 0);
        test.assertTrue(menu.arrowCount() == 0 && inv.countItem(Items.ARROW) == 96
                && ItemStack.isSameItemSameComponents(quiver, PrimContent.QUIVER_ITEM.get().getDefaultInstance()),
                "Shift withdrawal returns every arrow and restores the exact empty components");
        menu.quickMoveStack(player, INVENTORY);
        int stored = menu.arrowCount();
        inv.selected = 1;
        test.assertTrue(menu.stillValid(player), "Hotbar selection change does not rebind the open quiver");
        inv.selected = 0;
        test.assertTrue(player.drop(true) && !menu.stillValid(player), "External drop invalidates the old menu");
        menu.quickMoveStack(player, 0);
        var nearby = test.getLevel().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(5), e -> e.getItem().is(PrimContent.QUIVER_ITEM.get()));
        test.assertTrue(nearby.stream().anyMatch(e -> ClassicQuiverItem.arrows(e.getItem()) == stored)
                && inv.countItem(Items.ARROW) == 96 - stored, "Dropped quiver keeps arrows without withdrawal from the stale menu");
        player.closeContainer();
        nearby.forEach(ItemEntity::discard);
        var offhandQuiver = PrimContent.QUIVER_ITEM.get().getDefaultInstance();
        inv.setItem(Inventory.SLOT_OFFHAND, offhandQuiver);
        QuiverAmmo.commit(player, offhandQuiver, 16);
        offhandQuiver.getItem().use(test.getLevel(), player, InteractionHand.OFF_HAND);
        var offhandMenu = (ClassicQuiverMenu) player.containerMenu;
        offhandMenu.clicked(INVENTORY, Inventory.SLOT_OFFHAND, ClickType.SWAP, player);
        test.assertTrue(inv.getItem(Inventory.SLOT_OFFHAND) == offhandQuiver && offhandMenu.arrowCount() == 16,
                "Offhand swap cannot move the open quiver");
        player.setHealth(0);
        player.die(test.getLevel().damageSources().generic());
        int arrowsInDroppedQuivers = test.getLevel().getEntitiesOfClass(ItemEntity.class,
                player.getBoundingBox().inflate(5), e -> e.getItem().is(PrimContent.QUIVER_ITEM.get()))
                .stream().mapToInt(e -> ClassicQuiverItem.arrows(e.getItem())).sum();
        test.assertTrue(!offhandMenu.stillValid(player) && arrowsInDroppedQuivers == 16,
                "Death drops the stored arrows exactly once and invalidates the open menu");
        test.succeed();
    }

    @GameTest(batch = "historical_quiver_weapons", templateNamespace = "minecraft", template = "igloo/top")
    public static void quiverWeapons(GameTestHelper test) {
        var level = test.getLevel();
        var player = test.makeMockServerPlayerInLevel();
        player.getAbilities().instabuild = false;
        var inv = player.getInventory();
        var quiver = PrimContent.QUIVER_ITEM.get().getDefaultInstance();
        inv.setItem(2, quiver);
        QuiverAmmo.commit(player, quiver, 4);
        var bow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, bow);
        test.assertTrue(QuiverAmmo.isRequest(player.getProjectile(bow)), "Bow finds arrows in the quiver alone");
        test.assertTrue(bow.getItem().use(level, player, InteractionHand.MAIN_HAND).getResult().consumesAction(), "Bow starts drawing");
        bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration(player) - 1);
        test.assertTrue(ClassicQuiverItem.arrows(quiver) == 4, "Weak bow draw costs no arrow");
        var cancellation = new CancelBow(bow);
        NeoForge.EVENT_BUS.register(cancellation);
        try {
            bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration(player) - 20);
        } finally {
            NeoForge.EVENT_BUS.unregister(cancellation);
        }
        test.assertTrue(ClassicQuiverItem.arrows(quiver) == 4, "Cancelled ArrowLoose costs no arrow");

        inv.setItem(9, new ItemStack(Items.ARROW, 3));
        bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration(player) - 20);
        test.assertTrue(ClassicQuiverItem.arrows(quiver) == 3 && inv.getItem(9).getCount() == 3,
                "A normal bow shot spends one quiver arrow before loose inventory arrows");
        var infinity = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.INFINITY);
        bow.enchant(infinity, 1);
        bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration(player) - 20);
        test.assertTrue(ClassicQuiverItem.arrows(quiver) == 3, "Infinity uses quiver arrows without consuming them");
        var special = new ItemStack(Items.SPECTRAL_ARROW, 2);
        player.setItemInHand(InteractionHand.OFF_HAND, special);
        test.assertTrue(player.getProjectile(bow) == special, "Held spectral arrows retain priority");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        var crossbow = new ItemStack(Items.CROSSBOW);
        var multishot = level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(Enchantments.MULTISHOT);
        crossbow.enchant(multishot, 1);
        player.stopUsingItem();
        player.setItemInHand(InteractionHand.MAIN_HAND, crossbow);
        int charge = CrossbowItem.getChargeDuration(crossbow, player);
        crossbow.getItem().releaseUsing(crossbow, level, player, crossbow.getUseDuration(player) - charge + 1);
        test.assertTrue(!CrossbowItem.isCharged(crossbow) && ClassicQuiverItem.arrows(quiver) == 3,
                "Interrupted crossbow charge costs no arrow");
        crossbow.getItem().releaseUsing(crossbow, level, player, crossbow.getUseDuration(player) - charge);
        var charged = crossbow.get(DataComponents.CHARGED_PROJECTILES);
        test.assertTrue(charged != null && charged.getItems().size() == 3 && ClassicQuiverItem.arrows(quiver) == 2
                && charged.getItems().stream().allMatch(a -> a.is(Items.ARROW) && !QuiverAmmo.isRequest(a))
                && charged.getItems().stream().filter(a -> !a.has(DataComponents.INTANGIBLE_PROJECTILE)).count() == 1,
                "Multishot spends one arrow, strips request marker and leaves only one recoverable arrow");
        crossbow.getItem().use(level, player, InteractionHand.MAIN_HAND);
        test.assertTrue(!CrossbowItem.isCharged(crossbow) && ClassicQuiverItem.arrows(quiver) == 2,
                "Firing a loaded crossbow does not debit the quiver a second time");

        player.getAbilities().instabuild = true;
        inv.setItem(9, ItemStack.EMPTY);
        test.assertTrue(player.getProjectile(bow).is(Items.ARROW) && !QuiverAmmo.isRequest(player.getProjectile(bow)),
                "Creative ammo follows the vanilla path");
        bow.getItem().releaseUsing(bow, level, player, bow.getUseDuration(player) - 20);
        test.assertTrue(ClassicQuiverItem.arrows(quiver) == 2, "Creative shots do not spend quiver arrows");
        player.getAbilities().instabuild = false;
        QuiverAmmo.commit(player, quiver, 0);
        var loose = new ItemStack(Items.ARROW, 2);
        inv.setItem(9, loose);
        test.assertTrue(player.getProjectile(bow) == loose, "Empty quiver falls back to the real loose stack");
        inv.setItem(2, ItemStack.EMPTY);
        test.assertTrue(player.getProjectile(bow) == loose, "Without a quiver the vanilla path is unchanged");
        var normalBow = new ItemStack(Items.BOW);
        player.setItemInHand(InteractionHand.MAIN_HAND, normalBow);
        normalBow.getItem().releaseUsing(normalBow, level, player, normalBow.getUseDuration(player) - 20);
        test.assertTrue(loose.getCount() == 1, "Ordinary loose ammo is still consumed without a quiver");
        test.succeed();
    }

    public record CancelBow(ItemStack target) {
        @SubscribeEvent
        public void onArrowLoose(ArrowLooseEvent event) {
            if (event.getBow() == target) event.setCanceled(true);
        }
    }
}
