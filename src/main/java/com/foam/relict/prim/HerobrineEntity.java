package com.foam.relict.prim;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** A sighting, not a player impersonation, hostile monster or boss. */
public final class HerobrineEntity extends PathfinderMob {
    public static final int LIFETIME=1200;
    public static final double VANISH_DISTANCE_SQUARED=64;
    private int sightingAge;
    private boolean proximityArmed;
    private UUID observer;
    public HerobrineEntity(EntityType<? extends HerobrineEntity> type,Level level){super(type,level);setPersistenceRequired();xpReward=0;}
    public static AttributeSupplier.Builder attributes(){return Mob.createMobAttributes().add(Attributes.MAX_HEALTH,20).add(Attributes.MOVEMENT_SPEED,.08);}
    @Override protected void registerGoals(){}
    public void watch(Player player){observer=player.getUUID();getLookControl().setLookAt(player,30,30);}
    public static boolean shouldVanish(int age,double nearestDistanceSquared,boolean armed){return age>=LIFETIME||(armed&&age>=60&&nearestDistanceSquared<VANISH_DISTANCE_SQUARED);}
    @Override protected void customServerAiStep(){
        super.customServerAiStep();
        Player nearest=level().getNearestPlayer(getX(),getY(),getZ(),128,p->!p.isSpectator());
        double distance=nearest==null?Double.POSITIVE_INFINITY:distanceToSqr(nearest);
        // A spawn egg places HIM inside the vanish radius. Only arm after a distant sighting.
        if(nearest!=null&&distance>=144)proximityArmed=true;
        if(shouldVanish(sightingAge,distance,proximityArmed)){discard();return;}
        Player target=observer==null?nearest:((ServerLevel)level()).getPlayerByUUID(observer);
        if(target==null||target.isSpectator())target=nearest;
        getNavigation().stop();
        if(target!=null)getLookControl().setLookAt(target,8,8);
        // Deliberately no attack/target goals, teleport attacks, building edits or rewards.
    }
    @Override public void tick(){super.tick();if(!level().isClientSide&&++sightingAge>=LIFETIME)discard();}
    @Override public boolean removeWhenFarAway(double distance){return false;}
    @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);tag.putInt("SightingAge",sightingAge);tag.putBoolean("ProximityArmed",proximityArmed);if(observer!=null)tag.putUUID("Observer",observer);}
    @Override public void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);sightingAge=Math.max(0,tag.getInt("SightingAge"));proximityArmed=tag.getBoolean("ProximityArmed");observer=tag.hasUUID("Observer")?tag.getUUID("Observer"):null;}
}
