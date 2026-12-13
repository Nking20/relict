package com.foam.relict.april;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.animal.horse.Mule;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/** One real arrow applies the normal love state to one eligible animal. */
public final class LoveArrow extends AbstractArrow {
    public LoveArrow(EntityType<? extends LoveArrow> type, Level level) {
        super(type, level);
    }

    private LoveArrow(Level level, LivingEntity shooter, ItemStack ammo) {
        // Piercing and hit enchantments must not turn a breeding arrow into a weapon.
        super(AprilContent.LOVE_ARROW.get(), shooter, level, ammo.copyWithCount(1), null);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!level().isClientSide && !isRemoved()) {
            if (getOwner() instanceof ServerPlayer player && (pickup == Pickup.ALLOWED || player.getAbilities().instabuild)
                    && hit.getEntity() instanceof Animal animal && canEnterLove(animal)) {
                animal.setInLove(player);
            }
            discard();
        }
    }

    private static boolean canEnterLove(Animal animal) {
        if (!animal.isAlive() || animal.getAge() != 0 || !animal.canFallInLove()
                || animal instanceof Parrot || animal instanceof Mule || animal instanceof DiamondChicken) {
            return false;
        }
        if (animal instanceof TamableAnimal pet && !pet.isTame()) return false;
        return !(animal instanceof AbstractHorse horse) || horse.isTamed();
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(AprilContent.LOVE_ARROW_ITEM.get());
    }

    public static final class Ammo extends ArrowItem {
        public Ammo(Properties properties) {
            super(properties);
        }

        @Override
        public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, @Nullable ItemStack weapon) {
            return new LoveArrow(level, shooter, ammo);
        }

        @Override
        public boolean isInfinite(ItemStack ammo, ItemStack bow, LivingEntity shooter) {
            return false;
        }
    }
}
