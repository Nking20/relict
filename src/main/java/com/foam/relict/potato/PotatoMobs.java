package com.foam.relict.potato;

import com.foam.relict.RelictMod;
import com.foam.relict.world.OldWorldKeys;
import com.foam.relict.world.PotatoRegion;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

@EventBusSubscriber(modid = RelictMod.MODID)
public final class PotatoMobs {
    public static final String VICIOUS_SHOT = "relict.vicious_potato_shot";
    private static final net.minecraft.resources.ResourceLocation WASTELAND = PotatoAdventure.id("potato_wasteland");
    private static final TagKey<EntityType<?>> WETNESS_IMMUNE = TagKey.create(Registries.ENTITY_TYPE,
            PotatoAdventure.id("potato_wetness_immune"));

    private PotatoMobs() {}

    @SubscribeEvent
    public static void wastelandWetness(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity entity) || !(entity.level() instanceof ServerLevel level)
                || !level.dimension().equals(OldWorldKeys.OLD_WORLD) || !entity.isInWaterOrRain()
                || entity.hasEffect(MobEffects.POISON) || !level.getBiome(entity.blockPosition()).is(WASTELAND)
                || entity.getType().is(WETNESS_IMMUNE) || PotatoAppearance.isMarked(entity)) return;
        entity.addEffect(new MobEffectInstance(MobEffects.POISON, 40));
    }

    @SubscribeEvent
    public static void viciousShot(ProjectileImpactEvent event) {
        if (!(event.getProjectile() instanceof Snowball shot) || !(shot.level() instanceof ServerLevel level)
                || !shot.getTags().contains(VICIOUS_SHOT) || !(event.getRayTraceResult() instanceof EntityHitResult hit)) return;
        hit.getEntity().hurt(level.damageSources().thrown(shot, shot.getOwner()), 5);
    }

    public static final class Batato extends Bat {
        public Batato(EntityType<? extends Bat> type, Level level) { super(type, level); }
        @Override public float getVoicePitch() { return super.getVoicePitch() * 0.84F; }
    }

    public static final class PotatoZombie extends Zombie {
        public PotatoZombie(EntityType<? extends Zombie> type, Level level) { super(type, level); }

        @Override
        protected void registerGoals() {
            super.registerGoals();
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Zombie.class, 10, true, false,
                    other -> other.getType() == EntityType.ZOMBIE
                            || other.getType() == com.foam.relict.registry.ModEntities.OLD_ZOMBIE.get()
                            || other.getType() == EntityType.HUSK
                            || other.getType() == EntityType.DROWNED));
        }

        @Override protected boolean isSunSensitive() { return false; }
        @Override public float getVoicePitch() { return super.getVoicePitch() * 0.82F; }
        @Override protected SoundEvent getAmbientSound() { return SoundEvents.HUSK_AMBIENT; }
        @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.HUSK_HURT; }
        @Override protected SoundEvent getDeathSound() { return SoundEvents.HUSK_DEATH; }

        @Override
        public boolean killedEntity(ServerLevel level, LivingEntity victim) {
            if (level.dimension().equals(OldWorldKeys.OLD_WORLD) && PotatoRegion.contains(level.getBiome(blockPosition()))
                    && PotatoRegion.contains(level.getBiome(victim.blockPosition()))
                    && !getTags().contains(PotatoAdventure.WAVE_TAG) && victim instanceof Zombie zombie
                    && !(victim instanceof PotatoZombie) && !getPersistentData().getBoolean("RelictConverted")
                    && !victim.getTags().contains(PotatoAdventure.WAVE_TAG)
                    && level.getEntitiesOfClass(PotatoZombie.class, getBoundingBox().inflate(24)).size() < 6
                    && random.nextInt(3) == 0) {
                var converted = zombie.convertTo(PotatoAdventure.ZOMBIE.get(), true);
                if (converted != null) {
                    getPersistentData().putBoolean("RelictConverted", true);
                    converted.getPersistentData().putBoolean("RelictConverted", true);
                    return false;
                }
            }
            return super.killedEntity(level, victim);
        }
    }

    public static final class Toxifin extends Guardian {
        public Toxifin(EntityType<? extends Guardian> type, Level level) { super(type, level); }
        @Override public int getAttackDuration() { return 180; }
        @Override protected SoundEvent getAmbientSound() {
            return isInWater() ? PotatoAdventure.TOXIFIN_IDLE.get() : super.getAmbientSound();
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (!(level() instanceof ServerLevel)) return;
            var target = hasActiveAttackTarget() ? getActiveAttackTarget() : null;
            if (target != null && !target.hasEffect(MobEffects.POISON)) target.addEffect(new MobEffectInstance(MobEffects.POISON, 40), this);
            rideOtherSlab(this, false);
        }
    }

    public static final class Plaguewhale extends ElderGuardian {
        public Plaguewhale(EntityType<? extends ElderGuardian> type, Level level) { super(type, level); }
        @Override public int getAttackDuration() { return 60; }
        @Override protected SoundEvent getAmbientSound() {
            return isInWater() ? PotatoAdventure.WHALE_IDLE.get() : super.getAmbientSound();
        }

        @Override public void aiStep() {
            super.aiStep();
            rideOtherSlab(this, true);
        }
    }

    private static void rideOtherSlab(Guardian slab, boolean singleLevel) {
        if (!(slab.level() instanceof ServerLevel level) || !slab.isAlive() || slab.getRandom().nextInt(100) != 0) return;
        if (slab.isPassenger()) {
            if (slab.getRandom().nextInt(10) == 0) slab.stopRiding();
        } else if (!singleLevel || !slab.isVehicle()) {
            level.getEntitiesOfClass(Guardian.class, slab.getBoundingBox().inflate(2), other ->
                    other != slab && other.getType() == slab.getType() && other.isAlive()
                            && !other.isVehicle() && !other.isPassenger()).stream().findFirst().ifPresent(slab::startRiding);
        }
    }

    @SubscribeEvent
    public static void toxifinBeamHit(LivingIncomingDamageEvent event) {
        if (!(event.getSource().getEntity() instanceof Toxifin fish)) return;
        var source = event.getSource();
        if (!source.is(DamageTypes.THORNS) && (!fish.hasActiveAttackTarget() || fish.getActiveAttackTarget() != event.getEntity())) return;
        int duration = source.is(DamageTypes.THORNS) ? 40 : fish.level().getDifficulty() == Difficulty.HARD ? 70 : 50;
        event.getEntity().addEffect(new MobEffectInstance(MobEffects.WITHER, duration), fish);
        event.setCanceled(true);
    }
}
