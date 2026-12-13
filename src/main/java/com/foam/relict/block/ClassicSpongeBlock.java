package com.foam.relict.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class ClassicSpongeBlock extends Block {
    private static final MapCodec<ClassicSpongeBlock> CODEC = simpleCodec(ClassicSpongeBlock::new);

    public ClassicSpongeBlock(Properties properties) {
        super(properties);
    }

    @Override protected MapCodec<ClassicSpongeBlock> codec() {
        return CODEC;
    }

    @Override protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState previous, boolean moving) {
        if (level instanceof ServerLevel server && !previous.is(this)) ClassicSpongeWater.placed(server, pos);
    }

    @Override protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState replacement, boolean moving) {
        if (level instanceof ServerLevel server && !replacement.is(this)) ClassicSpongeWater.removed(server, pos);
        super.onRemove(state, level, pos, replacement, moving);
    }
}
