package com.foam.relict.history.utility;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SurvivalScatterArrow extends AbstractArrow {
    private static final float SPEED = 0.4F;
    private static final double UPWARD_ARC = 60;
    private static final EntityDataAccessor<Boolean> DEATH_SCATTER =
            SynchedEntityData.defineId(SurvivalScatterArrow.class, EntityDataSerializers.BOOLEAN);

    public SurvivalScatterArrow(EntityType<? extends SurvivalScatterArrow> type, Level level) {
        super(type, level);
    }

    public static SurvivalScatterArrow bowShot(LivingEntity skeleton) {
        SurvivalScatterArrow arrow = new SurvivalScatterArrow(HistoricalUtilities.SCATTER_ARROW.get(), skeleton.level());
        arrow.setOwner(skeleton);
        arrow.setPos(skeleton.getX(), skeleton.getEyeY() - 0.1, skeleton.getZ());
        return arrow;
    }

    public static void scatter(ServerLevel level, LivingEntity skeleton) {
        RandomSource random = skeleton.getRandom();
        int count = (int)((random.nextDouble() + random.nextDouble()) * 3 + 4);
        for (int i = 0; i < count; i++) {
            SurvivalScatterArrow arrow = new SurvivalScatterArrow(HistoricalUtilities.SCATTER_ARROW.get(), level);
            arrow.setOwner(skeleton);
            arrow.entityData.set(DEATH_SCATTER, true);
            arrow.pickup = Pickup.ALLOWED;
            arrow.setPos(skeleton.getX(), skeleton.getY(0.5) - 0.2, skeleton.getZ());
            Vec3 direction = Vec3.directionFromRotation((float)(-random.nextDouble() * UPWARD_ARC), random.nextFloat() * 360);
            arrow.shoot(direction.x, direction.y, direction.z, SPEED, 0);
            level.addFreshEntity(arrow);
        }
    }

    public boolean isDeathScatter() {
        return entityData.get(DEATH_SCATTER);
    }

    @Override
    protected Component getTypeName() {
        return isDeathScatter()
                ? Component.translatable("entity.relict.survival_scatter_arrow.scatter")
                : super.getTypeName();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DEATH_SCATTER, false);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("DeathScatter", isDeathScatter());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(DEATH_SCATTER, tag.getBoolean("DeathScatter"));
    }

    @Override
    protected double getDefaultGravity() {
        return isDeathScatter() ? 0.02 / SPEED : super.getDefaultGravity();
    }

    @Override
    protected void onHitEntity(net.minecraft.world.phys.EntityHitResult hit) {
        if (isDeathScatter()) {
            // Vanilla multiplies base damage by speed before rounding up. Survival Test used 7.
            setBaseDamage(6.99 / Math.max(getDeltaMovement().length(), 0.01));
        }
        super.onHitEntity(hit);
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(Items.ARROW);
    }
}
