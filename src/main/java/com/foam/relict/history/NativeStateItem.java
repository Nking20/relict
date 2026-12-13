package com.foam.relict.history;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Historical item form of a native block. It is not that block's pick or drop item. */
final class NativeStateItem extends BlockItem {
    NativeStateItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public void registerBlocks(Map<Block, Item> blockToItemMap, Item item) {
        // Do not replace the vanilla item-to-block mappings.
    }

    @Override
    public String getDescriptionId() {
        return getOrCreateDescriptionId();
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        Player player = context.getPlayer();
        BlockPos pos = context.getClickedPos();
        var level = context.getLevel();
        if (player == null || !level.isInWorldBounds(pos) || !level.mayInteract(player, pos)
                || !player.mayUseItemAt(pos, context.getClickedFace(), context.getItemInHand())
                || (getBlock() == Blocks.WATER && level.dimensionType().ultraWarm())
                || !level.getFluidState(pos).isEmpty() || level.getBlockState(pos).is(getBlock())
                || context.getItemInHand().has(DataComponents.BLOCK_STATE)) {
            return InteractionResult.FAIL;
        }
        return super.place(context);
    }

    @Override
    protected BlockState getPlacementState(BlockPlaceContext context) {
        if (getBlock() == Blocks.FIRE || getBlock() == Blocks.SOUL_FIRE) {
            // Use the same substrate-based choice as vanilla ignition, but never
            // substitute the other fire for the item the player actually used.
            var state = BaseFireBlock.getState(context.getLevel(), context.getClickedPos());
            return state.is(getBlock()) && canPlace(context, state) ? state : null;
        }
        return super.getPlacementState(context);
    }

    @Override
    protected SoundEvent getPlaceSound(BlockState state, Level level, BlockPos pos, Player player) {
        return getBlock() == Blocks.FIRE || getBlock() == Blocks.SOUL_FIRE
                ? SoundEvents.FLINTANDSTEEL_USE : super.getPlaceSound(state, level, pos, player);
    }
}
