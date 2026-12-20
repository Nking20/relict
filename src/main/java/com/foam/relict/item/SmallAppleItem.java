package com.foam.relict.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** An instant health item, with no FoodProperties and no use-duration or cooldown. */
public final class SmallAppleItem extends Item {
    public static final float HEALTH = 3.0F;

    public SmallAppleItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (!player.isAlive() || !player.isHurt()) return InteractionResultHolder.pass(held);
        if (!level.isClientSide()) {
            float before = player.getHealth();
            player.heal(HEALTH);
            // Other mods can refuse this healing event; an ineffective use should not spend an apple.
            if (player.getHealth() <= before) return InteractionResultHolder.pass(held);
            held.consume(1, player);
            player.awardStat(Stats.ITEM_USED.get(this));
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.GENERIC_EAT,
                    SoundSource.PLAYERS, 0.55F, 1.05F);
        }
        return InteractionResultHolder.sidedSuccess(held, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flags) {
        tooltip.add(Component.translatable("item.relict.small_apple.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
