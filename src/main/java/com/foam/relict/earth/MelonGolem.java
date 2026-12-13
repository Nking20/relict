package com.foam.relict.earth;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class MelonGolem extends SnowGolem {
    private static final byte SHOT_EVENT = 70;
    private LivingEntity burstTarget;
    private int shotsRemaining;
    private int shotDelay;
    private int clientShotAge = 4;

    public MelonGolem(EntityType<? extends SnowGolem> type, Level level) {
        super(type, level);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!level().isClientSide && shotsRemaining == 0) {
            burstTarget = target;
            shotsRemaining = 4;
            shotDelay = 0;
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) {
            clientShotAge = Math.min(clientShotAge + 1, 4);
            return;
        }
        if (shotsRemaining == 0) {
            return;
        }
        if (!burstTarget.isAlive() || burstTarget.level() != level() || !hasLineOfSight(burstTarget)) {
            shotsRemaining = 0;
            burstTarget = null;
            return;
        }
        if (shotDelay-- <= 0) {
            fireSeed(burstTarget);
            shotDelay = 3;
            if (--shotsRemaining == 0) {
                burstTarget = null;
            }
        }
    }

    private void fireSeed(LivingEntity target) {
        var seed = new MelonSeed(this, level());
        double dx = target.getX() - getX();
        double dy = target.getY(0.45) - seed.getY() + Math.sqrt(distanceToSqr(target)) * 0.07;
        double dz = target.getZ() - getZ();
        seed.shoot(dx, dy, dz, 1.45F, 1.4F);
        level().addFreshEntity(seed);
        level().broadcastEntityEvent(this, SHOT_EVENT);
        playSound(SoundEvents.SNOW_GOLEM_SHOOT, 0.75F, 1.35F);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == SHOT_EVENT) {
            clientShotAge = 0;
        } else {
            super.handleEntityEvent(event);
        }
    }

    public float shotAnimationTime(float partialTick) {
        return (clientShotAge + partialTick) / 20;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        return InteractionResult.PASS;
    }
}
