package com.foam.relict.item;

import com.foam.relict.registry.ModBlocks;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;

public final class RapidFertilizerItem extends Item {
    public RapidFertilizerItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        var level = context.getLevel();
        var pos = context.getClickedPos();
        var state = level.getBlockState(pos);
        var player = context.getPlayer();
        var stack = context.getItemInHand();
        // Explicit whitelist: a generic bonemealable plant may need a substrate, fruit or structure
        // of its own rather than a single mature state.
        if (!supports(state.getBlock()) || !(state.getBlock() instanceof CropBlock crop)
                || crop.isMaxAge(state) || !state.canSurvive(level, pos)
                || player != null && !player.mayUseItemAt(pos, context.getClickedFace(), stack)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;

        var mature = crop.getStateForAge(crop.getMaxAge());
        if (!level.setBlock(pos, mature, Block.UPDATE_ALL)) return InteractionResult.PASS;
        stack.consume(1, player);
        level.levelEvent(1505, pos, 0); // Original crop-growth particles.
        return InteractionResult.CONSUME;
    }

    private static boolean supports(Block block) {
        return block == Blocks.WHEAT || block == Blocks.CARROTS || block == Blocks.POTATOES
                || block == ModBlocks.WHEAT.get() || block == ModBlocks.CARROTS.get() || block == ModBlocks.POTATOES.get();
    }
}
