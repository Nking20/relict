package com.foam.relict.item;

import com.foam.relict.prim.PrimContent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public abstract class ChargedStaffItem extends Item {
    public static final int CAPACITY = 2;
    private final int rechargeTicks;

    protected ChargedStaffItem(Properties properties, int rechargeTicks) {
        super(properties);
        this.rechargeTicks = rechargeTicks;
    }

    public final int charges(ItemStack stack, long gameTime) {
        long remaining = recoveryRemaining(stack, gameTime);
        return CAPACITY - (int) Math.ceilDiv(remaining, rechargeTicks);
    }

    protected final void spendCharge(ItemStack stack, long gameTime) {
        // One timestamp describes the full recharge. Each spent charge extends it by one interval.
        stack.set(PrimContent.STAFF_CHARGED_AT.get(), gameTime + recoveryRemaining(stack, gameTime) + rechargeTicks);
    }

    private long recoveryRemaining(ItemStack stack, long gameTime) {
        long readyAt = stack.getOrDefault(PrimContent.STAFF_CHARGED_AT.get(), gameTime);
        return Math.clamp(readyAt - gameTime, 0L, (long) CAPACITY * rechargeTicks);
    }
}
