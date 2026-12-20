package com.foam.relict.entity;

import com.foam.relict.history.utility.SurvivalScatterArrow;
import java.util.EnumSet;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.entity.monster.Zombie;

/** Release-1.0 attack timing, adapted to the current navigation and damage APIs. */
public final class ClassicCombatGoals {
    private ClassicCombatGoals() {
    }

    public static final class ZombieContact extends MeleeAttackGoal {
        public ZombieContact(Zombie zombie) {
            super(zombie, 1.0, false);
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (isTimeToAttack() && mob.distanceToSqr(target) < 4.0
                    && mob.getBoundingBox().maxY > target.getBoundingBox().minY
                    && mob.getBoundingBox().minY < target.getBoundingBox().maxY
                    && mob.getSensing().hasLineOfSight(target)) {
                resetAttackCooldown();
                // No swing packet or modern zombie attack-arm windup.
                target.hurt(mob.damageSources().mobAttack(mob), 4.0F);
            }
        }
    }

    public static final class SkeletonMelee extends MeleeAttackGoal {
        public SkeletonMelee(Skeleton skeleton) {
            super(skeleton, 1.15, true);
        }

        @Override public boolean canUse() {
            return !holdsBow((Skeleton) mob) && super.canUse();
        }

        @Override public boolean canContinueToUse() {
            return !holdsBow((Skeleton) mob) && super.canContinueToUse();
        }

        @Override public void start() {
            super.start();
            mob.setAggressive(true);
        }

        @Override public void stop() {
            super.stop();
            mob.setAggressive(false);
        }

        @Override protected void checkAndPerformAttack(LivingEntity target) {
            if (!holdsBow((Skeleton) mob)) super.checkAndPerformAttack(target);
        }
    }

    private static boolean holdsBow(Skeleton skeleton) {
        return skeleton.getMainHandItem().is(net.minecraft.world.item.Items.BOW);
    }

    public static final class SkeletonInstantShot extends Goal {
        private final Skeleton skeleton;
        private int cooldown;

        public SkeletonInstantShot(Skeleton skeleton) {
            this.skeleton = skeleton;
            setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = skeleton.getTarget();
            return holdsBow(skeleton) && target != null && target.isAlive();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void stop() {
            skeleton.getNavigation().stop();
            skeleton.stopUsingItem();
            skeleton.setAggressive(skeleton.getTarget() != null && skeleton.getTarget().isAlive());
        }

        @Override
        public void tick() {
            LivingEntity target = skeleton.getTarget();
            if (target == null || !holdsBow(skeleton)) {
                return;
            }
            cooldown = Math.max(0, cooldown - 1);
            skeleton.stopUsingItem();
            skeleton.setAggressive(true);
            skeleton.getLookControl().setLookAt(target, 30.0F, 30.0F);
            boolean visible = skeleton.getSensing().hasLineOfSight(target);
            if (skeleton.distanceToSqr(target) >= 100.0 || !visible) {
                skeleton.getNavigation().moveTo(target, 1.0);
                return;
            }
            skeleton.getNavigation().stop();
            if (cooldown == 0) {
                SurvivalScatterArrow arrow = SurvivalScatterArrow.bowShot(skeleton);
                arrow.setBaseDamage(2.0);
                double dx = target.getX() - skeleton.getX();
                double dz = target.getZ() - skeleton.getZ();
                double dy = target.getEyeY() - 0.7 - arrow.getY();
                arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, 12.0F);
                skeleton.playSound(SoundEvents.SKELETON_SHOOT, 1.0F,
                        1.0F / (skeleton.getRandom().nextFloat() * 0.4F + 0.8F));
                skeleton.level().addFreshEntity(arrow);
                cooldown = 60;
            }
        }
    }
}
