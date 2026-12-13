package com.foam.relict.prim;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** One synchronized arrow slot. Each server-side edit commits to the same physical quiver immediately. */
public final class ClassicQuiverMenu extends AbstractContainerMenu {
    private static final int ARROW_SLOT = 0;
    private static final int INVENTORY_START = 1;
    private static final int INVENTORY_END = 37;
    private final Inventory inventory;
    private final DataSlot boundSlot = DataSlot.standalone();
    private final ItemStack quiver;
    private final SimpleContainer contents = new SimpleContainer(1);

    public ClassicQuiverMenu(int containerId, Inventory inventory) {
        this(containerId, inventory, -1);
    }

    public ClassicQuiverMenu(int containerId, Inventory inventory, int boundSlot) {
        super(PrimContent.QUIVER_MENU.get(), containerId);
        this.inventory = inventory;
        this.boundSlot.set(boundSlot);
        addDataSlot(this.boundSlot);
        this.quiver = boundSlot >= 0 ? inventory.getItem(boundSlot) : ItemStack.EMPTY;
        if (!inventory.player.level().isClientSide()) {
            contents.setItem(0, new ItemStack(Items.ARROW, ClassicQuiverItem.arrows(quiver)));
            contents.addListener(container -> {
                if (stillValid(inventory.player)) {
                    ClassicQuiverItem.setArrows(quiver, container.getItem(0).getCount());
                    inventory.setChanged();
                }
            });
        }

        addSlot(new Slot(contents, 0, 80, 36) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ClassicQuiverItem.isPlainArrow(stack);
            }

            @Override
            public int getMaxStackSize() {
                return ClassicQuiverItem.CAPACITY;
            }
        });
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addPlayerSlot(9 + row * 9 + column, 8 + column * 18, 72 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) {
            addPlayerSlot(column, 8 + column * 18, 130);
        }
    }

    private void addPlayerSlot(int inventoryIndex, int x, int y) {
        addSlot(new Slot(inventory, inventoryIndex, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return inventoryIndex != boundSlot.get();
            }

            @Override
            public boolean mayPickup(Player player) {
                return inventoryIndex != boundSlot.get();
            }
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return player == inventory.player && player.isAlive() && !player.isSpectator()
                && (player.level().isClientSide()
                || inventory.getItem(boundSlot.get()) == quiver && quiver.is(PrimContent.QUIVER_ITEM.get()) && quiver.getCount() == 1);
    }

    boolean locks(ItemStack stack) {
        return stack == quiver && stillValid(inventory.player);
    }

    public int arrowCount() {
        return contents.getItem(0).getCount();
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // SWAP can write to its hotbar/offhand source even when the target is a different slot.
        if (!stillValid(player) || type == ClickType.SWAP && button == boundSlot.get()) return;
        super.clicked(slot, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!stillValid(player) || index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved;
        if (index == ARROW_SLOT) {
            moved = moveItemStackTo(stack, INVENTORY_START, INVENTORY_END, true);
        } else if (ClassicQuiverItem.isPlainArrow(stack)) {
            moved = moveItemStackTo(stack, ARROW_SLOT, INVENTORY_START, false);
        } else {
            return ItemStack.EMPTY;
        }
        if (!moved) return ItemStack.EMPTY;

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY, original);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
