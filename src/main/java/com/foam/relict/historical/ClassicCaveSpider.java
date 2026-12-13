package com.foam.relict.historical;

import com.foam.relict.restoration.BetaContent;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.CaveSpider;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Separate Beta-style cave spider: native climbing and poison, old skin/sounds. */
public final class ClassicCaveSpider extends CaveSpider {
    public ClassicCaveSpider(EntityType<? extends CaveSpider> type,Level level){super(type,level);}
    @Override protected SoundEvent getAmbientSound(){return BetaContent.SPIDER_AMBIENT.get();}
    @Override protected SoundEvent getHurtSound(DamageSource source){return BetaContent.SPIDER_AMBIENT.get();}
    @Override protected SoundEvent getDeathSound(){return BetaContent.SPIDER_DEATH.get();}
    @Override protected float getSoundVolume(){return .32F;}
    @Override protected void playStepSound(BlockPos p,BlockState state){}
}
