package com.foam.relict.addition;

import net.minecraft.stats.Stats;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.*;
import com.foam.relict.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.block.state.BlockState;

/** Historical hull, mounting and breakage; modern transport/network plumbing. */
public final class ClassicBoat extends Boat {
    private boolean pendingCrash,travelInitialized;
    private Vec3 lastServerPosition=Vec3.ZERO,lastTravel=Vec3.ZERO;
    private int travelMemory;
    public ClassicBoat(EntityType<? extends Boat> type,Level level){super(type,level);setVariant(Type.OAK);}
    @Override public Item getDropItem(){return AdditionContent.BOAT_ITEM.get();}
    @Override protected int getMaxPassengers(){return 1;}
    @Override protected SoundEvent getPaddleSound(){return null;}
    public static boolean breaksOnImpact(boolean collision,double speed){return collision&&speed>.2;}
    @Override public void move(MoverType type,Vec3 delta){
        super.move(type,delta);
        if(!level().isClientSide&&breaksOnImpact(horizontalCollision,delta.horizontalDistance()))pendingCrash=true;
    }
    @Override public void tick(){
        super.tick();if(level().isClientSide||isRemoved())return;
        var now=position();
        if(travelInitialized){
            var travelled=now.subtract(lastServerPosition);double speed=travelled.horizontalDistance();
            // Player boats are client-driven: also detect the server-observed stop at a wall.
            if(travelMemory>0&&speed<.05&&lastTravel.horizontalDistance()>.2){
                var ahead=new Vec3(lastTravel.x,0,lastTravel.z).normalize().scale(.12);
                if(!level().noCollision(this,getBoundingBox().expandTowards(ahead).deflate(.001)))pendingCrash=true;
            }
            if(speed>.2){lastTravel=travelled;travelMemory=3;}else if(travelMemory>0)travelMemory--;
        }
        lastServerPosition=now;travelInitialized=true;
        if(pendingCrash)breakApart();
    }
    /** b1.8/1.0 collision threshold .2; destruction returns 3 boards + 2 sticks. */
    public void breakApart(){
        if(level().isClientSide||isRemoved())return;
        discard();
        if(level().getGameRules().getBoolean(GameRules.RULE_DOENTITYDROPS)){
            spawnAtLocation(new ItemStack(ModBlocks.OAK_PLANKS.get(),3));spawnAtLocation(new ItemStack(Items.STICK,2));
        }
    }
    @Override protected void destroy(DamageSource source){breakApart();}
    @Override protected void checkFallDamage(double dy,boolean grounded,BlockState state,BlockPos p){
        if(isPassenger())return;
        if(grounded){if(fallDistance>3)breakApart();resetFallDistance();}
        else if(dy<0&&!level().getFluidState(p.below()).is(FluidTags.WATER))fallDistance-=(float)dy;
    }
    public static final class BoatItem extends Item {
        public BoatItem(Properties p){super(p);}
        @Override public InteractionResultHolder<ItemStack> use(Level level,Player player,InteractionHand hand){
            var stack=player.getItemInHand(hand);var hit=getPlayerPOVHitResult(level,player,ClipContext.Fluid.ANY);
            if(hit.getType()!=HitResult.Type.BLOCK)return InteractionResultHolder.pass(stack);
            for(var e:level.getEntities(player,player.getBoundingBox().expandTowards(player.getViewVector(1).scale(5)).inflate(1),e->!e.isSpectator()&&e.isPickable()))
                if(e.getBoundingBox().inflate(e.getPickRadius()).contains(player.getEyePosition()))return InteractionResultHolder.pass(stack);
            var boat=AdditionContent.BOAT.get().create(level);if(boat==null)return InteractionResultHolder.fail(stack);
            boat.moveTo(hit.getLocation().x,hit.getLocation().y,hit.getLocation().z,player.getYRot(),0);
            if(!level.noCollision(boat,boat.getBoundingBox()))return InteractionResultHolder.fail(stack);
            if(!level.isClientSide){
                if(!level.addFreshEntity(boat))return InteractionResultHolder.fail(stack);
                level.gameEvent(player,GameEvent.ENTITY_PLACE,hit.getLocation());stack.consume(1,player);
            }
            player.awardStat(Stats.ITEM_USED.get(this));return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
        }
    }
}
