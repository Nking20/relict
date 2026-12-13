package com.foam.relict.historical;

import java.util.EnumSet;
import com.foam.relict.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;

/** Bounded loaded-neighborhood work; never generates chunks or manufactures seeds. */
public final class HumanDayGoal extends Goal {
    private final net.minecraft.world.entity.PathfinderMob human;
    private BlockPos target;
    private int nextSearch,repath,remaining;
    private boolean shelter;
    private net.minecraft.world.level.pathfinder.Path route;
    private boolean visible(BlockPos p){
        var hit=human.level().clip(new net.minecraft.world.level.ClipContext(human.getEyePosition(),net.minecraft.world.phys.Vec3.atCenterOf(p),net.minecraft.world.level.ClipContext.Block.COLLIDER,net.minecraft.world.level.ClipContext.Fluid.NONE,human));
        return hit.getType()==net.minecraft.world.phys.HitResult.Type.MISS||hit.getBlockPos().equals(p);
    }
    public HumanDayGoal(net.minecraft.world.entity.PathfinderMob human){this.human=human;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
    private ResidentInventory bag(){return ((ResidentInventory.Carrier)human).backpack();}
    private Item plantingItem(){for(var item:new Item[]{ModItems.WHEAT_SEEDS.get(),ModItems.CARROT.get(),ModItems.POTATO.get()})if(bag().contains(item))return item;return null;}
    private boolean work(BlockPos p){return mature(p)||human.level().hasChunkAt(p)&&human.level().isEmptyBlock(p)&&human.level().getBlockState(p.below()).is(ModBlocks.FARMLAND.get())&&plantingItem()!=null;}
    private boolean peaceful(){return human.level().isDay()&&human.getTarget()==null&&!human.isSleeping()&&!human.isUsingItem()&&!human.isPassenger();}
    private boolean covered(BlockPos p){return human.level().hasChunkAt(p)&&!human.level().canSeeSky(p)&&human.level().getBlockState(p.below()).isSolid()&&human.level().getBlockState(p).getCollisionShape(human.level(),p).isEmpty()&&human.level().getBlockState(p.above()).getCollisionShape(human.level(),p.above()).isEmpty();}
    private boolean mature(BlockPos p){
        if(!human.level().hasChunkAt(p))return false;
        var state=human.level().getBlockState(p);
        return (state.is(ModBlocks.WHEAT.get())||state.is(ModBlocks.CARROTS.get())||state.is(ModBlocks.POTATOES.get()))&&state.getBlock() instanceof CropBlock crop&&crop.isMaxAge(state);
    }
    @Override public boolean canUse(){
        if(!peaceful()||human.tickCount<nextSearch)return false;
        nextSearch=human.tickCount+100;target=null;shelter=human.level().isRaining();
        if(shelter&&!human.level().isRainingAt(human.blockPosition())){
            if(covered(human.blockPosition())){target=human.blockPosition();return true;}
            return false;
        }
        if(!shelter&&!human.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING))return false;
        var candidates=new java.util.ArrayList<BlockPos>();var home=human instanceof HistoricalMobs.Human h?h.homePosition():((com.foam.relict.history.LowHeadSteve)human).homePosition();
        for(var p:BlockPos.betweenClosed(home.offset(-10,-2,-10),home.offset(10,2,10))){
            if(!human.isWithinRestriction(p)||!(shelter?covered(p):work(p)))continue;
            candidates.add(p.immutable());
        }
        candidates.sort(java.util.Comparator.comparingDouble(p->p.distSqr(human.blockPosition())));
        for(var p:candidates){
            route=human.getNavigation().createPath(p,shelter?0:1);
            if(route!=null&&route.canReach()){target=p;break;}
        }
        return target!=null;
    }
    @Override public boolean canContinueToUse(){return peaceful()&&remaining>0&&target!=null&&(shelter?human.level().isRaining()&&covered(target):work(target)&&human.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING));}
    @Override public void start(){repath=0;remaining=240;}
    @Override public boolean requiresUpdateEveryTick(){return true;}
    @Override public void tick(){
        remaining--;human.getLookControl().setLookAt(target.getX()+.5,target.getY()+.5,target.getZ()+.5);
        if(human.distanceToSqr(target.getX()+.5,target.getY(),target.getZ()+.5)<(shelter?1:4)&&(shelter||visible(target))){
            human.getNavigation().stop();
            if(!shelter){harvest();remaining=0;}
        }else if(repath--<=0){repath=20;route=human.getNavigation().createPath(target,shelter?0:1);if(route!=null&&route.canReach())human.getNavigation().moveTo(route,.8);else remaining=0;}
    }
    private void harvest(){
        if(!(human.level() instanceof ServerLevel level)||!work(target))return;
        if(level.isEmptyBlock(target)){
            var seed=plantingItem();if(seed==null)return;
            var crop=(seed==ModItems.WHEAT_SEEDS.get()?ModBlocks.WHEAT.get():seed==ModItems.CARROT.get()?ModBlocks.CARROTS.get():ModBlocks.POTATOES.get()).defaultBlockState();
            if(crop.canSurvive(level,target)&&bag().consume(seed))level.setBlock(target,crop,3);
            return;
        }
        BlockState state=level.getBlockState(target);var crop=(CropBlock)state.getBlock();
        Item seed=state.is(ModBlocks.WHEAT.get())?ModItems.WHEAT_SEEDS.get():state.is(ModBlocks.CARROTS.get())?ModItems.CARROT.get():ModItems.POTATO.get();
        var drops=Block.getDrops(state,level,target,null,human,ItemStack.EMPTY);
        var planting=drops.stream().filter(s->s.is(seed)&&!s.isEmpty()).findFirst();
        if(!bag().consume(seed)){
            if(planting.isEmpty())return; // No free seeds or duplicated harvests.
            planting.get().shrink(1);
        }
        level.setBlock(target,crop.getStateForAge(0),3);
        human.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        for(var stack:drops)if(!stack.isEmpty())bag().storeOrDrop(stack);
    }
    @Override public void stop(){human.getNavigation().stop();target=null;nextSearch=human.tickCount+(shelter?0:100);}
}
