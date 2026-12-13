package com.foam.relict.april;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class DiamondChicken extends Chicken {
    private int mineralTime = 6000 + random.nextInt(6000);

    public DiamondChicken(EntityType<? extends DiamondChicken> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder attributes() {
        return Chicken.createAttributes().add(Attributes.ATTACK_DAMAGE, 4);
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.2, true));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Override
    public void aiStep() {
        // Chicken.aiStep retains its normal flap animation. Keep its egg clock
        // out of the laying branch and use one independently persisted clock.
        eggTime = 2;
        super.aiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive() || isBaby()
                || isChickenJockey() || --mineralTime > 0) return;
        mineralTime = 6000 + random.nextInt(6000);
        if (random.nextFloat() < 0.05F) {
            var interaction = AprilConfig.SPEC.isLoaded() && AprilConfig.CHICKEN_EXPLOSION_BREAKS_BLOCKS.get()
                    ? Level.ExplosionInteraction.MOB : Level.ExplosionInteraction.NONE;
            server.explode(this, getX(), getY(), getZ(), 2.0F, interaction);
            discard();
        } else {
            spawnAtLocation(random.nextBoolean() ? Items.DIAMOND : Items.LAPIS_LAZULI);
            playSound(SoundEvents.CHICKEN_EGG, 1, 1);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MineralTime", mineralTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("MineralTime")) mineralTime = Mth.clamp(tag.getInt("MineralTime"), 1, 11999);
    }
}
