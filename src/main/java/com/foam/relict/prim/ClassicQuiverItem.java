package com.foam.relict.prim;

import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class ClassicQuiverItem extends Item {
    public static final int CAPACITY = 64;
    private static final Component TITLE = Component.translatable("item.relict.classic_quiver");

    public ClassicQuiverItem(Properties properties) {
        super(properties);
    }

    public static int arrows(ItemStack quiver) {
        return quiver.getOrDefault(PrimContent.QUIVER_ARROWS.get(), 0);
    }

    static void setArrows(ItemStack quiver, int count) {
        if (!quiver.is(PrimContent.QUIVER_ITEM.get()) || quiver.getCount() != 1 || count < 0 || count > CAPACITY) {
            throw new IllegalArgumentException("Invalid quiver contents");
        }
        if (count == 0) {
            quiver.remove(PrimContent.QUIVER_ARROWS.get());
            quiver.set(DataComponents.MAX_STACK_SIZE, quiver.getItem().components().get(DataComponents.MAX_STACK_SIZE));
        } else {
            quiver.set(PrimContent.QUIVER_ARROWS.get(), count);
            quiver.set(DataComponents.MAX_STACK_SIZE, 1);
        }
    }

    static boolean isPlainArrow(ItemStack stack) {
        return stack.is(Items.ARROW) && ItemStack.isSameItemSameComponents(stack, Items.ARROW.getDefaultInstance());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer serverPlayer && !player.isSpectator()) {
            Inventory inventory = player.getInventory();
            int boundSlot = hand == InteractionHand.MAIN_HAND ? inventory.selected : Inventory.SLOT_OFFHAND;
            if (stack.getCount() > 1) {
                int freeSlot = inventory.getFreeSlot();
                if (freeSlot < 0 || arrows(stack) != 0) {
                    player.displayClientMessage(Component.translatable("message.relict.quiver.split_first"), true);
                    return InteractionResultHolder.fail(stack);
                }
                // Open one real stack and leave the other empty quivers in the inventory.
                inventory.setItem(freeSlot, stack.split(stack.getCount() - 1));
                inventory.setChanged();
            }
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (id, inv, owner) -> new ClassicQuiverMenu(id, inv, boundSlot), TITLE));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("tooltip.relict.quiver.arrows", arrows(stack), CAPACITY));
    }
}
