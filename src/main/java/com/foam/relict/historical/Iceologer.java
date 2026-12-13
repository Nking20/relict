package com.foam.relict.historical;

import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** PRIM interpretation of the 2020 candidate: a visible delayed ice strike. */
public final class Iceologer extends Vindicator {
    private static final net.minecraft.network.syncher.EntityDataAccessor<Boolean> CASTING=net.minecraft.network.syncher.SynchedEntityData.defineId(Iceologer.class,net.minecraft.network.syncher.EntityDataSerializers.BOOLEAN);
    private int cooldown=60, windup;
    private Vec3 strike;
    public Iceologer(EntityType<? extends Vindicator> type,Level level){super(type,level);xpReward=5;}
    public static AttributeSupplier.Builder attributes(){return Vindicator.createAttributes();}
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(2,new AvoidEntityGoal<>(this,Player.class,5,1,1.2));
        goalSelector.addGoal(5,new RandomStrollGoal(this,.8));
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,16));
        goalSelector.addGoal(7,new RandomLookAroundGoal(this));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override protected void populateDefaultEquipmentSlots(RandomSource random,DifficultyInstance difficulty){}
    @Override public void applyRaidBuffs(ServerLevel level,int wave,boolean unused){}
    @Override protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder){super.defineSynchedData(builder);builder.define(CASTING,false);}
    @Override public net.minecraft.world.entity.monster.AbstractIllager.IllagerArmPose getArmPose(){
        return entityData.get(CASTING)?net.minecraft.world.entity.monster.AbstractIllager.IllagerArmPose.SPELLCASTING:
                isCelebrating()?net.minecraft.world.entity.monster.AbstractIllager.IllagerArmPose.CELEBRATING:net.minecraft.world.entity.monster.AbstractIllager.IllagerArmPose.CROSSED;
    }
    @Override protected net.minecraft.sounds.SoundEvent getAmbientSound(){return IceologerSounds.AMBIENT.get();}
    @Override protected net.minecraft.sounds.SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source){return IceologerSounds.HURT.get();}
    @Override protected net.minecraft.sounds.SoundEvent getDeathSound(){return IceologerSounds.DEATH.get();}
    @Override public net.minecraft.sounds.SoundEvent getCelebrateSound(){return IceologerSounds.CELEBRATE.get();}
    @Override protected float getSoundVolume(){return .4F;}
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        var server=(ServerLevel)level();
        if(cooldown>0)cooldown--;
        if(windup>0&&strike!=null){
            if(windup==15)playSound(IceologerSounds.CAST_SPELL.get(),.4F,1);
            server.sendParticles(ParticleTypes.SNOWFLAKE,strike.x,strike.y+3.2,strike.z,4,.5,.12,.5,.02);
            server.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK,net.minecraft.world.level.block.Blocks.ICE.defaultBlockState()),strike.x,strike.y+3.0*windup/30.0,strike.z,5,.25,.15,.25,.02);
            if(--windup==0){
                server.sendParticles(ParticleTypes.ITEM_SNOWBALL,strike.x,strike.y+1,strike.z,25,.8,.6,.8,.08);
                playSound(SoundEvents.GLASS_BREAK,.45F,.8F);
                for(Player p:server.getEntitiesOfClass(Player.class,new AABB(strike.x-1.5,strike.y-1,strike.z-1.5,strike.x+1.5,strike.y+2.5,strike.z+1.5)))
                    if(!p.isCreative()&&!p.isSpectator()&&p.hurt(damageSources().mobAttack(this),5))p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,80,1),this);
                strike=null;cooldown=100;entityData.set(CASTING,false);
            }
        }else if(cooldown==0&&getTarget() instanceof Player player&&player.isAlive()&&distanceToSqr(player)<256&&hasLineOfSight(player)){
            strike=player.position();windup=30;entityData.set(CASTING,true);playSound(IceologerSounds.PREPARE_ATTACK.get(),.4F,1);
        }
    }
    public static void registerSpawns(RegisterSpawnPlacementsEvent e){
        e.register(HistoricalContent.ICEOLOGER.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,Iceologer::spawn,RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
    private static boolean spawn(EntityType<Iceologer> type,ServerLevelAccessor level,MobSpawnType reason,BlockPos pos,RandomSource random){
        return level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)&&Monster.checkMonsterSpawnRules(type,level,reason,pos,random);
    }
}
