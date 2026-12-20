package com.foam.relict.prim;

import com.foam.relict.world.PotatoIslandBlocks;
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
    private static final VoxelShape POTATO_MOAI_BODY = Shapes.or(box(3,0,5,13,1,12),box(3.5,1,5.5,12.5,3,12),
            box(4.5,3,5.5,11.5,6.5,11.5),box(4,6.5,4.4,12,14.65,11.5));
    private static final VoxelShape[] POTATO_MOAI_SHAPES = buildPotatoMoaiShapes();

    private static VoxelShape[] buildPotatoMoaiShapes() {
        VoxelShape[] shapes = new VoxelShape[4];
        for (var direction : Direction.Plane.HORIZONTAL) {
            var nose = switch (direction) {
                case NORTH -> box(7.25,8.75,2.35,8.75,12.4,5.8);
                case EAST -> box(10.2,8.75,7.25,13.65,12.4,8.75);
                case SOUTH -> box(7.25,8.75,10.2,8.75,12.4,13.65);
                default -> box(2.35,8.75,7.25,5.8,12.4,8.75);
            };
            double sin = direction.getStepX();
            double cos = -direction.getStepZ();
            VoxelShape[] turnedBody = {Shapes.empty()};
            POTATO_MOAI_BODY.forAllBoxes((minX,minY,minZ,maxX,maxY,maxZ)->{
                double x1=0.5+(minX-0.5)*cos-(minZ-0.5)*sin;
                double x2=0.5+(maxX-0.5)*cos-(maxZ-0.5)*sin;
                double z1=0.5+(minX-0.5)*sin+(minZ-0.5)*cos;
                double z2=0.5+(maxX-0.5)*sin+(maxZ-0.5)*cos;
                turnedBody[0]=Shapes.or(turnedBody[0],Shapes.box(Math.min(x1,x2),minY,Math.min(z1,z2),
                        Math.max(x1,x2),maxY,Math.max(z1,z2)));
            });
            shapes[direction.get2DDataValue()]=Shapes.or(turnedBody[0],nose);
        }
        return shapes;
    }

    private static final VoxelShape MINI_OBELISK_SHAPE=Shapes.or(box(3,0,3,13,2,13),box(5,2,5,11,4,11),box(6,4,6,10,12,10),box(7,12,7,9,15,9),box(7.5,15,7.5,8.5,16,8.5));
    private static final VoxelShape MINI_PAGODA_SHAPE = Shapes.or(
            box(1,0,1,15,1,15), box(4,1,4,12,2.8,12), box(2,2.8,2,14,4,14),
            box(4.5,4,4.5,11.5,5.4,11.5), box(3,5.4,3,13,6.6,13),
            box(5,6.6,5,11,8,11), box(4,8,4,12,9.2,12),
            box(5.5,9.2,5.5,10.5,10.6,10.5), box(5,10.6,5,11,11.8,11),
            box(6,11.8,6,10,13.2,10), box(5.5,13.2,5.5,10.5,14.2,10.5),
            box(7.5,14.2,7.5,8.5,16,8.5));
    private static final VoxelShape[] MINI_TRIUMPHAL_ARCH_SHAPES = turn(Shapes.or(
            box(1,0,4,15,1.5,12), box(1.5,1.5,4,5.5,2.7,12), box(10.5,1.5,4,14.5,2.7,12),
            box(2,2.7,4.5,5,8.5,11.5), box(11,2.7,4.5,14,8.5,11.5),
            box(2,8.5,4,6.5,10,12), box(9.5,8.5,4,14,10,12),
            box(2,10,4,14,12,12), box(1,12,3.5,15,13,12.5),
            box(2,13,4,14,15,12), box(1.5,15,3.5,14.5,16,12.5)));
    private static final VoxelShape[] MINI_BRICK_MAUSOLEUM_SHAPES = turn(Shapes.or(
            box(1,0,1,15,1,15), box(2,1,2,6,10,14), box(10,1,2,14,10,14),
            box(6,1,4,10,10,14), box(6,6,2,10,10,4), box(6,5,2,7,6,4), box(9,5,2,10,6,4),
            box(1.5,10,1.5,14.5,11,14.5), box(3,11,5,13,12.4,11), box(5,11,3,11,12.4,13),
            box(4,12.4,5,12,13.6,11), box(5,12.4,4,11,13.6,12),
            box(5.5,13.6,5.5,10.5,14.7,10.5), box(6.5,14.7,6.5,9.5,16,9.5)));
    private static final VoxelShape[] MINI_STONEHENGE_SHAPES=turn(Shapes.or(box(2,0,2,14,1,14),box(3,1,3,5,6,5),box(7,1,2,9,6,4),box(11,1,3,13,6,5),box(2,1,7,4,6,9),box(12,1,7,14,6,9),box(3,1,11,5,6,13),box(11,1,11,13,6,13),box(3,6,3,9,7,5),box(11,6,3,13,7,9),box(2,6,7,4,7,13),box(6,1,6,7,7,8),box(9,1,6,10,7,8),box(6,7,6,10,8,8),box(7,1,12,10,2,13)));
    private static VoxelShape[] turn(VoxelShape shape){
        var results=new VoxelShape[4];
        for(var direction:Direction.Plane.HORIZONTAL){
            double sin=direction.getStepX(),cos=-direction.getStepZ();
            var result=new VoxelShape[]{Shapes.empty()};
            shape.forAllBoxes((a,b,c,d,e,f)->{
                double x=0.5+(a-0.5)*cos-(c-0.5)*sin, xx=0.5+(d-0.5)*cos-(f-0.5)*sin;
                double z=0.5+(a-0.5)*sin+(c-0.5)*cos, zz=0.5+(d-0.5)*sin+(f-0.5)*cos;
                result[0]=Shapes.or(result[0],Shapes.box(Math.min(x,xx),b,Math.min(z,zz),Math.max(x,xx),e,Math.max(z,zz)));
            });
            results[direction.get2DDataValue()]=result[0];
        }
        return results;
    }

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
        if(this==PrimContent.MINI_OBELISK.get())return MINI_OBELISK_SHAPE;
        if(this==PrimContent.MINI_STONEHENGE.get())return MINI_STONEHENGE_SHAPES[state.getValue(FACING).get2DDataValue()];
        if(this==PrimContent.MINI_PAGODA.get())return MINI_PAGODA_SHAPE;
        if(this==PrimContent.MINI_TRIUMPHAL_ARCH.get())return MINI_TRIUMPHAL_ARCH_SHAPES[state.getValue(FACING).get2DDataValue()];
        if(this==PrimContent.MINI_BRICK_MAUSOLEUM.get())return MINI_BRICK_MAUSOLEUM_SHAPES[state.getValue(FACING).get2DDataValue()];
        if(this==PrimContent.MINI_MINECART.get())return state.getValue(FACING).getAxis()==Direction.Axis.Z
                ?box(.5,0,3,15.5,9,13):box(3,0,.5,13,9,15.5);
        if (this==PotatoIslandBlocks.POTATO_MOAI.get() || this==PotatoIslandBlocks.CORRUPTED_POTATO_MOAI.get()
                || this==PotatoIslandBlocks.BAKED_POTATO_MOAI.get() || this==PotatoIslandBlocks.GOLDEN_POTATO_MOAI.get()) {
            return POTATO_MOAI_SHAPES[state.getValue(FACING).get2DDataValue()];
        }
        double height=this==PrimContent.RED_HAT_MOAI.get()?16:14;
        return switch(state.getValue(FACING)){
            case NORTH -> box(3,0,2,13,height,12);
            case SOUTH -> box(3,0,4,13,height,14);
            case EAST -> box(4,0,3,14,height,13);
            default -> box(2,0,3,12,height,13);
        };
    }
}
