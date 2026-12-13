package com.foam.relict.earth;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class SkeletonWolf extends Wolf implements Enemy {
    private static final EntityDataAccessor<Boolean> HOWLING =
            SynchedEntityData.defineId(SkeletonWolf.class, EntityDataSerializers.BOOLEAN);
    private int howlTicks;
    private int nextHowl = 40;
    private int clientHowlAge;

    public SkeletonWolf(EntityType<? extends Wolf> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Wolf.createAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.ATTACK_DAMAGE, 4);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(HOWLING, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            clientHowlAge = isHowling() ? clientHowlAge + 1 : 0;
            return;
        }
        if (isHowling()) {
            if (--howlTicks == 41) {
                empowerNearbySkeletons();
            }
            if (howlTicks == 0) {
                entityData.set(HOWLING, false);
            }
        } else if (getTarget() != null && --nextHowl <= 0) {
            howlTicks = 55;
            nextHowl = 240 + random.nextInt(100);
            entityData.set(HOWLING, true);
            playSound(SoundEvents.WOLF_HOWL, 1.0F, 0.9F);
        }
        if (isHowling()) {
            getNavigation().stop();
        }
    }

    private void empowerNearbySkeletons() {
        var allies = level().getEntitiesOfClass(net.minecraft.world.entity.Mob.class, getBoundingBox().inflate(10),
                ally -> ally != this && (ally instanceof AbstractSkeleton || ally instanceof SkeletonWolf));
        for (var ally : allies) {
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 120));
        }
    }

    public boolean isHowling() {
        return entityData.get(HOWLING);
    }

    public float howlAnimationTime(float partialTick) {
        return (clientHowlAge + partialTick) / 20;
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        return !isHowling() && super.doHurtTarget(target);
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }

    @Override
    public Wolf getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return null;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return true;
    }
}
