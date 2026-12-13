package com.foam.relict.historical;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;

/** Loaded-neighborhood bed search only. Remembers an actually used bed, never force-loads a house. */
public final class HumanRestGoal extends Goal {
    private final HistoricalMobs.Human human;
    private BlockPos bed;
    private int nextSearch,repath;
    private net.minecraft.world.level.pathfinder.Path route;
    private boolean blocked;
    public HumanRestGoal(HistoricalMobs.Human human){this.human=human;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));}
    private boolean usable(BlockPos p){
        if(p==null||!human.level().hasChunkAt(p))return false;
        var state=human.level().getBlockState(p);
        if(!(state.getBlock() instanceof BedBlock)||state.getValue(BedBlock.PART)!=BedPart.HEAD
                ||state.getValue(BedBlock.OCCUPIED)&&human.getSleepingPos().filter(p::equals).isEmpty())return false;
        var foot=p.relative(state.getValue(BedBlock.FACING).getOpposite());
        if(!human.level().hasChunkAt(foot))return false;
        var other=human.level().getBlockState(foot);
        return other.is(state.getBlock())&&other.getValue(BedBlock.PART)==BedPart.FOOT&&other.getValue(BedBlock.FACING)==state.getValue(BedBlock.FACING);
    }
    private boolean reachable(BlockPos p){
        route=human.getNavigation().createPath(p,1);
        return route!=null&&route.canReach();
    }
    private boolean visibleBed(){
        var hit=human.level().clip(new net.minecraft.world.level.ClipContext(human.getEyePosition(),net.minecraft.world.phys.Vec3.atCenterOf(bed),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,human));
        if(hit.getType()==net.minecraft.world.phys.HitResult.Type.MISS||hit.getBlockPos().equals(bed))return true;
        return hit.getBlockPos().equals(bed.relative(human.level().getBlockState(bed).getValue(BedBlock.FACING).getOpposite()));
    }
    private boolean peacefulNight(){return human.level().isNight()&&human.getTarget()==null&&!human.isPassenger()&&!human.isUsingItem();}
    @Override public boolean canUse(){
        if(!peacefulNight())return false;
        if(usable(human.rememberedBed())&&reachable(human.rememberedBed())){bed=human.rememberedBed();return true;}
        if(human.tickCount<nextSearch)return false;nextSearch=human.tickCount+40;
        var home=human.homePosition();bed=null;var candidates=new java.util.ArrayList<BlockPos>();
        for(var p:BlockPos.betweenClosed(home.offset(-10,-3,-10),home.offset(10,3,10))){
            if(usable(p))candidates.add(p.immutable());
        }
        candidates.sort(java.util.Comparator.comparingDouble(p->p.distSqr(human.blockPosition())));
        for(var p:candidates)if(reachable(p)){bed=p;break;}
        return bed!=null;
    }
    @Override public boolean canContinueToUse(){return !blocked&&peacefulNight()&&usable(bed);}
    @Override public void start(){repath=20;blocked=false;human.getNavigation().moveTo(route,1);}
    @Override public boolean requiresUpdateEveryTick(){return true;}
    @Override public void tick(){
        if(human.isSleeping()||!usable(bed))return;
        if(human.distanceToSqr(bed.getX()+.5,bed.getY(),bed.getZ()+.5)<2.25&&visibleBed()){
            human.getNavigation().stop();human.startSleeping(bed);human.rememberBed(bed);
        }else if(repath--<=0){repath=20;if(reachable(bed))human.getNavigation().moveTo(route,1);else blocked=true;}
    }
    @Override public void stop(){human.getNavigation().stop();if(human.isSleeping())human.stopSleeping();}
}
