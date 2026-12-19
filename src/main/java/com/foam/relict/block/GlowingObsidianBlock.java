package com.foam.relict.block;

import com.foam.relict.registry.ModBlocks;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** The original harvestable block. Corner removals also notify a diagonal doorway cell. */
public final class GlowingObsidianBlock extends Block {
    public GlowingObsidianBlock(Properties properties) {super(properties);}
    @Override protected MapCodec<GlowingObsidianBlock> codec(){return simpleCodec(GlowingObsidianBlock::new);}
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState replacement,boolean moved){
        super.onRemove(state,level,pos,replacement,moved);
        if(level instanceof ServerLevel server&&!replacement.is(this)){
            var portal=ModBlocks.ALBUM_PORTAL.get();
            for(Direction direction:Direction.Plane.HORIZONTAL)for(int dy=-1;dy<=1;dy++){
                var cell=pos.relative(direction).above(dy);
                if(server.hasChunkAt(cell)&&server.getBlockState(cell).is(portal))server.scheduleTick(cell,portal,1);
            }
        }
    }
}
