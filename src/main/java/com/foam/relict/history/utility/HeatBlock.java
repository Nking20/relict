package com.foam.relict.history.utility;

import com.foam.relict.RelictMod;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class HeatBlock extends Block {
    public static final MapCodec<HeatBlock> CODEC = simpleCodec(HeatBlock::new);
    private static final int RADIUS = 3;
    private static final int CHECK_INTERVAL = 40;
    private static final TagKey<Block> SNOW = BlockTags.create(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"heat_melts_snow"));
    private static final TagKey<Block> ICE = BlockTags.create(ResourceLocation.fromNamespaceAndPath(RelictMod.MODID,"heat_melts_ice"));

    public HeatBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<HeatBlock> codec() {
        return CODEC;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!level.isClientSide && !oldState.is(this)) {
            level.scheduleTick(pos, this, 1 + Math.floorMod(pos.hashCode(), 8));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        for (BlockPos target : BlockPos.withinManhattan(pos, RADIUS, RADIUS, RADIUS)) {
            if (pos.distManhattan(target) > RADIUS) break;
            if (pos.equals(target) || !level.hasChunkAt(target)) continue;
            BlockState nearby = level.getBlockState(target);
            boolean ice=nearby.is(ICE);
            if (nearby.is(SNOW) || (ice && level.dimensionType().ultraWarm())) {
                level.removeBlock(target, false);
            } else if (ice) {
                level.setBlockAndUpdate(target, Blocks.WATER.defaultBlockState());
            }
        }
        if (level.getBlockState(pos).is(this)) level.scheduleTick(pos, this, CHECK_INTERVAL);
    }
}
