package com.foam.relict.historical;

import com.foam.relict.restoration.BetaContent;
import com.foam.relict.world.OldWorldKeys;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Separate Classic monster: deliberately not a subclass of modern Spider. */
public final class ClassicSpider extends Monster {
    public ClassicSpider(EntityType<? extends Monster> type,Level level){super(type,level);xpReward=0;}
    public static AttributeSupplier.Builder attributes(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,20)
                .add(Attributes.MOVEMENT_SPEED,.3).add(Attributes.ATTACK_DAMAGE,3).add(Attributes.FOLLOW_RANGE,16);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(1,new BasicBrain(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
    }
    @Override public boolean onClimbable(){return false;}
    @Override protected SoundEvent getAmbientSound(){return BetaContent.SPIDER_AMBIENT.get();}
    @Override protected SoundEvent getHurtSound(DamageSource damage){return BetaContent.SPIDER_AMBIENT.get();}
    @Override protected SoundEvent getDeathSound(){return BetaContent.SPIDER_DEATH.get();}
    @Override protected float getSoundVolume(){return .32F;}
    @Override protected void playStepSound(BlockPos pos,BlockState state){} // No modern spider step event.
    public static void registerSpawns(RegisterSpawnPlacementsEvent event){
        event.register(HistoricalContent.CLASSIC_SPIDER.get(),SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,ClassicSpider::checkSpawnRules,RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
    public static boolean checkSpawnRules(EntityType<ClassicSpider> type,ServerLevelAccessor level,
                                         MobSpawnType reason,BlockPos pos,RandomSource random){
        return level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)
                && Monster.checkMonsterSpawnRules(type,level,reason,pos,random);
    }
    public static boolean canLeap(boolean grounded,double distanceSqr,int cooldown,int randomRoll){
        return grounded&&cooldown<=0&&distanceSqr>=4&&distanceSqr<=36&&randomRoll==0;
    }
    /** Straight headings and short random walking bursts, without modern path-finding combat goals. */
    public static final class BasicBrain extends Goal {
        private final ClassicSpider spider;
        private float heading;
        private int walking,resting,attackCooldown,jumpCooldown,scan;
        public BasicBrain(ClassicSpider spider){this.spider=spider;setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK,Flag.JUMP));}
        @Override public boolean canUse(){return spider.isAlive();}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void start(){heading=spider.getYRot();}
        @Override public void stop(){spider.getMoveControl().strafe(0,0);spider.setZza(0);}
        @Override public void tick(){
            if(attackCooldown>0)attackCooldown--;
            if(jumpCooldown>0)jumpCooldown--;
            LivingEntity target=spider.getTarget();
            if(target!=null&&(!target.isAlive()||spider.distanceToSqr(target)>256
                    ||target instanceof Player p&&(p.isCreative()||p.isSpectator())))spider.setTarget(null);
            // Match SpiderTargetGoal and SpiderAttackGoal while retaining the Classic leap.
            if (spider.getTarget() != null && spider.getLightLevelDependentMagicValue() >= .5F
                    && spider.getRandom().nextInt(100) == 0) spider.setTarget(null);
            if (--scan <= 0) scan = 10;
            if(scan==10 && spider.getTarget()==null && spider.getLightLevelDependentMagicValue()<.5F){
                Player nearest=null;double best=256;
                for(Player player:spider.level().players()){
                    double distance=spider.distanceToSqr(player);
                    if(spider.canAttack(player)&&!player.isCreative()&&!player.isSpectator()&&distance<best&&spider.hasLineOfSight(player)){
                        best=distance;nearest=player;
                    }
                }
                if(nearest!=null)spider.setTarget(nearest);
            }
            target=spider.getTarget();boolean moving;
            if(target!=null){
                double dx=target.getX()-spider.getX(),dz=target.getZ()-spider.getZ();
                heading=(float)(Mth.atan2(dz,dx)*Mth.RAD_TO_DEG)-90;
                double distance=spider.distanceToSqr(target);moving=distance>1;
                boolean visible=spider.hasLineOfSight(target);
                if(visible&&canLeap(spider.onGround(),distance,jumpCooldown,spider.random.nextInt(10))){
                    Vec3 forward=new Vec3(dx,0,dz);
                    if(forward.lengthSqr()>.01){
                        forward=forward.normalize().scale(.5).add(spider.getDeltaMovement().scale(.2));
                        spider.setDeltaMovement(forward.x,.4,forward.z);jumpCooldown=20;
                    }
                }
                if(visible&&attackCooldown==0&&distance<2.25
                        &&spider.getBoundingBox().maxY>target.getBoundingBox().minY
                        &&spider.getBoundingBox().minY<target.getBoundingBox().maxY){
                    target.hurt(spider.damageSources().mobAttack(spider),(float)spider.getAttributeValue(Attributes.ATTACK_DAMAGE));
                    attackCooldown=20; // Direct contact damage, no modern swing animation.
                }
            }else{
                if(walking<=0&&--resting<=0){heading+=(spider.random.nextFloat()-.5F)*240;walking=20+spider.random.nextInt(60);resting=20+spider.random.nextInt(60);}
                moving=walking-- >0;
                if(spider.random.nextInt(40)==0)heading+=(spider.random.nextFloat()-.5F)*80;
            }
            heading=Mth.wrapDegrees(heading);double dx=-Mth.sin(heading*Mth.DEG_TO_RAD),dz=Mth.cos(heading*Mth.DEG_TO_RAD);
            spider.setYRot(heading);
            spider.getLookControl().setLookAt(spider.getX()+dx*3,spider.getEyeY(),spider.getZ()+dz*3);
            if(moving){
                spider.getMoveControl().setWantedPosition(spider.getX()+dx*2,spider.getY(),spider.getZ()+dz*2,1);
                if(spider.onGround()&&spider.horizontalCollision&&jumpCooldown==0){
                    jumpCooldown=20;
                    BlockPos step=BlockPos.containing(spider.getX()+dx,spider.getY(),spider.getZ()+dz);
                    var shape=spider.level().getBlockState(step).getCollisionShape(spider.level(),step);
                    if(!shape.isEmpty()&&shape.max(Direction.Axis.Y)<=1&&spider.level().isEmptyBlock(step.above())
                            &&spider.level().isEmptyBlock(step.above(2)))spider.getJumpControl().jump();
                    else{heading+=100+spider.random.nextFloat()*80;walking=0;resting=10;}
                }
            }else{spider.getMoveControl().strafe(0,0);spider.setZza(0);}
        }
    }
}
