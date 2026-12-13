package com.foam.relict.historical;

import com.foam.relict.world.OldWorldKeys;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Independent, smaller overworld dragon; collision and terrain remain intact. */
public final class RedDragon extends Phantom {
    public RedDragon(EntityType<? extends Phantom> type,Level level){super(type,level);xpReward=10;}
    public static AttributeSupplier.Builder attributes(){return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH,40).add(Attributes.ATTACK_DAMAGE,6).add(Attributes.FOLLOW_RANGE,32);}
    @Override protected SoundEvent getAmbientSound(){return SoundEvents.ENDER_DRAGON_AMBIENT;}
    @Override protected SoundEvent getHurtSound(net.minecraft.world.damagesource.DamageSource source){return SoundEvents.ENDER_DRAGON_HURT;}
    @Override protected SoundEvent getDeathSound(){return SoundEvents.ENDER_DRAGON_DEATH;}
    @Override protected float getSoundVolume(){return .35F;}
    public static void registerSpawns(RegisterSpawnPlacementsEvent event){
        event.register(HistoricalContent.RED_DRAGON.get(),SpawnPlacementTypes.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,RedDragon::spawn,RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
    private static boolean spawn(EntityType<RedDragon> type,ServerLevelAccessor level,MobSpawnType reason,BlockPos pos,RandomSource random){
        return level.getLevel().dimension().equals(OldWorldKeys.OLD_WORLD)&&pos.getY()>=78&&level.canSeeSky(pos)
                &&level.getDifficulty()!=net.minecraft.world.Difficulty.PEACEFUL
                &&(MobSpawnType.ignoresLightRequirements(reason)||Monster.isDarkEnoughToSpawn(level,pos,random))
                &&Mob.checkMobSpawnRules(type,level,reason,pos,random);
    }
}
