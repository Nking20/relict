package com.foam.relict.potato;

import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoRegion;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;

final class PotatoResin extends Item {
    private static final String QUALITY = "RelictResinQuality";

    PotatoResin(Properties properties) {
        super(properties);
    }

    private static char quality(ItemStack item) {
        String encoded = item.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getString(QUALITY);
        return encoded.length() == 1 && encoded.charAt(0) >= 'a' && encoded.charAt(0) <= 'j' ? encoded.charAt(0) : 'a';
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.relict.resin.quality", quality(stack) - 'a' + 1, 10));
        tooltip.add(Component.translatable("tooltip.relict.resin.fletching"));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var player = context.getPlayer();
        var pos = context.getClickedPos();
        if (player == null || context.getHand() != InteractionHand.MAIN_HAND
                || !level.getBlockState(pos).is(Blocks.FLETCHING_TABLE)
                || !level.dimension().equals(OldWorldKeys.OLD_WORLD) || !PotatoRegion.contains(level.getBiome(pos))) {
            return InteractionResult.PASS;
        }
        if (!player.getOffhandItem().is(Items.FEATHER)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.relict.resin.needs_feather"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!level.isClientSide && !player.getCooldowns().isOnCooldown(this)) {
            var input = context.getItemInHand();
            char grade = quality(input);
            var result = grade == 'j' ? new ItemStack(PotatoMaterials.AMBER.get()) : new ItemStack(this);
            if (grade < 'j') {
                var tag = new CompoundTag();
                tag.putString(QUALITY, String.valueOf((char)(grade + 1)));
                result.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
            }
            input.consume(1, player);
            player.getInventory().placeItemBackInInventory(result);
            player.getCooldowns().addCooldown(this, 40);
            level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
