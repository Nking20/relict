package com.foam.relict.prim;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.shapes.*;

public final class SouvenirBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<SouvenirBlock> CODEC=simpleCodec(SouvenirBlock::new);
    private static final VoxelShape PYRAMID=Shapes.or(box(1,0,1,15,3,15),box(3,3,3,13,6,13),
            box(5,6,5,11,9,11),box(7,9,7,9,11,9));
    public SouvenirBlock(Properties props){
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
    }
    @Override protected MapCodec<SouvenirBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());
    }
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext ctx){
        if(this==PrimContent.MINI_PYRAMID.get())return PYRAMID;
        if(this==PrimContent.MINI_MINECART.get())return state.getValue(FACING).getAxis()==Direction.Axis.Z
                ?box(.5,0,3,15.5,9,13):box(3,0,.5,13,9,15.5);
        double height=this==PrimContent.RED_HAT_MOAI.get()?16:14;
        return switch(state.getValue(FACING)){
            case NORTH -> box(3,0,2,13,height,12);
            case SOUTH -> box(3,0,4,13,height,14);
            case EAST -> box(4,0,3,14,height,13);
            default -> box(2,0,3,12,height,13);
        };
    }
}
