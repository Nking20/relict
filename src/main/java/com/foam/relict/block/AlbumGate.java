package com.foam.relict.block;

import com.foam.relict.historical.HistoricalContent;
import com.foam.relict.registry.ModBlocks;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Canonical first album, clockwise width, and the structural rules shared by both sides of a gate. */
public record AlbumGate(BlockPos base, Direction facing, int width, boolean framed) {
    public static final int MAX_WIDTH = 4;

    public AlbumGate {
        base = base.immutable();
        if (!facing.getAxis().isHorizontal() || width < 1 || width > MAX_WIDTH) throw new IllegalArgumentException("album gate size");
    }

    public Direction side() { return facing.getClockWise(); }
    public BlockPos column(int index) { return base.relative(side(), index); }
    public Vec3 interior(double across) {
        return Vec3.atBottomCenterOf(base.above()).relative(side(), Mth.clamp(across,0,1)*width-.5);
    }
    public double relativeWidth(Vec3 position) {
        var origin=Vec3.atBottomCenterOf(base);
        return Mth.clamp(((position.x-origin.x)*side().getStepX()+(position.z-origin.z)*side().getStepZ()+.5)/width,0,1);
    }

    public boolean touches(AABB box) {
        var edge=base.relative(side(),width-1);
        int minX=Math.min(base.getX(),edge.getX()), minZ=Math.min(base.getZ(),edge.getZ());
        int maxX=Math.max(base.getX(),edge.getX()), maxZ=Math.max(base.getZ(),edge.getZ());
        return facing.getAxis()==Direction.Axis.Z
                ? box.intersects(minX,base.getY()+1,base.getZ()+.375,maxX+1,base.getY()+3,base.getZ()+.625)
                : box.intersects(base.getX()+.375,base.getY()+1,minZ,base.getX()+.625,base.getY()+3,maxZ+1);
    }

    public static AlbumGate row(LevelReader level,BlockPos any) {
        if(!level.hasChunkAt(any))return null;
        var state=level.getBlockState(any);
        if(!state.is(ModBlocks.OLD_ALBUM.get()))return null;
        var facing=state.getValue(OldAlbumBlock.FACING);
        var right=facing.getClockWise();
        var start=any;
        int leftCount=1;
        while(true) {
            var previous=start.relative(right.getOpposite());
            if(!level.hasChunkAt(previous))return null;
            if(!isAlbum(level.getBlockState(previous),facing))break;
            if(++leftCount>MAX_WIDTH)return null;
            start=previous;
        }
        int width=1;
        while(true) {
            var next=start.relative(right,width);
            if(!level.hasChunkAt(next))return null;
            if(!isAlbum(level.getBlockState(next),facing))break;
            if(++width>MAX_WIDTH)return null;
        }
        return new AlbumGate(start,facing,width,true);
    }

    public static AlbumGate openAt(LevelReader level,BlockPos album) {
        if(!level.hasChunkAt(album))return null;
        var state=level.getBlockState(album);
        if(!state.is(ModBlocks.OLD_ALBUM.get()))return null;
        var facing=state.getValue(OldAlbumBlock.FACING);
        var low=level.getBlockState(album.above());
        if(low.equals(AlbumPortalBlock.part(facing,DoubleBlockHalf.LOWER,false))
                &&level.getBlockState(album.above(2)).equals(AlbumPortalBlock.part(facing,DoubleBlockHalf.UPPER,false))) {
            return new AlbumGate(album,facing,1,false);
        }
        var gate=row(level,album);
        return gate!=null&&gate.complete(level)?gate:null;
    }

    private static boolean isAlbum(BlockState state,Direction facing) {
        return state.is(ModBlocks.OLD_ALBUM.get())&&state.getValue(OldAlbumBlock.FACING)==facing;
    }

    private Map<BlockPos,BlockState> cells(boolean albums) {
        var cells=new LinkedHashMap<BlockPos,BlockState>();
        var frame=HistoricalContent.GLOWING_OBSIDIAN.get().defaultBlockState();
        for(int y=0;y<3;y++){
            cells.put(column(-1).above(y),frame);
            cells.put(column(width).above(y),frame);
        }
        for(int x=-1;x<=width;x++)cells.put(column(x).above(3),frame);
        for(int x=0;x<width;x++){
            var at=column(x);
            if(albums)cells.put(at,ModBlocks.OLD_ALBUM.get().defaultBlockState().setValue(OldAlbumBlock.FACING,facing));
            cells.put(at.above(),AlbumPortalBlock.part(facing,DoubleBlockHalf.LOWER,true));
            cells.put(at.above(2),AlbumPortalBlock.part(facing,DoubleBlockHalf.UPPER,true));
        }
        return cells;
    }

    public boolean complete(LevelReader level) {
        for(int i=0;i<width;i++)if(!isAlbum(level.getBlockState(column(i)),facing))return false;
        for(var cell:cells(false).entrySet())
            if(!level.hasChunkAt(cell.getKey())||!cell.getValue().equals(level.getBlockState(cell.getKey())))return false;
        return true;
    }

    public static boolean replaceable(Level level,BlockPos pos) {
        if(!AlbumPortalBlock.canUsePosition(level,pos))return false;
        var state=level.getBlockState(pos);
        return state.canBeReplaced()&&state.getFluidState().isEmpty()&&!state.hasBlockEntity();
    }

    public boolean build(Level level,boolean placeAlbums,Map<BlockPos,BlockState> support) {
        if(!framed||level.isClientSide)return false;
        var desired=new LinkedHashMap<>(support);
        desired.putAll(cells(placeAlbums));
        for(int i=0;i<width;i++){
            var at=column(i);
            if(!AlbumPortalBlock.canUsePosition(level,at))return false;
            if(placeAlbums ? !replaceable(level,at) : !isAlbum(level.getBlockState(at),facing))return false;
        }
        if(placeAlbums) {
            for(int i:new int[]{-1,width}) {
                var at=column(i);
                if(!AlbumPortalBlock.canUsePosition(level,at)||level.getBlockState(at).is(ModBlocks.OLD_ALBUM.get()))return false;
            }
        }
        return apply(level,desired);
    }

    private static boolean apply(Level level,Map<BlockPos,BlockState> desired) {
        var previous=new LinkedHashMap<BlockPos,BlockState>();
        for(var entry:desired.entrySet()) {
            var pos=entry.getKey();
            if(!AlbumPortalBlock.canUsePosition(level,pos))return false;
            var current=level.getBlockState(pos);
            if(current.equals(entry.getValue()))continue;
            if(!replaceable(level,pos))return false;
            previous.put(pos,current);
        }
        // A transaction before notifying neighbours covers multiblock plants and avoids invalid half-gates.
        int flags=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE;
        for(var pos:previous.keySet()){
            if(level.setBlock(pos,desired.get(pos),flags))continue;
            for(var changed:previous.entrySet())
                if(!level.getBlockState(changed.getKey()).equals(changed.getValue()))level.setBlock(changed.getKey(),changed.getValue(),flags);
            return false;
        }
        for(var entry:previous.entrySet()){
            var pos=entry.getKey();
            var block=desired.get(pos);
            entry.getValue().updateIndirectNeighbourShapes(level,pos,Block.UPDATE_CLIENTS);
            block.updateNeighbourShapes(level,pos,Block.UPDATE_CLIENTS);
            block.updateIndirectNeighbourShapes(level,pos,Block.UPDATE_CLIENTS);
            level.updateNeighborsAt(pos,block.getBlock());
        }
        return true;
    }
}
