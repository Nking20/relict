package com.foam.relict.earth;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class MelonSeed extends ThrowableItemProjectile {
    public MelonSeed(EntityType<? extends MelonSeed> type, Level level) {
        super(type, level);
    }

    public MelonSeed(LivingEntity owner, Level level) {
        super(EarthMobs.MELON_SEED.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return Items.MELON_SEEDS;
    }

    @Override
    protected double getDefaultGravity() {
        return 0.015;
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!level().isClientSide && hit.getEntity() instanceof Enemy) {
            hit.getEntity().hurt(damageSources().thrown(this, getOwner()), 1.0F);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) {
            discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount > 100) {
            discard();
        }
    }
}
